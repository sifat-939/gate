# Gate

Minimal, frosted-glass typing gate and session timer for **Android 12+** (`minSdk 31`, `targetSdk 35`). Designed to stop mindless app opening with zero ads, zero tracking, and zero internet access.

<p align="center">
  <img src="store-assets/01-app-selector.png" width="21%" alt="App Selector" />
  <img src="store-assets/02-typing-gate.png" width="21%" alt="Typing Gate" />
  <img src="store-assets/03-duration-slider.png" width="21%" alt="Duration Slider" />
  <img src="store-assets/04-floating-timer.png" width="21%" alt="Floating Timer" />
</p>

## Features

- **App Selector & Search:** Toggle which installed apps are guarded.
- **2-Line Frosted-Glass Challenge:** Opening a gated app shows a 10-group (59-character) randomized lowercase + digit code with paste blocked.
- **Flexible Session Timer (5m – 120m):** After typing the code, choose how long you want to use the app in 5-minute steps (default `15m`).
- **5 Daily 3-Minute Bonus Sessions:** Tap `3m · 5` for quick checks without typing the code.
- **Draggable Corner Countdown & Auto-Exit:** A tiny frosted-glass pill (`15:00 → 00:00`) stays visible and automatically returns to the Home screen when time expires.
- **100% Offline & Private:** No `INTERNET` permission, `canRetrieveWindowContent="false"`, and all preferences stay locally on your device.

## Download & Setup (Android 12+)

1. Download the latest APK from [Releases](https://github.com/sifat-939/gate/releases/latest) and install it.
2. Open **Gate** and enable **Overlay** (`Display over other apps`) and **Accessibility** (accept the in-app disclosure, then enable **Gate**).
   - *Android 13+ sideload note:* If Accessibility is greyed out, open *Phone Settings → Apps → Gate → ⋮ menu → Allow restricted settings*.
3. Set Battery usage to **Unrestricted** if your device aggressively kills background services.
4. Toggle the apps you want to gate.

## Build from Source

```bash
./gradlew testDebugUnitTest assembleRelease
```

## Contributors

- **Sifat** ([@sifat-939](https://github.com/sifat-939)) — Creator & Maintainer
- **Claude** (Anthropic) — AI Development Partner
- **Antigravity** (Google DeepMind) — AI Development Partner

## Privacy & License

- [Privacy Policy](https://sifat-939.github.io/gate/privacy.html)
- Licensed under the [MIT License](LICENSE).
