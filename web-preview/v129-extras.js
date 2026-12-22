/* FellowLift v1.29.0 (draft-29) — Lab Recommendations, Interactive Network Map & GitHub Auto-Updater */
(function () {
  const CURRENT_VERSION = "1.35.0";
  const CURRENT_DRAFT = "draft-35";
  const DEFAULT_REPO = "Ankur-gitbit/FellowLift-App";
  const esc = (s) => String(s ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");

  function parseSemver(v) {
    const m = String(v || "").replace(/^v/i, "").match(/(\d+)\.(\d+)(?:\.(\d+))?/);
    if (!m) return [0, 0, 0];
    return [Number(m[1]), Number(m[2]), Number(m[3] || 0)];
  }
  function compareVersions(a, b) {
    const pa = parseSemver(a), pb = parseSemver(b);
    for (let i = 0; i < 3; i++) {
      if (pa[i] !== pb[i]) return pa[i] > pb[i] ? 1 : -1;
    }
    return 0;
  }

  function labLinksFor(lab) {
    const cleanPi = String(lab.piName || "").replace(/Prof\.\s*Dr\.\s*|Prof\.\s*|Dr\.\s*/gi, "").split("/")[0].trim();
    const qFull = encodeURIComponent(`${cleanPi} ${lab.institution || ""}`.trim());
    const qPi = encodeURIComponent(cleanPi || lab.name || "");
    const inst = lab.instituteUrl || lab.websiteUrl || "";
    return {
      cleanPi,
      email: lab.email || "",
      labUrl: lab.websiteUrl || "",
      instUrl: inst,
      gMaps: `https://maps.google.com/?q=${lab.lat},${lab.lon}`,
      aMaps: `https://maps.apple.com/?ll=${lab.lat},${lab.lon}&q=${encodeURIComponent(lab.institution || lab.name || "Lab")}`,
      scholar: `https://scholar.google.com/scholar?q=${qFull}`,
      pubmed: `https://pubmed.ncbi.nlm.nih.gov/?term=${qPi}`,
      orcid: `https://orcid.org/orcid-search/search?searchQuery=${qPi}`,
      openalex: `https://openalex.org/authors?page=1&filter=display_name.search:${qPi}`,
      linkedin: `https://www.linkedin.com/search/results/people/?keywords=${qFull}`,
      xSearch: `https://x.com/search?q=${qPi}`,
    };
  }

  function renderLabInfoBlock(lab, countryFlag) {
    const lk = labLinksFor(lab);
    return `<div class="exp-panel" style="gap:5px;">
      <div class="kv"><span>PI / Lead</span><span>${esc(lab.piName || "—")}</span></div>
      <div class="kv"><span>Institute</span><span>${esc(lab.institution || "—")}</span></div>
      <div class="kv"><span>Location</span><span>${countryFlag ? countryFlag + " " : ""}${esc(lab.city || "—")} (${esc(lab.countryCode || "")})</span></div>
      <div class="kv"><span>GPS Coords</span><span class="mono">${Number(lab.lat || 0).toFixed(3)}, ${Number(lab.lon || 0).toFixed(3)}</span></div>
      ${lk.email ? `<div class="kv" style="align-items:center;">
        <span>Accession Email</span>
        <span style="display:flex;align-items:center;gap:4px;flex-wrap:wrap;justify-content:flex-end;">
          <a href="mailto:${esc(lk.email)}" style="color:var(--cyan);font-size:9.5px;text-decoration:none;" class="mono">${esc(lk.email)}</a>
          <button class="chip on" data-copy-email="${esc(lk.email)}" style="padding:1px 6px;font-size:8px;">Copy</button>
        </span>
      </div>` : ""}
      ${(lab.domains || []).length ? `<div class="kv"><span>Domains</span><span>${esc(lab.domains.join(", "))}</span></div>` : ""}
      ${(lab.skills || []).length ? `<div class="kv"><span>Skills / Methods</span><span>${esc(lab.skills.join(", "))}</span></div>` : ""}
      ${lab.openStatus ? `<div class="kv"><span>Status</span><span>${esc(lab.openStatus)}</span></div>` : ""}
      ${lab.highlights ? `<div style="font-size:9.5px;color:var(--tx2);padding-top:2px;">${esc(lab.highlights)}</div>` : ""}
      <div style="font-size:8.5px;font-weight:800;color:var(--cyan);margin-top:3px;">WEBSITES &amp; MAPS</div>
      <div class="row" style="gap:4px;">
        ${lk.email ? `<a class="chip em" href="mailto:${esc(lk.email)}" style="text-decoration:none;font-size:9px;">✉ Email PI</a>` : ""}
        ${lk.labUrl ? `<a class="chip on" href="${esc(lk.labUrl)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:9px;">Lab Website ↗</a>` : ""}
        ${lk.instUrl ? `<a class="chip" href="${esc(lk.instUrl)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:9px;">Institute Site ↗</a>` : ""}
        <a class="chip" href="${esc(lk.gMaps)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:9px;">Google Maps ↗</a>
        <a class="chip" href="${esc(lk.aMaps)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:9px;">Apple Maps ↗</a>
      </div>
      <div style="font-size:8.5px;font-weight:800;color:var(--amb);margin-top:3px;">MORE ABOUT THIS LAB</div>
      <div class="row" style="gap:4px;">
        <a class="chip" href="${esc(lk.scholar)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:8.5px;">Google Scholar ↗</a>
        <a class="chip" href="${esc(lk.pubmed)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:8.5px;">PubMed ↗</a>
        <a class="chip" href="${esc(lk.orcid)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:8.5px;">ORCID ↗</a>
        <a class="chip" href="${esc(lk.openalex)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:8.5px;">OpenAlex ↗</a>
        <a class="chip" href="${esc(lk.linkedin)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:8.5px;">LinkedIn ↗</a>
        <a class="chip" href="${esc(lk.xSearch)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:8.5px;">X / Twitter ↗</a>
      </div>
    </div>`;
  }

  function isPortableProgram(p) {
    const txt = `${p.name || ""} ${p.funder || ""} ${p.category || ""} ${p.countryCode || ""}`.toLowerCase();
    return /embo|hfsp|msca|marie|human frontier|portable|global|eu\b/.test(txt);
  }

  function scoreLabsForProgram(prog, labs) {
    if (!Array.isArray(labs)) return [];
    const tags = (prog.domainTags || []).map((t) => String(t).trim().toLowerCase()).filter(Boolean);
    const portable = isPortableProgram(prog);
    const progText = `${prog.name || ""} ${prog.funder || ""} ${prog.notes || ""} ${tags.join(" ")}`.toLowerCase();

    return labs.map((lab) => {
      const sameCountry = lab.countryCode === prog.countryCode;
      const labHay = `${(lab.domains || []).join(" ")} ${(lab.skills || []).join(" ")} ${lab.highlights || ""} ${lab.name || ""} ${lab.institution || ""}`.toLowerCase();
      const matchedTags = [];
      let score = sameCountry ? 54 : (portable ? 44 : 26);

      tags.forEach((t) => {
        const core = t.split("/")[0].trim();
        if (core.length >= 3 && labHay.includes(core)) {
          score += 9;
          matchedTags.push(t);
        }
      });

      (lab.domains || []).forEach((d) => {
        const core = String(d).toLowerCase().split("/")[0].trim();
        if (core.length >= 4 && progText.includes(core) && !matchedTags.some((x) => x.includes(core))) {
          score += 6;
          matchedTags.push(d);
        }
      });

      if (/open/i.test(lab.openStatus || "")) score += 6;
      else if (/cold inquiry/i.test(lab.openStatus || "")) score += 3;

      return {
        lab,
        sameCountry,
        matchedTags: [...new Set(matchedTags)].slice(0, 5),
        score: Math.min(99, Math.max(30, Math.round(score))),
      };
    }).sort((a, b) => {
      if (b.sameCountry !== a.sameCountry && !portable) return b.sameCountry ? 1 : -1;
      return b.score - a.score;
    });
  }

  function renderLabRecommendationsModal(root, ctx) {
    const { prog, labs, countries, onOpenMap, onVisit, onClose } = ctx;
    const allScored = scoreLabsForProgram(prog, labs);
    const byCode = Object.fromEntries((countries || []).map((c) => [c.code, c]));
    const portable = isPortableProgram(prog);
    let countryOnly = !portable && allScored.some((x) => x.sameCountry);
    let openOnly = false;
    let query = "";
    const expanded = new Set();

    function draw() {
      const ql = query.trim().toLowerCase();
      const list = allScored.filter((item) => {
        if (countryOnly && !item.sameCountry) return false;
        if (openOnly && !/open/i.test(item.lab.openStatus || "")) return false;
        if (ql) {
          const hay = `${item.lab.name} ${item.lab.piName} ${item.lab.institution} ${item.lab.city} ${(item.lab.domains || []).join(" ")} ${(item.lab.skills || []).join(" ")}`.toLowerCase();
          if (!hay.includes(ql)) return false;
        }
        return true;
      });
      const localCount = allScored.filter((x) => x.sameCountry).length;

      root.classList.remove("hidden");
      root.innerHTML = `<div class="modal" style="max-width:780px;">
        <div class="row-sb" style="align-items:flex-start;">
          <div style="min-width:0;flex:1;">
            <div class="tag" style="color:var(--cyan);display:inline-block;">🔬 Lab Recommendations • ${portable ? "Portable Fellowship" : esc(prog.countryName || prog.countryCode)}</div>
            <h3 style="margin:4px 0 0;">${esc(prog.name)}</h3>
            <div style="font-size:10px;color:var(--tx2);">${esc(prog.funder || "")} • ${localCount} labs in ${esc(prog.countryName || prog.countryCode)} • ${allScored.length} global labs scored</div>
          </div>
          <button class="ibtn" id="lrmClose">✕</button>
        </div>

        <div class="row" style="margin-top:8px;">
          <button class="chip ${countryOnly ? "on" : ""}" id="lrmScopeC">${esc(prog.countryCode)} Only (${localCount})</button>
          <button class="chip ${!countryOnly ? "on" : ""}" id="lrmScopeAll">All Global (${allScored.length})</button>
          <button class="chip ${openOnly ? "em" : ""}" id="lrmOpenOnly">${openOnly ? "✓ " : ""}Open Positions</button>
          <button class="chip on" id="lrmMapBtn">🗺 View on Map</button>
        </div>
        <input id="lrmSearch" placeholder="Filter by PI, institute, city, domain or skill…" value="${esc(query)}" style="width:100%;margin-top:7px;" />

        <div class="grid" style="margin-top:9px;gap:7px;max-height:54dvh;overflow-y:auto;">
          ${list.length ? list.map((item) => {
            const l = item.lab;
            const c = byCode[l.countryCode];
            const isExp = expanded.has(l.id);
            const scoreCol = item.score >= 82 ? "var(--em)" : (item.score >= 66 ? "var(--cyan)" : "var(--amb)");
            return `<div class="card" style="background:var(--elev);padding:9px 11px;border-color:${isExp ? "var(--cyan)" : "var(--bdr)"};">
              <div class="row-sb expand-tap" data-lrexp="${l.id}" style="align-items:flex-start;">
                <div style="min-width:0;flex:1;">
                  <div style="font-weight:800;font-size:12px;">${isExp ? "▾" : "▸"} ${esc(l.name)}</div>
                  <div style="font-size:10px;color:var(--tx2);">${esc(l.piName)} • ${esc(l.institution)}</div>
                  <div style="font-size:9.5px;color:var(--tx3);">${c ? c.flag + " " : ""}${esc(l.city)} (${esc(l.countryCode)}) • ${esc(l.openStatus)}</div>
                </div>
                <div style="text-align:right;">
                  <div style="font-weight:900;font-size:14px;color:${scoreCol};">${item.score}%</div>
                  <div style="font-size:8px;color:var(--tx3);">FIT</div>
                </div>
              </div>
              ${item.matchedTags.length ? `<div class="row" style="margin-top:5px;gap:4px;">${item.matchedTags.map((t) => `<span class="tag" style="background:var(--cyan-d);color:var(--cyan);font-size:8.5px;">${esc(t)}</span>`).join("")}</div>` : ""}
              ${isExp ? renderLabInfoBlock(l, c ? c.flag : "") : `<div style="font-size:9px;color:var(--tx3);margin-top:4px;">${l.email ? "✉ " + esc(l.email) + " • " : ""}Tap to expand websites, institute &amp; Scholar links</div>`}
            </div>`;
          }).join("") : `<div class="card" style="text-align:center;color:var(--tx2);">No matching labs for current filters. Try switching to <b>All Global</b>.</div>`}
        </div>
      </div>`;

      root.querySelector("#lrmClose").onclick = onClose;
      root.querySelector("#lrmScopeC").onclick = () => { countryOnly = true; draw(); };
      root.querySelector("#lrmScopeAll").onclick = () => { countryOnly = false; draw(); };
      root.querySelector("#lrmOpenOnly").onclick = () => { openOnly = !openOnly; draw(); };
      root.querySelector("#lrmMapBtn").onclick = () => onOpenMap();
      const inp = root.querySelector("#lrmSearch");
      inp.oninput = (e) => { query = e.target.value; draw(); const ni = root.querySelector("#lrmSearch"); ni.focus(); ni.setSelectionRange(query.length, query.length); };
      root.querySelectorAll("[data-lrexp]").forEach((el) => el.onclick = () => {
        const id = el.dataset.lrexp;
        if (expanded.has(id)) expanded.delete(id);
        else {
          expanded.add(id);
          const found = allScored.find((x) => x.lab.id === id);
          if (found && onVisit) onVisit({ kind: "Lab", id: found.lab.id, title: found.lab.name, sub: `${found.lab.piName} • ${found.lab.city}`, tab: "map" });
        }
        draw();
      });
    }
    draw();
  }

  function renderInteractiveNetworkModal(root, ctx) {
    const { V, DS, state, onOpenLabsForProg, onOpenMap, onClose } = ctx;
    let activeFilter = "All";
    let showAllNodes = false;
    let query = "";
    let selId = null;
    let zoom = 1.0, panX = 0, panY = 0;

    const W = 900, H = 560, CX = W / 2, CY = H / 2;

    function buildGraph() {
      const nodes = [], edges = [];
      const addNode = (n) => nodes.push(n);

      const coreDomains = [
        "DNA Nanotech", "Mechanobiology", "Cell Biology", "Cancer Biology",
        "Organoids", "Super-Res/Cryo-EM", "Tissue Regeneration", "Biophysics",
      ];
      coreDomains.forEach((d, i) => {
        const ang = (i / coreDomains.length) * Math.PI * 2 - Math.PI / 2;
        addNode({
          id: "dom_" + d, kind: "Domain", label: d, sub: "Core Research Theme",
          x: CX + Math.cos(ang) * 98, y: CY + Math.sin(ang) * 82, col: "#E8C15A", r: 14,
        });
      });

      const countries = (DS.countries || []).filter((c) => c.code !== "IND");
      countries.forEach((c, i) => {
        const ang = (i / countries.length) * Math.PI * 2;
        addNode({
          id: "cty_" + c.code, kind: "Country", label: `${c.flag} ${c.shortName}`,
          sub: `${c.name} • Ecosystem ${c.ecosystemScore}`, code: c.code,
          x: CX + Math.cos(ang) * 185, y: CY + Math.sin(ang) * 150, col: "#A78BFA", r: 10.5,
        });
      });

      const labList = showAllNodes ? (V.labs || []) : (V.labs || []).slice(0, 22);
      labList.forEach((l, i) => {
        const ang = (i / Math.max(1, labList.length)) * Math.PI * 2 + 0.12;
        const rad = showAllNodes ? (245 + (i % 2) * 30) : 240;
        addNode({
          id: l.id, kind: "Lab",
          label: l.piName.replace(/Prof\.\s*Dr\.\s*|Prof\.\s*/i, "").split("/")[0].trim(),
          sub: `${l.name} • ${l.institution} (${l.city})`,
          url: l.websiteUrl, raw: l,
          x: CX + Math.cos(ang) * rad, y: CY + Math.sin(ang) * (rad * 0.72), col: "#22D3EE", r: 8.5,
        });
        edges.push({ a: l.id, b: "cty_" + l.countryCode, kind: "loc" });
        (l.domains || []).forEach((d) => {
          const hit = coreDomains.find((cd) => cd.toLowerCase().includes(d.toLowerCase().split("/")[0].trim()) || d.toLowerCase().includes(cd.toLowerCase().split("/")[0].trim()));
          if (hit) edges.push({ a: "dom_" + hit, b: l.id, kind: "theme" });
        });
      });

      const allProgs = (DS.programs || []).concat(state.extraFellowships || []);
      const progList = showAllNodes ? allProgs : allProgs.slice(0, 24);
      progList.forEach((p, i) => {
        const ang = (i / Math.max(1, progList.length)) * Math.PI * 2 + 0.25;
        const rad = showAllNodes ? (350 + (i % 2) * 35) : 325;
        addNode({
          id: "prog_" + p.id, kind: "Fellowship",
          label: p.name.split(" ")[0] + " (" + p.countryCode + ")",
          sub: `${p.name} • ${p.funder}`,
          url: p.url, raw: p,
          x: CX + Math.cos(ang) * rad, y: CY + Math.sin(ang) * (rad * 0.68), col: "#34D399", r: 7.5,
        });
        edges.push({ a: "prog_" + p.id, b: "cty_" + p.countryCode, kind: "loc" });
        (p.domainTags || []).forEach((t) => {
          const hit = coreDomains.find((cd) => t.toLowerCase().includes(cd.toLowerCase().split("/")[0].trim()));
          if (hit) edges.push({ a: "dom_" + hit, b: "prog_" + p.id, kind: "theme" });
        });
      });

      const posList = (state.positions || []).slice(0, showAllNodes ? 40 : 12);
      posList.forEach((p, i) => {
        const ang = (i / Math.max(1, posList.length)) * Math.PI * 2;
        addNode({
          id: "pos_" + p.id, kind: "Position",
          label: p.positionTitle.slice(0, 14),
          sub: `${p.positionTitle} • ${p.institution} (${p.level})`,
          url: p.applicationLink, raw: p,
          x: CX + Math.cos(ang) * 410, y: CY + Math.sin(ang) * 245, col: "#FB7185", r: 7,
        });
        if (p.countryCode) edges.push({ a: "pos_" + p.id, b: "cty_" + p.countryCode, kind: "loc" });
        const hay = `${p.researchDomain || ""} ${p.matchingSkills || ""}`.toLowerCase();
        coreDomains.forEach((cd) => {
          if (hay.includes(cd.toLowerCase().split("/")[0].trim())) edges.push({ a: "dom_" + cd, b: "pos_" + p.id, kind: "theme" });
        });
      });

      return { nodes, edges };
    }

    function draw() {
      const { nodes, edges } = buildGraph();
      const byId = Object.fromEntries(nodes.map((n) => [n.id, n]));
      const ql = query.trim().toLowerCase();
      const showNode = (n) => activeFilter === "All" || n.kind === activeFilter;

      const connected = new Set();
      if (selId && byId[selId]) {
        connected.add(selId);
        edges.forEach((e) => {
          if (e.a === selId) connected.add(e.b);
          if (e.b === selId) connected.add(e.a);
        });
      }
      const searchMatches = ql ? new Set(nodes.filter((n) => `${n.label} ${n.sub || ""} ${n.kind}`.toLowerCase().includes(ql)).map((n) => n.id)) : null;

      const vw = W / zoom, vh = H / zoom;
      const vx = Math.max(-200, Math.min(W - vw + 200, (W - vw) / 2 - panX));
      const vy = Math.max(-160, Math.min(H - vh + 160, (H - vh) / 2 - panY));
      const selNode = selId ? byId[selId] : null;

      root.classList.remove("hidden");
      root.innerHTML = `<div class="modal" style="max-width:860px;">
        <div class="row-sb">
          <div>
            <h3 style="margin:0;">🕸 Interactive Research Network Map</h3>
            <div style="font-size:10px;color:var(--tx2);">${nodes.length} nodes • ${edges.length} links • Zoom ${zoom.toFixed(1)}× • Drag to pan, tap node to explore</div>
          </div>
          <button class="ibtn" id="nwClose">✕</button>
        </div>

        <div class="row" style="margin-top:7px;gap:5px;">
          <input id="nwSearch" placeholder="Find theme, PI, lab, country or fellowship…" value="${esc(query)}" style="flex:1;min-width:150px;padding:6px 8px;font-size:11px;" />
          <button class="chip ${showAllNodes ? "amb" : ""}" id="nwDensity">${showAllNodes ? "Full Graph" : "Focused"} (${showAllNodes ? "All" : "Top"})</button>
          <button class="chip" id="nwZIn">＋</button>
          <button class="chip" id="nwZOut">−</button>
          <button class="chip" id="nwReset">Reset</button>
        </div>

        <div class="row hscroll" style="flex-wrap:nowrap;margin-top:6px;gap:4px;">
          ${["All", "Domain", "Country", "Lab", "Fellowship", "Position"].map((f) => `<button class="chip ${activeFilter === f ? "on" : ""}" data-nwf="${f}">${f}</button>`).join("")}
          ${selId ? `<button class="chip cor" id="nwClr">Clear Selection</button>` : ""}
        </div>

        <div style="margin-top:7px;border-radius:12px;overflow:hidden;border:1px solid var(--bdr);background:#070d1a;touch-action:none;">
          <svg id="nwSvg" viewBox="${vx} ${vy} ${vw} ${vh}" style="width:100%;height:340px;display:block;cursor:grab;">
            ${edges.map((e) => {
              const A = byId[e.a], B = byId[e.b];
              if (!A || !B || (!showNode(A) && !showNode(B))) return "";
              const isHi = selId ? (e.a === selId || e.b === selId) : (searchMatches ? (searchMatches.has(e.a) || searchMatches.has(e.b)) : true);
              const stroke = e.kind === "loc" ? "#A78BFA" : "#22D3EE";
              return `<line x1="${A.x}" y1="${A.y}" x2="${B.x}" y2="${B.y}" stroke="${isHi ? stroke : "#334155"}" stroke-opacity="${selId ? (isHi ? 0.78 : 0.08) : (isHi ? 0.34 : 0.08)}" stroke-width="${(isHi && selId ? 1.8 : 0.9) / Math.sqrt(zoom)}"/>`;
            }).join("")}
            ${nodes.filter(showNode).map((n) => {
              let op = 1.0;
              if (selId && !connected.has(n.id)) op = 0.16;
              else if (searchMatches && !searchMatches.has(n.id)) op = 0.18;
              const isSel = n.id === selId;
              const r = (isSel ? n.r + 3.5 : n.r) / Math.pow(zoom, 0.3);
              const fontSz = (n.kind === "Domain" ? 9.5 : 7.8) / Math.pow(zoom, 0.3);
              return `<g class="nw-nd" data-nid="${esc(n.id)}" style="cursor:pointer;opacity:${op};">
                ${isSel ? `<circle cx="${n.x}" cy="${n.y}" r="${r + 5}" fill="${n.col}" fill-opacity="0.28"/>` : ""}
                <circle cx="${n.x}" cy="${n.y}" r="${r}" fill="${n.col}" stroke="#06121A" stroke-width="1.2"/>
                <text x="${n.x}" y="${n.y + r + 9}" text-anchor="middle" fill="#EDF2F9" font-size="${fontSz}" font-weight="${isSel || n.kind === "Domain" ? "800" : "600"}">${esc(n.label.slice(0, 18))}</text>
              </g>`;
            }).join("")}
          </svg>
        </div>

        <div class="card" style="background:var(--elev);margin-top:8px;padding:9px 11px;">
          ${selNode ? `
            <div class="row-sb" style="align-items:flex-start;">
              <div style="min-width:0;flex:1;">
                <div style="font-size:9.5px;font-weight:800;color:${selNode.col};">${selNode.kind.toUpperCase()} • ${connected.size - 1} direct connections</div>
                <div style="font-weight:800;font-size:12.5px;">${esc(selNode.sub || selNode.label)}</div>
                ${selNode.kind === "Lab" && selNode.raw ? `<div style="margin-top:5px;">${renderLabInfoBlock(selNode.raw, "")}</div>` : ""}
              </div>
              <div class="row">
                <button class="chip" id="nwCenter">Center</button>
                ${selNode.kind === "Fellowship" && selNode.raw ? `<button class="chip em" id="nwLabs">🔬 Labs</button>` : ""}
                ${selNode.kind === "Lab" ? `<button class="chip on" id="nwMap">🗺 Map</button>` : ""}
                ${selNode.url && selNode.kind !== "Lab" ? `<a class="chip on" href="${esc(selNode.url)}" target="_blank" rel="noopener" style="text-decoration:none;">Portal ↗</a>` : ""}
              </div>
            </div>
          ` : `<div style="font-size:10px;color:var(--tx2);"><b style="color:#E8C15A;">● Themes</b> &nbsp;<b style="color:#A78BFA;">● Countries</b> &nbsp;<b style="color:#22D3EE;">● Labs/PIs</b> &nbsp;<b style="color:#34D399;">● Fellowships</b> &nbsp;<b style="color:#FB7185;">● Positions</b> — Tap any node to trace links!</div>`}
        </div>
      </div>`;

      root.querySelector("#nwClose").onclick = onClose;
      root.querySelector("#nwDensity").onclick = () => { showAllNodes = !showAllNodes; draw(); };
      root.querySelector("#nwZIn").onclick = () => { zoom = Math.min(4.0, zoom * 1.35); draw(); };
      root.querySelector("#nwZOut").onclick = () => { zoom = Math.max(0.55, zoom / 1.35); draw(); };
      root.querySelector("#nwReset").onclick = () => { zoom = 1.0; panX = 0; panY = 0; selId = null; query = ""; draw(); };
      if (root.querySelector("#nwClr")) root.querySelector("#nwClr").onclick = () => { selId = null; draw(); };
      if (root.querySelector("#nwCenter") && selNode) root.querySelector("#nwCenter").onclick = () => { panX = CX - selNode.x; panY = CY - selNode.y; zoom = Math.max(1.5, zoom); draw(); };
      if (root.querySelector("#nwLabs") && selNode?.raw) root.querySelector("#nwLabs").onclick = () => onOpenLabsForProg(selNode.raw);
      if (root.querySelector("#nwMap")) root.querySelector("#nwMap").onclick = () => onOpenMap();

      const inp = root.querySelector("#nwSearch");
      inp.oninput = (e) => { query = e.target.value; draw(); const ni = root.querySelector("#nwSearch"); ni.focus(); ni.setSelectionRange(query.length, query.length); };
      root.querySelectorAll("[data-nwf]").forEach((el) => el.onclick = () => { activeFilter = el.dataset.nwf; draw(); });
      root.querySelectorAll(".nw-nd").forEach((el) => el.onclick = (e) => { e.stopPropagation(); selId = el.dataset.nid; draw(); });

      const svg = root.querySelector("#nwSvg");
      let drag = null;
      svg.onpointerdown = (e) => { drag = { x: e.clientX, y: e.clientY, px: panX, py: panY, moved: false }; };
      svg.onpointermove = (e) => {
        if (!drag) return;
        const dx = e.clientX - drag.x, dy = e.clientY - drag.y;
        if (Math.hypot(dx, dy) > 4) drag.moved = true;
        panX = drag.px + (dx * (W / svg.clientWidth)) / zoom;
        panY = drag.py + (dy * (H / svg.clientHeight)) / zoom;
      };
      svg.onpointerup = () => { if (drag && drag.moved) { drag = null; draw(); } else drag = null; };
      svg.onwheel = (e) => { e.preventDefault(); zoom = Math.min(4.0, Math.max(0.55, zoom * (e.deltaY < 0 ? 1.15 : 0.87))); draw(); };
    }
    draw();
  }

  async function checkGithubUpdates(state) {
    const repo = (state.githubRepo || DEFAULT_REPO).trim();
    const token = (state.githubToken || "").trim();
    const url = `https://api.github.com/repos/${repo}/releases/latest`;
    const headers = { Accept: "application/vnd.github+json" };
    if (token) headers.Authorization = `Bearer ${token}`;

    try {
      const res = await fetch(url, { headers });
      if (res.status === 404 || res.status === 401 || res.status === 403) {
        return {
          ok: false,
          repo,
          checkedAt: new Date().toISOString(),
          status: res.status,
          htmlUrl: `https://github.com/${repo}/releases`,
          error: token
            ? `GitHub returned HTTP ${res.status}. Verify token has 'repo' read scope.`
            : `Repo appears private (HTTP ${res.status}). Add a read-only GitHub Token below for automatic API checks, or open Releases in browser.`,
        };
      }
      if (!res.ok) throw new Error("HTTP " + res.status);
      const data = await res.json();
      const latestTag = data.tag_name || data.name || "";
      const isNewer = compareVersions(latestTag, CURRENT_VERSION) > 0;
      return {
        ok: true,
        repo,
        checkedAt: new Date().toISOString(),
        latestTag,
        latestVersion: latestTag.replace(/^v/i, ""),
        isNewer,
        name: data.name || latestTag,
        body: String(data.body || "").slice(0, 700),
        htmlUrl: data.html_url || `https://github.com/${repo}/releases`,
        publishedAt: data.published_at || "",
        assets: (data.assets || []).map((a) => ({ name: a.name, size: a.size, url: a.browser_download_url })),
      };
    } catch (err) {
      return {
        ok: false,
        repo,
        checkedAt: new Date().toISOString(),
        htmlUrl: `https://github.com/${repo}/releases`,
        error: "Network/CORS check failed: " + (err?.message || "offline"),
      };
    }
  }

  function renderSettingsModal(root, ctx) {
    const { state, save, toast, onToggleTheme, onFontChange, onExportBackup, onResetAll, onClose } = ctx;
    let checking = false;

    function draw() {
      const upd = state.lastUpdateCheck || null;
      const repo = state.githubRepo || DEFAULT_REPO;
      root.classList.remove("hidden");
      root.innerHTML = `<div class="modal" style="max-width:680px;">
        <div class="row-sb">
          <div>
            <h3 style="margin:0;">⚙ Settings & Auto-Update</h3>
            <div style="font-size:10px;color:var(--tx2);">FellowLift v${CURRENT_VERSION} (${CURRENT_DRAFT}) • <b style="color:var(--cyan);">made by- Ankur Singh</b></div>
          </div>
          <button class="ibtn" id="stClose">✕</button>
        </div>

        <div class="card" style="background:var(--elev);margin-top:10px;display:grid;gap:8px;">
          <div class="row-sb">
            <span class="sec-h" style="margin:0;">🚀 Automatic GitHub Updates</span>
            <span class="tag" style="color:${upd?.isNewer ? "var(--em)" : "var(--cyan)"};">v${CURRENT_VERSION}</span>
          </div>
          <div class="row-sb">
            <label style="font-size:10.5px;display:flex;align-items:center;gap:6px;cursor:pointer;">
              <input type="checkbox" class="chk" id="stAutoUpd" ${state.autoCheckUpdates !== false ? "checked" : ""} />
              Auto-check GitHub on launch
            </label>
            <select id="stUpdInt" style="font-size:10.5px;padding:4px 7px;">
              ${["On Launch", "Daily", "Weekly", "Manual"].map((o) => `<option ${(state.updateInterval || "Daily") === o ? "selected" : ""}>${o}</option>`).join("")}
            </select>
          </div>
          <input id="stRepo" value="${esc(repo)}" placeholder="owner/repo (e.g. Ankur-gitbit/FellowLift-App)" style="width:100%;font-size:11px;" />
          <input id="stToken" type="password" value="${esc(state.githubToken || "")}" placeholder="Optional GitHub token (needed for private repo checks)" style="width:100%;font-size:11px;" />
          <div style="font-size:9px;color:var(--tx3);">Token is stored locally on this device only (never transmitted anywhere except api.github.com).</div>

          <div class="row">
            <button class="btn em" id="stCheckNow" ${checking ? "disabled" : ""}>${checking ? "⏳ Checking…" : "↻ Check GitHub Releases Now"}</button>
            <a class="btn out" href="https://github.com/${esc(repo)}/releases" target="_blank" rel="noopener" style="text-decoration:none;">Open Releases ↗</a>
          </div>

          ${upd ? `<div class="card" style="background:var(--bg);padding:9px 10px;border-color:${upd.ok ? (upd.isNewer ? "var(--em)" : "var(--cyan)") : "var(--amb)"};">
            ${upd.ok ? `
              <div class="row-sb">
                <b style="color:${upd.isNewer ? "var(--em)" : "var(--cyan)"};font-size:11.5px;">${upd.isNewer ? `🎉 Update Available: ${esc(upd.latestTag)}` : `✅ Up to Date (${esc(upd.latestTag)})`}</b>
                <span style="font-size:8.5px;color:var(--tx3);">${new Date(upd.checkedAt).toLocaleString()}</span>
              </div>
              ${upd.body ? `<div style="font-size:9.5px;color:var(--tx2);margin-top:5px;white-space:pre-wrap;max-height:110px;overflow-y:auto;">${esc(upd.body)}</div>` : ""}
              ${(upd.assets || []).length ? `<div class="row" style="margin-top:7px;gap:5px;">
                ${upd.assets.map((a) => `<a class="chip on" href="${esc(a.url)}" target="_blank" rel="noopener" style="text-decoration:none;">⬇ ${esc(a.name)}</a>`).join("")}
              </div>` : ""}
            ` : `
              <div style="font-size:10px;color:var(--amb);font-weight:700;">${esc(upd.error)}</div>
              <div style="font-size:9px;color:var(--tx3);margin-top:3px;">Checked: ${new Date(upd.checkedAt).toLocaleString()}</div>
            `}
          </div>` : `<div style="font-size:9.5px;color:var(--tx3);">No update check run yet. Tap <b>↻ Check GitHub Releases Now</b>.</div>`}
        </div>

        <div class="card" style="background:var(--elev);margin-top:9px;display:grid;gap:8px;">
          <div class="sec-h" style="margin:0;">Display & Storage Preferences</div>
          <div class="row-sb">
            <span style="font-size:11px;">Appearance</span>
            <button class="chip on" id="stTheme">${state.light ? "☀ Light Mode" : "🌙 Dark Mode"}</button>
          </div>
          <div style="display:grid;gap:6px;">
            <div class="row-sb">
              <label for="stFontRange" style="font-size:0.78rem;font-weight:700;">Text Size (<span id="stFontVal">${state.fontSize}</span>px • 14–32px)</label>
              <div class="row"><button class="chip" id="stFDown" aria-label="Decrease text size">A−</button><button class="chip" id="stFReset">16px</button><button class="chip" id="stFUp" aria-label="Increase text size">A+</button></div>
            </div>
            <input type="range" id="stFontRange" min="14" max="32" step="1" value="${state.fontSize}" style="width:100%;accent-color:var(--cyan);" />
            <div id="stFontPreview" style="padding:8px 10px;border-radius:8px;background:var(--bg);border:1px solid var(--bdr);font-size:${state.fontSize}px;line-height:1.4;">
              Live preview: EMBO Postdoctoral Fellowship — Net ₹3.38L/mo • Deadline 31d
            </div>
          </div>
          <div class="row">
            <button class="btn out" id="stFeedback" style="color:var(--em);">💬 Suggestion / Feedback (GitHub)</button>
            <button class="btn out" id="stBackup">💾 Export Timestamped Backup</button>
            <button class="btn out" id="stReset" style="color:var(--cor);">↺ Reset App Data</button>
          </div>
        </div>
      </div>`;

      root.querySelector("#stClose").onclick = onClose;
      root.querySelector("#stAutoUpd").onchange = (e) => { state.autoCheckUpdates = e.target.checked; save(); toast("Auto-update check " + (state.autoCheckUpdates ? "ON" : "OFF")); };
      root.querySelector("#stUpdInt").onchange = (e) => { state.updateInterval = e.target.value; save(); };
      root.querySelector("#stRepo").onchange = (e) => { state.githubRepo = e.target.value.trim() || DEFAULT_REPO; save(); };
      root.querySelector("#stToken").onchange = (e) => { state.githubToken = e.target.value.trim(); save(); toast("GitHub token saved locally."); };
      root.querySelector("#stCheckNow").onclick = async () => {
        state.githubRepo = root.querySelector("#stRepo").value.trim() || DEFAULT_REPO;
        state.githubToken = root.querySelector("#stToken").value.trim();
        save();
        checking = true; draw();
        const res = await checkGithubUpdates(state);
        state.lastUpdateCheck = res; save();
        checking = false; draw();
        if (res.ok) toast(res.isNewer ? `Update available: ${res.latestTag}!` : `You're up to date (${res.latestTag})`);
        else toast("Could not fetch latest release — see details.");
      };
      root.querySelector("#stTheme").onclick = () => { onToggleTheme(); draw(); };
      root.querySelector("#stFDown").onclick = () => { onFontChange(-2); draw(); };
      root.querySelector("#stFUp").onclick = () => { onFontChange(2); draw(); };
      root.querySelector("#stFReset").onclick = () => { if (ctx.onFontSet) ctx.onFontSet(16); else onFontChange(16 - state.fontSize); draw(); };
      root.querySelector("#stFontRange").oninput = (e) => {
        const px = Number(e.target.value);
        if (ctx.onFontSet) ctx.onFontSet(px);
        const valEl = root.querySelector("#stFontVal");
        const prevEl = root.querySelector("#stFontPreview");
        if (valEl) valEl.textContent = String(px);
        if (prevEl) prevEl.style.fontSize = `${px}px`;
      };
      root.querySelector("#stFeedback").onclick = () => { if (ctx.onOpenFeedback) ctx.onOpenFeedback(); };
      root.querySelector("#stBackup").onclick = onExportBackup;
      root.querySelector("#stReset").onclick = () => {
        if (confirm("Reset all locally tracked positions, bookmarks & settings back to brand-new clean state?")) {
          onResetAll(); onClose();
        }
      };
    }
    draw();
  }

  function positionLinksFor(pos, labs) {
    const cleanPi = String(pos.piOrLab || "").replace(/Prof\.\s*Dr\.\s*|Prof\.\s*|Dr\.\s*/gi, "").split("/")[0].trim();
    const inst = String(pos.institution || "").trim();
    const loc = String(pos.location || "").trim();
    // Try matching curated lab directory for verified URLs & email!
    const matchedLab = (labs || []).find((l) =>
      (cleanPi && cleanPi.length >= 4 && (l.piName || "").toLowerCase().includes(cleanPi.toLowerCase().split(" ").pop())) ||
      (inst && inst.length >= 4 && (l.institution || "").toLowerCase().includes(inst.toLowerCase().split(" ")[0]))
    );
    const qLab = encodeURIComponent(`${cleanPi} ${inst} lab website`.trim());
    const qInst = encodeURIComponent(`${inst} official website`.trim());
    const qFull = encodeURIComponent(`${cleanPi} ${inst}`.trim());
    const qPi = encodeURIComponent(cleanPi || inst || pos.positionTitle || "");
    const qLoc = encodeURIComponent(`${inst} ${loc}`.trim());
    return {
      email: pos.contactEmail || matchedLab?.email || "",
      applyUrl: pos.applicationLink || "",
      labUrl: pos.labWebsite || matchedLab?.websiteUrl || `https://www.google.com/search?q=${qLab}`,
      labIsSearch: !(pos.labWebsite || matchedLab?.websiteUrl),
      instUrl: pos.instituteWebsite || matchedLab?.instituteUrl || `https://www.google.com/search?q=${qInst}`,
      instIsSearch: !(pos.instituteWebsite || matchedLab?.instituteUrl),
      gMaps: matchedLab ? `https://maps.google.com/?q=${matchedLab.lat},${matchedLab.lon}` : `https://maps.google.com/?q=${qLoc}`,
      scholar: `https://scholar.google.com/scholar?q=${qFull}`,
      pubmed: `https://pubmed.ncbi.nlm.nih.gov/?term=${qPi}`,
      orcid: `https://orcid.org/orcid-search/search?searchQuery=${qPi}`,
      linkedin: `https://www.linkedin.com/search/results/people/?keywords=${qFull}`,
      xSearch: `https://x.com/search?q=${qPi}`,
    };
  }

  async function submitFeedbackToGithub(state, category, title, message) {
    const repo = (state.githubRepo || DEFAULT_REPO).trim();
    const token = (state.githubToken || "").trim();
    const now = new Date();
    const utc = now.toISOString();
    const ist = new Intl.DateTimeFormat("en-CA", {
      timeZone: "Asia/Kolkata", year: "numeric", month: "2-digit", day: "2-digit",
      hour: "2-digit", minute: "2-digit", second: "2-digit", hour12: false,
    }).format(now).replace(",", "") + " IST";
    const platform = (navigator.platform || "Web") + " • " + (navigator.userAgent || "").slice(0, 60);
    const fullTitle = `[${category}] ${(title || "App Feedback").trim()} (${ist})`;
    const body = `### ${category}\n\n${message.trim()}\n\n---\n- **Timestamp (IST):** \`${ist}\`\n- **Timestamp (UTC):** \`${utc}\`\n- **App Version:** \`FellowLift v${CURRENT_VERSION} (${CURRENT_DRAFT})\`\n- **Platform:** \`${platform}\`\n`;
    const prefilledUrl = `https://github.com/${repo}/issues/new?title=${encodeURIComponent(fullTitle)}&body=${encodeURIComponent(body)}`;

    let status = "Opened on GitHub";
    let issueUrl = prefilledUrl;
    let postedViaApi = false;
    let note = "Opening pre-filled GitHub Issue with timestamp!";

    if (token) {
      try {
        const res = await fetch(`https://api.github.com/repos/${repo}/issues`, {
          method: "POST",
          headers: {
            Accept: "application/vnd.github+json",
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({
            title: fullTitle,
            body,
            labels: ["feedback", category.toLowerCase().replace(/\s+/g, "-")],
          }),
        });
        if (res.ok) {
          const j = await res.json();
          postedViaApi = true;
          status = `GitHub Issue #${j.number} ✓`;
          issueUrl = j.html_url || prefilledUrl;
          note = `Posted directly to ${repo} as ${status}!`;
        } else {
          status = `Opened on GitHub (HTTP ${res.status})`;
        }
      } catch (_) {
        status = "Opened on GitHub (offline)";
      }
    }

    const entry = {
      id: "fb_" + Date.now(),
      category,
      title: (title || category).trim(),
      message: message.trim(),
      timestampUtc: utc,
      timestampIst: ist,
      appVersion: `v${CURRENT_VERSION} (${CURRENT_DRAFT})`,
      status,
      githubUrl: issueUrl,
    };
    state.feedbackHistory = [entry].concat(state.feedbackHistory || []).slice(0, 40);
    return { entry, postedViaApi, note };
  }

  function renderFeedbackModal(root, ctx) {
    const { state, save, toast, onClose } = ctx;
    const cats = ["Suggestion", "Feature Request", "Bug Report", "Data Issue", "General"];
    let category = "Suggestion", title = "", message = "", sending = false;
    const repo = (state.githubRepo || DEFAULT_REPO).trim();

    function draw() {
      const hist = state.feedbackHistory || [];
      const previewIst = new Intl.DateTimeFormat("en-CA", {
        timeZone: "Asia/Kolkata", year: "numeric", month: "2-digit", day: "2-digit",
        hour: "2-digit", minute: "2-digit", second: "2-digit", hour12: false,
      }).format(new Date()).replace(",", "") + " IST";
      root.classList.remove("hidden");
      root.innerHTML = `<div class="modal" style="max-width:640px;">
        <div class="row-sb">
          <div>
            <h3 style="margin:0;">💬 Suggestion &amp; Feedback</h3>
            <div style="font-size:10px;color:var(--cyan);">made by- Ankur Singh • Routed to ${esc(repo)} with timestamps</div>
          </div>
          <button class="ibtn" id="fbClose">✕</button>
        </div>
        <div class="row hscroll" style="flex-wrap:nowrap;margin-top:8px;gap:5px;">
          ${cats.map((c) => `<button class="chip ${category===c?"on":""}" data-fbcat="${c}">${c}</button>`).join("")}
        </div>
        <div class="grid" style="margin-top:8px;gap:7px;">
          <input id="fbTitle" placeholder="Short title (e.g. Add salary breakdown chart)" value="${esc(title)}" />
          <textarea id="fbMsg" placeholder="Describe your suggestion, feature request, or bug report…" style="height:90px;">${esc(message)}</textarea>
          <div class="mono" style="font-size:8.5px;color:var(--tx3);">Timestamp: ${previewIst} • ${(state.githubToken||"").trim() ? "Direct GitHub API POST enabled" : "Opens pre-filled GitHub Issue"}</div>
          <div class="row">
            <a class="btn out" href="https://github.com/${esc(repo)}/issues" target="_blank" rel="noopener" style="text-decoration:none;flex:0.9;justify-content:center;">Issues ↗</a>
            <button class="btn em" id="fbSend" ${sending?"disabled":""} style="flex:1.4;justify-content:center;">${sending ? "Sending…" : "Send to GitHub Repo"}</button>
          </div>
        </div>
        <div style="margin-top:11px;border-top:1px solid var(--bdr);padding-top:9px;">
          <div style="font-size:9.5px;font-weight:800;color:var(--amb);margin-bottom:6px;">SUBMITTED HISTORY (${hist.length})</div>
          <div class="grid" style="gap:5px;max-height:170px;overflow-y:auto;">
            ${hist.length ? hist.map((e) => `<a href="${esc(e.githubUrl)}" target="_blank" rel="noopener" class="card" style="background:var(--elev);padding:8px 10px;text-decoration:none;">
              <div class="row-sb"><b style="font-size:10.5px;color:var(--tx);">[${esc(e.category)}] ${esc(e.title)}</b><span style="font-size:8px;color:var(--em);font-weight:800;">${esc(e.status)}</span></div>
              <div style="font-size:9.5px;color:var(--tx2);margin-top:2px;">${esc(e.message.slice(0,120))}</div>
              <div class="mono" style="font-size:8px;color:var(--tx3);margin-top:2px;">${esc(e.timestampIst)} • ${esc(e.appVersion)}</div>
            </a>`).join("") : `<div style="font-size:10px;color:var(--tx3);">No feedback submitted yet.</div>`}
          </div>
        </div>
      </div>`;
      root.querySelector("#fbClose").onclick = onClose;
      root.querySelectorAll("[data-fbcat]").forEach((el) => el.onclick = () => {
        title = root.querySelector("#fbTitle").value;
        message = root.querySelector("#fbMsg").value;
        category = el.dataset.fbcat; draw();
      });
      root.querySelector("#fbTitle").oninput = (e) => { title = e.target.value; };
      root.querySelector("#fbMsg").oninput = (e) => { message = e.target.value; };
      root.querySelector("#fbSend").onclick = async () => {
        title = root.querySelector("#fbTitle").value;
        message = root.querySelector("#fbMsg").value;
        if (message.trim().length < 4) return toast("Please enter your suggestion or feedback first.");
        sending = true; draw();
        const res = await submitFeedbackToGithub(state, category, title, message);
        save(); sending = false; title = ""; message = "";
        toast(res.note);
        if (!res.postedViaApi) window.open(res.entry.githubUrl, "_blank", "noopener");
        draw();
      };
    }
    draw();
  }

  window.FLV129 = {
    CURRENT_VERSION, CURRENT_DRAFT, DEFAULT_REPO,
    compareVersions, isPortableProgram, scoreLabsForProgram,
    labLinksFor, positionLinksFor, renderLabInfoBlock,
    renderLabRecommendationsModal, renderInteractiveNetworkModal,
    checkGithubUpdates, renderSettingsModal,
    submitFeedbackToGithub, renderFeedbackModal,
  };
})();
