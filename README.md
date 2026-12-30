<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPG Tracker (`MPGTracker`)

[![CI](https://github.com/johngavel/MPGTracker/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/johngavel/MPGTracker/actions/workflows/ci.yml)
[![Release](https://github.com/johngavel/MPGTracker/actions/workflows/release.yml/badge.svg)](https://github.com/johngavel/MPGTracker/actions/workflows/release.yml)
[![Coverage](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/johngavel/MPGTracker/badges/coverage.json)](https://github.com/johngavel/MPGTracker/actions/workflows/ci.yml)
[![Latest Release](https://img.shields.io/github/v/release/johngavel/MPGTracker?include_prereleases&color=4682B4)](https://github.com/johngavel/MPGTracker/releases)
[![Downloads](https://img.shields.io/github/downloads/johngavel/MPGTracker/total?color=4682B4)](https://github.com/johngavel/MPGTracker/releases)
[![Last Commit](https://img.shields.io/github/last-commit/johngavel/MPGTracker?color=4682B4)](https://github.com/johngavel/MPGTracker/commits/main)
[![Issues](https://img.shields.io/github/issues/johngavel/MPGTracker?color=4682B4)](https://github.com/johngavel/MPGTracker/issues)
[![License: MIT](https://img.shields.io/github/license/johngavel/MPGTracker?color=4682B4)](LICENSE)

[![Android API 26+](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?logo=android&logoColor=white)](android-app/build.gradle)
[![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](build.gradle)
[![Gradle 9.6.0](https://img.shields.io/badge/Gradle-9.6.0-02303A?logo=gradle&logoColor=white)](gradle/wrapper/gradle-wrapper.properties)
[![Code Quality](https://img.shields.io/badge/Quality-Spotless%20%7C%20Checkstyle%20%7C%20PMD%20%7C%20SpotBugs-4682B4)](ci.sh)
[![Tests](https://img.shields.io/badge/Tests-JUnit%206%20%7C%20Robolectric-4682B4)](docs/TRACEABILITY_MATRIX.md)
[![100% Offline](https://img.shields.io/badge/Storage-100%25%20Local%20Offline-4682B4)](docs/PRIVACY_POLICY.md)

**100% offline-first** Android fuel economy and spending tracker (`com.gavel.mpgtracker`) built with **Java 21**, **Android Views + Material 3 DayNight**, a pure-Java core library (`:mpg-core`), custom offline Canvas trend charts, and zero accounts, ads, or network permissions.

## Download

- **All Releases (including latest test pre-releases):** [GitHub Releases](https://github.com/johngavel/MPGTracker/releases)
- **Latest Stable Release:** [Latest Release](https://github.com/johngavel/MPGTracker/releases/latest)

Download the signed `mpgtracker-android.apk` asset directly on your Android device (API 26+) to install.

## Features

- **Fast Startup Fill-Up Entry (`Log` tab):** Opens directly to the quick-entry form ("open app → input data → confirm") with single-select highlighted vehicle **Nickname** buttons, **Trip** (`XXX.X`) default and **Odometer** (`XXXXXX.X`) secondary modes, **Date** (`MMM d, yyyy` with calendar picker) right under Trip/Odometer, **3-way auto-derivation** across **Gallons** (`XX.XXX`), **`$/gal`** (`XX.XX9` with automatic 2-decimal `9`-append), and **Total `$`** (`XXX.XX`), collapsible **More details** (Fuel Grade, Station, Notes), live `Est. MPG` caption, and seamless running-odometer tracking across Trip and Odometer entries.
- **Multi-Vehicle Dashboard (`Dashboard` tab):** Displays a dedicated summary card for every active vehicle showing **Last MPG** (+ delta vs. average), **Overall Average** & **Recent (Last 5)** weighted MPG, **Best / Worst MPG**, **Avg Cost / Mile**, **Avg Price / Gal**, and total fill-ups, miles, gallons, and spend.
- **Sectioned Fill-Up History (`History` tab):** Direct vehicle nickname buttons above reverse-chronological Month/Year grouped fill-ups with tap-to-edit, delete confirmation, and automatic MPG recomputation.
- **Offline Multi-Vehicle Trends (`Trends` tab):** Custom native Canvas chart overlaying all vehicles in distinct colors on a shared date timeline (with color-coded legend) when **All** is selected, or focusing on a single vehicle with a dashed average reference line—filterable by **MPG / `$/gal` / `$/mi`** and **Last 10 / Last 25 / This Year / All Time**.
- **Vehicle Management & Offline CSV (`Settings` tab):** Add, edit, archive/unarchive, and safely delete vehicles (with fill-up count confirmation), export/import RFC 4180 UTF-8 CSV via Android Storage Access Framework (SAF) with idempotent deduplication, switch **System / Light / Dark** theme, toggle wake lock, and view app version, MIT license, and **Open-Source Licenses** in **About**.

## Core Architecture & Quality Gates

- **Pure-Java Core (`:mpg-core`):** Strict ArchUnit-enforced separation from `android.*`/`androidx.*`, `BigDecimal` calculations (`MpgCalculator`, `TrendAnalytics`), RFC 4180 `CsvTransferService`, `Clock`-injected services (`VehicleService`, `FillUpService`), and atomic JSON storage (`JsonStore` with `.tmp` + `.bak` recovery and `SchemaEnvelope`).
- **Headless Visual Mockups (`UiMockupTest`):** Renders `1080×2400` (`xxhdpi`) PNG layout previews for all 5 tabs into `android-app/build/mockups/` using Robolectric `@GraphicsMode(GraphicsMode.Mode.NATIVE)` with no KVM or Android emulator.
- **Automated CI/CD (`./ci.sh`):** Spotless (Google Java Format + MIT headers), Checkstyle, PMD, SpotBugs, ArchUnit, Android Lint (`warningsAsErrors = true`), `codespell`, complete HTML Javadoc generation (`build/docs/javadoc/index.html` with `-Xdoclint:all,-missing` and `-Werror`), JUnit 6 + Robolectric SDK 34, JaCoCo `0.8.14` coverage badge publishing, and signed GitHub Release APK builds.

## Building From Source

Run the full local verification, coverage, mockup, and APK packaging suite:

```bash
./ci.sh
```

Outputs are written to `dist/mpgtracker-android.apk`, `build/docs/javadoc/index.html`, and `android-app/build/mockups/*.png`.

## Project Structure

- `docs/` — Requirements, architecture/design, coding standards, traceability, test plan, and release guides
  - `docs/REQUIREMENTS.md` — Normative `REQ-*` functional and non-functional requirements
  - `docs/DESIGN.md` — Module architecture, domain model, local storage, UI, and CI/CD design
  - `docs/TRACEABILITY_MATRIX.md` — End-to-end Requirements → Design → Code → Test traceability matrix
  - `docs/CODING_STANDARDS.md` — Java, Android, formatting, headless UI mockups, and security standards
  - `docs/IMPLEMENTATION_PLAN.md` — Phased execution plan (signing, skeleton, core, Android UI, device release)
  - `docs/TEST_PLAN.md` — Manual end-to-end physical device acceptance checklist
  - `docs/PLAY_STORE_RELEASE.md` — Google Play Store `.aab` publishing checklist
  - `docs/PRIVACY_POLICY.md` — Offline-first privacy policy
  - `docs/CHEATSHEET.md` — Build, test, mockup, signing, Git, and GitHub Release commands
  - `docs/TODO.md` — Local phased task list and backlog
  - `docs/BUGS.md` — Structured local bug and issue tracker
- `CHANGELOG.md` — Keep a Changelog release notes
- `mpg-core/` — Pure-Java library (`BuildInfo`, domain models, `BigDecimal` calculator, CSV transfer, services, atomic JSON persistence)
- `android-app/` — Android application (`com.gavel.mpgtracker`, Java 21 + Android Views / API 26–36)

## License

Licensed under the [MIT License](LICENSE). Third-party runtime library attributions are documented in [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
