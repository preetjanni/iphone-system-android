# iPhone System App (Android) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** One lightweight, ad-free Android app that gives a Redmi Note 9 Pro (Android 12, 4GB RAM) a complete iPhone-look system — launcher, Control Center, App Store-look page, Camera, Safari-look browser, Phone/Contacts, Photos, lock-screen look, Settings — with every control really working.

**Architecture:** Single-module Kotlin + Jetpack Compose app. One `MainActivity` registered as HOME launcher, manual state routing between feature screens (no navigation library). CameraX for camera, WebView for browser, MediaStore/ContactsContract/CallLog content providers for real data, SharedPreferences for folders/bookmarks/settings. GitHub Actions builds debug APK and publishes a release; CI green is the verification gate (no local JDK on VM).

**Tech Stack:** Kotlin 2.2.10, AGP 9.1.1, Gradle 9.3.1, JDK 21 (CI), Compose BOM 2024.09.00, Material3, CameraX 1.5.0, Coil 2.7.0, minSdk 26, targetSdk 34, compileSdk 36.

**Spec:** Parent task brief 2026-12-11 ~23:55 IST + follow-up hard rule: every smallest button/toggle/icon must really work; if a control cannot work on Android 12 without root, use closest real route (settings panel intent) or remove it. Never decorative/fake.

## Global Constraints

- Package: `com.preetjani.iphonesystem`; app name: `iPhone System`; developer Preet Jani.
- Free only, no ads, no fake/demo data, no fake buttons.
- Original drawn icons in iOS style; no copied Apple artwork.
- Lightweight for 4GB RAM; minSdk 26, targetSdk 34.
- Final APK only; verify A to Z before reporting; CI green + release APK + code review of every control.
- App Store page must not claim to install iPhone apps; GET opens real Play Store page; installed apps show OPEN.
- Do not touch AURA repo. Pushes to the new repo are pre-authorized.

## Review Focus

- Permission denied (camera/contacts/photos/call log): screen shows real "Allow" button that re-requests; no dead UI.
- App not installed (Messages/Clock/Maps shortcuts): hide tile or open Play Store search; never crash.
- WRITE_SETTINGS / overlay / DND special access missing: toggle routes to the real system grant screen, state re-read on return.
- Empty contacts/photos/recents: honest empty state text, no fake entries.
- Folder with uninstalled app inside: entry filtered out on load.

---

### Task 1: Project scaffold + CI workflow
Files: settings.gradle.kts, build.gradle.kts, gradle.properties, gradle/libs.versions.toml, gradle/wrapper/gradle-wrapper.properties, app/build.gradle.kts, app/src/main/AndroidManifest.xml, res/values/*, .github/workflows/build-apk.yml, README.md, .gitignore
Adapted from ~/workspace/android-build-template (verified toolchain). Workflow generates gradle-wrapper.jar in CI (snapshot push is UTF-8 only), builds assembleDebug, validates package `com.preetjani.iphonesystem`, publishes release `debug-apk-build-<run>-<attempt>` with app-debug.apk.
Verify: CI run green, release exists.

### Task 2: Theme + shared components + data layer
Files: ui/Theme.kt, ui/Components.kt, data/Apps.kt, data/Prefs.kt, util/SystemActions.kt, util/Permissions.kt
Interfaces: `Screen` sealed class in MainActivity file; `InstalledApp(label, packageName, activityName)`; `loadLauncherApps(context)`; `launchApp(context, app)`; `Prefs` object for folders/bookmarks/wallpaper/settings; system action helpers (flashlight, brightness, volume, wifi/bluetooth/airplane panels, DND).

### Task 3: Home launcher + App Library + Spotlight + folders + widgets
File: feature/HomeScreen.kt — paged icon grid, dock (Phone/Safari/Messages/Camera), internal app tiles, real installed apps, long-press menu (open/app info/uninstall/add to folder), folders stored in prefs, App Library page grouped by category, Spotlight search (apps + contacts), clock/calendar/battery/storage widgets with real values, wallpaper from photo picker, swipe-down opens Control Center, page dots, status-bar-look header (real time/battery).

### Task 4: Control Center
File: feature/ControlCenter.kt — Wi-Fi (panel intent + real state), Bluetooth (settings intent + real state), Airplane (settings intent + real state), Mobile data (settings intent), Flashlight (real torch), Rotation lock (real, WRITE_SETTINGS route), DND (real, policy-access route), Brightness slider (real), Volume slider (real), Calculator/Camera/Photos shortcuts (internal screens), battery % real. No decorative toggles.

### Task 5: App Store-look page
File: feature/AppStoreScreen.kt — Today/Games/Apps/Search tabs, curated real popular Android apps (name, package, category line), GET -> Play Store page, OPEN if installed, search -> Play Store search intent, honest note that installs happen via Play Store.

### Task 6: Camera
File: feature/CameraScreen.kt — CameraX preview, PHOTO/VIDEO modes (PORTRAIT/PANO omitted: cannot do really without fake — hard rule), shutter, flip, flash toggle (real flash mode), zoom 1x/2x (real zoomRatio), tap-to-focus, thumbnail -> Photos, saves to MediaStore DCIM/iPhoneSystem, permission flow.

### Task 7: Safari-look browser
File: feature/BrowserScreen.kt — WebView, bottom address/search bar, back/forward/reload/share, tabs list (real switch), bookmarks stored in prefs, progress bar, desktop-site toggle (real UA switch).

### Task 8: Phone + Contacts
File: feature/PhoneScreen.kt — iOS dialer keypad (real calls ACTION_CALL w/ permission, else dialer), Contacts from ContactsContract + search + tap-to-call, Recents from CallLog, Favorites from starred contacts, permission flows, empty states.

### Task 9: Photos gallery
File: feature/PhotosScreen.kt — MediaStore images+videos grid, Albums by bucket, full-screen viewer (Coil), video playback (VideoView), share, delete (MediaStore delete request), permission flow.

### Task 10: Settings-look + Calculator + Lock screen
Files: feature/SettingsScreen.kt, feature/CalculatorScreen.kt, feature/LockScreen.kt, LockService.kt, LockActivity in manifest — set-default-home (RoleManager), wallpaper pick, lock-screen enable (overlay permission + foreground service on SCREEN_ON, swipe-up dismiss, flashlight + camera buttons real), permissions status/grant, about (developer Preet Jani, version). Calculator fully working.

### Task 11: MainActivity routing + manifest wiring
File: MainActivity.kt — HOME intent filter, screen routing, back handling (back on home does nothing, like iPhone), control-center overlay state.

### Task 12: Push, CI iterate to green, verification
Create GitHub repo `preetjanni/iphone-system-android`, snapshot-push all files, watch Actions, fix compile errors from logs, repeat until green. Then code-review every control against hard rule, write final report with verification table + Hindi install instructions.
