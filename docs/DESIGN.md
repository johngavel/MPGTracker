<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Architecture & Design

> Authoritative software architecture and technical design for **MPG Tracker** (`com.gavel.mpgtracker`), satisfying `REQ-2.1.1` through `REQ-3.3` in [REQUIREMENTS.md](REQUIREMENTS.md) and traced in [TRACEABILITY_MATRIX.md](TRACEABILITY_MATRIX.md).

---

## 1. System Architecture (`REQ-3.1`, `REQ-3.2`, `REQ-3.3`)

### 1.1 Architecture Overview
MPG Tracker follows an **offline-first, layered two-module Java 21 Android architecture** with zero network permissions and strict separation between domain rules and Android UI code:

- **Android Presentation & Platform Layer (`android-app`):** Renders the Portrait/Landscape Material 3 DayNight UI (`@color/accent` `#4682B4`, fuel-pump brand emblem and adaptive launcher icon with `<monochrome>`) across 5 bottom-navigation tabs (**Log**, **Dashboard**, **History**, **Trends**, **Settings**). Cold launch always opens directly on **Log** for immediate data entry (`REQ-2.1.1`). `MainActivity` owns tab routing, configuration-change state restoration (`LogTabView` & `TrendsTabView`), `FLAG_KEEP_SCREEN_ON` wake-lock management, toolbar actions, and Storage Access Framework (SAF) CSV export/import launchers. `MPGTrackerApp` wires `LocalRepository`, `AndroidPaths`, `DiagnosticLogManager`, local `Clock.systemDefaultZone()`, and pure-Java services.
- **Shared Pure-Java Domain & Storage Core (`mpg-core`):** Pure Java 21 library with zero `android.*`, `androidx.*`, Swing, or UI dependencies (enforced by ArchUnit). Owns immutable domain records, `BigDecimal` MPG/cost calculations, RFC 4180 CSV export/import, `Clock`-injected services, `BuildInfo`, and atomic JSON persistence (`JsonStore`, `SchemaEnvelope`, `LocalRepository`).

### 1.2 System Architecture Diagram

```mermaid
flowchart TB
    subgraph AndroidUI["Android Application (android-app — Java 21 + Views + Material 3)"]
        Nav["MainActivity (5 Tabs, State Restore, SAF CSV, Wake Lock)"]
        UI["Tab Views, Helpers & Dialogs (LogTabView, LogFormWidgets, LogFormState, DashboardTabView, HistoryTabView, TrendsTabView, TrendChartView, SettingsTabView, EditFillUpDialog, VehicleEditorDialog, UiHelper)"]
        App["MPGTrackerApp, AndroidPaths & DiagnosticLogManager"]
    end

    subgraph Core["Pure-Java Domain & Persistence Core (mpg-core — Zero Android Imports)"]
        Services["Services (VehicleService, FillUpService, MpgCalculator, TrendAnalytics, CsvTransferService, CsvCodec, BuildInfo)"]
        Models["Immutable Records & Enums (Vehicle, FillUp, ComputedFillUp, VehicleStats, TrendSeries, AppSettings)"]
        Repo["LocalRepository & JsonStore (Atomic .tmp/.bak + SchemaEnvelope)"]
    end

    Disk[("App-Private Storage (Context.getFilesDir()/mpgtracker/*.json & logs/)")]
    SAF[("User-Selected CSV Files (Android SAF — Offline Only)")]

    Nav --> UI
    Nav --> App
    Nav <--> SAF
    UI --> Services
    App --> Repo
    Services --> Models
    Services --> Repo
    Repo <--> Disk
```

### 1.3 Repository Layout
```text
MPGTracker/
├── .github/workflows/
│   ├── ci.yml                  # Mirrors ./ci.sh on push to main + publishes live coverage badge
│   └── release.yml             # Tag-triggered (v*) build for signed release APK
├── config/
│   ├── checkstyle/             # checkstyle.xml + suppressions.xml
│   ├── pmd/ruleset.xml
│   └── spotbugs/exclude.xml
├── docs/                       # Requirements, Design, Standards, Plan, Traceability, Test Plan, Bugs, etc.
├── gradle/wrapper/             # Pinned Gradle 9.6.0 Wrapper
├── mpg-core/                   # Pure Java 21 domain, calculations, CSV, storage, JUnit 6 & ArchUnit tests
├── android-app/                # AGP 9.5.3 Android Views app, Canvas charts, Robolectric & UiMockupTest
├── CHANGELOG.md                # Release history
├── ci.sh                       # Local CI/CD entry point
└── update-deps.sh              # Android SDK & Gradle dependency update checker
```

---

## 2. Domain Model, Calculations & Local Storage (`REQ-2.2`–`REQ-2.5`, `REQ-3.1`, `REQ-3.3`)

### 2.1 Core Models (`com.gavel.mpgtracker.core.model`)
All domain types are immutable Java `record`s or `enum`s validating invariants on construction via `ValidationUtils`:

- **`Vehicle`:** `id` (UUID), `nickname` (required non-blank, `1`–`30` chars — primary identifier on the input screen and switchers), `year` (nullable), `make` (nullable), `model` (nullable), `tankCapacityGallons` (nullable positive `BigDecimal`), `notes` (nullable), `archived` (`boolean`), `createdAt` (`Instant`).
- **`DistanceMode`:** `ODOMETER`, `TRIP`.
- **`FuelGrade`:** `UNSPECIFIED`, `REGULAR_87`, `MID_GRADE_89`, `PREMIUM_91_93`, `DIESEL`, `E85`.
- **`FillUp`:** `id` (UUID), `vehicleId`, `date` (`LocalDate`), `distanceMode`, `odometerMiles` (nullable `BigDecimal`, required when `ODOMETER`), `tripMiles` (nullable `BigDecimal`, required when `TRIP`), `gallons` (positive `BigDecimal`), `pricePerGallon` (non-negative `BigDecimal`), `totalCost` (non-negative `BigDecimal`), `fuelGrade`, `station` (nullable), `notes` (nullable), `createdAt` (`Instant`).
- **`ComputedFillUp`:** `fillUp`, `derivedDistanceMiles` (nullable), `mpg` (nullable), `costPerMile` (nullable), `baseline` (`boolean`).
- **`VehicleStats`:** `fillUpCount`, `trackedFillUpCount`, `lastMpg`, `lastMpgDelta`, `overallAverageMpg`, `recentAverageMpg` (last 5 tracked entries), `bestMpg`, `worstMpg`, `averageCostPerMile`, `averagePricePerGallon`, `totalSpend`, `totalGallons`, `totalTrackedMiles`.
- **`TrendWindow` / `TrendMetric` / `TrendPoint` / `TrendSeries`:** Windowed series (`LAST_10`, `LAST_25`, `THIS_YEAR`, `ALL_TIME`) for `MPG`, `PRICE_PER_GALLON`, and `COST_PER_MILE`, including precomputed `minValue`, `averageValue`, and `maxValue`.
- **`AppSettings`:** `themeMode` (`SYSTEM`, `LIGHT`, `DARK`), `keepScreenOn` (`boolean`), `activeVehicleId` (nullable `String`), `lastDistanceMode` (`DistanceMode`, defaults to `TRIP`).

### 2.2 `BigDecimal` Calculation & Ordering Rules (`MpgCalculator`, `REQ-2.3.2`, `REQ-2.4.1`, `REQ-3.3`)
- **Chronological Ordering:** A vehicle's fill-ups are sorted ascending by `(date, createdAt, id)` before deriving odometer deltas; UI history reverses this list for display.
- **Odometer Delta & Baseline:**
  - For each `ODOMETER` entry, locate the most recent preceding `ODOMETER` entry for the same vehicle.
  - If none exists, mark `baseline = true` with `derivedDistanceMiles = null`, `mpg = null`, `costPerMile = null`.
  - Otherwise `derivedDistanceMiles = current.odometerMiles - previous.odometerMiles` (must be `> 0`; enforced on save/edit/import).
- **Trip Distance:** For `TRIP` entries, `derivedDistanceMiles = tripMiles` (must be `> 0`). When a prior running odometer exists for that vehicle, `TRIP` advances the running odometer by `tripMiles` so subsequent `ODOMETER` entries derive exact deltas.
- **Auto-Linked Cost & `XX.XX9` Helpers (`REQ-2.3.4`):**
  - `normalizeManualPricePerGallon(String rawInput)` → if manually entered with exactly 2 decimal places (e.g., `"3.45"`), appends `"9"` (`3.459`), while preserving explicit 3-decimal inputs (e.g., `"3.450"`) and validating `0.000`–`99.999`.
  - `computeTotalCost(gallons, pricePerGallon)` → `gallons × pricePerGallon` rounded `HALF_UP` to scale `2` (validated `≤ 999.99`).
  - `computePricePerGallon(gallons, totalCost)` → `totalCost / gallons` rounded `HALF_UP` to scale `3` (validated `≤ 99.999`).
  - `computeGallons(pricePerGallon, totalCost)` → `totalCost / pricePerGallon` rounded `HALF_UP` to scale `3` (validated `0.001`–`99.999`).
- **Input Scope Constants (`AppConstants` / `ValidationUtils`, `REQ-2.3.4`):**
  - Odometer `0.0`–`999,999.9` (`XXXXXX.X`, scale `1`); Trip `0.1`–`999.9` (`XXX.X`, scale `1`); Gallons `0.001`–`99.999` (`XX.XXX`, scale `3`); Price/gal `0.000`–`99.999` (`XX.XX9`, scale `3`); Total cost `0.00`–`999.99` (`XXX.XX`, scale `2`); Tank capacity `1.0`–`99.9` (`XX.X`, scale `1`); Year `1900`–`2100`; Text limits: Nickname `1`–`30` chars, Make/Model/Station `≤ 50` chars, Notes `≤ 250` chars.
- **MPG & Cost/Mile:**
  - `mpg = derivedDistanceMiles / gallons` (computed at scale `4`, formatted to 1 decimal place in UI).
  - `costPerMile = totalCost / derivedDistanceMiles` (computed at scale `4`, formatted to 2 decimal places in UI).
  - Weighted overall, rolling-5, and windowed Trends averages compute `sum(miles) / sum(gallons)` (and `sum(cost) / sum(gallons)` or `sum(cost) / sum(miles)`) across included entries rather than unweighted mean-of-ratios.
  - Dashboard Last MPG delta compares the displayed 1-decimal Last MPG and Overall Average MPG (`HALF_UP`).
- **Live Preview:** `MpgCalculator.previewEstimate(...)` evaluates unsaved form inputs against the vehicle's latest odometer reading so `LogTabView` displays live estimated MPG and `$/mi` without mutating state.

### 2.3 Services & Atomic Persistence (`REQ-2.2`, `REQ-2.5`, `REQ-3.1`)
- **`VehicleService`:** Manages vehicle CRUD (enforcing case-insensitive unique nicknames across all vehicles including archived), archive/unarchive, active vehicle persistence in `AppSettings`, and automatic fallback to the next non-archived vehicle on archive/delete.
- **`FillUpService`:** Manages fill-up CRUD, validates odometer monotonicity across chronologically neighboring entries on add/edit, recomputes derived metrics automatically, and exposes `latestOdometerForVehicle(vehicleId)`, `odometerPrecedingDate(vehicleId, date)`, `statsByVehicle()`, and `trendsByVehicle(metric, window)` for single-read batch renders.
- **`CsvTransferService` & `CsvCodec`:**
  - Pure-Java RFC 4180 writer/parser supporting quoted fields, embedded commas, escaped `""`, and CRLF/LF newlines.
  - Fixed header: `vehicle_nickname,date,distance_mode,odometer_miles,trip_miles,gallons,price_per_gallon,total_cost,mpg,fuel_grade,station,notes`.
  - Transactional import validates all rows (including malformed dates) before committing, matches or creates vehicles by trimmed case-insensitive `vehicle_nickname` (or legacy `vehicle_name` alias; defaults to active vehicle when omitted), skips exact duplicates, and returns `CsvImportResult(importedCount, skippedDuplicates, createdVehicles, errors)`.
- **`LocalRepository` & `JsonStore`:** Persists `vehicles.json`, `fillups.json`, and `app-settings.json` under `Context.getFilesDir()/mpgtracker/`. Every write wraps data in `SchemaEnvelope` (`schemaVersion = 1`), writes to `*.tmp`, backs up the prior file to `*.bak`, and atomically moves `*.tmp` into place. Reads reject future schema versions with `SchemaVersionException` and recover automatically from `*.bak` on corruption.

---

## 3. UI & Theme Architecture (`REQ-2.1.1`, `REQ-2.3`–`REQ-2.6`, `REQ-3.2`)

### 3.1 Startup & Navigation Flow
- **5-Tab `BottomNavigationView`:** `Log` (startup default on cold launch), `Dashboard`, `History`, `Trends`, `Settings`. Configuration changes (rotations) preserve the currently selected tab via `savedInstanceState`.
- **Top `MaterialToolbar`:** Shows app title and overflow menu (**About**). Vehicle selection is performed directly inline via highlighted vehicle **Nickname** buttons on **Log**, **History**, and **Trends** (while **Dashboard** shows all vehicles simultaneously in separate cards).

### 3.2 Screen Breakdown (Each Class `≤ 400` LOC, Methods `≤ 40` LOC)
- **`LogTabView` (`REQ-2.1.1`, `REQ-2.3.1`):**
  - If no non-archived vehicle exists, shows a compact inline "Create your first vehicle" card right on the Log screen.
  - Otherwise shows: (1) a single-select horizontal row of vehicle **Nickname** buttons with the active vehicle highlighted in `@color/accent`, (2) compact 1-line **Last MPG · Avg MPG** strip for the active vehicle, (3) **Trip / Odometer** toggle (**Trip** primary/default) + numeric input with previous odometer helper hint in Odometer mode, (4) **Date** field (defaulting to today with calendar picker on tap), (5) **Gallons** input, (6) side-by-side auto-linked **$/gal** and **Total $** inputs, (7) collapsible **More details** panel (collapsed by default) containing **Fuel Grade**, **Station**, and **Notes**, (8) **Live Estimate Preview** caption (`Est. MPG: —` / `Est. XX.X MPG · $0.XX/mi`), and (9) primary **Save Fill-Up** button that persists atomically, shows a saved-MPG confirmation banner, refreshes the top strip/hint, and resets + re-collapses the form.
- **`DashboardTabView` (`REQ-2.4.1`):** Displays all active vehicles, collecting each vehicle's fuel data into its own Material card headed by the vehicle's **Nickname** (Last MPG + delta vs. average, Overall/Recent-5/Best/Worst MPG, Average `$/mi` & `$/gal`, and Totals).
- **`HistoryTabView` + `FillUpListAdapter` + `EditFillUpDialog` (`REQ-2.3.3`):** Month/Year sectioned `ListView`/`RecyclerView` reusing `item_section_header.xml` and `item_list_row.xml` with `≥ 48dp` touch targets, tap-to-edit modal dialog, and delete confirmation.
- **`TrendsTabView` + `TrendChartView` (`REQ-2.4.2`):** Horizontal vehicle filter bar (**All** + one highlighted button per active vehicle **Nickname**), metric toggle (**MPG**, **$/gal**, **$/mi**), window selector (**Last 10**, **Last 25**, **This Year**, **All Time**), and a custom Canvas `TrendChartView` that overlays all plottable vehicles in distinct colors on a shared date X-axis with a color-coded legend when **All** is selected, or focuses on a single vehicle with its dashed average reference line when filtered (no network or WebView; renders cleanly in Robolectric Native Graphics).
- **`SettingsTabView` + `VehicleEditorDialog` (`REQ-2.2`, `REQ-2.5`, `REQ-2.6.1`):** Vehicle management list (Add, Edit, Archive/Unarchive, Delete with `DialogLifecycleHelper.confirmDelete` fill-up count confirmation), CSV **Export Vehicle CSV** (with picker when >1 vehicle exists) / **Export All Vehicles CSV** / **Import CSV** (with summary & error dialog) buttons wired to SAF launchers in `MainActivity`, Material 3 Theme selector (**System / Light / Dark**), **Keep screen awake** toggle, and **About** (`AboutDialogHelper` loading POM-verified `assets/third_party_notices.txt` off the UI thread via `MPGTrackerApp.runIo`).

### 3.3 Theme & Accessibility
- Centralized `@color/accent` (`#4682B4`), `@color/accent_dark` (`#36648B`), `@color/accent_text` (`#4682B4` light / `#60A5FA` dark for WCAG AA text-on-card contrast), `@color/danger_fg`, and DayNight multi-series chart palette (`@color/chart_series_0`..`5`) in `values/colors.xml` and `values-night/colors.xml`.
- Minimum `48dp` touch targets and WCAG AA contrast across Light and Dark modes.

---

## 4. Verification & CI/CD (`REQ-3.2`, `REQ-3.3`)
- **Core Tests (`:mpg-core`):** JUnit 6 (`6.1.3`) + ArchUnit (`1.5.1`) with fixed `Clock` and `@TempDir`, covering `MpgCalculator` (`BigDecimal` precision, baseline/recomputation, weighted averages, trend windows), `VehicleService`, `FillUpService`, `CsvTransferService` (round-trip, quoting, deduplication, error reporting), and `JsonStore` (`.bak` recovery, `SchemaVersionException`).
- **Android Tests & Mockups (`:android-app`):** Robolectric (`4.18.1`, SDK 34) functional tests covering cold-start on **Log**, quick fill-up save + live preview, vehicle switching, tab navigation, History editing, Trends rendering, CSV SAF hooks, and Settings/About; plus `@GraphicsMode(GraphicsMode.Mode.NATIVE)` `UiMockupTest` generating `1080×2400` PNGs for all 5 tabs in `android-app/build/mockups/`.
- **Coverage, Javadoc & Releases:** JaCoCo (`0.8.14`) aggregates `:mpg-core` + `:android-app` line coverage into `build/reports/coverage-badge.json`; `generateJavadoc` builds unified HTML Javadocs (`build/docs/javadoc/index.html`) with `-Xdoclint:all,-missing` and `-Werror`; `release.yml` enforces `-PrequireReleaseSigning=true` on `v*` tags.
