# Mr Player — Video Player Root-Cause Diagnostic, Repair & Upgrade Prompt

Package: `com.sajanrana.mrplayer` — Kotlin/Compose, Media3/ExoPlayer 1.5.1, Hilt, Room v3.
Scope: the full video playback path from tapping a media item to smooth rendered frames + synchronized audio, plus the next-level player improvements.

Non-negotiables (unchanged from product decisions):
- 100% offline; zero runtime network calls in the player path.
- Room migrations `Migration(1,2)`, `Migration(2,3)` and schemas 1/2/3 stay untouched.
- `/Android` exclusion rules stay intact; FFmpeg / E-AC-3 / AC-3 audio fallback stays intact.
- Do NOT re-add: subtitle sync offset, external subtitle picker / auto-detect, subtitle appearance quick controls in the player, auto-play-next toggle.
- Subtitle appearance params (size/color/background/outline) that already exist in Settings remain.

---

## 0. How to use this prompt

Treat every numbered mission as a work order. For each mission:

1. **Diagnose** the current code against the "Current-state audit" tables below (symptom → evidence → likely root cause).
2. **Repair** the root cause with the minimal, architecture-aligned change; no feature invention outside the mission.
3. **Upgrade** only what the mission explicitly requires.
4. Every repair must end in a wiring check (file → responsibility → hook → verification) and an edge-case entry (edge case → trigger → expected behavior).
5. Never claim "final", "perfect", "zero bugs", or "lag-free".

---

## 0.0 Current-state audit (grounded in the repository)

| Area | Current implementation | Status |
|---|---|---|
| Entry to player | `PlayerLauncher.play(context, uris, titles, ids, paths, startIndex)`; entries from Folders, inside-Folder Files, Search, Favorites, Recent/Continue Watching, Music, Playlists, Study, Mini-Player expand | ✅ wired (external "Open with" missing — see §1.6) |
| Session | `PlayerActivity` builds a `MediaController` to `PlaybackService` (`MediaSessionService`); only the service owns the ExoPlayer | ✅ |
| Decoder stack | ExoPlayer + FFmpeg audio renderer (E-AC-3/AC-3/DTS/TrueHD/FLAC/xHE-AAC) first in AUTO/SW strategy, platform renderers otherwise, MediaCodec decoder fallback toggle | ⚠️ partial (see §1.4) |
| Video surface | PlayerView via AndroidView (SurfaceView-backed), factory sets `useController = false`, resize modes from zoom mode | ⚠️ partial (see §1.3) |
| Seeking | GlowSeekBar, realtime drag scrub, live-seek throttle, 33 ms position ticker while playing | ✅ wired (see §4 for precision gaps) |
| Position state | `playing`, `positionMs`, `durationMs`, `sleepTimer`, A-B points, speed | ⚠️ partial (see §2) |
| Orientation | Auto-by-video (`onVideoSizeChanged` → `requestedOrientation`), manual cycle via ⋮ (AUTO_VIDEO → PORTRAIT → LANDSCAPE → SENSOR), persisted via new `playerOrientationMode` setting | ⚠️ not fully persisted / restore rules (see §3) |
| PlayerActivity lifecycle | Now has `onStart` (keep-awake when "Keep awake" on or video playing) and `onStop` (pause when `backgroundPlay` off) | ✅ fixed this round |
| Equalizer / volume boost | `EqualizerController` now attaches with the real audio session id (service generates it via `generateAudioSessionId()` and applies via `player.setAudioSessionId`) | ✅ fixed this round |
| Gestures | Drag: horizontal scrub, left brightness, right volume; double-tap, pinch-zoom/pan, HUD auto-hide, touch lock | ❌ missing (see §4) |
| Sleep timer | Only 15 min + "stops at end"; durations/cancel spec (§5) | ❌ partial |
| Speed | chips + ±0.1 steps | ⚠️ range not 0.25–4.0 per spec (§5) |
| A-B loop | Set A / Set B / toggle / clear + ticker enforcement | ✅ |
| Frame snapshot | Save frame writes to MediaStore | ✅ basic |
| PiP | Auto-enter on `onUserLeaveHint`; explicit trigger missing | ❌ partial |
| Error UX | Listener shows a message; auto-skip up to 3 items | ❌ partial (see §1.5) |
| Aspect modes | zoom mode cycles FIT / FILL / ZOOM (3 modes; Stretch not available in Media3's AspectRatioFrameLayout) | ⚠️ partial (see §5) |
| Continue watching | Progress saved every 5 s / pause / destroy; resume on open | ✅ wired |

---

## 1. PRIMARY MISSION — WHY VIDEO IS NOT PLAYING OR NOT SHOWING

### 1.0 Systematic diagnosis method

For every "video not playing / not visible" report, run the chain below in order and record the first failing link:

```
Tap → Launcher payload → Activity/controller attach → queue set → prepare → surface mount
    → decoder init → frame render → audio attach → state transitions
```

Record for each link: (a) input, (b) observable evidence, (c) root-cause class (payload / URI / lifecycle / surface / codec / permission / state).

Root-cause classes, in priority order:
1. **Payload corruption** — null/empty URI, misaligned uris/titles/ids/paths arrays, wrong startIndex.
2. **URI/path access failure** — permission missing, moved/renamed file, zero-byte file, SAF URI unresolvable.
3. **Controller/lifecycle mis-wiring** — controller released or overwritten by another instance, screen transition detaches the surface before first frame.
4. **Surface mis-mount** — AndroidView factory not run, view not attached, surface size zero, view detached on configuration change.
5. **Decoder/container failure** — unsupported container/codec, hardware decoder crash, no fallback attempt.
6. **State machine deadlock** — stuck in buffering/preparing, position stuck at 0, duration 0.

### 1.1 Tap-to-launch path audit

Entry points (each must pass the same payload contract):

| Entry | Code path | Required payload |
|---|---|---|
| Folders → item tap | FoldersScreen → PlayerLauncher.play | uris[0], titles[0], ids[0], paths[0], startIndex 0, single-item queue |
| Inside-Folder Files → item tap / grid card | FolderDetailScreen → MediaCard onClick | same, with folder-relative path resolved to absolute |
| Search results | SearchScreen results → PlayerLauncher.play | same, item at correct index |
| Favorites | Favorites strip → MediaCard | same |
| Recent/Continue Watching | ContinueWatching strip → MediaCard | same; must use saved `lastPositionMs` for resume |
| Music tab rows | MusicScreen → PlayerLauncher.play | audio items (track type disabled for video) |
| Playlists | PlaylistsScreen → PlayerLauncher.play | ordered playlist items with index |
| Study shelf | StudyScreen → hidden items | same |
| Mini-Player expand | MiniPlayer → PlayerActivity intent | attach to running session (no new queue) |
| External content URI / SAF document | missing VIEW intent-filter | see §1.6 |

Payload verification rules (each must be asserted):
- uris/titles/ids/paths arrays have equal length; startIndex within [0, count).
- Each URI is non-null, non-empty, and `content://` or `file://` scheme.
- Display name resolved via ContentResolver/OpenableColumns; fallback to path basename.
- For files identified by library id, the repository row must exist (merge-preserve on rescan).
- Zero-byte / unreadable files: detected before prepare; show error state, not a black surface.

Specific checks to implement/verify:
- Wrong index: opening from a list passes the tapped index, not 0.
- Stale state: opening a new item resets position/duration/live-seek flags; no leftover scrub drag state.
- Local variable indirection: PlayerActivity reads `PlayerLauncher.readData(intent)` exactly once in `onCreate`; no double `setMediaItems`.

### 1.2 URI, path & storage access matrix

Sources and required handling:

| Source | Handling |
|---|---|
| MediaStore `content://` URI | No permission needed for read (MediaStore grants); resolve display name via `ContentResolver.query(OpenableColumns.DISPLAY_NAME)`. |
| SAF tree/document URI | Request `READ_MEDIA_VIDEO`/`READ_MEDIA_AUDIO` if needed (manifest permission audit); resolve display name via `ContentResolver.query`. |
| Direct `file://` path | No permission; path used directly; moved/renamed file → repository lookup by path must fail gracefully (show "file not found", offer rescan). |
| File moved/renamed | PlayerLauncher passes path; PlayerActivity resolves item by id first (repository), falls back to URI; if neither, error state "File not found". |
| Zero-byte file | Detect size 0 before prepare; error state "Empty file". |
| Special characters/spaces in names | URIs are used as opaque strings; never parse paths from display names; sort/ordering must use path/id, not title. |

Checks:
- Missing permission → error state with "Open app settings" action, not a crash.
- `Uri.parse` null result → payload error state.
- `content://` with no readable stream → prepare fails; error mapping applies.

### 1.3 Player controller & lifecycle wiring

Rules:
- Only the service owns the ExoPlayer/MediaController. UI (PlayerScreen/PlayerActivity) only binds a `MediaController` to the service session; it never creates a second player.
- Controller creation order in PlayerActivity: build controller → bind session token → if queue non-empty: `setMediaItems(items, startIndex, 0)` → apply resume (`lastPositionMs` when `resumePlayback` on, skip if within 5 s of end) → `prepare()` → `play()`.
- If queue empty: attach to the running session (Mini-Player expand path) and mirror `currentMediaItem` metadata; no `setMediaItems`.
- On every navigation away from the player screen (back), the controller is released only in `onDestroy`; no premature release on config change (manifest `configChanges=orientation|screenSize|screenLayout|keyboardHidden|uiMode|density|smallestScreenSize`).
- `onStop` behavior: if `backgroundPlay` is off, pause the controller (implemented); if on, keep playing via service. `onDestroy`: persist progress, release controller. `onTaskRemoved`: service pauses unless `backgroundPlay`.
- Regression checks: rotate during playback → no player recreation, position preserved; open two videos in sequence → previous controller released, no orphan audio; open video from mini-player → same session, no restart.

### 1.4 Video surface & frame rendering

Rules:
- PlayerView (SurfaceView-backed AndroidView in PlayerScreen) must be created by the factory, given the controller, and attached before `prepare()` is called. The view must be mounted in the composition tree with MATCH_PARENT/MATCH_PARENT layout params.
- On configuration change / PiP exit / multi-window re-attach: the surface is detached and re-attached; the player is nudged (`setVideoSurfaceView(null)` then reattach, or equivalent) and playback position is preserved. Never hold a stale controller reference across recomposition.
- Black-screen deadlock detection: if `onRenderedFirstFrame` / first frame does not arrive within 2 s of READY, show "Surface not rendering" banner with Retry / Reattach actions.
- Audio-only mode must not attach a video surface.
- Zero-size surface (width/height 0) → error state "Video surface has zero size".
- Frame stall during scrub/drag must not detach the surface; drag gestures must not remove the view.

Checks: portrait video, landscape video, 4K, short clip (<1 s), corrupt file (surface exists but no frames), rotation mid-playback.

### 1.5 Codec, container & fallback handling

Container/codec support matrix (read from MediaItem/Track; no hard failure when a track is unsupported):
- Containers: MP4, MKV, WEBM, MOV, AVI, TS, M4V, 3GP.
- Video codecs: H.264/AVC, HEVC/H.265, AV1, VP9, MPEG-4.
- Audio codecs: AAC, AC-3, E-AC-3, DTS, TrueHD, FLAC, xHE-AAC.
- HDR/color profiles: pass-through; UI shows capability info (see §5).

Fallback policy (driven by decoder mode from settings / Decoder Manager quick mode):
- AUTO: FFmpeg audio first (E-AC-3/AC-3/DTS/TrueHD/FLAC/xHE-AAC), then platform decoders; MediaCodec decoder fallback enabled (service sets fallback when mode != HW).
- HW: platform decoders only; fallback disabled.
- SW: FFmpeg audio + FFmpeg video first; fallback enabled.
- Registry is a catalog/preference layer; disabling all profiles for a codec family must NOT hard-fail playback (service strategy remains authoritative).

Error mapping (Media3 PlaybackException codes) — each maps to: human-readable hint, action buttons:
| Code | Hint | Actions |
|---|---|---|
| IO file not found | File moved/deleted | Rescan library, Open with |
| IO no permission | Storage permission missing | Open app settings |
| Decoding format unsupported | Codec not supported by device | Switch decoder mode, Audio only |
| Decoding failed | Decoder crashed on this file | Retry with SW/FFmpeg, Audio only |
| Parsing container malformed | Corrupted container | Open with, skip to next |
| IO network connection failed | Unreachable URI (offline app) | Check file |

Error state requirements:
- Expose `state` (idle / preparing / playing / paused / ended / error), `errorCode`, `errorHint`, `canRetry`.
- Error sheet must offer: Retry, Skip to next, Play Audio Only, Open With, Details.
- Auto-skip on repeated consecutive errors is limited (existing behavior: skip up to 3 consecutive) but must stop; after 3, show error sheet instead of silent skip.

### 1.6 External "Open With" (known gap)

Current: PlayerActivity is not exported and has no VIEW intent-filter.
Required:
- Add intent-filter for `ACTION_VIEW` with schemes `content|file` and mimeTypes `video/*`, `audio/*`; activity exported=true (dedicated external entry or the same activity with the payload contract: single uri extra).
- Resolve display name via ContentResolver; request read permission for the passed URI if needed.
- Queue = the single external item; on error fall back to "Open with…" / "Play Audio Only".

### 1.7 Wiring checklist for mission 1

| File | Responsibility | Hook to verify | Evidence |
|---|---|---|---|
| `ui/player/PlayerLauncher.kt` | Intent contract parsing (uris, titles, ids, paths, startIndex) | launch from each entry, print payload | payload arrays aligned, index valid |
| `ui/player/PlayerActivity.kt` | Controller bind, queue set, resume, progress save, lifecycle, external entry | each entry + rotate + mini-player expand | no null URI, no wrong index |
| `ui/player/PlayerScreen.kt` | Surface mount (PlayerView factory), resize modes, scrub, gestures | video renders on real file | frames visible |
| `playback/PlaybackService.kt` | ExoPlayer, renderer factory (FFmpeg/MediaCodec per mode), decoder fallback | playback of MP4/HEVC/AAC, corrupt file | frames + audio or mapped error |
| `playback/EqualizerController.kt` | audio session id attach | EQ/bass/boost affect the playing stream | no silent no-op |
| `playback/DecoderRegistry1000.kt` | 1000 profiles + quick mode → decoder strategy | quick mode HARDWARE/SW maps correctly | correct renderer path |

---

## 2. AUDIO FOCUS, PLAYBACK STATE & TRANSPORT SYNCHRONIZATION

### 2.0 Single source of truth

One immutable playback state (exposed via the controller listener + Compose state) with fields:
`state`, `isPlaying`, `isBuffering`, `positionMs`, `durationMs`, `bufferedPositionMs`, `playbackSpeed`, `errorCode`, `errorHint`, `canRetry`, `audioOnly`.

Rules:
- `positionMs` updates come ONLY from the position ticker (33 ms while playing, 250 ms idle) and from explicit seek commits; never from a slider drag while scrubbing.
- `durationMs` from `onDurationChange` / prepared duration; must be > 0 for a playable item; 0 duration → error state.
- `isBuffering` = true while `Player.STATE_BUFFERING` or while `isPreparing`.
- `playbackSpeed` from speed selector; all time displays (remaining, sleep timer offset) use `positionMs / speed`.
- Every control (Play/Pause, Next, Previous, Rewind/Forward, Seek bar, A-B, sleep timer) reads this state; no local duplicate position variables without a single-writer rule.

### 2.1 Audio focus handling

Required:
- The service (or controller) requests audio focus (Media3 `setAudioAttributes` usage USAGE_MEDIA; audio focus via `AudioAttributes`/`OnAudioFocusChangedListener`) before play and abandons focus on pause/stop/destroy.
- Transient focus loss: pause ducking behavior — do not crash; keep position; resume on focus regain if the item was playing.
- Gain: when another app requests focus with `FOREGROUND_CAPABILITY_LOSS`/`TRANSIENT_LOSS`, the app should duck (reduce volume) rather than pause; on abandon, restore.
- Music/audio collision rule: opening a video replaces the current session queue (`setMediaItems`) — no second audio sink; mini-player reflects the same session.
- `setHandleAudioBecomingNoisy(true)` already present (keep).

### 2.2 State machine (required transition table)

```
IDLE --setMediaItems--> PREPARING --ready--> READY --play--> PLAYING
PREPARING --error--> ERROR ; ERROR --retry--> PREPARING
READY --pause--> PAUSED ; PLAYING --pause--> PAUSED ; PAUSED --play--> PLAYING
PLAYING --ended--> ENDED ; ENDED --play (if repeat/loop)--> PLAYING else --> next/prev
PAUSED --seekTo(target)--> PREPARING (if needed) or READY --play--> PLAYING
```

Invariants:
- `isPlaying == (state == PLAYING)`.
- `positionMs <= durationMs` (clamp on read).
- While scrubbing, ticker must not overwrite the displayed scrub target (isScrubbing flag).
- Sleep timer counts real elapsed media time (`positionMs / speed`), not wall clock only.

### 2.3 Transport synchronization rules

- Play/Pause toggle: `controller.play()/pause()`; state changes via `onIsPlayingChanged`; UI reflects engine, never the reverse.
- Previous: at position < 3 s → previous item (wrap per repeat mode); else restart current.
- Next: wrap per repeat mode; at queue end with repeat off → disabled.
- Rewind/Forward: `seekTo(position ∓ stepSeconds)` with configurable step (default 10 s); clamped [0, duration].
- Seek commit: on release, commit `seekTo(target)`; ignore position updates until seek completion/`onPositionDiscontinuity` so no snap-back.
- Duration/position mismatch after seek: after seek, position = target; duration unchanged.
- A-B loop: when active, position wraps A→B→A at boundaries; tick must not fight the wrap.

### 2.4 Wiring checklist

| File | Responsibility | Hook | Evidence |
|---|---|---|---|
| `playback/PlaybackService.kt` | ExoPlayer, focus, state, tick, A-B enforcement, seek commit | `onIsPlayingChanged`, `onPlaybackStateChanged`, `onPositionDiscontinuity`, `onSeek` | state machine transitions correct |
| `ui/player/PlayerScreen.kt` | Consume state; controls reflect it; ticker | listener updates | no desync |
| `ui/player/PlayerActivity.kt` | persist progress on pause/destroy; resume | saveProgress paths | position survives |

---

## 3. AUTOMATIC VIDEO-AWARE ORIENTATION & VIEWPORT ACCURACY

### 3.0 Dimension & rotation computation

From the prepared video (VideoSize + rotation metadata):
1. effective width/height: if `unappliedRotationDegrees % 180 == 90` → swap.
2. `effectiveLandscape = effectiveWidth > effectiveHeight`; equal → portrait (portrait wins per spec: "height >= width → portrait").
3. Natural orientation for display: landscape video → landscape; portrait video → portrait; unknown size → keep current.

### 3.1 Orientation modes (all persisted via `playerOrientationMode`)

| Mode | Behavior | Persistence |
|---|---|---|
| AUTO_VIDEO (default) | landscape → `SCREEN_ORIENTATION_LANDSCAPE`; portrait → `SCREEN_ORIENTATION_PORTRAIT`; unknown → keep current | yes |
| LOCK_LANDSCAPE | `SCREEN_ORIENTATION_LANDSCAPE` | yes |
| LOCK_PORTRAIT | `SCREEN_ORIENTATION_PORTRAIT` | yes |
| SENSOR | `SCREEN_ORIENTATION_SENSOR` | yes |

Rules:
- Apply on `onVideoSizeChanged` and on mode change; manual override wins until the activity finishes.
- Manual cycle (⋮ menu): AUTO_VIDEO → PORTRAIT → LANDSCAPE → SENSOR → AUTO_VIDEO.
- Viewport accuracy: the video surface must size to the requested orientation; landscape video in landscape mode must not show side bars; portrait video in portrait mode must fill height; no sideways stretch/crop beyond the resize mode (Fit/Fill/Zoom) semantics.
- On exit (activity destroy), the requested orientation must not leak to the rest of the app (MainActivity is not locked). Verify after back navigation the library screens return to their normal orientation.

### 3.2 Wiring checklist

| File | Responsibility | Hook | Evidence |
|---|---|---|---|
| `ui/player/PlayerScreen.kt` | applyOrientation(width,height), onVideoSizeChanged listener, mode menu | video size change, mode cycle | landscape/portrait correct, persists |

---

## 4. ULTRA-SMOOTH REAL-TIME SCRUBBING & GESTURE PRECISION

### 4.0 State separation (required)

```
playbackPositionMs   <- ticker (33 ms while playing, 250 ms idle); never written while isScrubbing
isScrubbing          <- true on first DOWN on slider, false on release
scrubPreviewMs       <- finger position -> ms, 1:1 (valueAt(x) = x / width * duration)
pendingSeekTarget    <- set on release; position updates before seek completion are ignored
```

Rules:
1. While `isScrubbing`, the ticker must not overwrite the slider value.
2. Preview must be 1:1 with the finger (no clamping to the stale playback position).
3. During scrub: show live elapsed, remaining, and delta pill (`+00:24` / `-00:15`).
4. Live-seek mode (toggle): actual seekTo throttled to ≥ 350 ms; off → seek only on release.
5. On release: commit `seekTo(target)`, set `pendingSeekTarget`, ignore positions until seek completion / `onPositionDiscontinuity`, then resume tracking (no snap-back).
6. Brightness/volume overlays: same principle (drag adjusts live value; no ticker overwrite rule conflicts).

### 4.1 Gesture system

Zones (priority: slider > HUD > gestures): left 33%, center 34%, right 33%. Conflict rules:
- Never consume system gesture (back) events; use `awaitEachGesture` single analyzer that classifies after slop; slider drag must cancel video gestures.
- detectTapGestures and detectDragGestures must not run in the same pointerInput without a shared dispatcher.

Required gestures (each must be wired; missing ones are the defect):
| Gesture | Zone | Action | Configurable |
|---|---|---|---|
| Drag horizontal | video | scrub with live preview pill | sensitivity |
| Drag vertical | left | brightness 0–100%, live badge | — |
| Drag vertical | right | volume 0–100% / boost limit, mute at 0 | — |
| Double-tap left | left | seek −step | step ∈ {5,10,15,30,60} s (default 10) |
| Double-tap right | right | seek +step | same |
| Double-tap center | center | play/pause toggle | — |
| Pinch | video | zoom 1.0x–4.0x | — |
| Pan | video (when zoomed) | move zoomed frame | — |
| One-tap | anywhere | toggle HUD visibility | — |
| Long-press | anywhere | optional speed boost (2x while held) | optional |
| Tap HUD lock chip | — | unlock touch lock | — |

HUD behavior: auto-hide after 3 s without interaction while playing; stays visible while paused / menu open / scrubbing; tap on video toggles HUD; touch lock hides controls and shows a lock chip (2 taps unlock).

### 4.2 Wiring checklist

| File | Responsibility | Hook | Evidence |
|---|---|---|---|
| `ui/player/PlayerScreen.kt` | slider drag state, scrub preview, ticker gating, gestures | pointerInput, Player.Listener position events | no snap-back, 1:1 preview |

---

## 5. NEXT-LEVEL VIDEO PLAYER IMPRONEMENTS (RELIABLE, FAST & POLISHED)

### 5.1 Fast startup & pre-warmed readiness
- Pre-bind controller/session before first frame: PlayerActivity binds the MediaController early; PlayerScreen mounts PlayerView before `prepare()`; video surface attach before first frame.
- Opening from mini-player must be instant (attach to existing session).
- Keep-wake / keep-screen-on only when user enabled or video playing (implemented in PlayerActivity `onStart`).

### 5.2 Queue navigation & resume
- Next/Previous wrap per repeat mode; queue = exact visible ordered list (folder/playlist/list).
- Continue Watching progress saved every 5 s while playing, on pause, on destroy (detached scope); resume prompt on open when `resumePlayback` on; skip if within 5 s of end.
- "Continue Watching" must use saved `lastPositionMs`; opening a single item from that strip passes the single item.
- Audio-overlap rule: opening a song/video replaces the current session queue; mini-player reflects the same session.

### 5.3 Essential pro playback tools (each must be wired; missing = defect)
| Tool | Required behavior |
|---|---|
| Playback speed | selector 0.25x–4.0x, instant reset to 1.0x; time displays use speed-adjusted position |
| Aspect/crop modes | Fit, Fill/Zoom, Stretch (Media3 currently offers Fit/Fill/Zoom — Stretch unavailable in `AspectRatioFrameLayout`; either use a custom view transform or document the gap; do not claim Stretch) |
| A-B loop | Set A, Set B, Toggle Loop, Clear A-B (exists; keep wired) |
| Subtitle (.srt/.vtt) | loader/track picker per product decision — excluded; only existing subtitle appearance params remain |
| Sleep timer | durations 10m, 15m, 30m, 45m, 60m, End of Video, Custom minutes, Cancel; counts media-time; ends playback |
| Frame snapshot | save current frame to MediaStore + confirmation (exists; keep) |
| PiP | explicit trigger via menu + `enterPictureInPictureMode` with aspect from video size (clamped 0.42–2.38); auto-enter on `onUserLeaveHint` while playing; hide overlay in PiP; restore on exit |
| Technical media/codec info sheet | file path, size, resolution, frame rate, container, video/audio codec, active decoder id (registry profile id / quick mode) |

### 5.4 Strict zero-dead-handler rule
Every row of every menu (3-dot ⋮), every control, every gesture, every slider, every error recovery action must have an observable effect. Gating by `hiddenFeatures` (Feature Placement, slot THREE_DOT_MENU etc.) is allowed; the gated item must still be implemented and reachable via Settings → Feature placement.

### 5.5 Edge cases registry (each must have a test or manual check)

| # | Trigger | Expected |
|---|---|---|
| E1 | Tap video in each entry | payload correct, player opens |
| E2 | Landscape video | Auto orientation → landscape, no side bars |
| E3 | Portrait video | Auto orientation → portrait, fills height |
| E4 | Video with rotation 90/270 | effective dims swap, orientation correct |
| E5 | Corrupt file | error state with Retry / Skip / Audio only / Open with |
| E6 | Zero-byte file | "Empty file" error state |
| E7 | Missing permission | "Storage permission missing" + settings action |
| E8 | Moved/renamed file | "File not found" or repository lookup fallback |
| E9 | Drag slider fast then release outside bar | single seek commit, no snap-back |
| E10 | Seek during buffering | target applied after ready; no stale position jump |
| E11 | Rotate mid-playback | no black frame, position preserved |
| E12 | PiP enter/exit | video continues, controls restore |
| E13 | Background (home) with backgroundPlay off | pause on onStop; position saved |
| E14 | backgroundPlay on | keeps playing via service |
| E15 | Audio focus loss (transient) | duck, no crash; restore on regain |
| E16 | Sleep timer expiry mid-video | playback stops at that media position |
| E17 | A-B loop wrap | position wraps A→B→A without jump |
| E18 | Next at queue end (repeat off) | disabled |
| E19 | Special characters/spaces in path | plays fine (URI opaque) |
| E20 | Video shorter than 3 s, Previous pressed | restarts current (position < 3 s rule) |

### 5.6 Wiring checklist

| Area | File | Responsibility | Verification |
|---|---|---|---|
| Payload | `ui/player/PlayerLauncher.kt` | intent parsing | all entries |
| Controller | `ui/player/PlayerActivity.kt` | bind, setMediaItems, resume, lifecycle | E1–E3, E11, E13, E14 |
| Surface | `ui/player/PlayerScreen.kt` (PlayerView factory) | mount, attach, resize modes | frames visible for all containers |
| Decoder | `playback/PlaybackService.kt`, `playback/DecoderRegistry1000.kt`, `playback/EqualizerController.kt` | renderers, fallback, session id | codec matrix E5/E6, EQ no-op fixed |
| Scrub/gestures | `ui/player/PlayerScreen.kt` | slider state, gestures | E9, 4.1 gestures |
| Orientation | `ui/player/PlayerScreen.kt` | mode + applyOrientation | E2, E3, E4 |
| Transport/state | `playback/PlaybackService.kt`, PlayerScreen | state machine, focus | §2 invariants |
| Resume | `data/repository/*`, `MainViewModel`, PlayerActivity | progress persistence | E1 resume, E16 |

---

## 6. Honest partials (do not paper over)

- Aspect ratio: only Fit / Fill / Zoom available in Media3 `AspectRatioFrameLayout`; Stretch is not implementable without a custom view — document as partial.
- Real HDR tone-mapping passthrough depends on device; current implementation is software presets + capability readout.
- Double-tap / pinch / pan / HUD auto-hide / touch lock gestures are not implemented (mission 4 lists them as required).
- External "Open With" intent-filter still missing (mission 1.6).
- Sleep timer only 15 min + end-of-media (mission 5.3 requires more durations).
- Error sheet actions (Retry / Skip / Audio only / Open with) not yet fully wired.
