<!-- AUTO_VERSION_START -->
# ReelFin (v0.3.0)
<!-- AUTO_VERSION_END -->

[![Latest Release](https://img.shields.io/github/v/release/MGS1994/Reelfin?style=flat-square&color=f59e0b&label=Release)](https://github.com/MGS1994/Reelfin/releases/latest)
[![Android APK Build](https://img.shields.io/github/actions/workflow/status/MGS1994/Reelfin/build-android-apk.yml?branch=main&style=flat-square&label=Android%20APK)](https://github.com/MGS1994/Reelfin/actions/workflows/build-android-apk.yml)
![Android](https://img.shields.io/badge/Android-8.0%2B%20%7C%20Kotlin%20%7C%20Media3-3ddc84?style=flat-square&logo=android&logoColor=white)
![Web PWA](https://img.shields.io/badge/Web%20%2F%20PWA-React%20%7C%20Tailwind%20%7C%20HLS.js-38bdf8?style=flat-square&logo=react&logoColor=white)

<!-- AUTO_DESCRIPTION_START -->
A modern, fluid **Jellyfin** & **Nova-style SMB** cinema streaming client (**v0.3.0**) available as both a **native Android app** (Kotlin, Jetpack Compose, Media3 ExoPlayer + Jellyfin FFmpeg all-codec decoder + SMB2/SMB3) and an **installable Web / PWA client** (React, TypeScript, Tailwind CSS, HLS.js).
<!-- AUTO_DESCRIPTION_END -->

---

## Quick Download

<!-- AUTO_DOWNLOAD_START -->
- **Latest Android APK (v0.3.0)**: [Download ReelFin-v0.3.0.apk](https://github.com/MGS1994/Reelfin/releases/download/v0.3.0/ReelFin-v0.3.0.apk)
- **All Releases & History**: [View GitHub Releases](https://github.com/MGS1994/Reelfin/releases)
<!-- AUTO_DOWNLOAD_END -->

---

## Latest Release Notes

<!-- AUTO_RELEASE_NOTES_START -->
### v0.3.0
- Added three-option first-launch setup (**Jellyfin Server**, **SMB Network Shares**, or **Both**) with in-app mode switching and unified library filtering.
- Added Nova-style native **SMB2/SMB3** player & scraper with local Wi-Fi LAN discovery, raw folder browsing, local `.nfo`/artwork + **TMDB** scraping, **Fix Match**, auto-loaded `.srt`/`.ass`/`.vtt` subtitles, and local resume/watched tracking.
- Updated automated GitHub Release publishing to auto-increment minor versions (`v0.3.0` → `v0.4.0` → `v0.5.0`...) on every push to `main`.

_See [CHANGELOG.md](CHANGELOG.md) for full release history._
<!-- AUTO_RELEASE_NOTES_END -->

---

## Quick-Start Guide (Jellyfin, SMB & TMDB)

### 1. Choose Your Source Mode
On first launch, choose how you want to stream in ReelFin:
- **Jellyfin Server** — Stream from your self-hosted Jellyfin server with watch sync.
- **SMB Network Shares** — Stream directly from Windows PCs, NAS boxes, or Samba shares with Nova-style poster scraping and raw folder browsing.
- **Both (Jellyfin + SMB)** — Combine both libraries into one unified cinema home screen with quick `All / Jellyfin / SMB` filtering.

You can switch modes or add/remove sources anytime from the top-right **Account / Sources** icon.

### 2. Connect a Jellyfin Server
1. Enter your local LAN URL (e.g. `http://192.168.1.10:8096`) or remote `https://` address.
2. Sign in with your username/password or switch to **Quick Connect** to approve from another logged-in Jellyfin device.

### 3. Connect SMB Shares & Scrape Your Library (Nova-Style)
1. Open the **Folders** tab (or complete the SMB setup screen on first launch).
2. Tap **Scan LAN** to auto-discover Windows PCs and NAS devices on your Wi-Fi, or tap **+** to enter a host/IP, share name (e.g. `Movies` or `Media`), and login (or enable **Guest / Anonymous**).
3. Tap a connected share to browse folders and play any video directly—adjacent `.srt`, `.ass`, `.ssa`, and `.vtt` subtitles (including `Subs/` subfolders) load automatically.
4. To populate the scraped **Movies** and **Series** shelves with posters and episode tracking, open a folder and tap **Index & Scrape This Folder** (`Auto-Detect`, `Movies Only`, or `TV Shows Only`).

### 4. Enable Optional Free TMDB Scraping
- Local `.nfo` metadata files and folder artwork (`poster.jpg`, `folder.jpg`, `fanart.jpg`) work automatically with zero setup.
- For automatic online posters, backdrops, ratings, cast, and episode titles, create a free **TMDB v3 API key** at [themoviedb.org/settings/api](https://www.themoviedb.org/settings/api), tap the **Key** icon in the **Folders** tab, paste your key, and tap **Rescan All**.
- If any movie or TV show matches the wrong title, open its detail screen and tap **Fix Match (TMDB Scraper)** to pick the exact match.

---

## Features

### Native Android App (`android-app/`)
- **Dual-Source Setup (Jellyfin, SMB, or Both)** — First-launch 3-option mode picker to use **Jellyfin**, **Nova-style SMB2/SMB3 Network Shares**, or **Both** unified in one library (switchable anytime in Settings).
- **Nova-Style SMB2/SMB3 Player & Scraper** — Automatic local Wi-Fi network scan (NSD + LAN port-445) & manual share setup, raw folder browser, recursive folder indexing with local `.nfo`/artwork fallback + **TMDB** online poster/cast/episode scraping, manual **Fix Match**, auto-loaded `.srt`/`.ass`/`.ssa`/`.vtt` subtitles from SMB folders, and local SQLite resume/watched tracking.
- **Modern Fluid Cinema UI** — True edge-to-edge transparent system bars, swipeable full-bleed hero carousel, floating translucent glass bottom dock, spring press physics, shimmer loading skeletons, and 150 MB Coil disk/memory artwork cache.
- **Persistent Encrypted Login & Credentials** — Jellyfin tokens, SMB passwords, and optional TMDB API keys stay securely stored across restarts via `EncryptedSharedPreferences`.
- **All-Codec Cinema Player (Media3 ExoPlayer + Jellyfin FFmpeg)**
  - Hardware acceleration + bundled FFmpeg decoder fallback for AC3, E-AC3, DTS, TrueHD, FLAC, Opus, Vorbis, HEVC, VP9, and AV1
  - Direct seekable SMB2/SMB3 streaming (512 KB read-ahead buffer) and Jellyfin Direct Play + automatic HLS transcode fallback
  - Instant zero-rebuffer embedded MKV/MP4 audio & subtitle track switching plus external WebVTT / SRT / ASS subtitles
  - Automatic landscape immersive fullscreen with keep-screen-awake, frosted-glass controls, **double-tap ±10s**, **brightness/volume swipe gestures**, slide-in **Audio / Subtitles / Quality / Speed / Chapters** drawer, **Lock**, **Rotate**, **Fit / Zoom / Fill**, and **Up Next** card.
- **Library Browsing** — Continue Watching, Next Up, Movies, Series with Season/Episode picker & Cast & Crew, Genre filters, My List (Favorites), Watched sync, and instant Search.
- **Local LAN Support** — Connects directly to `http://192.168.x.x` Jellyfin servers and SMB shares on home Wi-Fi as well as `https://` remote servers.

### Web & PWA Client (`src/`)
- Installable Progressive Web App with offline UI caching and mobile bottom navigation.
- Direct Play & adaptive HLS (`hls.js`) cinema video player with keyboard shortcuts (`Space`, `J`/`L`, `←`/`→`, `F`, `M`, `C`).
- Built-in **Open Cinema Archive** showcase mode for instant playback before connecting your own Jellyfin server.

---

## Automated Releases (CI/CD)

Every push to `main` automatically runs `.github/workflows/build-android-apk.yml`:
1. Computes the next semantic minor version (`v0.3.0` → `v0.4.0` → `v0.5.0`...) and monotonically increasing Android `versionCode` (`300` → `400` → `500`...).
2. Builds the versioned Android APK (`ReelFin-vX.Y.0.apk`) with the live release version stamped into the app.
3. Generates commit-based release notes, updates `README.md` and `CHANGELOG.md` (committed with `[skip ci]` to prevent loops), and publishes a live **GitHub Release** with the APK attached.
4. To trigger a custom `patch` or `major` (e.g. `v1.0.0`) release, open **Actions → Build & Release ReelFin Android APK → Run workflow** and select the desired bump level.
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

- **Direct Local & Server Connections**: ReelFin communicates **directly** with your Jellyfin server and local LAN SMB shares—no third-party proxy, cloud relay, or telemetry servers are used.
- **Encrypted On-Device Credentials**: On Android, Jellyfin session tokens, SMB share passwords, and optional TMDB API keys are stored locally using `EncryptedSharedPreferences`. On the web client, session tokens remain in browser memory for the active tab.
- **Local SMB Catalog & Optional TMDB Lookups**: Scraped SMB metadata, cached folder artwork, and SMB resume/watched progress are stored solely in an on-device SQLite database. Online metadata requests to `api.themoviedb.org` occur only if you choose to add a TMDB API key.
