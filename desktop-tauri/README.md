# Desktop Packaging (Windows `.exe` / Linux `.AppImage`/`.deb` / macOS)

FellowLift ships as an offline-ready Web/PWA (`apple/shared-web/`) on Windows & Linux today, plus a native Swift `AppKit`/`WebKit` macOS `.dmg`.

For native **Windows `.exe` (NSIS/MSI)** and **Linux `.AppImage`/`.deb`** wrappers built from the exact same `apple/shared-web/` single source of truth, initialize Tauri once:

```bash
npm create tauri-app@latest -- --template vanilla
# Point frontendDist to ../apple/shared-web
npx tauri build
```

> **Signing required for distribution warnings:**
> - **Windows:** EV / OV Authenticode certificate (otherwise Microsoft SmartScreen shows *Unknown publisher*).
> - **macOS:** Apple Developer ID Application cert + `notarytool` notarization (otherwise Gatekeeper shows *Apple could not verify*).
> - **iOS:** Apple Developer Program account ($99/yr) + Provisioning Profile + **Sign in with Apple** capability (Guideline 4.8).
> - **Android Play Store:** Upload keystore (`*.jks`) configured via GitHub Actions secrets for signed release `.aab`.
