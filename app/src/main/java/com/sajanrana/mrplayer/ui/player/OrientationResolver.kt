package com.sajanrana.mrplayer.ui.player

/**
 * Pure decision logic for video-aware orientation.
 *
 * Uses the *effective* display dimensions after rotation metadata and pixel
 * aspect ratio are applied, and a small hysteresis band so nearly-square
 * videos do not cause repeated portrait/landscape flips.
 */
enum class EffectiveVideoOrientation { LANDSCAPE, PORTRAIT, AMBIGUOUS }

object OrientationResolver {

    /**
     * Returns null when the size is unknown/invalid, otherwise the effective
     * orientation. AMBIGUOUS means "keep the current orientation" (square or
     * near-square content inside the hysteresis band).
     */
    fun decide(
        width: Int,
        height: Int,
        unappliedRotationDegrees: Int = 0,
        pixelWidthHeightRatio: Float = 1f,
        hysteresis: Float = 1.06f
    ): EffectiveVideoOrientation? {
        if (width <= 0 || height <= 0) return null
        val normalized = ((unappliedRotationDegrees % 360) + 360) % 360
        val quarterTurn = normalized == 90 || normalized == 270
        val rawW = if (quarterTurn) height else width
        val rawH = if (quarterTurn) width else height
        val ratio = (rawW.toFloat() * pixelWidthHeightRatio.coerceAtLeast(0.01f)) / rawH.toFloat()
        val band = hysteresis.coerceIn(1f, 1.5f)
        return when {
            ratio > band -> EffectiveVideoOrientation.LANDSCAPE
            ratio < 1f / band -> EffectiveVideoOrientation.PORTRAIT
            else -> EffectiveVideoOrientation.AMBIGUOUS
        }
    }
}
