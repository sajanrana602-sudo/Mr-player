# MR PLAYER — SEEK WATERMARK, TIME LABELS & VIDEO-AWARE ORIENTATION
## Master Engineering Prompt (implementation-complete)

### Scope
Strictly three changes inside the existing native Android Kotlin/Jetpack Compose app
`mr-player` (`com.sajanrana.mrplayer`). No new engine, no removals, no redesign.

### 1. Scrub watermark (center overlay)
- While the user drags the timeline seek bar (`dragging == true` and `duration > 0`),
  show a centered HUD over the video.
- Contents: direction (`SEEKING FORWARD` / `SEEKING BACKWARD`), target timestamp,
  delta (`+mm:ss` / `-mm:ss`), and source timestamp.
- Use the active theme accent/primary for emphasis; readable contrast over video.
- Disappear immediately on release (`dragging == false`).
- No fake values: target = `sliderPos * duration`, source = actual `position`.

### 2. Time labels beside the progress bar
- Left: remaining time, `Remaining -mm:ss` (clamped at 0).
- Right: total length of the currently playing file, `Length mm:ss`.
- Support >1 hour (`h:mm:ss`); never show negative/NaN/Infinity.
- Keep the existing seek bar and its 1:1 finger mapping unchanged.

### 3. Video-aware orientation independent of system Auto Rotate
- On `onVideoSizeChanged`, compute effective orientation from width, height,
  `unappliedRotationDegrees` (90/270 swap), and `pixelWidthHeightRatio`, with a
  hysteresis band so near-square videos do not flip repeatedly.
- In `AUTO_VIDEO` mode, request `SCREEN_ORIENTATION_LANDSCAPE` / `PORTRAIT`
  from the Activity automatically, regardless of the phone's global auto-rotate.
- Apply **once per video** (guard keyed by mode + size + rotation). Repeated
  `requestedOrientation` calls caused surface recreation and black screens — must
  never happen.
- Manual modes (PORTRAIT / LANDSCAPE / SENSOR) from the ⋮ menu still work and force
  re-application.
- Do not change the user's global device auto-rotate setting.

### Verification
- `./gradlew :app:testDebugUnitTest :app:assembleDebug -Pandroid.aapt2FromMavenOverride=...`
- Device checks: drag → watermark appears with correct delta; release → disappears;
  left/right labels correct; landscape video rotates even with system auto-rotate OFF;
  portrait video stays portrait; no playback restart on orientation.

### Files expected to change
`ui/player/PlayerScreen.kt` (watermark, time row, auto orientation call),
`ui/player/OrientationResolver.kt` (already present), unit tests unchanged.
