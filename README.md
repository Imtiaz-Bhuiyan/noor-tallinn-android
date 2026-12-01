# Noor for Android 0.7.1

[Download APK ZIP](https://github.com/Imtiaz-Bhuiyan/noor-tallinn-android/actions/runs/46719273441/artifacts/15525203723)

Validated: Android build and lint, JavaScript syntax, current-waqt, timetable interval, 12-hour formatting, DST and restriction boundary tests, six Android 15 device tests, and native widget renders at five sizes with normal and 130% font scale. Render fixture times are synthetic.

This patch restores popup delivery by posting the full-screen alarm notification as the initial foreground notification, requesting immediate visibility, and removing screen-on cancellation that could dismiss a delayed automatic popup. Screen-off, volume buttons, Stop and dismissal still silence the adhan. Silent reminders and audio gain policies are retained. The background-alarm test now locks the display and requires Android to open the alarm activity automatically, without starting it from the test.

The UI update applies the approved charcoal, red and white dot-matrix UI to Home, Adhans, Alarms and Settings, plus the native full-screen alarm. All lettering is bundled offline; the actual timetable, history, restrictions, muezzin recordings, per-prayer sound modes, downloads, permissions, exports and restore remain connected to the existing implementation. There is no sample timetable or simulated alarm state in the installed UI.

The retained alarm fixes: phone vibrate/silent modes suppress audio, Quiet is reduced and reapplied on preference changes, and only previews accept a volume override. Test alarms follow the current (or next) prayer’s sound preference. Leaving the full-screen alarm stops playback; volume keys stop it through activity handling and a media session; screen-off events stop playback; screen-on events are ignored so that Android can wake the display for the alarm popup. Notification dismissal has a Stop intent. System alarm volume is never raised or restored by Noor. No new controls were added.

The widget now follows the supplied Nothing-style reference: charcoal rounded card, native dot-matrix lettering, red next-prayer panel, live remaining minutes, current-prayer marker and six-row timetable. It displays Tallinn and the Gregorian/Hijri date, with cached AlAdhan Midnight when available. The reference-style widget uses 24-hour start times; the app timetable remains 12-hour AM/PM. Narrow placements adapt to a compact layout. It is drawn at each widget size, not a stretched screenshot, and uses minute/boundary refreshes. No new settings were added.

The timetable shows start–end ranges for all five prayers in 12-hour AM/PM format. Fajr ends at sunrise; Dhuhr, Asr and Maghrib end at the next prayer; Isha ends at the following day’s Fajr, explicitly marked next day. The next date is fetched for whichever timetable date you select. Missing next-day data is shown as unavailable. Preferred and necessary periods differ by school; these are display intervals.

Prayer-start notifications are now scheduled for every prayer, including Quiet and Silent, even without a downloaded adhan. Visual reminders use their own notification category; the optional adhan service keeps its separate Stop action and popup. Enable prayer reminders in Alarms and allow Android notifications. Silent never starts playback; Quiet now uses a lower player gain. Notification delivery still follows Android permission and notification-category settings.

The prayer timetable remains MWL with standard 1× Asr. Restricted-period margins are separately configured nafl precautions, not an MWL-issued timetable or certified fiqh boundaries. Defaults: 20 minutes after sunrise, 10 before Dhuhr, 20 before sunset. Match these estimates to trusted local guidance. Shafi’i is the default guidance school, with no noon reminder on Fridays; Hanbali includes noon; Maliki omits noon. After-Fajr/Asr reminders activate only when those salah are checked as completed. Exceptions differ by school; an inactive reminder is not a ruling that prayer is permitted.

The widget defaults to 4×2 launcher cells, can shrink to 130×64dp (subject to launcher grid) and expand in both directions. Large layouts add the five prayer times; Android 12+ receives exact layouts for the sizes advertised by the launcher, with a fallback for older/other launchers. Existing placements keep their current size; remove/re-add once for the new default, or long-press and drag the resize handles.

Install over 0.3.0, 0.4.0, 0.5.0, 0.6.0 or 0.7.0 to retain history and downloaded data; the private development signing key is restored from the previous build artifact. Back up history before updates as usual.

Sources: https://aladhan.com/calculation-methods ; https://www.dar-alifta.org/en/fatwa/details/4052/disliked-prayer-times ; https://sunnah.com/muslim:831 ; https://sunnah.com/bukhari:586 ; https://seekersguidance.org/answers/guidance-answers/in-shafii-fiqh-are-there-any-forbidden-times-for-tahiyyat-al-masjid/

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
5. Enable prayer reminders. Select the muezzin and Loud, Quiet or Silent separately for each prayer.
6. Set the device's **alarm volume** to an audible level and run Test alarm in 15 seconds with the screen locked.

Loud uses the full available alarm-stream volume; Quiet uses reduced player gain; Silent plays no sound and still schedules a visual reminder. The app does not override system volume, Do Not Disturb, or route sound around connected Bluetooth devices. The closest upcoming prayer alarm may appear in Android's system alarm indicator.

## Implemented behavior

- Current-waqt hero with live countdown and remaining-time bar; sunrise interval is correctly separate from Fajr.
- Distinct Fajr dawn, Dhuhr daylight, Asr afternoon, Maghrib sunset and Isha moon-and-stars backgrounds.
- Isha display convention runs until next Fajr. This is a timetable interval, not a ruling about preferred or necessary prayer periods.
- Android AlarmManager alarm-clock events, one pending event per prayer; each receiver schedules the following occurrence.
- Foreground media playback using the alarm audio stream, audio focus, wake lock during playback, completion/timeout cleanup, and Stop notification action.
- Reboot, app-update, clock/timezone-change, and exact-permission-grant rescheduling. Startup does not play old alarms. Alarm deliveries more than 10 minutes late are skipped.
- Local cached calendar and local recordings, so scheduled alarms need no internet after setup. Offline calendar expiry is displayed; downloads must be refreshed before expiry.
- Persistent per-device history, selectable dates, GitHub-style completion graph and JSON export using Android's file picker.
- A responsive local WebView interface backed by native permissions, persistence, scheduling and playback; it is not a browser timer or a hosted website shortcut.

The app must be opened and set up once on each device. After reboot, unlock the device once. Android force-stop prevents future operation until the app is reopened. OEM restrictions may require additional device-specific settings. History is local to each device; no cloud sync is implemented.

## Required validation before relying on it

- Completed: Android compile and lint, JavaScript syntax, 11 countdown boundary checks (synthetic fixtures), and six Android 15 emulator instrumentation tests covering navigation, 12-hour timetable ranges, widget layouts, actual background alarm delivery, the Stop action, and Silent prayer notifications without downloaded audio. Samsung launcher widget placement and notification behavior still require testing on physical devices.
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

Widget visual reference supplied by the user: https://c.nothing.tech/screenshots/CwyNHb7MyAJ0Kw52r1kkJ.png . The native render was inspected at compact, standard, tall and wide sizes. Remove/re-add the widget once to request the new 4×2 default; existing placements can be resized. The Android 15 emulator passed all six instrumentation tests, including live sound preferences, vibrate suppression, volume-key silencing and screen-off silencing. Samsung-specific physical-device behaviour still needs checking on the device.

Noor 0.7 validation: all six Android 15 emulator instrumentation tests passed, including dot-matrix rendering, live 12-hour timetable ranges, saved salah checkmarks, voice selection and per-prayer sound settings, phone/tablet overflow checks, native alarm Stop, vibrate/quiet policy and hardware silencing. The phone WebView render was visually inspected. The APK uses the same signing identity as 0.6.0 and installs as an update.

Noor 0.7.1 validation: Android build, lint, JavaScript checks and all six Android 15 emulator tests passed. The updated background alarm test schedules the alarm while the display is asleep, requires AlarmActivity to become resumed automatically without a manual activity launch, checks the full-screen notification intent and that playback continues after wake-up, then stops the adhan through the actual button. Existing quiet/vibrate, hardware-button and silent-reminder tests also pass. The first CI attempt could not boot its emulator because the runner lacked disk space; the workflow now frees unused .NET SDK space on the temporary runner before starting Android. Signing identity is preserved for update installation over 0.7.0.
