# FellowLift — Running on Windows, macOS, Linux, iPhone & Android

## 1. Android (Recommended — Full Native App)
- Download **`FellowLift-v1.22.0-Android.apk`** from GitHub Releases and install directly on Android 8.0+ (phones, tablets, foldables).
- Includes native Biometrics (`BiometricPrompt` + `AndroidKeyStore`), `JobScheduler` daily auto-sync, `.xlsx`/CSV/PDF/Image importer, custom languages + RTL, and offline downloads.

## 2. Windows, macOS & Linux (Installable Offline Desktop App — PWA)
1. Unzip **`FellowLift-v1.22.0-PWA-Win-Mac-Linux-iOS.zip`**.
2. Open a terminal inside the folder and start a local server (one-liner):
   - **macOS / Linux / Windows (Python 3):** `python3 -m http.server 8080`
   - Or open `index.html` directly in Chrome / Edge / Brave / Firefox for instant offline use!
3. When served on `http://localhost:8080`:
   - **Chrome / Edge (Windows / macOS / Linux):** Click the **Install FellowLift** icon (`⊕` / app icon) in the address bar → launches in its own standalone window with offline caching!
   - **Safari (macOS Sonoma+):** `File → Add to Dock…`

## 3. iPhone & iPad (iOS Installable App — PWA)
1. Host the `web-preview/` folder over HTTPS (e.g., private/internal server or GitHub Pages when ready).
2. Open it in **Safari on iPhone/iPad**.
3. Tap **Share (`↑`) → Add to Home Screen** → runs full-screen with offline caching and dark obsidian icon!

> **Note on Native iOS `.ipa` / Desktop `.exe`/`.dmg`:** The core mobile app is written in native **Kotlin + Jetpack Compose for Android** (`android.*` APIs). Producing a native App Store `.ipa` requires macOS with full Xcode + Apple Developer signing + migrating Android-only APIs (`BiometricPrompt`, `JobScheduler`, `SharedPreferences`, `Intent`) into **Compose Multiplatform / KMP**. Until then, this PWA gives instant, smooth cross-platform access on **Windows, macOS, Linux, and iPhone/iPad**.
