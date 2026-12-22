/**
 * Phase 4 — Server-Side Academic Job Feeds Aggregator
 * - Failure of one source NEVER breaks the others (Promise.allSettled).
 * - Deduplicates by normalized title + institution.
 * - Expires closed/past postings honestly.
 * - Missing values are strictly "Not found" (zero invented salaries/deadlines).
 * - API keys (e.g., USAJOBS_API_KEY) live ONLY in Worker env secrets.
 */

export const NOT_FOUND = "Not found";

export const JOB_SOURCES = [
  { id: "jobs_ac_uk", name: "jobs.ac.uk RSS", mode: "RSS", url: "https://www.jobs.ac.uk/jobs/academic/?format=rss", region: "UK / Global", refreshHours: 6, permitted: true },
  { id: "usajobs", name: "USAJOBS API", mode: "REST API", url: "https://data.usajobs.gov/api/Search", region: "USA", refreshHours: 6, permitted: true, requiresEnvSecret: "USAJOBS_API_KEY" },
  { id: "euraxess", name: "EURAXESS Portal", mode: "Link-out", url: "https://euraxess.ec.europa.eu/jobs/search", region: "Europe", refreshHours: 0, permitted: true },
  { id: "india_bioscience", name: "IndiaBioscience Jobs & Grants", mode: "Link-out", url: "https://indiabioscience.org/jobs", region: "India", refreshHours: 0, permitted: true },
  { id: "india_iisc", name: "IISc Bengaluru Careers", mode: "Link-out", url: "https://iisc.ac.in/careers/", region: "India", refreshHours: 0, permitted: true },
  { id: "india_anrf", name: "ANRF (SERB) Funding & Fellowships", mode: "Link-out", url: "https://anrfonline.in/", region: "India", refreshHours: 0, permitted: true },
  { id: "india_ncbs", name: "NCBS / TIFR Job Portal", mode: "Link-out", url: "https://www.ncbs.res.in/jobportal/", region: "India", refreshHours: 0, permitted: true },
];

export function parseRssItems(xml, sourceName, sourceUrl, lastChecked) {
  const out = [];
  const itemRx = /<item>([\s\S]*?)<\/item>/gi;
  const pick = (block, tag) => {
    const m = block.match(new RegExp(`<${tag}[^>]*>(?:<!\\[CDATA\\[)?([\\s\\S]*?)(?:\\]\\]>)?<\\/${tag}>`, "i"));
    return m ? m[1].replace(/<[^>]+>/g, "").replace(/&amp;/g, "&").replace(/&lt;/g, "<").replace(/&gt;/g, ">").trim() : "";
  };
  let m;
  while ((m = itemRx.exec(String(xml || ""))) !== null && out.length < 30) {
    const b = m[1];
    const title = pick(b, "title");
    const link = pick(b, "link");
    if (!title) continue;
    out.push({
      id: `rss_${sourceName}_${title.toLowerCase().replace(/[^a-z0-9]+/g, "_").slice(0, 40)}`,
      title,
      institution: NOT_FOUND,
      location: NOT_FOUND,
      salary: NOT_FOUND,
      deadline: NOT_FOUND,
      publishedAt: pick(b, "pubDate") || NOT_FOUND,
      url: link || sourceUrl,
      sourceName,
      sourceUrl,
      lastChecked,
    });
  }
  return out;
}

export function normalizeAndExpireJobs(jobs, todayIso) {
  const seen = new Set();
  return (jobs || []).filter((j) => {
    if (j.deadline && /^\d{4}-\d{2}-\d{2}$/.test(j.deadline) && j.deadline < todayIso) return false;
    const key = `${String(j.title || "").toLowerCase().replace(/[^a-z0-9]+/g, "")}::${String(j.institution || "").toLowerCase().replace(/[^a-z0-9]+/g, "")}`;
    if (seen.has(key)) return false;
    seen.add(key);
    return true;
  });
}

export async function fetchAllPermittedJobFeeds(env = {}, fetchImpl = fetch) {
  const lastChecked = new Date().toISOString();
  const todayIso = lastChecked.slice(0, 10);

  const tasks = [
    (async () => {
      const url = "https://www.jobs.ac.uk/jobs/academic/?format=rss";
      const res = await fetchImpl(url, { headers: { "User-Agent": env.USER_AGENT || "FellowLift-Worker/1.0" } });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      return { source: "jobs.ac.uk RSS", items: parseRssItems(await res.text(), "jobs.ac.uk RSS", url, lastChecked) };
    })(),
    (async () => {
      if (!env.USAJOBS_API_KEY || !env.USAJOBS_EMAIL) {
        return { source: "USAJOBS API", items: [], skipped: "Server-side USAJOBS_API_KEY / USAJOBS_EMAIL not configured." };
      }
      const url = "https://data.usajobs.gov/api/Search?Keyword=research&ResultsPerPage=15";
      const res = await fetchImpl(url, {
        headers: { "Authorization-Key": env.USAJOBS_API_KEY, "User-Agent": env.USAJOBS_EMAIL },
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const j = await res.json();
      const items = (j?.SearchResult?.SearchResultItems || []).map((row) => {
        const d = row.MatchedObjectDescriptor || {};
        return {
          id: `usajobs_${row.MatchedObjectId}`,
          title: d.PositionTitle || NOT_FOUND,
          institution: d.OrganizationName || NOT_FOUND,
          location: d.PositionLocationDisplay || NOT_FOUND,
          salary: d.PositionRemuneration?.[0] ? `${d.PositionRemuneration[0].MinimumRange}-${d.PositionRemuneration[0].MaximumRange} ${d.PositionRemuneration[0].Description || ""}`.trim() : NOT_FOUND,
          deadline: String(d.ApplicationCloseDate || "").slice(0, 10) || NOT_FOUND,
          publishedAt: String(d.PublicationStartDate || "").slice(0, 10) || NOT_FOUND,
          url: d.PositionURI || url,
          sourceName: "USAJOBS API",
          sourceUrl: url,
          lastChecked,
        };
      });
      return { source: "USAJOBS API", items };
    })(),
  ];

  const settled = await Promise.allSettled(tasks);
  const statuses = [];
  const collected = [];
  settled.forEach((s, idx) => {
    const fallbackName = idx === 0 ? "jobs.ac.uk RSS" : "USAJOBS API";
    if (s.status === "fulfilled") {
      collected.push(...s.value.items);
      statuses.push({ source: s.value.source, ok: !s.value.skipped, count: s.value.items.length, detail: s.value.skipped || `Fetched ${s.value.items.length} item(s)`, lastChecked });
    } else {
      statuses.push({ source: fallbackName, ok: false, count: 0, detail: String(s.reason?.message || s.reason), lastChecked });
    }
  });

  return {
    lastChecked,
    jobs: normalizeAndExpireJobs(collected, todayIso),
    statuses,
    linkOuts: JOB_SOURCES.filter((s) => s.mode === "Link-out"),
  };
}
