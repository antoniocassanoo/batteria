#!/bin/bash
# Prova i tre livelli su un emulatore: niente permessi, stima, dati completi. Uso: ANDROID_SERIAL=emulator-5554 bash prove/livelli.sh <nome>
export MSYS_NO_PATHCONV=1; case "$ANDROID_SERIAL" in emulator-*) ;; *) echo "solo su emulatore"; exit 1;; esac
P=app.batteria.dettaglio; cd "$(dirname "$0")/.."; o=prove/foto/$1; mkdir -p "$o"
adb uninstall $P >/dev/null 2>&1; adb install -r app/app/build/outputs/apk/debug/app-debug.apk | tail -1
adb shell "dumpsys battery unplug; input keyevent 82; wm dismiss-keyguard"
giro() { adb logcat -c; adb shell am force-stop $P; for s in 0 1 2 3 4; do adb shell am start -W -n $P/.MainActivity --activity-clear-task --ei schermata $s >/dev/null; sleep 1.8; adb exec-out screencap -p > "$o/$1-$s.png"; done; echo "== $1"; adb logcat -d -s Batteria:* AndroidRuntime:E | grep -v beginning | cut -c1-200 | head -14; }
giro niente
adb shell appops set $P GET_USAGE_STATS allow; giro stima
adb shell "for p in DUMP BATTERY_STATS PACKAGE_USAGE_STATS INTERACT_ACROSS_USERS; do pm grant $P android.permission.\$p; done"; giro completi
adb shell am start -W -n $P/.MainActivity >/dev/null; adb shell dumpsys batterystats --usage > "$o/usage.txt"; adb shell dumpsys batterystats -c > "$o/c.txt"; wc -l "$o"/*.txt | head -2
