#!/usr/bin/env bash
# Keep visual evidence even when an instrumentation assertion fails.
set +e
gradle :app:connectedDebugAndroidTest
result=$?
adb logcat -d -s System.out:I
mkdir -p ui-proof
adb pull /sdcard/Android/data/ee.noor.prayer/files/ui-proof/. ui-proof/ || true
exit "$result"
