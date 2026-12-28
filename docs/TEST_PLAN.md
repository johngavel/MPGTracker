<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — End-to-End Acceptance Test Plan

Manual acceptance checklist executed on a physical Android device during **Phase 4** before tagging `v1.0.0` via `.github/workflows/release.yml`.

---

## 1. Prerequisites & Build Verification

- [ ] **Persistent Android Keystore created:** `~/.config/mpgtracker-signing/release.jks` + gitignored `keystore.properties` (`chmod 600`) and `local.properties` (`sdk.dir=/home/user/Android/Sdk`).
- [ ] **GitHub Actions Release Secrets configured:** Added `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` under **GitHub Repo → Settings → Secrets and variables → Actions**.
- [ ] **Clean `./ci.sh` build:** Verified `./ci.sh` exits `0`, generated mockups in `android-app/build/mockups/` look right, and `dist/mpgtracker-android.apk` is signed cleanly (`apksigner verify`).

---

## 2. Device Installation & UI Smoke Check (Physical Android Device)

- [ ] Install signed APK via USB (`adb install -r dist/mpgtracker-android.apk`) or download from GitHub Releases.
- [ ] Launch **MPG Tracker** and verify adaptive launcher icon, Light/Dark/System themes, `@color/accent` styling, and `≥ 48dp` touch targets across all tabs (**Home**, **Items**, **Settings**).
- [ ] Open **About & Logs** and verify `v<appVersion>+<buildNumber>`, MIT License, and rotating diagnostic log entries (`logs/mpgtracker.log`).
- [ ] Rotate the device between **portrait and landscape** and confirm active state and selected tab survive configuration changes without loss.

---

## 3. Core Workflow Verification (Offline-First)

- [ ] Enable **Airplane Mode** and verify every core feature works 100% offline.
- [ ] Add/edit/toggle items, force-close and relaunch the app, and verify local JSON persistence restores exact state.
- [ ] Toggle **Keep screen awake** and verify display wake-lock behavior.
- [ ] *(Add feature-specific device checks as `docs/REQUIREMENTS.md` grows.)*

---

## 4. Sign-Off

- **Device / Android Version:** *(e.g. Pixel / Android 15)*
- **Tested Build:** `v1.0.0+<build>`
- **Result:** *(Pass / Fail — log issues in `BUGS.md`)*
