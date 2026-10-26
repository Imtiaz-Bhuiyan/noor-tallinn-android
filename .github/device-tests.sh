#!/usr/bin/env bash
# Print the captured phone render even when an instrumentation assertion fails.
set +e
gradle :app:connectedDebugAndroidTest
result=$?
adb logcat -d -s System.out:I
exit "$result"
