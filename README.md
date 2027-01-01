# X-VOID WiFi Analyzer

Starter Android project: Kotlin + Jetpack Compose, package `com.xvoid.wifianalyzer`.

## Build
1. Extract the ZIP.
2. Open the `XVoidWiFiAnalyzer` folder in Android Studio.
3. Use JDK 17 and allow Gradle sync/downloads.
4. Connect an Android device, enable Wi-Fi and (where required by Android) Location.
5. Run the `app` configuration.

## Current functionality
- Lists nearby Wi-Fi scan results exposed by Android.
- Shows SSID, BSSID, signal level (dBm), frequency and advertised security label.
- Sorts networks by signal strength.

## Android limitations
Android restricts scan frequency and result access. `startScan()` may be throttled or return cached results; the app displays results provided by the OS and does not guarantee a fresh scan each tap. Location permission and Location services may be required depending on Android version/device. This app does not crack passwords or bypass Wi-Fi authentication.

## Next development steps
Add scan timestamp/freshness indicators, a security explanation panel, exportable audit reports, and monitoring for a network the user administers.
