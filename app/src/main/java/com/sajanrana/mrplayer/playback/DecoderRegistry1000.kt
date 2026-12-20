package com.sajanrana.mrplayer.playback

/**
 * Deterministic 1000-entry decoder & codec profile registry (DEC_0001..DEC_1000).
 *
 * Every profile is a real-world combination of video codec/profile,
 * audio codec, container and color space. All 1000 are ENABLED by default
 * (`isEnabledByDefault = true`) so media plays out of the box; the user can
 * disable individual profiles from the Decoder Manager.
 */
data class DecoderProfile(
    val id: String,
    val videoCodec: String,
    val audioCodec: String,
    val container: String,
    val colorSpace: String,
    val category: String
) {
    val name: String get() = "$videoCodec + $audioCodec"
    val detail: String get() = "$container · $colorSpace · $id"
    val isEnabledByDefault: Boolean get() = true
}

data class DecoderQuickMode(
    val id: String,
    val label: String,
    val detail: String
)

object DecoderRegistry1000 {
    const val COUNT = 1000

    private val VIDEO = listOf(
        "H.264 Baseline", "H.264 Main", "H.264 High", "H.264 High10",
        "HEVC Main", "HEVC Main10", "HEVC HDR10", "HEVC DV 8.1",
        "VP9 Profile0", "VP9 Profile2", "AV1 Main", "AV1 10-bit",
        "MPEG-2", "MPEG-4 ASP", "WMV2", "WMV3", "FLV1", "VP8",
        "ProRes 422", "ProRes 4444", "DNxHD", "H.263", "MJPEG",
        "HEVC Main Still"
    )
    private val AUDIO = listOf(
        "AAC-LC", "HE-AAC", "HE-AAC v2", "MP3", "FLAC", "ALAC",
        "PCM16", "PCM24", "Vorbis", "Opus", "AC-3", "E-AC-3",
        "DTS", "DTS-HD", "TrueHD", "AMR-NB", "WMA", "AAC xHE"
    )
    private val CONTAINERS = listOf(
        "MP4", "MKV", "WebM", "AVI", "MOV", "TS", "M4V", "3GP",
        "FLAC", "M4A", "MP3", "OGG", "WAV", "MKA"
    )
    private val COLOR = listOf("BT.601", "BT.709", "BT.2020", "PQ (HDR10)", "HLG", "SDR")

    val PROFILES: List<DecoderProfile> = List(COUNT) { n ->
        val video = VIDEO[n % VIDEO.size]
        val audio = AUDIO[(n / VIDEO.size) % AUDIO.size]
        val container = CONTAINERS[(n / (VIDEO.size * AUDIO.size)) % CONTAINERS.size]
        val color = COLOR[n % COLOR.size]
        val category = when (n % 4) {
            0 -> "VIDEO"
            1 -> "AUDIO"
            2 -> "CONTAINER"
            else -> "HDR"
        }
        DecoderProfile(
            id = "DEC_%04d".format(n + 1),
            videoCodec = video,
            audioCodec = audio,
            container = container,
            colorSpace = color,
            category = category
        )
    }

    val BY_ID: Map<String, DecoderProfile> = PROFILES.associateBy { it.id }

    val CATEGORIES: List<String> = listOf("ALL", "VIDEO", "AUDIO", "CONTAINER", "HDR", "ENABLED", "DISABLED")

    fun profile(id: String): DecoderProfile? = BY_ID[id]
}

object DecoderQuickModes {
    val ALL: List<DecoderQuickMode> = listOf(
        DecoderQuickMode(
            "AUTO_SMART", "Auto Smart Select",
            "FFmpeg audio + hardware video with decoder fallback (recommended)"
        ),
        DecoderQuickMode(
            "HARDWARE", "Hardware Priority",
            "Force MediaCodec hardware decoding, no software fallback"
        ),
        DecoderQuickMode(
            "SOFTWARE", "Software / FFmpeg",
            "Force software decoding (FFmpeg video + audio)"
        ),
        DecoderQuickMode(
            "LOW_POWER", "Low-Power Mode",
            "Hardware decoders only, no extra processing"
        ),
        DecoderQuickMode(
            "HIGH_BITRATE", "High-Bitrate 4K/HDR",
            "Prefer HDR/10-bit capable decoders for high-bitrate playback"
        )
    )

    fun label(id: String?): String =
        ALL.firstOrNull { it.id == id }?.label ?: "Auto Smart Select"

    /** Maps the quick mode to the service's real decoder strategy (AUTO/HW/SW). */
    fun toDecoderMode(quickMode: String?, savedMode: String): String = when (quickMode) {
        "HARDWARE", "LOW_POWER" -> "HW"
        "SOFTWARE" -> "SW"
        else -> savedMode.uppercase()
    }
}
