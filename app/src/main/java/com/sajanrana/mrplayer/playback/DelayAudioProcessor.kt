package com.sajanrana.mrplayer.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import java.util.ArrayDeque

/** Shared, process-wide audio delay (ms) controlled from the player UI. */
object AudioDelayState {
    @Volatile
    var delayMs: Long = 0L
}

/**
 * Delays PCM-16 audio by [AudioDelayState.delayMs] milliseconds by buffering
 * samples in the audio pipeline. Media3 exposes no public audio-delay API on
 * the player, so the delay is implemented as a pipeline [AudioProcessor]:
 * with delay 0 it is a transparent pass-through. Negative delays are treated
 * as 0 (samples already rendered cannot be advanced safely).
 */
class DelayAudioProcessor : BaseAudioProcessor() {

    private val pending = ArrayDeque<Byte>()
    private var sampleRate = 48_000
    private var channelCount = 2
    private var bytesPerSample = 2

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        pending.clear()
        sampleRate = inputAudioFormat.sampleRate
        channelCount = inputAudioFormat.channelCount
        bytesPerSample = when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_24BIT -> 3
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
            C.ENCODING_PCM_8BIT -> 1
            else -> 0
        }
        // ExoPlayer's audio sink normally runs in PCM_FLOAT. Supporting every
        // PCM width is essential: returning NOT_SET here makes the whole audio
        // sink configuration fail and the player never starts (black screen).
        return if (sampleRate > 0 && channelCount > 0 && bytesPerSample > 0) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val copy = inputBuffer.duplicate()
        while (copy.hasRemaining()) {
            pending.add(copy.get())
        }
        drain(final = false)
    }

    override fun onQueueEndOfStream() {
        drain(final = true)
    }

    override fun onFlush() {
        pending.clear()
    }

    override fun onReset() {
        pending.clear()
    }

    private fun drain(final: Boolean) {
        // BaseAudioProcessor.replaceOutputBuffer throws IllegalStateException
        // when called before onConfigure (processors get queued input during
        // flush sequences). Buffer-only until configured.
        if (!isActive) return
        val bytesPerSecond = sampleRate * channelCount * bytesPerSample
        val delayBytes = if (final || !isActive) 0 else {
            (AudioDelayState.delayMs.coerceAtLeast(0L) * bytesPerSecond / 1000L).toInt()
        }
        val available = (pending.size - delayBytes).coerceAtLeast(0)
        if (available == 0) return
        val output = replaceOutputBuffer(available)
        var i = 0
        while (i < available) {
            output.put(pending.pollFirst())
            i++
        }
    }
}
