# Changelog - `yt-Adlp` (Android Wrapper for YT-DLP)

All notable changes to the **`yt-Adlp`** Android project and `.apk` builds are documented in this file.

> **Build Versioning Policy**: Every new build outputs its `.apk` artifact(s) into a new versioned folder (e.g., `dist_v0.2.0/`, `dist_v0.3.0/`, `dist_v1.0.0/`) alongside `CHANGELOG.md`, `README.md`, `HOW_TO_USE.txt`, and `yt-dlp.conf` so existing `build_v*` and `dist_v*` outputs are never overwritten. Every release carries a matching `vX.Y.Z` Git tag.

---

## [v0.2.0] - 2026-12-07

### Added — Full Kotlin + Jetpack Compose Android Application (`minSdk 24` / `targetSdk 35`)
- **Universal Android `.apk` (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`)**:
  - Built locally on Windows using **Kotlin 2.0.21**, **Jetpack Compose (Material 3)**, **AGP 8.7.3**, **Gradle 8.10.2**, and **`io.github.junkfood02.youtubedl-android:0.18.1`** (`library`, `ffmpeg`, `aria2c`) with `libqjs.so` (QuickJS) for YouTube `yt-dlp-ejs` challenges.
  - Supports **Android 7.0 (API 24)** through **Android 15+ (API 35)** (`android:extractNativeLibs="true"`, `useLegacyPackaging = true`).
- **Arctic & Deep Navy UI + Brand Icons**:
  - Styled with the `yt-dlp-gui` palette (`#EBF0F6`, `#F5F8FC`, `#98CCD3`, `#364E68`, `#132238`) plus Dark Navy theme toggle and Compose `@Preview` support.
  - Generated legacy (`API 24–25`) and Adaptive (`API 26+`) launcher icons from `assets/yt-dlp-gui-logo.png`.
- **Core Downloader, Presets & Session Tracking**:
  - Streamlined Home Screen with URL `Paste`/`Clear`, live **Session Link Status Indicator & Color Code Legend** (`Blue` New, `Amber` Downloading, `Dark Green` Downloaded with `(Nx)` repeat count, `Red` Failed).
  - All 20 Video (`MP4 Compatible`, `4K MP4/MKV`, `2K`, `1080p`, `720p`, `480p`, `360p`, `MKV`, `Force Recode`), Audio (`MP3 320k/VBR 0`, `M4A`, `FLAC`, `WAV`, `Original`), Playlist (`--yes-playlist`), and `Custom / Direct CLI Command` presets.
  - Pre-download `--simulate --print filename` check prompting **Overwrite**, **Duplicate (`Name (1).ext`)**, or **Cancel**.
- **Android OS Integrations**:
  - **Android Share Sheet (`ACTION_SEND`)** receiver to share URLs directly from YouTube, Chrome, X/Twitter, TikTok, Instagram, or Bilibili.
  - **Foreground Service (`FOREGROUND_SERVICE_DATA_SYNC`)** with live notification progress bar, `Cancel` action, and partial `WakeLock`.
  - **POSIX Staging → `MediaStore.Downloads` / SAF Export**: Downloads safely without Android 11–15 `EACCES` errors into `Downloads/yt-Adlp/` (or user-chosen SAF directory) and indexes files via `MediaScannerConnection` (with Android 7–9 `WRITE_EXTERNAL_STORAGE` fallback).
- **Mobile Auth, CDN Mitigation, Diagnostics & Updaters**:
  - **Built-in WebView Login & One-Tap Cookie Exporter** + system file picker import for Netscape `cookies.txt`, plus mobile Cookies Guide and actionable Auth Error dialog.
  - **YouTube CDN Mitigation**: Default **Force IPv4 + 2M Chunked CDN** (`-4`, `-N 4`, 20s timeout, 15 retries, exponential backoff), **Anti-Stall HLS (`m3u8`)** mode, **2-timeout Auto-HLS fallback**, and optional **Aria2c** (`libaria2c.so`) toggle.
  - In-app **OTA `Update yt-dlp`** (`STABLE` / `NIGHTLY` / `MASTER`), **`yt-dlp.conf` editor**, color-coded **Verbose (`-v`) Console Log** (Copy/Share/Clear), **Self-Diagnostic**, **Supported Sites Explorer (`1,740+`)**, **Quick-Start Tutorial**, **Changelog**, and **About** screen.
- **Workspace Cleanup & Documentation**:
  - Moved legacy Windows files (`Copied-from-yt-dlp-gui/`, `yt-dlp.exe`, `ffmpeg/`) cleanly into gitignored `legacy_windows_reference/`.
  - Added `HOW_TO_USE.txt`, AI-assisted ("vibecoded") project disclaimer, and full open-source credits/license attributions across `README.md`, `REQUIREMENTS.md`, and in-app About.

---

## [v0.1.0] - 2026-12-07

### Added
- **Feasibility Study & Requirements Blueprint ([`REQUIREMENTS.md`](REQUIREMENTS.md))**:
  - Completed technical feasibility assessment (`GO`) for wrapping `yt-dlp`, `FFmpeg`/`FFprobe`, and `QuickJS` on non-rooted Android phones using Kotlin, Jetpack Compose (Material 3), and `youtubedl-android` (`0.18.1`).
  - Audited existing workspace assets (`assets/`, `yt-dlp.conf`, `Copied-from-yt-dlp-gui/` v1.3.1 reference) and host Windows build environment (`git`, `gh`, `python`, JDK 25; identified JDK 17/21 + Android SDK CLI requirements).
  - Mapped the full feature-parity and Android adaptation matrix across a 6-phase roadmap (`v0.2.0` → `v1.0.0`).
- **Project Foundation & Governance**:
  - Added [`README.md`](README.md), [`CHANGELOG.md`](CHANGELOG.md), and MIT [`LICENSE`](LICENSE) (`@empathizer101`).
  - Added [`.gitignore`](.gitignore) and [`.agent/rules/no-overwrite-builds.md`](.agent/rules/no-overwrite-builds.md) enforcing non-destructive versioned `dist_vX.Y.Z/` APK outputs.
  - Preserved brand logo assets (`assets/`) and baseline `yt-dlp.conf` configuration.
  - Initialized Git repository on `main` and published `empathizer101/yt-Adlp` on GitHub.
