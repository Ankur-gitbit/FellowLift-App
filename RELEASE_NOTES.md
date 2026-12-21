# FellowLift — Release Notes (`v1.31.0 (draft-31)`)

**Owner:** `Ankur-gitbit` (Private Repository)  
**Version / Draft:** `v1.31.0 (draft-31)` • `versionCode 31` • **Date:** `2026-12-22`

---

## Download Links (`v1.31.0`)

Published to your private GitHub repository (`https://github.com/Ankur-gitbit/FellowLift-App`). Sign in as `Ankur-gitbit` while the repo is private:

| Platform | Download / Launch | Format | Status |
|---|---|---|---|
| **Android** (Phone / Tablet / Foldable, API 26+) | [FellowLift-v1.31.0-Android.apk](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.31.0/FellowLift-v1.31.0-Android.apk) | Native Kotlin + Compose APK | ✅ Compiled & Verified (clean brand-new state) |
| **MacBook** (Apple Silicon `arm64`, macOS 13+) | [FellowLift-v1.31.0-macOS-arm64.dmg](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.31.0/FellowLift-v1.31.0-macOS-arm64.dmg) | Native Swift `.app` + `.dmg` | ✅ Compiled, Ad-Hoc Signed & Verified |
| **iPhone / iPad** (Native Source) | [FellowLift-v1.31.0-iOS-XcodeProject.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.31.0/FellowLift-v1.31.0-iOS-XcodeProject.zip) | SwiftUI Xcode Project | ✅ Ready for Xcode 15+ |
| **iPhone & MacBook** (Zero-Xcode Offline App) | [FellowLift-v1.31.0-iPhone-MacBook-PWA.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.31.0/FellowLift-v1.31.0-iPhone-MacBook-PWA.zip) | Full-Parity Offline PWA | ✅ Packaged (clean brand-new state) |
| **Windows / Linux / Cross-Platform** | [FellowLift-v1.31.0-PWA-Win-Mac-Linux-iOS.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.31.0/FellowLift-v1.31.0-PWA-Win-Mac-Linux-iOS.zip) | Installable Offline PWA + `START_APP.md` | ✅ Packaged (clean brand-new state) |

> **Clean First-Launch Guarantee:** Every `v1.31.0` download ships in a **brand-new, un-used state** with zero pre-populated personal data.

---

## What's New in `v1.31.0 (draft-31)`
- **Friends & Couples — "Allow Same Lab / PI" Switch:** Toggle whether Person A & Person B can share the same lab/PI (`ON`) or must be matched strictly to different labs/PIs (`OFF`) on both Android and Apple/Web/Windows!
- **MacBook / Web Positions — Full Lab, Website & Institute Links on Sheet-Fetched Roles:** `xlsx-reader.js` extracts `Lab Website`, `Institute Website`, and `Email` columns when present, AND `positionLinksFor(...)` matches imported roles against the curated 40-lab directory (or builds smart search links) so every position card shows **Copy Email**, **Lab Site**, **Institute**, **Maps**, **Scholar**, **PubMed**, **ORCID**, **LinkedIn**, and **X**!
- **Drag-and-Drop Source & Sheet Upload:** Drag `.xlsx`, `.csv`, `.tsv`, or `.json` files anywhere onto the **MacBook / Windows / Linux** app window — or directly inside the **Import Modal** and **Live Check → Manage Sources**!
- **Direct Excel / Google Sheet Import inside Positions `＋ Add` Modal:** One-tap **`📄 Offline Excel / CSV`** and **`🔗 Google Sheet URL`** buttons right inside the **Add Position** dialog on both Android and Apple/Web/Windows.
- **Soft Pastel Design Language:** Refreshed both **Dark Slate Pastel** and **Airy Porcelain Pastel Light** themes across Android (`Theme.kt`) and Web/Mac/iPhone/Windows (`index.html`).
- **Fixed Funding Gantt Timeline:** Shows real **month header axis** aligned to exact day offsets, vertical month gridlines, **`TODAY` marker line**, exact **`YYYY-MM-DD`** deadline date, and **`Nd left`** badges!
- **Pencil Icon Applied / Not-Yet Toggle on Every Position Card:** Greyed outline when not applied yet (`Discovered`/`Shortlisted`/`Preparing`); **solid pastel mint pill** when **Applied** (`Applied`/`Interview`/`Offer`) — toggles in 1 tap on both Android and Apple/Web/Windows!
