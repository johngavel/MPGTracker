<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — TODO & Change Tracker

Local task list and backlog for the **MPG Tracker** Android project.

## Phase 0 — Setup & GitHub Initialization
- [ ] Run `./init-project.sh` to create your customized project directory (if starting from `MPGTracker`).
- [ ] Create GitHub remote repository (`johngavel/MPGTracker`), connect `origin`, and push `main`.
- [ ] Generate persistent Android signing keystore (`~/.config/mpgtracker-signing/release.jks`) and create gitignored `keystore.properties` (`chmod 600`).
- [ ] Configure GitHub Actions signing secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).

## Phase 1 — Gradle Skeleton & CI/CD
- [x] Initialize Gradle 9.6.0 multi-module build (`:mpg-core` + `:android-app`), Spotless, Checkstyle, PMD, SpotBugs, ArchUnit, Android Lint, `codespell`, JaCoCo coverage badge, `./ci.sh`, `./update-deps.sh`, and GitHub Actions workflows.
- [x] Set up Material 3 DayNight starter UI, reusable card/list layouts, Robolectric SDK 34 tests, and headless `1080×2400` PNG `UiMockupTest`.

## Phase 2 — Domain Core (`mpg-core`)
- [ ] Finalize `docs/REQUIREMENTS.md` and `docs/DESIGN.md` with domain-specific requirements (`REQ-*`).
- [ ] Implement domain models, services (`Clock`-injected), repositories, and JUnit 6 unit tests.

## Phase 3 — Android Views UI (`android-app`)
- [ ] Implement screens, dialogs, and custom views/drawables in `:android-app`.
- [ ] Expand `MainActivityTest` and `UiMockupTest` to cover all screens and verify `android-app/build/mockups/*.png`.
- [ ] Update `docs/TRACEABILITY_MATRIX.md` and resolve all open issues in `BUGS.md`.

## Phase 4 — Release & Polish
- [ ] Execute [TEST_PLAN.md](TEST_PLAN.md) on a physical Android device.
- [ ] Bump `appVersion` / `versionCode` in `gradle.properties`, update `CHANGELOG.md`, and cut a `v*` tag via `.github/workflows/release.yml`.
- [ ] *(Optional)* Publish `.aab` to Google Play Store per [PLAY_STORE_RELEASE.md](PLAY_STORE_RELEASE.md).
