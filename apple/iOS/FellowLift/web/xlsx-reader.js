/* FellowLift v1.28.0 — Zero-Dependency CSV, TSV, JSON & OOXML (.xlsx) Importer */
(function () {
  function splitCsvLine(line, delim) {
    const out = [];
    let cur = "", inQ = false;
    for (let i = 0; i < line.length; i++) {
      const ch = line[i];
      if (ch === '"') {
        if (inQ && line[i + 1] === '"') { cur += '"'; i++; }
        else inQ = !inQ;
      } else if (ch === delim && !inQ) {
        out.push(cur.trim());
        cur = "";
      } else cur += ch;
    }
    out.push(cur.trim());
    return out;
  }

  function parseDelimited(text) {
    const clean = String(text || "").replace(/^\uFEFF/, "").replace(/\r\n/g, "\n").replace(/\r/g, "\n");
    const lines = clean.split("\n").filter((l) => l.trim().length > 0);
    if (!lines.length) return [];
    const delim = (lines[0].split("\t").length > lines[0].split(",").length) ? "\t" : ",";
    const headers = splitCsvLine(lines[0], delim);
    return lines.slice(1).map((line) => {
      const vals = splitCsvLine(line, delim);
      const obj = {};
      headers.forEach((h, i) => { obj[h || ("Col" + (i + 1))] = vals[i] ?? ""; });
      return obj;
    });
  }

  async function inflateRaw(bytes) {
    if (typeof DecompressionStream === "undefined") {
      throw new Error("This browser does not support native .xlsx decompression. Please export as CSV and import.");
    }
    const ds = new DecompressionStream("deflate-raw");
    const w = ds.writable.getWriter();
    w.write(bytes);
    w.close();
    const res = new Response(ds.readable);
    return new Uint8Array(await res.arrayBuffer());
  }

  async function unzipEntries(arrayBuffer, prefix = "xl/") {
    const buf = new Uint8Array(arrayBuffer);
    const dv = new DataView(buf.buffer, buf.byteOffset, buf.byteLength);
    // Find End of Central Directory (0x06054b50)
    let eocd = -1;
    for (let i = buf.length - 22; i >= Math.max(0, buf.length - 65558); i--) {
      if (dv.getUint32(i, true) === 0x06054b50) { eocd = i; break; }
    }
    if (eocd < 0) throw new Error("Not a valid .xlsx / ZIP archive.");
    const cdOffset = dv.getUint32(eocd + 16, true);
    const cdCount = dv.getUint16(eocd + 10, true);
    const dec = new TextDecoder("utf-8");
    const files = {};
    let ptr = cdOffset;
    for (let i = 0; i < cdCount; i++) {
      if (dv.getUint32(ptr, true) !== 0x02014b50) break;
      const method = dv.getUint16(ptr + 10, true);
      const compSize = dv.getUint32(ptr + 20, true);
      const nameLen = dv.getUint16(ptr + 28, true);
      const extraLen = dv.getUint16(ptr + 30, true);
      const commentLen = dv.getUint16(ptr + 32, true);
      const localOff = dv.getUint32(ptr + 42, true);
      const name = dec.decode(buf.subarray(ptr + 46, ptr + 46 + nameLen));
      ptr += 46 + nameLen + extraLen + commentLen;

      if (prefix && !name.startsWith(prefix)) continue;
      const lNameLen = dv.getUint16(localOff + 26, true);
      const lExtraLen = dv.getUint16(localOff + 28, true);
      const dataStart = localOff + 30 + lNameLen + lExtraLen;
      const raw = buf.subarray(dataStart, dataStart + compSize);
      if (method === 0) files[name] = dec.decode(raw);
      else if (method === 8) files[name] = dec.decode(await inflateRaw(raw));
    }
    return files;
  }

  function colLettersToIndex(ref) {
    const m = String(ref || "").match(/^([A-Z]+)/i);
    if (!m) return 0;
    let idx = 0;
    for (const ch of m[1].toUpperCase()) idx = idx * 26 + (ch.charCodeAt(0) - 64);
    return idx - 1;
  }

  async function parseXlsx(arrayBuffer) {
    const files = await unzipEntries(arrayBuffer);
    const parser = new DOMParser();
    const shared = [];
    if (files["xl/sharedStrings.xml"]) {
      const sdoc = parser.parseFromString(files["xl/sharedStrings.xml"], "application/xml");
      sdoc.querySelectorAll("si").forEach((si) => {
        const parts = [];
        si.querySelectorAll("t").forEach((t) => parts.push(t.textContent || ""));
        shared.push(parts.join(""));
      });
    }
    const sheetKey = Object.keys(files).filter((k) => /^xl\/worksheets\/sheet\d+\.xml$/.test(k)).sort()[0];
    if (!sheetKey) throw new Error("No worksheet found inside .xlsx file.");
    const doc = parser.parseFromString(files[sheetKey], "application/xml");
    const grid = [];
    doc.querySelectorAll("row").forEach((row) => {
      const arr = [];
      row.querySelectorAll("c").forEach((c) => {
        const ci = colLettersToIndex(c.getAttribute("r"));
        const t = c.getAttribute("t");
        let val = "";
        if (t === "inlineStr") {
          val = c.querySelector("t")?.textContent || "";
        } else {
          const v = c.querySelector("v")?.textContent || "";
          val = (t === "s") ? (shared[Number(v)] ?? "") : v;
        }
        arr[ci] = String(val).trim();
      });
      if (arr.some((x) => x && x.length)) grid.push(arr);
    });
    if (grid.length < 2) return [];
    const headers = grid[0].map((h, i) => h || ("Col" + (i + 1)));
    return grid.slice(1).map((r) => {
      const obj = {};
      headers.forEach((h, i) => { obj[h] = r[i] ?? ""; });
      return obj;
    });
  }

  function pickField(row, patterns) {
    const keys = Object.keys(row);
    for (const pat of patterns) {
      const k = keys.find((x) => pat.test(x.toLowerCase()));
      if (k && String(row[k]).trim()) return String(row[k]).trim();
    }
    return "";
  }

  function parseNumber(str) {
    const m = String(str || "").replace(/,/g, "").match(/(\d+(?:\.\d+)?)/);
    return m ? Number(m[1]) : 0;
  }

  function rowsToPositions(rows, defaultLevel, today) {
    return rows.map((r, i) => {
      const title = pickField(r, [/position\s*title/, /^title/, /program/, /role/, /name/]);
      if (!title) return null;
      const inst = pickField(r, [/institution/, /university/, /funder/, /company/, /org/]) || "TBD";
      const pi = pickField(r, [/\bpi\b/, /lab/, /group/, /team/, /mentor/]) || "Research Group";
      const loc = pickField(r, [/location/, /city/, /country/]) || "Global";
      const dom = pickField(r, [/domain/, /field/, /research/, /topic/]) || "Biophysics";
      const src = pickField(r, [/source/, /platform/, /portal/]) || "Imported Sheet";
      const grossRaw = pickField(r, [/stated\s*gross/, /gross\s*salary/, /salary/, /stipend/, /comp/]) || "TBD";
      const taxPct = parseNumber(pickField(r, [/tax/, /deduct/]));
      const netInrRaw = parseNumber(pickField(r, [/net.*inr/, /monthly\s*net\s*inr/, /salary.*inr/]));
      const grossInrRaw = parseNumber(pickField(r, [/gross.*inr/]));
      const netLocal = parseNumber(pickField(r, [/net.*local/, /monthly\s*net\s*local/]));
      const skills = pickField(r, [/skill/, /keyword/, /match/, /req/]) || dom;
      const deadline = pickField(r, [/deadline/, /due/, /closing/, /date/]) || "Rolling";
      const link = pickField(r, [/application\s*link/, /apply\s*url/, /apply\s*link/, /^url$/, /^link$/, /portal/, /apply/]) || "https://euraxess.ec.europa.eu";
      const labUrl = pickField(r, [/lab\s*website/, /lab\s*url/, /lab\s*site/, /group\s*website/, /website/]) || "";
      const instUrl = pickField(r, [/institute\s*website/, /institute\s*url/, /university\s*url/, /university\s*website/, /institution\s*url/, /org\s*url/]) || "";
      const email = pickField(r, [/email/, /e-mail/, /contact\s*mail/]) || "";
      const status = pickField(r, [/status/, /stage/]) || "Discovered";
      const disc = pickField(r, [/discovered/]) || today;
      const lvlRaw = pickField(r, [/level/, /track/, /degree/]).toLowerCase();
      const level =
        lvlRaw.includes("phd") ? "PhD" :
        lvlRaw.includes("master") ? "Masters" :
        lvlRaw.includes("bachelor") || lvlRaw.includes("undergrad") ? "Bachelors" :
        lvlRaw.includes("faculty") || lvlRaw.includes("prof") ? "Faculty" :
        lvlRaw.includes("startup") ? "Startups" :
        lvlRaw.includes("indust") || lvlRaw.includes("pharma") ? "Industry" :
        lvlRaw.includes("postdoc") ? "Postdoc" : defaultLevel;

      const netInr = netInrRaw > 1000 ? netInrRaw : (netInrRaw > 0 && netInrRaw < 50 ? Math.round(netInrRaw * 100000) : 0);
      return {
        id: "imp_" + Date.now() + "_" + i + "_" + Math.random().toString(36).slice(2, 6),
        level,
        dateDiscovered: disc,
        dateIncorporated: today,
        positionTitle: title,
        institution: inst,
        piOrLab: pi,
        location: loc,
        country: loc.split(",").pop().trim(),
        countryCode: "",
        researchDomain: dom,
        sourcePlatform: src,
        currency: "INR",
        currencySymbol: "₹",
        statedGrossSalary: grossRaw,
        grossAnnualLocal: grossInrRaw || (netInr * 12),
        taxDeductionPct: taxPct,
        monthlyNetLocal: netLocal || netInr,
        monthlyGrossInr: grossInrRaw > 0 ? Math.round(grossInrRaw / (grossInrRaw > 1000000 ? 12 : 1)) : netInr,
        monthlyNetInr: netInr,
        matchingSkills: skills,
        applicationDeadline: deadline,
        applicationLink: link,
        labWebsite: labUrl,
        instituteWebsite: instUrl,
        contactEmail: email,
        applicationStatus: status,
        coverLetterUrlOrPath: pickField(r, [/cover\s*letter/]),
        driveFolderUrlOrPath: pickField(r, [/drive\s*folder/]),
        notes: "",
        bookmarked: false,
      };
    }).filter(Boolean);
  }

  window.FellowLiftImport = { parseDelimited, parseXlsx, rowsToPositions, unzipEntries };
})();
