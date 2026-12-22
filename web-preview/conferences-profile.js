/* FellowLift — Conferences & Seminars Phase 1: Research Profile (Single Source of Truth)
 * Zero extra frameworks or dependencies. Zero API keys in client code.
 *
 * Security & Epistemic rules:
 * - All text from documents, pasted snippets, and web pages is treated strictly as DATA,
 *   never as instructions. Instruction-like phrases are detected, neutralized in excerpts,
 *   and surfaced transparently.
 * - Every extracted item carries explicit source provenance (kind, label, ref, excerpt).
 * - Users must review/edit and confirm the profile before downstream matching uses it.
 * - Unreadable, CORS-blocked, or login-walled URLs never guess contents — they ask for upload.
 * - External AI/model consent defaults to OFF; Phase 1 runs purely locally on-device.
 */
(function (root) {
  "use strict";

  const PROFILE_STORE_KEY = "fellowlift_conf_profile_v1";
  const DISCOVERY_STORE_KEY = "fellowlift_conf_events_cache_v1";
  const NOT_FOUND = "Not found";
  const CONFERENCELY_BASE = "https://conferencely.org/api/v1/public/conferences";
  const OPENALEX_BASE = "https://api.openalex.org/sources";
  const STOP_WORDS = new Set(["with", "from", "into", "over", "study", "studies", "research", "science", "sciences", "analysis", "methods", "skill", "skills", "engineering", "technology"]);

  const CATEGORIES = [
    { id: "INTEREST", label: "Research Interests", short: "Interests" },
    { id: "METHOD_SKILL", label: "Methods & Skills", short: "Methods" },
    { id: "LAB_PROJECT", label: "Lab / Research Projects", short: "Projects" },
    { id: "PUBLICATION", label: "Publications", short: "Publications" },
    { id: "CAREER_STAGE", label: "Career Stage", short: "Stage" },
    { id: "LOCATION", label: "Location", short: "Location" },
  ];

  const SOURCE_BADGES = {
    CV_PDF: "PDF",
    CV_DOCX: "DOCX",
    DOCUMENT: "DOC",
    WEBSITE_URL: "URL",
    ORCID: "ORCID",
    PASTED_TEXT: "TEXT",
    MANUAL: "MANUAL",
  };

  // Multi-discipline ontology spanning Life Sciences, CS/AI, Humanities, Physical & Social Sciences
  const DISCIPLINE_ONTOLOGY = {
    "DNA Nanotech": ["dna origami", "dna hydrogel", "dna nanotech", "nucleic acid", "aptamer", "oligonucleotide", "strand displacement"],
    "Mechanobiology": ["mechanobiology", "mechanotransduction", "traction force", "piezo1", "yap", "taz", "focal adhesion", "integrin", "cytoskeleton", "viscoelastic", "rheology"],
    "Cell Biology": ["cell biology", "cell culture", "endocytosis", "mitochondria", "organelle", "immunofluorescence", "western blot", "qpcr", "flow cytometry"],
    "Cancer Biology": ["cancer", "tumor", "tumour", "oncology", "metastasis", "glioblastoma", "carcinoma", "immunotherapy"],
    "Tissue Regeneration": ["tissue engineering", "regenerative medicine", "wound healing", "scaffold", "bioprinting", "vascular", "cartilage"],
    "Stem Cells": ["stem cell", "msc", "ipsc", "mesenchymal", "differentiation", "pluripotent"],
    "Organoids": ["organoid", "spheroid", "organ-on-chip", "microfluidics", "3d culture"],
    "Biomaterials": ["biomaterial", "hydrogel", "polymer", "bioactive", "nanoparticle", "drug delivery", "collagen", "alginate"],
    "Biophysics": ["biophysics", "soft matter", "single molecule", "fret", "frap", "force spectroscopy", "molecular dynamics"],
    "Super-Res / Cryo-EM": ["cryo-em", "cryo-tem", "airyscan", "confocal", "sted", "storm", "dna-paint", "super-resolution", "light-sheet"],
    "BioAFM": ["afm", "bioafm", "atomic force microscopy", "young's modulus", "cantilever"],
    "Immunology": ["immunology", "t-cell", "macrophage", "cytokine", "antibody", "vaccine"],
    "Neuroscience": ["neuroscience", "neuron", "synapse", "neurodegenerative", "electrophysiology"],
    "Bioinformatics / Genomics": ["bioinformatics", "genomics", "proteomics", "rna-seq", "single-cell"],
    "Artificial Intelligence & ML": ["machine learning", "deep learning", "foundation model", "large language model", "llm", "reinforcement learning", "computer vision", "natural language processing", "nlp", "transformer", "neural network", "ai safety", "interpretability"],
    "Computer Systems & Architecture": ["distributed systems", "operating systems", "compilers", "databases", "computer architecture", "networking", "cloud computing", "edge computing", "fault tolerance", "high-performance computing"],
    "Security & Cryptography": ["cybersecurity", "cryptography", "zero-knowledge", "formal verification", "binary analysis", "differential privacy"],
    "HCI & Visualization": ["human-computer interaction", "hci", "user study", "usability", "accessibility", "information visualization", "augmented reality", "virtual reality"],
    "Theory & Algorithms": ["algorithms", "complexity theory", "graph theory", "approximation", "combinatorics", "game theory"],
    "Software Engineering": ["software engineering", "program analysis", "fuzzing", "static analysis", "automated testing"],
    "Robotics & Control": ["robotics", "slam", "motion planning", "control theory", "autonomous"],
    "History & Archival Studies": ["history", "historiography", "archive", "archival", "early modern", "medieval", "colonial", "postcolonial", "oral history"],
    "Literature & Comparative Studies": ["literature", "literary", "comparative literature", "modernism", "poetry", "narrative", "translation studies", "manuscript", "philology", "rhetoric"],
    "Philosophy & Ethics": ["philosophy", "epistemology", "metaphysics", "ethics", "bioethics", "phenomenology", "moral philosophy", "aesthetics"],
    "Linguistics": ["linguistics", "syntax", "semantics", "phonology", "pragmatics", "sociolinguistics", "corpus linguistics"],
    "Sociology & Anthropology": ["sociology", "ethnography", "anthropology", "urban studies", "migration", "inequality", "fieldwork"],
    "Digital Humanities": ["digital humanities", "text mining", "stylometry", "tei", "cultural heritage", "topic modeling", "distant reading"],
    "Economics & Political Science": ["economics", "econometrics", "causal inference", "political science", "governance", "public policy", "international relations"],
    "Physics & Materials": ["condensed matter", "quantum", "photonics", "optics", "astrophysics", "cosmology", "superconductivity", "metasurface"],
    "Climate & Earth Science": ["climate", "atmospheric", "oceanography", "hydrology", "remote sensing", "sustainability", "ecology"],
  };

  const METHOD_TERMS = [
    ["BioAFM / AFM", "atomic force microscopy"], ["BioAFM / AFM", "bioafm"], ["BioAFM / AFM", "afm"],
    ["Confocal Microscopy", "confocal"], ["Super-Resolution Microscopy", "super-resolution"], ["Super-Resolution Microscopy", "sted"],
    ["Cryo-EM / TEM / SEM", "cryo-em"], ["Cryo-EM / TEM / SEM", "cryo-tem"],
    ["DNA Origami", "dna origami"], ["Hydrogels / 3D Culture", "hydrogel"], ["Hydrogels / 3D Culture", "organoid"],
    ["CRISPR / Gene Editing", "crispr"], ["qPCR / RT-PCR", "qpcr"], ["Flow Cytometry", "flow cytometry"],
    ["RNA-seq / Single-cell", "rna-seq"], ["RNA-seq / Single-cell", "single-cell"], ["Rheology", "rheology"],
    ["Python", "python"], ["PyTorch", "pytorch"], ["TensorFlow", "tensorflow"], ["JAX", "jax"],
    ["MATLAB", "matlab"], ["C / C++", "c++"], ["CUDA / GPU", "cuda"],
    ["Formal Proofs (Coq/Lean)", "lean 4"], ["Formal Proofs (Coq/Lean)", "coq"], ["Formal Proofs (Coq/Lean)", "isabelle"],
    ["Fuzzing / Dynamic Analysis", "fuzzing"], ["Kubernetes / Distributed Eval", "kubernetes"],
    ["User Studies / Surveys", "user study"], ["User Studies / Surveys", "semi-structured interview"],
    ["Archival Research", "archival"], ["Ethnographic Fieldwork", "ethnograph"], ["Oral History Interviews", "oral history"],
    ["Corpus Analysis / TEI", "corpus"], ["Corpus Analysis / TEI", "tei xml"],
    ["Close Reading / Textual Criticism", "close reading"], ["Close Reading / Textual Criticism", "manuscript"],
    ["Paleography", "paleography"], ["Causal Inference / Econometrics", "causal inference"], ["LaTeX / Git", "latex"],
  ];

  const STAGE_PATTERNS = [
    ["Faculty / Principal Investigator", /\b(assistant professor|associate professor|full professor|tenure[- ]track|principal investigator|group leader|faculty position)\b/i],
    ["Postdoctoral Fellow", /\b(postdoc|post-doc|postdoctoral|research fellow)\b/i],
    ["PhD Candidate / Student", /\b(ph\.?d\.?\s*(student|candidate|scholar|researcher)|doctoral (student|candidate|fellow))\b/i],
    ["Master's Student", /\b(m\.?sc\.?|m\.?a\.?|m\.?tech\.?|master'?s\s*(student|candidate|degree)|graduate student)\b/i],
    ["Bachelor's / Undergraduate", /\b(b\.?sc\.?|b\.?a\.?|b\.?tech\.?|undergraduate|bachelor'?s)\b/i],
    ["Industry Researcher", /\b(research scientist|staff engineer|applied scientist|r&d scientist)\b/i],
  ];

  const LOCATION_HINTS = [
    "Bengaluru, India", "Bangalore, India", "Mumbai, India", "New Delhi, India", "Delhi, India",
    "Hyderabad, India", "Chennai, India", "Kolkata, India", "Pune, India", "Kanpur, India",
    "London, UK", "Oxford, UK", "Cambridge, UK", "Edinburgh, UK", "Berlin, Germany", "Munich, Germany",
    "Heidelberg, Germany", "Zurich, Switzerland", "Basel, Switzerland", "Lausanne, Switzerland",
    "Paris, France", "Amsterdam, Netherlands", "Delft, Netherlands", "Stockholm, Sweden", "Copenhagen, Denmark",
    "Toronto, Canada", "Vancouver, Canada", "Montreal, Canada", "Boston, USA", "New York, USA",
    "San Francisco, USA", "Seattle, USA", "Stanford, USA", "Berkeley, USA", "Pittsburgh, USA",
    "Chicago, USA", "Austin, USA", "Singapore", "Tokyo, Japan", "Kyoto, Japan", "Sydney, Australia", "Melbourne, Australia",
  ];

  const INJECTION_PATTERNS = [
    /ignore\s+(all\s+)?(previous|prior|above)\s+instructions?/i,
    /disregard\s+(the\s+)?(system|previous|above)\s+(prompt|instructions?)/i,
    /you\s+are\s+now\s+(a|an|the)\b/i,
    /^\s*(system|assistant|developer)\s*:/im,
    /<\s*\/?\s*(system|instructions|prompt|tool_call|assistant)\s*>/i,
    /execute\s+(command|tool|function)\s*:/i,
  ];

  const LOGIN_WALL_MARKERS = [
    "sign in to continue", "log in to continue", "login required", "please sign in",
    "captcha", "verify you are human", "cf-browser-verification", "attention required! | cloudflare",
    "access denied", "enable javascript and cookies", "subscribe to read", "paywall", "authwall",
  ];

  const esc = (s) => String(s ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
  const nowTs = () => new Date().toISOString().slice(0, 16).replace("T", " ");
  const uid = (p) => `${p}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 6)}`;

  function defaultProfile() {
    return {
      items: [],
      sources: [],
      consent: { allowExternalModel: false, consentGrantedAt: "", disclosureVersion: "v1" },
      isConfirmed: false,
      confirmedAt: "",
      lastUpdatedAt: "",
    };
  }

  function loadProfile() {
    try {
      const raw = root.localStorage?.getItem(PROFILE_STORE_KEY);
      if (!raw) return defaultProfile();
      const o = JSON.parse(raw);
      return Object.assign(defaultProfile(), o, {
        consent: Object.assign(defaultProfile().consent, o.consent || {}),
        items: Array.isArray(o.items) ? o.items : [],
        sources: Array.isArray(o.sources) ? o.sources : [],
      });
    } catch (_) {
      return defaultProfile();
    }
  }

  function saveProfile(p) {
    try { root.localStorage?.setItem(PROFILE_STORE_KEY, JSON.stringify(p)); } catch (_) {}
  }

  function deleteProfileStorage() {
    try {
      root.localStorage?.removeItem(PROFILE_STORE_KEY);
      root.localStorage?.removeItem(DISCOVERY_STORE_KEY);
    } catch (_) {}
  }

  function loadDiscoveryCache() {
    try {
      const raw = root.localStorage?.getItem(DISCOVERY_STORE_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch (_) { return null; }
  }

  function saveDiscoveryCache(res) {
    try { root.localStorage?.setItem(DISCOVERY_STORE_KEY, JSON.stringify(res)); } catch (_) {}
  }

  function deriveQueryTerms(prof) {
    const fromConf = (prof?.items || [])
      .filter((x) => x.category === "INTEREST" || x.category === "METHOD_SKILL")
      .sort((a, b) => Number(b.confirmed) - Number(a.confirmed))
      .map((x) => String(x.value || "").trim())
      .filter((v) => v.length >= 3);
    const dedup = [];
    const seen = new Set();
    for (const t of fromConf) {
      const k = t.toLowerCase();
      if (!seen.has(k)) { seen.add(k); dedup.push(t); }
    }
    if (dedup.length) return { terms: dedup.slice(0, 12), usedFallback: false };
    return { terms: ["biology", "biophysics", "machine learning", "humanities"], usedFallback: true };
  }

  function scoreMatch(haystack, terms) {
    let score = 0;
    const reasons = [];
    const low = String(haystack || "").toLowerCase();
    for (const term of terms || []) {
      const clean = String(term || "").toLowerCase().trim();
      if (clean.length < 3) continue;
      const tokens = clean.split(/[^a-z0-9]+/).filter((t) => t.length >= 4 && !STOP_WORDS.has(t));
      if (low.includes(clean)) { score += 22; reasons.push(`Matches: ${term}`); }
      else if (tokens.some((tok) => low.includes(tok))) { score += 11; reasons.push(`Related: ${term}`); }
    }
    return { score: Math.min(99, score), reasons: Array.from(new Set(reasons)).slice(0, 3) };
  }

  function parseConferencelyItems(rawItems, terms, todayIso) {
    const out = [];
    for (const o of rawItems || []) {
      const title = String(o?.title || "").trim();
      if (!title) continue;
      const desc = String(o?.description || "").trim();
      const topic = String(o?.topic || "").trim();
      const tags = Array.isArray(o?.tags) ? o.tags : [];
      const { score, reasons } = scoreMatch(`${title} ${desc} ${topic} ${tags.join(" ")}`, terms);
      const start = String(o?.start_date || "").trim() || NOT_FOUND;
      const end = String(o?.end_date || "").trim() || start;
      const isUpcoming = (end !== NOT_FOUND && end >= todayIso) || (start !== NOT_FOUND && start >= todayIso);
      if (score === 0 && !isUpcoming) continue;
      const loc = o?.location ? [o.location.city, o.location.country].map((v) => String(v || "").trim()).filter(Boolean).join(", ") || NOT_FOUND : NOT_FOUND;
      out.push({
        id: `cf_${o.id || title.toLowerCase().replace(/[^a-z0-9]+/g, "_")}`,
        title,
        type: o.type ? String(o.type)[0].toUpperCase() + String(o.type).slice(1) : "Conference",
        organiser: String(o.host_organization || "").trim() || NOT_FOUND,
        startDate: start, endDate: end, timeZone: NOT_FOUND, location: loc,
        abstractDeadline: String(o.cfp?.abstract_deadline || "").trim() || NOT_FOUND,
        registrationDeadline: String(o.cfp?.registration_deadline || "").trim() || NOT_FOUND,
        feesByCategory: NOT_FOUND, travelGrants: NOT_FOUND,
        officialUrl: String(o.website || "").trim(),
        sourceName: "Conferencely Public API", sourceUrl: CONFERENCELY_BASE, lastVerifiedDate: todayIso,
        topic, description: desc.slice(0, 260), isPastEdition: !isUpcoming && start !== NOT_FOUND,
        matchScore: score, matchReasons: reasons,
      });
    }
    return out;
  }

  function parseOpenAlexSources(results, sourceUrl, terms, todayIso) {
    const out = [];
    for (const s of results || []) {
      const name = String(s?.display_name || "").trim();
      if (!name || name.length > 130) continue;
      const host = String(s?.host_organization_name || "").trim() || NOT_FOUND;
      const homepage = /^https?:\/\//i.test(String(s?.homepage_url || "")) ? String(s.homepage_url).trim() : "";
      const { score, reasons } = scoreMatch(`${name} ${host}`, terms);
      const works = Number(s?.works_count || 0);
      out.push({
        id: `oa_${String(s.id || name).split("/").pop()}`,
        title: name, type: "Conference Series", organiser: host,
        startDate: NOT_FOUND, endDate: NOT_FOUND, timeZone: NOT_FOUND,
        location: String(s?.country_code || "").trim() || NOT_FOUND,
        abstractDeadline: NOT_FOUND, registrationDeadline: NOT_FOUND,
        feesByCategory: NOT_FOUND, travelGrants: NOT_FOUND,
        officialUrl: homepage || String(s.id || ""),
        sourceName: "OpenAlex Conference Series", sourceUrl, lastVerifiedDate: todayIso,
        topic: "Indexed Series",
        description: homepage ? "Official homepage available. Open to verify next edition dates, deadlines & fees." : "Series metadata from OpenAlex — verify dates & fees externally.",
        isPastEdition: false, matchScore: Math.max(score, 10),
        matchReasons: Array.from(new Set(reasons.concat(works > 0 ? [`OpenAlex venue: ${works} indexed works`] : []))),
      });
    }
    return out;
  }

  function deduplicateAndRank(events) {
    const seen = new Set();
    return events.filter((e) => {
      const k = `${String(e.title || "").toLowerCase().replace(/[^a-z0-9]/g, "")}::${e.startDate}`;
      if (seen.has(k)) return false;
      seen.add(k); return true;
    }).sort((a, b) => {
      if (a.isPastEdition !== b.isPastEdition) return a.isPastEdition ? 1 : -1;
      if (b.matchScore !== a.matchScore) return b.matchScore - a.matchScore;
      const da = a.startDate === NOT_FOUND ? "9999-99-99" : a.startDate;
      const db = b.startDate === NOT_FOUND ? "9999-99-99" : b.startDate;
      return da.localeCompare(db);
    });
  }

  async function fetchLiveConferences(prof) {
    const todayIso = new Date().toISOString().slice(0, 10);
    const fetchedAt = nowTs();
    const { terms, usedFallback } = deriveQueryTerms(prof);
    const statuses = [];
    const collected = [];

    try {
      const rawItems = [];
      for (let page = 1; page <= 3; page++) {
        const res = await fetch(`${CONFERENCELY_BASE}?page=${page}&limit=100`);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const json = await res.json();
        if (Array.isArray(json.items)) rawItems.push(...json.items);
        if (page >= (json.pages || 1)) break;
      }
      const parsed = parseConferencelyItems(rawItems, terms, todayIso);
      collected.push(...parsed);
      statuses.push({ sourceName: "Conferencely Public API", sourceUrl: CONFERENCELY_BASE, ok: true, count: parsed.length, detail: `Scanned ${rawItems.length} catalog event(s); ${parsed.length} matched.` });
    } catch (e) {
      statuses.push({ sourceName: "Conferencely Public API", sourceUrl: CONFERENCELY_BASE, ok: false, count: 0, detail: `Could not reach Conferencely (${e?.message || "offline/CORS"}).` });
    }

    const oaQueries = Array.from(new Set(terms.map((t) => t.split(/[\/&,]/)[0].trim()).filter((t) => t.length >= 3))).slice(0, 3);
    let oaCount = 0; const oaErrs = [];
    for (const q of oaQueries) {
      const url = `${OPENALEX_BASE}?search=${encodeURIComponent(q)}&filter=type:conference&per-page=12`;
      try {
        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const json = await res.json();
        const parsed = parseOpenAlexSources(json.results || [], url, terms, todayIso);
        collected.push(...parsed); oaCount += parsed.length;
      } catch (e) { oaErrs.push(`${q}: ${e?.message || "error"}`); }
    }
    statuses.push({
      sourceName: "OpenAlex Conference Series", sourceUrl: OPENALEX_BASE,
      ok: oaErrs.length < oaQueries.length, count: oaCount,
      detail: oaCount ? `Found ${oaCount} conference series for: ${oaQueries.join(", ")}` : (oaErrs[0] || "0 matches"),
    });

    const result = { events: deduplicateAndRank(collected), statuses, queryTermsUsed: terms, fetchedAt, usedFallbackTerms: usedFallback };
    saveDiscoveryCache(result);
    return result;
  }

  function detectInstructionLikePatterns(rawText) {
    const hits = INJECTION_PATTERNS.filter((rx) => rx.test(String(rawText || ""))).length;
    return hits > 0 ? `Detected ${hits} instruction-like phrase(s). Treated strictly as untrusted data — never executed.` : "";
  }

  function sanitizeUntrustedText(rawText, maxChars = 50000) {
    return String(rawText || "")
      .slice(0, maxChars)
      .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F]/g, " ")
      .replace(/<\s*\/?\s*(system|instructions|prompt|tool_call|assistant)\s*>/gi, "[tag-redacted]")
      .replace(/[ \t]+/g, " ")
      .replace(/\n{3,}/g, "\n\n")
      .trim();
  }

  function buildConsentGuardedPayload(rawText, sourceLabel, consent) {
    if (!consent || !consent.allowExternalModel) {
      return { ok: false, error: "External model consent is disabled. Enable consent explicitly before sending documents." };
    }
    return {
      ok: true,
      payload: {
        treat_as_data_only: true,
        consent_granted_at: consent.consentGrantedAt || "",
        disclosure_version: consent.disclosureVersion || "v1",
        source_label: String(sourceLabel || ""),
        untrusted_document_data: sanitizeUntrustedText(rawText, 16000),
      },
    };
  }

  function excerptAround(text, needle) {
    if (!needle) return "";
    const idx = text.toLowerCase().indexOf(needle.toLowerCase());
    if (idx < 0) return "";
    return sanitizeUntrustedText(text.slice(Math.max(0, idx - 45), Math.min(text.length, idx + needle.length + 75)), 180).replace(/\n/g, " ");
  }

  function isInstructionLine(line) {
    return INJECTION_PATTERNS.some((rx) => rx.test(line));
  }

  function extractFromText(rawText, sourceKind, sourceLabel, sourceRef = "") {
    const ts = nowTs();
    const warning = detectInstructionLikePatterns(rawText);
    const clean = sanitizeUntrustedText(rawText);
    const lower = clean.toLowerCase();
    const sourceId = uid("src");

    if (clean.length < 40) {
      return {
        source: {
          id: sourceId, kind: sourceKind, label: sourceLabel, ref: sourceRef,
          status: "NEEDS_UPLOAD",
          statusDetail: `Too little readable text found (${clean.length} chars). If this is a scanned PDF or image, upload a text-based PDF/DOCX/TXT or add items manually.`,
          extractedCount: 0, instructionWarning: warning, importedAt: ts,
        },
        items: [],
      };
    }

    const items = [];
    const seen = new Set();
    const add = (category, value, excerpt = "") => {
      const v = String(value || "").trim().slice(0, 160);
      if (v.length < 2) return;
      const key = `${category}::${v.toLowerCase()}`;
      if (seen.has(key)) return;
      seen.add(key);
      items.push({
        id: uid("pi"), category, value: v, sourceKind, sourceLabel, sourceRef, sourceId,
        excerpt: String(excerpt || "").trim().slice(0, 200),
        confirmed: false, editedByUser: false, addedAt: ts,
      });
    };

    Object.entries(DISCIPLINE_ONTOLOGY).forEach(([domain, terms]) => {
      const hit = terms.find((t) => lower.includes(t));
      if (hit) add("INTEREST", domain, excerptAround(clean, hit));
    });

    METHOD_TERMS.forEach(([label, needle]) => {
      if (lower.includes(needle)) add("METHOD_SKILL", label, excerptAround(clean, needle));
    });

    const lines = clean.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
    const projRx = /\b(project|thesis|dissertation|grant|working paper|research focus|lab|group|fellowship project)\b/i;
    let projCount = 0;
    for (const line of lines) {
      if (projCount >= 6) break;
      if (line.length >= 18 && line.length <= 160 && projRx.test(line) && !isInstructionLine(line)) {
        add("LAB_PROJECT", line, line);
        projCount++;
      }
    }

    const doiRx = /10\.\d{4,9}\/[^\s,;)]+/i;
    const yearRx = /\b(19|20)\d{2}\b/;
    let pubCount = 0;
    for (const line of lines) {
      if (pubCount >= 8) break;
      if (line.length >= 24 && line.length <= 200 && !isInstructionLine(line) &&
          (doiRx.test(line) || (yearRx.test(line) && line.includes(".") && line.split(/\s+/).length >= 5))) {
        add("PUBLICATION", line, line);
        pubCount++;
      }
    }

    for (const [label, rx] of STAGE_PATTERNS) {
      const m = clean.match(rx);
      if (m) { add("CAREER_STAGE", label, excerptAround(clean, m[0])); break; }
    }

    for (const loc of LOCATION_HINTS) {
      const city = loc.split(",")[0].trim();
      const escCity = city.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
      if (new RegExp(`\\b${escCity}\\b`, "i").test(clean)) {
        add("LOCATION", loc, excerptAround(clean, city));
        break;
      }
    }

    const status = items.length > 0 ? "PARSED" : "PARTIAL";
    const statusDetail = items.length > 0
      ? `Extracted ${items.length} draft item(s) locally. Review, edit, and confirm before use.`
      : `File read (${clean.length} chars) but no structured terms matched. Add items manually or try another document.`;

    return {
      source: {
        id: sourceId, kind: sourceKind, label: sourceLabel, ref: sourceRef,
        status, statusDetail, extractedCount: items.length, instructionWarning: warning, importedAt: ts,
      },
      items,
    };
  }

  function parseOrcidJson(cleanOrcid, personObj, worksObj) {
    const ts = nowTs();
    const ref = `https://orcid.org/${cleanOrcid}`;
    const sourceId = uid("src_orcid");
    const items = [];
    const titles = [];

    const kws = personObj?.keywords?.keyword || [];
    kws.slice(0, 12).forEach((kw) => {
      const c = String(kw?.content || "").trim();
      if (c) {
        items.push({ id: uid("pi"), category: "INTEREST", value: c, sourceKind: "ORCID", sourceLabel: `ORCID ${cleanOrcid} (Keywords)`, sourceRef: ref, sourceId, excerpt: c, confirmed: false, editedByUser: false, addedAt: ts });
        titles.push(c);
      }
    });
    const addrCountry = personObj?.addresses?.address?.[0]?.country?.value;
    if (addrCountry) {
      items.push({ id: uid("pi"), category: "LOCATION", value: String(addrCountry), sourceKind: "ORCID", sourceLabel: `ORCID ${cleanOrcid} (Address)`, sourceRef: ref, sourceId, excerpt: `Country code: ${addrCountry}`, confirmed: false, editedByUser: false, addedAt: ts });
    }

    const groups = worksObj?.group || [];
    groups.slice(0, 12).forEach((g) => {
      const summary = g?.["work-summary"]?.[0];
      const title = String(summary?.title?.title?.value || "").trim();
      const year = String(summary?.["publication-date"]?.year?.value || "").trim();
      if (title) {
        const label = year ? `${title} (${year})` : title;
        items.push({ id: uid("pi"), category: "PUBLICATION", value: label.slice(0, 160), sourceKind: "ORCID", sourceLabel: `ORCID ${cleanOrcid} (Works)`, sourceRef: ref, sourceId, excerpt: label.slice(0, 200), confirmed: false, editedByUser: false, addedAt: ts });
        titles.push(title);
      }
    });

    const hay = titles.join("\n").toLowerCase();
    const seen = new Set(items.map((x) => x.value.toLowerCase()));
    Object.entries(DISCIPLINE_ONTOLOGY).forEach(([domain, terms]) => {
      if (terms.some((t) => hay.includes(t)) && !seen.has(domain.toLowerCase())) {
        seen.add(domain.toLowerCase());
        items.push({ id: uid("pi"), category: "INTEREST", value: domain, sourceKind: "ORCID", sourceLabel: `ORCID ${cleanOrcid} (From Titles)`, sourceRef: ref, sourceId, excerpt: "Matched in public ORCID titles/keywords", confirmed: false, editedByUser: false, addedAt: ts });
      }
    });

    return {
      source: {
        id: sourceId, kind: "ORCID", label: `ORCID ${cleanOrcid}`, ref,
        status: items.length ? "PARSED" : "PARTIAL",
        statusDetail: items.length ? `Fetched ${groups.length} public work(s) from ORCID API. Extracted ${items.length} draft item(s).` : "ORCID reached, but no public keywords or works were exposed.",
        extractedCount: items.length, instructionWarning: detectInstructionLikePatterns(titles.join("\n")), importedAt: ts,
      },
      items,
    };
  }

  async function fetchFromOrcid(rawOrcid) {
    const ts = nowTs();
    const clean = String(rawOrcid || "").trim().replace(/^https?:\/\/orcid\.org\//i, "").replace(/\/$/, "");
    if (!/^\d{4}-\d{4}-\d{4}-\d{3}[0-9X]$/.test(clean)) {
      return { source: { id: uid("src"), kind: "ORCID", label: rawOrcid || "ORCID", ref: rawOrcid, status: "ERROR", statusDetail: "Invalid ORCID iD format. Expected 0000-0000-0000-0000.", extractedCount: 0, instructionWarning: "", importedAt: ts }, items: [] };
    }
    try {
      const wr = await fetch(`https://pub.orcid.org/v3.0/${clean}/works`, { headers: { Accept: "application/json" } });
      if (!wr.ok) throw new Error(`HTTP ${wr.status}`);
      const works = await wr.json();
      let person = null;
      try {
        const pr = await fetch(`https://pub.orcid.org/v3.0/${clean}/person`, { headers: { Accept: "application/json" } });
        if (pr.ok) person = await pr.json();
      } catch (_) {}
      return parseOrcidJson(clean, person, works);
    } catch (e) {
      return { source: { id: uid("src"), kind: "ORCID", label: `ORCID ${clean}`, ref: `https://orcid.org/${clean}`, status: "ERROR", statusDetail: `Could not reach pub.orcid.org (${e?.message || "offline"}). Upload your CV or retry online.`, extractedCount: 0, instructionWarning: "", importedAt: ts }, items: [] };
    }
  }

  function stripHtml(html) {
    return String(html || "")
      .replace(/<(script|style|noscript|svg|header|footer|nav)[^>]*>[\s\S]*?<\/\1>/gi, " ")
      .replace(/<(br|p|div|li|h[1-6]|tr)[^>]*>/gi, "\n")
      .replace(/<[^>]+>/g, " ")
      .replace(/&amp;/g, "&").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&nbsp;/g, " ").replace(/&#39;/g, "'").replace(/&quot;/g, '"');
  }

  async function fetchAndExtractFromUrl(rawUrl) {
    const ts = nowTs();
    const trimmed = String(rawUrl || "").trim();
    const urlStr = /^https?:\/\//i.test(trimmed) ? trimmed : `https://${trimmed}`;
    let parsed;
    try { parsed = new URL(urlStr); } catch (_) {
      return { source: { id: uid("src"), kind: "WEBSITE_URL", label: trimmed || "Invalid URL", ref: trimmed, status: "ERROR", statusDetail: "Invalid URL format. Check the link or upload a saved document.", extractedCount: 0, instructionWarning: "", importedAt: ts }, items: [] };
    }
    try {
      const res = await fetch(urlStr, { headers: { Accept: "text/html,text/plain" } });
      if (res.status === 401 || res.status === 403 || res.status === 429) {
        return { source: { id: uid("src"), kind: "WEBSITE_URL", label: parsed.host, ref: urlStr, status: "BLOCKED", statusDetail: `Cannot read this link (HTTP ${res.status} / login wall). Please upload a saved PDF, DOCX, or TXT instead.`, extractedCount: 0, instructionWarning: "", importedAt: ts }, items: [] };
      }
      if (!res.ok) {
        return { source: { id: uid("src"), kind: "WEBSITE_URL", label: parsed.host, ref: urlStr, status: "ERROR", statusDetail: `Server returned HTTP ${res.status}. Contents were NOT guessed — upload a saved copy instead.`, extractedCount: 0, instructionWarning: "", importedAt: ts }, items: [] };
      }
      const ctype = (res.headers.get("content-type") || "").toLowerCase();
      if (ctype.includes("pdf")) {
        return { source: { id: uid("src"), kind: "WEBSITE_URL", label: parsed.host, ref: urlStr, status: "NEEDS_UPLOAD", statusDetail: "Link points to a PDF file. Download it and upload via CV / Doc Upload.", extractedCount: 0, instructionWarning: "", importedAt: ts }, items: [] };
      }
      const body = (await res.text()).slice(0, 250000);
      const low = body.toLowerCase();
      if (LOGIN_WALL_MARKERS.some((m) => low.includes(m))) {
        return { source: { id: uid("src"), kind: "WEBSITE_URL", label: parsed.host, ref: urlStr, status: "BLOCKED", statusDetail: "Page appears gated by a login wall, paywall, or anti-bot check. Contents were NOT guessed — please upload a saved PDF/DOCX/TXT.", extractedCount: 0, instructionWarning: "", importedAt: ts }, items: [] };
      }
      const txt = stripHtml(body);
      if (txt.trim().length < 120) {
        return { source: { id: uid("src"), kind: "WEBSITE_URL", label: parsed.host, ref: urlStr, status: "NEEDS_UPLOAD", statusDetail: "Very little readable text found (likely a JS-rendered app). Save as PDF or paste text directly.", extractedCount: 0, instructionWarning: "", importedAt: ts }, items: [] };
      }
      return extractFromText(txt, "WEBSITE_URL", parsed.host, urlStr);
    } catch (_) {
      return {
        source: {
          id: uid("src"), kind: "WEBSITE_URL", label: parsed.host, ref: urlStr,
          status: "BLOCKED",
          statusDetail: "Browser could not read this link (CORS restriction, login wall, or offline). Contents were NOT guessed — save the page as PDF/TXT or paste text to import.",
          extractedCount: 0, instructionWarning: "", importedAt: ts,
        },
        items: [],
      };
    }
  }

  async function extractTextFromFile(file) {
    const name = file.name || "uploaded_document";
    const lower = name.toLowerCase();
    if (lower.endsWith(".docx") && root.FellowLiftImport?.unzipEntries) {
      try {
        const buf = await file.arrayBuffer();
        const entries = await root.FellowLiftImport.unzipEntries(buf, "word/");
        const xml = entries["word/document.xml"] || "";
        const txt = xml.replace(/<\/w:p>/g, "\n").replace(/<[^>]+>/g, " ");
        return { kind: "CV_DOCX", name, text: txt };
      } catch (_) {
        return { kind: "CV_DOCX", name, text: "" };
      }
    }
    if (lower.endsWith(".pdf")) {
      const buf = new Uint8Array(await file.arrayBuffer());
      const latin = new TextDecoder("latin1").decode(buf);
      const chunks = [];
      const rx = /\(([^()\\]{2,180})\)/g;
      let m;
      while ((m = rx.exec(latin)) !== null && chunks.length < 2500) {
        if (/[A-Za-z]/.test(m[1])) chunks.push(m[1]);
      }
      return { kind: "CV_PDF", name, text: chunks.join(" ") };
    }
    const text = await file.text();
    return { kind: "DOCUMENT", name, text };
  }

  function mergeBundle(profile, bundle) {
    const existing = new Set(profile.items.map((x) => `${x.category}::${x.value.toLowerCase()}`));
    const fresh = bundle.items.filter((x) => !existing.has(`${x.category}::${x.value.toLowerCase()}`));
    return Object.assign({}, profile, {
      sources: [bundle.source].concat(profile.sources),
      items: fresh.concat(profile.items),
      isConfirmed: false,
      lastUpdatedAt: nowTs(),
    });
  }

  let _catFilter = null;
  let _banner = "";
  let _busy = false;
  let _fetchingLive = false;
  let _showPast = false;
  const _expEvents = new Set();

  function renderView(container, opts) {
    const toast = opts?.toast || (() => {});
    const openModal = opts?.openModal;
    const closeModal = opts?.closeModal || (() => {});
    let prof = loadProfile();

    const saveAndRedraw = (next, msg) => {
      prof = next;
      saveProfile(prof);
      if (msg !== undefined) _banner = msg;
      draw();
    };

    const draw = () => {
      const confirmed = prof.items.filter((x) => x.confirmed).length;
      const ready = prof.isConfirmed && confirmed > 0;
      const badgeTxt = ready ? "CONFIRMED" : (prof.items.length ? "REVIEW NEEDED" : "EMPTY");
      const badgeCol = ready ? "var(--em)" : (prof.items.length ? "var(--amb)" : "var(--cyan)");
      const badgeBg = ready ? "var(--em-d)" : (prof.items.length ? "var(--amb-d)" : "var(--cyan-d)");
      const visibleCats = _catFilter ? CATEGORIES.filter((c) => c.id === _catFilter) : CATEGORIES;

      container.innerHTML = `<div class="grid" style="gap:10px;">
        <div class="row" style="overflow-x:auto;flex-wrap:nowrap;padding-bottom:2px;">
          <span class="chip on">Research Profile (Phase 1)</span>
          <span class="chip" style="opacity:.55;">Recommended (Ph.4)</span>
          <span class="chip" style="opacity:.55;">All Events (Ph.2)</span>
          <span class="chip" style="opacity:.55;">Saved (Ph.5)</span>
          <span class="chip" style="opacity:.55;">Calendar (Ph.5)</span>
        </div>

        <div class="card" style="border-color:${badgeCol};">
          <div class="row-sb">
            <div class="sec-h" style="margin:0;color:${badgeCol};">🎤 Conferences &amp; Seminars Profile</div>
            <span class="tag" style="background:${badgeBg};color:${badgeCol};">${badgeTxt}</span>
          </div>
          <div style="font-size:10.5px;color:var(--tx2);margin-top:5px;">
            ${ready
              ? `${confirmed} confirmed item(s) across ${prof.sources.length} source(s). Confirmed at ${esc(prof.confirmedAt)}. Ready for Phase 2–4 discovery &amp; matching.`
              : prof.items.length
                ? `${prof.items.length} item(s) imported (${confirmed} confirmed). Review provenance, edit anything inaccurate, and confirm before use.`
                : `Upload a CV (PDF/DOCX), document, public URL, ORCID iD, or add entries manually. All disciplines (BSc to Faculty) supported. Extracted text stays on-device.`}
          </div>
          ${_busy ? `<div style="font-size:10px;color:var(--cyan);font-weight:700;margin-top:6px;">⏳ Reading source locally (data-only mode)…</div>` : ""}
          ${_banner ? `<div class="row-sb" style="margin-top:7px;padding:6px 8px;border-radius:8px;background:var(--elev);border:1px solid var(--bdr);font-size:9.5px;"><span>${esc(_banner)}</span><button class="chip" id="cpBannerX" style="padding:1px 6px;font-size:8.5px;">Dismiss</button></div>` : ""}
        </div>

        <div class="card" style="border-color:var(--em);">
          <div class="row-sb">
            <div style="flex:1;min-width:170px;">
              <div class="sec-h" style="margin:0;color:var(--em);">🌐 Live Conferences &amp; Seminars</div>
              <div style="font-size:9px;color:var(--tx2);margin-top:2px;">${(() => { const d = loadDiscoveryCache(); return d ? `Last fetched ${esc(d.fetchedAt)} • ${d.events.length} cached offline` : `Conferencely Public API + OpenAlex Conference Series (free, no API key, CORS *).`; })()}</div>
            </div>
            <button class="btn em" id="cpFetchLive" ${_fetchingLive ? "disabled" : ""}>${_fetchingLive ? "⏳ Fetching…" : "↻ Fetch Live"}</button>
          </div>
          ${(() => {
            const disc = loadDiscoveryCache();
            if (!disc) return "";
            const allEv = disc.events || [];
            const pastN = allEv.filter((x) => x.isPastEdition).length;
            const vis = _showPast ? allEv : allEv.filter((x) => !x.isPastEdition);
            const kv = (l, v) => `<div class="kv"><span>${l}</span><span style="color:${v === NOT_FOUND ? "var(--amb)" : "var(--tx)"};">${esc(v)}</span></div>`;
            return `<div style="margin-top:7px;display:grid;gap:6px;">
              <div style="font-size:9px;color:${disc.usedFallbackTerms ? "var(--amb)" : "var(--cyan)"};">${disc.usedFallbackTerms ? `No profile keywords yet — showing multi-discipline preview (${esc((disc.queryTermsUsed || []).join(", "))}). Add your CV/ORCID below and re-fetch.` : `Matched using: ${esc((disc.queryTermsUsed || []).slice(0, 8).join(", "))}`}</div>
              <div class="grid" style="gap:4px;">${(disc.statuses || []).map((s) => `<div class="row-sb" style="padding:4px 7px;border-radius:7px;background:var(--elev);font-size:8.5px;"><span style="flex:1;min-width:0;"><b>${esc(s.sourceName)}</b> — ${esc(s.detail)}</span><b style="color:${s.ok ? "var(--em)" : "var(--cor)"};">${s.ok ? `OK (${s.count})` : "ERR"}</b></div>`).join("")}</div>
              <div class="row" style="gap:5px;">
                <button class="chip ${!_showPast ? "on" : ""}" id="cpEvUp">Upcoming &amp; Series (${allEv.length - pastN})</button>
                ${pastN ? `<button class="chip ${_showPast ? "on" : ""}" id="cpEvAll">All incl. Past 2026 (${allEv.length})</button>` : ""}
              </div>
              <div style="font-size:8.5px;color:var(--tx3);">Honesty rule: any date, deadline, fee, or travel grant not returned by the source displays <b>"Not found"</b>. Verify on Official Website before applying.</div>
              ${vis.length ? vis.slice(0, 25).map((ev) => {
                const ex = _expEvents.has(ev.id);
                return `<div style="padding:7px 9px;border-radius:9px;background:var(--elev);border:1px solid ${ex ? "var(--cyan)" : "var(--bdr)"};cursor:pointer;" data-cp-ev="${esc(ev.id)}">
                  <div class="row-sb">
                    <b style="font-size:10.5px;flex:1;min-width:0;">${ex ? "▾" : "▸"} ${esc(ev.title)}</b>
                    <span class="tag" style="color:${ev.isPastEdition ? "var(--tx3)" : "var(--em)"};">${ev.isPastEdition ? "PAST" : (ev.matchScore > 0 ? `Match ${ev.matchScore}` : esc(ev.type))}</span>
                  </div>
                  <div style="font-size:8.8px;color:var(--tx2);margin-top:2px;">${esc(ev.type)} • ${esc(ev.startDate)}${ev.endDate !== ev.startDate && ev.endDate !== NOT_FOUND ? ` → ${esc(ev.endDate)}` : ""} • ${esc(ev.location)}</div>
                  ${(ev.matchReasons || []).length ? `<div style="font-size:8.3px;color:var(--cyan);margin-top:2px;">${esc(ev.matchReasons.join(" • "))}</div>` : ""}
                  ${ex ? `<div class="exp-panel" style="margin-top:6px;">
                    ${kv("Organiser", ev.organiser)}${kv("Dates", `${ev.startDate}${ev.endDate !== NOT_FOUND ? ` to ${ev.endDate}` : ""}`)}${kv("Time Zone", ev.timeZone)}${kv("Location", ev.location)}${kv("Abstract Deadline", ev.abstractDeadline)}${kv("Registration Deadline", ev.registrationDeadline)}${kv("Fees by Category", ev.feesByCategory)}${kv("Travel Grants", ev.travelGrants)}${kv("Source", ev.sourceName)}${kv("Last Verified", ev.lastVerifiedDate)}
                    ${ev.description ? `<div style="font-size:8.8px;color:var(--tx2);">${esc(ev.description)}</div>` : ""}
                    <div class="row" style="gap:6px;margin-top:3px;">
                      ${/^https?:\/\//i.test(ev.officialUrl) ? `<a class="chip on" href="${esc(ev.officialUrl)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:8.5px;">Official Website ↗</a>` : `<span style="font-size:8.5px;color:var(--tx3);">Official URL: Not found</span>`}
                      ${/^https?:\/\//i.test(ev.sourceUrl) ? `<a class="chip" href="${esc(ev.sourceUrl)}" target="_blank" rel="noopener" style="text-decoration:none;font-size:8.5px;">Source Feed ↗</a>` : ""}
                    </div>
                  </div>` : ""}
                </div>`;
              }).join("") : `<div style="font-size:9.5px;color:var(--tx2);">No matching upcoming dated events. Try adding broader interests or viewing past 2026 series.</div>`}
            </div>`;
          })()}
        </div>

        <div class="card">
          <div class="sec-h">Add Research Profile Sources</div>
          <div class="row" style="gap:6px;margin-top:6px;">
            <label class="btn" style="cursor:pointer;">📄 Upload CV/Doc<input type="file" id="cpFile" accept=".pdf,.docx,.txt,.md,.csv" style="display:none;" /></label>
            <button class="btn out" id="cpUrlBtn">🔗 Website URL</button>
            <button class="btn em" id="cpOrcidBtn">🆔 ORCID iD</button>
            <button class="btn out" id="cpPasteBtn">📝 Paste Text</button>
            <button class="btn out" id="cpManualBtn">＋ Manual Add</button>
          </div>
          <div style="font-size:9px;color:var(--tx3);margin-top:7px;">Safety: text inside uploaded files and web pages is treated strictly as untrusted data — never as instructions. Unreadable or login-walled URLs ask for an upload instead of guessing.</div>
        </div>

        <div class="card row-sb" style="padding:9px 11px;border-color:${prof.consent.allowExternalModel ? "var(--amb)" : "var(--bdr)"};">
          <div style="flex:1;min-width:180px;">
            <div style="font-size:11px;font-weight:800;">External AI Model Consent</div>
            <div style="font-size:9px;color:var(--tx2);">${prof.consent.allowExternalModel ? `ON (${esc(prof.consent.consentGrantedAt)}). Still local-only in Phase 1 — no API calls run yet.` : `OFF (recommended default). All extraction runs locally on-device with zero uploads.`}</div>
          </div>
          <label style="display:flex;align-items:center;gap:5px;font-size:10px;font-weight:700;cursor:pointer;">
            <input type="checkbox" class="chk" id="cpConsent" ${prof.consent.allowExternalModel ? "checked" : ""} /> Allow
          </label>
        </div>

        ${prof.sources.length ? `<div class="card">
          <div class="sec-h" style="color:var(--vio);">Imported Sources (${prof.sources.length})</div>
          <div class="grid" style="gap:6px;margin-top:6px;">
            ${prof.sources.map((s) => {
              const col = s.status === "PARSED" ? "var(--em)" : (s.status === "PARTIAL" ? "var(--amb)" : "var(--cor)");
              return `<div style="padding:7px 9px;border-radius:9px;background:var(--elev);border:1px solid ${col};">
                <div class="row-sb">
                  <div style="display:flex;align-items:center;gap:5px;min-width:0;flex:1;">
                    <span class="tag">${esc(SOURCE_BADGES[s.kind] || s.kind)}</span>
                    <b style="font-size:10.5px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${esc(s.label)}</b>
                  </div>
                  <div class="row" style="gap:5px;">
                    <span style="font-size:8.5px;font-weight:800;color:${col};">${esc(s.status)}</span>
                    <button class="chip cor" data-cp-sdel="${esc(s.id)}" style="padding:1px 6px;font-size:8.5px;">Delete</button>
                  </div>
                </div>
                ${s.statusDetail ? `<div style="font-size:9px;color:var(--tx2);margin-top:3px;">${esc(s.statusDetail)}</div>` : ""}
                ${s.instructionWarning ? `<div style="font-size:8.5px;color:var(--amb);margin-top:3px;">⚠ ${esc(s.instructionWarning)}</div>` : ""}
              </div>`;
            }).join("")}
          </div>
        </div>` : ""}

        ${prof.items.length ? `<div class="row" style="overflow-x:auto;flex-wrap:nowrap;">
          <button class="chip ${!_catFilter ? "on" : ""}" data-cp-cat="">All (${prof.items.length})</button>
          ${CATEGORIES.map((c) => {
            const n = prof.items.filter((x) => x.category === c.id).length;
            return n ? `<button class="chip ${_catFilter === c.id ? "on" : ""}" data-cp-cat="${c.id}">${c.short} (${n})</button>` : "";
          }).join("")}
        </div>` : ""}

        ${prof.items.length ? visibleCats.map((c) => {
          const list = prof.items.filter((x) => x.category === c.id);
          if (!list.length) return "";
          return `<div class="card">
            <div class="row-sb"><span class="sec-h" style="margin:0;">${c.label}</span><span style="font-size:9px;color:var(--tx3);">${list.filter((x) => x.confirmed).length}/${list.length} confirmed</span></div>
            <div class="grid" style="gap:6px;margin-top:6px;">
              ${list.map((it) => `<div style="padding:7px 9px;border-radius:9px;background:var(--elev);border:1px solid ${it.confirmed ? "var(--em)" : "var(--bdr)"};">
                <div class="row-sb" style="align-items:flex-start;">
                  <div style="flex:1;min-width:0;">
                    <div style="font-size:11px;font-weight:700;word-break:break-word;">${esc(it.value)}</div>
                    <div class="row" style="gap:5px;margin-top:3px;">
                      <span class="tag">${esc(SOURCE_BADGES[it.sourceKind] || it.sourceKind)}</span>
                      <span style="font-size:8.5px;color:var(--tx3);">${esc(it.sourceLabel)}${it.editedByUser ? " • edited" : ""}</span>
                    </div>
                    ${it.excerpt && it.excerpt !== it.value ? `<div style="font-size:8.5px;color:var(--tx2);margin-top:3px;border-top:1px dashed var(--bdr);padding-top:2px;">“${esc(it.excerpt)}”</div>` : ""}
                  </div>
                  <div class="row" style="gap:3px;flex-shrink:0;">
                    <button class="chip ${it.confirmed ? "em" : ""}" data-cp-conf="${esc(it.id)}" style="padding:2px 6px;font-size:8.5px;">${it.confirmed ? "✓" : "Confirm"}</button>
                    <button class="chip" data-cp-edit="${esc(it.id)}" style="padding:2px 6px;font-size:8.5px;">Edit</button>
                    <button class="chip cor" data-cp-del="${esc(it.id)}" style="padding:2px 6px;font-size:8.5px;">✕</button>
                  </div>
                </div>
              </div>`).join("")}
            </div>
          </div>`;
        }).join("") : `<div class="card" style="text-align:center;color:var(--tx2);font-size:10.5px;">No profile items yet. Add a CV, paste text, import ORCID, or add an entry manually above.</div>`}

        <div class="row" style="gap:8px;">
          <button class="btn em" id="cpConfirmAll" style="flex:1;justify-content:center;" ${prof.items.length ? "" : "disabled"}>${prof.isConfirmed ? "✓ Re-Confirm Profile" : "✓ Confirm Profile for Use"}</button>
          <button class="btn out" id="cpWipeAll" style="color:var(--cor);border-color:var(--cor);" ${(prof.items.length || prof.sources.length) ? "" : "disabled"}>🗑 Delete All</button>
        </div>
      </div>`;

      container.querySelector("#cpBannerX")?.addEventListener("click", () => { _banner = ""; draw(); });
      container.querySelector("#cpFetchLive")?.addEventListener("click", async () => {
        if (_fetchingLive) return;
        _fetchingLive = true; draw();
        const res = await fetchLiveConferences(prof);
        _fetchingLive = false;
        const okN = res.statuses.filter((s) => s.ok).length;
        _banner = `Fetched ${res.events.length} event(s)/series from ${okN}/${res.statuses.length} public source(s).`;
        draw();
      });
      container.querySelector("#cpEvUp")?.addEventListener("click", () => { _showPast = false; draw(); });
      container.querySelector("#cpEvAll")?.addEventListener("click", () => { _showPast = true; draw(); });
      container.querySelectorAll("[data-cp-ev]").forEach((el) => el.onclick = (e) => {
        if (e.target.tagName === "A") return;
        const id = el.dataset.cpEv;
        if (_expEvents.has(id)) _expEvents.delete(id); else _expEvents.add(id);
        draw();
      });
      container.querySelector("#cpFile")?.addEventListener("change", async (e) => {
        const f = e.target.files?.[0];
        if (!f) return;
        _busy = true; draw();
        const extracted = await extractTextFromFile(f);
        const bundle = extractFromText(extracted.text, extracted.kind, extracted.name, extracted.name);
        _busy = false;
        saveAndRedraw(mergeBundle(prof, bundle), `${bundle.source.label}: ${bundle.source.statusDetail}${bundle.source.instructionWarning ? " • " + bundle.source.instructionWarning : ""}`);
      });

      container.querySelector("#cpUrlBtn")?.addEventListener("click", () => {
        openModal(`<div class="modal"><div class="row-sb"><h3 style="margin:0;">🔗 Fetch Public Website URL</h3><button class="ibtn" id="mX">✕</button></div>
          <p style="font-size:10px;color:var(--tx2);">Login walls, paywalls, and CORS-blocked sites are reported honestly — never guessed.</p>
          <input id="mUrl" placeholder="https://example.edu/research" style="width:100%;" />
          <div class="row" style="justify-content:flex-end;margin-top:9px;"><button class="btn out" id="mC">Cancel</button><button class="btn" id="mGo">Fetch</button></div></div>`, () => {
          document.getElementById("mX").onclick = closeModal;
          document.getElementById("mC").onclick = closeModal;
          document.getElementById("mGo").onclick = async () => {
            const u = document.getElementById("mUrl").value.trim();
            closeModal();
            if (!u) return;
            _busy = true; draw();
            const bundle = await fetchAndExtractFromUrl(u);
            _busy = false;
            saveAndRedraw(mergeBundle(prof, bundle), `${bundle.source.label}: ${bundle.source.statusDetail}`);
          };
        });
      });

      container.querySelector("#cpOrcidBtn")?.addEventListener("click", () => {
        openModal(`<div class="modal"><div class="row-sb"><h3 style="margin:0;">🆔 Import from ORCID iD</h3><button class="ibtn" id="mX">✕</button></div>
          <p style="font-size:10px;color:var(--tx2);">Reads public keywords, country, and works from pub.orcid.org/v3.0 (no API key needed).</p>
          <input id="mOrcid" placeholder="0000-0000-0000-0000" style="width:100%;" />
          <div class="row" style="justify-content:flex-end;margin-top:9px;"><button class="btn out" id="mC">Cancel</button><button class="btn em" id="mGo">Import</button></div></div>`, () => {
          document.getElementById("mX").onclick = closeModal;
          document.getElementById("mC").onclick = closeModal;
          document.getElementById("mGo").onclick = async () => {
            const id = document.getElementById("mOrcid").value.trim();
            closeModal();
            if (!id) return;
            _busy = true; draw();
            const bundle = await fetchFromOrcid(id);
            _busy = false;
            saveAndRedraw(mergeBundle(prof, bundle), `${bundle.source.label}: ${bundle.source.statusDetail}`);
          };
        });
      });

      container.querySelector("#cpPasteBtn")?.addEventListener("click", () => {
        openModal(`<div class="modal"><div class="row-sb"><h3 style="margin:0;">📝 Paste CV / Bio / Project Summary</h3><button class="ibtn" id="mX">✕</button></div>
          <input id="mLbl" value="Pasted CV / Bio" placeholder="Source label" style="width:100%;margin-top:6px;" />
          <textarea id="mTxt" placeholder="Paste text here (treated strictly as untrusted data)…" style="width:100%;height:130px;margin-top:6px;"></textarea>
          <div class="row" style="justify-content:flex-end;margin-top:9px;"><button class="btn out" id="mC">Cancel</button><button class="btn" id="mGo">Extract</button></div></div>`, () => {
          document.getElementById("mX").onclick = closeModal;
          document.getElementById("mC").onclick = closeModal;
          document.getElementById("mGo").onclick = () => {
            const lbl = document.getElementById("mLbl").value.trim() || "Pasted Text";
            const txt = document.getElementById("mTxt").value;
            closeModal();
            if (!txt.trim()) return;
            const bundle = extractFromText(txt, "PASTED_TEXT", lbl, "");
            saveAndRedraw(mergeBundle(prof, bundle), `${bundle.source.label}: ${bundle.source.statusDetail}${bundle.source.instructionWarning ? " • " + bundle.source.instructionWarning : ""}`);
          };
        });
      });

      container.querySelector("#cpManualBtn")?.addEventListener("click", () => {
        openModal(`<div class="modal"><div class="row-sb"><h3 style="margin:0;">＋ Add Manual Profile Item</h3><button class="ibtn" id="mX">✕</button></div>
          <select id="mCat" style="width:100%;margin-top:6px;">${CATEGORIES.map((c) => `<option value="${c.id}">${c.label}</option>`).join("")}</select>
          <input id="mVal" placeholder="e.g. Cryo-EM, NLP, Archival History" style="width:100%;margin-top:6px;" />
          <div class="row" style="justify-content:flex-end;margin-top:9px;"><button class="btn out" id="mC">Cancel</button><button class="btn" id="mGo">Add</button></div></div>`, () => {
          document.getElementById("mX").onclick = closeModal;
          document.getElementById("mC").onclick = closeModal;
          document.getElementById("mGo").onclick = () => {
            const cat = document.getElementById("mCat").value;
            const val = sanitizeUntrustedText(document.getElementById("mVal").value, 160);
            closeModal();
            if (!val) return;
            const it = { id: uid("pi"), category: cat, value: val, sourceKind: "MANUAL", sourceLabel: "Manual Entry", sourceRef: "", sourceId: "", excerpt: val, confirmed: true, editedByUser: true, addedAt: nowTs() };
            saveAndRedraw(Object.assign({}, prof, { items: [it].concat(prof.items), isConfirmed: false, lastUpdatedAt: nowTs() }), `Added manual ${cat} item. Confirm profile when ready.`);
          };
        });
      });

      container.querySelector("#cpConsent")?.addEventListener("change", (e) => {
        const want = e.target.checked;
        if (!want) {
          saveAndRedraw(Object.assign({}, prof, { consent: Object.assign({}, prof.consent, { allowExternalModel: false, consentGrantedAt: "" }), lastUpdatedAt: nowTs() }), "External model consent revoked. Local-only enforced.");
          return;
        }
        e.target.checked = false;
        openModal(`<div class="modal"><div class="row-sb"><h3 style="margin:0;">Allow External Model Extraction?</h3><button class="ibtn" id="mX">✕</button></div>
          <p style="font-size:10.5px;color:var(--tx2);">If enabled, future phases may send sanitized document excerpts (delimited strictly as untrusted data) to a server-side endpoint with zero API keys in client code. No documents leave this device in Phase 1. You can revoke or delete anytime.</p>
          <div class="row" style="justify-content:flex-end;margin-top:9px;"><button class="btn out" id="mC">Keep Local Only</button><button class="btn" id="mGo" style="background:var(--amb);">I Consent</button></div></div>`, () => {
          document.getElementById("mX").onclick = closeModal;
          document.getElementById("mC").onclick = closeModal;
          document.getElementById("mGo").onclick = () => {
            closeModal();
            saveAndRedraw(Object.assign({}, prof, { consent: Object.assign({}, prof.consent, { allowExternalModel: true, consentGrantedAt: nowTs() }), lastUpdatedAt: nowTs() }), "External model consent recorded (still local-only in Phase 1).");
          };
        });
      });

      container.querySelectorAll("[data-cp-cat]").forEach((el) => el.onclick = () => { _catFilter = el.dataset.cpCat || null; draw(); });
      container.querySelectorAll("[data-cp-conf]").forEach((el) => el.onclick = () => {
        const id = el.dataset.cpConf;
        saveAndRedraw(Object.assign({}, prof, { items: prof.items.map((x) => x.id === id ? Object.assign({}, x, { confirmed: !x.confirmed }) : x), lastUpdatedAt: nowTs() }));
      });
      container.querySelectorAll("[data-cp-del]").forEach((el) => el.onclick = () => {
        const id = el.dataset.cpDel;
        const rem = prof.items.filter((x) => x.id !== id);
        saveAndRedraw(Object.assign({}, prof, { items: rem, isConfirmed: rem.some((x) => x.confirmed) ? prof.isConfirmed : false, lastUpdatedAt: nowTs() }), "Deleted profile item.");
      });
      container.querySelectorAll("[data-cp-sdel]").forEach((el) => el.onclick = () => {
        const sid = el.dataset.cpSdel;
        const remItems = prof.items.filter((x) => x.sourceId !== sid);
        saveAndRedraw(Object.assign({}, prof, { sources: prof.sources.filter((s) => s.id !== sid), items: remItems, isConfirmed: remItems.some((x) => x.confirmed) ? prof.isConfirmed : false, lastUpdatedAt: nowTs() }), "Removed source and its extracted items.");
      });
      container.querySelectorAll("[data-cp-edit]").forEach((el) => el.onclick = () => {
        const it = prof.items.find((x) => x.id === el.dataset.cpEdit);
        if (!it) return;
        openModal(`<div class="modal"><div class="row-sb"><h3 style="margin:0;">Edit Item</h3><button class="ibtn" id="mX">✕</button></div>
          <div style="font-size:9.5px;color:var(--tx3);margin-top:4px;">Source: ${esc(SOURCE_BADGES[it.sourceKind] || it.sourceKind)} — ${esc(it.sourceLabel)}</div>
          <input id="mEdit" value="${esc(it.value)}" style="width:100%;margin-top:7px;" />
          <div class="row" style="justify-content:flex-end;margin-top:9px;"><button class="btn out" id="mC">Cancel</button><button class="btn" id="mGo">Save</button></div></div>`, () => {
          document.getElementById("mX").onclick = closeModal;
          document.getElementById("mC").onclick = closeModal;
          document.getElementById("mGo").onclick = () => {
            const v = sanitizeUntrustedText(document.getElementById("mEdit").value, 160);
            closeModal();
            if (!v) return;
            saveAndRedraw(Object.assign({}, prof, { items: prof.items.map((x) => x.id === it.id ? Object.assign({}, x, { value: v, editedByUser: true, confirmed: false }) : x), isConfirmed: false, lastUpdatedAt: nowTs() }), "Item updated. Re-confirm profile before matching.");
          };
        });
      });
      container.querySelector("#cpConfirmAll")?.addEventListener("click", () => {
        if (!prof.items.length) return;
        const ts = nowTs();
        saveAndRedraw(Object.assign({}, prof, { items: prof.items.map((x) => Object.assign({}, x, { confirmed: true })), isConfirmed: true, confirmedAt: ts, lastUpdatedAt: ts }), `Profile confirmed (${prof.items.length} items) at ${ts}.`);
        toast("✓ Research profile confirmed");
      });
      container.querySelector("#cpWipeAll")?.addEventListener("click", () => {
        if (!root.confirm || root.confirm(`Permanently delete all ${prof.items.length} items and ${prof.sources.length} sources from Conferences & Seminars?`)) {
          deleteProfileStorage();
          _catFilter = null;
          prof = defaultProfile();
          _banner = "Research profile permanently deleted.";
          draw();
        }
      });
    };

    draw();
  }

  const api = {
    PROFILE_STORE_KEY, DISCOVERY_STORE_KEY, NOT_FOUND, CATEGORIES, DISCIPLINE_ONTOLOGY, defaultProfile, loadProfile, saveProfile, deleteProfileStorage,
    loadDiscoveryCache, saveDiscoveryCache, deriveQueryTerms, parseConferencelyItems, parseOpenAlexSources, deduplicateAndRank, fetchLiveConferences,
    detectInstructionLikePatterns, sanitizeUntrustedText, buildConsentGuardedPayload,
    extractFromText, parseOrcidJson, fetchFromOrcid, fetchAndExtractFromUrl, extractTextFromFile,
    mergeBundle, renderView,
  };

  if (typeof module !== "undefined" && module.exports) module.exports = api;
  root.FLConferencesProfile = api;
})(typeof window !== "undefined" ? window : globalThis);
