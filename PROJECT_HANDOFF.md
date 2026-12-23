# MR PLAYER — COMPLETE PROJECT HANDOFF / RESTORE STATE

**Purpose:** If Antigem is cleared/uninstalled and a fresh AI agent is given only
`https://github.com/sajanrana602-sudo/Mr-player`, that agent can clone, build,
and continue from the exact point reached — **without rebuilding from scratch**.

**Last updated:** 2026-12-23
**Repo:** https://github.com/sajanrana602-sudo/Mr-player (public, branch `main`)
**Latest release / downloadable APK:** https://github.com/sajanrana602-sudo/Mr-player/releases/tag/v1.0.1
**Direct APK:** https://github.com/sajanrana602-sudo/Mr-player/releases/download/v1.0.1/MrPlayer_v1.0.1.apk
**APK sha256:** `911f946ba7d9fbfb60930e7feb85ac9f43dd7c02d6946cecc8c97b29bc284d1a`
**Version:** `versionCode = 10001`, `versionName = "1.0.1-from-scratch"` (app/build.gradle.kts)
**Build verified:** `BUILD SUCCESSFUL`, `30/30` unit tests pass, 0 compiler errors.

---

## 1. IMPORTANT CLARIFICATION: Firebase
**Firebase is NOT integrated.** No `google-services.json`, no Firebase SDK, no
Firestore/Auth. All data is local (Room v3 with `Migration(1,2)` and
`Migration(2,3)`, DataStore preferences). The only online link is **GitHub
Releases** for the in-app updater (`UpdateManager.kt`). Do not assume Firebase
exists — if the user asks for Firebase later, treat it as a new feature.

## 2. Restore procedure for a fresh agent
```bash
# In the Antigem proot Ubuntu environment (or equivalent Android build shell):
cd ~/projects
git clone https://github.com/sajanrana602-sudo/Mr-player.git
cd Mr-player
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-arm64
./gradlew :app:testDebugUnitTest :app:assembleDebug \
  -Pandroid.aapt2FromMavenOverride=/data/data/ai.antigem/files/usr/bin/aapt2 --no-daemon
cp app/build/outputs/apk/debug/app-arm64-v8a-debug.apk /sdcard/Download/MrPlayer_ULTIMATE_REPAIRED.apk
```
- Git auth for future pushes: `gh auth login` (or `gh auth setup-git`) — gh was
  authenticated as `sajanrana602-sudo` before data clear; credentials do NOT
  survive data clear.
- Cloning and reading the public repo needs no login.
- `gradle/wrapper/gradle-wrapper.jar` is committed — no wrapper regeneration.
- `local.properties`, `build/`, `.gradle/` are gitignored; Gradle recreates them.

## 3. Architecture (current)
- Native Kotlin + Jetpack Compose, Gradle 8.11.1, AGP 8.7.3, Kotlin 2.0.21,
  KSP 2.0.21-1.0.28, Hilt 2.52, Compose BOM 2024.09.03, Media3 1.5.1,
  compileSdk 35 / minSdk 24 / targetSdk 35, `buildConfig = true`.
- **NO XML layouts** — 100% Compose. Only XML resources are `themes.xml`,
  `strings.xml`, `diag_file_paths.xml`, and 11 vector launcher/nav icons.
- Playback: MediaController/session with local ExoPlayer fallback; FFmpeg
  audio renderer for E-AC-3/AC-3/DDP; `DelayAudioProcessor` guarded.
- Orientation: `OrientationResolver.kt` (width/height + rotation metadata + pixel
  ratio + hysteresis); auto/manual persisted.
- Decoder registry: `DecoderRegistry1000.kt` — 1000-profile catalog/preference
  layer over real MediaCodec/FFmpeg decoders (AUTO/HW/SW).
- Persistence: Room v3 + DataStore. **Migrations 1→2 and 2→3 and schemas 1/2/3
  must never be modified.**
- Edge-to-edge: `WindowCompat.setDecorFitsSystemWindows(window, false)`,
  transparent status/nav bars, `shortEdges` cutout, `navigationBarsPadding()`
  on `AppBottomNav` only. Backdrop drawn OUTSIDE Scaffold padding in
  `MrPlayerRoot.kt`; `MrPlayerTheme` skips its base backdrop for all four
  PNG-backed themes (no double-draw).

## 4. Visual engine selector (FINAL — 6 engines)
`VisualEngine.kt` enum order = selector order in Settings:
1. `OBSIDIAN_CLEAN` — "Obsidian Clean" (code-drawn minimal dark)
2. `FROSTED_GLASS` — "Frosted Glass" (12 `bg_frost_*`/`frosty*` PNGs, 9-slice)
3. `LIQUID_GLOSS` — "Liquid Gloss" (12 `bg_liquid_gloss_*`/`liquid*` PNGs, 9-slice)
4. `LAVA_HOT` — "Lava Hot" (32 `lava_ember_*` PNGs, luminance-cropped + 9-slice)
5. `NEON_GLOW` — "Neon Glow" (12 `bg_neon_glow_*`/`neon*` PNGs, 9-slice)
6. `CUSTOM_LIVE` — "Custom Live" (code-drawn custom accent engine)

### Theme registry (`ThemeModels.kt`, FINAL — 3 themes)
`fully_custom` (Custom), `watery_glass` (Liquid Gloss), `lava_hot` (Lava Hot).
All 29 legacy code-drawn themes from the user's removal list were deleted from
`THEMES` and from Admin Screen ThemeCards. `SOFT_MATTE` engine removed.
`More themes` button removed from Settings — all theme switching happens through
the Visual engine selector. Corner radius by engine: Obsidian 8, Frosted 18,
Liquid 22, Lava 16, Neon 14, CustomLive 16 dp.

### Strict theme isolation (DO NOT BREAK)
`isFrostyGlass()` (`FrostyGlass.kt`), `isLiquidGloss()` (`LiquidGloss.kt`),
`isLavaHot()` (`LavaHot.kt`), `isNeonGlow()` (`NeonGlow.kt`) are **mutually
exclusive** with guards in all directions (engine + `engineForDisplay` + spec id).
`ElementStyles.elementStyle()` has early surface branches for all four; they
never call `themeMaterial`, `softGlow`, or `signatureEdge` — **no code-drawn
outline/border on PNG-backed themes** (user explicitly forbade it).

### Shared 9-slice engine
`FrostyGlass.kt` owns `FrostSlice`, `drawNineSlice()`, `drawUniform()`,
`drawFillExact()`, `frostSurface()`, `frostOverlay()`. Other theme modules reuse
these internal helpers. All container PNGs are drawn as true 9-slices (fixed
corners/edges, stretched centre) with integer boundaries to avoid seams.
Thumbnail frames use `drawFillExact()` (content bbox → exact thumbnail bounds,
same clip shape). Lava PNGs are **fully opaque with a 96px black right/bottom
pad**, so their content boxes were measured by luminance (not alpha).

## 5. Settings screen (FINAL — deliberately minimal)
Removed at user request: Auto scan / Deep scan toggles (auto scan now defaults
true and `MainViewModel.init` always calls `refreshLibrary()`), entire
View & sort section (available in folder/file 3-dot menu), entire Subtitle
appearance section, entire Library & Playback Diagnostics + buttons, More themes.
Remaining: header with 3s admin hold, Privacy & security, Visual engine + accent
palette, realtime sliders, Glass effects + Reset defaults, Study Shelf &
Playlists, Wallpaper, backup/restore, Decoder mode + Decoder manager, Neon
accent / Reduce motion / Dynamic ambiance / Background playback / Resume
playback, Advanced colors, About, and **UpdateCard at the very bottom**.
Sliders: custom `SlimSlider` in `EngineComponents.kt` — 3dp rounded track,
6×18dp pill thumb (Lava keeps its own molten PNG seekbar).

## 6. Critical bug fixes already applied (do not regress)
- **Mini-player / nav overlap:** Scaffold `bottomBar` wraps `MiniPlayer` (60dp)
  + `AppBottomNav` (72dp + nav inset) in a `Column`.
- **Seekbar jump-back:** `PlayerScreen.kt` sets `position` optimistically on
  scrub/commit plus `seekSettleUntilMs` (500–600ms) so Media3 polling cannot
  snap UI back to pre-seek position.
- **Strict gesture lock:** axis lock before any action; horizontal = seek only,
  vertical = brightness(left)/volume(right) only.
- **Album frame edge-to-edge:** exact content-box fill, transparent/untouched
  centre; Lava uses 8 rim cells of `card_frame`.
- **Popup menus:** `themeMenuSurface()` injects 264dp (frosty) / 216dp (liquid &
  neon & lava); M3 chip/nav borders transparent for PNG themes.
- **Auto-scan:** always runs on app open.

## 7. GitHub updater (installed in this version)
- `updates/UpdateManager.kt` → `api.github.com/repos/sajanrana602-sudo/Mr-player/releases/latest`
- `ui/components/UpdateCard.kt` → bottom of Settings; "Update Now" downloads
  first `.apk` asset into `filesDir/updates/` and installs via FileProvider;
  "Update Later" persists tag in SharedPreferences.
- Manifest: `INTERNET`, `REQUEST_INSTALL_PACKAGES`; `diag_file_paths.xml` has
  `<files-path name="updates" path="updates/" />`.
- Release tag parsing: `v1.0.2` → `10002` compared against `BuildConfig.VERSION_CODE`.
- Current release `v1.0.1` == installed 10001 → no update card until next tag.

## 8. Files & documentation in repo
- `PROJECT_HANDOFF.md` (this), `PROJECT_MANIFEST.json` (inventory + sha256),
  `docs/PROMPT_HISTORY.md` (chronological user-request log),
  `docs/mr_player_ui_dimensions_audit.txt` (1456-line full dimension audit),
  `docs/{FROSTY_DIMENSION_AUDIT,LIQUID_GLOSS_DIMENSION_AUDIT,NEON_GLOW_MIGRATION_REPORT,LAVA_HOT_THEME_REPORT,GITHUB_UPDATER}.md`,
  plus earlier repair/inventory/spec reports at repo root.
- 79 drawable files in `app/src/main/res/drawable/`: 12 frost + 12 liquid +
  12 neon + 32 lava + 11 vector XMLs.

## 9. Runtime verification honesty
Device runtime inspection was NEVER available from this shell (`dumpsys`
permission denial, `uiautomator` dalvik-cache denial, no install rights).
All geometry was validated statically and by rendering exact 9-slice math from
the PNGs with PIL. Never claim on-device visual verification unless actually run.
