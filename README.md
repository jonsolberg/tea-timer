# Tea Timer

A small tea timer for Android (8.0+) and Garmin watches. English and Swedish UI, follows the phone's language.

<p align="center">
  <img src="docs/screenshot-ready.png" width="260" alt="Tea Timer with black tea selected, ready to start">
  <img src="docs/screenshot-steeping.png" width="260" alt="Tea Timer counting down while the tea steeps">
  <img src="docs/screenshot-dark.png" width="260" alt="Tea Timer in the dark theme">
</p>

## Features
- 11 teas with steep time and water temperature, plus a custom timer
- Long-press a tea to change its time (saved; "Default" restores it)
- −30 s / +30 s during or before a brew
- Keeps running when the app is closed: countdown in the notification, alert with sound and vibration when done
- Screen stays on while the timer runs
- Auto, light or dark theme, English or Swedish – everything on one screen

| Tea | Time | Water |
|---|---|---|
| White tea | 4:00 | 80 °C |
| Green tea | 2:30 | 80 °C |
| Sencha | 1:30 | 70 °C |
| Jasmine tea | 3:00 | 80 °C |
| Oolong | 3:30 | 90 °C |
| Black tea | 4:00 | 95 °C |
| Earl Grey | 4:00 | 95 °C |
| Darjeeling | 3:00 | 90 °C |
| Pu-erh | 4:00 | 95 °C |
| Rooibos | 6:00 | 100 °C |
| Herbal tea | 6:00 | 100 °C |

Defaults live in `app/src/main/java/se/jonsolberg/teatimer/Tea.java`.

## Download

**[Download the latest APK](https://github.com/jonsolberg/tea-timer/releases/latest/download/TeaTimer.apk)** · [all releases](https://github.com/jonsolberg/tea-timer/releases)

To install the APK, allow your browser or file manager to *install unknown apps* when Android asks.

## Tea Timer for Garmin

<p align="center">
  <img src="docs/garmin-list.png" width="200" alt="Picking a tea">
  <img src="docs/garmin-ready.png" width="200" alt="Ready to brew">
  <img src="docs/garmin-brewing.png" width="200" alt="Brewing, with the ring">
</p>

The same teas, times and temperatures on Garmin watches (fenix, epix, Forerunner, Venu, Instinct …), in `garmin/`. Pick a tea and press START; UP/DOWN add or take 30 s (before brewing this changes the tea's saved time, MENU restores it). The watch buzzes and beeps when the tea is ready. Keep the app open while the tea steeps.

Download [TeaTimer-fenix7.prg](https://github.com/jonsolberg/tea-timer/releases/latest/download/TeaTimer-fenix7.prg) and copy it to the watch's `GARMIN/APPS` folder over USB. The *Garmin* workflow builds it, plus `TeaTimer.iq` for the Connect IQ Store, and needs the secrets `GARMIN_USERNAME`, `GARMIN_PASSWORD` and `CIQ_DEVELOPER_KEY_B64`.

## Building the APK

**Android Studio:** open this folder, let it sync, then *Build → Build App Bundle(s) / APK(s) → Build APK(s)*.
The APK ends up in `app/build/outputs/apk/debug/`.

**GitHub (no Android Studio needed):** push this folder to a GitHub repository. The included workflow
(`.github/workflows/build.yml`) builds the APK on every push. Open the run under the *Actions* tab and
download the `tea-timer-apk` artifact, unzip it and install the APK on the phone (allow installing from
unknown sources when asked).

Note: debug builds made on different machines are signed with different keys, so to install a build from
a different machine over an existing install you may need to uninstall the old one first.

## Support

Tea Timer is free, open source and has no ads. If you find it useful, you can
[support me on Ko-fi](https://ko-fi.com/jonsolberg) ❤️

[![Support me on Ko-fi](https://img.shields.io/badge/Ko--fi-support%20me-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/jonsolberg)

## License

Copyright © 2026 Jon Solberg

This program is free software: you can redistribute it and/or modify it under the terms of the
GNU General Public License as published by the Free Software Foundation, either version 3 of the
License, or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
[GNU General Public License](LICENSE) for more details.
