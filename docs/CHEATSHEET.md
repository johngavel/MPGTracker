<!-- Copyright (c) 2026 John J. Gavel | SPDX-License-Identifier: MIT -->

# MPGTracker — Project & GitHub Cheat Sheet

Quick reference for building, testing, previewing mockups, signing, and releasing **MPG Tracker**.

---

## 1. Repository & Key Locations
- **GitHub Repo:** `https://github.com/johngavel/MPGTracker` (`git@github.com:johngavel/MPGTracker.git`)
- **App Name / Android ID:** `MPG Tracker` (`com.gavel.mpgtracker`)
- **Android Data Dir:** `Context.getFilesDir()/mpgtracker/`
- **Android Keystore (outside repo):** `~/.config/mpgtracker-signing/release.jks`
- **Android SDK (`ANDROID_HOME`):** `~/Android/Sdk`

---

## 2. Local Build, Format, Mockups & Test Commands
```bash
# Run full local CI/CD (checks, tests, JaCoCo coverage, Javadoc, mockups, dist/ APK)
./ci.sh

# Generate complete HTML Javadoc only (build/docs/javadoc/index.html)
./gradlew --no-daemon generateJavadoc

# Auto-format all Java & Gradle files and enforce MIT headers (Spotless)
./gradlew --no-daemon spotlessApply

# Regenerate headless 1080x2400 PNG layout mockups in android-app/build/mockups/
./gradlew --no-daemon :android-app:testDebugUnitTest \
  --tests "com.gavel.mpgtracker.UiMockupTest" --rerun-tasks

# Run core + Android JaCoCo coverage badge generator only
./gradlew --no-daemon generateCoverageBadge

# Update Android SDK & check Gradle/library dependency updates
./update-deps.sh

# Build signed Android App Bundle (.aab) for Google Play Store
./gradlew --no-daemon :android-app:bundleRelease
```

---

## 3. Daily Git & Release Commands (Single-Branch `main` Workflow)
```bash
# Check status & diff
git status
git diff

# Stage, commit & push (triggers .github/workflows/ci.yml + updates coverage badge)
git add .
git commit -m "Describe your change"
git push origin main

# Tag & publish a signed GitHub Release (triggers .github/workflows/release.yml)
git tag -a v0.1.0 -m "Release v0.1.0"
git push origin v0.1.0
```

---

## 4. ADB Device Install & Verification
```bash
# Install packaged APK over USB
adb install -r dist/mpgtracker-android.apk

# Verify APK signature
apksigner verify --verbose dist/mpgtracker-android.apk
```
