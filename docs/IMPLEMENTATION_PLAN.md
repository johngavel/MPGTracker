<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Implementation Plan

Phased execution plan from environment & signing setup through core logic, Android Views UI, device testing, and GitHub Release deployment.

---

## Phase 0 — Environment, Signing & Local Config Setup
**Goal:** Configure project-specific Android signing credentials, local Gradle properties, and the GitHub remote.

### Step 0.1 — Verify Shared Toolchain on Linux
- OpenJDK 21 (`java`, `javac`, `keytool`), `codespell`, `python3`
- Android SDK (`~/Android/Sdk` with `platform-tools`, `platforms;android-34`, `platforms;android-36`, `build-tools;34.0.0`, `build-tools;36.0.0`)

### Step 0.2 — Create Persistent Android Signing Keystore & Local Config Files
1. Generate a dedicated release keystore **outside** the repository:
   ```bash
   mkdir -p ~/.config/mpgtracker-signing
   keytool -genkeypair -v \
     -keystore ~/.config/mpgtracker-signing/release.jks \
     -alias mpgtracker \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Create `local.properties` *(gitignored)*:
   ```properties
   # Copyright (c) 2026 John J. Gavel
   # SPDX-License-Identifier: MIT

   sdk.dir=/home/user/Android/Sdk
   ```
3. Create `keystore.properties` *(gitignored, `chmod 600`)*:
   ```properties
   # Copyright (c) 2026 John J. Gavel
   # SPDX-License-Identifier: MIT

   storeFile=/home/user/.config/mpgtracker-signing/release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=mpgtracker
   keyPassword=YOUR_KEY_PASSWORD
   ```
4. Create GitHub repository `johngavel/MPGTracker` and add Actions secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`).

---

## Phase 1 — Gradle Skeleton & CI/CD Pipeline — **Completed (Template Baseline)**
- Pinned Gradle `9.6.0` wrapper, AGP `9.5.3`, Spotless, Checkstyle, PMD, SpotBugs, ArchUnit, Android Lint (`warningsAsErrors = true`), `codespell`, JaCoCo `0.8.14` live coverage badge, `./ci.sh`, `./update-deps.sh`, `.github/workflows/ci.yml`, and `.github/workflows/release.yml`.

---

## Phase 2 — `mpg-core` (Domain Models, Services, Storage & Core Tests)
- Flesh out domain models, validation rules, services (with `Clock` injection and full Javadoc), atomic JSON storage repositories, and JUnit 6 + ArchUnit tests in `:mpg-core`.

---

## Phase 3 — `android-app` (Material 3 Android Views UI & Headless Mockups)
- Build screens, dialogs, adapters, and DayNight themes in `:android-app`, keeping classes `≤ 400` LOC.
- Add Robolectric SDK 34 functional tests and expand `UiMockupTest` to visually preview every screen at `1080×2400` in VS Code.

---

## Phase 4 — Physical Device Acceptance & Release
- Execute [TEST_PLAN.md](TEST_PLAN.md) on a physical Android device.
- Update `gradle.properties` (`appVersion`, `versionCode`) and `CHANGELOG.md`, commit, push, and tag `v1.0.0` to publish a signed APK via `.github/workflows/release.yml`.
- *(Optional)* Publish `.aab` to Google Play Store per [PLAY_STORE_RELEASE.md](PLAY_STORE_RELEASE.md).
