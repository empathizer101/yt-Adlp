<p align="center">
  <img src="assets/yt-dlp-gui-logo.png" alt="yt-Adlp Logo" width="120" />
</p>

# `yt-Adlp` — Android Wrapper for YT-DLP

An experimental Android wrapper and GUI application for **[yt-dlp](https://github.com/yt-dlp/yt-dlp)** designed to bring a clean, full-featured mobile downloading experience to Android OS phones as a standalone installable `.apk` — modeled after the sibling Windows desktop project **[empathizer101/yt-dlp-gui](https://github.com/empathizer101/yt-dlp-gui)**.

> **Current Status: `v0.1.0` — Feasibility & Requirements Specification Complete**  
> The feasibility study, asset audit, technical architecture, and 6-phase implementation roadmap are complete in [`REQUIREMENTS.md`](REQUIREMENTS.md). Next milestone: **Phase 1 (`v0.2.0`)** Android project bootstrap and diagnostic `.apk`.

> **Powered by yt-dlp & youtubedl-android**  
> Created and maintained by **[@empathizer101](https://github.com/empathizer101)** (`https://github.com/empathizer101/yt-Adlp`).  
> Media extraction, merging, and challenge solving will be powered by upstream **[yt-dlp](https://github.com/yt-dlp/yt-dlp)**, **[youtubedl-android](https://github.com/yausername/youtubedl-android)**, **FFmpeg**, and **QuickJS**.

---

## Planned Features & Architecture

- **Native Android Stack**: Built with **Kotlin + Jetpack Compose (Material 3)** and **`youtubedl-android` (`0.18.1`)**, bundling embedded CPython + `yt-dlp`, native `FFmpeg`/`FFprobe`, and **QuickJS (`libqjs.so`)** for YouTube `yt-dlp-ejs` challenges.
- **Arctic & Deep Navy UI**: Carries over the `#EBF0F6` / `#98CCD3` / `#364E68` / `#132238` palette from `yt-dlp-gui`, featuring a live **Session Link Status Indicator & Color Code Legend** (New, Downloading, Downloaded, Failed).
- **Android Share Sheet Integration**: Tap *Share → `yt-Adlp`* directly from YouTube, Chrome, X/Twitter, TikTok, Instagram, or Bilibili to queue downloads immediately.
- **Video, Music & Playlist Presets**: 4K/2K/1080p/720p MP4 & MKV video presets, MP3 (320k / VBR 0) / M4A / FLAC / WAV audio modes, `--yes-playlist` organization, Pre-Download Overwrite/Duplicate guard, and Custom CLI mode.
- **Foreground Service Downloads**: Persistent notification progress bar (`%`, speed, ETA, `Cancel` action) with `WakeLock` and automatic `MediaScanner` indexing into `Downloads/yt-Adlp`.
- **Mobile-First Auth & CDN Mitigation**: Netscape `cookies.txt` import + built-in **WebView Login Cookie Exporter**, YouTube Force IPv4 + 2M chunking + 2-timeout Auto-HLS (`m3u8`) fallback, and optional `aria2c` acceleration.
- **OTA Engine Updates & Diagnostics**: In-app `yt-dlp` updater, `yt-dlp.conf` editor, color-coded verbose (`-v`) log viewer, Self-Diagnostic screen, and Supported Sites Explorer (`1,740+` sites).

---

## Documentation & Tracking

- [`REQUIREMENTS.md`](REQUIREMENTS.md) — Full feasibility analysis, environment audit, Android adaptation matrix, and phased roadmap.
- [`CHANGELOG.md`](CHANGELOG.md) — Version history and release notes (`v0.1.0` onward).
- [`yt-dlp.conf`](yt-dlp.conf) — Default `yt-dlp` configuration template.
- [`LICENSE`](LICENSE) — MIT License.
