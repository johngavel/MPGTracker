<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Requirements, Design, Code & Test Traceability Matrix

> Status: **Template Baseline (`v0.1.0`)** — Traces functional and non-functional requirements (`REQ-*`) in [REQUIREMENTS.md](REQUIREMENTS.md) through [DESIGN.md](DESIGN.md) to pure-Java `:mpg-core`, Android Views `:android-app`, automated tests, and physical device checks in [TEST_PLAN.md](TEST_PLAN.md).

---

## 1. Automated Verification Summary

- **Module Boundary (ArchUnit):** `ModuleBoundaryTest.appCore_mustRemainPureJava_withoutUiOrAndroidDependencies()` guarantees `:mpg-core` has zero UI or Android imports.
- **Static Analysis, Compiler Warnings & Lint:** `./ci.sh` enforces `codespell`, MIT copyright headers, Spotless `8.12.0`, Checkstyle `14.5.0`, PMD `7.8.0`, SpotBugs `6.5.15`, `-Xlint:deprecation` / `-Xlint:unchecked` / `-Werror`, `:android-app:lint` (`warningsAsErrors = true`), and JaCoCo `0.8.14` coverage badge generation.
- **Headless Visual Mockups:** `UiMockupTest` renders `1080×2400` PNG layout previews under `android-app/build/mockups/`.

---

## 2. Requirements → Design → Code → Test Traceability Matrix

| Requirement ID / Feature | Design Reference ([DESIGN.md](DESIGN.md)) | Implementation (`mpg-core` & `android-app`) | Automated Tests | Device Check ([TEST_PLAN.md](TEST_PLAN.md)) |
| :--- | :--- | :--- | :--- | :--- |
| **REQ-2.1.1 Home Overview & Navigation** | `§1`, `§3` | `MainActivity`, `HomeTabView`, `activity_main.xml` | `MainActivityTest.launchesAndCyclesAllStarterTabsCleanly`, `UiMockupTest.renderXmlLayoutMockups`, `UiMockupTest.renderAllMainActivityTabsMockups` | `§2` Launch, Theme & Navigation |
| **REQ-2.1.2 Sectioned List & Local CRUD** | `§2`, `§3` | `SampleItem`, `SampleItemService`, `ItemsTabView`, `SectionListAdapter`, `item_section_header.xml`, `item_list_row.xml` | `JsonStoreAndServiceTest.service_seedsAddsAndTogglesItems`, `UiMockupTest.renderXmlLayoutMockups`, `UiMockupTest.renderAllMainActivityTabsMockups` | `§3` Core Workflow Verification |
| **REQ-2.2.1 Theme, Wake Lock & Diagnostic Logs** | `§1`, `§3` | `AppSettings`, `ThemeMode`, `MPGTrackerApp`, `DiagnosticLogManager`, `SettingsTabView` | `MainActivityTest.aboutMenuOpensDialogWithDiagnosticLogs`, `UiMockupTest.renderAllMainActivityTabsMockups` | `§2` Theme & Diagnostic Logs |
| **REQ-3.1 Reliability, Privacy & Persistence** | `§2` | `SchemaEnvelope`, `SchemaVersionException`, `JsonStore`, `LocalRepository`, `backup_rules.xml`, `data_extraction_rules.xml` | `JsonStoreAndServiceTest.jsonStore_recoversFromBackupAndRejectsFutureSchema` | `§3` Process-Death Persistence |
| **REQ-3.2 Code Quality, Testing & Accessibility** | `§4` | `BuildInfo`, `build.gradle`, `config/*`, `ci.sh`, `.github/workflows/ci.yml` | `BuildInfoTest`, `ModuleBoundaryTest`, `UiMockupTest`, `./ci.sh` | `§1` Prerequisites & Clean Build |
