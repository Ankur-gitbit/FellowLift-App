# FellowLift — iOS Installation Guide (iPhone & iPad)

**made by- Ankur Singh**  
**Version:** `FellowLift v1.33.0 (draft-33)`  
**Releases:** https://github.com/Ankur-gitbit/FellowLift-App/releases/latest

> **Why is there no `.ios` file?** Apple iOS does not use a `.ios` extension. Installable iPhone/iPad apps use **`.ipa`** (compiled by Xcode), or run as an installable **Safari Web App (PWA)**.

---

## Method 1 — Install `FellowLift-v1.33.0-iOS-unsigned.ipa` (Recommended, No Xcode Needed)
Uses a free Apple ID to sign and install directly on your iPhone or iPad.

### Option 1A: Sideloadly (Windows or Mac)
1. Download **`FellowLift-v1.33.0-iOS-unsigned.ipa`** from GitHub Releases.
2. Install **Sideloadly** on your Mac or Windows PC (https://sideloadly.io).
3. Connect your iPhone/iPad via USB (tap **Trust This Computer**).
4. Drag **`FellowLift-v1.33.0-iOS-unsigned.ipa`** into Sideloadly.
5. Enter your **Apple ID** email and click **Start** (enter password / 2FA code if prompted).
6. Once installed on your iPhone/iPad:
   - Go to **Settings → General → VPN & Device Management** → tap your Apple ID → **Trust**.
   - On iOS 16+, also enable **Settings → Privacy & Security → Developer Mode → ON** (reboot once when prompted).
7. Open **FellowLift** from your Home Screen!

### Option 1B: AltStore / SideStore
1. Ensure **AltStore** or **SideStore** is installed on your iPhone/iPad.
2. Save **`FellowLift-v1.33.0-iOS-unsigned.ipa`** to the **Files** app.
3. Open **AltStore / SideStore → My Apps → `+`** → select the `.ipa`.
4. Trust the profile & launch. *(Free Apple IDs require refreshing every 7 days; AltStore/SideStore auto-refresh on Wi-Fi.)*

---

## Method 2 — Build from Xcode Project (Mac with Xcode 15+)
1. Download and unzip **`FellowLift-v1.33.0-iOS-XcodeProject.zip`**.
2. Open **`iOS/FellowLift.xcodeproj`** in **Xcode 15+**.
3. Click the **FellowLift** project → **Signing & Capabilities** → select your **Apple ID / Team** (if bundle ID is taken, change `com.ankursingh.fellowlift.ios` to your own reverse-domain string).
4. Connect your iPhone/iPad (or select an **iOS Simulator**).
5. Click **Run (`⌘R`)**!

---

## Method 3 — Zero-Install Safari Web App / PWA (Fastest, Never Expires!)
Works on **any iPhone or iPad** with zero signing or 7-day refresh:
1. Unzip **`FellowLift-v1.33.0-Web-PWA.zip`** and host the folder over HTTPS (e.g., drag-and-drop onto **Netlify Drop** or **Cloudflare Pages**).
2. Open the HTTPS link in **Safari** on your iPhone/iPad.
3. Tap **Share (`↑`) → Add to Home Screen → Add**.
4. Launches full-screen with the FellowLift icon, offline Service Worker caching, and all `v1.33.0` features!

---

## Troubleshooting on iPhone / iPad
- **"Untrusted Developer":** Go to **Settings → General → VPN & Device Management** → tap your Apple ID → **Trust**.
- **"Developer Mode Required":** Go to **Settings → Privacy & Security → Developer Mode** → toggle **ON** and restart.
- **App stops opening after 7 days (free Apple ID sideload):** Re-sign / refresh via Sideloadly, AltStore, or SideStore (or use Method 3 PWA, which never expires).
- **Email PI links (`mailto:`):** Supported natively inside both the `.ipa` (`ContentView.swift`) and Safari PWA.

---
**FellowLift v1.33.0 (draft-33) • made by- Ankur Singh**
