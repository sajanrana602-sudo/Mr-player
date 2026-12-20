package com.sajanrana.mrplayer.playback

import android.app.PendingIntent
import android.media.AudioManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import androidx.media3.common.AudioAttributes
import androidx.media3.common.Player
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.decoder.ffmpeg.ExperimentalFfmpegVideoRenderer
import androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.SonicAudioProcessor
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.video.VideoRendererEventListener
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.sajanrana.mrplayer.data.repository.SettingsRepository
import com.sajanrana.mrplayer.ui.player.PlayerActivity
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject

var lastAudioSessionId: Int = -1

/**
 * Playback service with a real decoder strategy driven by Settings → Decoder mode:
 *  - AUTO: FFmpeg audio renderer first (E-AC-3/AC-3/DTS/TrueHD/FLAC/xHE-AAC…),
 *    platform decoders after it, MediaCodec decoder fallback enabled.
 *  - HW: platform decoders only, decoder fallback disabled (hardware forcing).
 *  - SW: FFmpeg audio + experimental FFmpeg video renderer first, fallback enabled.
 * Audio delay is applied through [DelayAudioProcessor] in the audio pipeline.
 */
object VisualCommands {
    val SET_MATRIX = SessionCommand("com.sajanrana.mrplayer.SET_VISUAL_MATRIX", android.os.Bundle.EMPTY)

    /**
     * Safe renderer-side mapping of the visual sliders. Values are clamped so a
     * preset can never produce a black frame: lightness +/-20, saturation +/-30,
     * RGB scale 0.75..1.25.
     */
    fun buildEffects(brightness: Float, contrast: Float, saturation: Float): List<androidx.media3.common.Effect> {
        val b = brightness.coerceIn(-0.5f, 0.5f)
        val c = contrast.coerceIn(-0.5f, 0.5f)
        val s = saturation.coerceIn(-0.5f, 0.5f)
        if (b == 0f && c == 0f && s == 0f) return emptyList()
        val scale = (1f + c * 0.5f).coerceIn(0.75f, 1.25f)
        return listOf(
            HslAdjustment.Builder()
                .adjustLightness((b * 40f).coerceIn(-20f, 20f))
                .adjustSaturation((s * 60f).coerceIn(-30f, 30f))
                .build(),
            RgbAdjustment.Builder()
                .setRedScale(scale).setGreenScale(scale).setBlueScale(scale)
                .build()
        )
    }
}

@AndroidEntryPoint
@UnstableApi
class PlaybackService : MediaSessionService() {

    @Inject lateinit var settingsRepository: SettingsRepository

    private var player: ExoPlayer? = null
    private var session: MediaSession? = null

    private inner class MrRenderersFactory(context: Context, private val decoderMode: String) :
        DefaultRenderersFactory(context) {

        // NOTE: no custom AudioProcessor is passed to FfmpegAudioRenderer.
        // The default Media3 audio sink already contains SonicAudioProcessor.
        // Passing them again double-processes PCM (and our Delay processor
        // threw IllegalStateException: ERROR 1003 → black + silent playback).

        override fun buildAudioRenderers(
            context: Context,
            extensionRendererMode: Int,
            mediaCodecSelector: MediaCodecSelector,
            enableFloatOutput: Boolean,
            audioSink: AudioSink,
            eventHandler: Handler,
            eventListener: AudioRendererEventListener,
            out: ArrayList<Renderer>
        ) {
            if (decoderMode != "HW") {
                runCatching {
                    out.add(
                        FfmpegAudioRenderer(
                            eventHandler, eventListener
                        )
                    )
                }
            }
            super.buildAudioRenderers(
                context, extensionRendererMode, mediaCodecSelector,
                enableFloatOutput, audioSink, eventHandler, eventListener, out
            )
        }

        override fun buildVideoRenderers(
            context: Context,
            extensionRendererMode: Int,
            mediaCodecSelector: MediaCodecSelector,
            allowedVideoMixedMimeTypeAdaptiveness: Boolean,
            eventHandler: Handler,
            eventListener: VideoRendererEventListener,
            maxVideoCodecReconfigurationDelayUs: Long,
            out: ArrayList<Renderer>
        ) {
            if (decoderMode == "SW") {
                runCatching {
                    val renderer = ExperimentalFfmpegVideoRenderer(
                        maxVideoCodecReconfigurationDelayUs,
                        eventHandler,
                        eventListener,
                        extensionRendererMode
                    )
                    out.add(0, renderer)
                }
            }
            super.buildVideoRenderers(
                context, extensionRendererMode, mediaCodecSelector,
                allowedVideoMixedMimeTypeAdaptiveness, eventHandler, eventListener,
                maxVideoCodecReconfigurationDelayUs, out
            )
        }
    }

    override fun onCreate() {
        super.onCreate()
        PlaybackDiagnostics.clear()
        val savedMode = runCatching { settingsRepository.current.decoderMode }
            .getOrDefault("AUTO")
        val quickMode = runCatching { settingsRepository.current.decoderQuickMode }.getOrNull()
        // The Decoder Manager quick mode drives the real renderer strategy.
        val decoderMode = DecoderQuickModes.toDecoderMode(quickMode, savedMode)
            .uppercase(Locale.US)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        // Prefer the device language's audio track / captions automatically.
        val language = Locale.getDefault().language
        val trackSelector = DefaultTrackSelector(this).apply {
            setParameters(
                buildUponParameters()
                    .setPreferredAudioLanguage(language)
                    .setPreferredTextLanguage(language)
            )
        }

        val factory = MrRenderersFactory(this, decoderMode)
            .setEnableDecoderFallback(decoderMode != "HW")

        // AUTO/HW/SW all use the renderer factory, but the DEFAULT audio sink.
        // AUTO: FFmpeg audio renderer first (E-AC-3/DDP/DTS/TrueHD decode to PCM,
        // which is what makes speaker output work on devices whose platform
        // codec only passes multichannel audio through). HW: no FFmpeg.
        // SW: additionally FFmpeg video first. Any factory failure falls back
        // to a plain builder so a player always exists.
        player = try {
            ExoPlayer.Builder(this)
                .setMediaSourceFactory(DefaultMediaSourceFactory(this))
                .setRenderersFactory(factory)
                .setTrackSelector(trackSelector)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .build()
        } catch (t: Throwable) {
            PlaybackDiagnostics.add("SERVICE", "factory player failed: ${t.javaClass.simpleName}: ${t.message}")
            ExoPlayer.Builder(this)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .build()
        }
        PlaybackDiagnostics.add("SERVICE", "player created; mode=$decoderMode")
        val intent = Intent(this, PlayerActivity::class.java)
        val pi = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        session = MediaSession.Builder(this, player!!)
            .setSessionActivity(pi)
            .setCallback(object : MediaSession.Callback {
                override fun onCustomCommand(
                    session: MediaSession,
                    controllerInfo: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: android.os.Bundle
                ): ListenableFuture<SessionResult> {
                    if (customCommand == VisualCommands.SET_MATRIX) {
                        val b = args.getFloat("brightness", 0f)
                        val c = args.getFloat("contrast", 0f)
                        val sat = args.getFloat("saturation", 0f)
                        runCatching {
                            player?.setVideoEffects(VisualCommands.buildEffects(b, c, sat))
                            PlaybackDiagnostics.add("VISUAL", "effects b=$b c=$c s=$sat")
                        }.onFailure {
                            PlaybackDiagnostics.add("VISUAL", "effects failed: ${it.message}")
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()
        player?.addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
            override fun onAudioSessionIdChanged(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                audioSessionId: Int
            ) {
                lastAudioSessionId = audioSessionId
                PlaybackDiagnostics.add("AUDIO", "session=$audioSessionId")
            }
        })
        player?.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                PlaybackDiagnostics.add("STATE", "state=$state pos=${player?.currentPosition} dur=${player?.duration} windows=${player?.currentTimeline?.windowCount ?: -1}")
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                PlaybackDiagnostics.add("STATE", "isPlaying=$isPlaying playWhenReady=${player?.playWhenReady}")
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                PlaybackDiagnostics.add("ERROR", "${error.errorCode}: ${error.message}")
            }
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                PlaybackDiagnostics.add("VIDEO", "${videoSize.width}x${videoSize.height} rot=${videoSize.unappliedRotationDegrees}")
            }
        })
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val backgroundPlay = runCatching { settingsRepository.current.backgroundPlay }
            .getOrDefault(false)
        if (!backgroundPlay) {
            player?.pause()
            stopSelf()
        }
        // backgroundPlay on: keep playing in the background service.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        session?.run { player?.let { release(); it.release() } }
        session = null
        player = null
        super.onDestroy()
    }
}
