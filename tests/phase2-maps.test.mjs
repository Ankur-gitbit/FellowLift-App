import test from "node:test";
import assert from "node:assert/strict";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const maps = require("../apple/shared-web/maps-module.js");

test("Phase 2 Maps: tile providers keep explicit attribution and do NOT hit free OSM tile server", () => {
  Object.values(maps.TILE_LAYERS).forEach((cfg) => {
    assert.ok(!cfg.url.includes("tile.openstreetmap.org"), "Must not assume free public OSM tile server");
    assert.ok(cfg.attribution && cfg.attribution.length > 10, "Must include tile provider attribution");
  });
});

test("Phase 2 Maps: unknown locations are NEVER placed on guessed (0,0)/(20,0)/(30,10) points", () => {
  const { mapped, unmapped } = maps.resolveLocations(
    [{ id: "l1", name: "Goepfrich Lab", piName: "Prof. Goepfrich", institution: "Heidelberg Univ", city: "Heidelberg", countryCode: "DEU", lat: 49.4176, lon: 8.6708 }],
    [
      { id: "p1", positionTitle: "Postdoc Unknown", institution: "Mystery Lab", location: "Somewhere", countryCode: "DEU" },
      { id: "p2", positionTitle: "Postdoc Cached", institution: "ETH Zurich", location: "Zurich", countryCode: "CHE" },
    ],
    [{ id: "c1", title: "ICCV 2027", organiser: "IEEE", location: "Honolulu, USA" }],
    { "eth zurich|zurich|che": { institution: "ETH Zurich", city: "Zurich", country: "CHE", lat: 47.3769, lon: 8.5417, precision: "city" } },
  );
  assert.equal(mapped.length, 2);
  assert.equal(mapped.find((m) => m.id === "lab_l1").precision, "institution");
  assert.equal(mapped.find((m) => m.id === "pos_p2").precision, "city");
  assert.equal(unmapped.length, 2);
  assert.ok(unmapped.some((u) => u.id === "pos_p1"));
  assert.ok(unmapped.some((u) => u.id === "conf_c1"));
  assert.equal(maps.isValidLatLon(0, 0), false);
});

test("Phase 2 Maps: spatial clustering groups nearby pins without random jitter", () => {
  const pts = [
    { lat: 49.4, lon: 8.67 },
    { lat: 49.41, lon: 8.68 },
    { lat: 35.67, lon: 139.65 },
  ];
  const clusters = maps.clusterPoints(pts, 2, (lat, lon) => ({ x: lon, y: -lat }));
  assert.equal(clusters.length, 2);
  assert.equal(clusters[0].items.length, 2);
  assert.equal(clusters[1].items.length, 1);
});
