<p align="center">
  <img src="assets/yt-dlp-gui-logo.png" alt="yt-Adlp Logo" width="120" />
</p>

# `yt-Adlp` — Android Wrapper for YT-DLP

> [!WARNING]
> **AI-Assisted ("Vibecoded") Experimental Project Disclaimer**  
> This project is an **experimental, AI-assisted ("vibecoded") personal project** created to study and test running a full-featured `yt-dlp` GUI wrapper natively on Android. Source code, UI behavior, and `.apk` builds are provided **as-is** and **subject to your own discretion** — review and test before relying on them for critical workflows, and always respect copyright laws and website terms of service.

An installable Android `.apk` wrapper and Material 3 GUI application for **[yt-dlp](https://github.com/yt-dlp/yt-dlp)** supporting **Android 7.0 (`minSdk 24`) through Android 15+ (`targetSdk 35`)** as a **Universal APK** (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`). Inspired by and modeled after the sibling Windows desktop wrapper **[empathizer101/yt-dlp-gui](https://github.com/empathizer101/yt-dlp-gui)**.

> **Current Status: `v0.2.0` — Universal Android `.apk` Built Locally (Kotlin + Jetpack Compose)**  
> Install `yt-Adlp-v0.2.0-universal.apk` from [GitHub Releases](https://github.com/empathizer101/yt-Adlp/releases) or `dist_v0.2.0/` after building locally.

---

## Key Features

- **Arctic & Deep Navy Material 3 UI**: Styled after `yt-dlp-gui` (`#EBF0F6`, `#F5F8FC`, `#98CCD3`, `#364E68`, `#132238`) with Light & Dark themes, custom Adaptive Launcher Icon from [`assets/`](assets/), and single-screen access to Settings, Tutorial, Changelog, and About.
- **Session Link Status Indicator & Color Legend**: Live URL status tracking (`Blue` = New, `Amber` = Downloading, `Dark Green` = Downloaded This Session with `(Nx)` repeat badge, `Red` = Failed).
- **Android Share Sheet Receiver (`ACTION_SEND`)**: Tap *Share → `yt-Adlp`* directly from YouTube, Chrome, X/Twitter, TikTok, Instagram, or Bilibili.
- **Video, Music & Playlist Presets**: 4K (`2160p` MP4/MKV), 2K (`1440p`), 1080p/720p/480p/360p MP4, MP3 (`320k / VBR 0`), M4A/AAC, FLAC, WAV, Original Audio, `--yes-playlist` organization, and Custom / Direct CLI mode.
- **Pre-Download Duplicate / Overwrite Guard**: Checks resolved filenames before downloading and prompts to **Overwrite**, **Duplicate (`Name (1).ext`)**, or **Cancel**.
- **Foreground Service & Scoped Storage**: Background downloads continue reliably with a live notification progress bar, `Cancel` action, and `WakeLock`; finished media is exported to `Downloads/yt-Adlp/` (or a user-selected SAF folder) and indexed via `MediaScannerConnection` so files appear immediately in Gallery, Music, and VLC.
- **Mobile-First Cookies & Auth**: Supports importing Netscape `cookies.txt` **plus** a built-in **WebView Login & One-Tap Cookie Exporter** (eliminating desktop browser extensions).
- **YouTube `yt-dlp-ejs`, CDN & Aria2c Support**: Bundles native **QuickJS (`libqjs.so`)** for YouTube JS challenges, defaults to **Force IPv4 + 2M Chunked CDN** with **2-timeout Auto-HLS (`m3u8`) fallback**, and includes an optional **Aria2c (`libaria2c.so`)** downloader toggle.
- **OTA Engine Updates & Diagnostics**: In-app `yt-dlp` updater (`STABLE` / `NIGHTLY` / `MASTER`), `yt-dlp.conf` editor, color-coded verbose (`-v`) console log, Self-Diagnostic check, and searchable Supported Sites Explorer (`1,740+`).

---

## Project Folder Layout

```text
yt-Adlp/
├── app/                      # Kotlin + Jetpack Compose Android app source & resources
├── assets/                   # Original brand logo PNGs & ICO
├── gradle/                   # Gradle 9.7.1 Wrapper
├── dist_vX.Y.Z/              # Versioned local APK release folders (gitignored; never overwritten)
├── legacy_windows_reference/ # Archived Windows yt-dlp-gui files & .exes (gitignored)
├── CHANGELOG.md              # Version history
├── HOW_TO_USE.txt            # User quick-start & cookies tutorial
├── REQUIREMENTS.md           # Feasibility analysis & architecture spec
├── yt-dlp.conf               # Default yt-dlp configuration template
└── LICENSE                   # MIT License (wrapper code) + third-party GPL-3.0 notice
```

---

## Building Locally on Windows (No Cloud CI Required)

1. Install **JDK 21 LTS** (e.g., `$env:LOCALAPPDATA\Android\jdk-21`) and **Android SDK Command-Line Tools** (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`).
2. Set `sdk.dir` in `local.properties` (and optionally `keystore.properties` for release signing; falls back to debug signing if omitted).
3. Build the Universal `.apk`:
   ```powershell
   $env:JAVA_HOME = "$env:LOCALAPPDATA\Android\jdk-21"
   .\gradlew.bat assembleRelease
   ```
4. Output APK: `app\build\outputs\apk\release\app-release.apk` (archived per release into `dist_vX.Y.Z\yt-Adlp-vX.Y.Z-universal.apk`).

---

## Credits, Assets & Open-Source Licenses

| Component / Project | Author / Upstream | Role in `yt-Adlp` | License |
| :--- | :--- | :--- | :--- |
| **`yt-Adlp` & `/assets` Logo** | **[@empathizer101](https://github.com/empathizer101)** | Android UI/UX, Kotlin wrapper, brand icons, docs | [MIT License](LICENSE) |
| **[`yt-dlp-gui`](https://github.com/empathizer101/yt-dlp-gui)** | **[@empathizer101](https://github.com/empathizer101)** | Sibling Windows GUI design & preset reference | MIT License |
| **[`yt-dlp`](https://github.com/yt-dlp/yt-dlp)** & `yt-dlp-ejs` | **yt-dlp contributors** | Core media extraction engine (`1,740+` sites) & EJS | The Unlicense |
| **[`youtubedl-android`](https://github.com/yausername/youtubedl-android)** (`0.18.1`) | **yausername** & **[JunkFood02](https://github.com/JunkFood02)** | Android embedded Python, `yt-dlp`, `FFmpeg`, `QuickJS`, & `aria2c` bridge | GPL-3.0 |
| **[`FFmpeg`](https://ffmpeg.org/)** | **FFmpeg team** | Stream muxing, transcoding, cover art & subtitle embedding (`libffmpeg.so`) | GPL-3.0 / LGPL |
| **[`QuickJS-NG`](https://github.com/quickjs-ng/quickjs)** | **Fabrice Bellard, Charlie Gordon & QuickJS-NG** | JavaScript runtime (`libqjs.so`) for YouTube `yt-dlp-ejs` | MIT |
| **[`aria2`](https://aria2.github.io/)** | **Tatsuhiro Tsujikawa** | Optional multi-connection downloader (`libaria2c.so`) | GPL-2.0+ |
| **Kotlin, Jetpack Compose, AndroidX** | **JetBrains & Google** | Modern Android UI framework, Material 3 & lifecycle APIs | Apache-2.0 |

> **Distribution License Note**: Wrapper code and original assets authored by `@empathizer101` are released under the [MIT License](LICENSE). Compiled `.apk` distributions bundle GPL-3.0 components (`youtubedl-android`, `FFmpeg`) and are provided in open-source compliance with GPL-3.0 with full source available in this repository.
