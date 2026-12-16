<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="128" alt="Flux - Video Player & Library logo">
</p>

<h1 align="center">Flux - Video Player &amp; Library</h1>

<p align="center">
  <strong>Material 3 offline video player &amp; local media library for Android</strong><br>
  Organize your local movies, TV shows, and anime with rich TMDB metadata — no server or account required.
</p>

<p align="center">
  <a href="https://github.com/sponsors/the-mskd-dev/"><img src="https://img.shields.io/github/sponsors/the-mskd-dev?style=for-the-badge" alt="GitHub Sponsors"></a>
  <a href="https://www.buymeacoffee.com/the.masked.dev"><img src="https://img.shields.io/badge/Buy%20Me%20A%20Coffee-ffdd00?style=for-the-badge&logo=buy-me-a-coffee&logoColor=black" alt="Buy Me A Coffee"></a>
  <a href="https://github.com/the-mskd-dev/Flux/releases"><img src="https://img.shields.io/github/downloads/the-mskd-dev/Flux/total?style=for-the-badge" alt="GitHub Downloads"></a>
  <a href="https://f-droid.org/packages/com.mskd.flux/"><img src="https://img.shields.io/f-droid/v/com.mskd.flux?style=for-the-badge" alt="F-Droid Version"></a>
  <a href="https://x.com/themskddev"><img src="https://img.shields.io/twitter/follow/themskddev?style=for-the-badge" alt="X (formerly Twitter) Follow"></a>
</p>

---

**Flux** is an open-source (**FOSS**) **offline video player** and **local media library for Android**, built with **Material 3 Expressive** and **Material You**. It scans your local video folders, fetches rich metadata (posters, backdrops, logos, synopses, episode guides, genres, ratings, and cast) from [The Movie Database (TMDB)](https://www.themoviedb.org/), and organizes your movies, TV shows, and anime into a clean, browsable catalog — **with no media server and no account required**. **Here you can find the completely free, ad-free, and tracker-free FOSS version.**

> **Platform status:** Flux currently ships on **Android**. The shared module is structured for Kotlin Multiplatform, with Desktop and iOS support planned for the future.

---

## Download

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.mskd.flux.playstore">
    <img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="80">
  </a>
  <a href="https://f-droid.org/packages/com.mskd.flux/">
    <img src="https://f-droid.org/badge/get-it-on.png" alt="Get it on F-Droid" height="80">
  </a>
</p>

Direct APK builds are also available on [GitHub Releases](https://github.com/the-mskd-dev/Flux/releases).

---

## Features

- 📂 **Local media library (no server required)** — Scan local folders and browse your movies, TV shows, and anime in one unified catalog
- 🎬 **Automatic TMDB metadata sync** — Posters, backdrops, logos, plot synopses, episode guides, genres, ratings, and cast & crew
- 🎯 **Exact matching & custom artwork** — Pin entries via `{tmdb-ID}` tags, manually re-identify files, and choose your preferred posters or backdrops
- 🙈 **Spoiler protection** — Blur unwatched episode titles and descriptions until you are ready to watch
- 🔍 **Fast search & filtering** — Filter by genre, media type, and customizable sorting or grid view modes
- ▶️ **Built-in Media3 / ExoPlayer + NextLib player** — Wide codec and container support, multi-track audio & subtitles, subtitle delay sync, chapter navigation, `0.25x`–`2x` playback speed, instant `2x` long-press boost, and automatic watch history & resume
- 🔗 **External player support** — Launch any video in your preferred third-party player whenever you want
- 🎨 **Material 3 Expressive & Material You** — Dynamic colors tailored to your wallpaper with clean adaptive layouts
- 🆓 **Truly FOSS on F-Droid & GitHub** — Free, GPL-3.0, no ads, no trackers, no telemetry, and no proprietary dependencies

---

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="240" alt="Flux local media library catalog screenshot">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="240" alt="Flux movie and TV show TMDB details screenshot">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg" width="240" alt="Flux Material 3 offline video player screenshot">
</p>

---

## Tech Stack

| Category | Library / Tool |
|---|---|
| Language | Kotlin |
| UI | Compose Multiplatform · Jetpack Compose · Material 3 Expressive |
| Architecture | MVI + Clean Architecture + KMP |
| Networking | Ktor · kotlinx.serialization |
| Dependency Injection | Koin |
| Database | Room · DataStore |
| Video Player | Media3 / ExoPlayer · NextLib |
| Image Loading | Coil |
| Crash Reporting | ACRA (FOSS) · Firebase Crashlytics (Play Store) |
| Metadata API | TMDB |
| Testing | Kotest · MockK · Turbine |

---

## Build Flavors

Flux uses a `distribution` flavor dimension to produce two distinct variants:

| Flavor | Distribution | Crash Reporting |
|---|---|---|
| `foss` *(default)* | F-Droid | ACRA (open-source) |
| `playstore` | Google Play | Firebase Crashlytics + Analytics |

The `foss` flavor automatically disables all Google Services and Firebase tasks at build time, making it fully reproducible and compatible with F-Droid's build server requirements.

---

## File Naming Conventions

Flux matches your files against TMDB using their file names (and folder structure as a fallback). Spaces, `.`, `_`, and `-` are interchangeable, and matching is case-insensitive.

### Movies

Include the title and, optionally, the release year (`(YYYY)`, `[YYYY]`, or `YYYY`):

```
Inception.mp4
Spider-Man (2002).mkv
Spider-Man.No.Way.Home.2021.1080p.WEB-DL.x265.mkv
[Group] Dune [2021] [1080p].mkv
```

### TV Shows

Include the season and episode numbers (1–2 digit season, 1–4 digit episode) in the file name or via folders:

```
# Standard formats (SxxExx, NxNN, SExxEPxx, full words, optional year)
Naruto S01E01.mp4
Detective Conan_1x02.mkv
Detective Conan_se1.ep2.mkv
Hunter-X-Hunter (2011) season1.episode2.mkv
Silo (season 3 - episode 7).mkv

# Scene / anime releases with tags and square brackets
[SubsPlease] Naruto - S01E1033 [1080p].mkv
Black Clover s2[animeify] e06[fhd].mkv

# Folder-based naming (season folders: Season 1, S01, 1 · episode files: 02, e02, ep02, episode 02)
Show Name/S01E02.mkv
Show Name/Season 1/02.mkv
Show Name (2011)/S1/ep02.mkv
```

### Exact Matching with TMDB ID

If a movie or show is matched to the wrong entry (remakes, ambiguous or localized titles…), you can pin its exact TMDB page using the `{tmdb-ID}` tag (case-insensitive). You can find the ID in the TMDB URL (e.g. `themoviedb.org/movie/438631-dune` → `{tmdb-438631}`, `themoviedb.org/tv/1399-game-of-thrones` → `{tmdb-1399}`).

```
# Movies (in the file name or parent folder)
Dune {tmdb-438631} (2021).mkv
Dune {tmdb-438631}/Dune.mkv
{tmdb-438631}/Dune.mkv

# TV Shows (in the file name or show folder — season & episode are still required)
Game of Thrones {tmdb-1399} S01E02.mkv
{tmdb-1399} S01E02.mkv
Game of Thrones {tmdb-1399}/Season 1/02.mkv
```

- **Exact syntax**: Only `{tmdb-ID}` is recognized (plain numbers or `{438631}` are ignored).
- **Priority & grouping**: A TMDB ID in the file name overrides one in the folder name. Files sharing the same TMDB ID are grouped together even if their titles differ.
- **Fallback**: If the ID cannot be found on TMDB, Flux automatically falls back to searching by title.

### Tips

- **Square brackets `[...]`**: Automatically stripped in file and folder names (even inline), while 4-digit years like `[2002]` and bracket-only titles like `[REC].mkv` are preserved.
- **Release tags**: Common tags (`MULTI`, `VOSTFR`, `VF`, `1080p`, `4K`, `WEB-DL`, `BluRay`, `x264`/`x265`, `HEVC`, `AAC`, `DTS`…) are ignored automatically.
- **Folder fallback**: Generic folders (`movies`, `downloads`, `flux`) are never used as titles; numeric movie titles (e.g. `1917.mkv`) work as long as they are not inside a season folder.

---

## License & Credits

[![GPL-3.0-or-later](https://img.shields.io/badge/License-GPL--3.0--or--later-blue.svg)](https://spdx.org/licenses/GPL-3.0-or-later.html)

This product uses the TMDB API but is not endorsed or certified by TMDB.

Copyright (C) 2026 the-mskd-dev

This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

See the full license in the [LICENSE](LICENSE) file.
