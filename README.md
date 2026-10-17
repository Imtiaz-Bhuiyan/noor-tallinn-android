# Noor for Android — development build, not device-verified

This project adds Android-native background alarms to Noor's responsive local interface. The Android debug APK was built successfully in GitHub Actions on 17 October 2026. Android compilation, lint, and the countdown boundary tests passed. It has not yet been tested on a physical device. Do not treat the app as your only prayer alarm until the tests below pass on your devices.

## Build an APK

Requirements: JDK 17, Android SDK platform 35, Gradle 8.11.1, and internet access for the Android Gradle plugin. The project uses Android Gradle Plugin 8.9.2. No Gradle wrapper binary is included.

1. Open this folder in Android Studio. Use JDK 17 and install SDK 35.
2. Use a local Gradle 8.11.1 installation, or generate a wrapper with `gradle wrapper --gradle-version 8.11.1`.
3. Run `gradle :app:assembleDebug` (or `./gradlew :app:assembleDebug` after generating the wrapper).
4. Find the APK at `app/build/outputs/apk/debug/app-debug.apk`.
5. Copy the APK to both devices, allow installation for the app used to open it, and install it.

The private repository builds automatically on pushes to main. [Download the verified build](https://github.com/Imtiaz-Bhuiyan/noor-tallinn-android/actions/runs/39051868760): under Artifacts, download `noor-debug-apk`, extract the ZIP, and install `app-debug.apk` on Android 8 or later. Cloud debug builds can use a different debug key each run; retain a stable signing key before regular updates. Uninstalling to resolve a signing mismatch erases local history unless exported.

## Device setup

In Adhan & alarms:

1. Download offline times and all three recordings while the app is open. The downloaded calendar spans the previous month and 13 further months, using MWL, standard Asr, Europe/Tallinn and the chosen high-latitude rule. Check the visible expiry date and refresh before it expires. Changing the high-latitude rule requires another download.
2. Grant Alarms & reminders access.
3. Allow notifications so the Stop action is accessible.
4. Open battery optimization settings, find Noor, and choose unrestricted / don't optimize. On Samsung, also remove Noor from sleeping and deep-sleeping apps. The app cannot change these settings without your action.
5. Enable background alarms. Select the muezzin and Loud, Quiet or Silent separately for each prayer.
6. Set the device's **alarm volume** to an audible level and run Test alarm in 15 seconds with the screen locked.

Loud uses the full available alarm-stream volume; Quiet uses 20%; Silent schedules no sound. The app does not override system volume, Do Not Disturb, or route sound around connected Bluetooth devices. The closest upcoming prayer alarm may appear in Android's system alarm indicator.

## Implemented behavior

- Current-waqt hero with live countdown and remaining-time bar; sunrise interval is correctly separate from Fajr.
- Distinct Fajr dawn, Dhuhr daylight, Asr afternoon, Maghrib sunset and Isha moon-and-stars backgrounds.
- Isha display convention runs until next Fajr. This is a timetable interval, not a ruling about preferred or necessary prayer periods.
- Android AlarmManager alarm-clock events, one pending event per audible prayer; each receiver schedules the following occurrence.
- Foreground media playback using the alarm audio stream, audio focus, wake lock during playback, completion/timeout cleanup, and Stop notification action.
- Reboot, app-update, clock/timezone-change, and exact-permission-grant rescheduling. Startup does not play old alarms. Alarm deliveries more than 10 minutes late are skipped.
- Local cached calendar and local recordings, so scheduled alarms need no internet after setup. Offline calendar expiry is displayed; downloads must be refreshed before expiry.
- Persistent per-device history, selectable dates, GitHub-style completion graph and JSON export using Android's file picker.
- A responsive local WebView interface backed by native permissions, persistence, scheduling and playback; it is not a browser timer or a hosted website shortcut.

The app must be opened and set up once on each device. After reboot, unlock the device once. Android force-stop prevents future operation until the app is reopened. OEM restrictions may require additional device-specific settings. History is local to each device; no cloud sync is implemented.

## Required validation before relying on it

- Completed: Android compile and lint, plus 11 countdown boundary checks including sunrise, midnight and DST (synthetic timing fixtures).
- Compare October, midsummer and DST-transition dates with the AlAdhan MWL endpoint using the same coordinates, rule and timezone.
- Test all three voices offline; check Loud, Quiet and Silent independently.
- Run the 15-second test with app closed, screen locked, Doze enabled, and airplane mode active after downloading.
- Verify Stop action, playback completion, audio-focus interruption and device volume behavior.
- Reboot and unlock; verify the next alarm is restored. Change time and timezone and verify rescheduling. Revoke exact-alarm permission and verify setup reports it as missing.
- Check phone and tablet portrait/landscape, font scaling, all prayer boundaries and year/day rollover.
- Verify saved checkmarks survive app closure and exports contain the expected history.

## Sources

- https://aladhan.com/prayer-times-api
- https://aladhan.com/download-adhans
- https://developer.android.com/develop/background-work/services/alarms
- https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
- https://developer.android.com/develop/background-work/services/fgs/service-types

Recordings are downloaded from AlAdhan for personal playback, not redistributed in this source bundle. Review source terms before public distribution.
