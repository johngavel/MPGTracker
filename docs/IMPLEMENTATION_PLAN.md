<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Implementation Plan

Phased execution plan from environment & signing setup through `:mpg-core` domain logic, `:android-app` Material 3 UI & Canvas charts, device testing, and GitHub Release deployment.

---

## Phase 0 — Environment, Signing & Local Config Setup
**Goal:** Configure project-specific Android signing credentials, local Gradle properties, and the GitHub remote.

### Step 0.1 — Verify Shared Toolchain on Linux
- OpenJDK 21 (`java`, `javac`, `keytool`), `codespell`, `python3`
- Android SDK (`~/Android/Sdk` with `platform-tools`, `platforms;android-34`, `platforms;android-36`, `build-tools;34.0.0`, `build-tools;36.0.0`)

### Step 0.2 — Create Persistent Android Signing Keystore & Local Config Files
1. Generate a dedicated release keystore **outside** the repository:
   ```bash
   mkdir -p ~/.config/mpgtracker-signing
   keytool -genkeypair -v \
     -keystore ~/.config/mpgtracker-signing/release.jks \
     -alias mpgtracker \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Create `local.properties` *(gitignored)*:
   ```properties
   # Copyright (c) 2026 John J. Gavel
   # SPDX-License-Identifier: MIT

   sdk.dir=/home/user/Android/Sdk
   ```
3. Create `keystore.properties` *(gitignored, `chmod 600`)*:
   ```properties
   # Copyright (c) 2026 John J. Gavel
   # SPDX-License-Identifier: MIT

   storeFile=/home/user/.config/mpgtracker-signing/release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=mpgtracker
   keyPassword=YOUR_KEY_PASSWORD
   ```
4. GitHub repository `johngavel/MPGTracker` connected as `origin` (`main` pushed); add Actions secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) before cutting release tags.

---

## Phase 1 — Gradle Skeleton, CI/CD & Specification — **Completed**
- Pinned Gradle `9.6.0` wrapper, AGP `9.5.3`, Spotless, Checkstyle, PMD, SpotBugs, ArchUnit, Android Lint (`warningsAsErrors = true`), `codespell`, JaCoCo `0.8.14` live coverage badge, `./ci.sh`, `./update-deps.sh`, `.github/workflows/ci.yml`, and `.github/workflows/release.yml`.
- Completed domain-specific [REQUIREMENTS.md](REQUIREMENTS.md), [DESIGN.md](DESIGN.md), [TRACEABILITY_MATRIX.md](TRACEABILITY_MATRIX.md), and [TEST_PLAN.md](TEST_PLAN.md).

---

## Phase 2 — `mpg-core` (Domain Models, Calculations, CSV & Persistence) — **Completed**
1. **Domain Models (`com.gavel.mpgtracker.core.model`):** Implement `Vehicle`, `DistanceMode`, `FuelGrade`, `FillUp`, `ComputedFillUp`, `VehicleStats`, `TrendWindow`, `TrendMetric`, `TrendPoint`, `TrendSeries`, and update `AppSettings` (`activeVehicleId`, `lastDistanceMode`). Remove template `SampleItem` / `SampleItemService`.
2. **Calculator (`MpgCalculator`):** Implement `BigDecimal` auto-linked price/total helpers, chronological odometer-delta derivation, baseline detection, live preview estimation, weighted overall/last-5 `VehicleStats`, and windowed `TrendSeries`.
3. **Storage & Services:** Extend `LocalRepository` for `vehicles.json`, `fillups.json`, and `app-settings.json` with atomic `JsonStore` persistence; implement `Clock`-injected `VehicleService` and `FillUpService` (including odometer monotonicity validation and recomputation).
4. **CSV Transfer (`CsvTransferService`):** Implement pure-Java RFC 4180 export (active/all vehicles) and transactional import (auto-vehicle matching/creation, idempotent deduplication, row-level errors).
5. **Core Tests:** Add comprehensive JUnit 6 tests (`MpgCalculatorTest`, `VehicleServiceTest`, `FillUpServiceTest`, `CsvTransferServiceTest`, updated `JsonStoreAndServiceTest`) and verify ArchUnit boundary + `./ci.sh`.

---

## Phase 3 — `android-app` (Material 3 Android Views UI, Charts & Headless Mockups) — **Completed**
1. **5-Tab Shell (`MainActivity`):** Wire **Log** (cold-launch default), **Dashboard**, **History**, **Trends**, and **Settings** tabs, rotation state preservation, and SAF CSV export/import launchers.
2. **Startup Quick-Entry Screen (`LogTabView`):** Implement inline vehicle **Nickname** buttons, compact Last/Avg MPG strip, inline first-vehicle onboarding, Trip/Odometer toggle with previous-odometer hint, Date (`MMM d, yyyy` with calendar picker), Gallons, side-by-side auto-linked `$/gal` & `Total $`, collapsible **More details** (Grade, Station, Notes), live `Est. MPG` caption, and **Save Fill-Up** with confirmation banner + form reset.
3. **Dashboard & History (`DashboardTabView`, `HistoryTabView`, `FillUpListAdapter`, `EditFillUpDialog`):** Implement metric cards, month/year sectioned history list, and tap-to-edit/delete dialog.
4. **Trends & Custom Chart (`TrendsTabView`, `TrendChartView`):** Implement offline native Canvas line chart with dashed average line, metric toggle (`MPG` / `$/gal` / `$/mi`), and window chips (`Last 10`, `Last 25`, `This Year`, `All Time`).
5. **Settings & Vehicles (`SettingsTabView`, `VehicleEditorDialog`):** Implement vehicle list CRUD (Add/Edit/Archive/Delete with fill-up count confirmation), CSV export/import triggers, theme selector, wake lock, and About/Diagnostic Logs.
6. **Android Tests & Mockups:** Expand `MainActivityTest` and `UiMockupTest` to cover all 5 tabs and verify `1080×2400` PNG mockups under `android-app/build/mockups/` via `./ci.sh`.

---

## Phase 4 — Physical Device Acceptance & Release
- Execute [TEST_PLAN.md](TEST_PLAN.md) on a physical Android device.
- Update `gradle.properties` (`appVersion`, `versionCode`) and `CHANGELOG.md`, commit, push, and tag `v1.0.0` to publish a signed APK via `.github/workflows/release.yml`.
- *(Optional)* Publish `.aab` to Google Play Store per [PLAY_STORE_RELEASE.md](PLAY_STORE_RELEASE.md).
