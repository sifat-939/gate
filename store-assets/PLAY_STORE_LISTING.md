# Google Play Console Listing Pack — Gate (`v1.2`)

## Store Listing
- **App Name:** `Gate`
- **Default Language:** `English (United States) – en-US`
- **App Category:** `Productivity` (or `Tools`)
- **Free or Paid:** `Free` (No ads, no in-app purchases)
- **Short Description (71/80 chars):**
  `Minimal frosted-glass typing gate & timer to stop mindless app opening.`

- **Full Description:**
  ```text
  Gate helps you break the habit of opening distracting apps automatically.

  Select the apps you want to guard. Whenever you open one, Gate displays a clean frosted-glass typing challenge with a randomized 2-line code (paste disabled). Once completed, pick how long you actually need (5m to 120m). A minimal floating timer stays in the corner and automatically exits to the Home screen when time is up.

  Need a quick check? Use one of your 5 daily 3-minute bonus sessions with a single tap—still auto-closing cleanly when the 3 minutes end.

  Key Features:
  • Minimal monochrome frosted-glass UI (Android 12+ cross-window blur)
  • App selector with instant search
  • 2-line randomized lowercase/digit challenge with anti-paste protection
  • Custom session timer slider (5m – 120m in 5-minute steps)
  • 5 daily 3-minute quick bonus sessions
  • Draggable floating corner countdown pill & automatic Home exit
  • 100% offline and open source: no internet permission, no ads, no analytics
  ```

## Graphic Assets (in `store-assets/`)
- **App Icon (512 × 512):** `store-assets/icon-512.png`
- **Feature Graphic (1024 × 500):** `store-assets/feature-graphic-1024x500.png`
- **Phone Screenshots (1080 × 1920):**
  1. `store-assets/01-app-selector.png`
  2. `store-assets/02-typing-gate.png`
  3. `store-assets/03-duration-slider.png`
  4. `store-assets/04-floating-timer.png`
- **Promo Video:** `store-assets/promo-demo.mp4`

## App Content & Policy Answers
- **Privacy Policy URL:**
  `https://sifat-939.github.io/gate/privacy.html`
- **Data Safety:**
  - Does your app collect or share any of the required user data types? → **No**
- **AccessibilityService API Declaration:**
  - *Why does your app need AccessibilityService?*
    `Gate uses the AccessibilityService API strictly to detect when a user-selected app enters the foreground so it can show a self-control typing prompt and return to the Home screen when the chosen timer expires. Gate sets canRetrieveWindowContent="false", does not request INTERNET permission, and never reads screen content or keystrokes in other apps.`
  - *Review Video Note:* Record a 20–30s screen recording directly on your Android phone showing: **Accessibility Disclosure → Enabling Accessibility → Opening a gated app → Typing/Timer**.
