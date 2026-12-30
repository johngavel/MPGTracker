<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — TODO & Change Tracker

Local task list and backlog for the **MPG Tracker** Android project.

## Phase 0 — Setup & GitHub Initialization
- [x] Initialize `MPGTracker` from `ProjectTemplate` (`com.gavel.mpgtracker`, `:mpg-core`, registered in `repository.sh`).
- [x] Connect GitHub remote (`git@github.com:johngavel/MPGTracker.git`) and push initial `main` commit.
- [x] Generate persistent Android signing keystore (`~/.config/mpgtracker-signing/release.jks`) and create gitignored `keystore.properties` (`chmod 600`).
- [x] Configure GitHub Actions signing secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).

## Phase 1 — Gradle Skeleton, CI/CD & Specification
- [x] Verify Gradle 9.6.0 multi-module build (`:mpg-core` + `:android-app`), Spotless, Checkstyle, PMD, SpotBugs, ArchUnit, Android Lint, `codespell`, Javadoc, JaCoCo coverage badge, and `./ci.sh`.
- [x] Finalize `docs/REQUIREMENTS.md`, `docs/DESIGN.md`, `docs/TRACEABILITY_MATRIX.md`, `docs/IMPLEMENTATION_PLAN.md`, and `docs/TEST_PLAN.md` for MPG Tracker v1.

## Phase 2 — Domain Core (`mpg-core`)
- [x] Implement domain models (`Vehicle`, `FillUp`, `DistanceMode`, `FuelGrade`, `ComputedFillUp`, `VehicleStats`, `TrendSeries`, updated `AppSettings`). *(Starter `SampleItem` kept until Phase 3 replaces starter tabs.)*
- [x] Implement `MpgCalculator` and `TrendAnalytics` (`BigDecimal` precision, `XX.XX9` auto-9 normalization, odometer/trip delta, baseline handling, live preview, weighted averages, trend series).
- [x] Extend `LocalRepository` (`vehicles.json`, `fillups.json`, `app-settings.json`) and implement `Clock`-injected `VehicleService` and `FillUpService`.
- [x] Implement `CsvCodec` and `CsvTransferService` (RFC 4180 export and transactional import with deduplication and row-level errors).
- [x] Write JUnit 6 unit tests (`MpgCalculatorTest`, `VehicleServiceTest`, `FillUpServiceTest`, `CsvTransferServiceTest`, `JsonStoreAndServiceTest`) and pass `./ci.sh`.

## Phase 3 — Android Views UI (`android-app`)
- [x] Implement 5-tab `MainActivity` shell (**Log** cold-start default, **Dashboard**, **History**, **Trends**, **Settings**), inline vehicle buttons, and SAF CSV launchers.
- [x] Implement startup `LogTabView` (Last/Avg MPG strip, inline first-vehicle prompt, Odometer/Trip + hint, Gallons, auto-linked `$/gal` & `Total $`, collapsible More details, live MPG preview, Save + reset).
- [x] Implement `DashboardTabView`, `HistoryTabView` + `FillUpListAdapter` + `EditFillUpDialog`.
- [x] Implement `TrendsTabView` + custom Canvas `TrendChartView` (MPG / `$/gal` / `$/mi` + window filters).
- [x] Implement `SettingsTabView` + `VehicleEditorDialog` (vehicle CRUD/archive/delete confirmation, CSV export/import, theme, wake lock, diagnostics).
- [x] Expand `MainActivityTest` and `UiMockupTest` to cover all 5 tabs and verify `android-app/build/mockups/*.png` via `./ci.sh`.
- [x] Update `docs/TRACEABILITY_MATRIX.md` statuses and remove starter `SampleItem` files.

## Phase 4 — Release & Polish
- [x] Complete comprehensive Requirements, Design, Code, and UI reviews; resolve `BUG-001` through `BUG-042` and publish `v0.1.0-rc.4` test release.
- [ ] Execute [TEST_PLAN.md](TEST_PLAN.md) on a physical Android device.
- [ ] Bump `appVersion` / `versionCode` in `gradle.properties`, update `CHANGELOG.md`, and cut a `v1.0.0` tag via `.github/workflows/release.yml`.
- [ ] *(Optional)* Publish `.aab` to Google Play Store per [PLAY_STORE_RELEASE.md](PLAY_STORE_RELEASE.md).
