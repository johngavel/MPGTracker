<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# Changelog

All notable changes to **MPG Tracker** (`com.gavel.mpgtracker`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses version + build stamping (`<appVersion>+<buildNumber>`).

---

## [Unreleased]
- Physical device acceptance testing (`docs/TEST_PLAN.md`) and `v1.0.0` release.

---

## [0.1.0-rc.4] — 2026-12-30

### Fixed & Improved (`BUG-033` – `BUG-042`)
- **Third-Party Licenses (`BUG-042`):** Added [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) (linked from `README.md`) and bundled `assets/third_party_licenses.txt` listing Google Gson `2.15.0`, AndroidX AppCompat `1.8.0`, Material Components `1.14.0`, and the full Apache License 2.0 text, accessible offline via **Open-Source Licenses** in the **About** dialog.
- **Core, Log & Rotation (`BUG-035`, `BUG-036`, `BUG-037`):** Updated `FillUpService.previewFillUp` to use `odometerPrecedingDate`; fixed clearing one of two fuel inputs so the remaining input is preserved and re-derived cleanly (`LogFormState.onFuelFieldEdited`); preserved fuel edit order across screen rotations.
- **Dark Mode, About & Accessibility (`BUG-038`, `BUG-039`, `BUG-040`, `BUG-041`):** Added DayNight `@color/accent_text` (`#60A5FA` in Dark mode) for WCAG AA text-on-card contrast while keeping `#4682B4` on filled buttons; colored Log validation errors with `@color/danger_fg`; removed diagnostic logs from the user-facing **About** dialog (while keeping `Clock`-injected internal logging); badged archived vehicles `(Archived)` in the **Export Vehicle CSV** picker; localized Dashboard delta strings; added TalkBack `contentDescription` on `TrendChartView` and Date picker; expanded `UiMockupTest` to capture Dark-mode mockups for all 5 tabs.
- **Documentation & Versioning (`BUG-033`, `BUG-034`):** Synced `REQUIREMENTS.md`, `DESIGN.md`, `TRACEABILITY_MATRIX.md`, `TEST_PLAN.md`, `TODO.md`, `README.md`, and `BUGS.md`, and bumped `versionCode` to `4`.

---

## [0.1.0-rc.3] — 2026-12-29

### Fixed & Improved (`BUG-021` – `BUG-032`)
- **Core, Analytics & CSV:** Switched Trends `averageValue` to weighted totals across the selected window so **All Time** matches Dashboard **Overall Average** (`BUG-027`); added `MpgCalculator.odometerPrecedingDate` / `FillUpService.odometerPrecedingDate` for accurate backdated `ODOMETER` live previews (`BUG-026`); auto-selected the first non-archived vehicle when importing CSV into an empty store while keeping matched archived vehicles archived (`BUG-028`); cleaned up unused `AppConstants.MAX_TITLE_LENGTH` and service `Clock` Javadocs (`BUG-022`).
- **Log, Dialogs & State:** Saved/restored `exportAllMode` and `exportVehicleId` across activity recreation and sanitized CSV export filename slugs (`BUG-023`, `BUG-028`); seeded `EditFillUpDialog` fuel sync so single-field edits update cleanly, kept `EditFillUpDialog` and `VehicleEditorDialog` open on validation errors, and standardized dialog inputs (`BUG-024`); injected `MPGTrackerApp.clock()` / `today()` for UI default dates (`BUG-029`).
- **Dashboard, Trends & Settings Polish:** Added `"Last Fill-Up"` caption, 1-decimal displayed MPG delta, `/mi` unit on `Avg Cost / Mile`, and baseline-only card state (`BUG-025`, `BUG-031`); added DayNight `chart_series_0` (`#60A5FA` in Dark mode) and flush-aligned Trends metric/window button rows (`BUG-030`); improved Settings vehicle list hierarchy, flush-left action buttons, destructive `Delete` tint, and row dividers (`BUG-032`).
- **Documentation & Versioning:** Synced `REQUIREMENTS.md`, `DESIGN.md`, `TEST_PLAN.md`, `IMPLEMENTATION_PLAN.md`, `README.md`, and `BUGS.md` (`BUG-021`, `BUG-022`), and bumped `versionCode` to `3`.

---

## [0.1.0-rc.2] — 2026-12-29

### Fixed & Improved (`BUG-001` – `BUG-020`)
- **Log & History UX:** Moved the Date field right under Trip/Odometer with `MMM d, yyyy` display (`Dec 29, 2026`), trailing calendar icon (`ic_calendar`), and native `DatePickerDialog` (`BUG-001`, `BUG-018`); added `InputFilter` precision/length bounds matching `REQ-2.3.4` across Log, Edit Fill-Up, and Vehicle dialogs (`BUG-002`); upgraded `EditFillUpDialog` with Fuel Grade editing and 3-way cost sync (`BUG-003`); cleared stale derived fuel fields when an edited field is cleared (`BUG-015`); hid saved status banner on vehicle switch or typing (`BUG-016`); preserved Log draft and Trends filters across screen rotations (`BUG-010`).
- **Core, CSV & Persistence:** Switched runtime dates/year filters to local device timezone via `Clock.systemDefaultZone()` and `LocalDate.now(clock)` (`BUG-004`); enforced case-insensitive unique vehicle nicknames across all vehicles including archived (`BUG-005`); caught `DateTimeParseException` cleanly in CSV import (`BUG-014`); added single-read batch `FillUpService.statsByVehicle()` and `trendsByVehicle(...)` (`BUG-011`); removed unused `lastActiveTabIndex` from `AppSettings` (`BUG-009`); switched `UiHelper.formatMiles` to pure `BigDecimal.toPlainString()` (`BUG-017`).
- **Settings, Trends & Brand Identity:** Renamed CSV export to **Export Vehicle CSV** with a vehicle picker when multiple vehicles exist and upgraded CSV import summary/errors to a readable dialog (`BUG-007`); replaced hardcoded Trends chart colors with WCAG AA DayNight color resources and compacted multi-vehicle legend items to single lines (`BUG-013`, `BUG-020`); replaced the generic template emblem and adaptive launcher icons with a crisp fuel pump vector (`BUG-019`).
- **Tests & Documentation:** Expanded `MainActivityTest` interaction coverage (`BUG-012`), added Dark-mode `UiMockupTest` captures (`tab_log_dark.png`, `tab_trends_dark.png`), updated `REQUIREMENTS.md`, `DESIGN.md`, `TRACEABILITY_MATRIX.md`, `TODO.md`, and `BUGS.md` (`BUG-006`, `BUG-008`), and bumped `versionCode` to `2`.

---

## [0.1.0-rc.1] — 2026-12-28

### Added
- **Multi-Vehicle Core (`:mpg-core`):** Immutable domain models (`Vehicle` with primary `nickname`, `FillUp`, `DistanceMode`, `FuelGrade`, `ComputedFillUp`, `VehicleStats`, `TrendSeries`), `BigDecimal` `MpgCalculator` and `TrendAnalytics`, `XX.XX9` auto-9 price normalization, 3-way fuel auto-derivation (`Gallons`, `$/gal`, `Total $`), running odometer advancement on `TRIP` entries, `Clock`-injected `VehicleService` and `FillUpService`, atomic `LocalRepository` storage, and offline RFC 4180 `CsvTransferService` (export & idempotent transactional import).
- **5-Tab Material 3 Android UI (`:android-app`):**
  - **Log (startup default):** Single-select highlighted vehicle nickname buttons, **Trip** default / **Odometer** secondary, 3-way auto-derived fuel fields, collapsible **More details** (Date, Fuel Grade, Station, Notes), subtle live `Est. MPG` caption, and atomic save with confirmation + reset.
  - **Dashboard:** Dedicated summary cards for every active vehicle (Last MPG + delta, Overall/Recent-5/Best/Worst MPG, avg `$/mi` & `$/gal`, and totals).
  - **History:** Direct vehicle nickname buttons above Month/Year sectioned fill-ups with tap-to-edit and delete confirmation.
  - **Trends:** Highlighted **All** + per-vehicle filter bar, **MPG / `$/gal` / `$/mi`** and **Last 10 / Last 25 / This Year / All Time** filters, and a custom offline Canvas chart overlaying all vehicles in distinct colors on a shared date timeline (or focusing on a single vehicle with dashed average line).
  - **Settings:** Multi-vehicle CRUD/archive/delete confirmation, Android SAF offline CSV export/import, DayNight theme, wake lock, and About & Diagnostic Logs.
- **Verification:** Expanded JUnit 6, ArchUnit, Robolectric SDK 34, and headless `1080×2400` PNG `UiMockupTest` coverage across all 5 tabs.

---

## [0.1.0] — 2026-12-27

### Added
- **Phase 1 — Gradle Skeleton & CI/CD:** Gradle `9.6.0` + AGP `9.5.3` wrapper, Spotless (MIT headers + Google Java Format), Checkstyle, PMD, SpotBugs, ArchUnit boundary verification, Android Lint (`warningsAsErrors = true`), `codespell`, JaCoCo `0.8.14` + live coverage badge JSON, `./ci.sh`, `./update-deps.sh`, and GitHub Actions CI/Release workflows.
