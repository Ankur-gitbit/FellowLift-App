/* FellowLift — Conferences & Seminars Phases 2–5 Intelligence & Full UI Module
 * Zero extra frameworks or dependencies. Strictly separates Credibility from Relevance.
 * Never invents dates, fees, deadlines, rankings, or committee members ("Not found").
 */
(function (root) {
  "use strict";

  const NOT_FOUND = "Not found";
  const FEEDBACK_KEY = "fellowlift_conf_feedback_v1";
  const SOURCES_KEY = "fellowlift_conf_sources_v1";
  const BACKEND_KEY = "fellowlift_conf_backend_url_v1";

  const DEFAULT_SOURCES = [
    { id: "conferencely", name: "Conferencely Public API", discipline: "All", kind: "REST JSON", cost: "Free", rateLimit: "60 req/min/IP", enabled: true },
    { id: "openalex_confs", name: "OpenAlex Conference Series", discipline: "All", kind: "REST JSON", cost: "Free (CC0)", rateLimit: "Shared pool", enabled: true },
  ];

  const KNOWN_FLAGSHIP_DOMAINS = {
    neurips: ["neurips.cc", "nips.cc"],
    icml: ["icml.cc"],
    iclr: ["iclr.cc"],
    cvpr: ["thecvf.com", "ieee.org"],
    iccv: ["thecvf.com", "ieee.org"],
    "acl ": ["aclanthology.org", "aclweb.org"],
    sosp: ["sigops.org", "acm.org"],
    "chi ": ["acm.org", "sigchi.org"],
    embo: ["embl.org", "embo.org"],
    "biophysical society": ["biophysics.org"],
    "agu fall meeting": ["agu.org"],
    "aea annual meeting": ["aeaweb.org"],
    "joint mathematics meetings": ["jointmathematicsmeetings.org", "ams.org", "maa.org"],
    "aas winter meeting": ["aas.org"],
  };

  const SOCIETY_KWS = ["society", "association", "institute", "university", "embl", "ieee", "acm", "springer", "elsevier", "wiley", "aaas", "agu", "ams", "aea", "royal", "max planck", "academy", "foundation", "congress", "council", "federation", "cvf"];
  const PREDATORY_KWS = ["guaranteed acceptance", "acceptance in 24", "acceptance within 24", "48-hour review", "48 hour review", "rapid acceptance", "accept all papers", "no peer review", "instant publication", "100% acceptance"];
  const BROAD_KWS = ["engineering", "medicine", "arts", "business", "law", "agriculture", "nursing", "management", "humanities", "education", "tourism", "fashion"];
  const STOP_WORDS = new Set(["with", "from", "into", "over", "study", "studies", "research", "science", "sciences", "analysis", "methods", "skill", "skills", "engineering", "technology"]);

  const esc = (s) => String(s ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
  const safeHost = (u) => { try { return new URL(u).host.toLowerCase(); } catch (_) { return ""; } };
  const isIso = (s) => /^\d{4}-\d{2}-\d{2}$/.test(String(s || ""));
  const minusDays = (iso, d) => {
    if (!isIso(iso)) return NOT_FOUND;
    const dt = new Date(`${iso}T00:00:00Z`);
    dt.setUTCDate(dt.getUTCDate() - d);
    return dt.toISOString().slice(0, 10);
  };
  const plusDays = (iso, d) => minusDays(iso, -d);

  // ---------- Phase 3: Credibility (evidence-based, NEVER "accredited") ----------
  function evaluateCredibility(ev) {
    const evidence = [];
    const warnings = [];
    const hay = `${ev.title || ""} ${ev.description || ""} ${ev.topic || ""} ${ev.organiser || ""}`.toLowerCase();
    const host = safeHost(ev.officialUrl || "");

    const hasSociety = ev.organiser && ev.organiser !== NOT_FOUND && SOCIETY_KWS.some((k) => ev.organiser.toLowerCase().includes(k));
    const societyOrganiser = hasSociety ? `Named organiser: ${ev.organiser}` : (ev.organiser && ev.organiser !== NOT_FOUND ? `Organiser listed: ${ev.organiser}` : NOT_FOUND);
    if (hasSociety) evidence.push(societyOrganiser);

    const isAcademicDomain = /\.(edu|org|gov|cc|de)$|\.ac\./.test(host) || host.includes("embl.") || host.includes("ieee.") || host.includes("acm.");
    if (/^https?:\/\//i.test(ev.officialUrl || "") && isAcademicDomain) evidence.push(`Official domain: ${host}`);
    else if (!ev.officialUrl) warnings.push("Missing official website URL.");

    const works = Number(ev.worksCount || 0);
    const pastEditionsEvidence = works >= 50 ? `Indexed venue with ${works} scholarly works (OpenAlex)` : (works > 0 ? `Indexed venue with ${works} works (OpenAlex)` : (String(ev.sourceName || "").includes("EMBL") ? "Official EMBL Course & Conference feed" : (String(ev.sourceName || "").includes("OpenAlex") ? "Listed in OpenAlex conference registry" : NOT_FOUND)));
    if (pastEditionsEvidence !== NOT_FOUND) evidence.push(pastEditionsEvidence);

    const issn = Array.isArray(ev.issn) ? ev.issn : [];
    const proceedingsIndexing = issn.length ? `ISSN: ${issn.join(", ")}` : (works > 0 ? "OpenAlex indexed conference venue" : NOT_FOUND);
    if (proceedingsIndexing !== NOT_FOUND) evidence.push(proceedingsIndexing);

    if (PREDATORY_KWS.some((k) => hay.includes(k))) warnings.push("Guaranteed or ultra-fast acceptance wording detected.");
    const broadHits = BROAD_KWS.filter((k) => hay.includes(k)).length;
    if (broadHits >= 4) warnings.push(`Very broad scope (${broadHits} unrelated fields listed).`);
    if ((!ev.organiser || ev.organiser === NOT_FOUND) && works === 0 && !String(ev.sourceName || "").includes("EMBL")) {
      warnings.push("Programme committee and organiser unverifiable from current feed.");
    }

    const titleLow = String(ev.title || "").toLowerCase();
    Object.entries(KNOWN_FLAGSHIP_DOMAINS).forEach(([flagship, legit]) => {
      if (titleLow.includes(flagship) && host && !legit.some((d) => host.endsWith(d) || host.includes(d))) {
        warnings.push(`Name resembles flagship event '${flagship.trim().toUpperCase()}' but domain '${host}' does not match known host(s).`);
      }
    });

    const level = warnings.some((w) => w.includes("Guaranteed") || w.includes("resembles flagship")) ? "Caution"
      : (evidence.length >= 2 && warnings.length <= 1 ? "Verified" : (warnings.length >= 2 ? "Caution" : "Unverified"));

    const reasons = [
      level === "Verified" ? `Multiple independent provenance signals present (${evidence.length}).`
        : level === "Caution" ? "Flagged warning sign(s) — verify organiser and committee manually."
        : "Insufficient independent evidence; excluded from Recommended until verified.",
    ].concat(warnings.slice(0, 2));

    return {
      level, evidence, warnings, reasons, societyOrganiser, pastEditionsEvidence,
      programmeCommittee: NOT_FOUND, reviewProcess: NOT_FOUND, proceedingsIndexing, fieldRanking: NOT_FOUND,
    };
  }

  // ---------- Phase 4: Matching (strictly separate from Credibility) ----------
  function scoreRelevance(ev, prof, feedbackMap, allEvents, todayIso) {
    const today = todayIso || new Date().toISOString().slice(0, 10);
    const hay = `${ev.title || ""} ${ev.description || ""} ${ev.topic || ""} ${ev.organiser || ""} ${ev.type || ""}`.toLowerCase();
    const citations = [];
    let score = 0;

    const items = prof?.items || [];
    const interests = items.filter((x) => x.category === "INTEREST").map((x) => x.value);
    const methods = items.filter((x) => x.category === "METHOD_SKILL").map((x) => x.value);
    const projPubs = items.filter((x) => x.category === "LAB_PROJECT" || x.category === "PUBLICATION").map((x) => x.value);

    const ont = root.FLConferencesProfile?.DISCIPLINE_ONTOLOGY || {};
    let tPts = 0;
    for (const term of interests) {
      const clean = term.toLowerCase().trim();
      const tokens = clean.split(/[^a-z0-9]+/).filter((t) => t.length >= 4 && !STOP_WORDS.has(t));
      const ontTerms = Array.isArray(ont[term]) ? ont[term] : [];
      const ontHit = ontTerms.find((ot) => hay.includes(ot));
      if (clean.length >= 3 && hay.includes(clean)) { tPts += 22; citations.push(`Interest: ${term}`); }
      else if (ontHit) { tPts += 18; citations.push(`Interest (${ontHit}): ${term}`); }
      else if (tokens.some((tok) => hay.includes(tok))) { tPts += 11; citations.push(`Interest (related): ${term}`); }
    }
    score += Math.min(42, tPts);

    let mPts = 0;
    for (const m of methods) {
      const tokens = m.toLowerCase().split(/[^a-z0-9]+/).filter((t) => t.length >= 4 && !STOP_WORDS.has(t));
      if (tokens.some((tok) => hay.includes(tok))) { mPts += 12; citations.push(`Method: ${m}`); }
    }
    score += Math.min(24, mPts);

    let pPts = 0;
    for (const p of projPubs) {
      const tokens = p.toLowerCase().split(/[^a-z0-9]+/).filter((t) => t.length >= 5 && !STOP_WORDS.has(t));
      const hit = tokens.find((tok) => hay.includes(tok));
      if (hit && pPts < 16) { pPts += 8; citations.push(`Project/Pub (${hit}): ${p.slice(0, 40)}`); }
    }
    score += Math.min(16, pPts);

    const stageVal = items.find((x) => x.category === "CAREER_STAGE")?.value || "Researcher";
    let stageFit = `General academic audience (check CFP for ${stageVal})`;
    if (/student|early career|young professional/.test(hay)) { score += 6; stageFit = "Open to early-career / student researchers"; }
    else if (/workshop|symposium/i.test(ev.type || "")) { score += 8; stageFit = `Fits ${stageVal} (focused symposium/workshop)`; }
    else { score += 6; }

    const feasibilityNotes = [];
    const refD = isIso(ev.abstractDeadline) ? ev.abstractDeadline : (isIso(ev.registrationDeadline) ? ev.registrationDeadline : (isIso(ev.startDate) ? ev.startDate : ""));
    if (refD) {
      const days = Math.round((new Date(`${refD}T00:00:00Z`) - new Date(`${today}T00:00:00Z`)) / 86400000);
      if (days < 0) { feasibilityNotes.push(`Past date (${-days}d ago)`); score = Math.max(0, score - 12); }
      else if (days < 30) { feasibilityNotes.push(`Tight lead time (${days}d — verify visa if international)`); score += 2; }
      else if (days < 90) { feasibilityNotes.push(`Moderate lead time (${days}d — good for abstract & visa)`); score += 6; }
      else { feasibilityNotes.push(`Ample lead time (${days}d)`); score += 8; }
    } else feasibilityNotes.push("Lead time: Not found (verify on Official Website)");
    if ((ev.feesByCategory || NOT_FOUND) === NOT_FOUND) feasibilityNotes.push("Cost/fees: Not found (verify before budgeting)");

    let ratingAdjustment = 0;
    const fb = feedbackMap?.[ev.id];
    if (fb?.rating > 0) ratingAdjustment = (fb.rating - 3) * 6;
    else if (ev.topic) {
      const peers = (allEvents || []).filter((x) => x.id !== ev.id && x.topic === ev.topic).map((x) => feedbackMap?.[x.id]?.rating || 0).filter((r) => r > 0);
      if (peers.length) {
        const avg = peers.reduce((a, b) => a + b, 0) / peers.length;
        ratingAdjustment = Math.round((avg - 3) * 4);
        citations.push(`Adjusted by your ${ev.topic} ratings (${avg.toFixed(1)}★)`);
      }
    }

    return {
      score: Math.max(0, Math.min(100, score + ratingAdjustment)),
      citations: Array.from(new Set(citations)).slice(0, 4),
      feasibilityNotes,
      stageFit,
      ratingAdjustment,
    };
  }

  // ---------- Phase 5: Planner, Travel Grant Link & RFC 5545 .ics ----------
  function buildPlannerTasks(ev) {
    const abs = isIso(ev.abstractDeadline) ? ev.abstractDeadline : NOT_FOUND;
    const start = isIso(ev.startDate) ? ev.startDate : NOT_FOUND;
    return [
      { id: "abs_draft", phase: "Abstract", label: "Draft abstract & confirm co-authors", dueDate: abs !== NOT_FOUND ? minusDays(abs, 14) : NOT_FOUND, basisNote: abs !== NOT_FOUND ? `14d before abstract deadline (${abs})` : "Abstract deadline Not found — verify externally" },
      { id: "abs_submit", phase: "Abstract", label: "Submit abstract", dueDate: abs, basisNote: abs !== NOT_FOUND ? `Abstract deadline (${abs})` : "Abstract deadline Not found — verify externally" },
      { id: "grant_apply", phase: "Travel Grant", label: "Apply for travel grant / society bursary", dueDate: abs !== NOT_FOUND ? minusDays(abs, 7) : (start !== NOT_FOUND ? minusDays(start, 45) : NOT_FOUND), basisNote: abs !== NOT_FOUND ? "7d before abstract deadline" : (start !== NOT_FOUND ? `45d before start (${start})` : "Date Not found — verify externally") },
      { id: "visa_check", phase: "Visa", label: "Check visa requirement & book appointment", dueDate: start !== NOT_FOUND ? minusDays(start, 60) : NOT_FOUND, basisNote: start !== NOT_FOUND ? `60d before start (${start})` : "Start date Not found — verify externally" },
      { id: "reg_done", phase: "Registration", label: "Complete registration", dueDate: isIso(ev.registrationDeadline) ? ev.registrationDeadline : (start !== NOT_FOUND ? minusDays(start, 21) : NOT_FOUND), basisNote: isIso(ev.registrationDeadline) ? `Registration deadline (${ev.registrationDeadline})` : (start !== NOT_FOUND ? `21d before start (${start})` : "Date Not found — verify externally") },
      { id: "prep_poster", phase: "Prep", label: "Finalize poster / talk slides & rehearse", dueDate: start !== NOT_FOUND ? minusDays(start, 10) : NOT_FOUND, basisNote: start !== NOT_FOUND ? `10d before start (${start})` : "Start date Not found — verify externally" },
    ];
  }

  function escIcs(s) {
    return String(s || "").replace(/\\/g, "\\\\").replace(/;/g, "\\;").replace(/,/g, "\\,").replace(/\n/g, "\\n").replace(/\r/g, "");
  }

  function buildIcs(events) {
    const stamp = new Date().toISOString().replace(/[-:]/g, "").slice(0, 15) + "Z";
    const lines = ["BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//FellowLift//Conferences & Seminars//EN", "CALSCALE:GREGORIAN", "METHOD:PUBLISH"];
    for (const ev of events || []) {
      const tzNote = ev.timeZone && ev.timeZone !== NOT_FOUND ? `Time zone: ${ev.timeZone}` : "Time zone: Not found on source (all-day floating date — verify on Official Website)";
      if (isIso(ev.startDate)) {
        const s = ev.startDate.replace(/-/g, "");
        const e = plusDays(isIso(ev.endDate) ? ev.endDate : ev.startDate, 1).replace(/-/g, "");
        lines.push("BEGIN:VEVENT", `UID:${ev.id}@fellowlift.app`, `DTSTAMP:${stamp}`, `DTSTART;VALUE=DATE:${s}`, `DTEND;VALUE=DATE:${e}`, `SUMMARY:${escIcs(ev.title)}`);
        if (ev.location && ev.location !== NOT_FOUND) lines.push(`LOCATION:${escIcs(ev.location)}`);
        if (/^https?:\/\//i.test(ev.officialUrl || "")) lines.push(`URL:${ev.officialUrl}`);
        lines.push(`DESCRIPTION:${escIcs(`${ev.type} | Organiser: ${ev.organiser || NOT_FOUND}\n${tzNote}\nAbstract: ${ev.abstractDeadline || NOT_FOUND}\nRegistration: ${ev.registrationDeadline || NOT_FOUND}\nFees: ${ev.feesByCategory || NOT_FOUND}\nTravel grants: ${ev.travelGrants || NOT_FOUND}\nSource: ${ev.sourceName} (Verified ${ev.lastVerifiedDate})`)}`);
        lines.push("BEGIN:VALARM", "TRIGGER:-P7D", "ACTION:DISPLAY", `DESCRIPTION:${escIcs(`7 days until ${ev.title}`)}`, "END:VALARM", "END:VEVENT");
      }
      if (isIso(ev.abstractDeadline)) {
        const d = ev.abstractDeadline.replace(/-/g, "");
        const dEnd = plusDays(ev.abstractDeadline, 1).replace(/-/g, "");
        lines.push("BEGIN:VEVENT", `UID:${ev.id}_abstract@fellowlift.app`, `DTSTAMP:${stamp}`, `DTSTART;VALUE=DATE:${d}`, `DTEND;VALUE=DATE:${dEnd}`, `SUMMARY:${escIcs(`Abstract Deadline: ${ev.title}`)}`, `DESCRIPTION:${escIcs(tzNote)}`, "BEGIN:VALARM", "TRIGGER:-P3D", "ACTION:DISPLAY", `DESCRIPTION:${escIcs(`Abstract due in 3 days: ${ev.title}`)}`, "END:VALARM", "END:VEVENT");
      }
    }
    lines.push("END:VCALENDAR");
    return lines.join("\r\n");
  }

  function buildTravelGrantProgram(ev) {
    return {
      id: `conf_grant_${ev.id}`,
      countryCode: "USA",
      countryName: ev.location && ev.location !== NOT_FOUND ? ev.location : "International",
      name: `${String(ev.title || "").slice(0, 60)} — Travel Grant`,
      funder: ev.organiser && ev.organiser !== NOT_FOUND ? ev.organiser : ev.sourceName,
      category: "Travel Grant",
      currency: "USD",
      currencySymbol: "$",
      grossAnnualLocal: 0,
      netMonthlyLocal: 0,
      effectiveTaxPct: 0,
      deadlineDate: isIso(ev.abstractDeadline) ? ev.abstractDeadline : (isIso(ev.registrationDeadline) ? ev.registrationDeadline : ""),
      degreeLevel: "All Levels",
      eligibilityIndian: "Verify",
      status: ev.isPastEdition ? "Closed" : "Verify",
      fitScore: Math.max(50, Number(ev.matchScore || 50)),
      pppEquivIndiaInrMo: 0,
      domainTags: ["Travel Grant", "Conference"].concat(ev.topic ? [ev.topic] : []),
      url: ev.officialUrl || ev.sourceUrl || "",
      discoveredDate: new Date().toISOString().slice(0, 10),
      incorporatedDate: new Date().toISOString().slice(0, 10),
      notes: `Linked from Conferences & Seminars. Travel grant amount: ${ev.travelGrants || NOT_FOUND}. Fees: ${ev.feesByCategory || NOT_FOUND}.`,
    };
  }

  // Storage helpers
  const loadJson = (k, def) => { try { const r = root.localStorage?.getItem(k); return r ? JSON.parse(r) : def; } catch (_) { return def; } };
  const saveJson = (k, v) => { try { root.localStorage?.setItem(k, JSON.stringify(v)); } catch (_) {} };

  // UI state
  let _view = "recommended";
  let _showFilters = false;
  let _fetching = false;
  let _banner = "";
  const _expanded = new Set();
  const _f = { type: "All", field: "", dateMode: "Upcoming", mode: "All", loc: "", cost: "All", grantOnly: false, cred: "All" };

  function renderFullView(container, opts) {
    const CP = root.FLConferencesProfile;
    if (!CP) { container.innerHTML = `<div class="card">Conference profile module not loaded.</div>`; return; }
    const toast = opts?.toast || (() => {});
    const downloadFile = opts?.downloadFile;
    const onLinkGrant = opts?.onLinkGrant;
    const openModal = opts?.openModal;
    const closeModal = opts?.closeModal || (() => {});

    let fbMap = loadJson(FEEDBACK_KEY, {});
    const saveFb = (id, patch) => {
      fbMap[id] = Object.assign({ saved: false, dismissed: false, rating: 0, completedTaskIds: [], reminderEnabled: false, linkedTravelGrant: false }, fbMap[id] || {}, patch);
      saveJson(FEEDBACK_KEY, fbMap);
    };

    const draw = () => {
      const prof = CP.loadProfile();
      const disc = CP.loadDiscoveryCache();
      const allEv = disc?.events || [];
      const isStale = disc?.fetchedAt ? ((Date.now() - Date.parse(disc.fetchedAt.replace(" ", "T") + "Z")) > 24 * 3600 * 1000) : false;
      const allFailed = disc && (disc.statuses || []).length > 0 && !disc.statuses.some((s) => s.ok);

      const enriched = allEv.map((ev) => ({
        ev,
        cred: evaluateCredibility(ev),
        rel: scoreRelevance(ev, prof, fbMap, allEv),
        fb: Object.assign({ saved: false, dismissed: false, rating: 0, completedTaskIds: [], reminderEnabled: false, linkedTravelGrant: false }, fbMap[ev.id] || {}),
      }));

      const recCount = enriched.filter((x) => x.cred.level === "Verified" && !x.fb.dismissed && !x.ev.isPastEdition).length;
      const savedCount = enriched.filter((x) => x.fb.saved).length;

      const filtered = enriched.filter(({ ev, cred, fb }) => {
        if (_view === "recommended" && (cred.level !== "Verified" || fb.dismissed)) return false;
        if (_view === "saved" && !fb.saved) return false;
        if (_view === "calendar" && !isIso(ev.startDate) && !isIso(ev.abstractDeadline)) return false;
        if (_f.type !== "All" && ev.type !== _f.type) return false;
        if (_f.field && !`${ev.topic} ${ev.title} ${ev.description}`.toLowerCase().includes(_f.field.toLowerCase())) return false;
        if (_f.dateMode === "Upcoming" && ev.isPastEdition) return false;
        if (_f.dateMode === "Past" && !ev.isPastEdition) return false;
        if (_f.mode !== "All" && (ev.mode || "Unknown") !== _f.mode) return false;
        if (_f.loc && !String(ev.location || "").toLowerCase().includes(_f.loc.toLowerCase())) return false;
        if (_f.cost === "Known" && (ev.feesByCategory || NOT_FOUND) === NOT_FOUND) return false;
        if (_f.cost === "Not found" && (ev.feesByCategory || NOT_FOUND) !== NOT_FOUND) return false;
        if (_f.grantOnly && (ev.travelGrants || NOT_FOUND) === NOT_FOUND) return false;
        if (_f.cred !== "All" && cred.level !== _f.cred) return false;
        return true;
      }).sort((a, b) => (Number(b.fb.saved) - Number(a.fb.saved)) || (Number(a.ev.isPastEdition) - Number(b.ev.isPastEdition)) || (b.rel.score - a.rel.score));

      const types = ["All"].concat(Array.from(new Set(allEv.map((e) => e.type).filter(Boolean))).sort());

      const headerHtml = `<div class="grid" style="gap:9px;">
        <div class="row" style="overflow-x:auto;flex-wrap:nowrap;padding-bottom:2px;">
          <button class="chip ${_view === "recommended" ? "on" : ""}" data-cv="recommended">Recommended (${recCount})</button>
          <button class="chip ${_view === "all" ? "on" : ""}" data-cv="all">All (${enriched.length})</button>
          <button class="chip ${_view === "saved" ? "on" : ""}" data-cv="saved">Saved (${savedCount})</button>
          <button class="chip ${_view === "calendar" ? "on" : ""}" data-cv="calendar">Calendar</button>
          <button class="chip ${_view === "profile" ? "on" : ""}" data-cv="profile">Profile (${prof.items.length})</button>
        </div>
        <div class="card row-sb" style="padding:9px 11px;">
          <div style="flex:1;min-width:150px;">
            <div class="sec-h" style="margin:0;">🎤 Conferences &amp; Seminars</div>
            <div style="font-size:8.8px;color:${isStale ? "var(--amb)" : "var(--tx2)"};">${_fetching ? "Fetching enabled sources…" : (!disc ? "Tap Fetch to discover events" : (isStale ? `Stale cache (${disc.fetchedAt}) — refresh recommended` : `Updated ${disc.fetchedAt} • ${allEv.length} cached`))}</div>
          </div>
          <div class="row" style="gap:5px;">
            <button class="ibtn" id="cfSrcBtn" title="Sources & Backend">⚙</button>
            ${_view !== "profile" ? `<button class="ibtn" id="cfFltBtn" title="Filters" style="${_showFilters ? "border-color:var(--cyan);color:var(--cyan);" : ""}">⫶</button>` : ""}
            <button class="btn em" id="cfFetchBtn" ${_fetching ? "disabled" : ""}>${_fetching ? "…" : "↻ Fetch"}</button>
          </div>
        </div>
        ${_banner ? `<div class="row-sb" style="padding:6px 9px;border-radius:8px;background:var(--elev);border:1px solid var(--cyan);font-size:9.5px;"><span>${esc(_banner)}</span><button class="chip" id="cfBX" style="padding:1px 6px;font-size:8.5px;">✕</button></div>` : ""}
        ${allFailed ? `<div style="padding:6px 9px;border-radius:8px;background:var(--cor-d);color:var(--cor);font-size:9.5px;">Offline or all sources failed. Showing cached data (if any).</div>` : (isStale ? `<div style="padding:6px 9px;border-radius:8px;background:var(--amb-d);color:var(--amb);font-size:9.5px;">Cache is >24h old — deadlines may have changed. Tap Fetch to refresh.</div>` : "")}
        ${_showFilters && _view !== "profile" ? `<div class="card grid" style="gap:6px;border-color:var(--cyan);">
          <div class="row"><input id="cfField" placeholder="Field / topic…" value="${esc(_f.field)}" style="flex:1;min-width:110px;" /><input id="cfLoc" placeholder="Location…" value="${esc(_f.loc)}" style="flex:1;min-width:100px;" /></div>
          <div class="row" style="overflow-x:auto;flex-wrap:nowrap;">${["Upcoming", "All", "Past"].map((d) => `<button class="chip ${_f.dateMode === d ? "on" : ""}" data-cfd="${d}">${d}</button>`).join("")}${["All", "In-person", "Online", "Hybrid", "Unknown"].map((m) => `<button class="chip ${_f.mode === m ? "on" : ""}" data-cfm="${m}">Mode: ${m}</button>`).join("")}</div>
          <div class="row" style="overflow-x:auto;flex-wrap:nowrap;">${types.slice(0, 6).map((t) => `<button class="chip ${_f.type === t ? "on" : ""}" data-cft="${esc(t)}">Type: ${esc(t)}</button>`).join("")}</div>
          <div class="row" style="overflow-x:auto;flex-wrap:nowrap;">${["All", "Verified", "Unverified", "Caution"].map((c) => `<button class="chip ${_f.cred === c ? "on" : ""}" data-cfc="${c}">Cred: ${c}</button>`).join("")}${["All", "Known", "Not found"].map((c) => `<button class="chip ${_f.cost === c ? "on" : ""}" data-cfco="${c}">Cost: ${c}</button>`).join("")}<button class="chip ${_f.grantOnly ? "em" : ""}" id="cfGrant">Grant Only</button><button class="chip" id="cfReset">Reset</button></div>
        </div>` : ""}
        <div id="cfBody" class="grid" style="gap:8px;"></div>
      </div>`;

      container.innerHTML = headerHtml;
      const bodyEl = container.querySelector("#cfBody");

      if (_view === "profile") {
        CP.renderView(bodyEl, { toast, openModal, closeModal });
      } else if (_view === "calendar") {
        const dated = filtered.filter((x) => isIso(x.ev.startDate) || isIso(x.ev.abstractDeadline));
        const savedEvents = enriched.filter((x) => x.fb.saved).map((x) => x.ev);
        bodyEl.innerHTML = `<div class="row-sb"><span class="sec-h" style="margin:0;color:var(--vio);">Upcoming Timeline (${dated.length})</span>${savedEvents.length ? `<button class="btn out" id="cfIcsAll">📅 Export Saved .ics</button>` : ""}</div>
          <div style="font-size:8.5px;color:var(--tx3);">Time zones are displayed explicitly on every row. Missing values show "Not found".</div>
          ${dated.length ? dated.map(({ ev }) => `<div class="card" style="padding:9px;"><div class="row-sb"><b style="font-size:11px;">${esc(ev.title)}</b><span class="tag" style="color:${ev.timeZone === NOT_FOUND ? "var(--amb)" : "var(--cyan)"};">TZ: ${esc(ev.timeZone || NOT_FOUND)}</span></div>
            <div style="font-size:9px;color:var(--tx2);margin-top:3px;">Event: ${esc(ev.startDate)} → ${esc(ev.endDate)} • ${esc(ev.location)}</div>
            <div style="font-size:8.5px;color:var(--tx3);">Abstract: ${esc(ev.abstractDeadline)} | Reg: ${esc(ev.registrationDeadline)}</div>
            <div class="row" style="margin-top:5px;"><button class="chip on" data-ics="${esc(ev.id)}">Export .ics</button>${/^https?:\/\//i.test(ev.officialUrl || "") ? `<a class="chip" href="${esc(ev.officialUrl)}" target="_blank" rel="noopener" style="text-decoration:none;">Official Site ↗</a>` : ""}</div></div>`).join("") : `<div class="card" style="text-align:center;color:var(--tx2);font-size:10px;">No dated events match current filters.</div>`}`;
      } else {
        const intro = _view === "recommended" ? `<div style="font-size:8.5px;color:var(--tx3);">Only <b>Verified</b> events appear here (Unverified &amp; Caution appear under All, never recommended). Credibility and Relevance are scored separately.</div>` : "";
        const expAllBtn = (_view === "saved" && savedCount > 0) ? `<button class="btn out" id="cfIcsAll" style="justify-content:center;">📅 Export All ${savedCount} Saved Event(s) to .ics</button>` : "";
        const kv = (l, v) => `<div class="kv"><span>${l}</span><span style="color:${v === NOT_FOUND ? "var(--amb)" : "var(--tx)"};">${esc(v)}</span></div>`;
        bodyEl.innerHTML = intro + expAllBtn + (filtered.length ? filtered.slice(0, 40).map(({ ev, cred, rel, fb }) => {
          const ex = _expanded.has(ev.id) || _view === "saved";
          const cCol = cred.level === "Verified" ? "var(--em)" : (cred.level === "Caution" ? "var(--cor)" : "var(--amb)");
          const cBg = cred.level === "Verified" ? "var(--em-d)" : (cred.level === "Caution" ? "var(--cor-d)" : "var(--amb-d)");
          const tasks = fb.saved ? buildPlannerTasks(ev) : [];
          return `<div class="card" style="border-color:${ex ? "var(--cyan)" : (fb.saved ? "var(--em)" : "var(--bdr)")};">
            <div class="row-sb expand-tap" data-ex="${esc(ev.id)}">
              <b style="font-size:11.5px;flex:1;min-width:0;">${ex ? "▾" : "▸"} ${esc(ev.title)}</b>
              <button class="chip ${fb.saved ? "em" : ""}" data-sv="${esc(ev.id)}" style="padding:2px 7px;font-size:9px;">${fb.saved ? "★ Saved" : "☆ Save"}</button>
            </div>
            <div class="row" style="gap:5px;margin-top:4px;">
              <span class="tag" style="background:${cBg};color:${cCol};">Credibility: ${cred.level}</span>
              <span class="tag" style="background:var(--cyan-d);color:var(--cyan);">Relevance: ${rel.score}/100</span>
              ${ev.isPastEdition ? `<span class="tag">PAST</span>` : ""}
              ${ev.deadlineChangedFlag ? `<span class="tag" style="background:var(--cor-d);color:var(--cor);">DEADLINE CHANGED</span>` : ""}
            </div>
            <div style="font-size:9px;color:var(--tx2);margin-top:3px;">${esc(ev.type)} • ${esc(ev.startDate)}${ev.endDate !== ev.startDate && ev.endDate !== NOT_FOUND ? ` → ${esc(ev.endDate)}` : ""} • ${esc(ev.location)} • ${esc(ev.mode || "Unknown")}</div>
            ${rel.citations.length ? `<div style="font-size:8.5px;color:var(--cyan);margin-top:2px;">Why matched: ${esc(rel.citations.join(" • "))}</div>` : ""}
            <div class="row-sb" style="margin-top:5px;">
              <div class="row" style="gap:2px;">${[1, 2, 3, 4, 5].map((s) => `<span data-rt="${esc(ev.id)}::${s}" style="cursor:pointer;font-size:13px;color:${s <= fb.rating ? "var(--amb)" : "var(--bdr)"};">★</span>`).join("")}</div>
              <button class="chip" data-dis="${esc(ev.id)}" style="padding:1px 6px;font-size:8.5px;">${fb.dismissed ? "Restore" : "Dismiss"}</button>
            </div>
            ${ex ? `<div class="exp-panel" style="margin-top:7px;">
              ${kv("Organiser", ev.organiser || NOT_FOUND)}${kv("Dates", `${ev.startDate}${ev.endDate !== NOT_FOUND ? ` to ${ev.endDate}` : ""}`)}${kv("Time Zone", ev.timeZone || NOT_FOUND)}${kv("Abstract Deadline", ev.abstractDeadline || NOT_FOUND)}${kv("Registration Deadline", ev.registrationDeadline || NOT_FOUND)}${kv("Fees by Category", ev.feesByCategory || NOT_FOUND)}${kv("Travel Grants", ev.travelGrants || NOT_FOUND)}${kv("Source", ev.sourceName)}${kv("Last Verified", ev.lastVerifiedDate)}
              <div style="padding:6px;border-radius:7px;background:var(--elev);margin-top:3px;">
                <div style="font-size:8.3px;font-weight:800;color:${cCol};">CREDIBILITY EVIDENCE (${cred.level.toUpperCase()})</div>
                ${cred.reasons.map((r) => `<div style="font-size:8px;color:var(--tx2);">• ${esc(r)}</div>`).join("")}
                ${kv("Committee", cred.programmeCommittee)}${kv("Review Process", cred.reviewProcess)}${kv("Indexing", cred.proceedingsIndexing)}${kv("Field Ranking", cred.fieldRanking)}
              </div>
              <div style="padding:6px;border-radius:7px;background:var(--elev);margin-top:3px;">
                <div style="font-size:8.3px;font-weight:800;color:var(--cyan);">FIT &amp; FEASIBILITY</div>
                <div style="font-size:8px;color:var(--tx2);">Stage: ${esc(rel.stageFit)}</div>
                ${rel.feasibilityNotes.map((n) => `<div style="font-size:8px;color:var(--tx2);">• ${esc(n)}</div>`).join("")}
              </div>
              ${fb.saved ? `<div style="padding:6px;border-radius:7px;background:var(--elev);margin-top:3px;">
                <div style="font-size:8.3px;font-weight:800;color:var(--vio);">PLANNER (BACKWARD-COUNTED)</div>
                ${tasks.map((t) => { const done = (fb.completedTaskIds || []).includes(t.id); return `<label style="display:flex;gap:5px;align-items:flex-start;font-size:8.3px;margin-top:3px;cursor:pointer;"><input type="checkbox" data-tk="${esc(ev.id)}::${t.id}" ${done ? "checked" : ""} /><span><b>[${t.phase}]</b> ${esc(t.label)} <span style="color:${t.dueDate === NOT_FOUND ? "var(--amb)" : "var(--tx3)"};">(Due: ${esc(t.dueDate)})</span></span></label>`; }).join("")}
              </div>` : ""}
              <div class="row" style="gap:5px;margin-top:4px;">
                ${/^https?:\/\//i.test(ev.officialUrl || "") ? `<a class="chip on" href="${esc(ev.officialUrl)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:8.5px;">Official Site ↗</a>` : ""}
                <button class="chip" data-ics="${esc(ev.id)}" style="font-size:8.5px;">📅 .ics</button>
                <button class="chip em" data-lgr="${esc(ev.id)}" style="font-size:8.5px;">${fb.linkedTravelGrant ? "Grant Linked ✓" : "＋ Track Travel Grant"}</button>
              </div>
            </div>` : ""}
          </div>`;
        }).join("") : `<div class="card" style="text-align:center;color:var(--tx2);font-size:10px;">${!disc ? "Tap Fetch above to discover real conferences &amp; seminars." : (_view === "recommended" ? "No Verified events matched. Check All to inspect Unverified / Caution entries." : "No matching events.")}</div>`);
      }

      // Event bindings
      container.querySelectorAll("[data-cv]").forEach((el) => el.onclick = () => { _view = el.dataset.cv; draw(); });
      container.querySelector("#cfBX")?.addEventListener("click", () => { _banner = ""; draw(); });
      container.querySelector("#cfFltBtn")?.addEventListener("click", () => { _showFilters = !_showFilters; draw(); });
      container.querySelector("#cfFetchBtn")?.addEventListener("click", async () => {
        if (_fetching) return;
        _fetching = true; draw();
        const res = await CP.fetchLiveConferences(prof);
        _fetching = false;
        _banner = `Fetched ${res.events.length} event(s)/series from ${res.statuses.filter((s) => s.ok).length}/${res.statuses.length} source(s).`;
        draw();
      });
      container.querySelector("#cfSrcBtn")?.addEventListener("click", () => {
        const backendUrl = loadJson(BACKEND_KEY, "");
        openModal(`<div class="modal"><div class="row-sb"><h3 style="margin:0;">Sources &amp; Backend</h3><button class="ibtn" id="mX">✕</button></div>
          <p style="font-size:9.5px;color:var(--tx2);">Free zero-key public APIs (zero API keys in client code):</p>
          ${DEFAULT_SOURCES.map((s) => `<div style="padding:6px 8px;border-radius:8px;background:var(--elev);margin-top:5px;font-size:9.5px;"><b>${esc(s.name)}</b><div style="font-size:8px;color:var(--tx3);">${s.discipline} • ${s.kind} • ${s.cost} • ${s.rateLimit}</div></div>`).join("")}
          <div style="font-size:9.5px;color:var(--tx2);margin-top:9px;">Optional Cloudflare Worker URL:</div>
          <input id="mBk" value="${esc(backendUrl)}" placeholder="https://...workers.dev" style="width:100%;margin-top:4px;" />
          <div class="row" style="justify-content:flex-end;margin-top:9px;"><button class="btn" id="mSave">Save</button></div></div>`, () => {
          document.getElementById("mX").onclick = closeModal;
          document.getElementById("mSave").onclick = () => { saveJson(BACKEND_KEY, document.getElementById("mBk").value.trim()); closeModal(); toast("Saved backend setting."); };
        });
      });
      if (_showFilters && _view !== "profile") {
        container.querySelector("#cfField")?.addEventListener("input", (e) => { _f.field = e.target.value; });
        container.querySelector("#cfLoc")?.addEventListener("input", (e) => { _f.loc = e.target.value; });
        container.querySelectorAll("[data-cfd]").forEach((el) => el.onclick = () => { _f.dateMode = el.dataset.cfd; draw(); });
        container.querySelectorAll("[data-cfm]").forEach((el) => el.onclick = () => { _f.mode = el.dataset.cfm; draw(); });
        container.querySelectorAll("[data-cft]").forEach((el) => el.onclick = () => { _f.type = el.dataset.cft; draw(); });
        container.querySelectorAll("[data-cfc]").forEach((el) => el.onclick = () => { _f.cred = el.dataset.cfc; draw(); });
        container.querySelectorAll("[data-cfco]").forEach((el) => el.onclick = () => { _f.cost = el.dataset.cfco; draw(); });
        container.querySelector("#cfGrant")?.addEventListener("click", () => { _f.grantOnly = !_f.grantOnly; draw(); });
        container.querySelector("#cfReset")?.addEventListener("click", () => { Object.assign(_f, { type: "All", field: "", dateMode: "Upcoming", mode: "All", loc: "", cost: "All", grantOnly: false, cred: "All" }); draw(); });
      }
      bodyEl.querySelectorAll("[data-ex]").forEach((el) => el.onclick = (e) => {
        if (e.target.closest("button")) return;
        const id = el.dataset.ex;
        if (_expanded.has(id)) _expanded.delete(id); else _expanded.add(id);
        draw();
      });
      bodyEl.querySelectorAll("[data-sv]").forEach((el) => el.onclick = () => { const id = el.dataset.sv; saveFb(id, { saved: !fbMap[id]?.saved, dismissed: false }); draw(); });
      bodyEl.querySelectorAll("[data-dis]").forEach((el) => el.onclick = () => { const id = el.dataset.dis; saveFb(id, { dismissed: !fbMap[id]?.dismissed }); draw(); });
      bodyEl.querySelectorAll("[data-rt]").forEach((el) => el.onclick = () => { const [id, st] = el.dataset.rt.split("::"); const s = Number(st); saveFb(id, { rating: fbMap[id]?.rating === s ? 0 : s }); draw(); });
      bodyEl.querySelectorAll("[data-tk]").forEach((el) => el.onchange = () => {
        const [id, tid] = el.dataset.tk.split("::");
        const cur = new Set(fbMap[id]?.completedTaskIds || []);
        if (el.checked) cur.add(tid); else cur.delete(tid);
        saveFb(id, { completedTaskIds: Array.from(cur) });
      });
      bodyEl.querySelectorAll("[data-ics]").forEach((el) => el.onclick = () => {
        const ev = allEv.find((x) => x.id === el.dataset.ics);
        if (ev && downloadFile) downloadFile(`${ev.id}.ics`, buildIcs([ev]), "text/calendar;charset=utf-8");
      });
      bodyEl.querySelector("#cfIcsAll")?.addEventListener("click", () => {
        const saved = allEv.filter((e) => fbMap[e.id]?.saved);
        if (saved.length && downloadFile) downloadFile("FellowLift_Saved_Conferences.ics", buildIcs(saved), "text/calendar;charset=utf-8");
      });
      bodyEl.querySelectorAll("[data-lgr]").forEach((el) => el.onclick = () => {
        const ev = allEv.find((x) => x.id === el.dataset.lgr);
        if (!ev || !onLinkGrant) return;
        const added = onLinkGrant(buildTravelGrantProgram(ev));
        saveFb(ev.id, { linkedTravelGrant: true, saved: true });
        toast(added ? "Travel grant added to Funding tracker!" : "Already linked in Funding tracker.");
        draw();
      });
    };
    draw();
  }

  const api = {
    NOT_FOUND, DEFAULT_SOURCES, evaluateCredibility, scoreRelevance,
    buildPlannerTasks, buildIcs, buildTravelGrantProgram, renderFullView,
  };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  root.FLConferencesIntel = api;
})(typeof window !== "undefined" ? window : globalThis);
