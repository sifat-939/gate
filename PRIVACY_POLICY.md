# Privacy Policy — Gate

**Effective Date:** 2026-12-17  
**App Name:** Gate (`com.sifat.appgate`)

## 1. Offline by Design — Zero Data Collection
Gate operates **100% offline** on your device and does not request the `INTERNET` permission. Gate does not collect, store, transmit, sell, or share any personal data, usage analytics, crash reports, or browsing/app activity with any third party.

## 2. AccessibilityService API Usage
Gate uses Android's `AccessibilityService` API strictly for its core self-control functionality:
- **What it does:** Detects when a user-selected application comes to the foreground so Gate can display the typing challenge overlay and automatically return to the Home screen when a timed session expires.
- **What it does NOT do:** `canRetrieveWindowContent` is explicitly disabled (`false`). Gate never reads screen text, notifications, passwords, or keystrokes inside other applications.
- **User Control:** You can disable Accessibility access at any time from Android Settings (`Settings -> Accessibility -> Gate`).

## 3. Display Over Other Apps Permission
Gate uses `SYSTEM_ALERT_WINDOW` solely to render the typing challenge, duration selector, and floating countdown pill over selected applications.

## 4. Local Storage
Your selected app list and daily bonus session count are stored locally in Android `SharedPreferences` (`MODE_PRIVATE`) on your device and are permanently deleted when you uninstall the app.

## 5. Contact
For questions regarding this policy, contact the developer via the Google Play Store listing.
