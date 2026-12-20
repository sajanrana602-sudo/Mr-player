# Frosted Glass — measured dimension audit & 9-slice repair

## STEP 1 — measured source geometry (alpha-thresholded content bounds)

All decoration PNGs are **1024×1024 canvases with large transparent margins**.
The old code drew the whole square into any container with a plain stretch,
which collapsed the art. Real content boxes (alpha ≥ 90):

| Drawable | Source canvas | Opaque content box | Content W×H | Ratio | Intended shape |
|---|---|---|---|---|---|
| `bg_frost_snow_mist` | 756×1344 | full | 756×1344 | 0.56 | full-bleed portrait |
| `bg_frost_pine_forest` | 756×1344 | full | 756×1344 | 0.56 | full-bleed portrait |
| `bg_frost_snow_waves` | 756×1344 | full | 756×1344 | 0.56 | full-bleed portrait |
| `bg_frost_glass_overlay` | 756×1344 | full | 756×1344 | 0.56 | full-bleed overlay |
| `card_snow_icicle_bg` | 1024² | x[66,959] y[278,742] | 893×464 | **1.92** | wide card, snow cap on top |
| `btn_pill_frosted_snow` | 1024² | x[128,896] y[317,690] | 768×373 | **2.06** | wide pill, snow cap on top |
| `popup_menu_frosted_glass` | 1024² | x[319,701] y[62,952] | 382×890 | **0.43** | **tall** frosted panel |
| `nav_bottom_dock_snow` | 1024² | x[37,987] y[360,660] | 950×300 | **3.17** | wide short dock |
| `tab_indicator_cyan_glow` | 1024² | x[84,940] y[204,826] | 856×622 | **1.38** | wide capsule, snow cap |
| `frame_album_snow_icicle` | 1024² | x[120,904] y[110,890] | 784×780 | 1.00 | square frame |
| `ic_snowflake_crystal` | 1024² | x[110,914] y[50,974] | 804×924 | ~1.00 | square icon |
| `slider_thumb_frosted_ice` | 1024² | whole slider; ice capsule x[394,629] y[204,819] | 235×615 | **0.38** | vertical thumb inside track art |

### Measured UI target sizes (from code, dp)

| Component | Actual measured size | Old behaviour | New behaviour |
|---|---|---|---|
| Root screen | full width × full height incl. system bars | backdrop inside Scaffold padding → black seams | backdrop outside Scaffold, `ContentScale.Crop`, `WindowCompat` edge-to-edge |
| Folder / song row | `fillMaxWidth`, `heightIn(min=78dp)`, thumb 72dp, content padding 14h/8v | card PNG squashed → ice band mid-card | 9-slice: 18dp corners, 22dp icicle cap, **16dp top text clearance** |
| Filter chip / pill | `FilterChip` ~32dp high, text 1 line | pill PNG stretched → distorted snow cap | 9-slice: 18dp round ends, 10dp cap |
| Settings slider row | `Slider` 48dp, track 4dp, thumb 20dp | `settings_rows` carried the stretched icicle card + white bar | `settings_rows` now plain; clean cyan track + white thumb, no PNG behind |
| Subtitle sliders | same | same | same |
| Popup / dropdown menu | 264dp wide (constrained), ~11 items | vertical ice column from 0.43-ratio art stretched into menu | 9-slice: 20dp uniform corners, light frosted tint, 264dp width |
| Bottom nav dock | 72dp high + navigation-bar inset | dock PNG stretched | 9-slice 26dp corners, fixed 72dp height, `navigationBarsPadding()` |
| Mini-player | 60dp fixed, 38dp art, 3×40dp controls | emitted unsafely in Scaffold → overlapped nav | wrapped in `Column`, own 60dp row, non-overlapping text/controls |
| Thumbnail frame | 56–72dp square | full 1024² squashed | cropped square region, uniform fit |
| Seek thumb | 20×28dp | whole 1024² slider squashed into 26dp box | crop x[394,629] y[300,720] only |

## Root causes fixed

1. **Whole-canvas stretch** (`drawPainter(stretch=true)`) — replaced with a real
   nine-slice renderer `drawNineSlice()` using `DrawScope.drawImage` with exact
   source/destination `IntOffset`/`IntSize` cells; integer boundaries prevent seams.
2. **Popup ice column** — popup art is 0.43 tall; 9-slice keeps the frosted border
   at 20dp and stretches only the smooth centre. Dark opaque `0xFF4E6E8C` container
   replaced with light `0xFFD6EEFA @ 0.86`.
3. **Mini-player / nav overlap** — Scaffold's `bottomBar` places every direct
   child at the same y; wrapped in `Column`.
4. **Slider ice strip** — `settings_rows` added to `PLAIN_ELEMENTS`.
5. **Text over icicles** — 16dp top clearance on list/folder/card rows.
6. **Edge-to-edge** — backdrop outside Scaffold padding; transparent bars;
   overlay at 0.10 alpha uses `bg_frost_glass_overlay`.

## Files changed

- `theme/FrostyGlass.kt` — 9-slice engine, measured slices, seek-thumb crop, route-aware backgrounds
- `theme/ElementStyles.kt` — plain slider/switch rows, icicle top clearance
- `theme/ThemeEffects.kt` — light glass overlay layer
- `ui/MrPlayerRoot.kt` — bottomBar Column, menu tint/width
- `ui/components/MiniPlayer.kt` — 60dp non-overlapping row, 9-sliced dock
- `ui/components/EngineComponents.kt` — nav inset/height, clean slider colours
- `ui/player/PlayerScreen.kt` — cropped ice thumb
- `ui/screens/{SettingsScreen,FolderDetailScreen,PlaylistsScreen,AdminScreens}.kt` — menu tint

Build: `BUILD SUCCESSFUL`, 30/30 unit tests pass. APK:
`/sdcard/Download/MrPlayer_ULTIMATE_REPAIRED.apk`
sha256 `b8491212fc479fd551e6e312bf2bf13b5cc948641a1468efb11147332e830b0a`.
Runtime device verification: **NOT VERIFIED** from this shell (no emulator/install rights);
9-slice output was visually validated by rendering the exact slice math from the PNGs.
