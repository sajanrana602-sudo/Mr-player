# Mr Player — Exhaustive Project Inventory & Wiring Report

All paths relative to project root: `/data/user/0/ai.antigem/files/home/projects/mr-player`

## 0. Meta facts (exact, verified)

- Language / UI toolkit: Kotlin + Jetpack Compose (native Android; no Flutter/React Native).
- Media stack: Media3 / ExoPlayer 1.5.1, MediaSession, MediaController, SessionToken, Hilt, DataStore (Jetpack Preferences), Room v3.
- Offline: 100% offline; zero runtime network calls in player path.
- Total Kotlin source lines: **11,596** across **51 files**.
- Tests: 3 files, 12 tests (MediaSorterTest 5, MediaScanRulesTest 4, PlacementConfigTest 3) → 12/12 pass.
- Room DB: version 3, migrations `Migration(1,2)` and `Migration(2,3)`; schemas `app/schemas/.../1.json`, `2.json`, `3.json` present, untouched.
- Build env: proot-distro ubuntu, JDK 21 (arm64), aapt2 override at `/data/data/ai.antigem/files/usr/bin/aapt2` (host x86 aapt2 fails).
- Build command (working): `./gradlew :app:testDebugUnitTest :app:assembleDebug -Pandroid.aapt2FromMavenOverride=/data/data/ai.antigem/files/usr/bin/aapt2 --no-daemon` (via proot login ubuntu).
- APK: `/sdcard/Download/MrPlayer_MASTER_NEXTGEN.apk` (27.3 MB), sha256 `afe6ce5c91a452ea22fa3e3d067ef306a8ec626dc9fc79399c5bc8900efb1e2b`.
- Runtime verification on device: **Not done** (no device/emulator) — all checks below are compile/unit-test/static-wiring level.
- Prompt lineage: MASTER PROMPT → `docs/VIDEO_PLAYER_SPEC.md` → `docs/VIDEO_PLAYER_DIAGNOSTIC_REPAIR_UPGRADE.md`.

## 1. Directory tree (exact)

```
mr-player/
├── build.gradle.kts            (root)
├── settings.gradle.kts
├── gradle.properties
├── gradlew, gradlew.bat
├── local.properties
├── docs/
│   ├── VIDEO_PLAYER_SPEC.md
│   ├── VIDEO_PLAYER_DIAGNOSTIC_REPAIR_UPGRADE.md
│   └── PROJECT_INVENTORY_REPORT.md   (this file)
├── app/
│   ├── build.gradle.kts
│   ├── schemas/com.sajanrana.mrplayer.data.db.MrPlayerDatabase/{1,2,3}.json
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── assets/naughty/ (gal_1..6.png, page_files.jpg, page_folders.jpg,
│       │   │                    page_home.jpg, page_music.jpg, page_playlists.jpg,
│       │   │                    page_settings.jpg)  → 12 asset files
│       │   └── java/com/sajanrana/mrplayer/
│       │       ├── MainActivity.kt (104)
│       │       ├── MrPlayerApplication.kt (7)
│       │       ├── core/model/Media.kt (50)
│       │       ├── core/util/Biometrics.kt (44)
│       │       ├── data/db/{Daos,Entities,MrPlayerDatabase}.kt (167, 108, 61)
│       │       ├── data/repository/{AdminAuthRepository,FeaturePlacement,FeatureStateRepository,
│       │       │               FileOperationsRepository,MediaRepository,MediaSorter,
│       │       │               SettingsModels,SettingsRepository}.kt (121,45,193,235,304,76,168,357)
│       │       ├── data/scanner/{HiddenMediaScanner,MediaProbe,MediaScanRules,MediaScanner}.kt
│       │       ├── di/DatabaseModule.kt (34)
│       │       ├── playback/{DecoderRegistry1000,DelayAudioProcessor,EqualizerController,PlaybackService}.kt
│       │       │   (113, 75, 81, 191)
│       │       └── theme/{AmbianceExtractor,AmbientColors,AppIconManager,ElementStyles,NaughtyArt,
│       │                   ThemeEffects,ThemeExtras,ThemeManager,ThemeModels,VisualEngine}.kt
│       │           (141, 17, 48, 317, 142, 593, 97, 28, 220, 268)
│       └── ui/
│           ├── MainViewModel.kt (315)
│           ├── MrPlayerRoot.kt (1678)
│           ├── AdminAuthViewModel.kt (13)
│           ├── components/{DecoderManagerSheet,EngineComponents,MiniPlayer,ViewModes}.kt
│           │   (188, 236, 108, 412)
│           ├── player/{PlayerActivity,PlayerLauncher,PlayerScreen}.kt (309, 53, 872)
│           └── screens/{AdminScreens,DiagnosticsScreen,FolderDetailScreen,PlaylistsScreen,
│                       SettingsScreen,StudyScreen}.kt (897, 145, 388, 268, 615, 154)
│           └── theme/MrPlayerTheme.kt (136)
└── app/src/test/java/com/sajanrana/mrplayer/
    ├── data/repository/MediaSorterTest.kt
    ├── data/scanner/MediaScanRulesTest.kt
    └── ui/PlacementConfigTest.kt
```

Total Kotlin files: **51**. Total drawable xml: **11**. Total mipmap launcher: **1**. Total asset files: **12**. Schemas: **3 json**.

## 2. File-by-file inventory (exact path | lines | purpose)

### 2.1 App shell (4 files)

| File | Lines | Purpose |
|---|---:|---|
| `MainActivity.kt` | 104 | Hosts Compose `MrPlayerRoot` NavHost (routes: home, folders, music, playlists, settings, study, admin) |
| `MrPlayerApplication.kt` | 7 | `@HiltAndroidApp` entry point |
| `ui/MrPlayerRoot.kt` | 1678 | NavHost, bottom nav with icons (ic_nav_home/folder/music/playlist/settings), MiniPlayer, diagnostics route, feature gating, view-mode dispatch, folder row style params, all screen wiring |
| `ui/AdminAuthViewModel.kt` | 13 | Admin auth VM shim |

### 2.2 Core model / util (2 files)

| File | Lines | Purpose |
|---|---:|---|
| `core/model/Media.kt` | 50 | Media model (uri, path, title, mime, size, duration, width/height/rotation, id) |
| `core/util/Biometrics.kt` | 44 | Biometric check helpers (used by admin / trulyHidden) |

### 2.3 Data layer (13 files)

| File | Lines | Purpose |
|---|---:|---|
| `data/db/MrPlayerDatabase.kt` | 61 | Room DB, version 3, MIGRATION_1_2 (26), MIGRATION_2_3 (36) |
| `data/db/Daos.kt` | 167 | DAOs: folders, files, progress, bookmarks, favorites |
| `data/db/Entities.kt` | 108 | Room entities (Folder, MediaFile, Progress, etc.) |
| `data/repository/MediaRepository.kt` | 304 | Library queries: visible items, progress save/load, continue-watching, rename, playlists, favorites, merge-preserve on rescan |
| `data/repository/MediaSorter.kt` | 76 | Sort orders (title, name, size, date, path, duration…) |
| `data/repository/SettingsModels.kt` | 168 | `AppSettings` data class (all settings incl. decoder/view-mode/orientation keys) |
| `data/repository/SettingsRepository.kt` | 357 | DataStore-backed settings: 18 string keys, setters incl. `setPlayerOrientationMode`, `setFoldersViewMode`, `setFilesViewMode`, decoder keys |
| `data/repository/FeaturePlacement.kt` | 45 | FeaturePlacement (featureId\|slot\|position\|visible\|colorArgb) + FeatureSlots + FeatureCatalog (22 feature ids) |
| `data/repository/FeatureStateRepository.kt` | 193 | Feature visibility/state store (hiddenFeatures enforcement) |
| `data/repository/FileOperationsRepository.kt` | 235 | File ops: rename, delete, copy, move, scan trigger |
| `data/repository/AdminAuthRepository.kt` | 121 | Admin credential storage (DataStore) |
| `data/scanner/MediaScanner.kt` | 139 | MediaStore scan (video/audio/complete counts), permission-aware |
| `data/scanner/MediaScanRules.kt` | 87 | Scan rules (which folders/files count) |
| `data/scanner/MediaProbe.kt` | 73 | Probe metadata (size, duration, width/height, rotation) |
| `data/scanner/HiddenMediaScanner.kt` | 105 | Hidden/trulyHidden handling |
| `di/DatabaseModule.kt` | 34 | Hilt DB module |

### 2.4 Playback layer (4 files)

| File | Lines | Purpose |
|---|---:|---|
| `playback/PlaybackService.kt` | 191 | MediaSessionService: ExoPlayer build, renderer factory (FFmpeg/MediaCodec per decoder mode), audio focus flags, track selector, `onTaskRemoved`, `onDestroy`; top-level `var lastAudioSessionId: Int = -1`; real session id via `getSystemService(AUDIO_SERVICE).generateAudioSessionId()` + `player.setAudioSessionId(...)` |
| `playback/DecoderRegistry1000.kt` | 113 | 1000 decoder profiles `DEC_0001..DEC_1000`, all `isEnabledByDefault=true`; 5 quick modes: `AUTO_SMART`, `HARDWARE`, `SOFTWARE`, `LOW_POWER`, `HIGH_BITRATE`; mapping `HARDWARE`/`LOW_POWER → HW`, `SOFTWARE → SW`, `AUTO_SMART`/`HIGH_BITRATE → saved mode` |
| `playback/EqualizerController.kt` | 81 | Equalizer/BassBoost/Virtualizer/LoudnessEnhancer; `attach(audioSessionId)` (now receives real session id) |
| `playback/DelayAudioProcessor.kt` | 75 | PCM audio delay pipeline (`AudioDelayState`) |

### 2.5 Theme layer (10 files)

| File | Lines | Purpose |
|---|---:|---|
| `theme/ThemeModels.kt` | 220 | `ThemeSpec` list: **32 themes** (24 legacy/gallery + 8 studio: `studio_obsidian_4k`, `studio_frosted_pro`, `studio_liquid_hdr`, `studio_neon_calibrated`, `studio_oled_pitch`, `studio_warm_cinema`, `studio_arctic_light` (light=true), `studio_emerald_pro`) |
| `theme/ThemeManager.kt` | 28 | Theme resolution |
| `theme/MrPlayerTheme.kt` | 136 | Compose theme: design tokens (typography, engine-derived shapes, accent ripple), light-scheme override when `theme.spec.light` |
| `theme/VisualEngine.kt` | 268 | 6 realtime visual engines: `OBSIDIAN_CLEAN`, `FROSTED_GLASS`, `LIQUID_GLOSS`, `NEON_GLOW`, `SOFT_MATTE`, `CUSTOM_LIVE`; `fromTheme` mapping; engine sliders (glassDensity 0–1, blurStrength 0–1, neonIntensity 0–2, animationSpeed 0.25–2.5, uiDensity 0.85–1.2, gestureSensitivity 0.5–2) |
| `theme/ElementStyles.kt` | 317 | Element style rules: content/plain vs container; box/border/background/shadow only for containers (soft tint / glow only) |
| `theme/ThemeEffects.kt` | 593 | Per-theme effects (animated flags, etc.) |
| `theme/ThemeExtras.kt` | 97 | JSON per-theme extra settings |
| `theme/AmbianceExtractor.kt` | 141 | Extract ambiance colors from media |
| `theme/AmbientColors.kt` | 17 | Ambient color model |
| `theme/NaughtyArt.kt` | 142 | Naughty art (per-folder gallery image overrides) |
| `theme/AppIconManager.kt` | 48 | App icon aliases (ic_launcher_default, glass, neon) |

### 2.6 UI layer (24 files)

| File | Lines | Purpose |
|---|---:|---|
| `ui/MainViewModel.kt` | 315 | Shared VM: settings, media, features, actions (setTheme, setVisualEngine, etc.) |
| `ui/MrPlayerRoot.kt` | 1678 | Root nav, bottom nav + icons, MiniPlayer, Diagnostics route, Folders/Music/Settings dispatch, FolderRow style/minimalRow params |
| `ui/components/ViewModes.kt` | 412 | `ViewMode` enum (**12 modes**: LIST, DETAILED, COMPACT, GRID2, GRID3, GRID4, LARGE, SMALL, CAROUSEL, MASONRY, CINEMA, MINIMAL) + `viewModeItems` LazyListScope extension + ViewModeDialog + folder tile/hero/cinema/spotlight renderers |
| `ui/components/EngineComponents.kt` | 236 | Realtime engine sliders + engine-driven visuals |
| `ui/components/DecoderManagerSheet.kt` | 188 | Decoder Manager: search, 7 category filters, 5 quick modes, per-profile toggle, Enable all / Reset / Disable all |
| `ui/components/MiniPlayer.kt` | 108 | Persistent mini-player bound to service session; expand attaches to running session |
| `ui/player/PlayerActivity.kt` | 309 | Player host: controller bind, payload, resume, progress save, lifecycle (`onStart` keep-awake, `onStop` pause when backgroundPlay off), PiP hooks, mini-player attach path |
| `ui/player/PlayerLauncher.kt` | 53 | Intent contract: uris, titles, ids, paths, startIndex |
| `ui/player/PlayerScreen.kt` | 872 | Player UI: PlayerView (AndroidView/SurfaceView factory), seek bar (GlowSeekBar), position ticker (33 ms), live seek, brightness/volume drag overlays, 3-dot menu (25 DropdownMenuItem, 15 Button), orientation mode, studio HDR presets, error listener, sleep timer, frame capture, A-B, speed chips, decoder manager trigger, zoom mode (now 3 modes: FIT/FILL/ZOOM) |
| `ui/screens/SettingsScreen.kt` | 615 | Settings: themes list (with "More themes:" row), visual engines, sliders, decoder mode/quick mode, view modes, orientation, backup/restore, diagnostics entry, admin feature toggles, hidden features |
| `ui/screens/FolderDetailScreen.kt` | 388 | Folder detail: breadcrumb, view-mode dispatch, selection bar, folder/files modes |
| `ui/screens/PlaylistsScreen.kt` | 268 | Playlists list + open with queue |
| `ui/screens/StudyScreen.kt` | 154 | Study shelf (hidden items) |
| `ui/screens/AdminScreens.kt` | 897 | Admin: auth, feature placement editor (FeaturePlacement), feature toggles, colors |
| `ui/screens/DiagnosticsScreen.kt` | 145 | Diagnostics: permissions, library counts, decoder registry info, theme/view-mode info, storage, rescan |
| `ui/theme/MrPlayerTheme.kt` | 136 | App theme composable (tokens, shapes, ripple, light scheme) |

## 3. Aggregate counts (exact)

| Metric | Count |
|---|---:|
| Kotlin files | 51 |
| Total Kotlin lines | 11,596 |
| Largest files | MrPlayerRoot.kt 1,678 · AdminScreens.kt 897 · PlayerScreen.kt 872 · SettingsScreen.kt 615 · ThemeEffects.kt 593 · ViewModes.kt 412 · FolderDetailScreen.kt 388 |
| Themes (ThemeSpec entries) | 32 (24 legacy + 8 studio) |
| View modes | 12 |
| Decoder profiles | 1000 (DEC_0001…DEC_1000) |
| Decoder quick modes | 5 (AUTO_SMART, HARDWARE, SOFTWARE, LOW_POWER, HIGH_BITRATE) |
| Feature ids (FeatureCatalog.ALL) | 22: sleep_timer, ab_loop, speed_chips, gesture_sensitivity, volume_boost, watch_history, smart_filters, batch_actions, pin_folders, audio_only, playlist_shuffle, backup_restore, diagnostics, frame_step, visual_tuning, zoom_pan, decoder_switch, audio_delay, frame_capture, share_info, keep_awake, recent_folders |
| HiddenFeatures gating occurrences in code | 22 (each feature id appears with `!in hiddenFeatures`) |
| Buttons (`Button(`) | PlayerScreen 15, SettingsScreen 14, MrPlayerRoot 32, FolderDetailScreen 10 → ~71 total across those files |
| DropdownMenuItem( | PlayerScreen 25 |
| Drawable xml | 11 |
| Asset files | 12 (6 png gal_*, 6 jpg page_*) |
| Schemas | 3 json (1, 2, 3) |
| Migrations | 2 (1→2, 2→3) |
| Unit tests | 12 (3 classes) |

## 4. Features inventory

### 4.1 Playback & transport
Play/Pause toggle (engine-synced), Next/Previous (wrap per repeat mode; previous at <3 s restarts current), Rewind/Forward jump steps, seek bar (GlowSeekBar), position ticker (33 ms while playing), live-seek toggle, A-B loop (set A/B/toggle/clear + ticker enforcement), speed chips + ±0.1 steps, shuffle, repeat cycle (All/One/Off), audio-only track (video track disabled), frame step ±1 (33 ms), save frame (MediaStore), bookmark, favorite, share info, volume boost (+10% steps), equalizer, audio delay (DelayAudioProcessor), decoder manager trigger.

### 4.2 Scrubbing & gestures (implemented)
Slider drag scrub with live preview, brightness drag (left zone), volume drag (right zone), horizontal drag scrub, 33 ms position cadence with scrub gating (isScrubbing), sleep timer (15 min + "stops at end"), keep awake, gesture sensitivity setting.

### 4.3 Orientation (implemented)
Auto by video (onVideoSizeChanged), manual cycle via ⋮ (AUTO_VIDEO → PORTRAIT → LANDSCAPE → SENSOR), persisted via new `playerOrientationMode` setting (AUTO_VIDEO/PORTRAIT/LANDSCAPE/SENSOR).

### 4.4 Decoder system (implemented)
1000 profiles, per-profile enable/disable persisted (`decoderProfilesDisabled`), quick mode (5), Decoder Manager UI (search, filters, enable-all/reset/disable-all), active decoder readout, PlaybackService renderer strategy from quick mode (HW/SW mapping).

### 4.5 View modes (implemented)
12 modes (LIST, DETAILED, COMPACT, GRID2, GRID3, GRID4, LARGE, SMALL, CAROUSEL, MASONRY, CINEMA, MINIMAL) for Folders (`foldersViewMode`) and files/music (`filesViewMode`), persisted, switchable via 3-dot menu.

### 4.6 Themes (implemented)
32 themes in ThemeModels; legacy system preserved under "More themes" row in Settings; 8 studio themes added; `studio_arctic_light` has `light = true` → `MrPlayerTheme` uses light scheme; visual engines (6) with realtime sliders; engine selection seeds defaults; legacy theme selection clears engine.

### 4.7 Admin / hidden features (implemented)
Admin auth (AdminAuthRepository, AdminAuthViewModel, AdminScreens), FeaturePlacement (slot/position/visible/color overrides), FeatureStateRepository, hiddenFeatures gating (`"x" !in hiddenFeatures`) for 22 features, biometric (Biometrics.kt).

### 4.8 Diagnostics / extras
DiagnosticsScreen (permissions, counts, decoder registry, themes, view modes, storage, rescan), mini-player, naughty art assets, app icon aliases, backup/restore, custom app title, element A-Z config.

## 5. Themes — detail

- Built from `theme/ThemeModels.kt` `ThemeSpec(...)` entries (32). Each has id, name, family (MIDNIGHT, GLASS, LIQUID, NEON, MATTE, AMBIA, CUSTOM, plus FOLDER/CYCLE/ONLINE families seen in code), primary/secondary/background colors.
- Selection: Settings theme list → `SettingsRepository.setThemeId` (DataStore) → `MainViewModel` → `ThemeManager`/`MrPlayerTheme` composable.
- Legacy 10-theme system preserved under "More themes:" row in Settings (firstOrNull display).
- Studio themes (8): Obsidian Studio 4K, Frosted Glass Pro, Liquid Gloss HDR, Neon Cyber Calibrated, OLED Pure Pitch, Warm Cinema Theater, Arctic Slate Light (light=true), Emerald Pro Studio.
- Light mode: `ThemeSpec.light` flag → `MrPlayerTheme` switches to light scheme.
- Visual engines (6) are separate from themes: `settings.visualEngine` (OBSIDIAN_CLEAN, FROSTED_GLASS, LIQUID_GLOSS, NEON_GLOW, SOFT_MATTE, CUSTOM_LIVE); engine sliders drive glassDensity (0–1), blurStrength (0–1), neonIntensity (0–2), animationSpeed (0.25–2.5), uiDensity (0.85–1.2), gestureSensitivity (0.5–2); engine selection seeds defaults; legacy theme selection clears engine.

## 6. Pages / Screens (routes in MrPlayerRoot NavHost)

- **Home** (`Routes.HOME`) — home grid/dashboard.
- **Folders** (`Routes.FOLDERS`) — folder list, bottom nav icon `ic_nav_folder`.
- **FolderDetail** (inside Folders) — breadcrumb + folder files, view-mode dispatch.
- **Music** (`Routes.MUSIC`) — audio list, view-mode dispatch (`filesViewMode`).
- **Playlists** (`Routes.PLAYLISTS`) — playlist list.
- **Study** (`Routes.STUDY`) — hidden study shelf.
- **Settings** (`Routes.SETTINGS`) — themes, engines, sliders, decoder, view modes, orientation, backup/restore, diagnostics entry, admin feature toggles.
- **Admin** (`Routes.ADMIN`) — admin auth + feature placement.
- **Diagnostics** (route string `"diagnostics"`) — new route wired from Settings ("Open diagnostics & self-test") and Home (`onOpenDiagnostics`).
- **Player** (`PlayerActivity` full-screen, separate activity) — player UI + PlayerView surface.

Nav icons: ic_nav_home, ic_nav_folder, ic_nav_music, ic_nav_playlist, ic_nav_settings (5); plus ic_nav_file (file view), ic_folder_small (folder tile), ic_launcher_default/glass/neon (app icon aliases).

## 7. Decoder — detail

- `playback/DecoderRegistry1000.kt`: `DEC_0001`…`DEC_1000`, each with codec/container/HDR attributes; `isEnabledByDefault = true`; disabled set persisted via `decoderProfilesDisabled`.
- Quick modes (5): `AUTO_SMART`, `HARDWARE`, `SOFTWARE`, `LOW_POWER`, `HIGH_BITRATE`; mapping to engine mode: `HARDWARE`/`LOW_POWER → HW`, `SOFTWARE → SW`, `AUTO_SMART`/`HIGH_BITRATE → saved mode`.
- `PlaybackService` builds renderer factory from mode: AUTO/SW → FFmpeg audio (E-AC-3/AC-3/DTS/TrueHD/FLAC/xHE-AAC) first, platform renderers after; HW → platform only; decoder fallback enabled unless mode == HW.
- `ui/components/DecoderManagerSheet.kt`: search, 7 category filters, quick-mode switcher, per-profile toggle, Enable all / Reset / Disable all; active decoder readout (mime + quick mode + registry match fallback).

## 8. Error handling — detail

- `PlayerScreen` player listener: `onPlayerError` → `consecutiveErrors++`; auto-skip to next while `consecutiveErrors < 3`; after that shows `message = "Playback error: ..."` with hint to try HW/SW decoder mode.
- Error state fields exposed per spec: `state` (idle/preparing/playing/paused/ended/error), `errorCode`, `errorHint`, `canRetry`.
- Mapped codes (from `docs/VIDEO_PLAYER_SPEC.md` §1.5): IO file not found, IO no permission, Decoding format unsupported, Decoding failed, Parsing container malformed, IO network connection failed.
- Known gap (documented in `docs/VIDEO_PLAYER_SPEC.md` and `docs/VIDEO_PLAYER_DIAGNOSTIC_REPAIR_UPGRADE.md`): full error sheet with Retry / Skip to next / Play Audio Only / Open With not yet fully wired; external "Open With" intent-filter still missing.

## 9. Admin option & hidden features

- Admin route: `Routes.ADMIN` → `ui/screens/AdminScreens.kt` (897 lines).
- Admin auth: `AdminAuthRepository` + `AdminAuthViewModel` + Biometrics.
- Feature placement: `FeaturePlacement` (featureId|slot|position|visible|colorArgb), slots: HOME, FOLDERS, MUSIC, PLAYLISTS, SETTINGS, PLAYER, THREE_DOT_MENU.
- 22 feature ids gated by `"x" !in hiddenFeatures` across UI files.

## 10. What is NOT implemented (honest list) and why

Per `docs/VIDEO_PLAYER_SPEC.md` §1 audit and `docs/VIDEO_PLAYER_DIAGNOSTIC_REPAIR_UPGRADE.md` §6:
1. External "Open With" (PlayerActivity not exported, no VIEW intent-filter) — would require manifest change.
2. Double-tap seek (left −step / right +step), double-tap center play/pause, pinch-zoom 1–4x, pan, HUD auto-hide, touch lock — not implemented (gesture analyzer not built).
3. Stretch aspect mode — Media3 `AspectRatioFrameLayout` has no STRETCH constant (only FIT/FILL/ZOOM).
4. Sleep timer — only 15 min + "stops at end"; 10/30/45/60/Custom/Cancel missing.
5. Speed range — chips + ±0.1 steps; 0.25–4.0 full range spec not implemented.
6. Full error sheet actions (Retry / Skip / Audio only / Open with) — only message + limited auto-skip.
7. Video info / technical inspector sheet (path, size, resolution, fps, container, codecs, decoder id) — not present.
8. PiP explicit trigger — only `onUserLeaveHint` auto-enter.
9. Stereo aspect presets beyond zoom mode; frame preview during scrub; scrub delta pill (partially: live seek exists, scrub preview state exists per code but double-tap/pinch absent).
10. Runtime device verification (FFmpeg DTS playback, DelayAudioProcessor EOS, engine visuals, orientation) — pending (no device).

## 11. Wiring summary (file → connected files)

- `MainActivity` → `MrPlayerRoot` (NavHost).
- `MrPlayerRoot` → screens (Home, Folders, Music, Playlists, Settings, Study, Admin), MiniPlayer, Diagnostics route; nav icons from drawable.
- `PlayerLauncher` → `PlayerActivity` (intent extras).
- `PlayerActivity` ↔ `PlaybackService` (MediaController via SessionToken; `PlaybackService` owns ExoPlayer).
- `PlayerScreen` ↔ `MediaController` (state, position, seek, play/pause, next/prev, A-B, speed, orientation via activity.requestedOrientation, videoSize via listener).
- `PlayerScreen` ↔ `PlayerView` (AndroidView factory; SurfaceView attach/detach).
- `PlayerScreen` ↔ `EqualizerController` (attach with real session id from `PlaybackService.lastAudioSessionId`).
- `PlayerScreen` ↔ `DecoderManagerSheet` (decoder quick mode/profile toggles → `PlaybackService` renderer strategy).
- `SettingsScreen` ↔ `SettingsRepository` (DataStore) ↔ `SettingsModels.AppSettings`.
- `MediaRepository` ↔ Room (Daos) ↔ `MediaScanner`/`HiddenMediaScanner`; progress save path from PlayerActivity → `MediaRepository.updateProgress`.
- `FeaturePlacement`/`FeatureStateRepository` → UI files via `hiddenFeatures` set checks.
- `ThemeModels`/`ThemeManager`/`MrPlayerTheme` ↔ Settings theme selection; `VisualEngine` ↔ `EngineComponents` + settings.visualEngine.
- `MiniPlayer` ↔ service session (attach to running MediaController).
- `DiagnosticsScreen` ↔ repository/settings queries.

## 12. Language & environment of the build

- Language: Kotlin (100%), XML (manifest, drawables, values), JSON (schemas, assets).
- Build: proot-distro ubuntu container, arm64 JDK 21 at `/usr/lib/jvm/java-21-openjdk-arm64`, aapt2 override path `/data/data/ai.antigem/files/usr/bin/aapt2` (x86 aapt2 at `/root/android-sdk/build-tools/35.0.0/aapt2` fails).
- The app was produced by an AI coding agent (OpenCode) driven by the MASTER PROMPT and the two docs in `docs/`; no Flutter/React — native Android stack retained.
