# ReelFin (v0.1.0)

A cinema-grade **Jellyfin** streaming client available as both a **native Android app** (Kotlin, Jetpack Compose, AndroidX Media3 ExoPlayer) and an **installable Web / PWA client** (React, TypeScript, Tailwind CSS, HLS.js).

---

## Features

### Native Android App (`android-app/`)
- **Persistent Encrypted Login** — Sign in once with username/password or **Quick Connect**; credentials stay securely saved across app restarts via `EncryptedSharedPreferences`.
- **Full-Screen Cinema Player (Media3 ExoPlayer)**
  - Automatic landscape immersive fullscreen with keep-screen-awake
  - Auto-hiding playback controls with seekbar and timecodes
  - **Double-tap** left/right to seek ±10 seconds
  - **Vertical swipe gestures** for brightness (left) and volume (right)
  - **Screen Lock**, **Rotate**, and **Fit / Zoom / Fill** aspect ratio toggle
  - **Subtitles (WebVTT)**, **Audio Track**, **Playback Speed** (`0.75x`–`2.0x`), and **Chapters**
  - **Direct Play** with automatic **HLS transcoding fallback** (`1080p`, `720p`, `480p`)
  - Automatic **Up Next** prompt and live watch-progress sync back to Jellyfin
- **Library Browsing** — Home hero spotlight, Continue Watching, Next Up, Movies, Series with Season/Episode picker, My List (Favorites), Watched status toggle, and Search.
- **Local LAN Support** — Connects directly to `http://192.168.x.x` Jellyfin servers on home Wi-Fi as well as `https://` remote servers.

### Web & PWA Client (`src/`)
- Installable Progressive Web App with offline UI caching and mobile bottom navigation.
- Direct Play & adaptive HLS (`hls.js`) cinema video player with keyboard shortcuts (`Space`, `J`/`L`, `←`/`→`, `F`, `M`, `C`).
- Built-in **Open Cinema Archive** showcase mode for instant playback before connecting your own Jellyfin server.

---

## Get the Android APK

### Option 1: Build Automatically on GitHub (No Android Studio Required)
1. Open the **Actions** tab in this repository.
2. Select **Build ReelFin Android APK** (runs automatically on pushes to `android-app/`, or click **Run workflow**).
3. When the build completes, scroll to **Artifacts** and download **ReelFin-Android-APK**.
4. Unzip the download on your Android device and install `app-debug.apk`.

### Option 2: Build Locally in Android Studio
1. Clone this repository and open the `android-app/` folder in **Android Studio** (Koala / Ladybug / Meerkat or newer).
2. Wait for Gradle to sync (Android SDK 35, JDK 17).
3. Click **Run** to deploy directly to a connected device, or select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

---

## Run the Web / PWA Client Locally

### Prerequisites
- Node.js 20+ (or Bun)

### Setup
```bash
npm install
npm run dev
```

Open `http://localhost:3000` in your browser. To create a production build:

```bash
npm run build
```

> **Note on HTTPS & Local Servers:** When using the **Web client** from an `https://` host, browsers block plain `http://192.168.x.x` requests due to mixed-content rules. Use an `https://` reverse proxy (Caddy, Nginx Proxy Manager, Tailscale Serve, or Cloudflare Tunnel) for remote web access—or install the **native Android APK**, which supports local `http://` LAN servers directly.

---

## Project Structure

```text
.
├── android-app/                      # Native Android Studio project (Kotlin + Jetpack Compose + Media3)
│   └── app/src/main/java/com/reelfin/android/
│       ├── data/                     # Jellyfin REST API, models, encrypted SessionManager
│       └── ui/                       # Compose screens, dark cinema theme, ExoPlayer cinema player
├── .github/workflows/
│   └── build-android-apk.yml         # Automated GitHub Actions APK build pipeline
├── public/                           # PWA manifest icons & SVG brand mark
└── src/                              # React + Vite + TypeScript Web / PWA client
```

---

## Privacy & Security

- ReelFin communicates **directly** with your self-hosted Jellyfin server—no third-party proxy or telemetry servers are used.
- On Android, session tokens are stored locally using `EncryptedSharedPreferences`. On the web client, session tokens remain in browser memory for the active tab.
