<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Bugs & Issues Tracker

Local tracker for bugs, regressions, and UI/UX issues found during development, requirements/design audits, and physical device testing (`docs/TEST_PLAN.md`) for **MPG Tracker** (`com.gavel.mpgtracker`).

---

## Conventions

- **Severity:**
  - `Critical` — Crash, data loss, or corrupt persistence/backup
  - `High` — Broken core workflow or incorrect domain math/rules
  - `Medium` — Degraded UX or layout issue with a workaround
  - `Low` — Minor visual polish, wording, or edge-case annoyance
- **Status:** `Open` | `In Progress` | `Fixed (Unverified)` | `Verified` | `Won't Fix`
- **Area:** `Log` | `Dashboard` | `History` | `Trends` | `Settings` | `Core / Persistence` | `Build / CI` | `Requirements / Spec` | `Design / Architecture`

---

## Summary

| ID | Status | Severity | Area | Summary | Found In | Fixed In |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **BUG-001** | Verified | Medium | Log | Date field in More details is blank and requires manual typing instead of defaulting to today with a calendar picker | `v0.1.0-rc.1` | `v0.1.0-rc.2` |
| **BUG-002** | Verified | Medium | Log | Missing UI `InputFilter` bounds on numeric/text fields (`REQ-2.3.4`) | `main` | `v0.1.0-rc.2` |
| **BUG-003** | Verified | Medium | History | `EditFillUpDialog` lacks Fuel Grade selector, 3-way cost auto-derivation, and throws if `$/gal` is blanked | `main` | `v0.1.0-rc.2` |
| **BUG-004** | Verified | High | Core / Persistence | Timezone mismatch: `MPGTrackerApp` uses `Clock.systemUTC()` / `ZoneOffset.UTC` while UI uses local `LocalDate.now()` | `main` | `v0.1.0-rc.2` |
| **BUG-005** | Verified | Medium | Settings | `VehicleService` allows duplicate vehicle nicknames (case-insensitive) | `main` | `v0.1.0-rc.2` |
| **BUG-006** | Verified | Low | Requirements / Spec | Minor wording drift in `docs/REQUIREMENTS.md` (`REQ-2.1.1`, `REQ-2.2.2`, `REQ-2.3.1`) | `main` | `v0.1.0-rc.2` |
| **BUG-007** | Verified | Medium | Settings | "Export Active Vehicle CSV" lacks vehicle clarity; CSV import errors only show in a brief `Toast` | `main` | `v0.1.0-rc.2` |
| **BUG-008** | Verified | Low | Design / Architecture | `docs/DESIGN.md` has stale references to removed global vehicle switcher and omits extracted helper classes | `main` | `v0.1.0-rc.2` |
| **BUG-009** | Verified | Low | Core / Persistence | Dead legacy `lastActiveTabIndex` field remains in `AppSettings` JSON schema | `main` | `v0.1.0-rc.2` |
| **BUG-010** | Verified | Medium | Log | Screen rotation resets in-progress `LogTabView` form inputs and `TrendsTabView` filter state | `main` | `v0.1.0-rc.2` |
| **BUG-011** | Verified | Low | Core / Persistence | `DashboardTabView` and `TrendsTabView` re-read `fillups.json` from disk once per vehicle on every render | `main` | `v0.1.0-rc.2` |
| **BUG-012** | Verified | Medium | Build / CI | `MainActivityTest` lacks interaction tests traced in `TRACEABILITY_MATRIX.md` | `main` | `v0.1.0-rc.2` |
| **BUG-013** | Verified | Medium | Trends | Hardcoded `TrendsTabView.EXTRA_PALETTE` dark hues fail WCAG AA contrast against dark-mode `card_bg` | `main` | `v0.1.0-rc.2` |
| **BUG-014** | Verified | High | Core / Persistence | `CsvTransferService.importCsv` does not catch `DateTimeParseException` on malformed CSV dates | `main` | `v0.1.0-rc.2` |
| **BUG-015** | Verified | Medium | Log | Clearing one of the 2 edited fuel fields leaves a stale auto-derived value in the 3rd field | `main` | `v0.1.0-rc.2` |
| **BUG-016** | Verified | Low | Log | Saved confirmation banner (`statusBanner`) persists across vehicle switches and while typing | `main` | `v0.1.0-rc.2` |
| **BUG-017** | Verified | Low | Core / Persistence | `UiHelper.formatMiles` converts `BigDecimal` through `doubleValue()` instead of pure `toPlainString()` | `main` | `v0.1.0-rc.2` |
| **BUG-018** | Verified | Low | Log | Date field lacks a visual calendar/picker affordance icon | `main` | `v0.1.0-rc.2` |
| **BUG-019** | Verified | Low | Log | Top-left toolbar emblem (`ic_brand_emblem`) and launcher foreground still use the generic template list icon | `main` | `v0.1.0-rc.2` |
| **BUG-020** | Verified | Low | Trends | Multi-vehicle legend lines wrap mid-parenthesis due to repeating units 3 times | `main` | `v0.1.0-rc.2` |
| **BUG-021** | Verified | Medium | Requirements / Spec | Stale workflow descriptions in `docs/TEST_PLAN.md` and `README.md` reference removed global vehicle switcher, Date inside More details, and "Export active vehicle" | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-022** | Verified | Low | Design / Architecture | Minor doc/code drift (`DESIGN.md` cites `settings.json` vs `app-settings.json` & "2 or 3 decimal places" for `costPerMile`; `IMPLEMENTATION_PLAN.md` stale; service Javadocs say "UTC clock"; dead `AppConstants.MAX_TITLE_LENGTH`) | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-023** | Verified | High | Settings | `MainActivity` does not persist `exportAllMode` / `exportVehicleId` in `onSaveInstanceState`, risking exporting the wrong vehicle if Android recreates the activity during SAF document creation | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-024** | Verified | Medium | History | `EditFillUpDialog` ignores single-field fuel edits (`edited[]` starts at `{-1, -1}`), auto-dismisses on validation error (losing edits) in both `EditFillUpDialog` and `VehicleEditorDialog`, and omits `48dp` `minHeight`/theme colors on dialog inputs | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-025** | Verified | Medium | Dashboard | Baseline-only vehicle (`fillUpCount == 1`, `trackedFillUpCount == 0`) displays a large `— MPG` hero and all-dash grid instead of a clean baseline status message | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-026** | Verified | Medium | Log | Live MPG preview for backdated `ODOMETER` fill-ups compares against `latestOdometerForVehicle` instead of the odometer preceding the selected date | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-027** | Verified | Medium | Trends | `TrendAnalytics.buildTrendSeries` computes `averageValue` as an unweighted mean of points instead of a distance/gallon-weighted average, causing **All Time** Trends `Avg` to disagree with Dashboard **Overall Average** | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-028** | Verified | Low | Core / Persistence | `MainActivity.startSingleVehicleExport` creates malformed filenames for punctuation/non-ASCII nicknames, and `CsvTransferService.importCsv` into an empty store leaves `AppSettings.activeVehicleId` null | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-029** | Verified | Low | Core / Persistence | `LogFormState` and `LogFormWidgets` call `LocalDate.now()` directly instead of using the injected `Clock` (`REQ-2.3.1`, `REQ-3.3`) | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-030** | Verified | Medium | Trends | Dark-mode Trends series 0 uses `@color/accent` (`#4682B4`, `3.55:1` contrast against dark `card_bg` `#26292E`, failing WCAG AA 4.5:1 for 12sp legend text) instead of a DayNight `chart_series_0`; trailing `rightMargin` misaligns metric/window button rows with chart card | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-031** | Verified | Low | Dashboard | Dashboard hero MPG (`34.9 MPG`) lacks a "Last Fill-Up" label above it, and `Avg Cost / Mile` displays `$0.10` without the `/mi` unit specified in `REQ-2.3.4` | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-032** | Verified | Low | Settings | Settings vehicle list uses regular 14sp nicknames weaker than the bold uppercase `EDIT / ARCHIVE / DELETE` buttons below, indents action buttons via `borderlessButtonStyle`, lacks destructive styling for `DELETE`, and lacks dividers between vehicles | `v0.1.0-rc.2` | `v0.1.0-rc.3` |
| **BUG-033** | Verified | Low | Requirements / Spec | Minor spec/tracker omissions (`REQUIREMENTS.md` omits locked `DistanceMode` on edit & 1-decimal Dashboard delta/baseline card; `TODO.md` still cites `settings.json`, "active vehicle switcher", and `v0.1.0-rc.2`) | `v0.1.0-rc.3` | `v0.1.0-rc.4` |
| **BUG-034** | Verified | Low | Design / Architecture | `docs/DESIGN.md` omits `chart_series_0`, `danger_fg`, and `FillUpService.odometerPrecedingDate` | `v0.1.0-rc.3` | `v0.1.0-rc.4` |
| **BUG-035** | Verified | High | Log | Clearing one of two entered fuel fields and then typing into the 3rd field wipes out the remaining valid fuel input instead of deriving the cleared field | `v0.1.0-rc.3` | `v0.1.0-rc.4` |
| **BUG-036** | Verified | Medium | Log | Screen rotation does not preserve `lastEditedField` / `secondLastEditedField` in `LogTabView`, leaving `Total $` stale if the user edits a fuel field after rotating | `v0.1.0-rc.3` | `v0.1.0-rc.4` |
| **BUG-037** | Verified | Medium | Core / Persistence | `FillUpService.previewFillUp(FillUpDraft)` still uses `latestOdometerForVehicle` instead of `odometerPrecedingDate(vehicleId, draft.date())` | `v0.1.0-rc.3` | `v0.1.0-rc.4` |
| **BUG-038** | Verified | Low | Log | `LogTabView` validation errors render in neutral `text_primary` instead of `danger_fg`; `DiagnosticLogManager` calls `Instant.now()` directly instead of using injected `Clock` | `v0.1.0-rc.3` | `v0.1.0-rc.4` |
| **BUG-039** | Verified | Low | Settings | Export Vehicle CSV picker omits `(Archived)` badge on archived vehicles; `UiHelper.formatDisplayedMpgDelta` hardcodes `" MPG vs avg"` instead of a string resource | `v0.1.0-rc.3` | `v0.1.0-rc.4` |
| **BUG-040** | Verified | Medium | Trends | Dark-mode text-on-card `@color/accent` (`#4682B4`, `3.55:1` on `#26292E`) fails WCAG AA `4.5:1` on `More details`, active `Est. MPG`, Settings `EDIT`/`ARCHIVE`, and outlined CSV buttons; `UiMockupTest` omits Dark-mode captures for Dashboard, History, and Settings | `v0.1.0-rc.3` | `v0.1.0-rc.4` |
| **BUG-041** | Verified | Low | Trends | Custom Canvas `TrendChartView` has no TalkBack `contentDescription`, and populated Date picker field lacks an accessibility hint indicating tap opens a calendar | `v0.1.0-rc.3` | `v0.1.0-rc.4` |
| **BUG-042** | Verified | Medium | Settings | Missing `THIRD_PARTY_LICENSES.md` and in-app Open-Source Licenses viewer in About for bundled Apache 2.0 libraries (Gson, AndroidX AppCompat, Material Components) | `v0.1.0-rc.3` | `v0.1.0-rc.4` |

---

## Open Issues

*(No open issues.)*

---

## Resolved Issues

### BUG-042 — Add `THIRD_PARTY_LICENSES.md` and an offline Open-Source Licenses viewer in About
- **Status:** Verified | **Severity:** Medium | **Area:** Settings | **Fixed In:** `v0.1.0-rc.4`
- **Resolution:** Added `THIRD_PARTY_LICENSES.md` (linked from `README.md`) and bundled `assets/third_party_licenses.txt` with Gson 2.15.0, AndroidX AppCompat 1.8.0, Material Components 1.14.0, and full Apache License 2.0 text, wired to `MainActivity.showLicensesDialog()` from the **About** dialog and verified in `MainActivityTest`.

### BUG-033 — Minor spec and backlog omissions in `REQUIREMENTS.md` and `TODO.md`
- **Status:** Verified | **Severity:** Low | **Area:** Requirements / Spec | **Fixed In:** `v0.1.0-rc.4`
- **Resolution:** Updated `REQUIREMENTS.md` (`REQ-2.3.1`, `REQ-2.4.1`, `REQ-2.5.1`, `REQ-2.6.1`) and synced `TODO.md` (`app-settings.json`, inline vehicle buttons, `v0.1.0-rc.3`).

### BUG-034 — `docs/DESIGN.md` omits `chart_series_0`, `danger_fg`, and `odometerPrecedingDate`
- **Status:** Verified | **Severity:** Low | **Area:** Design / Architecture | **Fixed In:** `v0.1.0-rc.4`
- **Resolution:** Added `odometerPrecedingDate`, `@color/accent_text`, `@color/danger_fg`, and `@color/chart_series_0`..`5` to `docs/DESIGN.md`.

### BUG-035 — Clearing one fuel field and editing the 3rd wipes the remaining valid input
- **Status:** Verified | **Severity:** High | **Area:** Log | **Fixed In:** `v0.1.0-rc.4`
- **Resolution:** Added `LogFormState.onFuelFieldEdited` shared across `LogTabView` and `EditFillUpDialog` so clearing a fuel field clears its slot in `editOrder` without erasing the remaining non-empty input, verified in `MainActivityTest`.

### BUG-036 — Screen rotation does not preserve fuel edit-order tracking in `LogTabView`
- **Status:** Verified | **Severity:** Medium | **Area:** Log | **Fixed In:** `v0.1.0-rc.4`
- **Resolution:** Saved and restored `fuelEditOrder` in `LogFormState` across configuration changes, verified in `MainActivityTest.logTabClearsAndReDerivesFuelAndPreservesEditOrderOnRotation`.

### BUG-037 — `FillUpService.previewFillUp` still uses `latestOdometerForVehicle`
- **Status:** Verified | **Severity:** Medium | **Area:** Core / Persistence | **Fixed In:** `v0.1.0-rc.4`
- **Resolution:** Updated `FillUpService.previewFillUp` to call `odometerPrecedingDate(draft.vehicleId(), draft.date())`, verified in `FillUpServiceTest`.

### BUG-038 — `LogTabView` validation error color, `DiagnosticLogManager` clock, and About dialog
- **Status:** Verified | **Severity:** Low | **Area:** Log | **Fixed In:** `v0.1.0-rc.4`
- **Resolution:** Colored `LogTabView` validation errors with `@color/danger_fg`, injected `Clock` into `DiagnosticLogManager`, and removed diagnostic logs from the user-facing **About** dialog.

### BUG-039 — Export Vehicle CSV picker `(Archived)` badge & hardcoded delta string
- **Status:** Verified | **Severity:** Low | **Area:** Settings | **Fixed In:** `v0.1.0-rc.4`
- **Resolution:** Badged archived vehicles with `(Archived)` in `MainActivity.launchExport` and localized `dashboard_delta_vs_avg` in `UiHelper.formatDisplayedMpgDelta`.

### BUG-040 — Dark-mode text-on-card `@color/accent` contrast (`3.55:1`) & missing Dark mockups
- **Status:** Verified | **Severity:** Medium | **Area:** Trends | **Fixed In:** `v0.1.0-rc.4`
- **Resolution:** Added DayNight `@color/accent_text` (`#4682B4` light / `#60A5FA` dark) for text-on-card controls while keeping `#4682B4` on filled buttons, and expanded `UiMockupTest` to capture Dark-mode mockups for all 5 tabs.

### BUG-041 — Missing TalkBack `contentDescription` on `TrendChartView` and Date picker
- **Status:** Verified | **Severity:** Low | **Area:** Trends | **Fixed In:** `v0.1.0-rc.4`
- **Resolution:** Added localized `contentDescription` updates to `TrendChartView.setSeriesEntries` and `LogFormWidgets.createDatePickerField` / `showDatePicker`.

### BUG-021 — Stale workflow descriptions in `docs/TEST_PLAN.md` and `README.md`
- **Status:** Verified | **Severity:** Medium | **Area:** Requirements / Spec | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Synced `docs/TEST_PLAN.md` and `README.md` with inline vehicle nickname buttons, Date under Trip/Odometer (`MMM d, yyyy` + calendar picker), **Export Vehicle CSV** picker, and CSV import summary dialog.

### BUG-022 — Minor documentation, Javadoc, and constant drift
- **Status:** Verified | **Severity:** Low | **Area:** Design / Architecture | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Fixed `app-settings.json` and 2-decimal `costPerMile` wording in `docs/DESIGN.md`, updated `docs/IMPLEMENTATION_PLAN.md`, updated service `@param clock` Javadocs, and removed unused `AppConstants.MAX_TITLE_LENGTH`.

### BUG-023 — `MainActivity` does not persist SAF export state across activity recreation
- **Status:** Verified | **Severity:** High | **Area:** Settings | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Saved and restored `exportAllMode` and `exportVehicleId` in `MainActivity.onSaveInstanceState` and `onCreate`.

### BUG-024 — `EditFillUpDialog` single-field fuel sync, dialog dismiss-on-error, and input styling
- **Status:** Verified | **Severity:** Medium | **Area:** History | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Seeded `EditFillUpDialog` fuel sync `{FIELD_GALLONS, FIELD_PPG}`, kept `EditFillUpDialog` and `VehicleEditorDialog` open when validation fails so edits are preserved, and used `LogFormWidgets.createTextInput` for 48dp touch targets and DayNight colors.

### BUG-025 — Baseline-only vehicle renders `— MPG` hero and all-dash grid on Dashboard
- **Status:** Verified | **Severity:** Medium | **Area:** Dashboard | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Added explicit `trackedFillUpCount() == 0` handling in `DashboardTabView` displaying `dashboard_baseline_status` plus totals, verified in `MainActivityTest.dashboardDisplaysBaselineStatusWithoutEmptyMpgHero`.

### BUG-026 — Live preview for backdated `ODOMETER` fill-ups uses `latestOdometerForVehicle`
- **Status:** Verified | **Severity:** Medium | **Area:** Log | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Added `MpgCalculator.odometerPrecedingDate` / `FillUpService.odometerPrecedingDate` and refreshed `LogTabView` odometer hints and live preview whenever the Date changes.

### BUG-027 — Trends `averageValue` uses unweighted mean instead of weighted average
- **Status:** Verified | **Severity:** Medium | **Area:** Trends | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Updated `TrendAnalytics.buildTrendSeries` to compute weighted averages (`sum(miles)/sum(gallons)`, `sum(cost)/sum(gallons)`, `sum(cost)/sum(miles)`) across the selected window, verified in `MpgCalculatorTest`.

### BUG-028 — CSV export filename sanitization and empty-store import active vehicle selection
- **Status:** Verified | **Severity:** Low | **Area:** Core / Persistence | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Trimmed/fallback-safe slug generation in `MainActivity.startSingleVehicleExport` and auto-selected the first non-archived vehicle in `CsvTransferService` when importing into an empty store (while keeping matched archived vehicles archived).

### BUG-029 — `LogFormState` and `LogFormWidgets` use `LocalDate.now()` directly instead of injected `Clock`
- **Status:** Verified | **Severity:** Low | **Area:** Core / Persistence | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Exposed `clock()` and `today()` on `MPGTrackerApp` and passed `app.today()` into `LogFormState` and `LogFormWidgets`.

### BUG-030 — Dark-mode Trends series 0 contrast and misaligned filter button row margins
- **Status:** Verified | **Severity:** Medium | **Area:** Trends | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Added DayNight `chart_series_0` (`#4682B4` light / `#60A5FA` dark) in `colors.xml` / `values-night/colors.xml` and removed trailing `rightMargin` on the last button in `TrendsTabView` metric/window rows.

### BUG-031 — Dashboard hero MPG lacks "Last Fill-Up" label and `Avg Cost / Mile` omits `/mi`
- **Status:** Verified | **Severity:** Low | **Area:** Dashboard | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Added `"Last Fill-Up"` caption above the Dashboard hero MPG, computed displayed delta from the 1-decimal displayed MPG values, and appended `/mi` to `Avg Cost / Mile`.

### BUG-032 — Settings vehicle list hierarchy, action alignment, destructive styling, and dividers
- **Status:** Verified | **Severity:** Low | **Area:** Settings | **Fixed In:** `v0.1.0-rc.3`
- **Resolution:** Styled vehicle nicknames at `15sp` bold, aligned row action buttons flush-left with `@color/accent` (`Edit`/`Archive`) and `@color/danger_fg` (`Delete`), and added `1dp` dividers between vehicle rows.

### BUG-001 — Date in More details should default to today and provide a calendar picker
- **Status:** Verified | **Severity:** Medium | **Area:** Log | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Added `LogFormWidgets.createDatePickerField` pre-populating today's date (`MMM d, yyyy` display, ISO `YYYY-MM-DD` storage) and launching Android's native `DatePickerDialog` on tap, placed directly under Trip/Odometer on `LogTabView` and in `EditFillUpDialog`.

### BUG-002 — Missing UI `InputFilter` bounds on numeric and text fields
- **Status:** Verified | **Severity:** Medium | **Area:** Log | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Added `UiHelper.applyMaxLength`, `applyDecimalFilter`, `applyDistanceFilter`, and `applyFuelFilters` across `LogTabView`, `EditFillUpDialog`, and `VehicleEditorDialog`, verified with `MainActivityTest.logTabInputFiltersEnforceDigitScope`.

### BUG-003 — `EditFillUpDialog` lacks Fuel Grade editing and 3-way cost auto-derivation
- **Status:** Verified | **Severity:** Medium | **Area:** History | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Added `FuelGrade` spinner, 3-way fuel auto-derivation, `InputFilter`s, and safe `parseManualPpgOrNull` handling to `EditFillUpDialog`.

### BUG-004 — UTC vs. local timezone mismatch on default dates and `THIS_YEAR` trend filter
- **Status:** Verified | **Severity:** High | **Area:** Core / Persistence | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Switched `MPGTrackerApp` to `Clock.systemDefaultZone()` and replaced `ZoneOffset.UTC` date conversions in `FillUpService` and `CsvTransferService` with `LocalDate.now(clock)`.

### BUG-005 — Duplicate vehicle nicknames allowed (case-insensitive)
- **Status:** Verified | **Severity:** Medium | **Area:** Settings | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Enforced case-insensitive trimmed nickname uniqueness across all vehicles (including archived) in `VehicleService.addVehicle` and `updateVehicle`, with regression tests in `VehicleServiceTest`.

### BUG-006 — Minor wording drift in `docs/REQUIREMENTS.md` after UI refinements
- **Status:** Verified | **Severity:** Low | **Area:** Requirements / Spec | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Updated `REQ-2.1.1`, `REQ-2.2.1`, `REQ-2.2.2`, `REQ-2.3.1`, `REQ-2.5.1`, and `REQ-2.5.2` in `docs/REQUIREMENTS.md` to match the final UX.

### BUG-007 — CSV Export Active Vehicle lacks vehicle clarity and CSV Import summary uses brief `Toast`
- **Status:** Verified | **Severity:** Medium | **Area:** Settings | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Renamed to **Export Vehicle CSV** with a vehicle picker dialog when multiple vehicles exist, and upgraded CSV import reporting in `MainActivity` to a readable `MaterialAlertDialogBuilder` showing counts and row-level errors.

### BUG-008 — Stale architecture details in `docs/DESIGN.md`
- **Status:** Verified | **Severity:** Low | **Area:** Design / Architecture | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Updated `docs/DESIGN.md` and `docs/TRACEABILITY_MATRIX.md` to reflect inline vehicle selection, `TrendAnalytics`, `CsvCodec`, `LogFormWidgets`, `LogFormState`, `UiHelper`, DayNight chart colors, and `CsvImportResult`.

### BUG-009 — Dead legacy `lastActiveTabIndex` field in `AppSettings`
- **Status:** Verified | **Severity:** Low | **Area:** Core / Persistence | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Removed unused `lastActiveTabIndex` and `withLastActiveTabIndex` from `AppSettings`.

### BUG-010 — Screen rotation clears in-progress Log form inputs and Trends filter selections
- **Status:** Verified | **Severity:** Medium | **Area:** Log | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Added `LogFormState` and `saveState`/`restoreState` hooks on `LogTabView` and `TrendsTabView` wired into `MainActivity.onSaveInstanceState`, verified by `MainActivityTest.rotationPreservesSelectedTabAndLogDraft`.

### BUG-011 — Repeated `fillups.json` disk reads per vehicle in Dashboard and Trends renders
- **Status:** Verified | **Severity:** Low | **Area:** Core / Persistence | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Added single-read batch `FillUpService.statsByVehicle()` and `trendsByVehicle(metric, window)` and wired `DashboardTabView` and `TrendsTabView` to use them.

### BUG-012 — `MainActivityTest` missing interaction tests traced in `TRACEABILITY_MATRIX.md`
- **Status:** Verified | **Severity:** Medium | **Area:** Build / CI | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Expanded `MainActivityTest` with Robolectric interaction tests for 3-way fuel derivation, fill-up save/reset, `InputFilter` digit scope, vehicle switching, and rotation state restoration.

### BUG-013 — Dark mode WCAG AA contrast failure in `TrendsTabView` chart color palette
- **Status:** Verified | **Severity:** Medium | **Area:** Trends | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Replaced hardcoded chart hex colors with DayNight resources (`chart_series_1`..`5` in `values/colors.xml` and `values-night/colors.xml`) and added Dark-mode `UiMockupTest` captures (`tab_log_dark.png`, `tab_trends_dark.png`).

### BUG-014 — Uncaught `DateTimeParseException` in `CsvTransferService.importCsv`
- **Status:** Verified | **Severity:** High | **Area:** Core / Persistence | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Caught `DateTimeParseException` alongside `IllegalArgumentException` in `CsvTransferService.processImportRows` and added `CsvTransferServiceTest.csvTransfer_handlesMalformedDateGracefully`.

### BUG-015 — Clearing one fuel input leaves stale auto-derived 3rd value on Log screen
- **Status:** Verified | **Severity:** Medium | **Area:** Log | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Cleared the auto-derived 3rd fuel field in `LogFormWidgets` whenever either of the two edited source fields is cleared or non-positive.

### BUG-016 — Stale `statusBanner` remains visible after switching vehicles or starting a new entry
- **Status:** Verified | **Severity:** Low | **Area:** Log | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Automatically hid `statusBanner` in `LogTabView` on vehicle switch and on user text input.

### BUG-017 — `UiHelper.formatMiles` uses `doubleValue()` instead of pure `BigDecimal.toPlainString()`
- **Status:** Verified | **Severity:** Low | **Area:** Core / Persistence | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Updated `UiHelper.formatMiles` to use pure `BigDecimal.setScale(AppConstants.DISTANCE_SCALE, AppConstants.ROUNDING).toPlainString()`.

### BUG-018 — Date field lacks visual calendar/picker affordance on Log screen
- **Status:** Verified | **Severity:** Low | **Area:** Log | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Added `ic_calendar.xml` vector icon as a trailing drawable on `LogFormWidgets.createDatePickerField`.

### BUG-019 — Generic template brand emblem and launcher icon instead of MPG/fuel emblem
- **Status:** Verified | **Severity:** Low | **Area:** Log | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Replaced `ic_brand_emblem.xml`, `ic_launcher_foreground.xml`, and `ic_launcher_monochrome.xml` with a crisp white fuel pump vector on `@color/accent`.

### BUG-020 — Multi-vehicle Trends legend wraps awkwardly mid-parenthesis
- **Status:** Verified | **Severity:** Low | **Area:** Trends | **Fixed In:** `v0.1.0-rc.2`
- **Resolution:** Compacted `trends_legend_item` to `● %1$s · Avg %2$s (%3$s–%4$s)` so each vehicle legend fits cleanly on a single line.
