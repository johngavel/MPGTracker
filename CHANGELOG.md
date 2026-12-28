<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# Changelog

All notable changes to **MPG Tracker** (`com.gavel.mpgtracker`) are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses version + build stamping (`<appVersion>+<buildNumber>`).

---

## [Unreleased]
- Domain requirements (`docs/REQUIREMENTS.md`), architecture (`docs/DESIGN.md`), and v1.0.0 feature buildout.

---

## [0.1.0] — 2026-12-27

### Added
- **Phase 1 — Gradle Skeleton & CI/CD:** Gradle `9.6.0` + AGP `9.5.3` wrapper, Spotless (MIT headers + Google Java Format), Checkstyle, PMD, SpotBugs, ArchUnit boundary verification, Android Lint (`warningsAsErrors = true`), `codespell`, JaCoCo `0.8.14` + live coverage badge JSON, `./ci.sh`, `./update-deps.sh`, and GitHub Actions CI/Release workflows.
- **Core & Android Starter:** Pure-Java `:mpg-core` (`BuildInfo`, atomic `JsonStore` + `.bak`, `LocalRepository`, `SampleItemService`) and Material 3 DayNight `:android-app` (`BottomNavigationView` shell, reusable card section/row XML layouts, Robolectric SDK 34 tests, and headless `1080×2400` PNG `UiMockupTest`).
