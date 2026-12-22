import test from "node:test";
import assert from "node:assert/strict";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
require("../apple/shared-web/auth-sync.js");
const ps = require("../apple/shared-web/productivity-suite.js");

test("Phase 5 Status Board: groups positions & bookmarked fellowships by stage", () => {
  const cols = ps.buildBoardColumns(
    {
      positions: [{ id: "1", positionTitle: "Postdoc", institution: "EMBL", applicationStatus: "Applied" }],
      trackers: { prog_f1: { bookmarked: true, stage: "Preparing" } },
    },
    [{ id: "f1", name: "EMBO", countryName: "Germany", deadlineDate: "2027-02-01" }],
  );
  assert.equal(cols.Applied.length, 1);
  assert.equal(cols.Preparing.length, 1);
});

test("Phase 5 Eligibility filter respects stage, nationality & year", () => {
  const res = ps.filterByEligibility([
    { name: "OK", degreeLevel: "Postdoc", eligibilityIndian: "Eligible", deadlineDate: "2027-03-01" },
    { name: "NoInd", degreeLevel: "Postdoc", eligibilityIndian: "Not Eligible", deadlineDate: "2027-03-01" },
    { name: "PhDOnly", degreeLevel: "PhD", eligibilityIndian: "Eligible", deadlineDate: "2027-03-01" },
  ], { careerStage: "Postdoc", nationality: "India", maxDegreeYear: 2027 });
  assert.equal(res.length, 1);
  assert.equal(res[0].name, "OK");
});

test("Phase 5 Versioned Backup creates & verifies SHA-256 checksum and strips secrets", async () => {
  const bk = await ps.createVersionedBackup({ githubToken: "secret", positions: [{ id: "p1" }] });
  assert.equal(bk.schemaVersion, 2);
  assert.equal(bk.data.appState.githubToken, undefined);
  const ok = await ps.verifyVersionedBackup(bk);
  assert.equal(ok.ok, true);
  assert.equal(ok.positions, 1);

  bk.data.appState.positions.push({ id: "tampered" });
  const bad = await ps.verifyVersionedBackup(bk);
  assert.equal(bad.ok, false);
});
