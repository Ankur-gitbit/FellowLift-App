# FellowLift — Academic Fellowship & Grant Tracking (Android + Cross-Platform PWA)

**Current Version / Draft:** `v1.25.0 (draft-25)` • `versionCode 25` • Updated `2026-12-22`  
**Private GitHub Repository:** [`github.com/Ankur-gitbit/FellowLift-App`](https://github.com/Ankur-gitbit/FellowLift-App) • [Releases & Downloads](https://github.com/Ankur-gitbit/FellowLift-App/releases/latest) • [Full Release Notes](./RELEASE_NOTES.md)

A comprehensive **native Kotlin + Jetpack Compose + Material 3 Android application** — plus a **native Apple Silicon macOS `.app`/`.dmg`**, a **SwiftUI iPhone/iPad Xcode project**, and an **installable cross-platform offline PWA** (Windows, Linux, macOS, iOS) — designed to launch in a **brand-new, blank state** ready for any researcher to personalize via CV upload or the setup wizard.

- **Research Domains Covered:** Life sciences, biotechnology, DNA/RNA nanotechnology, mechanobiology, cell & cancer biology, stem cells & tissue regeneration, biophysics, organoids, and advanced microscopy (customizable to any discipline via CV parsing or custom keywords).
- **Countries Curated (19 Tabs = 18 International + India Baseline):** USA, Germany, UK, Switzerland, France, Sweden, Denmark, Netherlands, Singapore, Japan, Spain, Canada, Australia, Belgium, Norway, Italy, Israel, Hong Kong, and India (PPP = `1.00×` anchor).
- **Programs Covered:** **69** reputable funding schemes (**59 Postdoc + 10 flagship PhD**) across national fellowships, global portable fellowships (`EMBO`, `MSCA 2027`, `HFSP`), institutional tracks (`ETHZ`, `EMBL`, `MBI`, `A*STAR`, `Janelia`, `MPG-WIS`), and return/re-entry benchmarks (`India Alliance ECF`, `Ramalingaswami`, `ANRF N-PDF`), plus **40 curated labs** (`assets/labs_directory.json`).

---

## Top-Level 2-Hub Suite

1. **🎓 `Funding & Fellowship Opportunities` Hub**
   - Full Canvas Overview + 19 Country Sub-Sheets + Gantt Timeline + Finance Chart + Multi-user Profiles & CV Parser + 4-Step No-CV Personalization Wizard + Ideal Matching Labs Explorer (40 labs) + Active Social/Scientific Handles Pills & 1-Tap Sync + Open-Access Scanner + Manual Source Importer + Dual-Currency FX Converter & Calculator + Device Storage Backup/Restore + Dark/Light/System Theme, Font Scale (`85%–130%`), 5 UI Languages, and Landscape/Tablet/Foldable adaptive layout.
2. **🧭 `Positions Tracker` Hub (`Sheet1!A2:R` Open-Ended Schema — Strict Single-Track Isolation)**
   - **No Mixing Between Career/Education Levels:** Strictly shows **one** active track at a time — **`Postdoc`**, **`PhD`**, **`Masters`**, **`Bachelors`**, **`Faculty`**, **`Industry`**, or **`Startups`** — plus **Sector filter** (`All / Academia / Pharma / Biotech / Startup`) and smooth 25-row pagination (`Load More +25`). Also mirrored on the **Canvas** via multi-select toggles, **`↻ Live Check`**, and the **`Applied & Outdated`** panel!
   - **Bookmark, Share, Applied Links & Level-Specific Required Docs:** Per-position Bookmark toggle (`★ Saved` filter), 1-tap **Share Card** (full compensation, links & ready/missing doc list), **Applied Portal / Confirmation Receipt URL** + extra document notes, and expandable **level-specific Required Documents Checklist** (`Docs X/Y ready`).
   - **Strict 18/18 Completeness Rule (`Sheet1!A2:R`):** Date Discovered, Position Title, Institution, PI/Lab, Location, Research Domain, Source Platform, Stated Gross Salary, Tax %, Monthly Net Local, Monthly Gross INR, Monthly Net INR, Matching Skills, Deadline, Application Link, Status (`Discovered` default), Cover Letter Path/URL (`Col Q`), and Folder Path/URL (`Col R`).
   - **Master Google Sheet Target:** Link your own Google Sheet or Excel workbook (ships blank with no pre-existing personal data).
   - **8 Career Portal Deep-Links:** Nature Careers, Science Careers, JobRxiv, Owl Index, AcademicTransfer, EURAXESS, LinkedIn, and X/Twitter (pre-filled with active user keywords).
   - **Automated Local Folder Archiving & Cover Letters:** Generates tailored `[PI_Name]_Cover_Letter.txt` inside `Prospective_postdoc/[Country]/[University]/[PI_Name]/` with 1-tap Share to Google Docs/Drive.
   - **Export & Daily Summary:** 1-tap **Copy A–R TSV** (paste into `Sheet1!A2`), **Export A–R CSV**, **Open Master Sheet**, and **Daily Positions Summary (INR)** dialog.
   - **1-Tap Discovery Import:** Discovered items from Connected Handles (`ORCID`, `OpenAlex/Scholar`, `Bluesky`) or Open-Access Scanner can be sent directly to **Funding Programs** *or* **A–R Positions Tracker**.
3. **⬇ Internet Download Center & 🌐 Custom Language Builder**
   - **Offline Downloads (`DownloadsDialog` / `InternetDownloader`):** Download PDFs, DOCX calls, HTML pages, CSVs, funding JSON datasets, or custom language pack JSONs straight from any HTTP(S) URL into `filesDir/downloads/` (15 MB cap, redirect-safe, online/offline indicator via `ACCESS_NETWORK_STATE`). Includes 1-tap **Save Live Feed Snapshot** (caches OpenAlex/Crossref/Bluesky/Reddit offline), **Refresh Live FX**, search/kind filter (>5 items), Share, Delete, and 1-tap import into **Funding Programs**, **A–R Tracker**, or **Custom Languages**.
   - **User-Specific Languages (`CustomLanguageDialog` / `AppStrings`):** Alongside built-in `EN / HI / DE / FR / ES`, users can add **any custom language** (with 12 quick presets including Bengali, Tamil, Telugu, Marathi, Japanese, Chinese, Korean, Arabic [RTL], Italian, Portuguese, Dutch, Russian), edit every UI label live, **auto-translate online via the free MyMemory API**, import/download a JSON pack from device or URL, copy/share JSON templates, and toggle **RTL layout direction** (`LocalLayoutDirection.Rtl`). All custom languages are persisted and included in Device Backup JSON.
4. **🔒 Biometric Login & Multi-User Security Protocols**
   - **Native Hardware-Backed Biometrics (`BiometricAuthManager`):** Uses built-in `android.hardware.biometrics.BiometricPrompt` + `BiometricManager` (`USE_BIOMETRIC`, zero extra Gradle deps) with per-user `AndroidKeyStore` **AES-256-GCM** keys (`setUserAuthenticationRequired(true)`, `setInvalidatedByBiometricEnrollment(true)`) and real `CryptoObject` `Cipher.doFinal(...)` challenge proof.
   - **Per-User Salted PBKDF2 PIN Fallback:** 4–8 digit PIN hashed with `PBKDF2WithHmacSHA256` (**120,000 iterations** + 16-byte `SecureRandom` salt + constant-time `MessageDigest.isEqual` check) and persisted **exponential lockout** (`30s → 60s → 120s → 300s` after 5 failures).
   - **Isolated Storage & App Protection:** Auth configs, hashes, lockout timers, and audit logs live in a separate `postdoc_fundiq_security_v1` store (excluded from plain JSON backups). Supports **`FLAG_SECURE`** screenshot/recents blocking, configurable **background auto-lock** (`Immediate / 1m / 2m / 5m / 15m / Never`), **Quick User Toggle Bar**, opaque **`LockScreenOverlay`** with user switching, and a **Security Audit Log**.
   - **Shared-device honesty note:** Android's `BiometricPrompt` confirms *any* enrolled biometric on that OS profile (it cannot identify which finger belongs to which person). For strict per-user isolation on a shared phone, assign distinct per-user PBKDF2 PINs.
5. **🪜 Per-Fellowship Multi-Step Ladder & Required Documents Checklist**
   - **Scheme-Specific Playbooks (`FellowshipPlaybookProvider`):** Tailored step ladders and required/optional document checklists (with page limits, mobility rules, and key submission tips) for **EMBO**, **MSCA (Horizon Europe)**, **HFSP (2-stage LOI→Full)**, **Alexander von Humboldt**, **JSPS (Japan host-submitted)**, **India Return/Re-Entry** (`India Alliance ECF`, `Ramalingaswami`, `ANRF N-PDF`), **US Foundations** (`JCC`, `LSRF`, `Damon Runyon`, `Janelia`), **UK** (`Wellcome`, `Royal Society`, `Newton`), **Switzerland** (`ETH/EPFL/SNSF`), **Singapore** (`MBI/A*STAR/NUS`), flagship **PhD** calls, and smart fallbacks for all other/custom programs.
   - **Interactive Ladder Inside `ProgramDetailSheet`:** Vertical stepper with cleared/next indicators, progress bar (`X/Y steps cleared`), required-vs-optional document checklist (`A/B ready`), and automatic `ApplicationStage` syncing — persisted per user and included in backups.
   - **`My Fellowship Tracker` Dashboard (`FellowshipTrackerDialog`):** Accessible from the Canvas **`🪜 Tracker (N)`** quick pill, showing mini visual step-ladder dot rails, total steps cleared, docs ready, next pending step, deadline countdown, plus search/filter/sort across all active fellowships, and **per-fellowship / Reset All progress reset** (with confirmation; preserves bookmarks & notes).
   - **Multi-Source Positions Importer (`ImportPositionsDialog` / `PositionSourceImporter`):** Populate the `Positions Tracker` (`Sheet1!A2:R`) from **Excel (`.xlsx`)**, **CSV/TSV**, **Google Sheets URL** (auto CSV export for link-shared sheets), **PDF/DOCX/TXT**, **pasted text/TSV rows**, **web URLs**, and **images/screenshots** (stored offline with thumbnail preview + editable fields; note: offline neural OCR is not bundled without ML Kit).
6. **⏰ Daily & User-Specified Real-Time Auto-Sync (`sync/SyncEngine`, `AutoSyncJobService`, `AutoSyncDialog`)**
   - Uses native persisted Android `JobScheduler` (`RECEIVE_BOOT_COMPLETED`, survives reboots, zero extra Gradle deps) + `POST_NOTIFICATIONS` alerts + automatic stale catch-up on app open.
   - Configurable **frequency** (`Every 6h / Twice Daily / Daily 24h / Weekly 7d / Manual Only`), **preferred daily cue time (`HH:MM`)**, **Wi-Fi Only** toggle, **custom extra cue keywords**, **urgent deadline alert window (`14d / 30d / 45d / Off`)**, and per-stream toggles (OpenAlex/Crossref/Bluesky/Reddit feeds, live FX `open.er-api.com`, connected handles `ORCID / Scholar / Bluesky`).
   - Full **Sync Run History Log** (last 20 runs) with instant **`⚡ Sync All Now`** cue.
7. **🌍 Cross-Platform Downloads (`v1.22.0 • Clean First-Launch State`)**
   - **Android (Native):** `FellowLift-v1.22.0-Android.apk` (API 26+, phones/tablets/foldables).
   - **MacBook (Apple Silicon Native):** `FellowLift-v1.22.0-macOS-arm64.dmg` (Swift + AppKit + WKWebView `.app` + Finder Save).
   - **iPhone / iPad (Native Source):** `FellowLift-v1.22.0-iOS-XcodeProject.zip` (SwiftUI Xcode project).
   - **iPhone & MacBook (Zero-Xcode PWA):** `FellowLift-v1.22.0-iPhone-MacBook-PWA.zip`.
   - **Windows / Linux / Cross-Platform PWA:** `FellowLift-v1.22.0-PWA-Win-Mac-Linux-iOS.zip`.
   - **Windows / macOS / Linux / iPhone & iPad (Installable Offline PWA):** `FellowLift-v1.16.0-PWA-Win-Mac-Linux-iOS.zip` (`web-preview/manifest.webmanifest`, `sw.js`, `icon-192.png`, `icon-512.png`, and `START_APP.md`).
   - **GitHub Actions CI/CD:** `.github/workflows/build-and-release.yml` automatically builds & attaches downloadable artifacts and Release assets on every tag (`v*`).
8. **⚖️ Side-by-Side Compare Matrix (2–10 Items — Fellowships + Open Jobs)**
   - Compare **2 to 10** opportunities simultaneously — freely mixing **Fellowships**, **Postdoc**, **PhD**, **Faculty**, **Industry/Pharma**, and **Startup** offers!
   - Features a **smooth horizontal scroll bar with `◀`/`▶` arrows**, zebra-striped `#1..#10` columns, **real `Checkbox` tickbox select mode** (`Pick on Lists` & inline picker with `Ticked Only`), **sticky bottom Compare Tray**, **auto-highlighted winners**, **Extend In-Depth View (+9 rows)** toggle, and **1-tap CSV Export**.
9. **↻ Floating `Live Check` FAB & Detailed Stats Report (`v1.20.0`)**
   - Prominent bottom-right **`Live Check`** floating action button (stays lifted cleanly above the Compare Tray) opens a **2×3 stats report**: **Details Refreshed**, **New Data Found**, **Outdated Detected**, **Outdated Removed**, **Urgent ≤30d**, and **APIs Reachable**, plus per-source breakdown and confirmation-guarded **expired position cleanup**.

> **Note on Google Sheets & Login-Walled Platforms:** A standalone Android APK cannot run unattended `sheets_agent:call` writes or scrape login-walled LinkedIn/X/Instagram feeds without server-side OAuth/API credentials. FundIQ transparently marks what syncs live (ORCID, OpenAlex, Crossref, Bluesky, Reddit JSON, live FX `open.er-api.com`) and provides clean Copy TSV, Export CSV, and pre-filled deep-link fallbacks.

---

## Features & Enhancements Added

1. **📊 Canvas Overview (Tab 1)**
   - **Country Dropdown Selector** (plus `All 19 Countries — Global Compare` mode).
   - **Smart KPI Grid:** Avg Gross/yr (INR), Avg Net In-Hand/mo (Local + INR), **PPP-Adjusted India Equivalent Income/mo**, Est. Monthly Savings/mo (after local living costs), Avg Research Fit %, and Eligible Program Count.
   - **Action Needed Banner:** Automatic countdown for crucial deadlines `≤ 45 days` from **Dec 21, 2026** (e.g., EMBO Jan 22, NNF Jan 29, JCC Feb 1).
   - **Interactive Canvas Gantt Chart Timeline:** Zoomable (`6M / 12M / 18M`), Eligible-only filter, Open→Deadline phase bar, Review→Start phase bar, EoI amber marker, Hard Deadline marker, Result marker, and `TODAY` dashed reference line. Tap any bar to open full details.
   - **Finance Comparison Chart:** Grouped horizontal bar chart comparing **Net/mo (INR)** vs **Est. Savings/mo (INR)** vs **PPP India Equivalent/mo (INR)**.
   - **Ecosystem, Microscopy & Visa Card:** Hub cities, core microscopy strengths (Cryo-TEM/BioAFM/super-res), visa/PR pathway, strategic takeaways, and matched institutes directly from your Drive.

2. **🗂️ 19 Dedicated Country Sub-Sheet Tabs**
   - Spreadsheet-style **Data Table** with **frozen first column** (`Program + Funder`) + horizontally scrollable columns, OR toggle to **Card View** for compact mobile reading.
   - **Per-Column Header Sort & Filter Controls:** Tap any column header to sort Asc/Desc, or tap its filter icon to filter by Status, Indian Eligibility, Priority, Category, Research Domain, Min Fit %, Min Net INR, Max Tax %, Portable-only, or Bookmarked-only.

3. **🧠 Improvements Beyond the Original Prompt**
   - **Indian-Citizen Eligibility Audit:** Explicitly flags `Eligible` vs `Conditional` (e.g. `NIH K99`, `NWO Veni`, `Ramalingaswami`) vs `Restricted` (e.g. `SNSF Postdoc.Mobility` requiring a Swiss PhD).
   - **Household Mode Toggle:** Switch between **Single Postdoc** and **With Partner** (`1.38×` living cost + adds published `MSCA €660/mo`, `EMBO`, `HFSP`, `AvH`, `JCC`, `Azrieli` family allowances!).
   - **Live FX Rate Overrides:** Edit any INR exchange rate (`USD`, `EUR`, `GBP`, `CHF`, etc.) in the Assumptions dialog and every KPI, chart, table, and CSV export recalculates live.
   - **Employer Host-Cost Badge:** Distinguishes `Total Host Cost` (`EMBO`, `MSCA`, `FRM`) from employee gross salary and `Tax-Free Stipend` (`AvH`, `Wenner-Gren`, `Azrieli`).
   - **Offline Application Tracker:** Bookmark programs, track stage (`Not Started → Contacting Host → Drafting Proposal → Submitted → Interview → Awarded`), and save personal PI outreach notes (persisted via `SharedPreferences`).
   - **1-Tap Google Calendar Export:** Adds any fellowship deadline directly to Android Calendar.
   - **1-Tap CSV Export / Share Sheet:** Share filtered tables straight back to Google Sheets / Drive.
   - **Excluded Countries & Methodology Dialog:** Documents why China, KAUST, Czechia, Poland, Portugal, Mexico, etc. were excluded or placed on watchlist.

---

## Project Structure

```text
GlobalPostdocFundingApp/
├── build.gradle.kts / settings.gradle.kts / gradle/libs.versions.toml
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/funding_data.json       ← Single source of truth (19 countries, 59 programs)
│       ├── res/                           ← Dark Obsidian theme & adaptive launcher icon
│       └── java/com/ankursingh/postdocfunding/
│           ├── MainActivity.kt
│           ├── data/ (Models, FundingRepository, UserPrefsStore)
│           ├── ui/
│           │   ├── AppRoot.kt & MainViewModel.kt
│           │   ├── theme/Theme.kt
│           │   ├── screens/ (OverviewCanvasScreen, CountrySheetScreen)
│           │   └── components/ (GanttChartCanvas, FinanceBarChart, FilterSortHeader, ProgramDetailSheet, ExcludedDialog)
│           └── util/Formatters.kt
└── web-preview/
    └── index.html                         ← Zero-install instant offline preview!
```

---

## Build & APK Status

- **Compiled Debug APK:** `app/build/outputs/apk/debug/app-debug.apk` (**~19 MB**, built cleanly with **Gradle 9.6.0 / AGP 9.4.1 / Kotlin 2.2.10 / Compose BOM 2026.02.01 / API 37 / OpenJDK 21** — **0 errors, 0 warnings**).
- **Verified Live:** Installed and visually inspected on `Medium_Phone_API_37.0` emulator (`emulator-5554`).

### Rebuilding from CLI or Android Studio
- **Option A (Android Studio):** Open `GlobalPostdocFundingApp/`, sync Gradle, and run on your device/emulator.
- **Option B (CLI with Android CLI / Gradle):**
  ```bash
  export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
  export ANDROID_HOME="$HOME/Library/Android/sdk"
  cd GlobalPostdocFundingApp && ./gradlew assembleDebug
  android install --apks app/build/outputs/apk/debug/app-debug.apk
  ```
- **Option C (Zero-Install Offline Preview):** Open `web-preview/index.html` in Chrome/Safari on desktop or Android.
