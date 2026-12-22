/* FellowLift v1.28.0 (draft-28) — Feature Parity Modules for iPhone & MacBook Edition */
(function () {
  const esc = (s) => String(s ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
  const VAULT_KEY = "fellowlift_sync_vault_v1";

  function backupTimestamp(d = new Date()) {
    const p = (n) => String(n).padStart(2, "0");
    return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}_${p(d.getHours())}-${p(d.getMinutes())}-${p(d.getSeconds())}`;
  }

  function haversineKm(lat1, lon1, lat2, lon2) {
    const R = 6371.0;
    const toRad = (v) => (v * Math.PI) / 180;
    const dLat = toRad(lat2 - lat1);
    const dLon = toRad(lon2 - lon1);
    const s1 = Math.sin(dLat / 2) ** 2;
    const s2 = Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2;
    return 2 * R * Math.asin(Math.sqrt(Math.min(1, Math.max(0, s1 + s2))));
  }

  function scoreLabFit(lab, person) {
    const hay = `${(lab.domains || []).join(" ")} ${(lab.skills || []).join(" ")} ${lab.highlights || ""} ${lab.name} ${lab.institution}`.toLowerCase();
    const toks = `${person.domains || ""},${person.skills || ""}`
      .split(/[,;\n]/)
      .map((t) => t.trim().toLowerCase())
      .filter((t) => t.length >= 2);
    const uniq = [...new Set(toks)];
    if (!uniq.length) return 72;
    let hits = 0;
    uniq.forEach((t) => {
      if (hay.includes(t) || t.split(" ").some((w) => w.length >= 4 && hay.includes(w))) hits++;
    });
    const ratio = hits / Math.min(8, uniq.length);
    return Math.min(99, Math.max(45, Math.round(50 + ratio * 48)));
  }

  function typicalSalaryInr(country, level) {
    const baseGross = (country.stats?.avgGrossAnnualInr || 4200000) / 12;
    const mult =
      level === "Faculty" ? 1.9 :
      level === "Industry" ? 1.55 :
      level === "Startups" ? 1.35 :
      level === "Postdoc" ? 1.0 :
      level === "PhD" ? 0.62 :
      level === "Masters" ? 0.30 : 0.25;
    const gross = baseGross * mult;
    const taxMult = Math.min(0.98, Math.max(0.45, 1 - (country.typicalPostdocTaxPct || 20) / 100));
    return { gross, net: gross * taxMult };
  }

  function computeCouples(cfg, DS, V, fxMap) {
    const byCode = Object.fromEntries(DS.countries.map((c) => [c.code, c]));
    const labs = V.labs || [];
    const results = [];
    for (let i = 0; i < labs.length; i++) {
      const a = labs[i];
      const country = byCode[a.countryCode];
      if (!country) continue;
      const fx = fxMap[country.currency] || country.fxToInr || 1;
      const fitA = scoreLabFit(a, cfg.partnerA);
      for (let j = i; j < labs.length; j++) {
        const b = labs[j];
        if (b.countryCode !== a.countryCode) continue;
        const isSameLab = a.id === b.id || (a.piName || "").toLowerCase() === (b.piName || "").toLowerCase();
        if (cfg.allowSameLab === false && isSameLab) continue;
        const distKm = haversineKm(a.lat, a.lon, b.lat, b.lon);
        const sameCity = distKm <= 15 || (a.city || "").toLowerCase() === (b.city || "").toLowerCase();
        if (cfg.sameCityOnly && !sameCity) continue;
        if (cfg.maxDistanceKm < 500 && distKm > cfg.maxDistanceKm) continue;
        const fitB = scoreLabFit(b, cfg.partnerB);
        const sA = typicalSalaryInr(country, cfg.partnerA.level);
        const sB = typicalSalaryInr(country, cfg.partnerB.level);
        const singleLiving = (country.avgLivingCostLocalMo || 1500) * fx;
        const sharedLiving = singleLiving * 1.38;
        const apartLiving = singleLiving * 2.0;
        const netSum = sA.net + sB.net;
        const savings = netSum - sharedLiving;
        const coLivingBonus = apartLiving - sharedLiving;
        const distScore = distKm <= 5 ? 100 : distKm <= 15 ? 93 : distKm <= 35 ? 82 : distKm <= 75 ? 66 : distKm <= 150 ? 48 : 25;
        const incomeScore = Math.min(100, Math.max(10, (savings / 700000) * 100));
        const fitScore = (fitA + fitB) / 2;
        const visa = (V.visaFriendliness && V.visaFriendliness[country.code]) || { score: 75, note: "Verify partner / dependent work permit rules" };
        const bias = Math.min(100, Math.max(0, Number(cfg.incomeBiasPct) || 50)) / 100;
        const jointScore = Math.min(100, Math.max(0, Math.round(distScore * (1 - bias) * 0.48 + incomeScore * bias * 0.48 + fitScore * 0.36 + visa.score * 0.16)));
        results.push({
          id: `${a.id}__${b.id}`, labA: a, labB: b,
          countryCode: country.code, countryName: country.name, countryFlag: country.flag,
          distanceKm: distKm, sameCity, fitA, fitB,
          combinedNetInrMo: netSum, sharedLivingInrMo: sharedLiving,
          singleApartInrMo: apartLiving,
          combinedSavingsInrMo: savings, coLivingBonusInrMo: coLivingBonus,
          taxPct: country.typicalPostdocTaxPct || 0,
          visaScore: visa.score, visaNote: visa.note, jointScore,
        });
      }
    }
    if (cfg.sortBy === "Net Savings") results.sort((x, y) => y.combinedSavingsInrMo - x.combinedSavingsInrMo);
    else if (cfg.sortBy === "Shortest Distance") results.sort((x, y) => x.distanceKm - y.distanceKm);
    else if (cfg.sortBy === "Lowest Tax") results.sort((x, y) => x.taxPct - y.taxPct);
    else results.sort((x, y) => y.jointScore - x.jointScore);
    return results.slice(0, 30);
  }

  function loadVault() {
    try {
      const arr = JSON.parse(localStorage.getItem(VAULT_KEY) || "[]");
      return Array.isArray(arr) ? arr : [];
    } catch (_) { return []; }
  }
  function saveVault(arr) {
    try { localStorage.setItem(VAULT_KEY, JSON.stringify(arr.slice(0, 10))); } catch (_) {}
  }

  function mergeStates(local, remote) {
    const out = Object.assign({}, local);
    const mergeById = (a = [], b = []) => {
      const map = new Map();
      [...b, ...a].forEach((item) => {
        if (!item || !item.id) return;
        const prev = map.get(item.id);
        if (!prev) map.set(item.id, item);
        else map.set(item.id, Object.assign({}, prev, item));
      });
      return Array.from(map.values());
    };
    const posBefore = (local.positions || []).length;
    const felBefore = (local.extraFellowships || []).length;
    out.positions = mergeById(local.positions, remote.positions);
    out.extraFellowships = mergeById(local.extraFellowships, remote.extraFellowships);
    out.sources = mergeById(local.sources, remote.sources);
    out.recentlyVisited = mergeById(local.recentlyVisited, remote.recentlyVisited).slice(0, 20);
    out.trackers = Object.assign({}, remote.trackers || {}, local.trackers || {});
    out.compareKeys = [...new Set([...(local.compareKeys || []), ...(remote.compareKeys || [])])].slice(0, 10);
    out.fx = Object.assign({}, remote.fx || {}, local.fx || {});
    out.lastSyncedAt = new Date().toISOString();
    return {
      merged: out,
      addedPos: out.positions.length - posBefore,
      addedFel: out.extraFellowships.length - felBefore,
    };
  }

  function renderInfographicsHtml(progs, countries, fx, daysUntil, inrL) {
    const intl = countries.filter((c) => c.code !== "IND").slice(0, 8);
    const maxNet = Math.max(1, ...intl.map((c) => c.stats?.avgNetMonthlyInr || 1));
    const bars = intl.map((c) => {
      const net = c.stats?.avgNetMonthlyInr || 0;
      const liv = (c.avgLivingCostLocalMo || 1500) * (fx[c.currency] || c.fxToInr || 1);
      const sav = Math.max(0, net - liv);
      const livPct = Math.min(100, (liv / maxNet) * 100);
      const savPct = Math.min(100 - livPct, (sav / maxNet) * 100);
      return `<div style="display:grid;grid-template-columns:58px 1fr 56px;gap:6px;align-items:center;font-size:10px;">
        <span style="font-weight:700;">${c.flag} ${c.shortName}</span>
        <div style="height:12px;background:var(--hdr);border-radius:4px;overflow:hidden;display:flex;">
          <div style="width:${livPct}%;background:var(--amb);" title="Living Cost"></div>
          <div style="width:${savPct}%;background:var(--em);" title="Est. Savings"></div>
        </div>
        <span class="mono" style="text-align:right;color:var(--cyan);">${inrL(net)}</span>
      </div>`;
    }).join("");

    const ringItems = intl.slice(0, 4).map((c) => {
      const ppp = c.stats?.avgPppEquivIndiaInrMo || 50000;
      const pct = Math.min(100, Math.round((ppp / 120000) * 100));
      const r = 18, circ = 2 * Math.PI * r, dash = (pct / 100) * circ;
      return `<div style="text-align:center;flex:1;min-width:68px;">
        <svg width="46" height="46" viewBox="0 0 46 46">
          <circle cx="23" cy="23" r="${r}" fill="none" stroke="var(--hdr)" stroke-width="5"/>
          <circle cx="23" cy="23" r="${r}" fill="none" stroke="var(--vio)" stroke-width="5" stroke-dasharray="${dash} ${circ}" transform="rotate(-90 23 23)" stroke-linecap="round"/>
          <text x="23" y="26" text-anchor="middle" fill="var(--tx)" font-size="9" font-weight="800">${pct}%</text>
        </svg>
        <div style="font-size:9px;font-weight:700;">${c.flag} ${c.shortName}</div>
        <div class="mono" style="font-size:8.5px;color:var(--tx3);">${inrL(ppp)}</div>
      </div>`;
    }).join("");

    const u30 = progs.filter((p) => { const d = daysUntil(p.deadlineDate); return d !== null && d >= 0 && d <= 30; }).length;
    const u90 = progs.filter((p) => { const d = daysUntil(p.deadlineDate); return d !== null && d > 30 && d <= 90; }).length;
    const uLater = progs.filter((p) => { const d = daysUntil(p.deadlineDate); return d !== null && d > 90; }).length;
    const uRoll = progs.filter((p) => daysUntil(p.deadlineDate) === null).length;
    const tot = Math.max(1, u30 + u90 + uLater + uRoll);

    const dots = intl.map((c) => {
      const tx = Math.min(92, Math.max(8, ((c.typicalPostdocTaxPct || 20) / 50) * 100));
      const eco = Math.min(88, Math.max(12, 100 - ((c.ecosystemScore || 75) - 55) * 2.0));
      return `<g>
        <circle cx="${tx * 2.6}" cy="${eco * 0.9}" r="7" fill="var(--cyan)" fill-opacity="0.72" stroke="var(--bg)" stroke-width="1"/>
        <text x="${tx * 2.6}" y="${eco * 0.9 + 2.5}" text-anchor="middle" font-size="7" font-weight="800" fill="#06121A">${c.code.slice(0,2)}</text>
      </g>`;
    }).join("");

    return `<div class="grid" style="gap:10px;">
      <div>
        <div style="font-size:10px;font-weight:800;color:var(--tx2);margin-bottom:5px;">Net Income Split: <span style="color:var(--amb);">■ Living</span> • <span style="color:var(--em);">■ Est. Savings</span></div>
        <div class="grid" style="gap:4px;">${bars}</div>
      </div>
      <div>
        <div style="font-size:10px;font-weight:800;color:var(--tx2);margin-bottom:4px;">PPP Purchasing Power Ring Gauges (vs ₹1.2L India anchor)</div>
        <div style="display:flex;justify-content:space-around;gap:6px;flex-wrap:wrap;">${ringItems}</div>
      </div>
      <div>
        <div style="font-size:10px;font-weight:800;color:var(--tx2);margin-bottom:4px;">Tax % (X) × Research Ecosystem Score (Y)</div>
        <svg viewBox="0 0 280 96" style="width:100%;height:96px;background:var(--elev);border-radius:9px;border:1px solid var(--bdr);">
          <line x1="18" y1="84" x2="268" y2="84" stroke="var(--bdr)" stroke-width="1"/>
          <line x1="18" y1="10" x2="18" y2="84" stroke="var(--bdr)" stroke-width="1"/>
          <text x="142" y="94" text-anchor="middle" font-size="7.5" fill="var(--tx3)">Lower Tax % ← → Higher Tax %</text>
          ${dots}
        </svg>
      </div>
      <div>
        <div style="font-size:10px;font-weight:800;color:var(--tx2);margin-bottom:4px;">Deadline Urgency Distribution (${u30} ≤30d • ${u90} 31–90d • ${uLater} >90d • ${uRoll} Rolling)</div>
        <div style="display:flex;height:14px;border-radius:6px;overflow:hidden;background:var(--hdr);">
          <div style="width:${(u30/tot)*100}%;background:var(--cor);"></div>
          <div style="width:${(u90/tot)*100}%;background:var(--amb);"></div>
          <div style="width:${(uLater/tot)*100}%;background:var(--em);"></div>
          <div style="width:${(uRoll/tot)*100}%;background:var(--cyan);"></div>
        </div>
      </div>
    </div>`;
  }

  function renderMapModal(root, ctx) {
    const { V, state, onClose, onVisit } = ctx;
    let layer = state.mapLayer || "Vector";
    let zoom = 1.0, panX = 0, panY = 0, selected = null;
    const coupleArc = ctx.couplePair || null;

    const points = [];
    (V.labs || []).forEach((l) => {
      points.push({ id: l.id, kind: "Lab", title: l.name, sub: `${l.piName} • ${l.institution}`, city: l.city, cc: l.countryCode, lat: l.lat, lon: l.lon, url: l.websiteUrl, extra: l.openStatus, desc: l.highlights, rawLab: l });
    });
    (state.positions || []).forEach((p) => {
      const cPt = V.countryCenters[p.countryCode] || V.countryCenters[p.country] || { lat: 30, lon: 10 };
      const hash = Array.from(String(p.id)).reduce((a, ch) => a + ch.charCodeAt(0), 0);
      const jLat = ((hash % 7) - 3) * 0.45, jLon = (((hash >> 2) % 7) - 3) * 0.55;
      points.push({ id: p.id, kind: "Position", title: p.positionTitle, sub: `${p.piOrLab} • ${p.institution}`, city: p.location, cc: p.countryCode || "ALL", lat: cPt.lat + jLat, lon: cPt.lon + jLon, url: p.applicationLink, extra: p.level, desc: p.matchingSkills });
    });

    const W = 720, H = 370;
    const proj = (lat, lon) => ({ x: ((lon + 180) / 360) * W, y: ((90 - lat) / 180) * H });

    function buildClusters() {
      const thresh = Math.max(10, 56 / zoom);
      const clusters = [];
      points.forEach((pt) => {
        const xy = proj(pt.lat, pt.lon);
        let hit = null;
        for (const c of clusters) { if (Math.hypot(c.x - xy.x, c.y - xy.y) < thresh) { hit = c; break; } }
        if (hit) {
          hit.items.push(pt);
          hit.x = hit.items.reduce((s, p) => s + proj(p.lat, p.lon).x, 0) / hit.items.length;
          hit.y = hit.items.reduce((s, p) => s + proj(p.lat, p.lon).y, 0) / hit.items.length;
        } else clusters.push({ x: xy.x, y: xy.y, items: [pt] });
      });
      return clusters;
    }

    function layerBg() {
      if (layer === "Satellite") return { bg: "#071a2b", land: "#1f422b", grid: "rgba(255,255,255,0.08)" };
      if (layer === "Topography") return { bg: "#18242e", land: "#3b4735", grid: "rgba(232,193,90,0.16)" };
      if (layer === "Traffic") return { bg: "#12131d", land: "#24283b", grid: "rgba(251,113,133,0.14)" };
      return { bg: "#091322", land: "#16263d", grid: "rgba(34,211,238,0.12)" };
    }

    const landPolys = [
      "M65,70 L165,65 L205,110 L175,160 L140,175 L105,145 Z",
      "M168,185 L220,195 L238,245 L205,315 L178,285 L162,225 Z",
      "M335,62 L415,58 L435,105 L385,122 L340,112 Z",
      "M342,126 L422,128 L442,205 L408,272 L372,265 L350,205 L334,158 Z",
      "M422,55 L585,62 L615,130 L565,175 L505,185 L445,155 L428,110 Z",
      "M555,222 L628,225 L638,275 L585,288 L548,262 Z",
    ];

    function draw() {
      const th = layerBg(), clusters = buildClusters();
      const vw = W / zoom, vh = H / zoom;
      const vx = Math.max(0, Math.min(W - vw, (W - vw) / 2 - panX));
      const vy = Math.max(0, Math.min(H - vh, (H - vh) / 2 - panY));
      const trafficArcs = layer === "Traffic"
        ? `<path d="M195,105 Q310,60 390,92" fill="none" stroke="#FB7185" stroke-width="1.6" stroke-dasharray="4 3" opacity="0.7"/>
           <path d="M390,92 Q475,110 538,165" fill="none" stroke="#FBBF24" stroke-width="1.6" stroke-dasharray="4 3" opacity="0.7"/>
           <path d="M538,165 Q595,140 618,125" fill="none" stroke="#34D399" stroke-width="1.6" stroke-dasharray="4 3" opacity="0.7"/>` : "";
      const cArcSvg = coupleArc ? (() => {
        const a = proj(coupleArc.labA.lat, coupleArc.labA.lon), b = proj(coupleArc.labB.lat, coupleArc.labB.lon);
        return `<line x1="${a.x}" y1="${a.y}" x2="${b.x}" y2="${b.y}" stroke="#E8C15A" stroke-width="${2.2/zoom}" stroke-dasharray="4 2"/>`;
      })() : "";
      const markers = clusters.map((c, idx) => {
        const count = c.items.length, r = (count === 1 ? 6.5 : Math.min(18, 9 + Math.sqrt(count) * 2.5)) / Math.sqrt(zoom);
        const col = count > 1 ? "#E8C15A" : (c.items[0].kind === "Position" ? "#34D399" : "#22D3EE");
        return `<g class="map-mk" data-ci="${idx}" style="cursor:pointer;">
          <circle cx="${c.x}" cy="${c.y}" r="${r + 2 / Math.sqrt(zoom)}" fill="${col}" fill-opacity="0.22"/>
          <circle cx="${c.x}" cy="${c.y}" r="${r}" fill="${col}" stroke="#06121A" stroke-width="${1 / Math.sqrt(zoom)}"/>
          ${count > 1 ? `<text x="${c.x}" y="${c.y + 3 / Math.sqrt(zoom)}" text-anchor="middle" font-size="${9 / Math.sqrt(zoom)}" font-weight="900" fill="#06121A">${count}</text>` : ""}
        </g>`;
      }).join("");

      const infoCard = selected
        ? `<div class="card" style="background:var(--elev);margin-top:8px;padding:9px 11px;">
            <div style="font-weight:800;font-size:12px;color:var(--cyan);">${esc(selected.title)}</div>
            <div style="font-size:10px;color:var(--tx2);">${esc(selected.sub)} • ${esc(selected.city)}</div>
            ${selected.rawLab && window.FLV129?.renderLabInfoBlock
              ? window.FLV129.renderLabInfoBlock(selected.rawLab, "")
              : `<div style="margin-top:5px;">
                  ${selected.desc ? `<div style="font-size:9.5px;color:var(--tx2);">${esc(selected.desc)}</div>` : ""}
                  <div class="mono" style="font-size:8.5px;color:var(--tx3);margin-top:2px;">GPS ${selected.lat.toFixed(3)}, ${selected.lon.toFixed(3)} • ${esc(selected.extra)}</div>
                  <div class="row" style="margin-top:5px;">
                    <a class="chip on" href="https://maps.google.com/?q=${selected.lat},${selected.lon}" target="_blank" rel="noopener" style="text-decoration:none;">Google Maps ↗</a>
                    <a class="chip" href="https://maps.apple.com/?ll=${selected.lat},${selected.lon}" target="_blank" rel="noopener" style="text-decoration:none;">Apple Maps ↗</a>
                    ${selected.url ? `<a class="chip" href="${esc(selected.url)}" target="_blank" rel="noopener" style="text-decoration:none;">Listing ↗</a>` : ""}
                  </div>
                </div>`}
          </div>`
        : `<div style="margin-top:8px;font-size:10px;color:var(--tx2);">Tap any numbered cluster to zoom & split • Tap a pin for email, websites &amp; research links • ${points.length} pins (${V.labs.length} labs + ${(state.positions||[]).length} positions).</div>`;

      root.classList.remove("hidden");
      root.innerHTML = `<div class="modal" style="max-width:780px;">
        <div class="row-sb">
          <div><h3 style="margin:0;">🗺 Global Lab & Offer Map (${layer})</h3><div style="font-size:10px;color:var(--tx2);">Dynamic Clustering • Zoom ${zoom.toFixed(1)}× • Offline GPS</div></div>
          <button class="ibtn" id="mpClose">✕</button>
        </div>
        <div class="row" style="margin-top:8px;gap:5px;">
          ${["Vector","Satellite","Topography","Traffic"].map((l) => `<button class="chip ${layer===l?"on":""}" data-ml="${l}">${l}</button>`).join("")}
          <button class="chip" id="mpZoomIn">＋ Zoom</button>
          <button class="chip" id="mpZoomOut">− Zoom</button>
          <button class="chip" id="mpReset">Reset</button>
        </div>
        <div style="margin-top:8px;border-radius:12px;overflow:hidden;border:1px solid var(--bdr);background:${th.bg};touch-action:none;">
          <svg id="mpSvg" viewBox="${vx} ${vy} ${vw} ${vh}" style="width:100%;height:300px;display:block;cursor:grab;">
            <defs><pattern id="mgrid" width="36" height="36" patternUnits="userSpaceOnUse"><path d="M 36 0 L 0 0 0 36" fill="none" stroke="${th.grid}" stroke-width="0.6"/></pattern></defs>
            <rect width="${W}" height="${H}" fill="url(#mgrid)"/>
            ${landPolys.map((d) => `<path d="${d}" fill="${th.land}" stroke="rgba(255,255,255,0.16)" stroke-width="0.8"/>`).join("")}
            ${trafficArcs}${cArcSvg}${markers}
          </svg>
        </div>
        ${infoCard}
      </div>`;

      root.querySelector("#mpClose").onclick = onClose;
      root.querySelectorAll("[data-ml]").forEach((el) => el.onclick = () => { layer = el.dataset.ml; state.mapLayer = layer; draw(); });
      root.querySelector("#mpZoomIn").onclick = () => { zoom = Math.min(8, zoom * 1.45); draw(); };
      root.querySelector("#mpZoomOut").onclick = () => { zoom = Math.max(1, zoom / 1.45); if (zoom === 1) { panX = 0; panY = 0; } draw(); };
      root.querySelector("#mpReset").onclick = () => { zoom = 1; panX = 0; panY = 0; selected = null; draw(); };
      root.querySelectorAll(".map-mk").forEach((el) => {
        el.onclick = (e) => {
          e.stopPropagation();
          const c = clusters[Number(el.dataset.ci)];
          if (!c) return;
          if (c.items.length > 1) { zoom = Math.min(8, zoom * 1.9); panX = W / 2 - c.x; panY = H / 2 - c.y; draw(); }
          else { selected = c.items[0]; onVisit && onVisit({ kind: selected.kind, id: selected.id, title: selected.title, sub: selected.city, tab: selected.kind === "Position" ? "positions" : "map" }); draw(); }
        };
      });
      const svg = root.querySelector("#mpSvg");
      let drag = null;
      svg.onpointerdown = (e) => { drag = { x: e.clientX, y: e.clientY, px: panX, py: panY }; };
      svg.onpointermove = (e) => { if (!drag) return; panX = drag.px + ((e.clientX - drag.x) * (W / svg.clientWidth)) / zoom; panY = drag.py + ((e.clientY - drag.y) * (H / svg.clientHeight)) / zoom; };
      svg.onpointerup = () => { if (drag) { drag = null; draw(); } };
    }
    draw();
  }

  function renderNetworkModal(root, ctx) {
    const { V, DS, onClose } = ctx;
    let activeFilter = "All", selId = null;
    const domains = ["DNA Nanotech", "Mechanobiology", "Cell Biology", "Cancer Biology", "Organoids", "Super-Res/Cryo-EM"];
    const nodes = [], edges = [];
    domains.forEach((d, i) => {
      const ang = (i / domains.length) * Math.PI * 2 - Math.PI / 2;
      nodes.push({ id: "dom_" + d, kind: "Domain", label: d, x: 350 + Math.cos(ang) * 90, y: 175 + Math.sin(ang) * 72, col: "#E8C15A" });
    });
    (V.labs || []).slice(0, 14).forEach((l, i) => {
      const ang = (i / 14) * Math.PI * 2;
      nodes.push({ id: l.id, kind: "Lab", label: l.piName.replace(/Prof\.\s*Dr\.\s*|Prof\.\s*/i, ""), sub: `${l.name} • ${l.institution} (${l.city})`, x: 350 + Math.cos(ang) * 195, y: 175 + Math.sin(ang) * 130, col: "#22D3EE", url: l.websiteUrl });
      (l.domains || []).forEach((d) => { if (domains.includes(d)) edges.push({ a: "dom_" + d, b: l.id }); });
    });
    (DS.programs || []).slice(0, 10).forEach((p, i) => {
      const ang = (i / 10) * Math.PI * 2 + 0.3;
      nodes.push({ id: p.id, kind: "Fellowship", label: p.name.split(" ")[0] + " (" + p.countryCode + ")", sub: `${p.name} • ${p.funder}`, x: 350 + Math.cos(ang) * 290, y: 175 + Math.sin(ang) * 150, col: "#34D399", url: p.url });
      domains.forEach((d) => { if ((p.domainTags || []).some((t) => t.toLowerCase().includes(d.toLowerCase().split("/")[0].trim()))) edges.push({ a: "dom_" + d, b: p.id }); });
    });
    function draw() {
      const showNode = (n) => activeFilter === "All" || n.kind === activeFilter;
      const connected = new Set();
      if (selId) { connected.add(selId); edges.forEach((e) => { if (e.a === selId) connected.add(e.b); if (e.b === selId) connected.add(e.a); }); }
      const byId = Object.fromEntries(nodes.map((n) => [n.id, n]));
      const selNode = selId ? byId[selId] : null;
      root.classList.remove("hidden");
      root.innerHTML = `<div class="modal" style="max-width:780px;">
        <div class="row-sb"><div><h3 style="margin:0;">🕸 ResearchRabbit-Style Network Tree</h3><div style="font-size:10px;color:var(--tx2);">Domains ↔ Labs/PIs ↔ Fellowships • Tap any node</div></div><button class="ibtn" id="nwClose">✕</button></div>
        <div class="row" style="margin-top:8px;">${["All","Domain","Lab","Fellowship"].map((f) => `<button class="chip ${activeFilter===f?"on":""}" data-nwf="${f}">${f}</button>`).join("")}${selId?`<button class="chip cor" id="nwClr">Clear</button>`:""}</div>
        <svg viewBox="0 0 700 350" style="width:100%;height:310px;background:var(--bg);border-radius:12px;border:1px solid var(--bdr);margin-top:8px;">
          ${edges.map((e) => { const A = byId[e.a], B = byId[e.b]; if (!A || !B || (!showNode(A) && !showNode(B))) return ""; const hi = !selId || (e.a === selId || e.b === selId); return `<line x1="${A.x}" y1="${A.y}" x2="${B.x}" y2="${B.y}" stroke="${hi?"#22D3EE":"#334155"}" stroke-opacity="${hi?0.55:0.14}" stroke-width="${hi?1.4:0.7}"/>`; }).join("")}
          ${nodes.filter(showNode).map((n) => { const hi = !selId || connected.has(n.id), r = n.kind === "Domain" ? 13 : n.kind === "Lab" ? 9 : 7.5; return `<g class="nw-nd" data-nid="${esc(n.id)}" style="cursor:pointer;opacity:${hi?1:0.22};"><circle cx="${n.x}" cy="${n.y}" r="${r}" fill="${n.col}" stroke="#06121A" stroke-width="1.2"/><text x="${n.x}" y="${n.y+r+10}" text-anchor="middle" fill="var(--tx)" font-size="8.2" font-weight="700">${esc(n.label.slice(0,18))}</text></g>`; }).join("")}
        </svg>
        <div class="row-sb" style="margin-top:8px;font-size:10.5px;color:var(--tx2);">
          <span>${selNode ? `<b style="color:${selNode.col};">${selNode.kind}:</b> ${esc(selNode.sub || selNode.label)} (${connected.size - 1} links)` : "Gold = Domains • Cyan = Labs/PIs • Emerald = Fellowships"}</span>
          ${selNode?.url ? `<a class="chip on" href="${esc(selNode.url)}" target="_blank" rel="noopener" style="text-decoration:none;">Open Portal ↗</a>` : ""}
        </div>
      </div>`;
      root.querySelector("#nwClose").onclick = onClose;
      root.querySelectorAll("[data-nwf]").forEach((el) => el.onclick = () => { activeFilter = el.dataset.nwf; draw(); });
      if (root.querySelector("#nwClr")) root.querySelector("#nwClr").onclick = () => { selId = null; draw(); };
      root.querySelectorAll(".nw-nd").forEach((el) => el.onclick = () => { selId = el.dataset.nid; draw(); });
    }
    draw();
  }

  function renderSearchModal(root, ctx) {
    const { V, DS, state, onClose, onPick } = ctx;
    let q = "";
    function draw() {
      const ql = q.trim().toLowerCase();
      const hits = [];
      if (ql) {
        (DS.programs || []).concat(state.extraFellowships || []).forEach((p) => { if ((p.name + " " + p.funder + " " + p.countryName).toLowerCase().includes(ql)) hits.push({ kind: "Fellowship", id: p.id, title: p.name, sub: `${p.countryName} • ${p.funder}`, cc: p.countryCode, tab: "countries" }); });
        (V.labs || []).forEach((l) => { if ((l.name + " " + l.piName + " " + l.institution + " " + l.city).toLowerCase().includes(ql)) hits.push({ kind: "Lab", id: l.id, title: l.name, sub: `${l.piName} • ${l.city}`, cc: l.countryCode, tab: "map" }); });
        (state.positions || []).forEach((p) => { if ((p.positionTitle + " " + p.institution + " " + p.piOrLab).toLowerCase().includes(ql)) hits.push({ kind: "Position", id: p.id, title: p.positionTitle, sub: `${p.level} • ${p.institution}`, level: p.level, tab: "positions" }); });
        DS.countries.forEach((c) => { if (c.name.toLowerCase().includes(ql)) hits.push({ kind: "Country", id: c.code, title: `${c.flag} ${c.name}`, sub: c.hubCity, cc: c.code, tab: "countries" }); });
      }
      const rec = state.recentlyVisited || [];
      root.classList.remove("hidden");
      root.innerHTML = `<div class="modal">
        <div class="row-sb"><h3 style="margin:0;">🔍 Global Search & History</h3><button class="ibtn" id="srClose">✕</button></div>
        <input id="srInp" placeholder="Search fellowships, labs, countries, positions…" value="${esc(q)}" style="width:100%;margin-top:8px;" autofocus />
        <div class="grid" style="margin-top:10px;gap:6px;max-height:55dvh;overflow-y:auto;">
          ${ql
            ? (hits.length ? hits.slice(0, 30).map((h, i) => `<button class="card" data-shi="${i}" style="text-align:left;cursor:pointer;background:var(--elev);padding:9px 11px;">
                <div style="font-size:9px;font-weight:800;color:var(--cyan);">${h.kind}</div>
                <div style="font-size:12px;font-weight:800;">${esc(h.title)}</div>
                <div style="font-size:10px;color:var(--tx2);">${esc(h.sub || "")}</div>
              </button>`).join("") : `<div style="color:var(--tx2);font-size:11px;">No matches for "${esc(q)}".</div>`)
            : `<div style="font-size:10px;font-weight:800;color:var(--tx3);">RECENTLY VISITED (${rec.length}) — tap to reopen</div>` +
              (rec.length ? rec.map((h, i) => `<button class="card" data-rhi="${i}" style="text-align:left;cursor:pointer;background:var(--elev);padding:8px 10px;">
                <div style="font-size:9px;color:var(--amb);font-weight:800;">${esc(h.kind)}</div>
                <div style="font-size:11.5px;font-weight:700;">${esc(h.title)}</div>
                <div style="font-size:9.5px;color:var(--tx2);">${esc(h.sub || "")}</div>
              </button>`).join("") : `<div style="font-size:11px;color:var(--tx2);">Type above to search across all labs, fellowships, countries & positions.</div>`)}
        </div>
      </div>`;
      root.querySelector("#srClose").onclick = onClose;
      const inp = root.querySelector("#srInp");
      inp.oninput = (e) => { q = e.target.value; draw(); const ni = root.querySelector("#srInp"); ni.focus(); ni.setSelectionRange(q.length, q.length); };
      root.querySelectorAll("[data-shi]").forEach((el) => el.onclick = () => onPick(hits[Number(el.dataset.shi)]));
      root.querySelectorAll("[data-rhi]").forEach((el) => el.onclick = () => onPick(rec[Number(el.dataset.rhi)]));
    }
    draw();
  }

  function renderHelpModal(root, ctx) {
    const { V, onClose } = ctx;
    let q = "";
    function draw() {
      const ql = q.trim().toLowerCase();
      const list = (V.glossary || []).filter((g) => !ql || (g.term + " " + g.category + " " + g.explanation).toLowerCase().includes(ql));
      root.classList.remove("hidden");
      root.innerHTML = `<div class="modal">
        <div class="row-sb"><h3 style="margin:0;">? Help & Parameter Glossary (${list.length})</h3><button class="ibtn" id="hpClose">✕</button></div>
        <div style="font-size:9.5px;color:var(--cyan);font-weight:700;margin-top:2px;">FellowLift • made by- Ankur Singh</div>
        <input id="hpInp" placeholder="Search PPP, Haversine, Co-Living, Clustering…" value="${esc(q)}" style="width:100%;margin-top:8px;" />
        <div class="grid" style="margin-top:10px;gap:6px;max-height:52dvh;overflow-y:auto;">
          ${list.map((g) => `<div class="card" style="background:var(--elev);padding:9px 11px;">
            <div class="row-sb"><b style="color:var(--cyan);font-size:12px;">${esc(g.term)}</b><span class="tag">${esc(g.category)}</span></div>
            <div style="font-size:10.5px;color:var(--tx2);margin-top:4px;line-height:1.45;">${esc(g.explanation)}</div>
          </div>`).join("")}
        </div>
        <button class="btn em" id="hpFeedback" style="width:100%;justify-content:center;margin-top:9px;">💬 Send Suggestion / Feedback to GitHub</button>
      </div>`;
      root.querySelector("#hpClose").onclick = onClose;
      root.querySelector("#hpFeedback").onclick = () => { if (ctx.onOpenFeedback) ctx.onOpenFeedback(); };
      const inp = root.querySelector("#hpInp");
      inp.oninput = (e) => { q = e.target.value; draw(); const ni = root.querySelector("#hpInp"); ni.focus(); ni.setSelectionRange(q.length, q.length); };
    }
    draw();
  }

  function renderSyncModal(root, ctx) {
    const { state, save, toast, onClose, onExportBackup, onApplyMerged } = ctx;
    let authTab = "signin";
    function draw() {
      const acc = state.account;
      const vault = loadVault();
      const lastSyncTxt = state.lastSyncedAt ? new Date(state.lastSyncedAt).toLocaleString() : "Never";
      root.classList.remove("hidden");
      root.innerHTML = `<div class="modal">
        <div class="row-sb"><h3 style="margin:0;">☁ Account & Two-Way Storage Sync</h3><button class="ibtn" id="syClose">✕</button></div>
        ${acc ? `<div class="card" style="background:var(--em-d);border-color:var(--em);margin-top:9px;">
          <div class="row-sb">
            <div><div style="font-weight:800;color:var(--em);">✓ ${esc(acc.name || acc.email)}</div><div style="font-size:9.5px;color:var(--tx2);">${esc(acc.email)} • ${esc(acc.method)} • Last sync: ${esc(lastSyncTxt)}</div></div>
            <button class="btn out" id="syOut" style="color:var(--cor);padding:4px 8px;font-size:10px;">Sign Out</button>
          </div>
        </div>` : `<div class="card" style="background:var(--elev);margin-top:9px;">
          <button class="btn" id="syGoogle" style="width:100%;justify-content:center;background:#fff;color:#111;border:1px solid #cbd5e1;padding:9px;"><b>G</b>&nbsp; Continue with Google</button>
          <div style="text-align:center;font-size:9.5px;color:var(--tx3);margin:7px 0;">— or Email & Password —</div>
          <div class="row" style="margin-bottom:7px;">
            <button class="chip ${authTab==="signin"?"on":""}" id="syTabIn" style="flex:1;justify-content:center;">Sign In</button>
            <button class="chip ${authTab==="signup"?"on":""}" id="syTabUp" style="flex:1;justify-content:center;">Create Account</button>
          </div>
          <div class="grid" style="gap:6px;">
            <input id="syEmail" type="email" placeholder="Email address" />
            <input id="syPass" type="password" placeholder="Password (6+ chars)" />
            <button class="btn em" id="sySubmit" style="justify-content:center;">${authTab === "signin" ? "Sign In" : "Create Local Account"}</button>
          </div>
        </div>`}

        <div class="card" style="background:var(--elev);margin-top:9px;">
          <div class="sec-h" style="margin:0 0 6px;">⇄ Two-Way Sync (Push, Pull & Merge)</div>
          <div style="font-size:9.5px;color:var(--tx2);margin-bottom:7px;">Current state: <b>${(state.positions||[]).length}</b> positions • <b>${(state.extraFellowships||[]).length}</b> added fellowships • <b>${Object.keys(state.trackers||{}).length}</b> tracker logs • <b>${(state.sources||[]).length}</b> sources.</div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:6px;">
            <button class="btn" id="syPush" style="justify-content:center;">↑ Push Dump</button>
            <button class="btn out" id="syPull" ${vault.length?"":"disabled"} style="justify-content:center;">↓ Pull Latest</button>
            <button class="btn em" id="syMerge" ${vault.length?"":"disabled"} style="justify-content:center;">⇄ Smart 2-Way Merge</button>
            <label class="btn out" style="justify-content:center;cursor:pointer;">📂 Merge JSON File<input type="file" id="syImpMerge" accept=".json" style="display:none;"/></label>
          </div>
          <div class="row" style="margin-top:7px;">
            <button class="chip" id="syExpFile">⬇ Export Timestamped JSON</button>
            <label class="chip" style="cursor:pointer;">↻ Replace from JSON<input type="file" id="syImpRep" accept=".json" style="display:none;"/></label>
          </div>
        </div>

        <div class="card" style="background:var(--elev);margin-top:9px;">
          <div class="sec-h" style="margin:0 0 6px;">Storage Dump Vault (${vault.length}/10 snapshots)</div>
          <div class="grid" style="gap:5px;max-height:190px;overflow-y:auto;">
            ${vault.length ? vault.map((v, idx) => `<div style="padding:7px 9px;border-radius:8px;background:var(--bg);border:1px solid var(--bdr);">
              <div class="row-sb">
                <div style="font-size:10px;font-weight:800;">${esc(v.label)}</div>
                <button class="chip cor" style="padding:2px 6px;font-size:9px;" data-vdel="${idx}">✕</button>
              </div>
              <div style="font-size:9px;color:var(--tx3);">${v.posCount} pos • ${v.felCount} added fel • ${v.srcCount} sources</div>
              <div class="row" style="margin-top:5px;">
                <button class="chip em" data-vmerge="${idx}">⇄ Merge</button>
                <button class="chip on" data-vrest="${idx}">↓ Restore</button>
                <button class="chip" data-vdl="${idx}">⬇ File</button>
              </div>
            </div>`).join("") : `<div style="font-size:10px;color:var(--tx2);">No snapshots in storage vault yet. Tap <b>↑ Push Dump</b> to save a sync point.</div>`}
          </div>
        </div>
      </div>`;

      root.querySelector("#syClose").onclick = onClose;
      if (root.querySelector("#syOut")) root.querySelector("#syOut").onclick = () => { state.account = null; save(); toast("Signed out."); draw(); };
      if (root.querySelector("#syGoogle")) root.querySelector("#syGoogle").onclick = async () => {
        if (window.FLAuthSync?.supportsAppleSignIn()) {
          window.FLAuthSync.triggerAppleSignIn();
          toast("Opening Sign in with Apple (Guideline 4.8)…");
          return;
        }
        toast("Guest mode active. Configure a public OAuth 2.0 PKCE client ID (openid email profile only — zero Gmail scope) on your backend to enable remote Google Sign-In.");
      };
      if (root.querySelector("#syTabIn")) root.querySelector("#syTabIn").onclick = () => { authTab = "signin"; draw(); };
      if (root.querySelector("#syTabUp")) root.querySelector("#syTabUp").onclick = () => { authTab = "signup"; draw(); };
      if (root.querySelector("#sySubmit")) root.querySelector("#sySubmit").onclick = async () => {
        const email = root.querySelector("#syEmail").value.trim().toLowerCase();
        const pass = root.querySelector("#syPass").value;
        if (!email.includes("@") || pass.length < 6) return toast("Enter valid email & 6+ char password.");
        const salt = email + "_fellowlift_v128";
        let hash = pass;
        if (window.crypto && crypto.subtle) {
          const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(salt + ":" + pass));
          hash = Array.from(new Uint8Array(buf)).map((b) => b.toString(16).padStart(2, "0")).join("");
        }
        state.users = state.users || {};
        if (authTab === "signin" && state.users[email] && state.users[email] !== hash) return toast("Incorrect password.");
        state.users[email] = hash;
        state.account = { email, name: email.split("@")[0], method: "Email + Password", at: new Date().toISOString() };
        save(); toast(authTab === "signup" ? "Account created & signed in!" : "Signed in!"); draw();
      };

      root.querySelector("#syPush").onclick = () => {
        const snap = {
          id: "snap_" + Date.now(),
          label: `Dump ${backupTimestamp()} (${acc?.name || "Local"})`,
          at: new Date().toISOString(),
          posCount: (state.positions || []).length,
          felCount: (state.extraFellowships || []).length,
          srcCount: (state.sources || []).length,
          data: JSON.parse(JSON.stringify(state)),
        };
        const v = loadVault();
        v.unshift(snap);
        saveVault(v);
        state.lastSyncedAt = snap.at;
        save();
        toast("↑ Pushed snapshot to Storage Vault!");
        draw();
      };
      root.querySelector("#syPull").onclick = () => {
        const v = loadVault();
        if (!v.length) return;
        onApplyMerged(v[0].data);
        toast("↓ Pulled latest snapshot from Storage Vault!");
        draw();
      };
      root.querySelector("#syMerge").onclick = () => {
        const v = loadVault();
        if (!v.length) return;
        const { merged, addedPos, addedFel } = mergeStates(state, v[0].data);
        onApplyMerged(merged);
        toast(`⇄ 2-Way Sync merged! (+${addedPos} pos, +${addedFel} fel)`);
        draw();
      };
      root.querySelector("#syExpFile").onclick = onExportBackup;
      const readJsonFile = (file, mergeMode) => {
        if (!file) return;
        const r = new FileReader();
        r.onload = () => {
          try {
            const parsed = JSON.parse(String(r.result));
            if (mergeMode) {
              const { merged, addedPos, addedFel } = mergeStates(state, parsed);
              onApplyMerged(merged);
              toast(`⇄ Merged file! (+${addedPos} pos, +${addedFel} fel)`);
            } else {
              onApplyMerged(parsed);
              toast("↻ Replaced state from JSON file!");
            }
            draw();
          } catch (_) { toast("Invalid JSON dump file."); }
        };
        r.readAsText(file);
      };
      root.querySelector("#syImpMerge").onchange = (e) => readJsonFile(e.target.files?.[0], true);
      root.querySelector("#syImpRep").onchange = (e) => readJsonFile(e.target.files?.[0], false);
      root.querySelectorAll("[data-vdel]").forEach((el) => el.onclick = () => {
        const v = loadVault(); v.splice(Number(el.dataset.vdel), 1); saveVault(v); draw();
      });
      root.querySelectorAll("[data-vrest]").forEach((el) => el.onclick = () => {
        const v = loadVault()[Number(el.dataset.vrest)]; if (!v) return;
        onApplyMerged(v.data); toast("↓ Restored " + v.label); draw();
      });
      root.querySelectorAll("[data-vmerge]").forEach((el) => el.onclick = () => {
        const v = loadVault()[Number(el.dataset.vmerge)]; if (!v) return;
        const { merged, addedPos, addedFel } = mergeStates(state, v.data);
        onApplyMerged(merged); toast(`⇄ Merged! (+${addedPos} pos, +${addedFel} fel)`); draw();
      });
      root.querySelectorAll("[data-vdl]").forEach((el) => el.onclick = () => {
        const v = loadVault()[Number(el.dataset.vdl)]; if (!v) return;
        ctx.downloadFile(`FellowLift_Dump_${backupTimestamp(new Date(v.at))}.json`, JSON.stringify(v.data, null, 2), "application/json");
      });
    }
    draw();
  }

  function renderImportModal(root, ctx) {
    const { LEVELS, defaultLevel, initialFile, onImportPositions, onImportJson, onToast, onClose } = ctx;
    let parsedPos = [];
    let targetLevel = defaultLevel || "Postdoc";
    let statusMsg = "Drag & drop an .xlsx, .csv, .tsv, or .json file here — or paste rows / Google Sheet URL below.";

    async function handleFileObject(f) {
      if (!f) return;
      const name = (f.name || "").toLowerCase();
      try {
        if (name.endsWith(".json")) {
          const parsed = JSON.parse(await f.text());
          if (Array.isArray(parsed)) {
            parsedPos = window.FellowLiftImport.rowsToPositions(parsed, targetLevel, new Date().toISOString().slice(0, 10));
            statusMsg = `Parsed ${parsedPos.length} entry(s) from ${f.name}.`;
          } else {
            onImportJson(parsed);
            onToast(`Merged library backup ${f.name}!`);
            onClose();
            return;
          }
        } else if (name.endsWith(".xlsx")) {
          const rows = await window.FellowLiftImport.parseXlsx(await f.arrayBuffer());
          parsedPos = window.FellowLiftImport.rowsToPositions(rows, targetLevel, new Date().toISOString().slice(0, 10));
          statusMsg = `Parsed ${parsedPos.length} row(s) from Excel ${f.name}.`;
        } else {
          const rows = window.FellowLiftImport.parseDelimited(await f.text());
          parsedPos = window.FellowLiftImport.rowsToPositions(rows, targetLevel, new Date().toISOString().slice(0, 10));
          statusMsg = `Parsed ${parsedPos.length} row(s) from ${f.name}.`;
        }
      } catch (err) {
        parsedPos = [];
        statusMsg = "Import error: " + (err?.message || "Could not parse file.");
      }
      draw();
    }

    function draw() {
      root.classList.remove("hidden");
      root.innerHTML = `<div class="modal">
        <div class="row-sb"><h3 style="margin:0;">📥 Import Job Sheets & Libraries</h3><button class="ibtn" id="imClose">✕</button></div>
        <div id="imDrop" class="dropzone" style="margin-top:9px;">
          <div style="font-size:20px;">📎</div>
          <div style="font-size:11.5px;font-weight:800;color:var(--cyan);">Drag &amp; Drop .xlsx, .csv, .tsv, or .json here</div>
          <div style="font-size:9.5px;color:var(--tx2);margin:3px 0 8px;">Works directly on MacBook, Windows, Linux &amp; iPad</div>
          <div class="row" style="justify-content:center;">
            <span style="font-size:10px;color:var(--tx3);">Track:</span>
            <select id="imLvl" style="font-size:10.5px;padding:4px 7px;">${LEVELS.map((l) => `<option ${l===targetLevel?"selected":""}>${l}</option>`).join("")}</select>
            <label class="btn em" style="cursor:pointer;padding:6px 12px;">📂 Browse File<input type="file" id="imFile" accept=".xlsx,.csv,.tsv,.txt,.json" style="display:none;"/></label>
          </div>
        </div>

        <div class="card" style="background:var(--elev);margin-top:9px;display:grid;gap:7px;">
          <div style="font-size:10.5px;font-weight:800;color:var(--cyan);">Fetch Directly from Google Sheet URL (Public CSV)</div>
          <div class="row">
            <input id="imUrl" placeholder="https://docs.google.com/spreadsheets/d/..." style="flex:1;min-width:160px;" />
            <button class="btn" id="imFetch">Fetch Sheet</button>
          </div>
        </div>

        <div class="card" style="background:var(--elev);margin-top:9px;display:grid;gap:7px;">
          <div style="font-size:10.5px;font-weight:800;color:var(--amb);">Or Paste CSV / TSV Rows (with header row)</div>
          <textarea id="imPaste" placeholder="Position Title,Institution,PI / Lab,Location,Salary,Deadline,Lab Website,Institute Website,Link" style="width:100%;height:70px;"></textarea>
          <button class="btn out" id="imParsePaste">Parse Pasted Text</button>
        </div>

        <div class="card" style="background:var(--bg);margin-top:9px;">
          <div style="font-size:10.5px;color:var(--tx2);">${esc(statusMsg)}</div>
          ${parsedPos.length ? `<div class="grid" style="margin-top:7px;gap:4px;max-height:130px;overflow-y:auto;">
            ${parsedPos.slice(0, 6).map((p) => `<div style="font-size:10px;padding:4px 7px;background:var(--elev);border-radius:6px;"><b>${esc(p.positionTitle)}</b> • ${esc(p.institution)} (${p.level})</div>`).join("")}
            ${parsedPos.length > 6 ? `<div style="font-size:9.5px;color:var(--tx3);">…and ${parsedPos.length - 6} more</div>` : ""}
          </div>
          <button class="btn em" id="imCommit" style="width:100%;justify-content:center;margin-top:8px;">✓ Import ${parsedPos.length} Position(s) Into FellowLift</button>` : ""}
        </div>
      </div>`;

      root.querySelector("#imClose").onclick = onClose;
      root.querySelector("#imLvl").onchange = (e) => { targetLevel = e.target.value; };
      root.querySelector("#imFile").onchange = (e) => handleFileObject(e.target.files?.[0]);
      const dz = root.querySelector("#imDrop");
      dz.ondragover = (e) => { e.preventDefault(); dz.classList.add("drag-on"); };
      dz.ondragleave = () => dz.classList.remove("drag-on");
      dz.ondrop = (e) => { e.preventDefault(); dz.classList.remove("drag-on"); handleFileObject(e.dataTransfer?.files?.[0]); };
      root.querySelector("#imFetch").onclick = async () => {
        let u = root.querySelector("#imUrl").value.trim();
        if (!u) return onToast("Paste a Google Sheet or CSV URL first.");
        const m = u.match(/spreadsheets\/d\/([a-zA-Z0-9-_]+)/);
        if (m && !u.includes("export?format=csv")) u = `https://docs.google.com/spreadsheets/d/${m[1]}/export?format=csv`;
        statusMsg = "Fetching sheet CSV…"; draw();
        try {
          const res = await fetch(u);
          if (!res.ok) throw new Error("HTTP " + res.status + " (make sure sheet is shared 'Anyone with link')");
          const rows = window.FellowLiftImport.parseDelimited(await res.text());
          parsedPos = window.FellowLiftImport.rowsToPositions(rows, targetLevel, new Date().toISOString().slice(0, 10));
          statusMsg = `Fetched ${parsedPos.length} row(s) from Google Sheet URL!`;
        } catch (err) {
          parsedPos = [];
          statusMsg = "Could not fetch URL (CORS or private sheet): " + (err?.message || "error") + ". Download as CSV/XLSX and drop it above.";
        }
        draw();
      };
      root.querySelector("#imParsePaste").onclick = () => {
        const txt = root.querySelector("#imPaste").value;
        const rows = window.FellowLiftImport.parseDelimited(txt);
        parsedPos = window.FellowLiftImport.rowsToPositions(rows, targetLevel, new Date().toISOString().slice(0, 10));
        statusMsg = parsedPos.length ? `Parsed ${parsedPos.length} row(s) from pasted text.` : "No header+row entries detected.";
        draw();
      };
      if (root.querySelector("#imCommit")) root.querySelector("#imCommit").onclick = () => {
        const added = onImportPositions(parsedPos);
        onToast(`Imported ${added} new position(s) into FellowLift!`);
        onClose();
      };
    }
    draw();
    if (initialFile) handleFileObject(initialFile);
  }

  function renderDetailModal(root, ctx) {
    const { title, badge, fields, actions, onClose } = ctx;
    root.classList.remove("hidden");
    root.innerHTML = `<div class="modal">
      <div class="row-sb">
        <div style="min-width:0;flex:1;">
          ${badge ? `<span class="tag" style="color:var(--cyan);">${esc(badge)}</span>` : ""}
          <h3 style="margin:4px 0 0;">${esc(title)}</h3>
        </div>
        <button class="ibtn" id="dtClose">✕</button>
      </div>
      <div class="grid" style="margin-top:10px;gap:6px;max-height:58dvh;overflow-y:auto;">
        ${fields.filter((f) => f && f[1] !== undefined && f[1] !== "").map(([k, v]) => `
          <div style="display:flex;justify-content:space-between;gap:10px;padding:6px 9px;background:var(--elev);border-radius:8px;border:1px solid var(--bdr);font-size:10.5px;">
            <span style="color:var(--tx3);font-weight:700;">${esc(k)}</span>
            <span style="color:var(--tx);text-align:right;font-weight:600;max-width:65%;word-break:break-word;">${esc(v)}</span>
          </div>`).join("")}
      </div>
      ${actions ? `<div class="row" style="margin-top:10px;">${actions}</div>` : ""}
    </div>`;
    root.querySelector("#dtClose").onclick = onClose;
    if (ctx.onAfterRender) ctx.onAfterRender(root);
  }

  function generateCoverLetterText(pos, profileName) {
    const today = new Date().toISOString().slice(0, 10);
    return `${today}

Dear ${pos.piOrLab || "Hiring Committee"},

I am writing to express my strong interest in the ${pos.positionTitle} position (${pos.level}) at ${pos.institution}${pos.location ? " in " + pos.location : ""}.

Your group's research focus in ${pos.researchDomain || "interdisciplinary biophysics and bioengineering"} aligns closely with my background and technical training in ${pos.matchingSkills || "mechanobiology, molecular imaging, and experimental assay design"}. I am eager to contribute rigorous experimental execution, collaborative problem-solving, and independent project leadership to your laboratory.

Key alignment highlights:
• Target role: ${pos.positionTitle} (${pos.sourcePlatform || "Direct Application"})
• Institution / Lab: ${pos.institution} — ${pos.piOrLab || "Research Group"}
• Relevant skills & focus: ${pos.matchingSkills || pos.researchDomain || "Biophysics & Cell Biology"}
• Application deadline: ${pos.applicationDeadline || "Rolling"}

Thank you very much for your time and consideration. I have attached my CV and would welcome the opportunity to discuss how my experience can support your group's upcoming milestones.

Sincerely,
${profileName || "New Researcher"}`;
  }

  function renderCoverLetterModal(root, ctx) {
    const { pos, text, onSaveEdits, onDownload, onToast, onClose } = ctx;
    const safeName = (pos.piOrLab || "Lab").replace(/[^a-zA-Z0-9]+/g, "_").slice(0, 30) + "_Cover_Letter";
    root.classList.remove("hidden");
    root.innerHTML = `<div class="modal" style="max-width:740px;">
      <div class="row-sb">
        <div style="min-width:0;flex:1;">
          <h3 style="margin:0;color:var(--cyan);">📝 Generated Cover Letter</h3>
          <div style="font-size:10.5px;color:var(--tx2);overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${esc(pos.piOrLab)} • ${esc(pos.institution)}</div>
          <div class="mono" style="font-size:8.5px;color:var(--tx3);">Archived: Prospective_postdoc/${esc(safeName)}.txt</div>
        </div>
        <button class="ibtn" id="clClose">✕</button>
      </div>
      <textarea id="clText" style="width:100%;height:50dvh;margin-top:10px;line-height:1.45;font-size:11.5px;background:var(--bg);border:1px solid var(--bdr);border-radius:10px;padding:10px;">${esc(text)}</textarea>
      <div class="row" style="margin-top:10px;gap:6px;">
        <button class="btn em" id="clSave" style="flex:1;justify-content:center;">💾 Save Edits</button>
        <button class="btn out" id="clCopy" style="flex:1;justify-content:center;">📋 Copy</button>
      </div>
      <div class="row" style="margin-top:6px;gap:6px;">
        <button class="btn out" id="clDl" style="flex:1;justify-content:center;">⬇ Save File</button>
        <button class="btn" id="clShare" style="flex:1;justify-content:center;">↗ Share / Docs</button>
      </div>
    </div>`;
    const ta = root.querySelector("#clText");
    root.querySelector("#clClose").onclick = onClose;
    root.querySelector("#clSave").onclick = () => { onSaveEdits(ta.value); onToast("✅ Saved edits to cover letter!"); };
    root.querySelector("#clCopy").onclick = async () => {
      try { await navigator.clipboard.writeText(ta.value); onToast("Cover letter copied to clipboard!"); }
      catch (_) { ta.select(); document.execCommand("copy"); onToast("Cover letter copied!"); }
    };
    root.querySelector("#clDl").onclick = () => onDownload(`${safeName}_${backupTimestamp()}.txt`, ta.value);
    root.querySelector("#clShare").onclick = () => {
      if (navigator.share) navigator.share({ title: safeName, text: ta.value }).catch(() => {});
      else { onDownload(`${safeName}_${backupTimestamp()}.txt`, ta.value); onToast("Saved .txt file."); }
    };
  }

  function renderFloatingMenuModal(root, ctx) {
    const { onAction, onClose } = ctx;
    const groups = [
      { title: "Discover & Visualize", items: [
        { id: "canvas", ic: "📊", label: "Overview Canvas" },
        { id: "countries", ic: "🌍", label: "Country Fellowships" },
        { id: "positions", ic: "🧭", label: "Positions Tracker" },
        { id: "couples", ic: "👥", label: "Friends & Couples Hub" },
        { id: "conferences", ic: "🎤", label: "Conferences & Profile" },
        { id: "board", ic: "🧰", label: "Planning Board & Vault" },
        { id: "map", ic: "🗺", label: "Clustered Lab Map" },
        { id: "network", ic: "🕸", label: "Research Network Tree" },
      ]},
      { title: "Data, Compare & Storage", items: [
        { id: "import", ic: "📥", label: "Import Sheet / Library" },
        { id: "compare", ic: "⚖️", label: "Compare 2–10 Matrix" },
        { id: "datasheet", ic: "🗂️", label: "Datasheet & Excel (.xlsx)" },
        { id: "exportCsv", ic: "📄", label: "Export Master CSV" },
        { id: "exportXlsx", ic: "📗", label: "Export 4-Sheet .xlsx" },
        { id: "liveCheck", ic: "🔄", label: "Live Check & Sources" },
      ]},
      { title: "Profiles, Social & Labs", items: [
        { id: "labs", ic: "🔬", label: "40 Curated Labs" },
        { id: "addPos", ic: "＋", label: "Add Position Entry" },
        { id: "search", ic: "🔍", label: "Global Search & History" },
        { id: "backup", ic: "💾", label: "Backup JSON (Date-Time)" },
      ]},
      { title: "Account, Help & System", items: [
        { id: "sync", ic: "☁", label: "Two-Way Sync & Login" },
        { id: "feedback", ic: "💬", label: "Suggestion / Feedback" },
        { id: "settings", ic: "⚙", label: "Settings & Auto-Update" },
        { id: "help", ic: "?", label: "Help & Glossary (21)" },
        { id: "theme", ic: "◐", label: "Toggle Light / Dark" },
      ]},
    ];
    root.classList.remove("hidden");
    root.innerHTML = `<div class="modal" style="max-width:460px;">
      <div class="row-sb"><h3 style="margin:0;">☰ All Menu Options (21)</h3><button class="ibtn" id="fmClose">✕</button></div>
      <div style="font-size:9px;color:var(--cyan);font-weight:700;margin-top:2px;">FellowLift • made by- Ankur Singh</div>
      <div class="grid" style="margin-top:10px;gap:10px;max-height:66dvh;overflow-y:auto;">
        ${groups.map((g) => `<div>
          <div style="font-size:9.5px;font-weight:800;color:var(--cyan);text-transform:uppercase;margin-bottom:5px;">${g.title}</div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:6px;">
            ${g.items.map((it) => `<button class="card" data-fma="${it.id}" style="display:flex;align-items:center;gap:7px;background:var(--elev);padding:8px 9px;text-align:left;cursor:pointer;font-size:11px;font-weight:700;">
              <span>${it.ic}</span><span>${it.label}</span>
            </button>`).join("")}
          </div>
        </div>`).join("")}
      </div>
    </div>`;
    root.querySelector("#fmClose").onclick = onClose;
    root.querySelectorAll("[data-fma]").forEach((el) => el.onclick = () => onAction(el.dataset.fma));
  }

  window.FLV127 = {
    esc, backupTimestamp, haversineKm, computeCouples, mergeStates,
    renderInfographicsHtml, renderMapModal, renderNetworkModal,
    renderSearchModal, renderHelpModal, renderSyncModal,
    renderImportModal, renderDetailModal,
    generateCoverLetterText, renderCoverLetterModal, renderFloatingMenuModal,
  };
})();
