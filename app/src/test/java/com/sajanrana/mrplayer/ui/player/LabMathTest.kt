package com.sajanrana.mrplayer.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class LabMathTest {
    @Test fun formats_seconds() { assertEquals("00:35", LabMath.formatTime(35_000)) }
    @Test fun formats_hours() { assertEquals("1:02:03", LabMath.formatTime(3_723_000)) }
    @Test fun clamps_seek() { assertEquals(50L, LabMath.clampSeek(80, 50)) }
    @Test fun clamps_negative() { assertEquals(0L, LabMath.clampSeek(-5, 100)) }
    @Test fun remaining() { assertEquals("-01:00", LabMath.remaining(60_000, 120_000)) }
}
