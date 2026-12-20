# Liquid Gloss — measured dimension audit & PNG implementation

## STEP 1 — measured source geometry (alpha-thresholded, 1024² art)

| Drawable | Content box (α≥90) | W×H | Ratio | Role |
|---|---|---|---|---|
| `card_liquid_gloss_bg` | x[51,973] y[300,724] | 922×424 | 2.17 | wide gel card, glossy rim |
| `btn_pill_liquid_gloss` | x[104,928] y[384,640] | 816×256 | 3.19 | capsule pill |
| `popup_menu_liquid_gloss` | x[256,768] y[78,946] | 512×868 | **0.59** | **tall** gel panel |
| `nav_bottom_dock_liquid` | x[51,407]? no: y[407,617] | 922×210 | 4.39 | wide short dock |
| `tab_indicator_liquid_cyan` | x[224,799] y[362,662] | 575×300 | 1.92 | capsule + cyan glow |
| `slider_thumb_liquid_gloss` | bubble x[620,760] y[430,590] | 140×160 | ~1 | gel bubble inside track art |
| `frame_album_liquid_gloss` | x[146,878] y[146,878] | 732×732 | 1.00 | square frame, centre α≈60 |
| `ic_liquid_droplet_gloss` | x[251,821] y[126,904] | 570×778 | 0.73 | droplet accent |
| 4× `bg_liquid_gloss_*` | full 756×1344 | — | 0.56 | full-bleed fluid art |

Measured UI targets (from code): row min 78dp (72dp thumb), chip ~32–36dp,
slider track 4dp / thumb 20–30dp, menu 216–264dp, nav 72dp + nav-bar inset,
mini-player 60dp, thumbnail 56–72dp square.

## Old code-drawn Liquid Gloss — REMOVED

- `WateryGlassLayer()` (Canvas sine waves, neon grid, sky, moving specular band) — deleted.
- `VisualEngine.LIQUID_GLOSS` Canvas branch in `EngineBackdrop` — replaced with `Unit`
  (backdrop now comes from PNGs in `ThemeBackdrop`).
- `ElementStyles` code-drawn gradient/gloss liquid branch — replaced with 9-sliced gel PNG.

## Theme exclusivity (Frosty ≠ Liquid)

`isFrostyGlass()` returns false for any liquid engine/family/id; `isLiquidGloss()`
returns false when `isFrostyGlass()` is true. Both are checked in the same order
in `ThemeEffects`, `ElementStyles`, `MrPlayerTheme`, menus, chips, nav, thumbnails
and mini-player — neither theme can override the other.

## STEP 2 — applied rules

- **Backgrounds** edge-to-edge `ContentScale.Crop`, route-aware:
  waves (default), stream (Settings), ribbon (folder), depth (player/diagnostics).
  Transparent status/nav bars retained from the earlier edge-to-edge setup;
  faint depth overlay at 0.10 alpha.
- **Card** 9-slice 22dp corners (glossy rim crisp, smooth fluid centre stretches).
- **Pill** 9-slice 18dp circular endpoints — no distortion at any width.
- **Menu** 9-slice 18dp border, width 216dp, no vertical gel tube;
  white / `#E0F7FA` text over translucent teal `#0A3242 @ 0.74`.
- **Dock** 9-slice 24dp ends, 72dp high, `navigationBarsPadding()`;
  mini-player stacked in the Scaffold `Column` at 60dp — no overlap.
- **Tab indicator** 9-slice 17dp corners, `#14E3EA` glow capsule.
- **Slider thumb** = tight gel-bubble crop drawn at 30dp exactly on the track axis.
- **Droplet** = proportional 18dp accent in folder rows.
- **Album frame** — the frosty version previously used Crop overshoot, so the
  frame edge was clipped and did not meet the thumbnail edge. Both themes now use
  `drawFillExact()`: the measured square content box maps **exactly** onto the
  thumbnail bounds, and thumbnail + frame share the same clip shape.

## Files changed

- `theme/LiquidGloss.kt` (new), `theme/FrostyGlass.kt` (exclusivity + exact frame fill)
- `theme/ThemeEffects.kt`, `theme/VisualEngine.kt`, `theme/ThemeModels.kt`, `theme/ElementStyles.kt`
- `ui/theme/MrPlayerTheme.kt`, `ui/MainViewModel` untouched (engine defaults kept)
- `ui/MrPlayerRoot.kt`, `ui/components/EngineComponents.kt`, `ui/components/MiniPlayer.kt`
- `ui/screens/{SettingsScreen,FolderDetailScreen,PlaylistsScreen,AdminScreens}.kt`
- `ui/player/PlayerScreen.kt`

Build: `BUILD SUCCESSFUL` · **30/30 tests pass** · all 12 liquid PNGs packaged ·
`WateryGlassLayer` references = 0.
APK: `/sdcard/Download/MrPlayer_ULTIMATE_REPAIRED.apk`
sha256 `3478c947eca8ceb6262bea987825098533299542b51e702500cdf94f0ccb3fa6`.
9-slice output visually validated by rendering the exact slice math from the PNGs.
Device runtime verification: **NOT VERIFIED** from this shell.
