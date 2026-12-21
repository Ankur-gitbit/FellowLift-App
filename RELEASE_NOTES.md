# FellowLift — Release Notes (`v1.32.0 (draft-32)`)

**Owner:** `Ankur-gitbit` (Private Repository)  
**Version / Draft:** `v1.32.0 (draft-32)` • `versionCode 32` • **Date:** `2026-12-22`

---

## Download Links (`v1.32.0`)

Published to your private GitHub repository (`https://github.com/Ankur-gitbit/FellowLift-App`). Sign in as `Ankur-gitbit` while the repo is private:

| Platform | Download / Launch | Format | Status |
|---|---|---|---|
| **Android** (Phone / Tablet / Foldable, API 26+) | [FellowLift-v1.32.0-Android.apk](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.32.0/FellowLift-v1.32.0-Android.apk) | Native Kotlin + Compose APK | ✅ Compiled & Verified (clean brand-new state) |
| **MacBook** (Apple Silicon `arm64`, macOS 13+) | [FellowLift-v1.32.0-macOS-arm64.dmg](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.32.0/FellowLift-v1.32.0-macOS-arm64.dmg) | Native Swift `.app` + `.dmg` | ✅ Compiled, Ad-Hoc Signed & Verified |
| **iPhone / iPad** (Native Source) | [FellowLift-v1.32.0-iOS-XcodeProject.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.32.0/FellowLift-v1.32.0-iOS-XcodeProject.zip) | SwiftUI Xcode Project | ✅ Ready for Xcode 15+ |
| **iPhone & MacBook** (Zero-Xcode Offline App) | [FellowLift-v1.32.0-iPhone-MacBook-PWA.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.32.0/FellowLift-v1.32.0-iPhone-MacBook-PWA.zip) | Full-Parity Offline PWA | ✅ Packaged (clean brand-new state) |
| **Windows / Linux / Cross-Platform** | [FellowLift-v1.32.0-PWA-Win-Mac-Linux-iOS.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.32.0/FellowLift-v1.32.0-PWA-Win-Mac-Linux-iOS.zip) | Installable Offline PWA + `START_APP.md` | ✅ Packaged (clean brand-new state) |

---

## What's New in `v1.32.0 (draft-32)`
- **Timestamped Suggestion & Feedback Section (ALL Platforms):**
  - Available in **3 places:** **Floating Left `☰ Menu`** (`Suggestion / Feedback (GitHub)`), **Help & Glossary Modal** (`💬 Send Suggestion / Feedback to GitHub`), and **Settings** (`💬 Help: Send Suggestion / Feedback to GitHub`).
  - Categories: `Suggestion`, `Feature Request`, `Bug Report`, `Data Issue`, `General`.
  - Automatically attaches **exact IST + UTC timestamps**, **`AppVersion`**, and **device/OS metadata**.
  - Routes straight to **GitHub Issues** (`Ankur-gitbit/FellowLift-App`) via direct API `POST /repos/{repo}/issues` when a GitHub token is saved in Settings — or opens a **pre-filled GitHub New Issue URL** in the browser otherwise!
  - Persists full **Submitted History** locally on device with timestamps and clickable Issue links.
- **Retains all `v1.31.0` features:** Soft pastel dark/light theme, `Allow Same Lab / PI` switch, sheet-fetched position lab/institute/Scholar links, drag-and-drop uploads, Excel/Google Sheet quick import in `＋ Add`, month-axis Gantt timeline, pencil `Applied` toggle, and Settings GitHub Auto-Update.
