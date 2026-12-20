package com.sajanrana.mrplayer.diagnostics

import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsModelsTest {
    private val e = DiagEvent(1L, 1000L, DiagCategory.VIDEO, DiagSeverity.ERROR,
        "Test, title", "line1\nline2 \"quoted\"", "File.kt:1", "main")

    @Test fun csv_escapes_quotes() { assertTrue(e.toCsv().contains("\"Test, title\"")) }
    @Test fun json_has_category() { assertTrue(e.toJson().contains("\"category\":\"VIDEO\"")) }
    @Test fun text_has_severity() { assertTrue(e.toText().contains("ERROR/VIDEO")) }
}
