<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker (`MPG Tracker`)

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

Offline-first Android application (`com.gavel.mpgtracker`) built with **Java 21**, **Android Views + Material 3 DayNight**, a pure-Java core library (`:mpg-core`), automated CI/CD, JaCoCo live coverage reporting, and headless Robolectric Native Graphics (`1080×2400`) PNG mockups.

## Creating a New Project from This Template

Run `./init-project.sh` from this template directory to clone and rename everything into a brand-new project (leaving `MPGTracker` untouched):

```bash
./init-project.sh \
  --repo MyNewApp \
  --name "My New App" \
  --package com.gavel.mynewapp \
  --core-module mympg-core \
  --target /home/user/Android/MyNewApp
```

Or run `./init-project.sh` with no arguments for interactive prompts.

## Core Architecture & Features

- **Pure-Java Core (`:mpg-core`):** Strict ArchUnit-enforced separation from `android.*`/`androidx.*`, versioned atomic JSON storage (`JsonStore` with `.tmp` + `.bak` recovery and `SchemaEnvelope`), `BuildInfo` stamping, and `Clock`-injectable services.
- **Material 3 DayNight Android UI (`:android-app`):** `BottomNavigationView` shell (`activity_main.xml`), reusable card section headers (`item_section_header.xml`) and list rows (`item_list_row.xml`), centralized `@color/accent` (`#4682B4`), adaptive launcher icons with `<monochrome>`, wake-lock setting, and rotating `DiagnosticLogManager`.
- **Headless Visual Mockups (`UiMockupTest`):** Renders `1080×2400` (`xxhdpi`) PNG layout previews into `android-app/build/mockups/` using Robolectric `@GraphicsMode(GraphicsMode.Mode.NATIVE)` — previewable directly in VS Code with no KVM or Android emulator.
- **Strict Quality & CI/CD Gates:** Spotless (Google Java Format + MIT headers), Checkstyle, PMD, SpotBugs, ArchUnit, Android Lint (`warningsAsErrors = true`), `codespell`, complete HTML Javadoc generation (`build/docs/javadoc/index.html` with `-Xdoclint:all,-missing` and `-Werror`), JUnit 6 + Robolectric SDK 34, JaCoCo `0.8.14` coverage badge publishing, and signed GitHub Release APK builds.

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
  - `docs/PRIVACY_POLICY.md` — Offline-first privacy policy template
  - `docs/CHEATSHEET.md` — Build, test, mockup, signing, Git, and GitHub Release commands
  - `docs/TODO.md` — Local phased task list and backlog
- `BUGS.md` — Structured local bug and issue tracker
- `CHANGELOG.md` — Keep a Changelog release notes
- `mpg-core/` — Pure-Java library (`BuildInfo`, domain models, services, atomic JSON persistence)
- `android-app/` — Android application (`com.gavel.mpgtracker`, Java 21 + Android Views / API 26–36)

## License

Licensed under the [MIT License](LICENSE).
