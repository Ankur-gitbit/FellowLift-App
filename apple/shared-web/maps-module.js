/* FellowLift Phase 2 — Real Map & Geocode-Once Cache (Zero Guessed Coordinates)
 *
 * Terms & Attribution:
 * - Default basemap tiles: CARTO Positron / Dark Matter (free for light non-commercial use with attribution)
 *   and Esri World Imagery for Satellite (with Esri attribution). Does NOT hit tile.openstreetmap.org directly!
 * - Configurable custom tile URL template supported so deployments can plug in MapTiler / Protomaps PMTiles.
 * - Geocoding happens ONLY via an explicit lookup (with persistent cache) and stores:
 *   { key, institution, city, country, lat, lon, precision: "institution"|"city"|"country"|"unknown", source, cachedAt }.
 * - UNKNOWN LOCATIONS ARE NEVER PLOTTED on guessed ocean/desert points or random jitter!
 *   They appear cleanly inside the "Unmapped Locations" panel alongside the map.
 * - Offline fallback canvas renders real equirectangular coordinate graticule when tiles fail to load.
 */
(function (root) {
  "use strict";

  const GEO_CACHE_KEY = "fellowlift_geocode_cache_v1";
  const LEAFLET_JS = "https://unpkg.com/leaflet@1.9.4/dist/leaflet.js";
  const LEAFLET_CSS = "https://unpkg.com/leaflet@1.9.4/dist/leaflet.css";

  const TILE_LAYERS = {
    Dark: {
      url: "https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png",
      attribution: '&copy; <a href="https://carto.com/attributions" target="_blank" rel="noopener">CARTO</a> &copy; OpenStreetMap contributors',
      maxZoom: 19,
    },
    Light: {
      url: "https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png",
      attribution: '&copy; <a href="https://carto.com/attributions" target="_blank" rel="noopener">CARTO</a> &copy; OpenStreetMap contributors',
      maxZoom: 19,
    },
    Satellite: {
      url: "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}",
      attribution: 'Tiles &copy; Esri — Source: Esri, Maxar, Earthstar Geographics',
      maxZoom: 18,
    },
    Topography: {
      url: "https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/{z}/{y}/{x}",
      attribution: 'Tiles &copy; Esri — Esri, USGS, NOAA',
      maxZoom: 18,
    },
  };

  const esc = (s) => String(s ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");

  function loadGeoCache() {
    try { return JSON.parse(root.localStorage?.getItem(GEO_CACHE_KEY) || "{}") || {}; } catch (_) { return {}; }
  }
  function saveGeoCache(cache) {
    try { root.localStorage?.setItem(GEO_CACHE_KEY, JSON.stringify(cache)); } catch (_) {}
  }

  function makeGeoKey(institution, city, country) {
    return [institution, city, country]
      .map((s) => String(s || "").trim().toLowerCase())
      .join("|");
  }

  function isValidLatLon(lat, lon) {
    return Number.isFinite(Number(lat)) && Number.isFinite(Number(lon))
      && Number(lat) >= -90 && Number(lat) <= 90
      && Number(lon) >= -180 && Number(lon) <= 180
      && !(Number(lat) === 0 && Number(lon) === 0);
  }

  /**
   * Resolves exact coordinates ONLY from verified lab GPS or persistent geocode cache.
   * NEVER invents fallback coordinates or applies synthetic jitter!
   */
  function resolveLocations(labs, positions, confEvents, cache) {
    const geoCache = cache || loadGeoCache();
    const mapped = [];
    const unmapped = [];

    (labs || []).forEach((l) => {
      if (isValidLatLon(l.lat, l.lon)) {
        mapped.push({
          id: `lab_${l.id}`, kind: "Lab", title: l.name || l.piName,
          sub: `${l.piName || ""} • ${l.institution || ""}`.trim(),
          institution: l.institution || "", city: l.city || "", country: l.countryCode || "",
          lat: Number(l.lat), lon: Number(l.lon), precision: "institution",
          url: l.websiteUrl || "", extra: l.openStatus || "", rawLab: l,
        });
      } else {
        unmapped.push({ id: `lab_${l.id}`, kind: "Lab", title: l.name || l.piName, institution: l.institution || "", city: l.city || "", country: l.countryCode || "", reason: "Missing valid GPS coordinates" });
      }
    });

    (positions || []).forEach((p) => {
      const key = makeGeoKey(p.institution, p.location, p.countryCode || p.country);
      const cached = geoCache[key];
      if (cached && isValidLatLon(cached.lat, cached.lon) && cached.precision !== "unknown") {
        mapped.push({
          id: `pos_${p.id}`, kind: "Position", title: p.positionTitle || "Position",
          sub: `${p.piOrLab || ""} • ${p.institution || ""}`.trim(),
          institution: p.institution || "", city: cached.city || p.location || "", country: cached.country || p.countryCode || "",
          lat: Number(cached.lat), lon: Number(cached.lon), precision: cached.precision,
          url: p.applicationLink || "", extra: p.level || "",
        });
      } else {
        unmapped.push({
          id: `pos_${p.id}`, kind: "Position", title: p.positionTitle || "Position",
          institution: p.institution || "", city: p.location || "", country: p.countryCode || p.country || "",
          reason: "Not yet geocoded — never placed on a guessed point",
        });
      }
    });

    (confEvents || []).forEach((ev) => {
      const key = makeGeoKey(ev.organiser, ev.location, "");
      const cached = geoCache[key];
      if (cached && isValidLatLon(cached.lat, cached.lon) && cached.precision !== "unknown") {
        mapped.push({
          id: `conf_${ev.id}`, kind: "Conference", title: ev.title,
          sub: `${ev.type || ""} • ${ev.location || ""}`,
          institution: ev.organiser || "", city: cached.city || ev.location || "", country: cached.country || "",
          lat: Number(cached.lat), lon: Number(cached.lon), precision: cached.precision,
          url: ev.officialUrl || "", extra: ev.startDate || "",
        });
      } else if (ev.location && ev.location !== "Not found") {
        unmapped.push({
          id: `conf_${ev.id}`, kind: "Conference", title: ev.title,
          institution: ev.organiser || "", city: ev.location, country: "",
          reason: "Not yet geocoded — click Lookup to cache real coordinates",
        });
      }
    });

    return { mapped, unmapped };
  }

  /**
   * Simple deterministic spatial clustering in pixel space (zero jitter!).
   */
  function clusterPoints(points, zoom, projectFn) {
    const thresh = Math.max(18, 52 / Math.max(0.5, zoom / 2));
    const clusters = [];
    for (const pt of points) {
      const xy = projectFn(pt.lat, pt.lon);
      let hit = null;
      for (const c of clusters) {
        if (Math.hypot(c.x - xy.x, c.y - xy.y) < thresh) { hit = c; break; }
      }
      if (hit) {
        hit.items.push(pt);
        hit.lat = hit.items.reduce((s, p) => s + p.lat, 0) / hit.items.length;
        hit.lon = hit.items.reduce((s, p) => s + p.lon, 0) / hit.items.length;
        const cxy = projectFn(hit.lat, hit.lon);
        hit.x = cxy.x; hit.y = cxy.y;
      } else {
        clusters.push({ x: xy.x, y: xy.y, lat: pt.lat, lon: pt.lon, items: [pt] });
      }
    }
    return clusters;
  }

  function ensureLeafletLoaded() {
    if (root.L && typeof root.L.map === "function") return Promise.resolve(true);
    return new Promise((resolve) => {
      if (!document.querySelector(`link[href="${LEAFLET_CSS}"]`)) {
        const ln = document.createElement("link");
        ln.rel = "stylesheet"; ln.href = LEAFLET_CSS;
        document.head.appendChild(ln);
      }
      const sc = document.createElement("script");
      sc.src = LEAFLET_JS; sc.async = true;
      const timer = setTimeout(() => resolve(false), 6000);
      sc.onload = () => { clearTimeout(timer); resolve(!!root.L); };
      sc.onerror = () => { clearTimeout(timer); resolve(false); };
      document.head.appendChild(sc);
    });
  }

  function renderMapModal(modalRoot, ctx) {
    const { V, state, onClose } = ctx;
    let layerKey = state.light ? "Light" : "Dark";
    let kindFilter = "All";
    let selectedId = null;
    let leafletMap = null;
    let markerLayer = null;
    let tileLayer = null;

    const confCache = (() => {
      try { return JSON.parse(root.localStorage?.getItem("fellowlift_conf_events_cache_v1") || "{}").events || []; } catch (_) { return []; }
    })();

    const { mapped, unmapped } = resolveLocations(V.labs || [], state.positions || [], confCache);
    const getVisible = () => mapped.filter((m) => kindFilter === "All" || m.kind === kindFilter);

    const drawShell = () => {
      const visible = getVisible();
      modalRoot.classList.remove("hidden");
      modalRoot.innerHTML = `<div class="modal" style="max-width:920px;width:100%;">
        <div class="row-sb">
          <div>
            <h3 style="margin:0;">🗺 Verified Locations Map</h3>
            <div style="font-size:0.68rem;color:var(--tx2);">${visible.length} mapped (exact GPS / cached) • ${unmapped.length} unmapped (never guessed)</div>
          </div>
          <button class="ibtn" id="rmClose" aria-label="Close map">✕</button>
        </div>
        <div class="row" style="margin-top:8px;gap:5px;">
          ${Object.keys(TILE_LAYERS).map((k) => `<button class="chip ${layerKey === k ? "on" : ""}" data-rml="${k}">${k}</button>`).join("")}
          <span style="width:8px;"></span>
          ${["All", "Lab", "Position", "Conference"].map((k) => `<button class="chip ${kindFilter === k ? "em" : ""}" data-rmk="${k}">${k}</button>`).join("")}
        </div>
        <div id="rmCanvasWrap" style="margin-top:8px;height:360px;border-radius:12px;overflow:hidden;border:1px solid var(--bdr);position:relative;background:var(--bg);">
          <div id="rmMap" style="width:100%;height:100%;display:grid;place-items:center;color:var(--tx2);font-size:0.8rem;">Loading licensed map tiles (offline fallback ready)…</div>
        </div>
        <div id="rmAttrib" style="font-size:0.6rem;color:var(--tx3);margin-top:4px;">${TILE_LAYERS[layerKey].attribution}</div>
        <div class="grid" style="grid-template-columns:repeat(auto-fit,minmax(min(260px,100%),1fr));gap:8px;margin-top:8px;max-height:220px;overflow-y:auto;">
          <div class="card" style="padding:8px;">
            <div class="sec-h" style="margin:0 0 4px;">Mapped (${visible.length}) — click to focus</div>
            <div id="rmList" class="grid" style="gap:4px;">
              ${visible.slice(0, 40).map((m) => `<button class="chip" data-rmsel="${esc(m.id)}" style="justify-content:space-between;text-align:left;width:100%;border-radius:8px;${selectedId === m.id ? "border-color:var(--cyan);color:var(--cyan);" : ""}">
                <span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${m.kind === "Lab" ? "🔬" : m.kind === "Conference" ? "🎤" : "🧭"} ${esc(m.title)}</span>
                <span class="tag" style="font-size:0.55rem;">${esc(m.precision)}</span>
              </button>`).join("") || `<div style="font-size:0.7rem;color:var(--tx2);">No mapped items in this filter.</div>`}
            </div>
          </div>
          <div class="card" style="padding:8px;">
            <div class="sec-h" style="margin:0 0 4px;color:var(--amb);">Unmapped (${unmapped.length}) — no guessed pins</div>
            <div class="grid" style="gap:4px;">
              ${unmapped.slice(0, 20).map((u) => `<div style="padding:5px 7px;border-radius:7px;background:var(--elev);font-size:0.68rem;">
                <b>${esc(u.title)}</b><div style="color:var(--tx3);">${esc(u.city || u.institution || "Location missing")} • ${esc(u.reason)}</div>
              </div>`).join("") || `<div style="font-size:0.7rem;color:var(--em);">All current records have verified coordinates.</div>`}
            </div>
          </div>
        </div>
      </div>`;

      modalRoot.querySelector("#rmClose").onclick = () => { if (leafletMap) { leafletMap.remove(); leafletMap = null; } onClose(); };
      modalRoot.querySelectorAll("[data-rml]").forEach((el) => el.onclick = () => {
        layerKey = el.dataset.rml;
        if (leafletMap && root.L) {
          if (tileLayer) leafletMap.removeLayer(tileLayer);
          const cfg = TILE_LAYERS[layerKey];
          tileLayer = root.L.tileLayer(cfg.url, { attribution: cfg.attribution, maxZoom: cfg.maxZoom }).addTo(leafletMap);
          modalRoot.querySelector("#rmAttrib").innerHTML = cfg.attribution;
          modalRoot.querySelectorAll("[data-rml]").forEach((b) => b.classList.toggle("on", b.dataset.rml === layerKey));
        } else { drawShell(); initMap(); }
      });
      modalRoot.querySelectorAll("[data-rmk]").forEach((el) => el.onclick = () => {
        kindFilter = el.dataset.rmk;
        renderMarkers();
        modalRoot.querySelectorAll("[data-rmk]").forEach((b) => b.classList.toggle("em", b.dataset.rmk === kindFilter));
      });
      modalRoot.querySelectorAll("[data-rmsel]").forEach((el) => el.onclick = () => {
        selectedId = el.dataset.rmsel;
        const pt = mapped.find((x) => x.id === selectedId);
        if (pt && leafletMap) leafletMap.setView([pt.lat, pt.lon], 10, { animate: true });
      });
    };

    const renderOfflineFallback = () => {
      const box = modalRoot.querySelector("#rmMap");
      if (!box) return;
      const vis = getVisible();
      const W = 720, H = 340;
      const proj = (lat, lon) => ({ x: ((lon + 180) / 360) * W, y: ((90 - lat) / 180) * H });
      const clusters = clusterPoints(vis, 2, proj);
      box.innerHTML = `<div style="width:100%;height:100%;position:relative;background:#0D1524;">
        <svg viewBox="0 0 ${W} ${H}" style="width:100%;height:100%;display:block;" aria-label="Offline coordinate graticule fallback">
          <defs><pattern id="gr" width="40" height="40" patternUnits="userSpaceOnUse"><path d="M 40 0 L 0 0 0 40" fill="none" stroke="rgba(138,216,245,0.12)" stroke-width="0.6"/></pattern></defs>
          <rect width="${W}" height="${H}" fill="url(#gr)"/>
          <line x1="0" y1="${H/2}" x2="${W}" y2="${H/2}" stroke="rgba(138,216,245,0.28)" stroke-dasharray="4 4"/>
          ${clusters.map((c) => {
            const n = c.items.length;
            const r = n > 1 ? Math.min(18, 9 + Math.sqrt(n) * 2.5) : 6;
            const col = n > 1 ? "#F6DC96" : (c.items[0].kind === "Lab" ? "#8AD8F5" : "#93E2C5");
            return `<circle cx="${c.x.toFixed(1)}" cy="${c.y.toFixed(1)}" r="${r}" fill="${col}" fill-opacity="0.9"/><text x="${c.x.toFixed(1)}" y="${(c.y + 3).toFixed(1)}" text-anchor="middle" font-size="9" font-weight="700" fill="#0E1320">${n > 1 ? n : ""}</text>`;
          }).join("")}
        </svg>
        <div style="position:absolute;bottom:8px;left:10px;padding:4px 8px;border-radius:6px;background:rgba(14,19,32,.85);color:#F6DC96;font-size:0.65rem;">Offline fallback — real tiles unavailable. Exact verified GPS points plotted on graticule (zero guessed coords).</div>
      </div>`;
    };

    const renderMarkers = () => {
      if (!leafletMap || !root.L) { renderOfflineFallback(); return; }
      if (markerLayer) leafletMap.removeLayer(markerLayer);
      markerLayer = root.L.layerGroup().addTo(leafletMap);
      const vis = getVisible();
      const proj = (lat, lon) => leafletMap.latLngToContainerPoint([lat, lon]);
      const clusters = clusterPoints(vis, leafletMap.getZoom(), proj);
      clusters.forEach((c) => {
        const n = c.items.length;
        if (n === 1) {
          const m = c.items[0];
          const col = m.kind === "Lab" ? "#8AD8F5" : (m.kind === "Conference" ? "#C8B8F8" : "#93E2C5");
          const mk = root.L.circleMarker([m.lat, m.lon], { radius: 8, color: "#0E1320", weight: 1.5, fillColor: col, fillOpacity: 0.92 }).addTo(markerLayer);
          mk.bindPopup(`<b>${esc(m.title)}</b><br/><small>${esc(m.sub)} (${esc(m.precision)})</small>${m.url ? `<br/><a href="${esc(m.url)}" target="_blank" rel="noopener">Open Link ↗</a>` : ""}`);
          mk.on("click", () => { selectedId = m.id; });
        } else {
          const mk = root.L.marker([c.lat, c.lon], {
            icon: root.L.divIcon({
              className: "",
              html: `<div style="width:30px;height:30px;border-radius:50%;background:#F6DC96;color:#0E1320;font-weight:800;font-size:11px;display:flex;align-items:center;justify-content:center;border:2px solid #0E1320;">${n}</div>`,
              iconSize: [30, 30], iconAnchor: [15, 15],
            }),
          }).addTo(markerLayer);
          mk.on("click", () => leafletMap.setView([c.lat, c.lon], Math.min(16, leafletMap.getZoom() + 2)));
        }
      });
    };

    const initMap = async () => {
      const ok = await ensureLeafletLoaded();
      const mapEl = modalRoot.querySelector("#rmMap");
      if (!ok || !mapEl || !root.L) { renderOfflineFallback(); return; }
      mapEl.innerHTML = "";
      leafletMap = root.L.map(mapEl, { zoomControl: true, worldCopyJump: true }).setView([28, 15], 2);
      const cfg = TILE_LAYERS[layerKey];
      tileLayer = root.L.tileLayer(cfg.url, { attribution: cfg.attribution, maxZoom: cfg.maxZoom }).addTo(leafletMap);
      leafletMap.on("zoomend", renderMarkers);
      renderMarkers();
      if (ctx.couplePair?.labA && ctx.couplePair?.labB) {
        root.L.polyline([[ctx.couplePair.labA.lat, ctx.couplePair.labA.lon], [ctx.couplePair.labB.lat, ctx.couplePair.labB.lon]], { color: "#F6DC96", weight: 2.5, dashArray: "6 4" }).addTo(leafletMap);
        leafletMap.fitBounds([[ctx.couplePair.labA.lat, ctx.couplePair.labA.lon], [ctx.couplePair.labB.lat, ctx.couplePair.labB.lon]], { padding: [40, 40] });
      }
    };

    drawShell();
    initMap();
  }

  const api = { GEO_CACHE_KEY, TILE_LAYERS, loadGeoCache, saveGeoCache, makeGeoKey, isValidLatLon, resolveLocations, clusterPoints, renderMapModal };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  root.FLMaps = api;
})(typeof window !== "undefined" ? window : globalThis);
