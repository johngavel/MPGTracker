<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Google Play Store Release Guide

Step-by-step guide for publishing `android-app` to the **Google Play Store** once v1 GitHub Releases are stable.

---

## 1. Google Play Console Account
1. Register a Google Play Developer account at [play.google.com/console](https://play.google.com/console) ($25 USD one-time fee).
2. Note the **Closed Testing** rule for personal accounts: at least **12 testers** must remain opted-in continuously for **14 days** before Production access unlocks.

## 2. Build & Sign the Android App Bundle (`.aab`)
Google Play requires `.aab` (not `.apk`):
```bash
./gradlew --no-daemon :android-app:bundleRelease
```
- Output: `android-app/build/outputs/bundle/release/android-app-release.aab`
- Signed with your persistent upload key (`~/.config/mpgtracker-signing/release.jks` via `keystore.properties`).
- **Play App Signing:** Opt into Play App Signing in Play Console so Google manages the distribution key using your upload key.

## 3. Store Listing & Compliance Forms
- **Graphics:** App icon (`512 × 512` PNG), feature graphic (`1024 × 500` PNG), phone screenshots (minimum 2).
- **Listing:** App title (`MPG Tracker`), Application ID (`com.gavel.mpgtracker`), descriptions, and category.
- **Compliance:** Link hosted [PRIVACY_POLICY.md](PRIVACY_POLICY.md), declare offline-only Data Safety (no data collection/sharing), complete Content Rating, and confirm `targetSdk` meets Play's annual API target requirement.

## 4. Rollout
1. Upload `.aab` to **Internal testing** → **Closed testing** (14 days / 12 testers for personal accounts).
2. Promote to **Production** after closed testing completes.
