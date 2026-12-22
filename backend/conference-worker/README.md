# FellowLift Conference Worker (Minimal Backend)

Zero-dependency Cloudflare Worker providing server-side conference/seminar caching, deadline-change detection, SSRF-guarded URL reading, and a consent-gated profile extraction endpoint. **No API keys are ever shipped in client code.**

## Endpoints
- `GET /v1/health` — liveness check
- `GET /v1/sources?discipline=` — configurable per-discipline source registry (with access method, cost, rate limit, ToS note)
- `GET /v1/events?q=` — fetches, normalizes, deduplicates, groups annual editions (`seriesKey` / `editionYear`), and flags changed/passed deadlines (`deadlineChangedFlag`, `previousDeadline`, `isPastEdition`). Every missing value is `"Not found"`.
- `POST /v1/fetch-url` — safe public URL reader; blocks private/local hosts, reports login walls/paywalls/CAPTCHAs honestly without guessing.
- `POST /v1/profile/extract` — returns `403` unless `consent.allowExternalModel === true`; strictly treats input as untrusted data (`treat_as_data_only: true`).

## Optional Deployment
```bash
cd backend/conference-worker
npx wrangler deploy
# Optional KV cache for deadline-change persistence across cron runs:
npx wrangler kv:namespace create CONF_CACHE
# Optional server-side API keys (never put in Android/Web client code):
npx wrangler secret put OPENALEX_API_KEY
```

Then paste the deployed `https://<name>.workers.dev` URL into **FellowLift → 🎤 Events → Sources / Backend**. When left blank or offline, FellowLift seamlessly falls back to direct zero-key public APIs (`Conferencely`, `OpenAlex`, `EMBL RSS`) + local offline cache.
