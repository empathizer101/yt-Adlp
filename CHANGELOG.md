# Changelog - `yt-Adlp` (Android Wrapper for YT-DLP)

All notable changes to the **`yt-Adlp`** Android project and `.apk` builds are documented in this file.

> **Build Versioning Policy**: Every new build outputs its `.apk` artifact(s) into a new versioned folder (e.g., `dist_v0.2.0/`, `dist_v0.3.0/`, `dist_v1.0.0/`) alongside `CHANGELOG.md`, `README.md`, and `yt-dlp.conf` so existing `build_v*` and `dist_v*` outputs are never overwritten. Every release carries a matching `vX.Y.Z` Git tag.

---

## [v0.1.0] - 2026-12-07

### Added
- **Feasibility Study & Requirements Blueprint ([`REQUIREMENTS.md`](REQUIREMENTS.md))**:
  - Completed technical feasibility assessment (`GO`) for wrapping `yt-dlp`, `FFmpeg`/`FFprobe`, and `QuickJS` on non-rooted Android phones using Kotlin, Jetpack Compose (Material 3), and `youtubedl-android` (`0.18.1`).
  - Audited existing workspace assets (`assets/`, `yt-dlp.conf`, `Copied-from-yt-dlp-gui/` v1.3.1 reference) and host Windows build environment (`git`, `gh`, `python`, JDK 25; identified JDK 17/21 + Android SDK CLI requirements).
  - Mapped the full feature-parity and Android adaptation matrix (Arctic & Deep Navy theme, Share Sheet receiver, Foreground Service progress notifications, `Downloads/yt-Adlp` + MediaScanner, WebView + `cookies.txt` authentication, YouTube IPv4/CDN/Auto-HLS stall mitigation, and OTA `yt-dlp` updates) across a 6-phase roadmap (`v0.2.0` → `v1.0.0`).
- **Project Foundation & Governance**:
  - Added [`README.md`](README.md), [`CHANGELOG.md`](CHANGELOG.md), and MIT [`LICENSE`](LICENSE) (`@empathizer101`).
  - Added [`.gitignore`](.gitignore) excluding reference Windows desktop files (`Copied-from-yt-dlp-gui/`, `yt-dlp.exe`, `ffmpeg/`), build artifacts, and sensitive local files (`cookies.txt`, keystores).
  - Added [`.agent/rules/no-overwrite-builds.md`](.agent/rules/no-overwrite-builds.md) enforcing non-destructive versioned `dist_vX.Y.Z/` APK outputs.
  - Preserved brand logo assets (`assets/yt-dlp-gui-logo.png`, `assets/yt-dlp-gui-logo-header.png`, `assets/yt-dlp-gui-logo.ico`) and baseline `yt-dlp.conf` configuration.
  - Initialized Git repository on `main` and published `empathizer101/yt-Adlp` on GitHub.
