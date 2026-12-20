# Mr Player — Video Player Subsystem

**Engineering Specification & Implementation Prompt**

Package: `com.sajanrana.mrplayer` · Kotlin/Compose · Media3 1.5.1 · Hilt · Room v3
Scope: the full-screen video/audio player (`PlayerActivity` + `PlayerScreen` + `PlaybackService`)
Status: specification v1, grounded in the repository as of this audit.

---

## 0. Scope, non-goals & product decisions

### In scope
- `ui/player/PlayerActivity.kt`, `ui/player/PlayerScreen.kt`, `ui/player/PlayerLauncher.kt`
- `playback/PlaybackService.kt`, `playback/EqualizerController.kt`, `playback/DelayAudioProcessor.kt`
- Decoder integration: `playback/DecoderRegistry1000.kt`, `ui/components/DecoderManagerSheet.kt`
- Shared state: `ui/MainViewModel.kt`, `data/repository/MediaRepository.kt`, `data/db/Daos.kt`
- Entry points: `ui/MrPlayerRoot.kt` (Folders/FolderDetail/Music/Home strips), `ui/screens/FolderDetailScreen.kt`,
  `ui/screens/PlaylistsScreen.kt`, `ui/screens/StudyScreen.kt`, `ui/components/MiniPlayer.kt`
- Theme integration: `theme/*`, `ui/theme/MrPlayerTheme.kt`

### Explicit product decisions (do NOT re-add)
These were removed/declined in earlier product decisions and must stay out of the player:
- Subtitle sync offset (ms) control
- Quick last-played resume card
- Quick matching external subtitle picker / auto-detect
- Subtitle appearance quick controls in the player
- Auto-play next video toggle (queue advance remains a user action)

Subtitle *appearance* (size / color / background / outline) already exists in Settings and is applied to
`PlayerView.subtitleView`; that stays.

### Non-negotiables
- 100% offline: no network calls in the player path.
- Room migrations `Migration(1,2)`, `Migration(2,3)` and schemas `1.json`/`2.json`/`3.json` stay untouched.
- `/Android` exclusion rules and FFmpeg/E-AC-3 audio fallback stay intact.
- Do not claim "final" / "zero bugs" / "240 Hz lag-free" in output.

---

## 1. Current-state summary (verified in code)

| Area | Current implementation | Status |
|---|---|---|
| Session | `PlayerActivity` builds a `MediaController` to `PlaybackService` (`MediaSessionService`) | ✅ wired |
| Decoder stack | ExoPlayer + `FfmpegAudioRenderer` + platform renderers, decoder fallback, track language | ✅ wired |
| Surface | `PlayerView` via `AndroidView`, `useController = false`, 4 resize modes | ✅ basic |
| Seeking | `GlowSeekBar` (thin track + glowing dot), realtime scrub, throttled live seek | ✅ wired |
| Position cadence | 33 ms ticker while playing, 250 ms idle | ✅ wired |
| Gestures | Drag: horizontal seek, left brightness, right volume | ⚠️ partial |
| Double-tap seek | Not implemented | ❌ missing |
| Pinch zoom / pan | Not implemented (only resize modes) | ❌ missing |
| Orientation | Auto by video / lock / sensor via player menu | ⚠️ not persisted |
| HUD auto-hide | Controls always visible | ❌ missing |
| PiP | `onUserLeaveHint()` auto-enters PiP, aspect from video size | ⚠️ no explicit control |
| Error UX | Listener shows a message, auto-skips up to 3 items | ⚠️ partial |
| Sleep timer | 15 min + end-of-media; no cancel / other durations | ⚠️ partial |
| Speed | chips 0.5–2.0 + ±0.1 steps (0.1–4.0) | ✅ wired |
| A-B loop | Set A / B / clear via menu + ticker enforcement | ✅ wired |
| Equalizer | `EqualizerController` exists, but the player calls `attach(0)` (audio session 0) | ❌ bug |
| Audio-only | Track type disabled for video | ✅ wired |
| Save frame | MediaStore write on IO dispatcher | ✅ wired |
| Bookmarks / favorite | Wired to Room through `MainViewModel` | ✅ wired |
| Progress persistence | Every 5 s while playing, on pause, on destroy (detached scope) | ✅ wired |
| Resume | Reads `lastPositionMs` when `resumePlayback` is on | ✅ wired |
| External "Open with" | `PlayerActivity` is `exported=false` and has no `VIEW` intent-filter | ❌ missing |
| Mini-player | Bound to the service, expand attaches to the running session | ✅ wired |
| Decoder manager | 1000-profile registry + manager dialog from player and Settings | ✅ wired |

Known concrete bugs found in this audit (all fixed in the follow-up round):
1. `eqController.attach(0)` at `PlayerScreen.kt:261, 426, 432` — the equalizer binds to audio session **0**
   instead of the player's session. Fixed: `PlaybackService` now generates the real audio session id
   (`getSystemService(AUDIO_SERVICE)` → `generateAudioSessionId()`), applies it via
   `player.setAudioSessionId(...)`, exposes it as `lastAudioSessionId`, and the player attaches
   the Equalizer with that id.
2. `zoomMode` 0 and 1 both mapped to `RESIZE_MODE_FIT` (redundant). Fixed: zoom cycle now yields
   FIT / FILL / ZOOM (3 distinct modes).
3. No lifecycle overrides (`onPause`/`onStop`/`onStart`) in `PlayerActivity`. Fixed: `onStart` applies
   keep-awake when "Keep awake" is on or video is playing; `onStop` pauses the controller when
   `backgroundPlay` is off.
Also fixed this round: player orientation mode is persisted (`playerOrientationMode` setting:
AUTO_VIDEO / PORTRAIT / LANDSCAPE / SENSOR).
4. `PlayerActivity` can not be launched by external apps (no VIEW intent filter, not exported).

---

## 2. Architecture & ownership

```
┌───────────────────────────── App process ─────────────────────────────┐
│ MainActivity (library UI)                                             │
│   └─ MrPlayerRoot ─ MiniPlayer ── MediaController ──┐                 │
│   └─ Folders/FolderDetail/Music ── PlayerLauncher ──┼─ Intent ──►    │
│                                                     │               │
│ PlayerActivity (full-screen player host)             │               │
│   └─ PlayerScreen (Compose overlay + PlayerView)     │               │
│        └─ MediaController ─────────────────────────┘               │
│                                                                       │
│ PlaybackService : MediaSessionService                                │
│   └─ ExoPlayer (FFmpeg audio + platform renderers, track selector)   │
│   └─ MediaSession                                                     │
│   └─ SettingsRepository (decoder/quick mode, background play)        │
└──────────────────────────────────────────────────────────────────────┘
```

Ownership rules:
- **Only the service owns the ExoPlayer instance.** UI never constructs a player; it talks through
  `MediaController` (Player interface) so the session survives activity recreation and PiP.
- **PlayerActivity owns the controller connection** and releases it in `onDestroy`.
- **PlayerScreen owns transient UI state** (menu open, scrub drag, A-B points, sleep timer, orientation mode).
  Anything that must survive rotation or back-navigation is persisted (settings DataStore or the media session).
- **MainViewModel owns library/bookmark/favorite persistence** via `MediaRepository` → Room.

---

## 3. Observable player state machine

The player must expose one exhaustive state (currently only `playing: Boolean` + `duration` exist).

```
IDLE ──setMediaItems──► PREPARING ──ready──► READY ──play──► PLAYING
  ▲                        │                 │               │
  │                     error             pause             pause
  │                        ▼                 ▼               ▼
  └──── stop ◄────────── ERROR ◄──retry──  PAUSED ◄──────────┘
                           ▲                 │
                           │              ended / next
                           └──────────── ENDED
```

`Buffering` is a sub-state of `PREPARING`/`PLAYING` driven by `Player.STATE_BUFFERING`.

Required exposed fields (StateFlow / Compose state):
`state`, `isPlaying`, `isBuffering`, `positionMs`, `durationMs`, `bufferedPositionMs`,
`videoWidth`, `videoHeight`, `fps`, `bitrate`, `errorCode`, `errorHint`, `canRetry`, `audioOnly`.

Error mapping (human readable):

| Media3 code | Hint | Actions |
|---|---|---|
| `ERROR_CODE_IO_FILE_NOT_FOUND` | File moved or deleted | Rescan library, Open with |
| `ERROR_CODE_IO_NO_PERMISSION` | Storage permission / All files access | Open app settings |
| `ERROR_CODE_DECODING_FORMAT_UNSUPPORTED` | Codec not supported by this device | Switch decoder mode, Audio only |
| `ERROR_CODE_DECODING_FAILED` | Decoder crashed on this file | Retry with SW/FFmpeg, Audio only |
| `ERROR_CODE_PARSING_CONTAINER_MALFORMED` | Corrupted container | Open with, skip |
| `ERROR_CODE_IO_NETWORK_CONNECTION_FAILED` | (offline app) unreachable URI | Check file |

Error UI must offer: **Retry**, **Skip to next**, **Play Audio Only**, **Open with…**, **Details**.

---

## 4. Lifecycle, PiP, multi-window, screen off/on

Rules (each must be implemented and tested):

1. **onCreate**: build controller; read launch data; if queue empty attach to the running session and
   mirror `currentMediaItem` metadata; else `setMediaItems(items, startIndex, 0)`, apply resume, `prepare()`, `play()`.
2. **onStart/onStop**: while visible, keep the screen on only if the user enabled "Keep awake" or video is playing.
   On `onStop` (not PiP, not finishing to background-play):
   - if `backgroundPlay` is off → `pause()`
   - always persist progress.
3. **onDestroy**: persist progress, release controller. Never leave an orphaned audio stream.
4. **Configuration change** (rotation): no player recreation (manifest already declares
   `configChanges=orientation|screenSize|…`); surface detach/reattach must be handled by `PlayerView`.
5. **PiP**: enter on `onUserLeaveHint` only when playing; aspect ratio from video size (clamped
   0.42–2.38); hide overlay controls in PiP; on exit restore overlay. Explicit menu trigger uses
   `setPictureInPictureParams` + `enterPictureInPictureMode`.
6. **Screen off/on**: playback continues if `backgroundPlay`, else pauses; on unlock the video surface
   re-attaches without black frames.
7. **Multi-window / split-screen**: overlay must be responsive; controls stay reachable; no fixed heights
   that clip in small windows.

---

## 5. Entry-point & queue contract

`PlayerLauncher.play(context, items, startIndex)` sends:

| Extra | Meaning | Required |
|---|---|---|
| `uris` | ordered media URIs | yes |
| `titles` | display titles (aligned) | yes |
| `ids` | Room/library ids (aligned) | yes |
| `paths` | filesystem paths (aligned, for rename/progress) | yes |
| `startIndex` | initial item | yes |

Entry points that MUST all work with the same contract:

| Entry | Code path | Status |
|---|---|---|
| Folders → inside folder → item tap | `FolderDetailScreen` → `PlayerLauncher.play(context, items, index)` | ✅ |
| Folders → inside folder → grid card | `MediaCard` onClick | ✅ |
| Music tab rows | `MusicScreen` → `PlayerLauncher.play(context, audio, index)` | ✅ |
| Favorites / Continue watching strips | `MediaCard` → single-item queue | ✅ (queue = 1 item; should pass the whole strip) |
| Playlists | `PlaylistsScreen` → `PlayerLauncher.play(context, items, index)` | ✅ |
| Study shelf | `StudyScreen` → `PlayerLauncher.play(context, hidden, index)` | ✅ |
| External content URI / SAF document | No `VIEW` intent-filter, activity not exported | ❌ |

External-open requirements:
- Add `intent-filter` for `ACTION_VIEW` with `scheme=content|file` and `mimeType=video/*` and `audio/*` to
  `PlayerActivity` (exported=true) **or** a dedicated `ExternalPlayerActivity`.
- Request/retain read permission for the passed URI; resolve display name via
  `ContentResolver.query(OpenableColumns.DISPLAY_NAME)`.
- Queue = the single external item; on error fall back to "Open with".

Queue rules: prev/next wrap according to `RepeatMode`; at the last item with repeat off, next is disabled;
folder/playlist queue is the exact visible ordered list.

---

## 6. Video surface management

- Keep `PlayerView` (SurfaceView) as default; expose an option for TextureView when a device/effect
  requires it (visual color matrix currently relies on drawWithCache).
- Attach: `AndroidView(factory = PlayerView).player = controller`; detach on dispose; never hold a stale
  controller across rotations.
- On re-attach (rotation, PiP exit, multi-window), if the surface is lost the player must be nudged:
  `player.setVideoSurfaceView(view)` / `player.seekTo(currentPosition)` is NOT enough in all cases;
  preferred: call `controller.setVideoSurfaceView(null)` then reattach the new surface and ensure
  `playWhenReady` is preserved.
- Handle black-screen deadlocks: when `onRenderedFirstFrame` does not arrive within 2 s of `READY`,
  show a "surface not rendering" banner with Retry / Reattach.
- Audio-only mode must not attach a video surface at all.

---

## 7. Orientation engine

Data:
- `VideoSize { width, height, pixelWidthHeightRatio, unappliedRotationDegrees }`
- effective dimensions: if `unappliedRotationDegrees % 180 == 90` → swap width/height.
- `effectiveLandscape = effectiveWidth > effectiveHeight`; otherwise portrait.

Modes (persisted in DataStore, e.g. `player_orientation_mode`):

| Mode | Behavior |
|---|---|
| `AUTO_VIDEO` (default) | Landscape → `SCREEN_ORIENTATION_LANDSCAPE`; portrait → `SCREEN_ORIENTATION_PORTRAIT`; unknown size → keep current |
| `LOCK_LANDSCAPE` | `SCREEN_ORIENTATION_LANDSCAPE` |
| `LOCK_PORTRAIT` | `SCREEN_ORIENTATION_PORTRAIT` |
| `SENSOR` | `SCREEN_ORIENTATION_SENSOR` (or `FULL_SENSOR`) |

Rules:
- Apply on `onVideoSizeChanged` and on mode change.
- User override wins until the activity finishes.
- On exit: restore the normal app orientation (`MainActivity` is not locked; `PlayerActivity` setting dies
  with it, but if a global requestedOrientation is set it must be reset in `onDestroy`).
- Manifest already handles configChanges → no recreation on flip.

---

## 8. Scrubbing & slider architecture

State separation:

```
playbackPositionMs  ← ticker (33 ms while playing, 250 ms idle), NEVER written while isScrubbing
isScrubbing         ← set true on first DOWN on the slider, false on release
scrubPreviewMs      ← finger position → ms (1:1, no clamping to stale position)
```

Rules:
1. While `isScrubbing`, the ticker must not overwrite the slider value (already implemented via `dragging`).
2. The preview must be 1:1 with the finger (`valueAt(x) = x / width`).
3. Show during scrub: elapsed preview, remaining preview, and delta pill (`+00:24` / `-00:15`).
4. Optional frame preview indicator (thumbnail of nearest keyframe, throttled ≥ 200 ms, cached).
5. Live-seek mode (toggle): throttle actual `seekTo` to ≥ 350 ms; off → seek only on release.
6. On release: commit `seekTo(target)`, set `pendingSeekTarget`, ignore positions that arrive before
   `onPositionDiscontinuity`/seek completion, then resume tracking (prevents snap-back).
7. Brightness/volume overlays: same principle; brightness uses `WindowManager.LayoutParams.screenBrightness`
   (0.01..1.0), volume uses `controller.volume` 0..1 plus loudness boost for >100%, live numeric badge and
   icon shift (mute/low/high), mute toggle on double-tap of the icon.

Test cases: drag fast left/right, release outside bar, drag while paused, seek during buffering, 4K long file.

---

## 9. Gesture system

Zones (left 33% — center 34% — right 33%), priority: slider > HUD > gestures.

| Gesture | Zone | Action | Status |
|---|---|---|---|
| Drag horizontal | video | scrub with preview pill (accumulated dx × sensitivity) | ⚠️ incremental seek only |
| Drag vertical | left | brightness 0–100% smooth | ✅ |
| Drag vertical | right | volume 0–100% + boost, mute at 0 | ✅ |
| Double-tap | left | seek −step (configurable 5/10/15/30/60 s) | ❌ |
| Double-tap | right | seek +step | ❌ |
| Double-tap | center | play/pause (configurable) | ❌ |
| Pinch | video | zoom 1x–4x | ❌ |
| Pan | video (zoomed) | move zoomed frame | ❌ |
| One-tap | anywhere | toggle HUD | ❌ (HUD always visible) |
| Long-press | anywhere | optional speed boost (2x while held) | ❌ optional |

Conflict rules:
- Do not consume events the system gesture nav owns (edge swipes).
- `detectTapGestures` and `detectDragGestures` must not run in the same `pointerInput` block without a
  shared `awaitEachGesture` dispatcher; use one analyzer that classifies after slop.
- A slider drag must cancel video gestures.

Configurable jump step persisted in DataStore (`player_jump_seconds`, default 10).

---

## 10. HUD / overlay

- Auto-hide after 3 s of no interaction while playing; stay visible while paused / menu open / scrubbing.
- Tap on video toggles HUD.
- HUD contains: top bar (back, title, ⋮), center transport (prev / play-pause / next), bottom bar
  (time row, seek bar, back-to-folder), optional badge row (resolution/FPS/bitrate).
- Touch lock: hides controls, shows a small lock chip; 2 taps unlock (existing Super Lock overlay keeps this).
- All controls must remain single-line labels and adapt with font scale.

---

## 11. Transport controls

| Control | Contract |
|---|---|
| Play/Pause | `controller.play()/pause()`; sync with hardware keys, notification, PiP, audio focus |
| Previous | `seekToPrevious()`; at <3 s goes to previous item, else restarts current |
| Next | `seekToNext()`; disabled at queue end unless repeat |
| Rewind/Forward | `seekTo(position ∓ stepSeconds)` with step setting |
| Time row | elapsed · remaining (`-`) · total · (optional) bitrate/res/fps |
| Back-to-folder | finish activity, persist progress |
| Media keys | `MediaSession` handles; UI listens to `onIsPlayingChanged` |

---

## 12. 3-dot (⋮) menu & sub-sheets

Every row must be wired; `hiddenFeatures` (Feature Placement, slot `THREE_DOT_MENU`) gates optional ones.

| # | Item | Current code | Status |
|---|---|---|---|
| 1 | A-B Loop (set A / B / clear) | `abStart/abEnd` + ticker | ✅ |
| 2 | Speed (`0.25`–`4.0`, reset 1.0) | `showSpeedSheet`, chips + ±0.1 | ⚠️ 0.25 min missing |
| 3 | Sleep timer (10/15/30/45/60/End/Custom/Cancel) | only 15 min + End | ⚠️ partial |
| 4 | Keep awake | `activity.keepScreenOn` | ✅ |
| 5 | Orientation mode | added this round | ⚠️ not persisted |
| 6 | Live seek toggle | added this round | ✅ |
| 7 | Shuffle | `setShuffleModeEnabled` | ✅ |
| 8 | Repeat cycle (All/One/Off) | `setRepeatMode` | ✅ |
| 9 | Audio only | `TRACK_TYPE_VIDEO` disabled | ✅ |
| 10 | Aspect ratio (Fit/Fill/Stretch/16:9/4:3/21:9/Original) | 4 resize modes | ⚠️ partial |
| 11 | Frame step ±1 | ±33 ms | ✅ basic |
| 12 | Save frame | MediaStore IO | ✅ |
| 13 | Add bookmark | Room | ✅ |
| 14 | Favorite | Room | ✅ |
| 15 | Super Lock | overlay + 2-tap unlock | ✅ |
| 16 | Jump to timestamp | slider dialog | ✅ |
| 17 | Decoder info | readout + Settings note | ⚠️ |
| 18 | Decoder manager (1000) | `DecoderManagerDialog` | ✅ |
| 19 | Volume boost +10% | `LoudnessEnhancer` (attach(realSessionId)) | ✅ fixed (session id from service) |
| 20 | Equalizer | dialog + `EqualizerController.attach(realSessionId)` | ✅ fixed (session id from service) |
| 21 | Visual tuning + HDR presets | dialog, ColorMatrix applied | ✅ |
| 22 | Audio delay | `DelayAudioProcessor` via `AudioDelayState` | ✅ |
| 23 | Share / media info | share intent with title • artist | ⚠️ basic |
| 24 | Video info inspector (path/size/codec/decoder id) | not present | ❌ |
| 25 | PiP trigger | only `onUserLeaveHint` | ⚠️ |
| 26 | Retry / Open with / Audio-only on error | message only | ⚠️ |
| 27 | Subtitles loader / track picker / sync | product decision: removed | ⛔ excluded |

---

## 13. Decoder integration

- `DecoderRegistry1000` exposes `DEC_0001..DEC_1000`, all enabled by default
  (`decoderProfilesDisabled` empty), categories VIDEO/AUDIO/CONTAINER/HDR, and 5 quick modes.
- Quick mode maps to the service strategy via `DecoderQuickModes.toDecoderMode()`:
  `HARDWARE`/`LOW_POWER` → HW, `SOFTWARE` → SW, `AUTO_SMART`/`HIGH_BITRATE` → saved mode.
- `PlaybackService` builds the renderer factory from this strategy (FFmpeg audio first in AUTO/SW,
  MediaCodec fallback controlled by `setEnableDecoderFallback`).
- The decoder manager must show the **active decoder readout** for the playing media:
  mime type + selected decoder name + profile id. Media3 exposes the selected decoder via
  `AnalyticsListener.onDecoderInitialized(eventTime, decoderName, initializedTimestampMs)` and
  `onDownstreamFormatChanged`. If event access is awkward through `MediaController`, fall back to
  `currentMediaItem` mime + quick mode + the registry profile matching the mime.
- Toggling profiles is persisted; disabling every profile for a codec family must NOT hard-fail playback:
  the service quick mode remains authoritative (registry is a catalog/preference layer over the real
  MediaCodec/FFmpeg decoders).

---

## 14. Cross-app state wiring

| State | Writer | Reader | Rule |
|---|---|---|---|
| Continue watching progress | `PlayerActivity.saveProgress()` every 5 s / pause / destroy | `MediaRepository.observeRecent()` | keyed by library id, never by URI |
| Resume timestamp | same row `lastPositionMs` | `PlayerActivity` on open when `resumePlayback` | skip if within 5 s of end |
| Play count | `FeatureStateRepository.recordPlay(id)` on transition | Home/stats | skip blank ids |
| Mini player | `PlaybackService` session | `MiniPlayer` controller in `MrPlayerRoot` | expand attaches to the same session, never restarts |
| Theme | `SettingsRepository` | `MrPlayerTheme` in both activities | player theme must match app theme |
| Privacy | `showHiddenGlobally` / `trulyHidden` / `hiddenFolders` | `MediaRepository.visible()` | hidden items must not leak into queue/continue-watching |
| Favorites / bookmarks | `MainViewModel` → Room | player menu | ids must be library ids, not URIs |

Audio-overlap rule: opening a song/video replaces the current session queue (`setMediaItems`), never
creates a second player; the mini-player reflects the same session.

---

## 15. File-by-file wiring map

| File | Responsibility | Hooks to verify |
|---|---|---|
| `AndroidManifest.xml` | PlayerActivity exported + VIEW filter, PiP support, configChanges, player theme | intent-filters, `supportsPictureInPicture`, `launchMode` |
| `res/values/themes.xml` | fullscreen player theme, cutout | `windowFullscreen`, `layoutInDisplayCutoutMode` |
| `ui/player/PlayerLauncher.kt` | Intent contract + parsing | extras alignment, external URI |
| `ui/player/PlayerActivity.kt` | Controller lifecycle, queue setup, resume, progress save, PiP, ambiance | `onCreate`, `onStart/onStop`, `onDestroy`, `onUserLeaveHint`, `onPictureInPictureModeChanged`, `saveProgress`, `closePlayer` |
| `ui/player/PlayerScreen.kt` | Overlay UI, gestures, HUD, menus, dialogs, seek bar | every menu row, gesture zones, ticker, error listener |
| `playback/PlaybackService.kt` | ExoPlayer, renderers, track selector, audio focus, background play | `onCreate`, `onTaskRemoved`, `onDestroy`, quick-mode mapping |
| `playback/EqualizerController.kt` | EQ / bass / virtualizer / loudness | attach with **real** audio session id |
| `playback/DelayAudioProcessor.kt` | PCM delay pipeline | configure/flush/EOS |
| `playback/DecoderRegistry1000.kt` | 1000 profiles + quick modes | all enabled default, mapping |
| `ui/components/DecoderManagerSheet.kt` | Manager UI | search/filter/toggle/enable-all |
| `ui/MrPlayerRoot.kt`, `ui/screens/FolderDetailScreen.kt`, `ui/screens/PlaylistsScreen.kt`, `ui/screens/StudyScreen.kt` | Entry points | queue + index correctness |
| `ui/components/MiniPlayer.kt` | Persistent session bar | expand to running session |
| `ui/MainViewModel.kt` | Bookmark/favorite/progress actions | id correctness |
| `data/repository/MediaRepository.kt` | Progress/rename/playlists/bookmarks | updateProgress, findById |
| `data/db/Daos.kt` | SQL | `updateProgress`, `findByPath` |
| `theme/*`, `ui/theme/MrPlayerTheme.kt` | Player colors/glow | accent consistency |

---

## 16. Acceptance checklist

Playback & surface
- [ ] Video opens from every entry point in §5 and renders frames (no black screen).
- [ ] Rotate during playback: no black frame, position preserved.
- [ ] PiP enter/exit: video and controls restore, position preserved.
- [ ] Back press: progress saved, no orphan audio, activity finishes.
- [ ] Screen off/on and split-screen behave per §4.

Orientation
- [ ] Landscape video → landscape in Auto mode.
- [ ] Portrait video → portrait in Auto mode.
- [ ] Lock modes and sensor override work; preference persists.

Scrubbing
- [ ] Slider follows the finger 1:1 with preview time and delta pill.
- [ ] Ticker never overwrites during drag.
- [ ] Release seeks once and does not snap back.
- [ ] Brightness/volume overlays update live with badges.

Gestures
- [ ] Double-tap zones seek/play-pause with configured step.
- [ ] Pinch zoom 1–4x + pan + reset.
- [ ] No conflict with system back gesture.

Menu
- [ ] Every row in §12 performs a visible action (except excluded subtitle rows).
- [ ] Error state offers Retry / Skip / Audio-only / Open with.
- [ ] Decoder manager opens from the player and shows the active readout.

Data
- [ ] Continue watching updates and resumes.
- [ ] Mini-player stays in sync; no audio overlap.
- [ ] Favorites/bookmarks/progress survive a rescan (merge-preserve).

Build
- [ ] `./gradlew :app:testDebugUnitTest :app:assembleDebug` green.
- [ ] Room schemas unchanged.

---

## 17. Ready-to-paste implementation prompt

> Implement the Video Player subsystem spec in `docs/VIDEO_PLAYER_SPEC.md` for Mr Player
> (`com.sajanrana.mrplayer`, Kotlin/Compose/Media3 1.5.1/Hilt/Room v3) at `app/src/main/java/com/sajanrana/mrplayer`.
> Rules: 100% offline; keep Room migrations 1→2, 2→3 and schemas untouched; keep `/Android` exclusion;
> keep FFmpeg/E-AC-3 audio fallback; do not re-add the removed subtitle items (sync offset, external picker,
> subtitle quick controls) or the auto-play-next toggle; never claim "final"/"zero bugs".
> Work file by file:
> 1. `ui/player/PlayerLauncher.kt` + `AndroidManifest.xml`: external VIEW (content/file, video/*, audio/*),
>    aligned extras (uris/titles/ids/paths/startIndex), exported external entry.
> 2. `ui/player/PlayerActivity.kt`: onStart/onStop/onDestroy lifecycle, PiP params + explicit trigger,
>    progress save on every path, restore orientation on exit, error state plumbing.
> 3. `ui/player/PlayerScreen.kt`: HUD auto-hide, double-tap zones with configurable step, pinch-zoom/pan/reset,
>    7 aspect modes, persisted orientation mode, scrub preview (time + delta + optional frame), brightness/
>    volume overlay badges, retry/open-with/audio-only error sheet, video info inspector, PiP menu row,
>    sleep timer durations + cancel, full speed range 0.25–4.0, active decoder readout.
> 4. `playback/PlaybackService.kt`: expose the real audio session id to the UI (e.g. via MediaSession custom
>    command or onAudioSessionIdChanged analytics), keep quick-mode mapping.
> 5. `playback/EqualizerController.kt`: attach with the real session id (fix `attach(0)`).
> 6. `ui/MainViewModel.kt` + `data/repository/MediaRepository.kt` + `data/db/Daos.kt`: progress/resume/
>    continue-watching wiring verified by id.
> 7. Add `docs`-referenced tests where pure logic can be unit-tested (orientation decision, scrub mapping,
>    queue wrap, decoder quick-mode mapping).
> Verify with `./gradlew :app:testDebugUnitTest :app:assembleDebug -Pandroid.aapt2FromMavenOverride=/data/data/ai.antigem/files/usr/bin/aapt2 --no-daemon`
> and report a wiring matrix with every checklist item marked PASS/FAIL honestly.
