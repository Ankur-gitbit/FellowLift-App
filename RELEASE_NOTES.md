# FellowLift — Release Notes (`v1.30.0 (draft-30)`)

**Owner:** `Ankur-gitbit` (Private Repository)  
**Version / Draft:** `v1.30.0 (draft-30)` • `versionCode 30` • **Date:** `2026-12-22`

---

## Download Links (`v1.30.0`)

Published to your private GitHub repository (`https://github.com/Ankur-gitbit/FellowLift-App`). Sign in as `Ankur-gitbit` to download while the repo is private:

| Platform | Download / Launch | Format | Status |
|---|---|---|---|
| **Android** (Phone / Tablet / Foldable, API 26+) | [FellowLift-v1.30.0-Android.apk](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.30.0/FellowLift-v1.30.0-Android.apk) | Native Kotlin + Compose APK | ✅ Compiled & Verified (clean brand-new state) |
| **MacBook** (Apple Silicon `arm64`, macOS 13+) | [FellowLift-v1.30.0-macOS-arm64.dmg](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.30.0/FellowLift-v1.30.0-macOS-arm64.dmg) | Native Swift `.app` + `.dmg` | ✅ Compiled, Ad-Hoc Signed & Verified |
| **iPhone / iPad** (Native Source) | [FellowLift-v1.30.0-iOS-XcodeProject.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.30.0/FellowLift-v1.30.0-iOS-XcodeProject.zip) | SwiftUI Xcode Project | ✅ Ready for Xcode 15+ |
| **iPhone & MacBook** (Zero-Xcode Offline App) | [FellowLift-v1.30.0-iPhone-MacBook-PWA.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.30.0/FellowLift-v1.30.0-iPhone-MacBook-PWA.zip) | Full-Parity Offline Apple-HIG PWA | ✅ Packaged (clean brand-new state) |
| **Windows / Linux / Cross-Platform** | [FellowLift-v1.30.0-PWA-Win-Mac-Linux-iOS.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.30.0/FellowLift-v1.30.0-PWA-Win-Mac-Linux-iOS.zip) | Installable Offline PWA + `START_APP.md` | ✅ Packaged (clean brand-new state) |

> **Clean First-Launch Guarantee:** Every `v1.30.0` download ships in a **brand-new, un-used state** with zero pre-populated personal data.

---

## What's New in `v1.30.0 (draft-30)` — Full Cross-Platform Parity Polish
- **Complete Lab Contacts & Discovery Links (Android + iPhone + MacBook + Windows/Linux):** Every one of the **40 curated labs** now displays **accession email (`mailto:` + 1-tap `Copy`)**, **Lab Website**, **Institute Website**, **Location / GPS (`Google Maps` + `Apple Maps`)**, plus **Google Scholar**, **PubMed**, **ORCID**, **OpenAlex**, **LinkedIn**, and **X / Twitter** discovery links!
- **Settings → Automatic GitHub Updates (Android + iPhone + MacBook + Windows/Linux):** Added zero-dependency GitHub Releases checker (`GithubUpdater.kt` + `v129-extras.js`) with **Auto-check on launch**, **interval selector** (`On Launch`, `Daily`, `Weekly`, `Manual`), **semver comparison**, release notes preview, direct asset download links, and optional locally stored **read-only GitHub token** for private repo checks.
- **Generic "Friends & Couples" Hub (All Platforms):** Replaced `"Married"` / `"spouse"` terminology across Android and Apple/Web editions with **`Friends & Couples`** / **`Co-Live`** / **`Person A / Person B`** and partner/co-relocation visa wording.
- **iPhone / MacBook / Windows / Linux Feature Parity:** Ported **expandable info cards everywhere** (Global Urgent Radar, Fellowships, Positions A–R details + inline status/notes, Friends & Couples pairs, 40 Labs, Gantt, Datasheet rows), **Fellowship Lab Recommendations**, **Interactive Research Network Map** (pan/zoom/search/density), **Sheet & Library Importer** (`.xlsx`, `.csv`, `.tsv`, `.json`, paste, Google Sheet CSV URL), **Live Check Sync & Source Manager** (add/toggle/remove sources), and **Two-Way Storage Sync Vault** (push, pull, smart 2-way merge).
- **Previous Highlights Retained (`v1.26.0`–`v1.27.0`):** Instant editable **Cover Letter Preview Dialog**, **Floating Left Quick Menu**, **Horizontal Scroll Wheel bars**, **Date-Time backup filenames**, **Weekly CSV & Daily 12 AM IST Color-Coded Excel (`.xlsx`)**, and **Biometric + PBKDF2 Multi-User Security** on Android.
