# Noor for Android 0.3.0

[Download Noor 0.3.0 APK ZIP](https://github.com/Imtiaz-Bhuiyan/noor-tallinn-android/actions/runs/39056103541/artifacts/12109497871)

[Android 15 device-test results](https://github.com/Imtiaz-Bhuiyan/noor-tallinn-android/actions/runs/39055681660/artifacts/12109372253)

## This update

- Four routed pages: Home (waqt, timetable, salah and journey), Adhans, Alarms and Settings. Phone bottom navigation and tablet sidebar.
- Resizable Android home-screen widget with prayer sky, live system countdown and time bar. Bar refreshes about once a minute while awake; prayer boundaries refresh exactly when exact alarms are allowed, otherwise Android can delay them.
- High-priority prayer notification with remaining-time chronometer, Stop action and full-screen lock-screen activity. On an unlocked device Android normally shows heads-up notifications. Android 14+ requires full-screen alarm access; notification popup behavior also depends on device notification settings. Silent prayers do not trigger audio or popups.
- Seven recordings: original three plus Mansour Al-Zahrani, Abdul Basit, and two Alafasy alternatives. Downloads are independent; an unavailable recording does not discard the others.
- History restore from the prior JSON export. Merges date/prayer entries; it does not restore audio or alarm permissions.

## Updating from 0.2.0

The first build used an ephemeral debug signing key. Export history from the installed app before trying to update. If Android reports a signing conflict, uninstall the old app, install this APK, then restore the export in Settings and download offline data again. Uninstalling removes app data. This workflow archives and restores its new development key on future builds while that private signing artifact is available (90-day retention). Keep a secure backup of the signing artifact before it expires; a production release requires permanent signing-key management.

## Build an APK

Requirements: JDK 17, Android SDK platform 35, Gradle 8.11.1, and internet access for the Android Gradle plugin. The project uses Android Gradle Plugin 8.9.2. No Gradle wrapper binary is included.

1. Open this folder in Android Studio. Use JDK 17 and install SDK 35.
2. Use a local Gradle 8.11.1 installation, or generate a wrapper with `gradle wrapper --gradle-version 8.11.1`.
3. For local development, create `.signing/debug.keystore` first with `keytool -genkeypair -keystore .signing/debug.keystore -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Noor Development"` (create the `.signing` directory first). Cloud builds generate or restore this file automatically. Run `gradle :app:assembleDebug` (or `./gradlew :app:assembleDebug` after generating the wrapper).
4. Find the APK at `app/build/outputs/apk/debug/app-debug.apk`.
5. Copy the APK to both devices, allow installation for the app used to open it, and install it.

The private repository builds on pushes to main. Open Actions, select a successful Build Android APK run, download only the noor-debug-apk artifact, extract it, and install app-debug.apk. Other artifacts contain test reports and the private development signing backup.

## Device setup

In Settings, then Adhans and Alarms:

1. Download offline times and all recordings while the app is open. The downloaded calendar spans the previous month and 13 further months, using MWL, standard Asr, Europe/Tallinn and the chosen high-latitude rule. Check the visible expiry date and refresh before it expires. Changing the high-latitude rule requires another download.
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

- Completed: Android compile and lint, JavaScript syntax, 11 countdown boundary checks (synthetic fixtures), and two Android 15 emulator instrumentation tests covering the four-page navigation, widget layout inflation, actual 15-second background alarm delivery, alarm screen and Stop action. Samsung launcher widget placement and notification behavior still require testing on physical devices.
- Compare October, midsummer and DST-transition dates with the AlAdhan MWL endpoint using the same coordinates, rule and timezone.
- Test all voices offline; check Loud, Quiet and Silent independently.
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

Recordings are downloaded from AlAdhan and Ayouby for personal playback, not redistributed in this source bundle. Review source terms before public distribution.


Sources for new features: https://developer.android.com/develop/ui/views/appwidgets/overview ; https://developer.android.com/develop/ui/views/notifications/time-sensitive ; https://www.ayouby.com/multimedia/call-to-prayer/athan-al-qari-abdul-basit-abdus-samad-egypt/
