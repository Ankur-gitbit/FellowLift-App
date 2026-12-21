/**
 * FellowLift pure-JS OOXML .xlsx generator (zero external dependencies).
 * Writes uncompressed (STORE) ZIP with valid OOXML XML files that open natively
 * in Microsoft Excel, Apple Numbers, LibreOffice Calc, and Google Sheets.
 *
 * Color coding:
 *  - Header: Midnight Navy (#0B1930) fill, bold white text
 *  - Outdated rows: RED font (#C62828) on soft red fill (#FFEBEE)
 *  - Upcoming rows: BLACK font (#000000) on white / light-slate zebra fill
 *  - Salary heatmap: 11-step GREEN (highest) -> YELLOW (mid) -> RED (lowest)
 */
(function (global) {
  function crc32(buf) {
    let c = -1;
    for (let i = 0; i < buf.length; i++) {
      c = (c >>> 8) ^ CRC_TABLE[(c ^ buf[i]) & 0xff];
    }
    return (c ^ -1) >>> 0;
  }
  const CRC_TABLE = new Uint32Array(256);
  for (let i = 0; i < 256; i++) {
    let c = i;
    for (let k = 0; k < 8; k++) c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
    CRC_TABLE[i] = c >>> 0;
  }

  function strToBytes(s) {
    return new TextEncoder().encode(s);
  }

  function makeZip(entries) {
    const locals = [];
    const centrals = [];
    let offset = 0;

    for (const e of entries) {
      const nameBytes = strToBytes(e.name);
      const dataBytes = typeof e.data === "string" ? strToBytes(e.data) : e.data;
      const crc = crc32(dataBytes);
      const sz = dataBytes.length;

      const lh = new Uint8Array(30 + nameBytes.length);
      const lv = new DataView(lh.buffer);
      lv.setUint32(0, 0x04034b50, true);
      lv.setUint16(4, 20, true);
      lv.setUint16(6, 0, true);
      lv.setUint16(8, 0, true); // STORE
      lv.setUint16(10, 0, true);
      lv.setUint16(12, 0, true);
      lv.setUint32(14, crc, true);
      lv.setUint32(18, sz, true);
      lv.setUint32(22, sz, true);
      lv.setUint16(26, nameBytes.length, true);
      lv.setUint16(28, 0, true);
      lh.set(nameBytes, 30);
      locals.push(lh, dataBytes);

      const ch = new Uint8Array(46 + nameBytes.length);
      const cv = new DataView(ch.buffer);
      cv.setUint32(0, 0x02014b50, true);
      cv.setUint16(4, 20, true);
      cv.setUint16(6, 20, true);
      cv.setUint16(8, 0, true);
      cv.setUint16(10, 0, true);
      cv.setUint16(12, 0, true);
      cv.setUint16(14, 0, true);
      cv.setUint32(16, crc, true);
      cv.setUint32(20, sz, true);
      cv.setUint32(24, sz, true);
      cv.setUint16(28, nameBytes.length, true);
      cv.setUint16(30, 0, true);
      cv.setUint16(32, 0, true);
      cv.setUint16(34, 0, true);
      cv.setUint16(36, 0, true);
      cv.setUint32(38, 0, true);
      cv.setUint32(42, offset, true);
      ch.set(nameBytes, 46);
      centrals.push(ch);

      offset += lh.length + dataBytes.length;
    }

    const centralSize = centrals.reduce((a, b) => a + b.length, 0);
    const eocd = new Uint8Array(22);
    const ev = new DataView(eocd.buffer);
    ev.setUint32(0, 0x06054b50, true);
    ev.setUint16(4, 0, true);
    ev.setUint16(6, 0, true);
    ev.setUint16(8, entries.length, true);
    ev.setUint16(10, entries.length, true);
    ev.setUint32(12, centralSize, true);
    ev.setUint32(16, offset, true);
    ev.setUint16(20, 0, true);

    const totalLen = offset + centralSize + eocd.length;
    const out = new Uint8Array(totalLen);
    let pos = 0;
    for (const part of locals) { out.set(part, pos); pos += part.length; }
    for (const part of centrals) { out.set(part, pos); pos += part.length; }
    out.set(eocd, pos);
    return out;
  }

  function lerp(a, b, t) {
    return Math.max(0, Math.min(255, Math.round(a + (b - a) * t)));
  }
  function hex2(n) { return n.toString(16).toUpperCase().padStart(2, "0"); }

  const SALARY_SCALE = [];
  for (let step = 0; step <= 10; step++) {
    const t = step / 10;
    let bg, fg;
    if (t <= 0.5) {
      const k = t / 0.5;
      bg = hex2(lerp(0xff, 0xff, k)) + hex2(lerp(0xcd, 0xf5, k)) + hex2(lerp(0xd2, 0x9d, k));
      fg = hex2(lerp(0x9a, 0x6d, k)) + hex2(lerp(0x00, 0x4c, k)) + hex2(lerp(0x07, 0x00, k));
    } else {
      const k = (t - 0.5) / 0.5;
      bg = hex2(lerp(0xff, 0xa5, k)) + hex2(lerp(0xf5, 0xd6, k)) + hex2(lerp(0x9d, 0xa7, k));
      fg = hex2(lerp(0x6d, 0x1b, k)) + hex2(lerp(0x4c, 0x5e, k)) + hex2(lerp(0x00, 0x20, k));
    }
    SALARY_SCALE.push({ bg, fg });
  }

  function salaryBucket(val, minSal, maxSal) {
    if (!val || val <= 0 || maxSal <= 0) return null;
    if (maxSal <= minSal) return 5;
    return Math.max(0, Math.min(10, Math.round(((val - minSal) / (maxSal - minSal)) * 10)));
  }

  function salaryCssPair(val, minSal, maxSal) {
    const b = salaryBucket(val, minSal, maxSal);
    if (b === null) return null;
    return { bg: "#" + SALARY_SCALE[b].bg, fg: "#" + SALARY_SCALE[b].fg };
  }

  function colLetter(idx) {
    let n = idx + 1, s = "";
    while (n > 0) {
      const r = (n - 1) % 26;
      s = String.fromCharCode(65 + r) + s;
      n = Math.floor((n - 1) / 26);
    }
    return s;
  }

  function escXml(raw) {
    return String(raw ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;").replace(/'/g, "&apos;");
  }

  function buildStylesXml() {
    let fonts = `<fonts count="${3 + SALARY_SCALE.length}">` +
      `<font><sz val="10"/><color rgb="FF000000"/><name val="Calibri"/></font>` +
      `<font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>` +
      `<font><b/><sz val="10"/><color rgb="FFC62828"/><name val="Calibri"/></font>`;
    for (const c of SALARY_SCALE) fonts += `<font><b/><sz val="10"/><color rgb="FF${c.fg}"/><name val="Calibri"/></font>`;
    fonts += `</fonts>`;

    let fills = `<fills count="${5 + SALARY_SCALE.length}">` +
      `<fill><patternFill patternType="none"/></fill>` +
      `<fill><patternFill patternType="gray125"/></fill>` +
      `<fill><patternFill patternType="solid"><fgColor rgb="FF0B1930"/></patternFill></fill>` +
      `<fill><patternFill patternType="solid"><fgColor rgb="FFF8FAFC"/></patternFill></fill>` +
      `<fill><patternFill patternType="solid"><fgColor rgb="FFFFEBEE"/></patternFill></fill>`;
    for (const c of SALARY_SCALE) fills += `<fill><patternFill patternType="solid"><fgColor rgb="FF${c.bg}"/></patternFill></fill>`;
    fills += `</fills>`;

    const borders = `<borders count="2"><border><left/><right/><top/><bottom/><diagonal/></border>` +
      `<border><left style="thin"><color rgb="FFD0D7DE"/></left><right style="thin"><color rgb="FFD0D7DE"/></right>` +
      `<top style="thin"><color rgb="FFD0D7DE"/></top><bottom style="thin"><color rgb="FFD0D7DE"/></bottom><diagonal/></border></borders>`;

    let xfs = `<cellXfs count="${5 + SALARY_SCALE.length}">` +
      `<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>` +
      `<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>` +
      `<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>` +
      `<xf numFmtId="0" fontId="0" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>` +
      `<xf numFmtId="0" fontId="2" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>`;
    for (let i = 0; i < SALARY_SCALE.length; i++) {
      xfs += `<xf numFmtId="0" fontId="${3 + i}" fillId="${5 + i}" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" horizontal="center"/></xf>`;
    }
    xfs += `</cellXfs>`;

    return `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
      `<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">${fonts}${fills}${borders}` +
      `<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>${xfs}</styleSheet>`;
  }

  function buildSheetXml(sheet) {
    const widths = (sheet.widths || sheet.headers.map(h => Math.max(12, Math.min(34, h.length + 8))))
      .map((w, i) => `<col min="${i + 1}" max="${i + 1}" width="${w}" customWidth="1"/>`).join("");
    let xml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
      `<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">` +
      `<sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>` +
      `<cols>${widths}</cols><sheetData><row r="1" ht="24" customHeight="1">`;
    sheet.headers.forEach((h, c) => {
      xml += `<c r="${colLetter(c)}1" t="inlineStr" s="1"><is><t xml:space="preserve">${escXml(h)}</t></is></c>`;
    });
    xml += `</row>`;
    sheet.rows.forEach((row, rIdx) => {
      const rNum = rIdx + 2;
      xml += `<row r="${rNum}">`;
      row.forEach((cell, cIdx) => {
        xml += `<c r="${colLetter(cIdx)}${rNum}" t="inlineStr" s="${cell.style}"><is><t xml:space="preserve">${escXml(cell.text)}</t></is></c>`;
      });
      xml += `</row>`;
    });
    return xml + `</sheetData></worksheet>`;
  }

  function buildXlsxBytes(sheets) {
    const overrides = sheets.map((_, i) =>
      `<Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>`
    ).join("");
    const contentTypes = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
      `<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">` +
      `<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>` +
      `<Default Extension="xml" ContentType="application/xml"/>` +
      `<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>` +
      `<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>${overrides}</Types>`;
    const rootRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
      `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
      `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>`;
    const wbSheets = sheets.map((s, i) =>
      `<sheet name="${escXml(s.name.slice(0, 31))}" sheetId="${i + 1}" r:id="rId${i + 1}"/>`
    ).join("");
    const workbook = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
      `<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>${wbSheets}</sheets></workbook>`;
    const wbRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
      `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
      sheets.map((_, i) => `<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>`).join("") +
      `<Relationship Id="rId${sheets.length + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>`;

    const entries = [
      { name: "[Content_Types].xml", data: contentTypes },
      { name: "_rels/.rels", data: rootRels },
      { name: "xl/workbook.xml", data: workbook },
      { name: "xl/_rels/workbook.xml.rels", data: wbRels },
      { name: "xl/styles.xml", data: buildStylesXml() },
      ...sheets.map((s, i) => ({ name: `xl/worksheets/sheet${i + 1}.xml`, data: buildSheetXml(s) })),
    ];
    return makeZip(entries);
  }

  global.FellowLiftXlsx = {
    buildXlsxBytes,
    salaryBucket,
    salaryCssPair,
    SALARY_SCALE,
  };
})(window);
