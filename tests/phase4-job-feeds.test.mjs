import test from "node:test";
import assert from "node:assert/strict";
import { parseRssItems, normalizeAndExpireJobs, fetchAllPermittedJobFeeds, JOB_SOURCES } from "../backend/conference-worker/src/job-feeds.js";

test("Phase 4 Job Feeds: includes India & EURAXESS link-outs and isolates source failures", async () => {
  assert.ok(JOB_SOURCES.some((s) => s.region === "India"));
  assert.ok(JOB_SOURCES.some((s) => s.id === "euraxess"));

  const fakeFetch = async (url) => {
    if (url.includes("jobs.ac.uk")) return { ok: false, status: 503 };
    return {
      ok: true,
      json: async () => ({
        SearchResult: {
          SearchResultItems: [{
            MatchedObjectId: "123",
            MatchedObjectDescriptor: {
              PositionTitle: "Postdoctoral Research Scientist",
              OrganizationName: "NIH",
              PositionLocationDisplay: "Bethesda, MD",
              ApplicationCloseDate: "2027-03-01",
              PositionURI: "https://www.usajobs.gov/job/123",
            },
          }],
        },
      }),
    };
  };

  const res = await fetchAllPermittedJobFeeds({ USAJOBS_API_KEY: "test", USAJOBS_EMAIL: "test@example.org" }, fakeFetch);
  assert.equal(res.jobs.length, 1);
  assert.equal(res.jobs[0].salary, "Not found");
  assert.equal(res.statuses.find((s) => s.source === "jobs.ac.uk RSS").ok, false);
  assert.equal(res.statuses.find((s) => s.source === "USAJOBS API").ok, true);
});

test("Phase 4 Job Feeds: RSS parser sets missing fields to 'Not found' & expires closed posts", () => {
  const xml = `<rss><channel><item><title>PhD Fellow</title><link>https://jobs.ac.uk/1</link></item></channel></rss>`;
  const items = parseRssItems(xml, "jobs.ac.uk RSS", "https://jobs.ac.uk/rss", "2026-12-23T00:00:00Z");
  assert.equal(items.length, 1);
  assert.equal(items[0].salary, "Not found");
  assert.equal(items[0].deadline, "Not found");

  const filtered = normalizeAndExpireJobs([
    { title: "Expired Role", institution: "Lab A", deadline: "2026-01-01" },
    { title: "Open Role", institution: "Lab B", deadline: "2027-06-01" },
    { title: "Open Role", institution: "Lab B", deadline: "2027-06-01" },
  ], "2026-12-23");
  assert.equal(filtered.length, 1);
  assert.equal(filtered[0].title, "Open Role");
});
