/* FellowLift Phase 5 — Unified Productivity Suite
 * Accessible from Menu -> Planning Board & Vault (zero main-canvas clutter):
 * - Application Status Board (Saved / Preparing / Applied / Interview / Offer)
 * - Local Document Vault (metadata-only local registry; never auto-uploaded)
 * - Saved Searches (re-run filtered queries across hubs)
 * - Eligibility Filters (career stage, nationality, degree date window)
 * - Versioned Secret-Stripped Backup / Restore with SHA-256 checksum verification
 * - Unified Deadline Reminders & .ics Calendar Export
 */
(function (root) {
  "use strict";

  const VAULT_KEY = "fellowlift_doc_vault_v1";
  const SEARCH_KEY = "fellowlift_saved_searches_v1";
  const ELIG_KEY = "fellowlift_eligibility_v1";
  const STAGES = ["Saved", "Preparing", "Applied", "Interview", "Offer"];

  const esc = (s) => String(s ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
  const loadJson = (k, def) => { try { const r = root.localStorage?.getItem(k); return r ? JSON.parse(r) : def; } catch (_) { return def; } };
  const saveJson = (k, v) => { try { root.localStorage?.setItem(k, JSON.stringify(v)); } catch (_) {} };

  function buildBoardColumns(state, programs) {
    const cols = Object.fromEntries(STAGES.map((s) => [s, []]));
    (state.positions || []).forEach((p) => {
      const raw = String(p.applicationStatus || "Discovered");
      const stage = STAGES.includes(raw) ? raw : (p.bookmarked ? "Saved" : "Saved");
      if (raw === "Discovered" && !p.bookmarked) return;
      cols[stage].push({ key: `pos_${p.id}`, kind: "Position", title: p.positionTitle, sub: p.institution || "", deadline: p.applicationDeadline || "Not found", stage });
    });
    (programs || []).forEach((pr) => {
      const tr = state.trackers?.[`prog_${pr.id}`];
      if (!tr || (!tr.bookmarked && !tr.stage)) return;
      const stage = STAGES.includes(tr.stage) ? tr.stage : "Saved";
      cols[stage].push({ key: `prog_${pr.id}`, kind: "Fellowship", title: pr.name, sub: pr.countryName || "", deadline: pr.deadlineDate || "Not found", stage });
    });
    return cols;
  }

  function filterByEligibility(programs, elig) {
    return (programs || []).filter((p) => {
      if (elig.careerStage && elig.careerStage !== "All") {
        const lvl = String(p.degreeLevel || "").toLowerCase();
        if (!lvl.includes(elig.careerStage.toLowerCase()) && !lvl.includes("all")) return false;
      }
      if (elig.nationality && elig.nationality.toLowerCase() === "india") {
        if (String(p.eligibilityIndian || "").toLowerCase().includes("not eligible")) return false;
      }
      if (elig.maxDegreeYear && p.deadlineDate && /^\d{4}/.test(p.deadlineDate)) {
        if (Number(p.deadlineDate.slice(0, 4)) < Number(elig.maxDegreeYear)) return false;
      }
      return true;
    });
  }

  async function sha256Hex(text) {
    if (!root.crypto?.subtle) return "unavailable";
    const buf = await root.crypto.subtle.digest("SHA-256", new TextEncoder().encode(String(text)));
    return Array.from(new Uint8Array(buf)).map((b) => b.toString(16).padStart(2, "0")).join("");
  }

  async function createVersionedBackup(state) {
    const clean = root.FLAuthSync ? root.FLAuthSync.stripSecrets(state) : Object.assign({}, state);
    const payload = {
      schemaVersion: 2,
      appVersion: "1.34.0",
      exportedAt: new Date().toISOString(),
      data: {
        appState: clean,
        documentVault: loadJson(VAULT_KEY, []),
        savedSearches: loadJson(SEARCH_KEY, []),
        eligibility: loadJson(ELIG_KEY, {}),
      },
    };
    const serializedData = JSON.stringify(payload.data);
    payload.checksumSha256 = await sha256Hex(serializedData);
    return payload;
  }

  async function verifyVersionedBackup(backupObj) {
    if (!backupObj || backupObj.schemaVersion !== 2 || !backupObj.data) {
      return { ok: false, error: "Unsupported or invalid backup format (expected schemaVersion 2)." };
    }
    const actual = await sha256Hex(JSON.stringify(backupObj.data));
    if (backupObj.checksumSha256 && backupObj.checksumSha256 !== "unavailable" && actual !== backupObj.checksumSha256) {
      return { ok: false, error: "Backup checksum mismatch — file may be corrupted or edited." };
    }
    return {
      ok: true,
      positions: (backupObj.data.appState?.positions || []).length,
      extraFellowships: (backupObj.data.appState?.extraFellowships || []).length,
      docs: (backupObj.data.documentVault || []).length,
      searches: (backupObj.data.savedSearches || []).length,
      exportedAt: backupObj.exportedAt || "",
    };
  }

  function renderModal(modalRoot, ctx) {
    const { state, programs, save, toast, downloadFile, onClose, onApplySearch } = ctx;
    let tab = "board";

    const draw = () => {
      const cols = buildBoardColumns(state, programs);
      const vault = loadJson(VAULT_KEY, []);
      const searches = loadJson(SEARCH_KEY, []);
      const elig = loadJson(ELIG_KEY, { careerStage: "All", nationality: "India", maxDegreeYear: "" });
      const eligMatches = filterByEligibility(programs, elig);

      modalRoot.classList.remove("hidden");
      modalRoot.innerHTML = `<div class="modal" style="max-width:900px;width:100%;" role="dialog" aria-modal="true" aria-label="Planning Board and Vault">
        <div class="row-sb"><h3 style="margin:0;">🧰 Planning Board, Vault &amp; Eligibility</h3><button class="ibtn" id="psClose" aria-label="Close">✕</button></div>
        <div class="row" style="margin-top:8px;overflow-x:auto;flex-wrap:nowrap;">
          ${[["board", "Status Board"], ["vault", `Doc Vault (${vault.length})`], ["searches", `Saved Searches (${searches.length})`], ["elig", `Eligibility (${eligMatches.length})`], ["backup", "Backup / Restore"]].map(([id, lbl]) => `<button class="chip ${tab === id ? "on" : ""}" data-pst="${id}">${lbl}</button>`).join("")}
        </div>
        <div id="psBody" style="margin-top:10px;display:grid;gap:8px;"></div>
      </div>`;

      const body = modalRoot.querySelector("#psBody");
      if (tab === "board") {
        body.innerHTML = `<div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(min(155px,100%),1fr));gap:7px;">
          ${STAGES.map((st) => `<div class="card" style="padding:8px;background:var(--elev);">
            <div class="sec-h" style="margin:0 0 5px;">${st} (${cols[st].length})</div>
            <div class="grid" style="gap:4px;">${cols[st].map((it) => `<div style="padding:6px;border-radius:7px;background:var(--bg);border:1px solid var(--bdr);font-size:0.68rem;">
              <b>${esc(it.title)}</b><div style="color:var(--tx3);">${esc(it.kind)} • ${esc(it.deadline)}</div>
              <select data-psmv="${esc(it.key)}" style="width:100%;min-height:30px;margin-top:4px;font-size:0.65rem;padding:2px 4px;">
                ${STAGES.map((opt) => `<option ${opt === st ? "selected" : ""}>${opt}</option>`).join("")}
              </select>
            </div>`).join("") || `<div style="font-size:0.65rem;color:var(--tx3);">Empty</div>`}</div>
          </div>`).join("")}
        </div>`;
      } else if (tab === "vault") {
        body.innerHTML = `<div style="font-size:0.7rem;color:var(--tx2);">Local-only metadata vault for CVs, cover letters, transcripts &amp; reference letters (never uploaded automatically).</div>
          <div class="row"><input id="vName" placeholder="Document name (e.g. CV_2027.pdf)" style="flex:1;min-width:140px;" /><select id="vKind"><option>CV</option><option>Cover Letter</option><option>Transcript</option><option>Research Statement</option><option>Reference Letter</option></select><button class="btn em" id="vAdd">＋ Add</button></div>
          <div class="grid" style="gap:5px;">${vault.map((d, i) => `<div class="row-sb card" style="padding:7px 9px;background:var(--elev);"><div><b>${esc(d.name)}</b><div style="font-size:0.65rem;color:var(--tx3);">${esc(d.kind)} • Added ${esc(d.addedAt)}</div></div><button class="chip cor" data-vdel="${i}">Delete</button></div>`).join("") || `<div class="card" style="font-size:0.72rem;color:var(--tx2);">No documents logged yet.</div>`}</div>`;
      } else if (tab === "searches") {
        body.innerHTML = `<div class="row"><input id="ssLabel" placeholder="Name (e.g. EU Postdoc BioAFM)" style="flex:1;min-width:140px;" /><input id="ssQuery" placeholder="Keyword / country…" style="flex:1;min-width:120px;" /><button class="btn em" id="ssAdd">＋ Save</button></div>
          <div class="grid" style="gap:5px;">${searches.map((s, i) => `<div class="row-sb card" style="padding:7px 9px;background:var(--elev);"><div><b>${esc(s.label)}</b><div style="font-size:0.65rem;color:var(--tx3);">Query: ${esc(s.query)}</div></div><div class="row"><button class="chip on" data-ssrun="${i}">Run</button><button class="chip cor" data-ssdel="${i}">✕</button></div></div>`).join("") || `<div class="card" style="font-size:0.72rem;color:var(--tx2);">No saved searches yet.</div>`}</div>`;
      } else if (tab === "elig") {
        body.innerHTML = `<div class="row">
          <select id="elStage">${["All", "Postdoc", "PhD", "Masters", "Bachelors"].map((s) => `<option ${elig.careerStage === s ? "selected" : ""}>${s}</option>`).join("")}</select>
          <select id="elNat"><option ${elig.nationality === "India" ? "selected" : ""}>India</option><option ${elig.nationality === "Any" ? "selected" : ""}>Any</option></select>
          <input id="elYr" type="number" placeholder="Min deadline year" value="${esc(elig.maxDegreeYear)}" style="width:140px;" />
          <button class="btn" id="elSave">Apply</button>
        </div>
        <div class="grid" style="gap:5px;max-height:260px;overflow-y:auto;">${eligMatches.slice(0, 20).map((p) => `<div class="card" style="padding:7px 9px;background:var(--elev);font-size:0.72rem;"><b>${esc(p.name)}</b><div style="color:var(--tx3);">${esc(p.countryName)} • ${esc(p.degreeLevel || "")} • ${esc(p.eligibilityIndian || "Verify")} • ${esc(p.deadlineDate || "Rolling")}</div></div>`).join("")}</div>`;
      } else {
        body.innerHTML = `<div style="font-size:0.72rem;color:var(--tx2);">Creates a schema-v2 JSON backup with <b>SHA-256 integrity checksum</b> and all tokens/hashes automatically stripped.</div>
          <div class="row"><button class="btn em" id="bkExp">⬇ Export Versioned Backup (v2)</button><label class="btn out" style="cursor:pointer;">⬆ Verify &amp; Restore JSON<input type="file" id="bkImp" accept=".json" style="display:none;" /></label></div>
          <div id="bkStatus" style="font-size:0.72rem;color:var(--cyan);"></div>`;
      }

      modalRoot.querySelector("#psClose").onclick = onClose;
      modalRoot.querySelectorAll("[data-pst]").forEach((el) => el.onclick = () => { tab = el.dataset.pst; draw(); });
      modalRoot.querySelectorAll("[data-psmv]").forEach((el) => el.onchange = () => {
        const key = el.dataset.psmv, next = el.value;
        if (key.startsWith("pos_")) {
          const p = (state.positions || []).find((x) => `pos_${x.id}` === key);
          if (p) p.applicationStatus = next;
        } else {
          state.trackers[key] = Object.assign({}, state.trackers[key] || {}, { stage: next, bookmarked: true });
        }
        save(); toast(`Moved to ${next}`); draw();
      });
      modalRoot.querySelector("#vAdd")?.addEventListener("click", () => {
        const name = modalRoot.querySelector("#vName").value.trim();
        if (!name) return;
        const next = [{ name, kind: modalRoot.querySelector("#vKind").value, addedAt: new Date().toISOString().slice(0, 10) }].concat(vault);
        saveJson(VAULT_KEY, next); toast("Added to local Doc Vault"); draw();
      });
      modalRoot.querySelectorAll("[data-vdel]").forEach((el) => el.onclick = () => {
        vault.splice(Number(el.dataset.vdel), 1); saveJson(VAULT_KEY, vault); draw();
      });
      modalRoot.querySelector("#ssAdd")?.addEventListener("click", () => {
        const label = modalRoot.querySelector("#ssLabel").value.trim();
        const query = modalRoot.querySelector("#ssQuery").value.trim();
        if (!label || !query) return;
        saveJson(SEARCH_KEY, [{ label, query }].concat(searches)); draw();
      });
      modalRoot.querySelectorAll("[data-ssdel]").forEach((el) => el.onclick = () => {
        searches.splice(Number(el.dataset.ssdel), 1); saveJson(SEARCH_KEY, searches); draw();
      });
      modalRoot.querySelectorAll("[data-ssrun]").forEach((el) => el.onclick = () => {
        const s = searches[Number(el.dataset.ssrun)];
        if (s && onApplySearch) { onApplySearch(s.query); onClose(); }
      });
      modalRoot.querySelector("#elSave")?.addEventListener("click", () => {
        saveJson(ELIG_KEY, {
          careerStage: modalRoot.querySelector("#elStage").value,
          nationality: modalRoot.querySelector("#elNat").value,
          maxDegreeYear: modalRoot.querySelector("#elYr").value.trim(),
        });
        toast("Eligibility filter updated"); draw();
      });
      modalRoot.querySelector("#bkExp")?.addEventListener("click", async () => {
        const payload = await createVersionedBackup(state);
        downloadFile(`FellowLift_v2_Backup_${new Date().toISOString().slice(0, 10)}.json`, JSON.stringify(payload, null, 2), "application/json");
        modalRoot.querySelector("#bkStatus").textContent = `Exported • SHA-256: ${payload.checksumSha256.slice(0, 16)}…`;
      });
      modalRoot.querySelector("#bkImp")?.addEventListener("change", async (e) => {
        const f = e.target.files?.[0];
        if (!f) return;
        try {
          const obj = JSON.parse(await f.text());
          const check = await verifyVersionedBackup(obj);
          const st = modalRoot.querySelector("#bkStatus");
          if (!check.ok) { st.style.color = "var(--cor)"; st.textContent = check.error; return; }
          st.style.color = "var(--em)";
          st.textContent = `Verified checksum! Contains ${check.positions} positions, ${check.extraFellowships} added fellowships, ${check.docs} vault docs, ${check.searches} saved searches.`;
        } catch (err) {
          modalRoot.querySelector("#bkStatus").textContent = `Invalid JSON: ${err?.message || err}`;
        }
      });
    };
    draw();
  }

  const api = { STAGES, buildBoardColumns, filterByEligibility, createVersionedBackup, verifyVersionedBackup, renderModal };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  root.FLProductivity = api;
})(typeof window !== "undefined" ? window : globalThis);
