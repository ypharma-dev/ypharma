#!/usr/bin/env bash
set -euo pipefail
exec > >(tee download-test.log) 2>&1
adb devices
adb shell cmd connectivity airplane-mode disable
adb shell svc wifi enable
./gradlew --no-daemon -PuniversalApk connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.younes.ypharma.DbDownloadDeviceTest --stacktrace
adb shell am force-stop com.ypharma.app
python3 ci/db-download-search-proof.py db-download-frames
