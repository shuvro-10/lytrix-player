<div align="center">

<img src="app/src/main/res/drawable/app_icon.png" width="144" height="144" alt="Lytrix Player App Icon" />

<h1>Lytrix Player</h1>
<p><strong>A Material 3 Expressive Music &amp; Cinema Video Player for Android</strong><br/>Offline local library, YouTube Music, Spotify, JioSaavn, Radio &amp; MKV video playback — unified in one sleek app.</p>

<p>
  <a href="https://github.com/shuvro-10/lytrix-player/releases/latest">
    <img src="https://img.shields.io/github/v/release/shuvro-10/lytrix-player?style=for-the-badge&labelColor=0d1117&color=38BDF8" alt="Latest Release" />
  </a>
  <a href="https://github.com/shuvro-10/lytrix-player/releases">
    <img src="https://img.shields.io/github/downloads/shuvro-10/lytrix-player/total?style=for-the-badge&labelColor=0d1117&color=60A5FA" alt="Total Downloads" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/shuvro-10/lytrix-player?style=for-the-badge&labelColor=0d1117&color=34D399" alt="GPL-3.0 License" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0+-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=0d1117" alt="Android 8.0+" />
</p>

<p>
  <a href="https://t.me/lytrixsupport">
    <img src="https://img.shields.io/badge/Telegram-Support_&_Updates-2CA5E0?style=for-the-badge&logo=telegram&logoColor=white&labelColor=0d1117" alt="Telegram Support" />
  </a>
  <a href="https://github.com/shuvro-10/lytrix-premium-themes">
    <img src="https://img.shields.io/badge/Video_Themes-CDN_Assets-818CF8?style=for-the-badge&logo=github&logoColor=white&labelColor=0d1117" alt="Lytrix Video Themes Repo" />
  </a>
</p>

<p>
  <a href="#download">Download</a> ·
  <a href="#features">Features</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#building-from-source">Build from Source</a> ·
  <a href="#credits">Credits</a>
</p>

</div>

---

> [!WARNING]
> <details>
>   <summary>Disclaimer regarding third-party streaming services</summary>
>   <p>Using unofficial clients to access YouTube Music, Spotify, or JioSaavn may be subject to their respective Terms of Service. You use Lytrix Player at your own discretion and responsibility. Regional restrictions may require a VPN or custom DNS.</p>
> </details>

<a id="screenshots"></a>
## Screenshots

<div align="center">

<img src="assets/screenshots/01_library.jpg" width="23%" alt="Local Library" />
<img src="assets/screenshots/02_home.jpg" width="23%" alt="Online Home Feed" />
<img src="assets/screenshots/03_speed_dial.jpg" width="23%" alt="Speed Dial & Quick Picks" />
<img src="assets/screenshots/04_now_playing.jpg" width="23%" alt="Now Playing" />

<br/>

<img src="assets/screenshots/05_canvas_turntable.jpg" width="23%" alt="Canvas & Turntable" />
<img src="assets/screenshots/06_synced_lyrics.jpg" width="23%" alt="Synced Lyrics" />
<img src="assets/screenshots/07_player_theme.jpg" width="23%" alt="Themes & Customization" />

</div>

---

<a id="features"></a>
## Features

### Online Music Hub
- **Multi-Source Streaming:** Stream seamlessly from **YouTube Music**, **Spotify** (library sync, home feed, full artist pages, playlist management matched to YouTube audio), **JioSaavn**, **Podcasts**, and **Global Radio**.
- **Smart Discovery & Search:** Unified search across sources, direct Spotify/YouTube link resolution, song recognition, recent search history, **Hide Explicit** filtering, and **Blocked Artists** management.
- **Default Start Page:** Choose whether Lytrix opens directly to **Offline Library** or **Online Hub**, with instant tab switching (`Songs | Online | Videos | Playlists | Folders | Artists | Albums`).
- **Listen Together:** Real-time synchronized listening rooms with friends, shared queue controls, and in-room chat.

### Local Audio & Cinema Video Player
- **Complete Local Music Manager:** Browse by Songs, Playlists, Folders, Artists, and Albums with fast-scrolling, custom playlist covers, manual song reordering, file rename, **Hidden Files**, and **Trash & Restore**.
- **Full-Featured Video Player:** Plays local MP4 & **MKV** movies with **Media3 FFmpeg** audio decoding, swipe gestures for volume/brightness/seek, hold-to-2x speed, video enhance presets, subtitle styling, sleep timer, and frame screenshot capture.

### Synchronized Lyrics & Audiophile Audio Engine
- **Multi-Provider Live Lyrics:** Word-by-word and line-synced lyrics from LRCLIB, KuGou, Musixmatch, and BetterLyrics with translation, romanization, and offline caching.
- **Pro Audio Controls:** 10-band graphic equalizer with presets, Bass Boost, Virtualizer, Loudness Enhancer, independent playback speed & pitch control, gapless playback, crossfade, and sleep timer.

### Material 3 Expressive & Deep Personalization
- **Unified Customizable MiniPlayer:** Switch between **Modern**, **Expressive** (rotating scalloped artwork + wavy progress ring), and **Classic** styles, 4 background modes (`Themed`, `Gradient`, `Blurred Artwork`, `Solid Black`), reorderable action buttons, and tunable swipe sensitivity.
- **Appearance Studio:** Light/Dark/System themes, **Pure Black (AMOLED)**, Material You dynamic colors, Material 3 palette styles (`Tonal Spot`, `Vibrant`, `Expressive`, `Neutral`, `Fruit Salad`), custom app icons, seekbar styles & track thickness (`2–10 dp`), and multiple Now Playing layouts (M3, Apple Music, Vinyl Turntable, Retro Cassette, Visualizer).
- **On-Demand Video Themes & Surface Effects:** Cloud-hosted ambient video scenes from [`lytrix-premium-themes`](https://github.com/shuvro-10/lytrix-premium-themes) (keeping the Release APK around **21.8 MB**), animated Floating Player overlays, and seasonal **Frosted Ice** & touch-clearable **Interactive Snowfall** effects.
- **Backup & Restore:** Full **Local JSON** and **Firebase Cloud** backup/restore covering library, preferences, appearance, seekbar styles, surface effects, and floating player themes.

---

<a id="download"></a>
## Download

Grab the latest APK from the [**GitHub Releases**](https://github.com/shuvro-10/lytrix-player/releases/latest) page:

| APK Variant | Recommended For | Approx. Size |
| :--- | :--- | :---: |
| `app-arm64-v8a-release.apk` | Most modern Android phones (64-bit ARM) — **Recommended** | ~21.8 MB |
| `app-armeabi-v7a-release.apk` | Older 32-bit ARM Android devices | ~21.7 MB |
| `app-universal-release.apk` | Universal build supporting all architectures | ~26.1 MB |

> [!TIP]
> For uninterrupted background playback, set battery usage to **Unrestricted** under **Android Settings → Apps → Lytrix Player → Battery**.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin 2.x (Coroutines, StateFlow, Kotlinx Serialization) |
| **UI & Design** | Jetpack Compose (BOM `2026.09.00`), Material 3 Expressive (`1.5.0-rc01`), Lottie |
| **Media & Video** | AndroidX Media3 `1.11.1` (ExoPlayer + FFmpeg Audio Decoder) |
| **Storage & Sync** | Room SQLite, DataStore Preferences, Firebase Auth & Realtime Database |
| **Networking & Media** | OkHttp, Retrofit, Coil 2, Palette API, JAudioTagger |

---

<a id="building-from-source"></a>
## Building from Source

### Prerequisites
- **Android Studio:** Latest stable release
- **JDK:** 17+
- **Android SDK:** `compileSdk 37` / `targetSdk 36` / `minSdk 26`

### Steps

```bash
# 1. Clone the repository
git clone https://github.com/shuvro-10/lytrix-player.git
cd lytrix-player

# 2. Configure Firebase (optional for local debug builds)
cp app/google-services.json.example app/google-services.json

# 3. Run unit tests & build Debug or Release APKs
./gradlew :app:testDebugUnitTest :app:assembleDebug
# or
./gradlew :app:assembleRelease
```

---

<a id="credits"></a>
## Credits & Acknowledgments

Lytrix Player is built with deep appreciation for the open-source Android community. Huge thanks to the projects and maintainers whose ideas, designs, or libraries inspired and powered parts of this app:

| Project | Author / Team | Contribution & Inspiration |
| :--- | :--- | :--- |
| [**Metrolist**](https://github.com/MetrolistGroup/Metrolist) | MetrolistGroup | Material 3 Expressive UI patterns, Appearance & MiniPlayer customization, Blocked Artists, Artist page design & InnerTube concepts |
| [**Meld**](https://github.com/FrancescoGrazioso/Meld) | [@FrancescoGrazioso](https://github.com/FrancescoGrazioso) | Spotify library/home/artist integration architecture & YouTube audio matching workflows |
| [**ArchiveTune**](https://github.com/rukamori/ArchiveTune) | [@rukamori](https://github.com/rukamori) | Local + online music player UX patterns & playback inspiration |
| [**SimpMusic**](https://github.com/maxrave-dev/SimpMusic) | [@maxrave-dev](https://github.com/maxrave-dev) | InnerTube parsing concepts & multi-provider synchronized lyrics ideas |
| [**NextPlayer**](https://github.com/anilbeesetti/nextplayer) | [@anilbeesetti](https://github.com/anilbeesetti) | Clean Material 3 local video player controls & layout inspiration |
| [**Nosved Player**](https://github.com/DevSon1024/Nosved-Player) | [@DevSon1024](https://github.com/DevSon1024) | Video player bottom sheets, gestures, enhance presets & subtitle customization ideas |
| [**Mornye**](https://github.com/mornyeapp/Mornye) | MornyeApp | Interactive snowfall & touch-clearable snowbank physics inspiration |
| [**NewPipeExtractor**](https://github.com/TeamNewPipe/NewPipeExtractor) | Team NewPipe | YouTube stream extraction & deciphering engine |
| [**AndroidX Media3**](https://github.com/androidx/media) | Google | ExoPlayer audio & video playback foundation |

---

## License

Lytrix Player is licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for full details.

```text
Lytrix Player
Copyright (C) 2026–2027 Shuvro (shuvro-10) & Contributors

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.
```
