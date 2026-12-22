import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";

const ROOT = path.resolve(import.meta.dirname, "..");
const INDEX = fs.readFileSync(path.join(ROOT, "apple/shared-web/index.html"), "utf8");
const EXTRAS = fs.readFileSync(path.join(ROOT, "apple/shared-web/v129-extras.js"), "utf8");
const THEME_KT = fs.readFileSync(path.join(ROOT, "app/src/main/java/com/ankursingh/postdocfunding/ui/theme/Theme.kt"), "utf8");

test("Font-size policy: 14–32px range, default 16px, no 18px cap, per-device storage", () => {
  assert.doesNotMatch(INDEX, /Math\.min\(\s*18\s*,/, "Must remove the old 18px font-size cap");
  assert.doesNotMatch(INDEX, /Math\.max\(\s*10\s*,/, "Must remove the old 10px font-size floor");
  assert.match(INDEX, /FONT_MIN\s*=\s*14/, "Minimum font size must be 14px");
  assert.match(INDEX, /FONT_MAX\s*=\s*32/, "Maximum font size must be 32px");
  assert.match(INDEX, /FONT_DEFAULT\s*=\s*16/, "Default font size must be 16px");
  assert.match(INDEX, /fellowlift_device_font_px_v1/, "Font size must be persisted per device");
  assert.match(EXTRAS, /min="14"\s*max="32"/, "Settings must provide a live 14–32px font slider");
  assert.match(EXTRAS, /id="stFontPreview"/, "Settings must include a live font-size preview");
});

test("Design system tokens: unified color, spacing, radius, type scale, rem units & WCAG contrast", () => {
  assert.match(INDEX, /--sp-1:/, "Missing spacing design tokens");
  assert.match(INDEX, /--r-md:/, "Missing radius design tokens");
  assert.match(INDEX, /--tap-min:\s*44px/, "Missing 44px minimum tap target token");
  assert.match(INDEX, /--tx3:\s*#98A6C2/i, "Dark muted text must be raised for better contrast");
  assert.match(INDEX, /--tx3:\s*#52607A/i, "Light muted text must be darkened for better contrast");
  assert.match(INDEX, /font-size:\s*1rem/, "Body typography should scale with rem units");
});

test("Accessibility: reduced motion, focus-visible, aria-labels, dialog roles & Escape close", () => {
  assert.match(INDEX, /prefers-reduced-motion:\s*reduce/, "Must respect prefers-reduced-motion");
  assert.match(INDEX, /:focus-visible/, "Must provide visible keyboard focus indicators");
  assert.match(INDEX, /aria-label=/, "Interactive icon buttons must have aria-labels");
  assert.match(INDEX, /role="dialog"/, "Modals must expose dialog role for screen readers");
  assert.match(INDEX, /e\.key\s*===\s*"Escape"/, "Escape key must close open modals");
});

test("Responsive layout & rotation preservation: no phone horizontal overflow + state restore", () => {
  assert.match(INDEX, /overflow-x:\s*hidden/, "App shell must prevent horizontal overflow");
  assert.match(INDEX, /saveUiSnapshot|captureUiState/, "Must capture scroll and unsaved input before re-render/rotation");
  assert.match(INDEX, /restoreUiSnapshot|restoreUiState/, "Must restore scroll and unsaved input after re-render/rotation");
  assert.match(INDEX, /orientationchange/, "Must handle device rotation cleanly");
});

test("Android Theme: supports 14–32px equivalent fontScale (0.875f..2.0f)", () => {
  assert.doesNotMatch(THEME_KT, /coerceIn\(0\.8f,\s*1\.45f\)/, "Must lift old 1.45f fontScale cap");
  assert.match(THEME_KT, /coerceIn\(0\.875f,\s*2\.0f\)/, "Android fontScale must allow up to 2.0f (32sp equiv)");
});
