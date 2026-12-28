<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Requirements

> Normative functional and non-functional specification for **MPG Tracker** (`com.gavel.mpgtracker`). Requirement IDs (`REQ-*`) map 1:1 to [TRACEABILITY_MATRIX.md](TRACEABILITY_MATRIX.md); live implementation and release status is tracked in [TODO.md](TODO.md) and [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md).

---

## 1. Overview & Goals
- **Problem Statement:** *(Describe the user problem this Android application solves.)*
- **Purpose:** **MPG Tracker** (`com.gavel.mpgtracker`) — an **Android-only**, **100% offline-first** utility written in **Java 21** with **Android Views + Material 3 DayNight**.
- **Main Repository:** GitHub — [https://github.com/johngavel/MPGTracker](https://github.com/johngavel/MPGTracker) (`git@github.com:johngavel/MPGTracker.git`).
- **Goals:**
  - Deliver fast, reliable offline workflows with zero accounts, zero servers, and zero tracking.
  - Keep all business logic, domain models, validation, formatting, and atomic JSON persistence inside `:mpg-core` (pure Java 21, zero Android/UI imports).
  - Maintain full automated verification (`./ci.sh`), JaCoCo coverage reporting, and headless visual mockup verification (`UiMockupTest`).
- **Non-Goals (v1):**
  - *(List explicitly out-of-scope features, platforms, or integrations for v1.)*

---

## 2. Functional Requirements

### 2.1 Primary Workflow

#### `REQ-2.1.1` Home Overview & Navigation
- Provide a single-activity Material 3 shell (`activity_main.xml`) with top `MaterialToolbar`, bottom navigation tabs, and remembered last active tab across app restarts and screen rotations.

#### `REQ-2.1.2` Sectioned List & Local CRUD
- Display domain items grouped by section (`item_section_header.xml` + `item_list_row.xml`) with `≥ 48dp` touch targets, completion toggling, and immediate atomic local persistence.

### 2.2 Settings, Theme & Diagnostics

#### `REQ-2.2.1` Theme, Wake Lock & Diagnostic Logs
- Allow selecting **System / Light / Dark** Material 3 theme mode using centralized `@color/accent`, toggling `FLAG_KEEP_SCREEN_ON`, and viewing **About & Diagnostic Logs** showing `BuildInfo.version()`, MIT License, and rotating local logs.

---

## 3. Non-Functional Requirements

#### `REQ-3.1` Reliability, Privacy & Persistence
- Store all user data strictly in app-private storage (`Context.getFilesDir()/mpgtracker/`) using UTF-8 `SchemaEnvelope` (`schemaVersion = 1`) atomic writes (`*.tmp` + `.bak` recovery) and reject incompatible future schema versions with `SchemaVersionException`.
- Disable automatic cloud backup (`android:allowBackup="false"`, `backup_rules.xml`, `data_extraction_rules.xml`).

#### `REQ-3.2` Code Quality, Testing, Javadoc & Accessibility
- Enforce pure-Java `:mpg-core` module boundary via ArchUnit, zero compiler warnings (`-Xlint:deprecation`, `-Xlint:unchecked`, `-Werror`), Spotless formatting + MIT headers, Checkstyle (`maxWarnings = 0`), PMD, SpotBugs, Android Lint (`warningsAsErrors = true`), `codespell`, complete HTML Javadoc generation (`generateJavadoc` across `:mpg-core` and `:android-app` into `build/docs/javadoc/index.html` with `-Xdoclint:all,-missing` and `-Werror`), JUnit 6 + Robolectric SDK 34 tests, and headless `1080×2400` PNG layout mockups (`UiMockupTest`).
- Maintain WCAG AA text contrast in Light and Dark themes and minimum `48dp` touch targets on interactive controls.
