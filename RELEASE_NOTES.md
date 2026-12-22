# FellowLift — Release Notes (`v1.34.0 (draft-34)`)

**made by- Ankur Singh**  
**Owner:** `Ankur-gitbit` (Private Repository)  
**Version / Draft:** `v1.34.0 (draft-34)` • `versionCode 34` • **Date:** `2026-12-22`

---

## Download Links (`v1.34.0`)

Published to your private GitHub repository (`https://github.com/Ankur-gitbit/FellowLift-App`). Sign in as `Ankur-gitbit` while the repo is private:

| Platform | Download / Launch | Format | Status |
|---|---|---|---|
| **Android** (Phone / Tablet / Foldable, API 26+) | [FellowLift-v1.34.0-Android.apk](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.34.0/FellowLift-v1.34.0-Android.apk) | Native Kotlin + Compose APK | ✅ Compiled & Verified |
| **iPhone / iPad** (Direct Sideload) | [FellowLift-v1.34.0-iOS-unsigned.ipa](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.34.0/FellowLift-v1.34.0-iOS-unsigned.ipa) | Xcode-compiled `iphoneos` `.ipa` | ✅ Auto-built by GitHub Actions Xcode runner |
| **iPhone / iPad** (Native Source) | [FellowLift-v1.34.0-iOS-XcodeProject.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.34.0/FellowLift-v1.34.0-iOS-XcodeProject.zip) | SwiftUI Xcode Project + `README_IOS.md` | ✅ Ready for Xcode 15+ |
| **MacBook** (Apple Silicon `arm64`, macOS 13+) | [FellowLift-v1.34.0-macOS-arm64.dmg](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.34.0/FellowLift-v1.34.0-macOS-arm64.dmg) | Native Swift `.app` + `.dmg` | ✅ Compiled, Ad-Hoc Signed & Verified |
| **Any Web Browser** (Root-Ready PWA) | [FellowLift-v1.34.0-Web-PWA.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.34.0/FellowLift-v1.34.0-Web-PWA.zip) | Instant-Load Offline PWA + Launchers | ✅ Packaged |
| **iPhone & MacBook** (PWA) | [FellowLift-v1.34.0-iPhone-MacBook-PWA.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.34.0/FellowLift-v1.34.0-iPhone-MacBook-PWA.zip) | Offline Apple-HIG PWA + `README_IOS.md` | ✅ Packaged |
| **Windows / Linux / Cross-Platform** | [FellowLift-v1.34.0-PWA-Win-Mac-Linux-iOS.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.34.0/FellowLift-v1.34.0-PWA-Win-Mac-Linux-iOS.zip) | Offline PWA + `INSTALL_INSTRUCTIONS.md` | ✅ Packaged |

---

## Quick Installation Summary
- **Android:** Tap `.apk` → enable *Install unknown apps* if prompted → Install & Open.
- **iPhone / iPad (see `README_IOS.md`):**
  1. Sideload `FellowLift-v1.34.0-iOS-unsigned.ipa` with **Sideloadly** (Mac/Win), **AltStore**, or **SideStore** → Trust developer in **Settings → General → VPN & Device Management** → enable **Developer Mode** (iOS 16+).
  2. Or open `FellowLift.xcodeproj` in Xcode 15+ and press **Run (`⌘R`)**.
  3. Or host `Web-PWA` over HTTPS → Safari → **Share (`↑`) → Add to Home Screen**.
- **MacBook (`arm64`):** Open `.dmg` → drag **FellowLift** to **Applications** → right-click **Open** (or `xattr -dr com.apple.quarantine /Applications/FellowLift.app`).
- **Windows / Linux:** Unzip `Web-PWA.zip` → double-click `start-pwa.bat` (Windows), `start-pwa.command` (macOS), or run `./start-pwa.sh` (Linux) → click **`⬇ Install`**.

---

## What's New in `v1.34.0 (draft-34)`
- **NEW: Full "Conferences & Seminars" Hub (Phases 1–5) on Android, iOS, macOS & Web/PWA!**
  - **Phase 1 — Research Profile:** Multi-source inputs (CV PDF/DOCX, documents, public URLs, ORCID iD, pasted text, manual entry) across Biology, CS/AI, Humanities, Physical & Social Sciences. Per-item source provenance, edit & confirm gate, prompt-injection sanitization & warnings, honest login-wall/unreadable URL handling, explicit external AI model consent (default OFF), and individual/source/full deletion.
  - **Phase 2 — Live Discovery & Minimal Backend:** Zero-key live discovery (**Conferencely Public API**, **OpenAlex Conference Series**, **EMBL Conferences RSS**, optional **CERN Indico Seminars**), configurable per-discipline source toggles, annual-edition grouping (`seriesKey`/`editionYear`), deadline-change flags, and optional **Cloudflare Worker backend** (`backend/conference-worker/`). Every missing value displays **`"Not found"`** — zero invented dates, fees, or deadlines.
  - **Phase 3 — Credibility Evidence Engine:** Shows real evidence (named society organiser, official domain, indexed works/editions, ISSN) and warning signs (guaranteed/rapid acceptance, broad scope, unverifiable committee, lookalike flagship names). Levels: **`Verified`**, **`Unverified`**, **`Caution`** — `Unverified` & `Caution` never appear in `Recommended`.
  - **Phase 4 — Relevance Matching & Feedback:** Kept strictly separate from Credibility! Ranks by topic (with ontology expansion), methods, projects/publications, career stage, and feasibility (lead time, visa lead time, cost transparency). Cites exact profile items for every match; supports **Save**, **Dismiss**, and **1–5★ Rating**.
  - **Phase 5 — Planning, Travel Grants, `.ics` & Reminders:** Backward-counted milestone checklist inside **Saved**, one-tap **Track Travel Grant** link into the Funding tracker, **RFC 5545 `.ics` export** with explicit time zone notices, and per-event Android deadline reminders (`AlarmManager` + `NotificationCompat`).
  - **5 Views & 8 Filters:** `Recommended`, `All`, `Saved`, `Calendar`, `Profile`; filters for type, field, dates, mode, location, cost, grant available, and credibility; handles loading, empty, error, offline, and stale-data (`>24h`) states.
- **Retains all `v1.33.0` features:** `INSTALL_INSTRUCTIONS.md` & `README_IOS.md` inside every package, `made by- Ankur Singh` creator credit, universal offline PWA, timestamped Suggestion & Feedback routed to GitHub Issues, Soft Pastel UI, Friends & Couples matcher, 40-lab contacts, Drag-and-Drop Importer, Month-Axis Gantt, Pencil `Applied` toggle, and Settings GitHub Auto-Update.

---
**FellowLift v1.34.0 (draft-34) • made by- Ankur Singh**
