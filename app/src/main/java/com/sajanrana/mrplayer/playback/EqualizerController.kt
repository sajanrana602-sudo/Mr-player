package com.sajanrana.mrplayer.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer

class EqualizerController {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: android.media.audiofx.LoudnessEnhancer? = null
    private var attached = false

    val bandCount: Int
        get() = equalizer?.let { runCatching { it.getNumberOfBands() }.getOrDefault(5.toShort()).toInt() } ?: 5

    val bandLevelRange: ShortArray
        get() = equalizer?.let { runCatching { it.getBandLevelRange() }.getOrNull() ?: shortArrayOf(-15000, 15000) } ?: shortArrayOf(-15000, 15000)

    fun attach(audioSessionId: Int) {
        if (attached) return
        releaseEffects()
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
            bassBoost = BassBoost(0, audioSessionId).apply { enabled = true }
            virtualizer = Virtualizer(0, audioSessionId).apply { enabled = true }
            loudnessEnhancer = android.media.audiofx.LoudnessEnhancer(audioSessionId).apply {
                setTargetGain(0)
            }
            attached = true
        }
    }

    fun setBand(band: Short, level: Short) {
        runCatching { equalizer?.setBandLevel(band, level) }
    }

    fun bandLevel(band: Short): Short = runCatching { equalizer?.getBandLevel(band) }.getOrNull() ?: 0

    fun setPreset(preset: Short) {
        runCatching { equalizer?.usePreset(preset) }
    }

    /** Strength in the platform range 0..1000. */
    fun setBass(strength: Short) {
        runCatching { bassBoost?.setStrength(strength) }
    }

    fun setVirtualizer(strength: Short) {
        runCatching { virtualizer?.setStrength(strength) }
    }

    /**
     * Volume boost above 100% via [android.media.audiofx.LoudnessEnhancer]
     * (ExoPlayer's own volume is capped at 1.0). [percent] is 100 = unity.
     */
    fun setVolumeBoost(percent: Float) {
        val enhancer = loudnessEnhancer ?: return
        val gainMb = when {
            percent <= 100f -> 0
            else -> (2000.0 * kotlin.math.log10((percent / 100.0).toDouble())).toInt()
        }.coerceIn(0, 2400)
        runCatching { enhancer.setTargetGain(gainMb) }
    }

    fun release() {
        releaseEffects()
        attached = false
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }
}
