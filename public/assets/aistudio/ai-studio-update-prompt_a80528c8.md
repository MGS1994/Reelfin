Copy and paste the entire prompt below into **Google AI Studio**:

---

```markdown
Please update the following three documentation/metadata files in the repository **without modifying any Kotlin source files, Gradle build files, `.github/workflows/`, `.github/scripts/`, or `package.json`**.

Keep all `<!-- AUTO_VERSION_START -->`, `<!-- AUTO_DESCRIPTION_START -->`, `<!-- AUTO_DOWNLOAD_START -->`, and `<!-- AUTO_RELEASE_NOTES_START -->` marker blocks in `README.md` completely intact so the automated GitHub Actions release script (`.github/scripts/update-release-docs.mjs`) continues to work.

### 1. Update `metadata.json`
Replace `metadata.json` with:

```json
{
  "name": "ReelFin",
  "description": "A modern Jellyfin & Nova-style SMB2/SMB3 cinema streaming client for Android, Android TV & Google TV with Media3 FFmpeg all-codec playback, zero-key metadata scraping, offline downloads, and Quick Connect.",
  "requestFramePermissions": [],
  "majorCapabilities": ["MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API"]
}
```

### 2. Update `android-app/README.md`
Replace `android-app/README.md` with:

```markdown
# ReelFin for Android, Android TV & Google TV

Native Kotlin + Jetpack Compose (Material 3) client for **Jellyfin** and **SMB2/SMB3 network shares**, powered by **AndroidX Media3 ExoPlayer 1.6.1** (`OkHttpDataSource` + Jellyfin FFmpeg all-codec decoder).

## Key Capabilities
- **Dual-Source Streaming**: Connect to **Jellyfin** servers (Direct Play + negotiated HLS transcoding, Quick Connect, multi-profile), **SMB2/SMB3** network shares (`smbj` with 1 MB read-ahead and auto-reconnect), or **Both** in one unified library.
- **Zero-Key SMB Scraper**: Recursive folder indexing with automatic Cinemeta, TVMaze, IMDb Suggest, and Wikipedia lookups plus `.nfo` and local folder artwork fallback.
- **Universal Phone & 10-Foot TV UI**: Adaptive bottom dock on phones/tablets and D-pad navigation rail on Android TV / Google TV with `WatchNextPrograms` Play Next sync and display frame-rate matching.
- **Offline Downloads**: Download movies and episodes from Jellyfin or SMB shares with cached subtitles for offline playback on phones and tablets.

## Build the APK in Android Studio

1. Open the `android-app/` folder in **Android Studio** (Ladybug / Meerkat or newer).
2. Let Gradle sync dependencies (Android SDK 35, JDK 17).
3. Connect an Android phone, tablet, Android TV, or Google TV device/emulator and click **Run**, or choose **Build → Build Bundle(s) / APK(s) → Build APK(s)** to generate a standalone `.apk`.
```

### 3. Update `README.md`
Update `README.md` to have the following content (preserving all `AUTO_*` markers):

- Keep `<!-- AUTO_VERSION_START -->` ... `<!-- AUTO_VERSION_END -->` (`# ReelFin (v0.12.0)`)
- Keep `<!-- AUTO_DESCRIPTION_START -->` ... `<!-- AUTO_DESCRIPTION_END -->`
- Keep `<!-- AUTO_DOWNLOAD_START -->` ... `<!-- AUTO_DOWNLOAD_END -->` under `## Download`, followed by a short sideloading/Play Protect note
- Keep `<!-- AUTO_RELEASE_NOTES_START -->` ... `<!-- AUTO_RELEASE_NOTES_END -->` under `## Latest Release Notes`
- Add `## Privacy & Security` (zero telemetry, direct connections, `EncryptedSharedPreferences` AES-256-GCM, local SQLite SMB catalog)
- Add `## Requirements & Source Modes` with a comparison table (`Jellyfin Server` | `SMB2/SMB3 Shares` | `Offline Downloads`)
- Keep `## Quick-Start Guide (Jellyfin & SMB)`, `## Features`, `## Automated Releases (CI/CD)`, and `## Build Locally`.

After making these edits, run `npm run lint && npm run build` to verify `.github/scripts/update-release-docs.mjs` dry-run passes without errors.
```
