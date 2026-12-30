<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Requirements

> Normative functional and non-functional specification for **MPG Tracker** (`com.gavel.mpgtracker`). Requirement IDs (`REQ-*`) map 1:1 to [TRACEABILITY_MATRIX.md](TRACEABILITY_MATRIX.md); live implementation and release status is tracked in [TODO.md](TODO.md) and [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md).

---

## 1. Overview & Goals
- **Problem Statement:** Drivers who want to monitor fuel economy (MPG), fuel spending, and cost per mile across one or more vehicles often face ad-heavy, cloud-gated apps that require accounts or lock data behind proprietary formats. **MPG Tracker** provides a fast, private, offline Android utility for logging fill-ups, tracking MPG and cost trends, and maintaining full ownership of fuel data via CSV.
- **Purpose:** **MPG Tracker** (`com.gavel.mpgtracker`) — an **Android-only**, **100% offline-first** fuel economy tracker written in **Java 21** with **Android Views + Material 3 DayNight**.
- **Main Repository:** GitHub — [https://github.com/johngavel/MPGTracker](https://github.com/johngavel/MPGTracker) (`git@github.com:johngavel/MPGTracker.git`).
- **Goals:**
  - Open directly to a fast, minimal-tap fill-up entry screen ("open app → input data → confirm") while keeping Dashboard, History, Trends, and Settings one tap away.
  - Support multiple vehicles with fast, frictionless fill-up entry using either odometer readings or trip miles.
  - Deliver clear dashboard metrics and offline visual trend charts for MPG and fuel costs.
  - Provide lossless, 100% offline CSV export and import via Android Storage Access Framework (SAF).
  - Keep all business logic, domain models, MPG/cost calculations, CSV parsing/formatting, validation, and atomic JSON persistence inside `:mpg-core` (pure Java 21, zero Android/UI imports).
  - Maintain full automated verification (`./ci.sh`), JaCoCo coverage reporting, and headless visual mockup verification (`UiMockupTest`).
- **Non-Goals (v1):**
  - No cloud sync, user accounts, telemetry, ads, or `INTERNET` permission.
  - **US customary units only** in v1 (miles, US gallons, USD); metric and UK units (`L/100km`, `km/L`, UK MPG) are deferred to a future release.
  - **Fuel & MPG tracking only** in v1; vehicle maintenance/service logs and reminders are out of scope.
  - **Full-tank fill-up model** in v1; partial fill-up deferral and missed-fill-up splitting are out of scope.
  - No GPS trip recording, OBD-II integration, or receipt photo OCR.

---

## 2. Functional Requirements

### 2.1 Navigation & App Shell

#### `REQ-2.1.1` Startup Quick-Entry Shell & Tab Navigation
- Provide a single-activity Material 3 shell (`activity_main.xml`) with top `MaterialToolbar` and bottom navigation tabs (without a redundant global vehicle-switcher bar, since each screen exposes direct inline vehicle **Nickname** buttons or per-vehicle cards):
  - **Log** *(default startup tab)* — streamlined fill-up entry form so the user can open the app, input fuel data, and confirm immediately without navigating through menus.
  - **Dashboard** — summary metric cards for every active vehicle.
  - **History** — chronological fill-up history with tap-to-edit and delete.
  - **Trends** — interactive offline MPG and cost trend charts.
  - **Settings** — vehicle management, CSV export/import, theme, wake lock, and diagnostics.
- On cold app launch, always open directly to the **Log** tab (preserving the current tab across in-session screen rotations).
- Remember the last active vehicle and preferred distance input mode (`ODOMETER` vs. `TRIP`) across app restarts so repeat fill-ups require minimal input.
- If no vehicles exist yet on first launch, present a lightweight inline quick-create vehicle prompt directly on the **Log** screen so the user can enter a **Nickname** for their first vehicle and log immediately without visiting Settings.

### 2.2 Vehicle Management

#### `REQ-2.2.1` Multi-Vehicle CRUD
- Allow creating, editing, archiving/unarchiving, and deleting vehicles.
- Each vehicle record stores:
  - Stable UUID `id`
  - Required non-blank, case-insensitive unique **`nickname`** (e.g., `"Daily Civic"`, `"Work Truck"`) across all vehicles (including archived) — the primary identifier shown on the startup **Log** screen, quick vehicle switcher, Dashboard, History, Trends, and CSV export
  - Optional `year`, `make`, `model` (shown as secondary vehicle details in Settings and vehicle pickers when provided), `tankCapacityGallons`, and `notes`
  - `archived` boolean flag (archived vehicles are hidden from the quick switcher by default while preserving their historical fill-ups and remaining accessible in Settings).

#### `REQ-2.2.2` Active Vehicle Selection & Safe Deletion
- Switching the active vehicle via inline nickname buttons immediately updates Log (including previous odometer hint) and History, while Dashboard displays all active vehicles simultaneously and Trends provides an **All** + per-vehicle filter bar.
- Deleting a vehicle requires explicit user confirmation displaying the number of associated fill-up records that will be permanently removed (and encouraging Archive as a non-destructive alternative).
- When the active vehicle is archived or deleted, automatically select the next available non-archived vehicle (or show the empty-vehicle onboarding state if none remain).

### 2.3 Fill-Up Logging & MPG Calculation

#### `REQ-2.3.1` Startup Quick-Entry Screen & Fill-Up Editing
- Provide an ultra-minimal, fast-entry form directly on the startup **Log** tab for adding new fill-ups, and an edit flow accessible from **History** for editing or deleting existing fill-ups (keeping `DistanceMode` locked on edit).
- **Startup Log screen layout (top to bottom):**
  1. **Single-Select Vehicle Nickname Buttons & Summary Strip:** A horizontal row of buttons—one per non-archived vehicle showing its **Nickname**—where exactly one vehicle is selected at a time and the active button is visually highlighted (`@color/accent`), followed by a 1-line summary showing the active vehicle's **Last MPG** and **Avg MPG** (or empty-state hint before the first fill-up).
  2. **Primary Visible Inputs (always shown, minimal scrolling):**
     - **Distance input mode** (segmented toggle, **Trip** primary/default on fresh install, remembering last-used mode):
       - **Trip Distance (`TRIP`, default):** direct trip miles driven since the last fill-up (`XXX.X`).
       - **Odometer (`ODOMETER`, secondary):** current odometer reading in miles (`XXXXXX.X`, displaying the previous odometer reading as a helper hint); distance driven is automatically derived from the immediately preceding odometer reading for that vehicle.
     - **Date (`MMM d, yyyy` display, ISO `YYYY-MM-DD` storage):** directly under Trip/Odometer with a trailing calendar icon, pre-populated with today's local date (via injectable `Clock`) and opening a calendar date picker on tap.
     - **Fuel volume & cost (3-way auto-derivation):** **Gallons** (`XX.XXX`), **Price per gallon (`$/gal`, `XX.XX9`)**, and **Total cost (`$`, `XXX.XX`)**. Entering any **two** of the three automatically derives the third (`totalCost = gallons × pricePerGallon`, `pricePerGallon = totalCost / gallons`, or `gallons = totalCost / pricePerGallon`, rounded `HALF_UP` to exact scales). All three fields remain editable.
  3. **Collapsible "More details" section (collapsed by default):**
     - **Fuel grade:** `Unspecified`, `Regular (87)`, `Mid-Grade (89)`, `Premium (91/93)`, `Diesel`, or `E85`
     - **Station name** (optional short text)
     - **Notes** (optional free text)
  4. **Live Estimate Preview Caption:** Plain subtle caption text (`Est. MPG: —` when empty) that dynamically updates as the user types to preview estimated **MPG** and **cost per mile (`$/mi`)** (or `Baseline odometer entry` when no prior odometer exists) before confirming.
  5. **Save / Confirm Button:** Atomically persists the fill-up, stays on the **Log** screen, immediately refreshes the Last/Avg MPG strip and previous-odometer hint, displays a confirmation with the saved MPG (or `Baseline`), and resets the form (re-collapsing "More details") ready for the next entry.

#### `REQ-2.3.2` MPG, Cost Calculations & Validation Rules
- All calculations and validations must live in `:mpg-core`:
  - `mpg = distanceMiles / gallons` whenever `distanceMiles > 0` and `gallons > 0`.
  - `costPerMile = totalCost / distanceMiles` whenever `distanceMiles > 0` and `totalCost > 0`.
  - For an `ODOMETER` entry with no prior odometer baseline on that vehicle, store it as the baseline entry with `distanceMiles = null` and `mpg = null` (displayed as `Baseline` / `—` in the UI).
  - When a `TRIP` entry follows a prior odometer reading, advance the vehicle's running odometer by `tripMiles` so switching seamlessly back to `ODOMETER` derives the exact delta from the updated running odometer.
  - When an existing `ODOMETER` entry is added out of order, edited, or deleted, automatically recompute the derived distance, MPG, and cost/mile for affected subsequent entries of that vehicle.
  - Reject invalid inputs with clear field-level validation messages: non-positive gallons, negative cost/price, negative odometer, non-positive trip miles, `ODOMETER` reading less than or equal to the immediately preceding odometer entry for that vehicle, or `NaN`/infinite numeric values.

#### `REQ-2.3.3` Sectioned Fill-Up History List
- Display the active vehicle's fill-ups in reverse-chronological order grouped by **Month & Year** section headers (`item_section_header.xml` + `item_list_row.xml`).
- Each row displays date, calculated MPG (or `Baseline`), distance (mi), gallons (gal), price/gal & total cost, and optional fuel grade / station badge.
- Support tap-to-edit and delete with confirmation, maintaining `≥ 48dp` touch targets on all interactive elements.

#### `REQ-2.3.4` Input Value Scope, Precision & Formatting
- Enforce exact numeric bounds, decimal precision, and text-length limits in `:mpg-core` (`ValidationUtils`) and apply matching input filters/formatting in `:android-app`:

| Field | Format Pattern | Allowed Range | Stored Scale | Behavior / Notes |
| :--- | :--- | :--- | :---: | :--- |
| **Odometer** | `XXXXXX.X` | `0.0` – `999,999.9` mi | `1` | Must be strictly `>` previous odometer entry for the same vehicle (when a prior odometer exists). |
| **Trip Distance** | `XXX.X` | `0.1` – `999.9` mi | `1` | Strictly positive; formatted to 1 decimal place. |
| **Fuel Volume (Gallons)** | `XX.XXX` | `0.001` – `99.999` gal | `3` | Strictly positive; always formatted to 3 decimal places (`0.000`). |
| **Price per Gallon** | `XX.XX9` | `$0.000` – `$99.999` | `3` | Accepts up to 3 decimals. On manual entry with 2 decimal places (e.g., `3.45`), auto-appends `9` (`3.459`) while remaining editable; back-calculated values use exact `HALF_UP` scale `3`. |
| **Total Cost** | `XXX.XX` | `$0.00` – `$999.99` | `2` | Non-negative; formatted to 2 decimal places (`$0.00`). |
| **Fill-Up Date** | `YYYY-MM-DD` | `1970-01-01` – `today + 1d` | — | Defaults to today via injectable `Clock`. |
| **Vehicle Nickname** | Text | `1` – `30` chars | — | Required, trimmed, non-blank; primary vehicle identifier on the input screen and switchers. |
| **Vehicle Year** | `XXXX` | `1900` – `2100` | `0` | Optional 4-digit integer. |
| **Tank Capacity** | `XX.X` | `1.0` – `99.9` gal | `1` | Optional positive decimal. |
| **Make / Model / Station** | Text | `0` – `50` chars | — | Optional, trimmed. |
| **Notes** | Text | `0` – `250` chars | — | Optional, trimmed. |

- **Calculated Display Formats:**
  - **MPG:** 1 decimal place (`HALF_UP`, e.g., `32.4 MPG`).
  - **Cost per Mile:** 2 decimal places (`HALF_UP`, e.g., `$0.11/mi`), computed from internal scale-4 precision.
  - **Price per Gallon (Average / Display):** 3 decimal places (`$3.459/gal`).

### 2.4 Dashboard Analytics & Trend Charts

#### `REQ-2.4.1` Dashboard Summary Metrics
- Display all non-archived vehicles on the **Dashboard** tab, collecting each vehicle's fuel statistics into its own dedicated card headed by its **Nickname** (and optional year/make/model subtitle), computed in `:mpg-core`:
  - **Last Fill-Up MPG** and 1-decimal displayed delta vs. overall average (e.g., `+0.9 MPG vs avg` / `-0.9 MPG vs avg`)
  - **Overall Average MPG** (weighted: `totalTrackedMiles / totalTrackedGallons` across entries with valid distance)
  - **Recent Average MPG** (rolling weighted average of the last 5 entries with valid distance)
  - **Best MPG** and **Worst MPG**
  - **Average Cost per Mile (`$/mi`)** and **Average Price per Gallon (`$/gal`)**
  - **Totals:** Total fuel spend (`$`), total gallons (`gal`), total tracked miles (`mi`), and fill-up count
- When no vehicles exist, display a clear empty state; when a vehicle has no fill-ups yet, display a compact empty hint inside its card; when a vehicle has only a baseline odometer entry, display a baseline status message alongside its totals.

#### `REQ-2.4.2` Offline MPG & Cost Trend Charts
- Provide a **Trends** tab with custom native Android `View`/Canvas charts (zero network or WebView dependencies; fully renderable in headless Robolectric `UiMockupTest`).
- Provide a horizontal vehicle filter bar (**All** plus one button per active vehicle **Nickname**):
  - When **All** is selected, overlay all plottable vehicles on a single unified chart using a shared date X-axis, shared Y-axis scale, distinct high-contrast colors per vehicle, and a color-coded legend.
  - When an individual vehicle is selected, filter the chart down to that vehicle with its dashed overall-average reference line and min/avg/max summary.
- Support switching chart metric between:
  - **MPG Trend** (fill-up MPG over time with a dashed overall-average reference line)
  - **Cost Trend** (toggleable between `$/gal` and `$/mi` over time)
- Support selectable data windows: **Last 10**, **Last 25**, **This Year**, and **All Time**.
- Display clear axis labels, weighted min/avg/max summary callouts across the selected window (matching Dashboard on **All Time**), and an informative empty state when fewer than 2 plottable data points exist.

### 2.5 Data Portability (CSV Export & Import)

#### `REQ-2.5.1` Offline CSV Export (SAF)
- Allow exporting either a **selected vehicle** (**Export Vehicle CSV**, opening a quick vehicle picker when more than one vehicle exists and including archived vehicles badged `(Archived)`) or **all vehicles** (**Export All Vehicles CSV**) to a UTF-8 RFC 4180 CSV file via Android Storage Access Framework (`ACTION_CREATE_DOCUMENT`).
- CSV columns (in fixed order):
  `vehicle_nickname,date,distance_mode,odometer_miles,trip_miles,gallons,price_per_gallon,total_cost,mpg,fuel_grade,station,notes`
- Properly quote and escape fields containing commas, quotes, or newlines in `:mpg-core`.

#### `REQ-2.5.2` Offline CSV Import (SAF)
- Allow importing fill-ups from a UTF-8 CSV file via Android Storage Access Framework (`ACTION_OPEN_DOCUMENT`).
- Parse and validate all rows in `:mpg-core` before mutating persisted state:
  - Match `vehicle_nickname` (case-insensitive trimmed match; also accepting legacy `vehicle_name` header alias) to an existing vehicle (preserving its archived status if already archived) or automatically create a new vehicle when absent; if the column is blank/omitted, import into the currently active vehicle.
  - Deduplicate exact matching entries (same vehicle, date, distance mode, odometer/trip miles, gallons, and total cost) so re-importing an exported file is idempotent.
  - Present a clear post-import summary dialog showing imported count, skipped duplicate count, auto-created vehicles, and any row-level validation errors.

### 2.6 Settings, Theme & Diagnostics

#### `REQ-2.6.1` Theme, Wake Lock & About
- Allow selecting **System / Light / Dark** Material 3 theme mode using centralized `@color/accent`, toggling `FLAG_KEEP_SCREEN_ON`, managing vehicles and CSV export/import, and viewing **About** showing `BuildInfo.version()`, MIT License, and an offline **Open-Source Licenses** viewer (while rotating diagnostic logs remain stored internally in `logs/mpgtracker.log`).

---

## 3. Non-Functional Requirements

#### `REQ-3.1` Reliability, Privacy & Persistence
- Store all user data strictly in app-private storage (`Context.getFilesDir()/mpgtracker/`) using UTF-8 `SchemaEnvelope` (`schemaVersion = 1`) atomic writes (`*.tmp` + `.bak` recovery) and reject incompatible future schema versions with `SchemaVersionException`.
- Declare no `INTERNET` permission and disable automatic cloud backup (`android:allowBackup="false"`, `backup_rules.xml`, `data_extraction_rules.xml`).

#### `REQ-3.2` Code Quality, Testing, Javadoc & Accessibility
- Enforce pure-Java `:mpg-core` module boundary via ArchUnit, zero compiler warnings (`-Xlint:deprecation`, `-Xlint:unchecked`, `-Werror`), Spotless formatting + MIT headers, Checkstyle (`maxWarnings = 0`), PMD, SpotBugs, Android Lint (`warningsAsErrors = true`), `codespell`, complete HTML Javadoc generation (`generateJavadoc` across `:mpg-core` and `:android-app` into `build/docs/javadoc/index.html` with `-Xdoclint:all,-missing` and `-Werror`), JUnit 6 + Robolectric SDK 34 tests, and headless `1080×2400` PNG layout mockups (`UiMockupTest`).
- Maintain WCAG AA text contrast in Light and Dark themes and minimum `48dp` touch targets on interactive controls.

#### `REQ-3.3` Calculation Precision & Determinism
- Use `BigDecimal` (or deterministic fixed-scale decimal arithmetic with explicit `RoundingMode.HALF_UP`) in `:mpg-core` for fuel volumes, currency totals, prices per gallon, MPG, and cost-per-mile calculations to prevent floating-point drift.
- Inject `java.time.Clock` for all default dates and timestamps in `:mpg-core` services so unit tests are 100% deterministic.
