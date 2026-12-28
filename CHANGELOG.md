<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# Changelog

All notable changes to **MPG Tracker** (`com.gavel.mpgtracker`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses version + build stamping (`<appVersion>+<buildNumber>`).

---

## [Unreleased]
- Physical device acceptance testing (`docs/TEST_PLAN.md`) and `v1.0.0` release.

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
