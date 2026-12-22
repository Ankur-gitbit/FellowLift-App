import test from "node:test";
import assert from "node:assert/strict";
import { createRequire } from "node:module";
import { normalizeSeriesKey, extractEditionYear, detectDeadlineChanges, deduplicateEvents } from "../backend/conference-worker/src/index.js";

const require = createRequire(import.meta.url);
const cp = require("../apple/shared-web/conferences-profile.js");
const ci = require("../apple/shared-web/conferences-intel.js");

test("Worker: annual edition grouping, deduplication & deadline-change detection", () => {
  assert.equal(normalizeSeriesKey("Biophysical Society Annual Meeting 2027"), "biophysical_society_annual_meeting");
  assert.equal(extractEditionYear("ICCV 2027", "2027-10-04"), 2027);
  const prev = [{ id: "e1", title: "Bio Conf 2027", startDate: "2027-05-01", endDate: "2027-05-03", abstractDeadline: "2027-01-15", registrationDeadline: "Not found" }];
  const next = [{ id: "e1", title: "Bio Conf 2027", startDate: "2027-05-01", endDate: "2027-05-03", abstractDeadline: "2027-02-01", registrationDeadline: "Not found" }];
  const flagged = detectDeadlineChanges(next, prev, "2026-12-22");
  assert.equal(flagged[0].deadlineChangedFlag, true);
  assert.equal(flagged[0].previousDeadline, "2027-01-15");
  assert.equal(flagged[0].isPastEdition, false);

  const dup = deduplicateEvents([
    { id: "a", title: "ICCV 2027", editionYear: 2027, startDate: "2027-10-04" },
    { id: "b", title: "ICCV 2027", editionYear: 2027, startDate: "2027-10-04" },
  ]);
  assert.equal(dup.length, 1);
});

test("Phase 3 Credibility: Verified vs Unverified vs Caution + lookalike check", () => {
  const verified = ci.evaluateCredibility({
    title: "Biophysical Society Annual Meeting",
    organiser: "Biophysical Society",
    officialUrl: "https://www.biophysics.org",
    sourceName: "OpenAlex Conference Series",
    worksCount: 1420,
    issn: ["0006-3495"],
    description: "Annual biophysics meeting",
  });
  assert.equal(verified.level, "Verified");
  assert.equal(verified.programmeCommittee, "Not found");
  assert.equal(verified.reviewProcess, "Not found");
  assert.equal(verified.fieldRanking, "Not found");

  const unverified = ci.evaluateCredibility({
    title: "Regional Workshop on Methods",
    organiser: "Not found",
    officialUrl: "https://example.com",
    sourceName: "Conferencely Public API",
    worksCount: 0,
    description: "",
  });
  assert.equal(unverified.level, "Unverified");

  const predatory = ci.evaluateCredibility({
    title: "Global International Congress",
    organiser: "Private Organizer",
    officialUrl: "https://fastconf.biz",
    sourceName: "Unknown Feed",
    worksCount: 0,
    description: "Guaranteed acceptance in 24 hours with no peer review across engineering, medicine, arts, business, law.",
  });
  assert.equal(predatory.level, "Caution");
  assert.ok(predatory.warnings.length >= 2);

  const lookalike = ci.evaluateCredibility({
    title: "NeurIPS 2027 Special Edition",
    organiser: "Random Group",
    officialUrl: "https://fake-neurips-mirror.info",
    sourceName: "Feed",
    worksCount: 0,
    description: "",
  });
  assert.equal(lookalike.level, "Caution");
  assert.ok(lookalike.warnings.some((w) => w.includes("resembles flagship")));
});

test("Phase 4 Matching: 3 diverse profiles (Biology, CS, Humanities) + rating adjustment", () => {
  const bioProf = { items: cp.extractFromText("Postdoctoral fellow in DNA origami, mechanobiology, BioAFM, confocal microscopy. Project: Engineering viscoelastic DNA hydrogels for 3D organoids.", "CV_PDF", "bio.pdf").items };
  const csProf = { items: cp.extractFromText("PhD candidate in computer vision, deep learning, PyTorch, large language model interpretability.", "CV_DOCX", "cs.docx").items };
  const humProf = { items: cp.extractFromText("Assistant Professor in early modern history, comparative literature, archival research, digital humanities.", "PASTED_TEXT", "hum.txt").items };

  const events = [
    { id: "bio", title: "Mechanobiology & DNA Hydrogels Symposium", topic: "Biophysics", type: "Symposium", organiser: "EMBL", startDate: "2027-06-10", endDate: "2027-06-13", feesByCategory: "Not found", description: "BioAFM and confocal imaging of 3D organoids" },
    { id: "cs", title: "ICCV 2027", topic: "Computer Vision", type: "Conference", organiser: "IEEE", startDate: "2027-10-04", endDate: "2027-10-09", feesByCategory: "Not found", description: "Computer vision and deep learning" },
    { id: "hum", title: "Early Modern Archival Studies Congress", topic: "History", type: "Conference", organiser: "Historical Society", startDate: "2027-07-01", endDate: "2027-07-04", feesByCategory: "Not found", description: "Comparative literature and archival research" },
  ];

  const rBio = ci.scoreRelevance(events[0], bioProf, {}, events, "2026-12-22");
  const rBioMiss = ci.scoreRelevance(events[2], bioProf, {}, events, "2026-12-22");
  assert.ok(rBio.score > rBioMiss.score);
  assert.ok(rBio.citations.length >= 2);

  const rCs = ci.scoreRelevance(events[1], csProf, {}, events, "2026-12-22");
  assert.ok(rCs.citations.some((c) => c.includes("Artificial Intelligence") || c.includes("vision") || c.includes("Computer")));

  const rHum = ci.scoreRelevance(events[2], humProf, {}, events, "2026-12-22");
  assert.ok(rHum.citations.some((c) => c.includes("History") || c.includes("Literature") || c.includes("Archival")));

  const boosted = ci.scoreRelevance(events[1], csProf, { cs: { rating: 5 } }, events, "2026-12-22");
  const lowered = ci.scoreRelevance(events[1], csProf, { cs: { rating: 1 } }, events, "2026-12-22");
  assert.ok(boosted.score > lowered.score);
});

test("Phase 5 Planner: counts backward from real deadlines, never invents missing ones", () => {
  const withDates = ci.buildPlannerTasks({ startDate: "2027-10-04", abstractDeadline: "2027-03-15", registrationDeadline: "2027-08-01" });
  assert.equal(withDates.find((t) => t.id === "abs_draft").dueDate, "2027-03-01");
  assert.equal(withDates.find((t) => t.id === "visa_check").dueDate, "2027-08-05");
  assert.equal(withDates.find((t) => t.id === "reg_done").dueDate, "2027-08-01");

  const missingDates = ci.buildPlannerTasks({ startDate: "Not found", abstractDeadline: "Not found", registrationDeadline: "Not found" });
  assert.ok(missingDates.every((t) => t.dueDate === "Not found"));
});

test("Phase 5 .ics Export & Travel Grant Funding Link", () => {
  const ev = {
    id: "iccv_2027", title: "ICCV 2027", type: "Conference", organiser: "IEEE",
    startDate: "2027-10-04", endDate: "2027-10-09", timeZone: "Not found",
    location: "Honolulu, United States", abstractDeadline: "2027-03-15", registrationDeadline: "Not found",
    feesByCategory: "Not found", travelGrants: "Not found", officialUrl: "https://iccv.thecvf.com",
    sourceName: "Conferencely Public API", lastVerifiedDate: "2026-12-22", topic: "Computer Vision",
  };
  const ics = ci.buildIcs([ev]);
  assert.ok(ics.includes("BEGIN:VCALENDAR"));
  assert.ok(ics.includes("DTSTART;VALUE=DATE:20271004"));
  assert.ok(ics.includes("DTEND;VALUE=DATE:20271010")); // exclusive end date
  assert.ok(ics.includes("Abstract Deadline: ICCV 2027"));
  assert.ok(ics.includes("Time zone: Not found on source"));
  assert.ok(ics.includes("BEGIN:VALARM"));
  assert.ok(ics.includes("END:VCALENDAR"));

  const grant = ci.buildTravelGrantProgram(ev);
  assert.equal(grant.category, "Travel Grant");
  assert.equal(grant.grossAnnualLocal, 0);
  assert.equal(grant.status, "Verify");
  assert.equal(grant.deadlineDate, "2027-03-15");
});
