#!/bin/bash
# Disegna le schermate senza aprire l'app e le scarica. Uso: bash prove/foto.sh <cartella> [--ez esempio true] [--es lingua en]
# Con più dispositivi collegati: ANDROID_SERIAL=… bash prove/foto.sh …   «esempio» solo su un emulatore.
export MSYS_NO_PATHCONV=1; cd "$(dirname "$0")"; d=$1; shift; mkdir -p "$d"
adb logcat -c; adb shell am broadcast -f 0x10000020 -n app.batteria.dettaglio/.Foto "$@" >/dev/null
for i in $(seq 60); do adb logcat -d -s Batteria:* AndroidRuntime:E | grep -qE 'foto pronte|FATAL|E Batteria: foto' && break; sleep 0.5; done
adb logcat -d -s Batteria:* AndroidRuntime:E | grep -v beginning | cut -c1-220 | head -25
adb exec-out run-as app.batteria.dettaglio tar cf - -C files/foto . | tar xf - -C "$d"; ls "$d" | wc -l
