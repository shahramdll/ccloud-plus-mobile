<p align="center">
  <img src="app/src/main/res/drawable/app_logo.png" alt="CCloud+ Logo" width="160">
</p>

<h1 align="center">CCloud+ (CCloud Plus) Mobile & Android TV</h1>

<p align="center">
  <b>A modernized, high-performance, cinematic mobile and Android TV streaming powerhouse for movies and series with Persian subtitles and dubbed audio.</b>
</p>

<p align="center">
  <b>📺 Android TV optimization by Shahramdll</b>
</p>

<div align="center">

  <img src="https://img.shields.io/badge/Kotlin-2.0-blue?style=for-the-badge&logo=kotlin" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-OLED%20Glass-purple?style=for-the-badge&logo=android" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Platform-Android%20Mobile%20%7C%20Tablet%20%7C%20TV-green?style=for-the-badge&logo=android" alt="Android">
  <img src="https://img.shields.io/badge/License-MIT-red.svg?style=for-the-badge" alt="License: MIT">
  <a href="https://github.com/code3-dev/CCloud"><img src="https://img.shields.io/badge/Forked%20From-CCloud-purple?style=for-the-badge&logo=github" alt="Upstream CCloud"></a>

</div>

---

## 🌟 Upstream Attribution & Heartfelt Gratitude

> ### 💖 Standing on the Shoulders of Giants
> 
> **CCloud+ (CCloud Plus)** is an independent, advanced evolution built upon the remarkable open-source foundation of [**CCloud**](https://github.com/code3-dev/CCloud), originally crafted by [**Hossein Pira (code3-dev)**](https://github.com/code3-dev).
> 
> We extend our deepest respect, admiration, and gratitude to **Hossein Pira** and all original contributors for their vision and dedication to open-source software for the Persian community. Since the original repository development ceased, **CCloud+** preserves this open spirit while pushing the boundaries of mobile and TV streaming performance, clean architecture, usability, and design.

---

## ✨ Why CCloud+? (Feature Comparison)

| Capability / Feature | Original CCloud | CCloud+ (Plus) 🎬 |
|:---|:---:|:---:|
| **Design System** | Classic Material 3 | **Cinevex Glassmorphic OLED UI** (Non-Material) |
| **Hero Spotlight Carousel** | ❌ | **✅ Auto-rotating 7s cinematic spotlight banner** |
| **Android TV Experience** | Basic Leanback | **✅ 10-foot focus engine, 7-column grids, rail nav & D-pad-operable player** |
| **Media Caching** | Direct Streaming Only | **✅ 500MB LRU Disk Cache for instant seeking & offline** |
| **Picture-in-Picture (PiP)** | ❌ | **✅ Native Android OS PiP mode (`enterPictureInPictureMode`)** |
| **Live Subtitle Syncer** | Styling only | **✅ Live `±0.1s` to `±1.0s` delay tuning + local file picker** |
| **Binge Tracker & Auto-Next** | Watched history only | **✅ 15-second floating auto-next countdown banner** |
| **Quick Peek Modal** | ❌ | **✅ Long-press instant preview bottom sheet** |
| **Multi-Filter Sheet** | Basic Sort | **✅ IMDb slider, decade era, and audio/dubbed filters** |
| **Anti-Sanction DNS** | Hardcoded failover only | **✅ Built-in DoH & Anti-Sanction DNS switcher (Shecan, 403, Electro, Radar)** |

---

## 🚀 Key Features

### 1. 🎨 Cinevex Glassmorphism OLED Theme (Non-Material)
- **Pure Black OLED Aesthetic**: Pitch-black background (`#090A0E`) with `#E50914` signature Netflix-inspired red accents.
- **Translucent Glass Surfaces**: Frosted acrylic containers with delicate 1px border (`rgba(255,255,255,0.08)`).
- **Responsive 3-Way Layout**:
  - **Mobile**: Floating Glass Navigation Dock at the bottom.
  - **Tablet**: Adaptive 2-pane / wide grid view.
  - **Android TV (10-Foot UI)**: Full D-pad remote support with glowing focus rings and auto-scaling cards — see [Android TV Optimization](#-android-tv-optimization-10-foot-ui).

### 2. 🎠 Featured Hero Spotlight Carousel
- Smooth auto-advancing banner highlighting top trending movies and series every 7 seconds.
- Cinema vignette gradient backdrop, IMDb rating badges, genres, plot overview, and quick action triggers (*Play Now* & *Details*).

### 3. 🛡️ Anti-Sanction DNS Bypass & Smart Persian Diagnostic
- In-app **DNS over HTTPS (DoH)** switcher directly inside OkHttp.
- 1-click bypass presets for:
  - **Shecan (شکن)**
  - **403.online (سامانه ۴۰۳)**
  - **Electro (الکترو)**
  - **Radar Game (رادار)**
  - **Cloudflare & Google DoH**
- Translates cryptic network, SSL, and timeout errors into clear, guided Persian diagnostics with automatic retry.

### 4. ⚡ Next-Gen ExoPlayer Engine
- **500MB LRU Media Cache**: Videos are cached to disk as they stream. Seeking backwards or replaying does not re-download data.
- **Custom Buffer Control**: Fine-tuned for unstable network connections with quick startup.
- **Native Picture-in-Picture (PiP)**: Keep watching while browsing or using other apps.
- **Live Subtitle Syncer**: Real-time delay adjustment (`-1.0s` to `+1.0s`) and custom local `.srt` loader.
- **Binge Auto-Next**: 15-second floating countdown banner to smoothly start the next episode.

---

## 📺 Android TV Optimization (10-Foot UI)

> The Android TV experience of CCloud+ — its 10-foot layout, D-pad focus engine, TV grids,
> hero and detail screens, and the remote-first player — is designed and implemented by the
> project's Android TV optimizer, **Shahramdll**.

One APK serves phones, tablets and TV boxes. Every TV branch is gated behind
`DeviceUtils.isTv(context)` (`UiModeManager.UI_MODE_TYPE_TELEVISION`), so the phone layout is
never affected. A debug build can render the TV layout on a phone or emulator for testing:

```bash
adb shell settings put global ccloud_force_tv 1   # 0 to switch back
```

A TV box that never reports itself as a television can be switched over by hand:
**Settings → Android TV → Enabled**. The choice is persisted (`tv_mode_override.json`) and
the activity rebuilds so the whole UI swaps between the rail layout and the phone dock.
With no choice stored the platform detection decides, which keeps TV mode on by default on
a real set and off on every phone.

### 🧭 Layout & Readability at Three Metres

- **Navigation rail instead of the bottom dock**: on TV the floating dock becomes a left rail
  that stays on every screen, so each tab is one D-pad step away.
- **Overscan safety**: `TvDimens.Overscan = 48dp` (plus a narrower `ContentGutter` beside the
  rail) keeps every actionable element away from edges that TV panels crop.
- **7-column grids** (`TvDimens.GridColumns`) with 14dp spacing, replacing the 2-column phone
  grid while keeping the same `MediaCard` frame.
- **Larger type**: dedicated TV sizes for screen titles (28sp), row titles (22sp) and even the
  year/genre pills on cards, so text survives across a living room.
- **Always landscape**: the TV activity never rotates to portrait; `MainActivity` locks portrait
  on phones only.
- **No drag-only gestures**: `RefreshableContent` drops pull-to-refresh on TV (a drag there can
  only be an accident with a remote) and the screens rely on explicit stops instead — the retry
  button in their error states and the section chips that load a catalogue.

### 🎯 One Focus Look, Everywhere (`TvFocus.kt`)

- `tvFocusFrame` paints the signature brand-red wash (`16%` alpha) **and** a 2dp ring — the one
  accent that keeps its contrast on the black night page and the white day page.
- `tvInnerRing` draws a white inner stroke for filled red buttons, where an outline on the
  outside of the fill would merge with it.
- `tvFocusScale` scales the focused element in the **draw phase** through `graphicsLayer`
  (1.08x cards, 1.06x buttons), so moving the cursor does not re-measure the layout on low-end
  TV boxes.
- `TvFocusIndication` is provided as `LocalIndication`, which gives every plain
  `Modifier.clickable` — settings rows, dialog options, chips — the same ring without touching
  each call site. It reads focus from the `InteractionSource` on purpose: a
  `FocusEventModifierNode` left Compose 1.7.2 believing the focus tree was invalidated and
  crashed on the first press after a dialog.
- Material3 `Button` / `IconButton` run their own ripple and ignore `LocalIndication`, so
  `TvButtons.kt` wraps them and feeds their interaction source into `tvFocusFrame`.
- A press also tints the surface red, so the remote visibly answers even when the ring sits at
  the screen edge.

### 📍 The Remote Never Lands on Nothing

- `RequestInitialTvFocus` focuses the primary action of a screen and **retries for up to 3 s**,
  because data-driven screens (hero banner, shelves) have no target yet when they compose —
  without it the first D-pad press is swallowed and the app looks frozen.
- Sheets and dialogs request their first row explicitly — the media action sheet, the advanced
  filter sheet and the player overlay — so the remote is already inside the panel when it opens.
- `GlassBox(enableDpadFocus = true)` turns a card itself into a focus target carrying the shared
  ring, wash and scale.
- Both ends of a list are reachable: the About card in Settings is focusable only so the list
  can scroll to it, since a `LazyColumn` scrolls toward focus targets and nothing else.
- Related options share their row's width (the Settings seek/cache segments and section chips),
  because a narrow pill parked at the edge of a wide row is skipped by Compose's directional
  focus search.
- In the player, BACK hides the control overlay first and only the second press leaves playback;
  the overlay lingers 7 s on TV instead of 3 s so a relaxed remote never loses it.

### 🎬 TV Screens

- **Home**: split hero banner — the artwork fills one half and the story moves to a panel beside
  it in the RTL reading order — plus continue watching and section chips for latest / top /
  per-country catalogues.
- **Detail pages**: TV layout with a hero, one horizontal action row and an episode grid that
  keeps the text below the thumbnail.
- **Watched**: the continue-watching history page, opened from the "see all" action of the Home
  row and fully D-pad navigable.
- **Player**: D-pad seek step of 10 / 15 / 30 seconds, subtitle delay tuning, cache budget,
  resume prompt and PiP — all operable without touching the screen.

### 📦 Manifest & Packaging

- `android.software.leanback` and `android.hardware.touchscreen` are declared
  `required="false"`, so the same APK installs on TV boxes that have no touchscreen.
- A `LEANBACK_LAUNCHER` intent filter sits next to the regular launcher one, so the app shows up
  on the Android TV home screen.
- The player activity is `sensorLandscape`, `supportsPictureInPicture`, and handles
  `screenLayout` / `smallestScreenSize` changes without recreation.

---

## 🏗️ Project Architecture

```
com.farshidrezaei.ccloudplus/
├── core/
│   ├── config/           # ApiConfig, AppConstants
│   ├── error/            # AppError, AppResult, ErrorHandler
│   ├── network/          # OkHttpClientProvider, DnsBypass, DnsPreset
│   ├── theme/            # CCloudColors, CCloudTypography (Vazirmatn), TvDimens
│   └── utils/            # DeviceUtils, StorageUtils, DownloadUtils, MediaFilters
├── data/
│   ├── model/            # Movie, Series, Genre, AdvancedFilter, DTOs
│   └── repository/       # BaseRepository, MovieRepository, SeriesRepository
├── player/
│   ├── ExoPlayerManager.kt  # 500MB Cache, Buffering & MediaSource Factory
│   └── VideoPlayerActivity.kt # PiP, Gestures, Subtitle Sync, Auto-Next
└── ui/
    ├── components/       # GlassBox, MediaCard, TvFocus, TvButtons, TvDetailHero/Controls,
    │                     # SectionFilterChips, RefreshableContent, FeaturedHeroCarousel
    ├── navigation/       # AppNavigation, GlassBottomNavigation, GlassSidebarNavigation
    ├── screens/          # Home, Movies, Series, Search, Favorites, Watched, Country,
    │                     # Downloads, Settings, About, SingleMovie/Series
    └── viewmodel/        # Movies/Series/Search, TopMovies/TopSeries, CountryFeed
```

---

## 🛠️ Tech Stack

- **Language**: Kotlin 2.0
- **UI Toolkit**: Jetpack Compose (Cinevex Glassmorphism OLED System)
- **Media Engine**: AndroidX Media3 ExoPlayer 1.4.1 (with `SimpleCache` & `DefaultLoadControl`)
- **Networking**: OkHttp 4.12.0 + OkHttp DNS over HTTPS
- **Image Loading**: Coil 2.7.0
- **Serialization**: Kotlinx Serialization JSON
- **Typography**: Vazirmatn Font Family

---

## 📄 License & Credits

| Role | Maintainer |
|:---|:---|
| Upstream project ([CCloud](https://github.com/code3-dev/CCloud)) | [Hossein Pira (code3-dev)](https://github.com/code3-dev) |
| Evolution & modernization | **Farshid Rezaei** |
| **Android TV optimization** (10-foot UI, D-pad focus engine, TV screens & player) | **Shahramdll** |

### 📺 About the Android TV Optimizer

**Shahramdll** is the Android TV optimizer of this project. The 10-foot layout, the shared
focus engine (`TvFocus.kt`, `TvButtons.kt`, `TvDimens.kt`), the TV-specific hero and detail
screens, the remote-driven player controls and every D-pad reachability fix documented above
come from that work — with the explicit goal that CCloud+ can be driven end to end with a
simple remote, without a mouse, touchscreen or on-screen pointer.

Released under the [MIT License](LICENSE).
