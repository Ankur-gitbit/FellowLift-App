# FellowLift v1.31.0 (draft-31) — Running on Windows, macOS, Linux, iPhone & Android

## 1. Android (Phone / Tablet / Foldable — Native App)
- Download **`FellowLift-v1.31.0-Android.apk`** from GitHub Releases and install on Android 8.0+.
- Includes native Biometrics (`BiometricPrompt` + `AndroidKeyStore`), `JobScheduler` daily auto-sync, `.xlsx`/CSV/PDF/Image importer, custom languages + RTL, **Lab Contacts (`email` + Copy, Institute Site, Scholar, PubMed, ORCID, OpenAlex, LinkedIn, X)**, **Friends & Couples Hub**, and **Settings → Automatic GitHub Updates**!

## 2. MacBook (Native Apple Silicon `.dmg`)
- Download **`FellowLift-v1.31.0-macOS-arm64.dmg`**, open it, and drag **FellowLift** to **Applications**.
- On first launch (ad-hoc signed): right-click **FellowLift.app → Open**, or run `xattr -dr com.apple.quarantine /Applications/FellowLift.app`.

## 3. iPhone & iPad (Native Xcode Project or Zero-Xcode PWA)
- **Xcode:** Unzip **`FellowLift-v1.31.0-iOS-XcodeProject.zip`**, open `FellowLift.xcodeproj` in Xcode 15+, choose your signing team, and click **Run (`⌘R`)**.
- **Zero-Xcode PWA:** Host **`FellowLift-v1.31.0-iPhone-MacBook-PWA.zip`** over HTTPS → Safari → **Share (`↑`) → Add to Home Screen**.

## 4. Windows & Linux (Installable Offline Desktop App — PWA)
1. Unzip **`FellowLift-v1.31.0-PWA-Win-Mac-Linux-iOS.zip`**.
2. Start a local server inside the folder:
   - **Windows / macOS / Linux (Python 3):** `python3 -m http.server 8080`
   - Or open `index.html` directly in **Edge / Chrome / Brave / Firefox**!
3. Click the **Install FellowLift** icon in the browser address bar to run as a standalone offline desktop window!
4. Includes **all `v1.31.0` features**: expandable cards, **Friends & Couples**, **40 Lab contacts & Scholar/PubMed/ORCID/OpenAlex/LinkedIn/X**, **Fellowship Lab Recommendations**, **Interactive Network Map**, **Clustered Multi-Layer Map**, **Sheet/Library Importer (`.xlsx`/`.csv`/`.tsv`/`.json`/Google Sheets)**, **Live Check Sync & Source Manager**, **Two-Way Storage Sync Vault**, **Editable Cover Letter Preview**, and **Settings → Automatic GitHub Updates**!
