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

---

## Open Issues

*(No open issues.)*

---

## Resolved Issues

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
