<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Architecture & Design

> Authoritative software architecture and technical design for **MPG Tracker** (`com.gavel.mpgtracker`), satisfying `REQ-2.1.1` through `REQ-3.2` in [REQUIREMENTS.md](REQUIREMENTS.md) and traced in [TRACEABILITY_MATRIX.md](TRACEABILITY_MATRIX.md).

---

## 1. System Architecture (`REQ-3.1`, `REQ-3.2`)

### 1.1 Architecture Overview
MPG Tracker follows an **offline-first, layered two-module Java 21 Android architecture** with zero network permissions and strict separation between domain rules and Android UI code:

- **Android Presentation & Platform Layer (`android-app`):** Renders the Portrait/Landscape Material 3 DayNight UI (`@color/accent` `#4682B4`, adaptive launcher icon with `<monochrome>`) across bottom-navigation tabs (`Home`, `Items`, `Settings`). `MainActivity` owns tab routing, `FLAG_KEEP_SCREEN_ON` wake-lock management, and toolbar actions. `MPGTrackerApp` wires `LocalRepository`, `AndroidPaths`, `DiagnosticLogManager`, and pure-Java services.
- **Shared Pure-Java Domain & Storage Core (`mpg-core`):** Pure Java 21 library with zero `android.*`, `androidx.*`, Swing, or UI dependencies (enforced by ArchUnit). Owns domain records, validation, services with `Clock` injection, `BuildInfo`, and atomic JSON persistence (`JsonStore`, `SchemaEnvelope`, `LocalRepository`).

### 1.2 System Architecture Diagram

```mermaid
flowchart TB
    subgraph AndroidUI["Android Application (android-app — Java 21 + Views + Material 3)"]
        Nav["MainActivity (Bottom Nav, Wake Lock, Toolbar)"]
        UI["Tab Views & Adapters (HomeTabView, ItemsTabView, SectionListAdapter, SettingsTabView)"]
        App["MPGTrackerApp, AndroidPaths & DiagnosticLogManager"]
    end

    subgraph Core["Pure-Java Domain & Persistence Core (mpg-core — Zero Android Imports)"]
        Services["Domain Services (SampleItemService, BuildInfo)"]
        Models["Immutable Records & Validation (SampleItem, AppSettings, ThemeMode)"]
        Repo["LocalRepository & JsonStore (Atomic .tmp/.bak + SchemaEnvelope)"]
    end

    Disk[("Device Private Storage (Context.getFilesDir()/mpgtracker/*.json & logs/)")]

    Nav --> UI
    Nav --> App
    UI --> Services
    App --> Repo
    Services --> Models
    Services --> Repo
    Repo <--> Disk
```

### 1.3 Repository Layout
```text
MPGTracker/
├── .github/workflows/
│   ├── ci.yml                  # Mirrors ./ci.sh on push to main + publishes live coverage badge
│   └── release.yml             # Tag-triggered (v*) build for signed release APK
├── config/
│   ├── checkstyle/             # checkstyle.xml + suppressions.xml
│   ├── pmd/ruleset.xml
│   └── spotbugs/exclude.xml
├── docs/                       # Requirements, Design, Standards, Plan, Traceability, Test Plan, etc.
├── gradle/wrapper/             # Pinned Gradle 9.6.0 Wrapper
├── mpg-core/                   # Pure Java 21 domain, storage, JUnit 6 & ArchUnit tests
├── android-app/                # AGP 9.5.3 Android Views app, Robolectric & UiMockupTest
├── BUGS.md                     # Local bug & issue tracker
├── CHANGELOG.md                # Release history
├── ci.sh                       # Local CI/CD entry point
├── update-deps.sh              # Android SDK & Gradle dependency update checker
└── init-project.sh             # Bootstrap script (removed in instantiated projects)
```

---

## 2. Domain Model & Local Storage (`REQ-2.1.2`, `REQ-3.1`)
- **Immutable Records:** Model domain objects as Java `record`s validating invariants on construction via `ValidationUtils`.
- **Atomic Persistence (`JsonStore`):** Writes serialize UTF-8 JSON wrapped in `SchemaEnvelope` (`schemaVersion = 1`) to `*.tmp`, copy any prior file to `*.bak`, and atomically rename `*.tmp` over the target. Reads validate `schemaVersion` before full deserialization (throwing `SchemaVersionException` on future versions) and automatically fall back to `*.bak` on corruption.

---

## 3. UI & Theme Architecture (`REQ-2.1.1`, `REQ-2.2.1`, `REQ-3.2`)
- **Centralized Accent:** Define `@color/accent` and `@color/accent_dark` once in `values/colors.xml`; Light/Dark surface palettes live in `values/colors.xml` and `values-night/colors.xml`.
- **Modular View Split:** Keep each View/Dialog class under `400` LOC and each method under `40` LOC per [CODING_STANDARDS.md](CODING_STANDARDS.md).
- **Reusable Layouts:** `activity_main.xml` provides the shell; `item_section_header.xml` and `item_list_row.xml` demonstrate reusable card/list XML patterns bound via `SectionListAdapter`.

---

## 4. Verification & CI/CD (`REQ-3.2`)
- **Core Tests:** JUnit 6 (`6.1.3`) + ArchUnit (`1.5.1`) with fixed `Clock` and `@TempDir`.
- **Android Tests & Mockups:** Robolectric (`4.18.1`, SDK 34) `MainActivityTest` plus `@GraphicsMode(GraphicsMode.Mode.NATIVE)` `UiMockupTest` generating `1080×2400` PNGs in `android-app/build/mockups/`.
- **Coverage, Javadoc & Releases:** JaCoCo (`0.8.14`) aggregates `:mpg-core` + `:android-app` line coverage into `build/reports/coverage-badge.json` (published to the orphan `badges` branch by `ci.yml`); `generateJavadoc` builds per-module and unified HTML Javadocs (`build/docs/javadoc/index.html`) with `-Xdoclint:all,-missing` and `-Werror` on every CI build; `release.yml` enforces `-PrequireReleaseSigning=true` on `v*` tags.
