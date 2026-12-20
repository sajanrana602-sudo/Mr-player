# Lava Hot — isolated theme integration report

## Step A — Cleanup
Repo-wide grep for `lava_hot` / `Lava Hot` / `lava_ember` in code, XML, docs:
ZERO pre-existing references. No obsolete theme definitions, switcher entries,
XML overlays, palettes or stale references existed. Nothing removed; all other
themes (Frosty, Liquid, Neon, legacy) untouched.

## Step B — Drawable audit
32 files present (brief said 30; pack includes 2 extra `_alt` icons).
All are FULLY OPAQUE (alpha 255) with baked-in dark backgrounds and a uniform
96px black pad at right/bottom. Content boxes were measured by luminance>=18:
bg_screen 864x1152 full; card_bg 625x827; card_frame 633x940; corner_frame 790x827;
pill_active 1087x473; pill_inactive 1088x404; bar_lava 1805x385; divider 1518x215;
slider_track 1527x301; track_inactive 1561x244; thumb 665x676; switch_on 960x451;
switch_off 959x422; check/radio ~620-723 square; 12 icons ~500-795 square.
Recommendation applied: crop to measured box first, then 9-slice (caps fixed,
centre stretch) or exact-fill for square frames/icons — never stretch the black pad.

## Step C — UI metrics (from code)
Rows 78/64dp, thumbs 72/56dp, folder rows 72/60/52dp, card corner clamp 10-24dp,
chips pill 50%, menu 216dp, nav 72dp + nav inset, mini-player 60dp,
nav icons 28dp / indicator 56x34dp, slider 32dp Canvas / 8dp lava track / 20dp thumb,
accent icons 18dp, panels 20dp, grid spacing 6dp, carousel 184dp.

## Step D — Registration + slot map
Registered ThemeSpec("lava_hot", "Lava Hot", CUSTOM, #FFFF7A00, #FFFF3D00,
#140A06, #050201) + Admin slot 8 + corner radius 16dp.
New module: theme/LavaHot.kt — `isLavaHot()` with 3-way exclusivity.
| Slot | Asset | Fit |
|---|---|---|
| Screen bg | bg_screen | ContentScale.Crop edge-to-edge |
| Rows/cards | card_bg | 9-slice 20dp |
| Panel/menu | card_frame | 9-slice 18dp, 216dp wide |
| Nav + mini-player | bar_lava | 9-slice 24/12dp |
| Chips/pills | pill_active/inactive | 9-slice 18dp, transparent chip container |
| Switch | switch_on/off + radio_on/off knob | 9-slice 16dp, 52x32dp |
| Checkbox/radio | check_*/radio_* | exact crop 24dp |
| Sliders | track/track_inactive/thumb | horizontal 3-slice track, 20dp orb thumb |
| Thumbnails | corner_frame | exact-fill, same clip |
| Dividers | divider | centre stretch |
| Folder/music icons | ic_folder/ic_music | crop-to-content 18dp |
| Action icons | 12x ic_* | crop-to-content, proportional |
Mutual-exclusion guards added to Frosty/Liquid/Neon helpers; ThemeBackdrop and
MrPlayerTheme skip duplicate backdrops for all four PNG-backed themes.

## Step E — Verification
BUILD SUCCESSFUL; 30/30 unit tests pass; 32/32 lava assets + all prior theme
assets packaged; compiler errors 0; 9-slice output rendered from exact math and
visually checked (crisp rim, no black pad, no stretched corners); themes isolated.
APK: /sdcard/Download/MrPlayer_ULTIMATE_REPAIRED.apk
sha256 476670772004d8b5702c6e63b3a77131f9d9f93aa0c95c0dd4cde6c4cc555e1f
Runtime device check: NOT VERIFIED from this shell (no install/UI capture rights).
