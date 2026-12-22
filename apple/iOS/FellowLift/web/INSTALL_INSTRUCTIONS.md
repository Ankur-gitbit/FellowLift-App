# FellowLift — Installation Instructions (`v1.33.0 / draft-33`)

**made by- Ankur Singh**  
**Repository:** https://github.com/Ankur-gitbit/FellowLift-App  
**Releases:** https://github.com/Ankur-gitbit/FellowLift-App/releases/latest

> Note: While the GitHub repository is **private**, sign in as `Ankur-gitbit` to download release packages. All release downloads ship in a **brand-new, clean state** (no pre-populated personal data).

---

## 1. Android (Phone, Tablet & Foldable — Android 8.0+)
1. Download **`FellowLift-v1.33.0-Android.apk`**.
2. Tap the downloaded `.apk` file on your Android device.
3. If prompted, allow **Install unknown apps** for your browser / Files app.
4. Tap **Install** → **Open**.
5. *(Optional)* Enable Biometric / PIN Lock inside **Settings → Biometric Login & Multi-User Security**.

---

## 2. iPhone & iPad (iOS / iPadOS)
See **`README_IOS.md`** (included inside this package and on GitHub) for full step-by-step instructions across all 3 methods:
1. **`.ipa` Sideload** — **`FellowLift-v1.33.0-iOS-unsigned.ipa`** via **Sideloadly**, **AltStore**, or **SideStore** (free Apple ID works!).
2. **Native Xcode Build** — **`FellowLift-v1.33.0-iOS-XcodeProject.zip`** on macOS with Xcode 15+.
3. **Zero-Install Safari Web App (PWA)** — Open your hosted `Web-PWA` URL in Safari → **Share (`↑`) → Add to Home Screen**.

---

## 3. MacBook / Mac (Apple Silicon `arm64`, macOS 13+)
1. Download **`FellowLift-v1.33.0-macOS-arm64.dmg`** and double-click to mount.
2. Drag **FellowLift** into your **Applications** folder.
3. Because this build is ad-hoc signed (without a paid Apple Developer ID certificate), macOS Gatekeeper may show *"Apple could not verify FellowLift.app"*:
   - **Option A (GUI):** Right-click **`FellowLift.app`** in Applications → click **Open** → click **Open** again (or go to **System Settings → Privacy & Security → Open Anyway**).
   - **Option B (Terminal):** Run:
     ```bash
     xattr -dr com.apple.quarantine /Applications/FellowLift.app
     ```
4. Launch **FellowLift** from Applications / Spotlight. Native `⌘R`, `⌘+`, `⌘-`, `⌘Q` shortcuts and Finder save dialogs work offline.

---

## 4. Windows & Linux (Desktop Offline PWA)
1. Download and unzip **`FellowLift-v1.33.0-Web-PWA.zip`** (or **`FellowLift-v1.33.0-PWA-Win-Mac-Linux-iOS.zip`**).
2. Launch locally:
   - **Windows:** Double-click **`start-pwa.bat`**.
   - **macOS:** Double-click **`start-pwa.command`**.
   - **Linux:** Run `chmod +x start-pwa.sh && ./start-pwa.sh`.
   - *(Or open `index.html` directly in Chrome / Edge / Brave / Firefox.)*
3. When opened on `http://localhost:8080/`, click the **`⬇ Install`** button in FellowLift's top bar (or the browser address bar install icon) to install it as a standalone offline desktop window!

---

## 5. Any Web Browser (Cloud / HTTPS Hosting)
1. Drag-and-drop **`FellowLift-v1.33.0-Web-PWA.zip`** (or the unzipped folder) onto **Netlify Drop**, **Cloudflare Pages**, or **Vercel**.
2. Open the generated HTTPS link in **Chrome, Edge, Safari, Brave, Firefox, or Arc**.
3. The Service Worker caches the app for instant repeat loading (~0 ms) and offline access.

---

## Updates & Feedback
- **Auto-Update Check:** Open **`⚙ Settings → Automatic GitHub Updates`** to check `Ankur-gitbit/FellowLift-App` for newer releases (add an optional read-only GitHub token while the repo is private).
- **Suggestions & Bug Reports:** Open **Floating Left `☰ Menu → Suggestion / Feedback (GitHub)`** (also inside **Help** & **Settings**) to send timestamped feedback directly to GitHub Issues.

---
**FellowLift v1.33.0 (draft-33) • made by- Ankur Singh**
