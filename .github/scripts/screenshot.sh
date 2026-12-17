#!/usr/bin/env bash
set -x
mkdir -p screenshots
APK=$(find app/build/outputs/apk/debug -name '*.apk' | head -1)
echo "APK=$APK"
adb wait-for-device
adb install -r "$APK"
# Glass Launcherをデフォルトホームに設定（失敗しても続行）
adb shell cmd role add-role-holder android.app.role.HOME jp.amulab.glasslauncher || true
adb shell am start -n jp.amulab.glasslauncher/.MainActivity
sleep 8
adb exec-out screencap -p > screenshots/home.png
# ドロワー（上スワイプ）
adb shell input swipe 540 1800 540 600 300
sleep 3
adb exec-out screencap -p > screenshots/drawer.png
adb shell input keyevent KEYCODE_BACK
sleep 2
# 編集モード（長押し）
adb shell input swipe 540 1200 540 1200 1200
sleep 3
adb exec-out screencap -p > screenshots/edit.png
ls -la screenshots/
