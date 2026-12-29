<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — End-to-End Acceptance Test Plan

Manual acceptance checklist executed on a physical Android device during **Phase 4** before tagging `v1.0.0` via `.github/workflows/release.yml`.

---

## 1. Prerequisites & Build Verification

- [x] **Persistent Android Keystore created:** `~/.config/mpgtracker-signing/release.jks` + gitignored `keystore.properties` (`chmod 600`) and `local.properties` (`sdk.dir=/home/user/Android/Sdk`).
- [x] **GitHub Actions Release Secrets configured:** Added `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` under **GitHub Repo → Settings → Secrets and variables → Actions**.
- [ ] **Clean `./ci.sh` build:** Verified `./ci.sh` exits `0`, generated 5-tab mockups in `android-app/build/mockups/` look right, and `dist/mpgtracker-android.apk` is signed cleanly (`apksigner verify`).

---

## 2. Device Installation, Startup & UI Smoke Check

- [ ] Install signed APK via USB (`adb install -r dist/mpgtracker-android.apk`) or download from GitHub Releases.
- [ ] Cold-launch **MPG Tracker** and verify it opens directly on the **Log** tab (and shows the inline quick-create vehicle prompt when no vehicles exist).
- [ ] Verify adaptive launcher icon, Light/Dark/System themes, `@color/accent` styling, and `≥ 48dp` touch targets across all 5 tabs (**Log**, **Dashboard**, **History**, **Trends**, **Settings**).
- [ ] Open **About & Logs** and verify `v<appVersion>+<buildNumber>`, MIT License, and rotating diagnostic log entries (`logs/mpgtracker.log`).
- [ ] Rotate the device between **portrait and landscape** on Log (with in-progress inputs) and non-Log tabs (including **Trends** filters) and confirm the current tab, draft inputs, and filter state survive configuration changes; force-close and relaunch to confirm cold launch returns to **Log** with the remembered active vehicle and distance mode.
- [ ] Toggle **Keep screen awake** and verify display wake-lock behavior.

---

## 3. Core Workflow Verification (Offline-First)

### 3.1 Multi-Vehicle Management
- [ ] Add two vehicles in **Settings** (with distinct **Nicknames** and optional year/make/model/tank capacity; confirm duplicate nicknames are rejected), switch between them via the inline vehicle **Nickname** buttons on **Log** and **History**, and confirm **Dashboard** displays a dedicated card for each active vehicle while **Trends** filters cleanly.
- [ ] Archive a vehicle and verify it hides from the quick switcher while remaining unarchivable in **Settings**.
- [ ] Trigger delete on a vehicle with fill-ups and verify the confirmation dialog reports the exact fill-up count before deletion.

### 3.2 Quick Fill-Up Entry, Calculations & History
- [ ] On the startup **Log** screen, enter an initial **Odometer** fill-up and verify the live preview indicates `Baseline odometer entry`; confirm save, verify confirmation message and form reset.
- [ ] Enter a second **Odometer** fill-up (confirming previous odometer hint is shown), type gallons + `$/gal` (verify **Total $** auto-calculates) and edit **Total $** (verify `$/gal` recalculates), confirm live estimated MPG & `$/mi` updates as you type, and save.
- [ ] Tap the **Date** field directly under Trip/Odometer (`MMM d, yyyy` with calendar icon) to pick a custom Date, expand **More details**, set Fuel Grade, Station, and Notes, switch to **Trip** mode, save, and verify **More details** re-collapses on reset.
- [ ] Open **History**, verify Month/Year grouping, tap an earlier odometer fill-up to edit its odometer reading, and verify subsequent fill-up MPG recomputes automatically.

### 3.3 Dashboard Analytics & Trend Charts
- [ ] Open **Dashboard** and spot-check Last MPG + delta vs. average, Overall/Recent-5/Best/Worst MPG, avg `$/mi`, avg `$/gal`, and totals.
- [ ] Open **Trends**, toggle between **MPG**, **$/gal**, and **$/mi**, switch windows (**Last 10**, **Last 25**, **This Year**, **All Time**), and confirm readable axes and average reference line in both Light and Dark themes.

### 3.4 Offline CSV Export & Import
- [ ] Export a single vehicle via **Export Vehicle CSV** (testing the vehicle picker when >1 vehicle exists) and all vehicles via **Export All Vehicles CSV** using Android SAF, and inspect the resulting UTF-8 CSV file.
- [ ] Re-import the exported CSV file and verify idempotent deduplication (0 duplicates added) and the readable summary/error dialog.

### 3.5 Airplane Mode & Process-Death Persistence
- [ ] Enable **Airplane Mode** and verify every core feature (logging, switching vehicles, charts, CSV export/import) works 100% offline.
- [ ] Force-close and relaunch the app and verify local JSON persistence restores all vehicles, fill-ups, active vehicle, and settings cleanly.

---

## 4. Sign-Off

- **Device / Android Version:** *(e.g. Pixel / Android 15)*
- **Tested Build:** `v1.0.0+<build>`
- **Result:** *(Pass / Fail — log issues in `docs/BUGS.md`)*
