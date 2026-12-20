package com.sajanrana.mrplayer.theme

import org.json.JSONObject

/**
 * Per-theme extra settings (animation type, touch effect, background kind,
 * speeds, densities ...) stored as JSON so every theme can offer full
 * A-Z control of its own behavior.
 *
 * JSON layout: {"animation_showcase": {"particles": "FIREFLY", "speed": 1.0}}
 */
object ThemeExtras {

    fun defaults(themeId: String): Map<String, Any> = when (themeId) {
        "animation_showcase" -> mapOf(
            "particles" to "FIREFLY",
            "speed" to 1.0,
            "density" to 1.0,
            "folderAnim" to "PULSE",
            "background" to true
        )
        "touch_responsive" -> mapOf(
            "effect" to "RIPPLE",
            "force" to "ATTRACT",
            "speed" to 1.0,
            "density" to 1.0,
            "glow" to 1.0,
            "background" to true
        )
        "watery_glass" -> mapOf(
            "background" to "WATER",
            "waveSpeed" to 1.0,
            "gloss" to 1.0,
            "backgroundOn" to true
        )
        "ambiance_match" -> mapOf(
            "strength" to 1.5,
            "pulse" to true,
            "speed" to 1.0
        )
        else -> emptyMap()
    }

    fun parse(json: String): Map<String, Map<String, Any>> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(json)
            val themes = root.optJSONObject("themes") ?: return emptyMap()
            val result = mutableMapOf<String, Map<String, Any>>()
            themes.keys().forEach { themeId ->
                val obj = themes.optJSONObject(themeId) ?: return@forEach
                val map = mutableMapOf<String, Any>()
                obj.keys().forEach { key ->
                    when (val v = obj.get(key)) {
                        is Boolean -> map[key] = v
                        is Int, is Long -> map[key] = obj.getDouble(key)
                        is Double -> map[key] = v
                        is String -> map[key] = v
                    }
                }
                result[themeId] = map
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun serialize(all: Map<String, Map<String, Any>>): String {
        val root = JSONObject()
        val themes = JSONObject()
        all.forEach { (themeId, values) ->
            val obj = JSONObject()
            values.forEach { (k, v) -> obj.put(k, v) }
            themes.put(themeId, obj)
        }
        root.put("themes", themes)
        return root.toString()
    }

    /** Saved extras merged over the theme defaults. */
    fun forTheme(all: Map<String, Map<String, Any>>, themeId: String): Map<String, Any> =
        defaults(themeId) + (all[themeId] ?: emptyMap())

    fun string(extras: Map<String, Any>, key: String, default: String): String =
        extras[key] as? String ?: default

    fun double(extras: Map<String, Any>, key: String, default: Double): Double =
        when (val v = extras[key]) {
            is Double -> v
            is Int -> v.toDouble()
            is Long -> v.toDouble()
            is String -> v.toDoubleOrNull() ?: default
            else -> default
        }

    fun bool(extras: Map<String, Any>, key: String, default: Boolean): Boolean =
        extras[key] as? Boolean ?: default
}
