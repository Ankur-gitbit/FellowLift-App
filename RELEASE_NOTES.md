# FellowLift — Release Notes (`v1.27.0 (draft-27)`)

**Owner:** `Ankur-gitbit` (Private Repository)  
**Version / Draft:** `v1.27.0 (draft-27)` • `versionCode 27` • **Date:** `2026-12-22`

---

## Download Links

Published to your private GitHub repository (`https://github.com/Ankur-gitbit/FellowLift-App`). Use the links below (requires sign-in as `Ankur-gitbit` while the repo is private):

| Platform | Download / Launch | Format | Status |
|---|---|---|---|
| **Android** (Phone / Tablet / Foldable, API 26+) | [FellowLift-v1.22.0-Android.apk](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.22.0/FellowLift-v1.22.0-Android.apk) | Native Kotlin + Compose APK (~21 MB) | ✅ Native Compiled & Tested (clean brand-new state) |
| **MacBook** (Apple Silicon `arm64`, macOS 13+) | [FellowLift-v1.22.0-macOS-arm64.dmg](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.22.0/FellowLift-v1.22.0-macOS-arm64.dmg) | Native Swift `.app` + `.dmg` (~3.0 MB) | ✅ Compiled, Ad-Hoc Signed & Verified |
| **iPhone / iPad** (Native Source) | [FellowLift-v1.22.0-iOS-XcodeProject.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.22.0/FellowLift-v1.22.0-iOS-XcodeProject.zip) | SwiftUI Xcode Project (~1.5 MB) | ✅ Ready to sign & run in Xcode 15+ |
| **iPhone & MacBook** (Zero-Xcode Offline App) | [FellowLift-v1.22.0-iPhone-MacBook-PWA.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.22.0/FellowLift-v1.22.0-iPhone-MacBook-PWA.zip) | Full-Parity Offline Apple-HIG PWA (~546 KB) | ✅ Packaged (clean brand-new state) |
| **Windows / Linux / Cross-Platform** | [FellowLift-v1.22.0-PWA-Win-Mac-Linux-iOS.zip](https://github.com/Ankur-gitbit/FellowLift-App/releases/download/v1.22.0/FellowLift-v1.22.0-PWA-Win-Mac-Linux-iOS.zip) | Installable Offline PWA (~485 KB) | ✅ Packaged (see `START_APP.md`) |

> **Clean First-Launch Guarantee:** All `v1.22.0` release builds ship in a **brand-new, un-used state** — blank default profile (`"New Researcher"`), **0** pre-populated positions, **0** bookmarks, **0** past applications, and no personal Google Sheet IDs or handles. The public reference catalog of 69 global fellowships, 19 countries, and 40 research labs is ready to personalize via CV upload or the setup wizard.

> **Honest Native Platform Note:** Generating a signed App Store **iOS `.ipa`** requires macOS with full **Xcode.app** + an Apple Developer signing team. The MacBook **`.dmg`** is already natively compiled for Apple Silicon (`arm64`) and ad-hoc signed. Standalone Windows `.exe` / Linux `.AppImage` installers require Desktop JVM or Tauri/Electron wrapping; the bundled offline-first **PWA** provides immediate smooth access across Windows and Linux today.

---

## Highlights & Iterative Changelog

### `v1.27.0 (draft-27)` — Fixed Cover Letter Output with Instant Preview, Live Editor, Save & Share
- **Fixed:** Previously tapping **`📝 Gen Cover Letter`** wrote the `.txt` file silently in internal storage without displaying it.
- **New `CoverLetterPreviewDialog`:** Immediately pops open the generated tailored cover letter in an editable preview with **`Save Edits`**, **`Copy`**, **`Save File`** (timestamped `.txt`), and **`Share / Docs`**, plus a persistent **`View / Edit Letter`** button on every position card with a generated letter.

### `v1.26.0 (draft-26)` — Left-Side Floating Quick Menu Button (All 18 Options)
- **Bottom-Left Floating `☰ Menu` Button (`FloatingMenuDrawerOverlay`):** Anchored cleanly opposite the bottom-right **`Live Check`** FAB across all 3 hubs (`Funding`, `Positions Tracker`, `Married / Couples`).
- Smooth animated scrollable card surfaces **ALL 18 app options** grouped cleanly into **Discover & Visualize**, **Data, Compare & Storage**, **Profiles, Social & Labs**, and **Account, Help & System** — automatically lifts above the Compare Tray when open!

### `v1.25.0 (draft-25)` — Simple Google / Email Login, Horizontal Scroll Wheel & Date-Time Backup Filenames
- **Game-Style Sign In / Create Account (`GoogleSyncDialog`):** Clean 1-tap **`Continue with Google`** button (uses Android's native account picker, zero OAuth Client ID setup!) plus simple **Email + Password** `Sign In` / `Create Account` tabs hashed locally with **salted PBKDF2-HMAC-SHA256 (120,000 iterations)**. Manual file backup/restore options stay neatly tucked inside a collapsed drawer.
- **Interactive Horizontal Scroll Wheel (`HorizontalScrollWheelBar`):** Draggable horizontal thumb-wheel scrubber (`◀` + `Slider` + `%` + `▶`) added across **Country Sheet Tables**, **Color-Coded Datasheet Grid**, and **Compare 2–10 Matrix** to effortlessly glide across hidden horizontal columns.
- **Date + Time Backup Filenames (`Formatters.backupFileTimestamp()`):** All saved & shared backup/export files now automatically include both date and time (`FellowLift_Backup_yyyy-MM-dd_HH-mm-ss.json`, `FellowLift_CloudSync_yyyy-MM-dd_HH-mm-ss.json`, and timestamped CSV/`.xlsx` exports).

### `v1.24.0 (draft-24)` — Clustered Multi-Layer Map on All 3 Panels, Global Search & History, Help Glossary & Live Feed Integration Fix
- **Map on ALL 3 Panels (`Funding`, `Positions Tracker`, `Married / Couples`):** Persistent TopAppBar **`🗺 Map`** icon + dedicated map buttons inside Positions & Couples hubs.
- **Map Layers & Dynamic Marker Clustering (`LabMapDialog`):** **`Vector`**, **`Satellite`**, **`Topography`**, and **`Traffic`** visual modes (plus 1-tap **`Live Maps ↗`** for real-time Google Maps satellite/traffic tiles). **Dynamic spatial clustering** groups 100–600+ nearby job offers & labs into larger numbered circles when zoomed out, dividing smoothly into smaller circles/pins on pinch-zoom (`1×–10×`), double-tap, or cluster tap!
- **Google Sync Prominent in TopAppBar:** 1-tap **`CloudDone`** icon glowing Emerald when linked.
- **Global Search & Recently Visited (`GlobalSearchHistoryDialog`):** Persistent **`🔍 Search`** button searches all 69 Fellowships, 40 Labs, 19 Countries, and tracked Positions, with persisted **Recently Visited** history for instant return navigation.
- **Inline Panel Info Tags & `?` Help Glossary (`HelpGlossaryDialog` / `PanelInfoTag` / `ParamInfoIcon`):** Brief explanations on every panel plus searchable glossary and **tap / long-press `?` info icons** for PPP, Haversine, Co-Living Bonus, Clustering, and all key metrics.
- **Fixed Live Check Append / Integrate Buttons (`LiveCheckReportDialog`):** Always displays all fetched feed items (`allFeedItems`, with `🆕` badges for new items), checkboxes, inline **`+Add`** button, and bulk **`＋ Positions (N)`** / **`＋ Fellowships (N)`** buttons!

### `v1.23.0 (draft-23)` — Global Lab Map, ResearchRabbit Network Tree, Collapsible Canvas, Infographics, Live Check Add, Google Sync & Married/Couples Hub
- **Interactive Global Lab Map (`LabMapDialog`):** Offline vector world map with all 40 labs plotted using real GPS coordinates (`LabGeoCoordinates`), pinch/button zoom & pan, nearest-lab Haversine distance (km), Couple Co-Location link arcs, and 1-tap `Open in Maps` (`geo:` intent).
- **ResearchRabbit-Style Network Tree (`ResearchNetworkDialog`):** Interactive visual graph linking `Domains/Themes ↔ Labs/Professors ↔ Fellowships` with node-type filters, zoom/pan, and tap-to-highlight connected neighborhoods.
- **Organized Collapsible Main Canvas (`CollapsibleSectionCard`):** Heavy Canvas panels (`Urgent Radar`, `Visual Infographics`, `Career Tracks`, `Applied & Outdated`, `Gantt Timeline`) start neatly collapsed and expand smoothly on tap, with `Expand All` / `Collapse All` controls.
- **Visual Infographics (`InfographicsPanel`):** Pure-Compose charts for **Net Income vs. Living vs. Savings stacked bars**, **PPP Purchasing Power Ring Gauges**, **Tax % × Ecosystem Sweet-Spot Bubble Plot**, and **Deadline Urgency Distribution Bar**.
- **Add Newly Found Data From Live Check (`LiveCheckReportDialog`):** Tickbox selector for new discoveries with 1-tap **`＋ Positions (N)`** and **`＋ Fellowships (N)`** buttons.
- **Google Account & Cross-Device Sync (`GoogleSyncDialog`):** Ready Google Cloud OAuth 2.0 Client ID configuration plus instant zero-setup **`Push / Pull / Share Cloud Sync Bundle`** across Android, MacBook, iPhone, Windows, and Linux via Google Drive / iCloud / OneDrive.
- **NEW 3rd Top-Level Hub — `💑 Married / Couples` (`CouplesHubScreen` + `CouplesMatcher`):** Dual-partner profiles (e.g., Postdoc + PhD), real GPS Haversine distance filter (`≤15 / ≤40 / ≤80 / ≤150 km / Any`), `Same City Only` toggle, **`Proximity ↔ Net Income Gain` bias slider**, real **`1.38×` shared living vs `2.0×` apart co-living bonus**, spouse visa friendliness scores, and 1-tap **`Map`** link view!

### `v1.22.0 (draft-22)` — CSV Weekly Storage, Daily 12:00 AM IST Color-Coded Excel (`.xlsx`), Provenance Dates & Reshufflable Datasheet
- **Weekly CSV Auto-Storage (`WeeklyCsvJobService`):** Records all Fellowships, Positions, and metadata to `fellowlift_storage/fellowlift_master_weekly.csv` every 7 days via persisted Android `JobScheduler` (with app-open catch-up).
- **Daily 12:00 AM IST Color-Coded Excel Sync (`DailyIstExcelReceiver` + `WorkbookExporter`):** Pure-Kotlin zero-dependency OOXML `.xlsx` generator rebuilds a 4-sheet workbook (`Master_Datasheet`, `Positions_A_R`, `Compare_Short`, `Compare_Extended`) every midnight **IST (`Asia/Kolkata`)**:
  - **Outdated rows:** **Red font (`#C62828`)** on soft red fill (`#FFEBEE`).
  - **Upcoming rows:** **Black font (`#000000`)** on crisp white/light zebra rows.
  - **Salary heatmap:** Smooth 11-step **Green (highest) → Yellow (mid) → Red (lowest)** gradient.
- **Short & Extended Comparative Exports:** Export both Short and Extended comparisons as `.csv` or color-coded `.xlsx` from **Export & Compare** tab and directly inside `CompareMatrixDialog`.
- **Provenance Dates Everywhere:** Every Fellowship and Position now tracks & displays both **Date Discovered** and **Date Incorporated** (persisted safely with zero data loss).
- **Interactive Reshufflable Datasheet (`DatasheetStorageDialog`):** Rearrange columns (`◀`/`▶`) and rows (`▲`/`▼`) with persisted custom order honored in both the live color-coded grid and CSV/Excel exports.

### `v1.21.0 (draft-21)` — Smooth Horizontal Compare Scroll & Tickbox Selection Mode
- Added **animated `◀`/`▶` horizontal scroll controls**, live **horizontal scroll position bar**, column numbering (`#1..#10`), and alternating zebra-row shading to **`CompareMatrixDialog`**.
- Added **`Checkbox` Tickbox Selection Mode** upon clicking **`Compare`** across **Canvas**, **Country Sub-Sheets**, **Positions Tracker**, and inside the Compare Matrix picker (with **`Ticked Only`** filter and automatic `10/10` guard).
- Smoother workflow optimizations: memoized winner/candidate calculations, instant card tap-to-tick in Select Mode, and unified bottom Compare Tray controls (`Exit`, `Clear`, `Compare (N)`).

### `v1.20.0 (draft-20)` — Floating `Live Check` FAB & Stats Report Dialog
- Replaced the tiny inline `Live Check` link with a prominent **bottom-right Floating Action Button (`ExtendedFloatingActionButton`)** accessible across both hubs (`Funding & Fellowship Opportunities` and `Positions Tracker`).
- Added **`LiveCheckReportDialog`** showing **Details Refreshed**, **New Data Found**, **Outdated Found**, **Outdated Removed**, **Urgent (≤30d)**, **APIs Reachable**, per-source status breakdown, new discoveries preview, and confirmation-guarded **`Remove Expired Position(s)`** cleanup (never deletes Applied/Interview/Offer items or fellowships).

### `v1.19.0 (draft-19)` — Side-by-Side Compare Matrix (2–10 Fellowships & Job Offers)
- Added unified **`CompareItem`** model and full-screen **`CompareMatrixDialog`** supporting **2 to 10** items side-by-side — mixing Fellowships, Postdoc, PhD, Faculty, Industry/Pharma, and Startup offers freely!
- **Extend In-Depth Toggle:** Compact core view (`Type/Sector`, `Location`, `Net INR`, `Net Local`, `Gross INR`, `Tax %`, `Match %`, `Deadline`, `Status`) expands cleanly by **+9 detailed rows** (`PPP India/mo`, `Savings/mo`, `Grant/Bonus`, `Duration/Source`, `Eligibility/Visa`, `Portable/Loc`, `Docs Ready`, `Skills/Domains`, `Open Portal ↗`).
- **Auto-Winner Highlights**, **Sticky Bottom Compare Tray**, `+ Compare` buttons on Canvas/Country/Detail/Positions cards, inline search picker (`+ Add / Edit`), and **1-tap CSV Export**.

### `v1.18.0 (draft-18)` — Canvas Track Toggles, Industry/Pharma/Startups, Live Check & Outdated/Applied
- **Canvas Opportunities Panel (`CanvasOpportunitiesCard`):** Toggle any combination of **`Postdoc`**, **`PhD`**, **`Masters`**, **`Bachelors`**, **`Faculty`**, **`Industry`**, and **`Startups`** ON/OFF right on the Canvas (persisted per user), with simple Sector (`Academia / Pharma / Biotech / Startup`) & Sort (`Best Match / Net INR / Deadline`) controls.
- **Industry, Pharma & Startups:** Added `Industry` and `Startups` tracks, dedicated portals (`BioSpace`, `PharmiWeb`, `YC Startups`, `Wellfound`, `Glassdoor`, `FierceBiotech`), Required Docs checklists, auto-classification in `PositionSourceImporter`, and **6 non-destructively seeded roles** (`Novartis`, `Roche`, `BioNTech`, `Illumina`, Series A Biotech Startup, Seed Deep-Tech Spinout).
- **Main Interface `↻ Live Check` + `Applied & Outdated` Panel:** Instant real-time freshness check button on Canvas, unified **`Applied (N)`** and **`Outdated (M)`** tabs covering both fellowships and tracked positions with `Verify ↗` / `Remove` actions.
- **Smooth 60fps Pagination:** `PositionsTrackerScreen` now renders 25 rows initially with `Load More (+25)` so large datasets (600+ rows) stay instantaneous.

### `v1.17.0 (draft-17)` — Dedicated `🏛️ Faculty / PI` Track, Portals & Playbook
- Added **strictly isolated `🏛️ Faculty` track** (Assistant Professor, Tenure-Track, Group Leader, Principal Investigator) alongside `Postdoc`, `PhD`, `Masters`, and `Bachelors`.
- Added **10 Faculty-specific career portals** (`HigherEdJobs`, `AcademicJobsOnline`, `Chronicle`, `jobs.ac.uk`, `IIT/IISER/IISc`, `Nature Faculty`, `Science Faculty`, `EURAXESS PI`, `LinkedIn PI`, `X / Twitter PI`).
- Added **Faculty Required Documents Checklist** (Cover Letter, Full CV, 5-Yr Research Statement, Teaching Philosophy, 3–5 Ref Letters, Key Pubs PDFs, Mentoring/Leadership Statement, Job Talk & Chalk-Talk Deck) + **Faculty Startup & Tenure-Track Playbook**.
- Non-destructively seeded **6 flagship Faculty / Group Leader calls** (`IIT Gandhinagar / IITs & IISERs`, `NCBS/TIFR`, `EMBL Group Leader`, `Max Planck MPRG`, `ETH Zurich / EPFL`, `NUS / MBI`) without overwriting any existing user rows!
- Updated `PositionSourceImporter` to auto-classify imported Faculty / AP / Group Leader / PI listings as `Faculty`, and added Faculty portals inside `SourceScanner`.

### `v1.16.0 (draft-16)` — Official `FellowLift` Rebrand & Custom App Icon
- Renamed app across Android launcher (`strings.xml`), TopAppBar, Lock Screen, Biometric prompt, notifications, exports, and Cross-Platform PWA to **`FellowLift`** *(internal storage keys retained so zero user data/bookmarks/592+ positions are lost on upgrade)*.
- Replaced placeholder vector icon with the **custom brushed Imperial Gold winged-F + graduation cap logo on Midnight Navy (`#0B1930`)** across all 5 Android mipmap densities (`mdpi`–`xxxhdpi`), seamless adaptive icon foreground, in-app header & lock screen logo badge, and PWA `icon-192.png` / `icon-512.png`.

### `v1.15.0 (draft-15)` — Cross-Platform PWA & GitHub Release Automation
- Added installable **Progressive Web App** support (`web-preview/manifest.webmanifest`, `sw.js`, `icon.svg`, `START_APP.md`) for Windows, macOS, Linux, iPhone/iPad, and Android.
- Added **GitHub Actions CI/CD** (`.github/workflows/build-and-release.yml`) to automatically build the Android APK and package the Cross-Platform PWA `.zip` on every push and publish Release assets on version tags (`v*`).
- Added `.gitignore` (excludes Gradle caches, `local.properties`, `dist/`, APKs, and signing keys).

### `v1.14.0 (draft-14)` — Daily & User-Specified Real-Time Auto-Sync
- Native persisted Android `JobScheduler` + `AutoSyncJobService` (`RECEIVE_BOOT_COMPLETED`, `POST_NOTIFICATIONS` alerts, Wi-Fi-only option).
- Configurable frequency (`Every 6h / Twice Daily / Daily 24h / Weekly 7d / Manual Only`), preferred cue time (`HH:MM`), custom cue keywords, stale app-open catch-up, and 20-run sync log.

### `v1.13.0 (draft-13)` — Strict Single-Track Positions Tracker + Bookmarks, Share & Required Docs
- Removed mixed `All Levels` view; **strictly isolates** `Postdoc`, `PhD`, `Masters`, and `Bachelors` tracks, auto-defaulting from the active user profile.
- Dynamic `Match %` scoring, tailored 8-portal scan queries, **Bookmark (`★ Saved`)**, **1-tap Share Card**, **Applied Portal / Confirmation Receipt URL**, and expandable **level-specific Required Documents checklists**.

### `v1.12.0 (draft-12)` — App Version / Draft Badges Everywhere
- Added `AppVersion.kt` synced with Gradle and displayed live in the TopAppBar, Settings footer, and Lock Screen.

### `v1.11.0` — Progress Tracker Reset & Multi-Source Positions Importer (`📥 Import Data`)
- Added confirmation-guarded **Reset Progress** (per fellowship + Reset All, preserving bookmarks & notes).
- Zero-dependency importer supporting **Excel (`.xlsx`)**, **CSV/TSV**, **Google Sheets URL**, **PDF/DOCX/TXT**, **pasted text/TSV rows**, **Web URLs**, and **Images/Screenshots** (offline thumbnail preview + editable fields).

### `v1.10.0` — Per-Fellowship Multi-Step Application Ladder & Required Documents
- Scheme-specific playbooks for **EMBO**, **MSCA**, **HFSP**, **AvH**, **JSPS**, **India Return/Re-Entry**, **US Private**, **UK**, **Switzerland**, **Singapore**, **PhD**, and custom uploads.
- Interactive vertical stepper + **`🪜 Tracker`** overview dashboard with mini dot-rail progress bars.

### `v1.9.0` — Biometric Login & Multi-User Security Protocols
- Native `BiometricPrompt` + `AndroidKeyStore` AES-256-GCM challenge keys (`setInvalidatedByBiometricEnrollment(true)`).
- Salted `PBKDF2WithHmacSHA256` (**120,000 iterations**) PIN fallback, persisted exponential lockout, isolated security store, `FLAG_SECURE`, background auto-lock, quick user toggle bar, opaque lock overlay, and audit log.

### `v1.8.0` — Internet Download Center & Custom Language Builder
- Offline URL downloader (PDF/DOCX/HTML/CSV/JSON/Language Packs, 15 MB cap, redirect-safe) + 1-tap offline live feed snapshots.
- User-specific custom languages beyond `EN / HI / DE / FR / ES` (12 presets, manual editor, MyMemory API auto-translate, JSON import/URL/share, and **RTL** layout support).

### `v1.0 – v1.7` — Core Comparator Foundation
- **19 Countries** (18 international + India PPP anchor) & **69 Curated Programs** (59 Postdoc + 10 flagship PhD) + **40 Matched Labs**.
- Canvas Overview, Global Urgent Radar, interactive Gantt Deadline Timeline, Finance Comparison Chart, Dual-Currency FX Converter & Calculator, Multi-User Profiles + on-device CV Parser + 4-step No-CV Wizard, Open-Access & Social Scanner, Connected Handles (`ORCID`, `Scholar/OpenAlex`, `Bluesky`), Manual Source Importer, Device Storage Backup/Restore, Dark/Light/System themes, Font Scale (`85%–130%`), and Tablet/Foldable/Landscape adaptive layout.

---

## Security & Transparency Notes
- Standalone APKs cannot run unattended `sheets_agent:call` Google Sheet writes or scrape login-walled LinkedIn/X/Instagram feeds without server-side OAuth/API credentials. Use **Copy A–R TSV**, **Export CSV**, and pre-filled deep links.
- Android's `BiometricPrompt` verifies *any* enrolled biometric on that OS profile; assign distinct per-user PBKDF2 PINs for strict isolation on a shared phone.
- Always keep the GitHub repository **Private** while storing personal CVs, tracking notes, or target lab lists.
