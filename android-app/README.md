# ReelFin for Android (Native Kotlin + Jetpack Compose + Media3 ExoPlayer)

This folder contains the native Android Studio project for **ReelFin**, built with:
- **Kotlin & Jetpack Compose (Material 3)** — Obsidian dark cinema UI with bottom tab navigation
- **AndroidX Media3 ExoPlayer** — Hardware-accelerated Direct Stream playback with automatic HLS transcoding fallback and live Jellyfin progress sync
- **Jellyfin REST API** — Username/Password authentication, Quick Connect polling, Continue Watching, Movies, Series, Episodes, and Search
- **Picture-in-Picture & LAN Support** — Preconfigured for both HTTPS reverse proxies and local LAN Jellyfin servers (`http://192.168.x.x:8096`)

## Build the APK in Android Studio

1. Download or export this project and open the `android-app/` folder in **Android Studio** (Koala / Ladybug / Meerkat or newer).
2. Let Gradle sync dependencies (Android SDK 35, JDK 17).
3. Connect an Android device (or launch an emulator) and click **Run**, or choose **Build → Build Bundle(s) / APK(s) → Build APK(s)** to generate a standalone `.apk`.
