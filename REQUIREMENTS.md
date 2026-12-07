# `yt-Adlp` — Feasibility Study, Requirements & Architecture Specification

**Project**: `yt-Adlp` (Android Wrapper for YT-DLP)  
**Author**: `@empathizer101`  
**Target Output**: Installable Android `.apk` delivering feature parity with [`yt-dlp-gui` (`v1.3.1`)](https://github.com/empathizer101/yt-dlp-gui)  
**Baseline Version**: `v0.1.0` (2026-12-07)

---

## 1. Project Overview & Feasibility Verdict

### Goal
Build an installable Android application (`.apk`) that wraps **`yt-dlp`**, **`FFmpeg`/`FFprobe`**, and **`QuickJS`** (`qjs`) to provide a clean, self-contained mobile downloading experience comparable to the portable Windows desktop wrapper `yt-dlp-gui` (`v1.3.1`), without requiring root access or Termux setup.

### Feasibility Verdict: **Highly Feasible (`GO`)**
All core capabilities of `yt-dlp-gui` can be brought to non-rooted Android OS phones cleanly by using native Android packaging (`Kotlin` + `Jetpack Compose` + `youtubedl-android` `0.18.1`), alongside targeted mobile adaptations for storage, background execution, share intents, and cookie authentication.

### Why Windows Binaries Cannot Be Reused Directly
The root workspace currently contains Windows x86_64 PE executables (`yt-dlp.exe`, `ffmpeg.exe`, `ffprobe.exe`, `qjs.exe`). These binaries cannot execute on Android because:
1. **CPU & OS ABI Mismatch**: Android runs on a Linux kernel (primarily `arm64-v8a` / `armeabi-v7a`) linked against Android's Bionic `libc`, not Windows PE/Win32 APIs.
2. **Android 10+ SELinux `W^X` (`noexec`) Enforcement**: Modern Android forbids apps from executing binaries downloaded into writable app directories (`filesDir` or `cacheDir`). Native executables must be packaged as ELF `.so` libraries inside the signed APK's `lib/<abi>/` folder (with `android:extractNativeLibs="true"` in `AndroidManifest.xml`), where Android installs them under read-only `nativeLibraryDir`.
3. **Runtime Model**: On Android, `youtubedl-android` bundles an embedded CPython runtime (`libpython.so`), `FFmpeg`/`FFprobe` (`libffmpeg.so`), **QuickJS (`libqjs.so`, added in `0.18.1`)**, and optional `aria2c` (`libaria2c.so`). Because `yt-dlp` itself is pure Python + zipimport scripts executed by the embedded Python runtime, `yt-dlp` updates can still be downloaded over-the-air in-app.

---

## 2. Current Assets & Local Environment Audit

### 2.1 Workspace Assets Inventory

| Asset / Path | Size / Specs | Role in `yt-Adlp` | Git Tracking |
| :--- | :--- | :--- | :--- |
| `assets/yt-dlp-gui-logo.png` | `1254×1254` PNG (541 KB) | Master high-resolution brand emblem (blue player + download badge). Source for Android Adaptive Launcher Icons (`mipmap-mdpi` to `mipmap-xxxhdpi` + `ic_launcher_foreground`) and in-app header/About branding. | Tracked |
| `assets/yt-dlp-gui-logo-header.png` | `40×40` PNG (1.7 KB) | Compact header icon reference. | Tracked |
| `assets/yt-dlp-gui-logo.ico` | 44.9 KB | Desktop icon kept in `/assets` for brand archive; excluded from Android APK resources. | Tracked |
| `yt-dlp.conf` | 1.3 KB | Baseline config (`--continue`, `--no-overwrites`, commented templates). Will be bundled as `app/src/main/assets/default-yt-dlp.conf` to seed `context.filesDir/yt-dlp.conf` on first launch. | Tracked |
| `Copied-from-yt-dlp-gui/` *(moved to `legacy_windows_reference/Copied-from-yt-dlp-gui/`)* | ~1.2 GB (incl. PyInstaller builds) | Reference Windows Python/Tkinter app (`yt-dlp-gui.py` v1.3.1, 3,783 lines, `CHANGELOG.md`, `HOW_TO_USE.txt`, `README.md`, `LICENSE`). Used as feature parity reference. | **Gitignored** |
| `yt-dlp.exe` & `ffmpeg/*.exe` *(moved to `legacy_windows_reference/`)* | ~690 MB | Legacy Windows x86_64 binaries (`yt-dlp.exe`, `ffmpeg.exe`, `ffplay.exe`, `ffprobe.exe`, `qjs.exe`). Incompatible with Android. | **Gitignored** |

### 2.2 Host Development Machine Audit (Windows)

| Tool / Component | Status on Host | Notes & Action Needed for Phase 1 |
| :--- | :--- | :--- |
| `git` | Installed (`C:\Program Files\Git\cmd\git.exe`) | Ready. |
| `gh` (GitHub CLI) | Installed (`C:\Program Files\GitHub CLI\gh.exe`) | Ready. |
| `python` | Installed (Python 3.12) | Useful for icon resizing / helper scripts. |
| `node` / `npm` | Installed | Available if needed for tooling. |
| Java JDK | Eclipse Adoptium JDK 25 (`jdk-25.0.4.101-hotspot`) | **Note**: Android Gradle Plugin 8.x / Kotlin toolchains require **JDK 17 or JDK 21 LTS**. Gradle's Foojay Toolchain Resolver can auto-provision JDK 17/21 cleanly, or JDK 17/21 can be installed alongside JDK 25. |
| Android SDK CLI (`sdkmanager`, `adb`) | **Missing** (`ANDROID_HOME` unset) | Required for local APK builds (`platforms;android-35`, `build-tools;35.0.0`, `platform-tools`). Can be installed standalone (~400 MB) without full Android Studio. |
| `gradle` | **Missing** globally | Project will include the standard Gradle Wrapper (`gradlew` / `gradlew.bat`) so no global Gradle install is required. |
| Cloud CI Complement | Not yet configured | Optional `.github/workflows/android-build.yml` can compile & attach APKs automatically on tags/pushes. |

---

## 3. Architecture & Tech Stack Comparison

| Candidate Stack | Core Engine Support | FFmpeg & QuickJS (`yt-dlp-ejs`) | Android OS Integration | Verdict |
| :--- | :--- | :--- | :--- | :--- |
| **Native Kotlin + Jetpack Compose (Material 3) + `youtubedl-android` (`0.18.1`)** | Embedded CPython + `yt-dlp` with OTA `updateYoutubeDL()` | Bundled native `libffmpeg.so` + **`libqjs.so`** (`0.18.1`) + optional `libaria2c.so` | First-class Foreground Service, Share Sheet (`ACTION_SEND`), SAF / MediaStore, WebView `CookieManager` | **Recommended** |
| Kotlin + Chaquopy | Runs pure-Python `yt-dlp` | No bundled native CLI `ffmpeg`, `ffprobe`, or `qjs` binaries | Good Kotlin OS integration, but requires building/packaging native C binaries separately | Not Recommended |
| Python Kivy / Flet / Buildozer | Python runtime | Tkinter does not run on Android; Buildozer requires Linux/WSL2 and hits SELinux `noexec` hurdles for external binaries | Weak Foreground Service, Share Sheet, and WebView support | Not Recommended |
| Flutter / React Native + Bridge | Still wraps `youtubedl-android` in Kotlin | Same as `youtubedl-android`, behind extra platform channels | Adds 20–30 MB engine overhead and method-channel boilerplate | Not Recommended |

### Selected Stack (`yt-Adlp`)
- **Language & UI**: Kotlin 2.x + Jetpack Compose + Material 3
- **Theme**: **Light Arctic & Deep Navy** palette carried over from `yt-dlp-gui` v1.3.1 (`#EBF0F6` Arctic background, `#F5F8FC` surface cards, `#98CCD3` Ice Teal accents, `#364E68` Slate Navy primary controls, `#132238` Deep Midnight Navy header & verbose console), plus an optional Dark Mode variant.
- **Core Wrapper**:
  - `io.github.junkfood02.youtubedl-android:library:0.18.1`
  - `io.github.junkfood02.youtubedl-android:ffmpeg:0.18.1`
  - `io.github.junkfood02.youtubedl-android:aria2c:0.18.1` (optional multi-connection downloader)
- **State, Persistence & Background Execution**: Coroutines + `StateFlow`, Jetpack DataStore / JSON settings, Android Foreground Service (`dataSync`) with progress notifications & `WakeLock`, SAF (`ACTION_OPEN_DOCUMENT_TREE`) + `MediaScannerConnection`.

---

## 4. Feature Parity & Android Adaptation Matrix (`yt-dlp-gui v1.3.1` → `yt-Adlp`)

| Feature Area | Windows `yt-dlp-gui v1.3.1` Behavior | Android `yt-Adlp` Implementation & Adaptation |
| :--- | :--- | :--- |
| **UI & Branding** | Arctic & Deep Navy theme, header logo, streamlined home screen, 3-tab Settings modal (`Ctrl+,`), Tutorial (`F1`), Changelog, About (`@empathizer101`). | Responsive single-screen Material 3 Compose layout with bottom/top navigation to 3-tab Settings, Tutorial, Changelog, and About; Adaptive Icon generated from `assets/yt-dlp-gui-logo.png`. |
| **URL Input & Session Status** | Paste / Clear buttons + live **Link Status Indicator & Color Code Legend** (`Blue #1D5FA7` New, `Amber #B45309` Downloading, `Dark Green #1B5E20` Downloaded with `(Nx)` repeat count, `Red #9B1C1C` Failed). | Same live URL status badge & color legend + **Android Share Sheet Receiver (`Intent.ACTION_SEND`)** so users can tap *Share → yt-Adlp* from YouTube, Chrome, X/Twitter, TikTok, Instagram, or Bilibili. |
| **Download Mode Presets** | Video (`MP4 Compatible H.264/AAC`, `Default Best`, `4K MP4`, `4K MKV VP9/AV1`, `2K MP4`, `1080p`, `720p`, `480p`, `360p`, `MKV Best`, `MP4 Force FFmpeg Recode`), Audio (`MP3 320k/VBR 0`, `M4A/AAC`, `FLAC`, `WAV`, `Original Best`), Playlist presets + `--yes-playlist` toggle, `Custom / Direct CLI Command`. | **Full parity** using identical `yt-dlp` preset flag mappings, including `<Output>/<Playlist Name>/<Index - Title>.<ext>` organization and raw custom CLI flag input. |
| **Duplicate / Overwrite Guard** | Pre-download `--simulate --print filename` check with prompt: **Overwrite File**, **Duplicate (`Name (1).ext`)**, or **Cancel**. | Same pre-download simulation check before launching the Foreground Service, presenting a Material 3 dialog with **Overwrite**, **Duplicate (`Name (1).ext`)**, or **Cancel**. |
| **Storage & Media Visibility** *(Difference #1)* | Saves to local `./yt-dlp-download` folder. | **POSIX Staging → `MediaStore.Downloads` / SAF Architecture**: Because Android 11–15 FUSE Scoped Storage blocks direct `java.io.File` writes to `/storage/emulated/0/Download`, `yt-dlp` and `FFmpeg` write to a fast per-job POSIX staging dir (`getExternalFilesDir/staging/<jobId>`), then export finished files via `MediaStore.Downloads` (`RELATIVE_PATH = "Download/yt-Adlp"`, zero permissions on Android 10–15) or custom SAF `DocumentFile` tree, and via direct `Download/yt-Adlp` + `MediaScannerConnection` on Android 7–9 (`WRITE_EXTERNAL_STORAGE`). |
| **Background Execution** *(Difference #2)* | Runs `yt-dlp.exe` subprocess in a background Python thread while window stays open. | Runs downloads inside an Android **Foreground Service** with a live notification progress bar (`%`, speed, ETA, `Cancel` action) and partial `WakeLock` so long 4K or playlist jobs survive screen-off and app switching. |
| **Cookies & Auth** *(Difference #3)* | Supports `--cookies-from-browser` (Firefox, Chrome, Edge, etc.) or Netscape `cookies.txt` file + Cookies Setup Guide & Auth Error popup. | **Why desktop browser extraction cannot work**: Android's per-app UID sandbox blocks non-rooted apps from reading Chrome/Firefox private `/data/data/` SQLite cookie databases.<br>**Android Solutions**:<br>1. **Import `cookies.txt`** via Android system file picker (`--cookies`).<br>2. **Built-in WebView Login & One-Tap Cookie Exporter**: Sign into YouTube, X/Twitter, or Bilibili inside an isolated in-app `WebView`; `CookieManager` exports cookies directly to private `context.filesDir/cookies.txt` (no desktop extension required).<br>3. Mobile-adapted Cookies Guide & actionable Auth Error popup. |
| **YouTube EJS & CDN Mitigation** | Bundled `qjs.exe` + **Recommended (Force IPv4 + Chunked CDN)** (`-4`, `2M` HTTP chunks, `-N 4`, `20s` socket timeout, `15` retries, exponential backoff), **YouTube Anti-Stall HLS (`m3u8`)**, and **Auto-Switch to HLS** after 2 timeout stalls. | Uses `youtubedl-android 0.18.1` native **`libqjs.so`** for YouTube `yt-dlp-ejs` challenges; ports all IPv4/chunked/HLS flags, 2-timeout auto-HLS fallback, and adds an optional `aria2c` acceleration toggle. |
| **Subtitles & Thumbnails** | `--embed-subs` (default `en.*,en`), `--write-subs` (`.srt`), `--write-auto-subs`, `--embed-thumbnail`, `--write-thumbnail` (`.png`). | Full parity via `YoutubeDLRequest` arguments and Settings toggles. |
| **Updaters, Config & Diagnostics** *(Difference #4)* | One-click `Update yt-dlp` (`yt-dlp.exe -U`), `Update FFmpeg` (GitHub `FFmpeg-Builds`), `yt-dlp.conf` editor, Verbose `-v` log, Self-Diagnostic, Supported Sites Explorer (`1,740+`). | **In-App `Update yt-dlp`**: Supported OTA via `YoutubeDL.getInstance().updateYoutubeDL(context, STABLE/NIGHTLY)`.<br>**FFmpeg & QuickJS**: Due to Android SELinux `W^X`, native `.so` binaries update with new `yt-Adlp` `.apk` releases; replace `Update FFmpeg` with **Check App / Engine Release (`empathizer101/yt-Adlp`)**.<br>**Logs, Config & Sites**: Full verbose `-v` log viewer (Copy/Clear/Share), in-app `yt-dlp.conf` editor, Self-Diagnostic screen, and searchable Supported Sites Explorer. |

---

## 5. Versioning, Changelog & Build Preservation Policy

- **Semantic Versioning (`vMAJOR.MINOR.PATCH`)**:
  - `v0.1.0`: Feasibility study, requirements specification, assets & GitHub repo foundation.
  - `v0.2.0` – `v0.6.0`: Feature milestone APKs through implementation phases.
  - `v1.0.0`: Production release matching `yt-dlp-gui` parity + Android enhancements.
- **Changelog Discipline**: Every development milestone must add a dated entry in `CHANGELOG.md` before tagging.
- **Non-Overwriting APK Output Policy** (enforced by `.agent/rules/no-overwrite-builds.md`):
  - Every compiled `.apk` release is copied into a fresh versioned folder `dist_vX.Y.Z/` alongside `CHANGELOG.md`, `README.md`, and `yt-dlp.conf`—never overwriting previous `dist_v*` outputs.
  - Matching annotated Git tags (`vX.Y.Z`) are pushed to GitHub, with release APKs published via GitHub Releases (not committed as raw blobs to Git).

---

## 6. Step-by-Step Phased Development Roadmap

| Phase | Target Version | Deliverables |
| :--- | :--- | :--- |
| **Phase 0** *(Current)* | `v0.1.0` | Feasibility & requirements specification (`REQUIREMENTS.md`), `.gitignore`, `LICENSE`, `CHANGELOG.md`, `README.md`, `.agent/rules/no-overwrite-builds.md`, Git & GitHub repo (`empathizer101/yt-Adlp`). |
| **Phase 1** | `v0.2.0` | Android SDK / JDK 17–21 / Gradle Wrapper bootstrap (+ optional GitHub Actions APK CI), Kotlin + Jetpack Compose project scaffold, adaptive launcher icon from `/assets/yt-dlp-gui-logo.png`, Arctic & Deep Navy theme, `youtubedl-android 0.18.1` initialization, and Self-Diagnostic proof-of-concept `.apk`. |
| **Phase 2** | `v0.3.0` | Streamlined Home Screen, URL Session Status indicator & color legend, Video/Audio/Playlist presets, real-time progress bar & color-coded Verbose Console Log (`-v`), Cancel/Stop, `Downloads/yt-Adlp` output + MediaScanner indexing. |
| **Phase 3** | `v0.4.0` | Foreground Service with live notification progress & Cancel action + `WakeLock`, and Android Share Sheet (`Intent.ACTION_SEND`) receiver. |
| **Phase 4** | `v0.5.0` | 3-tab Settings screen + persistent preferences, SAF custom folder picker, Pre-Download Existing File guard (`Overwrite` / `Duplicate (1)` / `Cancel`), Subtitles/Thumbnails controls, and YouTube CDN / Auto-HLS stall mitigation. |
| **Phase 5** | `v0.6.0` | Android Authentication suite: `cookies.txt` file import + built-in WebView Login Cookie Exporter + mobile Cookies Setup Guide & actionable Auth Error popups. |
| **Phase 6** | `v1.0.0` | OTA `Update yt-dlp` (`STABLE`/`NIGHTLY`), App Release checker, `yt-dlp.conf` editor, Supported Sites Explorer (`1,740+`), Tutorial/Changelog/About screens, release signing config, and `v1.0.0` `.apk` GitHub Release. |

---

## 7. Finalized Platform & Build Decisions

1. **Minimum & Target Android SDK**: **`minSdk = 24` (Android 7.0 Nougat)** through **`targetSdk = 35` / `compileSdk = 35` (Android 15)** — targeting compatibility across Galaxy S20 FE (Android 13), S20 Ultra Custom ROM (Android 15), and Android 7+ devices.
2. **Target APK ABI Packaging**: **Universal APK** (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`) so a single `.apk` runs across modern 64-bit phones, older 32-bit Android 7/8 devices, and PC emulators.
3. **Build Environment**: **100% Local Windows Build** (portable Temurin JDK 21 LTS + standalone Android SDK CLI API 35 + Gradle 9.7.1 Wrapper) with zero paid cloud CI dependency.
4. **Tech Stack**: **Native Kotlin + Jetpack Compose (Material 3)** + `youtubedl-android` (`0.18.1`), keeping UI and Foreground Service in a single process without Flutter engine overhead or channel sync complexity.
5. **Workspace Hygiene & Credits**: Legacy Windows reference files archived into `legacy_windows_reference/` (gitignored), compiled APKs archived per version in `dist_vX.Y.Z/`, AI-assisted ("vibecoded") notice in `README.md` & About screen, and full credits/licenses (`yt-dlp` Unlicense, `youtubedl-android` & `FFmpeg` GPL-3.0, `QuickJS` MIT, `aria2` GPL-2.0+).
