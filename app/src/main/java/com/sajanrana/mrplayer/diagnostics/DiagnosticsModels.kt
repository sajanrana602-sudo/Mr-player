package com.sajanrana.mrplayer.diagnostics

enum class DiagCategory { VIDEO, AUDIO, PLAYBACK, SEEK, VOLUME, BRIGHTNESS, ORIENTATION, LIBRARY, STORAGE, ERROR, WARNING, PERFORMANCE, UI, LIFECYCLE, SYSTEM }
enum class DiagSeverity { INFO, WARN, ERROR }

data class DiagEvent(
    val id: Long = 0,
    val timestamp: Long,
    val category: DiagCategory,
    val severity: DiagSeverity,
    val title: String,
    val detail: String,
    val source: String,
    val thread: String,
    val operationId: String = ""
) {
    fun toCsv(): String = listOf(
        id.toString(), timestamp.toString(), category.name, severity.name,
        title.csv(), detail.csv(), source.csv(), thread.csv(), operationId
    ).joinToString(",")
    private fun String.csv(): String = "\"" + replace("\"", "\"\"") + "\""
    fun toJson(): String = buildString {
        append("{")
        append("\"id\":$id,\"timestamp\":$timestamp,\"category\":\"${category.name}\",")
        append("\"severity\":\"${severity.name}\",\"title\":\"${json(title)}\",")
        append("\"detail\":\"${json(detail)}\",\"source\":\"${json(source)}\",")
        append("\"thread\":\"${json(thread)}\",\"operationId\":\"${json(operationId)}\"")
        append("}")
    }
    private fun json(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")

    fun toText(): String =
        "[${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", java.util.Locale.US).format(java.util.Date(timestamp))}] " +
            "${severity.name}/${category.name} | $title | $detail | src=$source | thread=$thread"
}

/** Removes obvious secret-looking values before an event is persisted. */
internal fun redact(text: String): String = text
    .replace(Regex("(?i)(password|token|secret|api[_-]?key)\\s*[:=]\\s*\\S+"), "$1=[REDACTED]")
    .take(1200)
