package com.sajanrana.mrplayer.theme

data class AmbientColors(
    val primary: Long,
    val accent: Long,
    val surface: Long,
    val background: Long,
    val available: Boolean = false
)

val EmptyAmbiance = AmbientColors(
    primary = 0xFF7C9CFF,
    accent = 0xFF00E5FF,
    surface = 0xFF141A2C,
    background = 0xFF080B14,
    available = false
)
