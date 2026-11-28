[![GitHub Sponsors](https://img.shields.io/github/sponsors/the-mskd-dev?style=for-the-badge)](https://github.com/sponsors/the-mskd-dev/)

[![Buy Me A Coffee](https://img.shields.io/badge/Buy%20Me%20A%20Coffee-ffdd00?style=for-the-badge&logo=buy-me-a-coffee&logoColor=black)](https://www.buymeacoffee.com/the.masked.dev)

[![Downloads](https://img.shields.io/github/downloads/the-mskd-dev/Flux/total)](https://github.com/the-mskd-dev/Flux/releases)

[![F-Droid Version](https://img.shields.io/f-droid/v/com.mskd.flux)](https://f-droid.org/ko/packages/com.mskd.flux/)

[![X (formerly Twitter) Follow](https://img.shields.io/twitter/follow/themskddev?style=for-the-badge)](https://x.com/themskddev)

---

# Flux

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" width="128" alt="Flux logo">
</p>

**Flux** is a modern, open-source media library and video player for Android. It scans your local video files, fetches rich metadata (posters, descriptions, genres...) from [The Movie Database (TMDB)](https://www.themoviedb.org/), and organises everything into a clean, browsable library. **Here you can find the completely free, ad-free, and tracker-free version.**

> **Platform status:** Flux currently ships on **Android**. The shared module is structured for Kotlin Multiplatform, I will probably make a Desktop and iOS support in the future.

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

---

## Features

- 📂 **Local library** - Browse your movies, TV shows, and anime in one place
- 🎬 **TMDB metadata sync** - Automatic posters, descriptions, genres, and ratings
- ▶️ **Built-in player** - Smooth playback with persistent progress history
- ▶️ **External player support** - If you don't like my player, you can use another one
- 🆓 **Truly free** - No ads, no trackers, no account required
- 📦 **Available on F-Droid** - Fully FOSS build with no proprietary dependencies

---

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="240" alt="Flux screenshot 1">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="240" alt="Flux screenshot 2">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="240" alt="Flux screenshot 3">
</p>

---

## Tech Stack

| Category | Library / Tool |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose · Material 3 Expressive |
| Architecture | MVI + Clean Architecture + KMP |
| Networking | Ktor · kotlinx.serialization |
| Dependency Injection | Koin |
| Database | Room · DataStore |
| Video Player | Media3 / ExoPlayer |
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

Flux uses your file names (and folder structure as a fallback) to identify and match content against TMDB. Follow the conventions below for best results.

### Movies

Include the title and, optionally, the release year:

```
# Title only (spaces, dots, underscores, or hyphens)
Inception.mp4
Your Name.avi
Spider_Man.mkv

# With release year: (YYYY), [YYYY], or bare YYYY
Spider-Man (2002).mkv
Spider-Man [2002].mkv
Spider-Man.2002.mkv
Captain-America-The-Winter-Soldier-(2014).mp4

# Release tags and square brackets are stripped automatically
INCEPTION.MULTI.VF2.1080P.WEB.X264-FW.mkv
[Group] Dune (2021) [1080p].mkv
[REC].mkv

# Numeric movie titles (when not inside a season folder)
1917.mkv

# Folder-based fallback (when the file name is only tags/ID or generic)
Spider-Man (2002)/SPIDER-MAN.2002.MULTI.1080P.WEB-DL.mkv
Dune {tmdb-438631}/Dune.mkv
{tmdb-438631}/Dune.mkv

# Exact TMDB ID in the file name
Dune {tmdb-438631} (2021).mkv
```

### TV Shows

Include the season and episode numbers in any of the supported formats (case-insensitive, 1–2 digit season, 1–4 digit episode):

```
# SxxExx / sxx.exx / Sxx Exx (supports 4-digit episode numbers for long-running shows)
Naruto S01E01.mp4
Naruto S01E1033.mp4
Detective Conan_s01.e02.mkv
Detective-Conan_s1e2.mkv
Show Name S01 E02.mkv

# NxNN format
Detective Conan_1x02.mkv

# SExxEPxx format
Detective Conan_se1.ep2.mkv

# Full words
Detective-Conan-season1.episode2.mkv

# Optional release year (useful to disambiguate remakes)
Hunter-X-Hunter (2011) season1.episode2.mkv
Hunter-X-Hunter (1999)_s01e02.mkv

# Anime / scene releases with square brackets and tags
[SubsPlease] Naruto - S01E01 [1080p].mkv
NARUTO.S04E1045.MULTi.1080p.BluRay.x265-FERVEX.mkv

# Folder-based naming (Show folder + SxxExx file)
Show Name/S01E02.mkv
Show Name (2011)/s05.e01.mkv

# Folder-based naming (Show folder + Season folder + episode-only file)
# Supported season folders: "Season 1", "Season 01", "Season1", "Season.1", "S1", "S01", "S 1", "1"
# Supported episode files: "02", "2", "e02", "ep02", "episode 02" (with optional [...] tags)
Show Name/Season 1/02.mkv
Show Name/Season 01/ep02.mkv
Show Name/S1/episode 02.mkv
Show Name/1/02.mkv
[SubsPlease] Naruto/Season 1/[SubsPlease] 01 [1080p].mkv

# Exact TMDB ID (in the file name or show folder)
Game of Thrones {tmdb-1399} S01E02.mkv
{tmdb-1399} S01E02.mkv
Game of Thrones {tmdb-1399}/1/02.mkv
```

> **Note:** Generic parent folders (`movies`, `movie`, `download`, `downloads`, `flux`) are ignored when resolving a show title from its folder path.

### Shared Rules & Tips

- **Separators & case**: Spaces, `.`, `_`, and `-` are treated interchangeably, and matching is case-insensitive.
- **TMDB ID override (`{tmdb-ID}`)**: Case-insensitive (`{tmdb-438631}` or `{TMDB-438631}`), can appear anywhere in the file name or title folder. When present in both, the file name's ID takes priority over the folder's ID.
- **Square brackets `[...]`**: Bracketed release info (fansub groups, resolution, codecs…) is automatically ignored in both file names and folder names. 4-digit years like `[2002]` are still recognized as release years, and bracket-only movie titles like `[REC].mkv` remain supported.
- **Release tags**: Common scene tags (`MULTI`, `VOSTFR`, `TRUEFRENCH`, `VF`/`VFF`/`VF2`, `FRENCH`, `720p`/`1080p`/`2160p`/`4K`, `WEB-DL`/`WEBRip`/`BluRay`/`BDRip`/`DVDRip`/`HDTV`/`HDLight`, `x264`/`x265`/`H264`/`H265`/`HEVC`, `AAC`/`DTS`/`AC3`) and everything following them are stripped automatically.



## License

[![GPL-3.0-or-later](https://img.shields.io/badge/License-GPL--3.0--or--later-blue.svg)](https://spdx.org/licenses/GPL-3.0-or-later.html)

Copyright (C) 2026 the-mskd-dev

This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

See the full license in the [LICENSE](LICENSE) file.
