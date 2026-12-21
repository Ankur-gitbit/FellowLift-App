# FellowLift v1.22.0 (draft-22) — MacBook & iPhone Edition

Dedicated Apple builds for **macOS (Apple Silicon)** and **iOS (iPhone & iPad)** sharing the full offline dataset (69 Fellowships, 19 Countries, 7 Career Tracks, Compare 2–10 with tickboxes & horizontal scroll, Live Check FX refresh, Reshufflable Datasheet, and real color-coded `.xlsx` + CSV exports).

## 1. MacBook (Native Apple Silicon `.dmg` — Ready Now!)
- **Download:** `FellowLift-v1.22.0-macOS-arm64.dmg`
- **Install:** Open the `.dmg` and drag **FellowLift** into **Applications**.
- **First launch (ad-hoc signed):** Right-click `FellowLift.app` → **Open** (or run `xattr -dr com.apple.quarantine /Applications/FellowLift.app`).
- **Native features:** Midnight Navy + Imperial Gold `.icns` icon, native macOS Menu Bar (`⌘R`, `⌘+`, `⌘-`, `⌘Q`), native Finder `NSSavePanel` for `.xlsx` / `.csv` exports, works 100% offline.

## 2. iPhone & iPad (Two Ready Options)
### Option A — Native SwiftUI Xcode Project (`FellowLift-v1.22.0-iOS-XcodeProject.zip`)
- Unzip and open `FellowLift.xcodeproj` in **Xcode 15+**.
- Select your Apple ID / Team under **Signing & Capabilities**.
- Plug in your iPhone (or choose iOS Simulator) and click **Run (`⌘R`)**.
- Includes native `UIActivityViewController` Share Sheet for `.xlsx` / `.csv` exports, Dynamic Island/notch safe-area insets, and universal `1024×1024` `AppIcon`.

### Option B — Zero-Xcode Installable iPhone PWA (`FellowLift-v1.22.0-iPhone-MacBook-PWA.zip`)
- Host the unzipped `shared-web/` folder over HTTPS (e.g., Cloudflare Pages / Netlify / GitHub Pages).
- Open in **Safari on iPhone/iPad** → tap **Share (`↑`) → Add to Home Screen**.
- Launches full-screen with the Imperial Gold icon and offline Service Worker caching.
