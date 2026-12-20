# Neon Glow — drawable-backed migration / verification matrix

## Surfaces → drawable → fit strategy

| Surface (measured slot) | Drawable | Fit / scaling | Verification |
|---|---|---|---|
| Full screen (edge-to-edge, incl. system bars) | bg_neon_glow_waves / grid / ribbon / depth (756x1344) | ContentScale.Crop, route-aware; WindowCompat decorFits=false, transparent bars | no white/black seam; no distortion |
| List/folder/song row (min 78dp, full width) | card_neon_glow_bg (923x398) | 9-slice: 22dp corners, cyan/magenta rim fixed, body stretches; accent tint 0.06 | rim crisp at any width |
| Chip / pill (~36dp, wrap width) | btn_pill_neon_glow (859x321) | 9-slice 18dp capsule ends | no stretched glow |
| Active tab capsule (56x34dp) | tab_indicator_neon_cyan (644x297) | 9-slice 17dp corners | round ends, no warp |
| Popup / context menu (216dp wide) | popup_menu_neon_glow (520x922) | 9-slice 18dp rim, explicit 216dp width | no vertical tube; text readable |
| Bottom nav dock (72dp + nav inset) | nav_bottom_dock_neon (1344x371) | 9-slice 26dp vertical / 12dp horizontal | circuit end-caps preserved |
| Mini-player (60dp fixed) | nav_bottom_dock_neon | 9-slice 18dp top corners | separate Row; zero overlap |
| Album/thumbnail frame (56–72dp square) | frame_album_neon_glow (768x768) | drawFillExact: content box → exact bounds, same clip as thumbnail | edge-to-edge, center alpha 43 (art visible) |
| Seekbar / slider thumb (28dp orb) | slider_thumb_neon_glow (423x424) | square crop, centered on track axis | no offset/squash |
| Folder/song accent (18dp) | ic_neon_spark_glow (792x820) | proportional fit | crisp, no block scaling |

## Cleanup verified
- `NeonBackdrop()` procedural Canvas function: REMOVED; ArchetypeLayer NEON_OUTLINE -> Unit.
- `VisualEngine.NEON_GLOW` Canvas branch: Unit.
- `ElementStyles` procedural neon softGlow + signatureEdge branch: replaced with 9-sliced card.
- `themeMaterial` overlay: excluded for neon (also frosty/liquid).
- Double backdrop: MrPlayerTheme skips ThemeBackdrop for all three PNG-backed themes;
  only MrPlayerRoot draws the route-aware backdrop.
- Frosty / Liquid: untouched beyond added mutual-exclusion guards; no cross-theme bleed.

## Accent switching
`neonAccentColor()` snaps `theme.accent` (including customAccent) to the six
AccentPalette presets — Cyan #00E5FF, Blue #448AFF, Pink #FF2D78, Green #39FF14,
Yellow #FFC400, Violet #B388FF — and applies a low-alpha tint (<=0.12) over the
glass body only. Source cyan/magenta rims are never recoloured.

## Build
BUILD SUCCESSFUL · 30/30 unit tests pass · 12/12 neon PNGs packaged ·
compiler errors / resource mismatches / missing imports: 0.
APK: /sdcard/Download/MrPlayer_ULTIMATE_REPAIRED.apk
sha256 2b6395adc5354c66c46dda18c3e1222d84ddc401ca5c534d1d5952c6309bd79b
Device runtime verification: NOT VERIFIED from this shell;
9-slice output validated by rendering the exact slice math from the PNGs.
