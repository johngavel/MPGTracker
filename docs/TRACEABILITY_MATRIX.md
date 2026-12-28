<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Requirements, Design, Code & Test Traceability Matrix

> Status: **Design Approved (`v0.1.0` — Implementation Planned)** — Traces functional and non-functional requirements (`REQ-*`) in [REQUIREMENTS.md](REQUIREMENTS.md) through [DESIGN.md](DESIGN.md) to pure-Java `:mpg-core`, Android Views `:android-app`, automated tests, and physical device checks in [TEST_PLAN.md](TEST_PLAN.md).

---

## 1. Automated Verification Summary

- **Module Boundary (ArchUnit):** `ModuleBoundaryTest.appCore_mustRemainPureJava_withoutUiOrAndroidDependencies()` guarantees `:mpg-core` has zero UI or Android imports.
- **Static Analysis, Compiler Warnings & Lint:** `./ci.sh` enforces `codespell`, MIT copyright headers, Spotless `8.12.0`, Checkstyle `14.5.0`, PMD `7.8.0`, SpotBugs `6.5.15`, `-Xlint:deprecation` / `-Xlint:unchecked` / `-Werror`, `:android-app:lint` (`warningsAsErrors = true`), complete HTML Javadoc generation, and JaCoCo `0.8.14` coverage badge generation.
- **Headless Visual Mockups:** `UiMockupTest` renders `1080×2400` PNG layout previews for all 5 tabs under `android-app/build/mockups/`.

---

## 2. Requirements → Design → Code → Test Traceability Matrix

| Requirement ID / Feature | Design Reference ([DESIGN.md](DESIGN.md)) | Planned / Implemented Components (`mpg-core` & `android-app`) | Automated Tests | Device Check ([TEST_PLAN.md](TEST_PLAN.md)) |
| :--- | :--- | :--- | :--- | :--- |
| **REQ-2.1.1 Startup Quick-Entry Shell, Vehicle Switcher & Tabs** | `§1`, `§3.1`, `§3.2` | `MainActivity`, `LogTabView`, `activity_main.xml`, `bottom_nav_menu.xml`, `AppSettings` | `MainActivityTest` (cold start on Log, 5-tab cycling, rotation preservation, vehicle switching), `UiMockupTest` | `§2` Launch, Startup Log & Rotation |
| **REQ-2.2.1 Multi-Vehicle CRUD** | `§2.1`, `§2.3`, `§3.2` | `Vehicle`, `VehicleService`, `SettingsTabView`, `VehicleEditorDialog` | `VehicleServiceTest` (add/edit/archive/unarchive/delete validation) | `§3.1` Multi-Vehicle Management |
| **REQ-2.2.2 Active Vehicle Selection & Safe Deletion** | `§2.3`, `§3.1`, `§3.2` | `VehicleService`, `MainActivity`, `SettingsTabView` | `VehicleServiceTest` (active fallback on archive/delete), `MainActivityTest` | `§3.1` Active Switcher & Delete Confirm |
| **REQ-2.3.1 Startup Quick-Entry Screen & Fill-Up Editing** | `§2.2`, `§3.2` | `LogTabView`, `EditFillUpDialog`, `FillUp`, `DistanceMode`, `FuelGrade`, `FillUpService` | `FillUpServiceTest`, `MainActivityTest` (quick entry, auto-linked cost, collapsible details, live preview, reset) | `§3.2` Quick Fill-Up Entry & Live Preview |
| **REQ-2.3.2 MPG, Cost Calculations & Validation Rules** | `§2.2`, `§2.3` | `MpgCalculator`, `ComputedFillUp`, `FillUpService`, `ValidationUtils` | `MpgCalculatorTest`, `FillUpServiceTest` (baseline, odometer monotonicity, out-of-order edit/delete recompute) | `§3.2` Odometer/Trip & Recompute Checks |
| **REQ-2.3.3 Sectioned Fill-Up History List** | `§3.2` | `HistoryTabView`, `FillUpListAdapter`, `item_section_header.xml`, `item_list_row.xml` | `MainActivityTest`, `UiMockupTest` | `§3.2` History Grouping & Edit/Delete |
| **REQ-2.3.4 Input Value Scope, Precision & Formatting** | `§2.2`, `§3.2` | `AppConstants`, `ValidationUtils`, `MpgCalculator`, `LogTabView`, `EditFillUpDialog` | `MpgCalculatorTest` (`XX.XX9` auto-9, bounds), `FillUpServiceTest`, `VehicleServiceTest` | `§3.2` Input Bounds & `XX.XX9` Check |
| **REQ-2.4.1 Dashboard Summary Metrics** | `§2.1`, `§2.2`, `§3.2` | `VehicleStats`, `MpgCalculator`, `DashboardTabView` | `MpgCalculatorTest` (weighted overall/last-5 MPG, delta, min/max, totals), `UiMockupTest` | `§3.3` Dashboard Analytics |
| **REQ-2.4.2 Offline MPG & Cost Trend Charts** | `§2.1`, `§2.2`, `§3.2` | `TrendWindow`, `TrendMetric`, `TrendSeries`, `TrendsTabView`, `TrendChartView` | `MpgCalculatorTest` (window slicing & series stats), `UiMockupTest` (headless Canvas chart PNG) | `§3.3` Trends Chart & Filters |
| **REQ-2.5.1 Offline CSV Export (SAF)** | `§2.3`, `§3.2` | `CsvTransferService`, `MainActivity` (SAF create document), `SettingsTabView` | `CsvTransferServiceTest` (RFC 4180 quoting, active vs. all vehicles) | `§3.4` Offline CSV Export & Import |
| **REQ-2.5.2 Offline CSV Import (SAF)** | `§2.3`, `§3.2` | `CsvTransferService`, `CsvImportResult`, `MainActivity` (SAF open document) | `CsvTransferServiceTest` (round-trip, auto-vehicle creation, idempotent dedup, row errors) | `§3.4` Offline CSV Export & Import |
| **REQ-2.6.1 Theme, Wake Lock & Diagnostic Logs** | `§1`, `§3.2`, `§3.3` | `AppSettings`, `ThemeMode`, `MPGTrackerApp`, `DiagnosticLogManager`, `SettingsTabView` | `MainActivityTest.aboutMenuOpensDialogWithDiagnosticLogs`, `UiMockupTest` | `§2` Theme, Wake Lock & Diagnostics |
| **REQ-3.1 Reliability, Privacy & Persistence** | `§2.3` | `SchemaEnvelope`, `SchemaVersionException`, `JsonStore`, `LocalRepository`, `backup_rules.xml`, `data_extraction_rules.xml` | `JsonStoreAndServiceTest` (`.tmp`/`.bak` recovery, future schema rejection) | `§3.5` Airplane Mode & Process-Death Persistence |
| **REQ-3.2 Code Quality, Testing, Javadoc & Accessibility** | `§4` | `BuildInfo`, `build.gradle`, `config/*`, `ci.sh`, `.github/workflows/ci.yml` | `BuildInfoTest`, `ModuleBoundaryTest`, `UiMockupTest`, `./ci.sh` | `§1` Prerequisites & Clean Build |
| **REQ-3.3 Calculation Precision & Determinism** | `§2.2`, `§4` | `MpgCalculator` (`BigDecimal`, `RoundingMode.HALF_UP`), `Clock`-injected services | `MpgCalculatorTest`, `FillUpServiceTest`, `VehicleServiceTest` | `§3.2` Exact Rounding Spot Check |
