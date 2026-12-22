# Phase 4 — Academic Job Feeds Source Registry

All automated fetching runs **server-side** (`backend/conference-worker/src/job-feeds.js`) with **zero API keys in client code**. Failure of one source never breaks the others (`Promise.allSettled`). Any missing salary, deadline, or location displays **`"Not found"`**.

| Source | Official API / Feed | Access Mode | Terms / Attribution | Limits & Cost | Refresh Interval |
|---|---|---|---|---|---|
| **jobs.ac.uk** | `https://www.jobs.ac.uk/jobs/academic/?format=rss` | Server-side RSS | Public RSS feed; link back to original listing | Free • Polite daily/6h polling | Every 6 hours |
| **USAJOBS** | `https://data.usajobs.gov/api/Search` | Server-side REST API (`env.USAJOBS_API_KEY` + `env.USAJOBS_EMAIL`) | Official US Government open API | Free key • Subject to fair-use rate limits | Every 6 hours |
| **EURAXESS** | `https://euraxess.ec.europa.eu/jobs/search` | **Link-out** (search portal) | No unrestricted public JSON bulk API; link directly | Free | On user click |
| **Nature Careers** | `https://www.nature.com/naturecareers/` | **Link-out** | Commercial portal; no public scraping permitted | Free browse | On user click |
| **AcademicTransfer (NL)** | `https://www.academictransfer.com/en/` | **Link-out** | Portal ToS; link directly | Free browse | On user click |
| **University RSS feeds** | Configurable per institution (`.rss`/`.xml`) | Server-side RSS (opt-in) | Only institutional feeds marked public | Free • Polite polling | Every 12 hours |
| **India — IISc Bengaluru** | `https://iisc.ac.in/careers/` | **Link-out** | Official institute portal (no open JSON API) | Free | On user click |
| **India — IITs (Common)** | `https://www.iitb.ac.in/careers` (etc.) | **Link-out** | Official institute portals | Free | On user click |
| **India — ANRF / SERB** | `https://anrfonline.in/` | **Link-out** | Official national research agency portal | Free | On user click |
| **India — DBT / IndiaBioscience** | `https://indiabioscience.org/grants` & `/jobs` | **Link-out** | Public portal; link back directly | Free | On user click |
| **India — NCBS / TIFR** | `https://www.ncbs.res.in/jobportal/` | **Link-out** | Official institute careers portal | Free | On user click |
