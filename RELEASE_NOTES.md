# FellowLift — Release Notes (`v1.35.0 (draft-35)`)

**made by- Ankur Singh**  
**Owner:** `Ankur-gitbit` (Private Repository)  
**Version / Draft:** `v1.35.0 (draft-35)` • `versionCode 35` • **Date:** `2026-12-23`

---

## Download Links (`v1.35.0`)

| Platform | Download | Status |
|---|---|---|
| **Android APK** (API 26+) | [FellowLift-v1.35.0-Android.apk](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.35.0/FellowLift-v1.35.0-Android.apk) | ✅ Compiled & Verified on Emulator |
| **Android AAB** (Play Bundle, debug-signed) | [FellowLift-v1.35.0-Android.aab](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.35.0/FellowLift-v1.35.0-Android.aab) | ✅ Built (Play release keystore needed for store upload) |
| **iPhone / iPad** (Direct Sideload) | [FellowLift-v1.35.0-iOS-unsigned.ipa](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.35.0/FellowLift-v1.35.0-iOS-unsigned.ipa) | ✅ Auto-built by GitHub Actions Xcode runner |
| **iPhone / iPad** (Xcode Source) | [FellowLift-v1.35.0-iOS-XcodeProject.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.35.0/FellowLift-v1.35.0-iOS-XcodeProject.zip) | ✅ Ready for Xcode 15+ |
| **MacBook** (`arm64`, macOS 13+) | [FellowLift-v1.35.0-macOS-arm64.dmg](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.35.0/FellowLift-v1.35.0-macOS-arm64.dmg) | ✅ Ad-hoc signed & verified (notarization requires Apple Developer ID) |
| **Any Web Browser** (Root-Ready PWA) | [FellowLift-v1.35.0-Web-PWA.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.35.0/FellowLift-v1.35.0-Web-PWA.zip) | ✅ Packaged |
| **iPhone & MacBook** (PWA) | [FellowLift-v1.35.0-iPhone-MacBook-PWA.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.35.0/FellowLift-v1.35.0-iPhone-MacBook-PWA.zip) | ✅ Packaged |
| **Windows / Linux / Cross-Platform** | [FellowLift-v1.35.0-PWA-Win-Mac-Linux-iOS.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.35.0/FellowLift-v1.35.0-PWA-Win-Mac-Linux-iOS.zip) | ✅ Offline PWA (`desktop-tauri/README.md` for future native EXE/AppImage) |

---

## What's New in `v1.35.0 (draft-35)`
- **Phase 1 — Foundation, UI & Accessibility:** Unified design tokens & higher WCAG contrast, **`14–32px` (default `16px`) `rem`-based text scaling** with live preview slider & per-device memory, **zero `390×844` horizontal overflow**, crisp `768px` tablet nav, Android hub truncation fix (`Funding` | `Jobs (597)` | `Co-Live` | `Events`), rotation/re-render scroll & input preservation, `Escape` modal close, `prefers-reduced-motion`, and `≥44px` touch targets.
- **Phase 2 — Verified Locations Map:** Replaced fake 6-polygon SVG continents with **Leaflet + Esri Dark/Light Gray Canvas, World Imagery & World Topo** (full attribution, zero API-key watermark, offline graticule fallback), geocode-once cache with `precision`, clustering, and **zero guessed coordinates or random jitter** (unmapped items listed honestly).
- **Phase 3 — OAuth 2.0 PKCE, Guideline 4.8 & Security Hardening:** Basic-profile-only Google OAuth PKCE module (`openid email profile` — zero Gmail scope), native **Sign in with Apple** bridge (`ContentView.swift`), tombstone offline-first sync & conflict detection, secret stripping from backups, **removed** private unrestricted file-access flags in `apple/macOS/main.swift`, tightened **ATS (`NSAllowsArbitraryLoads = false`)**, sanitized `fellowliftSave` filenames, and added **CSP** meta header.
- **Phase 4 — Academic Job Feeds:** Server-side aggregator (`backend/conference-worker/src/job-feeds.js`) & source table (`JOB_FEEDS.md`) covering `jobs.ac.uk` RSS, `USAJOBS API` (server-side key only), `EURAXESS`, and India portals (`IISc`, `ANRF/SERB`, `IndiaBioscience`, `NCBS`).
- **Phase 5 — Planning Board & Vault (`Menu → Planning Board & Vault`):** Kanban Status Board, local-only Document Vault, Saved Searches, Eligibility Filters, and **SHA-256 v2 secret-stripped Backup/Restore**.
- **Phase 6 — Tests & Verification:** **`31/31` automated tests passing**, live screenshots verified across phone/landscape/tablet/desktop/map/Android.

---
**FellowLift v1.35.0 (draft-35) • made by- Ankur Singh**
