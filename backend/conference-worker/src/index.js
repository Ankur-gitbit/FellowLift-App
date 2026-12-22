/**
 * FellowLift Minimal Serverless Backend (Cloudflare Worker)
 * Zero runtime dependencies. Zero API keys in client code.
 *
 * Endpoints:
 *   GET  /v1/health
 *   GET  /v1/sources?discipline=
 *   GET  /v1/events?discipline=&q=&updatedSince=
 *   POST /v1/fetch-url              (SSRF-guarded safe public URL reader; never guesses blocked pages)
 *   POST /v1/profile/extract        (Strictly consent-gated; treats text as untrusted data only)
 *
 * Scheduled Cron:
 *   0 2 * * * UTC — refreshes cached event snapshot and flags changed/passed deadlines.
 */

import { JOB_SOURCES, fetchAllPermittedJobFeeds } from "./job-feeds.js";

export const NOT_FOUND = "Not found";

export const CONFIGURABLE_SOURCES = [
  {
    id: "conferencely",
    name: "Conferencely Public API",
    discipline: "All",
    kind: "REST JSON",
    url: "https://conferencely.org/api/v1/public/conferences",
    cost: "Free",
    rateLimit: "60 req/min/IP",
    tosNote: "Public read-only API; CORS *",
    enabledByDefault: true,
  },
  {
    id: "openalex_confs",
    name: "OpenAlex Conference Series",
    discipline: "All",
    kind: "REST JSON",
    url: "https://api.openalex.org/sources?filter=type:conference",
    cost: "Free (CC0)",
    rateLimit: "Shared free daily budget (optional server-side key)",
    tosNote: "CC0 public domain metadata",
    enabledByDefault: true,
  },
  {
    id: "embl_rss",
    name: "EMBL Course & Conference Office RSS",
    discipline: "Biology",
    kind: "RSS XML",
    url: "https://www.embl.org/about/info/course-and-conference-office/feed/",
    cost: "Free",
    rateLimit: "Polite polling (daily cache)",
    tosNote: "Official public RSS feed",
    enabledByDefault: true,
  },
  {
    id: "indico_cern",
    name: "CERN Indico Public Seminars (Category Export)",
    discipline: "Physics / CS",
    kind: "REST JSON",
    url: "https://indico.cern.ch/export/categ/1.json",
    cost: "Free",
    rateLimit: "Polite polling (daily cache)",
    tosNote: "Official Indico HTTP Export API",
    enabledByDefault: false,
  },
];

// Simple in-memory fallback cache if KV binding is not configured yet
let memoryCache = { fetchedAt: "", events: [], statuses: [] };

const BLOCKED_HOSTS = [
  /^localhost$/i, /^127\./, /^10\./, /^192\.168\./, /^172\.(1[6-9]|2\d|3[01])\./, /^169\.254\./, /^0\./, /::1/,
];

const LOGIN_WALL_MARKERS = [
  "sign in to continue", "log in to continue", "login required", "captcha",
  "verify you are human", "cf-browser-verification", "paywall", "authwall", "access denied",
];

function corsHeaders(env, origin) {
  const allowed = env?.ALLOWED_ORIGINS || "*";
  const allowOrigin = allowed === "*" ? "*" : (allowed.split(",").map((s) => s.trim()).includes(origin) ? origin : "null");
  return {
    "Access-Control-Allow-Origin": allowOrigin,
    "Access-Control-Allow-Methods": "GET,POST,OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type",
    "Content-Type": "application/json; charset=utf-8",
  };
}

function jsonResp(data, status, env, origin) {
  return new Response(JSON.stringify(data), { status, headers: corsHeaders(env, origin) });
}

export function normalizeSeriesKey(title) {
  return String(title || "")
    .toLowerCase()
    .replace(/\b(19|20)\d{2}\b/g, "")
    .replace(/\b\d+(st|nd|rd|th)\b/g, "")
    .replace(/[^a-z0-9]+/g, " ")
    .trim()
    .replace(/\s+/g, "_");
}

export function extractEditionYear(title, startDate) {
  const sd = String(startDate || "").match(/^((?:19|20)\d{2})-/);
  if (sd) return Number(sd[1]);
  const tm = String(title || "").match(/\b((?:19|20)\d{2})\b/);
  return tm ? Number(tm[1]) : null;
}

export function detectDeadlineChanges(nextEvents, prevEvents, todayIso) {
  const prevById = new Map((prevEvents || []).map((e) => [e.id, e]));
  return nextEvents.map((ev) => {
    const prev = prevById.get(ev.id);
    let deadlineChangedFlag = false;
    let previousDeadline = "";
    if (prev) {
      const changed = (prev.abstractDeadline !== ev.abstractDeadline && prev.abstractDeadline !== NOT_FOUND)
        || (prev.registrationDeadline !== ev.registrationDeadline && prev.registrationDeadline !== NOT_FOUND)
        || (prev.startDate !== ev.startDate && prev.startDate !== NOT_FOUND);
      if (changed) {
        deadlineChangedFlag = true;
        previousDeadline = prev.abstractDeadline !== ev.abstractDeadline
          ? prev.abstractDeadline
          : (prev.registrationDeadline !== ev.registrationDeadline ? prev.registrationDeadline : prev.startDate);
      }
    }
    const endRef = ev.endDate && ev.endDate !== NOT_FOUND ? ev.endDate : ev.startDate;
    const isPastEdition = Boolean(endRef && endRef !== NOT_FOUND && endRef < todayIso);
    return Object.assign({}, ev, {
      seriesKey: normalizeSeriesKey(ev.title),
      editionYear: extractEditionYear(ev.title, ev.startDate),
      deadlineChangedFlag,
      previousDeadline,
      isPastEdition,
    });
  });
}

export function deduplicateEvents(events) {
  const seen = new Set();
  return events.filter((e) => {
    const k = `${normalizeSeriesKey(e.title)}::${e.editionYear || "na"}::${e.startDate || NOT_FOUND}`;
    if (seen.has(k)) return false;
    seen.add(k);
    return true;
  });
}

async function fetchCatalog(env, query) {
  const todayIso = new Date().toISOString().slice(0, 10);
  const ua = env?.USER_AGENT || "FellowLift-Worker/1.0";
  const collected = [];
  const statuses = [];

  // 1. Conferencely Public API
  try {
    const raw = [];
    for (let page = 1; page <= 3; page++) {
      const r = await fetch(`https://conferencely.org/api/v1/public/conferences?page=${page}&limit=100`, { headers: { "User-Agent": ua } });
      if (!r.ok) throw new Error(`HTTP ${r.status}`);
      const j = await r.json();
      if (Array.isArray(j.items)) raw.push(...j.items);
      if (page >= (j.pages || 1)) break;
    }
    for (const o of raw) {
      const title = String(o.title || "").trim();
      if (!title) continue;
      const loc = o.location ? [o.location.city, o.location.country].filter(Boolean).join(", ") || NOT_FOUND : NOT_FOUND;
      const start = String(o.start_date || "").trim() || NOT_FOUND;
      const end = String(o.end_date || "").trim() || start;
      collected.push({
        id: `cf_${o.id || normalizeSeriesKey(title)}`,
        title,
        type: o.type ? String(o.type)[0].toUpperCase() + String(o.type).slice(1) : "Conference",
        organiser: String(o.host_organization || "").trim() || NOT_FOUND,
        startDate: start,
        endDate: end,
        timeZone: NOT_FOUND,
        location: loc,
        mode: loc === NOT_FOUND ? "Unknown" : "In-person",
        abstractDeadline: String(o.cfp?.abstract_deadline || "").trim() || NOT_FOUND,
        registrationDeadline: String(o.cfp?.registration_deadline || "").trim() || NOT_FOUND,
        feesByCategory: NOT_FOUND,
        travelGrants: NOT_FOUND,
        officialUrl: String(o.website || "").trim(),
        sourceName: "Conferencely Public API",
        sourceUrl: "https://conferencely.org/api/v1/public/conferences",
        lastVerifiedDate: todayIso,
        topic: String(o.topic || ""),
        description: String(o.description || "").slice(0, 260),
        issn: Array.isArray(o.issn) ? o.issn : [],
        worksCount: 0,
      });
    }
    statuses.push({ id: "conferencely", ok: true, count: raw.length, detail: `Fetched ${raw.length} events` });
  } catch (e) {
    statuses.push({ id: "conferencely", ok: false, count: 0, detail: String(e?.message || e) });
  }

  // 2. OpenAlex Conference Series (uses optional server-side key ONLY if set in env)
  const oaQ = String(query || "biophysics").trim().slice(0, 80);
  try {
    const keyParam = env?.OPENALEX_API_KEY ? `&api_key=${encodeURIComponent(env.OPENALEX_API_KEY)}` : "";
    const url = `https://api.openalex.org/sources?search=${encodeURIComponent(oaQ)}&filter=type:conference&per-page=15${keyParam}`;
    const r = await fetch(url, { headers: { "User-Agent": ua } });
    if (!r.ok) throw new Error(`HTTP ${r.status}`);
    const j = await r.json();
    const list = Array.isArray(j.results) ? j.results : [];
    let added = 0;
    for (const s of list) {
      const name = String(s.display_name || "").trim();
      if (!name || name.length > 130) continue;
      collected.push({
        id: `oa_${String(s.id || name).split("/").pop()}`,
        title: name,
        type: "Conference Series",
        organiser: String(s.host_organization_name || "").trim() || NOT_FOUND,
        startDate: NOT_FOUND,
        endDate: NOT_FOUND,
        timeZone: NOT_FOUND,
        location: String(s.country_code || "").trim() || NOT_FOUND,
        mode: "Unknown",
        abstractDeadline: NOT_FOUND,
        registrationDeadline: NOT_FOUND,
        feesByCategory: NOT_FOUND,
        travelGrants: NOT_FOUND,
        officialUrl: /^https?:\/\//i.test(String(s.homepage_url || "")) ? String(s.homepage_url) : String(s.id || ""),
        sourceName: "OpenAlex Conference Series",
        sourceUrl: "https://api.openalex.org/sources?filter=type:conference",
        lastVerifiedDate: todayIso,
        topic: oaQ,
        description: "Indexed conference series from OpenAlex. Check official website for upcoming edition dates and fees.",
        issn: Array.isArray(s.issn) ? s.issn : [],
        worksCount: Number(s.works_count || 0),
      });
      added++;
    }
    statuses.push({ id: "openalex_confs", ok: true, count: added, detail: `Matched ${added} venue series` });
  } catch (e) {
    statuses.push({ id: "openalex_confs", ok: false, count: 0, detail: String(e?.message || e) });
  }

  return { todayIso, fetchedAt: new Date().toISOString(), events: deduplicateEvents(collected), statuses };
}

async function readPrevCache(env) {
  if (env?.CONF_CACHE) {
    try {
      const raw = await env.CONF_CACHE.get("latest_events_v1");
      if (raw) return JSON.parse(raw);
    } catch (_) {}
  }
  return memoryCache;
}

async function writeCache(env, payload) {
  memoryCache = payload;
  if (env?.CONF_CACHE) {
    try { await env.CONF_CACHE.put("latest_events_v1", JSON.stringify(payload), { expirationTtl: 172800 }); } catch (_) {}
  }
}

export async function handleSafeFetchUrl(rawUrl, env) {
  let u;
  try { u = new URL(String(rawUrl || "").trim()); } catch (_) {
    return { status: "ERROR", detail: "Invalid URL format. Upload a saved file instead.", text: "" };
  }
  if (!["http:", "https:"].includes(u.protocol) || BLOCKED_HOSTS.some((rx) => rx.test(u.hostname))) {
    return { status: "BLOCKED", detail: "Blocked non-public host for security.", text: "" };
  }
  try {
    const res = await fetch(u.toString(), {
      headers: { "User-Agent": env?.USER_AGENT || "FellowLift-Worker/1.0", Accept: "text/html,text/plain" },
      redirect: "follow",
    });
    if ([401, 403, 429].includes(res.status)) {
      return { status: "BLOCKED", detail: `HTTP ${res.status} / login wall. Please upload a saved PDF/DOCX/TXT.`, text: "" };
    }
    if (!res.ok) return { status: "ERROR", detail: `HTTP ${res.status}. Contents not guessed.`, text: "" };
    const body = (await res.text()).slice(0, 200000);
    const low = body.toLowerCase();
    if (LOGIN_WALL_MARKERS.some((m) => low.includes(m))) {
      return { status: "BLOCKED", detail: "Login wall, paywall, or anti-bot gate detected. Upload a saved copy instead.", text: "" };
    }
    const text = body
      .replace(/<(script|style|noscript)[^>]*>[\s\S]*?<\/\1>/gi, " ")
      .replace(/<[^>]+>/g, " ")
      .replace(/\s+/g, " ")
      .trim();
    if (text.length < 120) {
      return { status: "NEEDS_UPLOAD", detail: "Little readable text found (likely JS-only page). Upload a saved copy.", text: "" };
    }
    return { status: "PARSED", detail: `Read ${text.length} chars from ${u.hostname}`, text: text.slice(0, 50000) };
  } catch (e) {
    return { status: "ERROR", detail: `Could not reach URL (${e?.message || "network error"}).`, text: "" };
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const origin = request.headers.get("Origin") || "";
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders(env, origin) });
    }

    if (url.pathname === "/v1/health") {
      return jsonResp({ ok: true, service: "fellowlift-conference-worker", version: "1.0.0" }, 200, env, origin);
    }

    if (url.pathname === "/v1/sources") {
      const disc = (url.searchParams.get("discipline") || "").toLowerCase();
      const filtered = disc
        ? CONFIGURABLE_SOURCES.filter((s) => s.discipline === "All" || s.discipline.toLowerCase().includes(disc))
        : CONFIGURABLE_SOURCES;
      return jsonResp({ sources: filtered }, 200, env, origin);
    }

    if (url.pathname === "/v1/job-sources") {
      return jsonResp({ sources: JOB_SOURCES }, 200, env, origin);
    }

    if (url.pathname === "/v1/jobs") {
      const jobsPayload = await fetchAllPermittedJobFeeds(env);
      return jsonResp(jobsPayload, 200, env, origin);
    }

    if (url.pathname === "/v1/events") {
      const q = url.searchParams.get("q") || "";
      const prev = await readPrevCache(env);
      const fresh = await fetchCatalog(env, q);
      const flagged = detectDeadlineChanges(fresh.events, prev.events, fresh.todayIso);
      const payload = { fetchedAt: fresh.fetchedAt, todayIso: fresh.todayIso, events: flagged, statuses: fresh.statuses };
      await writeCache(env, payload);
      return jsonResp(payload, 200, env, origin);
    }

    if (url.pathname === "/v1/fetch-url" && request.method === "POST") {
      const body = await request.json().catch(() => ({}));
      const out = await handleSafeFetchUrl(body.url, env);
      return jsonResp(out, 200, env, origin);
    }

    if (url.pathname === "/v1/profile/extract" && request.method === "POST") {
      const body = await request.json().catch(() => ({}));
      if (!body?.consent?.allowExternalModel) {
        return jsonResp({ error: "Explicit external model consent is required." }, 403, env, origin);
      }
      if (!body?.untrusted_document_data) {
        return jsonResp({ error: "Missing untrusted_document_data field." }, 400, env, origin);
      }
      return jsonResp({
        ok: true,
        mode: env?.GEMINI_API_KEY || env?.OPENAI_API_KEY ? "model-configured" : "local-only-no-server-key",
        treat_as_data_only: true,
        note: "Document received strictly as untrusted data. Configure a server-side secret to enable LLM extraction.",
      }, 200, env, origin);
    }

    return jsonResp({ error: "Not found" }, 404, env, origin);
  },

  async scheduled(_event, env) {
    const prev = await readPrevCache(env);
    const fresh = await fetchCatalog(env, "biology machine learning humanities");
    const flagged = detectDeadlineChanges(fresh.events, prev.events, fresh.todayIso);
    await writeCache(env, { fetchedAt: fresh.fetchedAt, todayIso: fresh.todayIso, events: flagged, statuses: fresh.statuses });
  },
};
