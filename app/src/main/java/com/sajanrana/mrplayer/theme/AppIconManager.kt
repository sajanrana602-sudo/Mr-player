package com.sajanrana.mrplayer.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Launcher-icon switching via activity-aliases. Exactly one alias is enabled
 * at a time (the others are disabled), so the launcher always shows a single
 * app icon — choosing an icon in Admin swaps which alias is enabled without
 * killing the running app.
 */
object AppIconManager {

    val ICONS: List<Pair<String, String>> = listOf(
        "default" to "Default",
        "neon" to "Neon",
        "glass" to "Glass"
    )

    private fun className(id: String): String = when (id) {
        "neon" -> ".icon.NeonIcon"
        "glass" -> ".icon.GlassIcon"
        else -> ".icon.DefaultIcon"
    }

    fun applyIcon(context: Context, id: String) {
        val pm = context.packageManager
        val target = if (id in ICONS.map { it.first }) id else "default"
        for ((iconId, _) in ICONS) {
            val component = ComponentName(context, className(iconId))
            pm.setComponentEnabledSetting(
                component,
                if (iconId == target) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                },
                PackageManager.DONT_KILL_APP
            )
        }
    }

    /** Self-heal on startup: enable exactly the persisted icon alias. */
    fun syncFromSetting(context: Context, id: String?) {
        runCatching { applyIcon(context, id ?: "default") }
    }
}
