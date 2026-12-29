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
| **BUG-001** | Verified | Medium | Log | Date field in More details is blank and requires manual typing instead of defaulting to today with a calendar picker | `v0.1.0-rc.1` | `main` |

---

## Open Issues

*(None currently open.)*

<!--
### BUG-002 — Short descriptive title

- **Status:** Open
- **Severity:** Medium
- **Area:** Core / Persistence
- **Found In:** `v0.1.0`
- **Steps to Reproduce:**
  1. ...
- **Expected:** ...
- **Actual:** ...
- **Root Cause / Notes:** ...
- **Resolution:** *(fill when fixed)*
-->

---

## Resolved Issues

### BUG-001 — Date in More details should default to today and provide a calendar picker

- **Status:** Verified
- **Severity:** Medium
- **Area:** Log
- **Found In:** `v0.1.0-rc.1`
- **Fixed In:** `main`
- **Steps to Reproduce:**
  1. Open **MPG Tracker** on the startup **Log** tab.
  2. Tap **More details ▾**.
  3. Observe the **Date (`YYYY-MM-DD`)** input field.
- **Expected:** The Date field is pre-populated with today's date (`YYYY-MM-DD`) and tapping it opens a calendar date picker dialog (`DatePickerDialog`) to select a different date without manual typing (and resets back to today after saving a fill-up).
- **Actual:** The Date field was empty and required manually typing a formatted date string.
- **Resolution:** Added `LogFormWidgets.createDatePickerField` pre-populating today's date (`YYYY-MM-DD`) and launching Android's native `DatePickerDialog` on tap in both `LogTabView` (resetting to today on save) and `EditFillUpDialog`; verified with `UiMockupTest` (`tab_log_more_details.png`) and `./ci.sh`.
