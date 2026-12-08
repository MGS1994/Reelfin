<!-- AUTO_VERSION_START -->
# ReelFin (v0.2.0)
<!-- AUTO_VERSION_END -->

<!-- AUTO_DESCRIPTION_START -->
A modern, fluid **Jellyfin** cinema streaming client (**v0.2.0**) available as both a **native Android app** (Kotlin, Jetpack Compose, Media3 ExoPlayer + Jellyfin FFmpeg all-codec decoder) and an **installable Web / PWA client** (React, TypeScript, Tailwind CSS, HLS.js).
<!-- AUTO_DESCRIPTION_END -->

---

## Quick Download

<!-- AUTO_DOWNLOAD_START -->
- **Latest Android APK (v0.2.0)**: [Download ReelFin-v0.2.0.apk](https://github.com/MGS1994/Reelfin/releases/download/v0.2.0/ReelFin-v0.2.0.apk)
- **All Releases & History**: [View GitHub Releases](https://github.com/MGS1994/Reelfin/releases)
<!-- AUTO_DOWNLOAD_END -->

---

## Latest Release Notes

<!-- AUTO_RELEASE_NOTES_START -->
### v0.2.0
- Redesigned Android app with edge-to-edge fluid transitions, floating frosted-glass navigation dock, swipeable full-bleed hero carousel, shimmer skeletons, and tactile spring touch feedback.
- Upgraded player to Media3 ExoPlayer 1.6.1 + Jellyfin FFmpeg all-codec decoder (AC3, E-AC3, DTS, TrueHD, FLAC, Opus, HEVC, VP9, AV1) with instant embedded audio/subtitle switching and frosted slide-in settings drawer.
- Added fully automated GitHub Release publishing with auto-incremented versions, commit release notes, and README synchronization on every push to `main`.

_See [CHANGELOG.md](CHANGELOG.md) for full release history._
<!-- AUTO_RELEASE_NOTES_END -->

---

## Features

### Native Android App (`android-app/`)
- **Modern Fluid Cinema UI** — True edge-to-edge transparent system bars, swipeable full-bleed hero carousel, floating translucent glass bottom dock, spring press physics, shimmer loading skeletons, and 150 MB Coil disk/memory artwork cache.
- **Persistent Encrypted Login** — Sign in once with username/password or **Quick Connect**; credentials stay securely saved across app restarts via `EncryptedSharedPreferences`.
- **All-Codec Cinema Player (Media3 ExoPlayer + Jellyfin FFmpeg)**
  - Hardware acceleration + bundled FFmpeg decoder fallback for AC3, E-AC3, DTS, TrueHD, FLAC, Opus, Vorbis, HEVC, VP9, and AV1
  - Instant zero-rebuffer embedded MKV/MP4 audio & subtitle track switching plus external WebVTT subtitles
  - Automatic landscape immersive fullscreen with keep-screen-awake and frosted-glass controls
  - **Double-tap** left/right to seek ±10 seconds and **vertical swipe gestures** for brightness (left) & volume (right)
  - Slide-in frosted **Audio, Subtitles, Quality, Playback Speed (`0.5x`–`2.0x`), and Chapters** drawer
  - **Screen Lock**, **Rotate**, **Fit / Zoom / Fill** aspect ratio, **Direct Play** with automatic **HLS transcode fallback**, **Up Next** card, and live watch-progress sync
- **Library Browsing** — Continue Watching, Next Up, Movies, Series with Season/Episode picker & Cast & Crew, Genre filters, My List (Favorites), Watched sync, and instant Search.
- **Local LAN Support** — Connects directly to `http://192.168.x.x` Jellyfin servers on home Wi-Fi as well as `https://` remote servers.

### Web & PWA Client (`src/`)
- Installable Progressive Web App with offline UI caching and mobile bottom navigation.
- Direct Play & adaptive HLS (`hls.js`) cinema video player with keyboard shortcuts (`Space`, `J`/`L`, `←`/`→`, `F`, `M`, `C`).
- Built-in **Open Cinema Archive** showcase mode for instant playback before connecting your own Jellyfin server.

---

## Automated Releases (CI/CD)

Every push to `main` automatically runs `.github/workflows/build-android-apk.yml`:
1. Computes the next semantic version (`v0.2.0` → `v0.2.1` → `v0.2.2`...) and monotonically increasing Android `versionCode`.
2. Builds the versioned Android APK (`ReelFin-vX.Y.Z.apk`) with the live release version stamped into the app.
3. Generates commit-based release notes, updates `README.md` and `CHANGELOG.md` (committed with `[skip ci]` to prevent loops), and publishes a live **GitHub Release** with the APK attached.
4. To jump to a new `minor` (e.g. `v0.3.0`) or `major` (e.g. `v1.0.0`) version, open **Actions → Build & Release ReelFin Android APK → Run workflow** and select the desired bump level.
5. *(Optional)* To also auto-update the GitHub repository's top-right **About** description on every release, add a Fine-Grained Personal Access Token with *Repository Administration: Read & Write* as a repository secret named `REPO_ADMIN_TOKEN`.

---

## Build Locally

### Android Studio
1. Open the `android-app/` folder in **Android Studio** (Ladybug / Meerkat or newer).
2. Wait for Gradle to sync (Android SDK 35, JDK 17).
3. Click **Run** or choose **Build → Build APK(s)**.

### Web / PWA Client
```bash
npm install
npm run dev
```
Open `http://localhost:3000` in your browser, or run `npm run build` for a production build.

---

## Privacy & Security

- ReelFin communicates **directly** with your self-hosted Jellyfin server—no third-party proxy or telemetry servers are used.
- On Android, session tokens are stored locally using `EncryptedSharedPreferences`. On the web client, session tokens remain in browser memory for the active tab.
