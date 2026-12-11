# iPhone System for Android — PLAN

Ordered by Preet Jani, 2026-12-11 ~23:55 IST. Final APK only: build everything
together, verify A to Z, then deliver. Every smallest button/toggle/icon must
really work; if Android 12 blocks a direct action, use the closest real route
(system panel/settings intent) or remove the control. No fake/decorative UI,
no ads, no demo data.

Target phone: Redmi Note 9 Pro, Android 12, MIUI 14, 4GB RAM, ~14.9GB free.
Developer: Preet Jani. Package: `com.preetjani.iphonesystem`.

## Order of work (user instruction)
1. Plan (this file) → 2. Theme/design system (THEME.md) → 3. Code.

## Stack — same as AURA app (user instruction)
Mirrors AURA (repo preetjanni/Aura9999, branch aura-unified, read-only reference):
- Kotlin + Jetpack Compose UI shell (thin), manual state routing.
- Rust core crate via JNI (`rust/` workspace, crate `iphone_core`, cdylib+rlib,
  `jni` 0.22) holding shared logic: fuzzy search ranking (Spotlight/App Library),
  App Store catalog data + filtering, calculator expression evaluation.
  Kotlin `RustBridge` loads `libiphone_core.so`; if the .so is missing the app
  falls back to identical Kotlin logic so it can never crash (AURA pattern).
- Gradle: AGP 9.1.1, Kotlin 2.2.10, Gradle 9.3.1, JDK 21, Compose BOM
  2024.09.00, minSdk 26, targetSdk 34, compileSdk 36, ndkVersion 29.0.14206865,
  abiFilters arm64-v8a + armeabi-v7a.
- cargo-ndk builds the .so into `app/build/rustJniLibs/<variant>` wired as
  jniLibs srcDir; task skips with warning when cargo/NDK absent (AURA pattern).
- CI (GitHub Actions): JDK 21, SDK android-36 + NDK 29.0.14206865,
  dtolnay/rust-toolchain (pinned by rust-toolchain.toml, targets
  aarch64-linux-android + armv7-linux-androideabi), cargo-ndk, `cargo test`,
  assembleDebug, validate package + libiphone_core.so present for both ABIs,
  publish release `debug-apk-build-<run>-<attempt>` with app-debug.apk.
- No local JDK on the build VM: CI green is the compile gate.

## Features (all real working)
1. Home launcher: iPhone icon grid pages, dock (Phone/Safari/Messages/Camera),
   folders (create via long-press, stored), App Library (grouped by real
   category), Spotlight search (apps + contacts, Rust-ranked), widgets with
   real values (clock, calendar date, battery %, free storage), wallpaper from
   photo picker, long-press menu (open / app info / uninstall / add to folder),
   set as default HOME app.
2. Status bar look on home/lock: real time, battery % + icon, Wi-Fi state,
   mobile signal level where permission allows.
3. Control Center (swipe down on home): mobile data (system panel/settings),
   Wi-Fi (Android Wi-Fi panel + real state), Bluetooth (settings + real state),
   airplane mode (settings + real state), torch (real CameraManager torch),
   rotation lock (real, WRITE_SETTINGS grant route), Do Not Disturb (real,
   notification-policy grant route), brightness slider (real), volume slider
   (real AudioManager), battery %, shortcuts to Calculator/Camera/Clock/Timer.
4. App Store-look page: Today/Games/Apps/Search tabs, curated real popular
   Android apps from Rust catalog; GET opens the app's real Play Store page,
   OPEN if installed; search opens Play Store search. Honest note in UI:
   installs happen via Google Play; iPhone apps cannot run on Android.
5. Camera: CameraX, PHOTO/VIDEO modes, shutter, flip, flash toggle, zoom
   1x/2x, tap-to-focus, thumbnail to Photos, saves to MediaStore.
   PORTRAIT/PANO omitted — cannot be done really here; fake modes banned.
6. Safari-look browser: WebView, bottom address/search bar, back/forward/
   reload/share, real tabs, bookmarks (stored), progress, desktop-site toggle.
7. Phone: iOS dialer (real calls), Contacts (real device contacts + search),
   Recents (real call log), Favorites (starred contacts).
8. Photos: real MediaStore photos/videos, Albums by folder, full-screen
   viewer, video playback, share, delete (system delete request).
9. Clock: alarms (set/on-off/delete, ring via AlarmManager + receiver +
   full-screen ring activity), timer, stopwatch, world clock (real time zones).
10. Calendar: month view, real device events (permission), add event
    (CalendarContract insert), today highlighted.
11. Notes: create/edit/delete, stored on device.
12. Calculator: fully working, expression evaluated by Rust core.
13. Weather: real data from Open-Meteo (free, no key), device location
    permission, current + hourly + 7-day.
14. Reminders: add/complete/delete, due time, local notification via
    AlarmManager.
15. Voice Memos: record real audio (MediaRecorder), list, play, delete.
16. Files: browse real storage (MediaStore + app-accessible folders),
    open files with real viewer intents.
17. Lock screen look: big time/date, real battery, flashlight + camera
    buttons, swipe-up to unlock; shown on screen-on via foreground service
    (overlay permission). Android does not allow replacing the secure
    keyguard without root — device PIN/fingerprint still protects the phone.
18. Settings-look page: suite options (wallpaper, lock screen on/off,
    default-home request, permissions status/grant) + rows opening real
    system settings (Wi-Fi, Bluetooth, Display, Sound, Battery, About phone).
19. Messages: NOT cloned. Reading/sending SMS needs sensitive permissions and
    the default-SMS-app role; faking an inbox is banned. Dock Messages icon
    opens the phone's real default SMS app.

## Verification before delivery
- CI green, release APK exists with size, libiphone_core.so inside for both ABIs.
- `cargo test` green in CI.
- Code-review every control against the hard rule; verification table lists
  every control: working / real-route-via-system-panel / not possible + why.
- Honest note: not device-tested by the builder; user installs and reports.
