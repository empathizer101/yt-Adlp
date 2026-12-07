---
trigger: always_on
description: Never overwrite existing build or dist directories when building Android APKs
---

# Build & Dist Versioning Rule

- When building or packaging `yt-Adlp` APKs, **NEVER overwrite or delete existing versioned build or distribution folders** (such as `build_v*`, `dist_v*`, or `releases/v*`).
- Every time a new version is built into an `.apk`, copy the output APK(s) into a new versioned distribution directory `dist_vX.Y.Z/` (for example: `dist_v0.2.0/yt-Adlp-v0.2.0-arm64-v8a.apk`) alongside `CHANGELOG.md`, `README.md`, and `yt-dlp.conf`.
- Every version bump must update `CHANGELOG.md`, increment `versionCode` and `versionName` in Gradle (`app/build.gradle.kts`), and carry a matching `vX.Y.Z` Git tag.
