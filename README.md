![Battery](grafica/copertina.png)

**English** · [Italiano](README.it.md)

Battery is an Android app that shows where your phone's charge goes: how many mAh each app and each component used, with the screen on and off, and what keeps the phone awake while you are not using it.

It works on any phone with Android 10 or later. No account and no ads: everything it reads stays on the phone. It uses the Internet only to look for updates, and you can turn that off.

<p>
  <a href="https://github.com/antoniocassanoo/batteria/releases/latest/download/batteria.apk"><img src="grafica/pulsanti/en-scarica.png" height="56" alt="Download the APK"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/antoniocassanoo/batteria"><img src="grafica/pulsanti/en-aggiorna.png" height="56" alt="Automatic updates with Obtainium"></a><br>
  <a href="#turn-on-full-data"><img src="grafica/pulsanti/en-completi.png" height="56" alt="Turn on full data"></a>
  <a href="https://github.com/antoniocassanoo/batteria/releases"><img src="grafica/pulsanti/en-versioni.png" height="56" alt="All versions"></a>
</p>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="grafica/schermate/en-scuro.webp">
  <img alt="The five screens: Now, Apps, Components, History, Wakeups" src="grafica/schermate/en-chiaro.webp">
</picture>

<sub>The screenshots use sample data; the apps shown do not exist.</sub>

## What it shows

- **Now**: current in mA, once a second, with power, voltage, temperature, charge in mAh and time left.
- **Apps**: mAh for each app, split into CPU, screen, mobile network, video, camera, Bluetooth, audio, GPS and more. Tap an app to see its network traffic, its alarms and what it did in the background.
- **Components**: the same numbers for the whole phone, and which apps used each component.
- **History**: charge, average current and temperature over time, with the periods when the screen was on or the phone was charging. Touch the chart to read a moment.
- **Wakeups**: the apps, alarms, kernel activity and signals that kept the phone from sleeping.

The interface is in English and Italian, in light and dark.

## Install

[Download the APK](https://github.com/antoniocassanoo/batteria/releases/latest/download/batteria.apk) from the phone, open it and allow the installation. The link always gives the latest version.

### Automatic updates

From version 1.2, Battery updates itself: when you open it, at most once a day, it asks GitHub for the latest version. If there is a new one, a notice appears: tap **Update**, and the app downloads it, checks it and hands it to Android, which asks you to confirm. The first time, Android also asks you to let Battery install apps.

You can turn the check off in **Now › Updates**. When it is off, Battery uses the Internet only if you tap "Check now" or "Update".

If you have version 1.1, install the new one over it by hand, just once. Updates keep your history and permissions.

#### With Obtainium

[Obtainium](https://github.com/ImranR98/Obtainium) is an alternative: a free and open-source app that keeps other apps up to date too. It checks this page and tells you about a new version even when Battery is closed.

1. Install Obtainium from [its website](https://obtainium.imranr.dev/).
2. On the phone, tap [Add Battery to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/antoniocassanoo/batteria) and confirm.

## Three levels of detail

| | What you get | What to do |
|---|---|---|
| **Right away** | Now and History | Nothing |
| **Estimate** | mAh for each app, estimated from the charge used while it was on screen | Turn on usage access for Battery: the app takes you to the right setting |
| **Full data** | The mAh Android counts for every app and component, plus Wakeups | Run one command from a computer, once. No root |

### Turn on full data

1. On the phone, open **Settings › About phone** and tap the build number seven times. Then, in **Developer options**, turn on **USB debugging**.
   - Xiaomi, Redmi and Poco: also turn on **USB debugging (Security settings)**.
   - Oppo, OnePlus and realme: also turn on **Disable permission monitoring**.
2. On the computer, install [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools), connect the phone with a cable and accept the prompt on its screen.
3. Run:

```
adb shell "pm grant app.batteria.dettaglio android.permission.DUMP; pm grant app.batteria.dettaglio android.permission.BATTERY_STATS; pm grant app.batteria.dettaglio android.permission.PACKAGE_USAGE_STATS; pm grant app.batteria.dettaglio android.permission.INTERACT_ACROSS_USERS"
```

The permissions survive restarts and app updates. You can turn USB debugging off again afterwards.

## Good to know

- Full data comes from Android's own battery statistics. How detailed they are depends on the Android version and on the phone maker: older versions do not split usage between screen on and off, and some phones do not report every component.
- Android restarts its statistics after a full charge. History keeps the app's own readings too, one about every 15 minutes, taken when the phone is already awake.
- The estimate only counts apps while they are on screen. Everything else goes under "Screen off and system".
- Tested on a phone with Android 17 and on emulators with Android 11, 12, 14 and 16.

## Permissions

| Permission | Why |
|---|---|
| `DUMP`, `BATTERY_STATS`, `INTERACT_ACROSS_USERS` | Read Android's battery statistics. Only granted from a computer |
| `PACKAGE_USAGE_STATS` | Know which app was on screen, and when |
| `QUERY_ALL_PACKAGES` | Show app names and icons |
| `RECEIVE_BOOT_COMPLETED` | Resume the 15-minute readings after a restart |
| `INTERNET` | Ask GitHub for the latest version and download it. No battery data is sent |
| `REQUEST_INSTALL_PACKAGES` | Hand the new version to Android, which asks you to confirm |

## Build

You need JDK 17 and the Android SDK (platform 37). The app is written in Java and uses no external libraries.

```
cd app
./gradlew assembleDebug
```

The APK is in `app/app/build/outputs/apk/debug/`.

## License

[GPL-3.0](LICENSE): you can use, change and share the app; if you distribute a version of it, its source code must stay open under the same license.
