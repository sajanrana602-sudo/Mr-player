package com.sajanrana.mrplayer.data.repository

/**
 * Offline-persisted placement/color override for a configurable feature.
 * Serialized as "featureId|slot|position|visible|colorArgb" in DataStore.
 */
data class FeaturePlacement(
    val featureId: String,
    val slot: String = "PLAYER_MENU",
    val position: Int = 0,
    val visible: Boolean = true,
    val colorArgb: Long? = null
) {
    fun serialize(): String = listOf(
        featureId, slot, position.toString(), if (visible) "1" else "0", colorArgb?.toString().orEmpty()
    ).joinToString("|")

    companion object {
        fun parse(raw: String): FeaturePlacement? {
            val parts = raw.split("|")
            if (parts.size < 4) return null
            return FeaturePlacement(
                featureId = parts[0],
                slot = parts[1],
                position = parts[2].toIntOrNull() ?: 0,
                visible = parts[3] == "1",
                colorArgb = parts.getOrNull(4)?.toLongOrNull()
            )
        }
    }
}

object FeatureSlots {
    val ALL = listOf("HOME", "FOLDERS", "MUSIC", "PLAYLISTS", "SETTINGS", "PLAYER", "THREE_DOT_MENU")
}

object FeatureCatalog {
    val ALL = listOf(
        "sleep_timer", "ab_loop", "speed_chips", "gesture_sensitivity", "volume_boost",
        "watch_history", "smart_filters", "batch_actions", "pin_folders",
        "audio_only", "playlist_shuffle", "backup_restore", "diagnostics",
        "frame_step", "visual_tuning", "zoom_pan", "decoder_switch", "audio_delay",
        "frame_capture", "share_info", "keep_awake", "recent_folders"
    )
}
