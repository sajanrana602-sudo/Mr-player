package com.sajanrana.mrplayer.diagnostics

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

private const val RETENTION_MS = 24L * 60 * 60 * 1000
private const val MAX_ROWS = 5000

class DiagnosticsDb(context: Context) : SQLiteOpenHelper(context, "mr_diagnostics.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE events (_id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL, " +
                "cat TEXT NOT NULL, sev TEXT NOT NULL, title TEXT NOT NULL, detail TEXT NOT NULL, " +
                "source TEXT NOT NULL, thread TEXT NOT NULL, op TEXT NOT NULL)"
        )
        db.execSQL("CREATE INDEX idx_events_ts ON events(ts)")
    }
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {}

    fun insert(e: DiagEvent) {
        writableDatabase.use { db ->
            val cv = ContentValues().apply {
                put("ts", e.timestamp); put("cat", e.category.name); put("sev", e.severity.name)
                put("title", e.title.take(300)); put("detail", e.detail)
                put("source", e.source.take(300)); put("thread", e.thread.take(100)); put("op", e.operationId)
            }
            db.insert("events", null, cv)
        }
    }

    fun query(from: Long, to: Long, limit: Int = 500): List<DiagEvent> {
        val rows = mutableListOf<DiagEvent>()
        readableDatabase.use { db ->
            val c = db.query("events", null, "ts BETWEEN ? AND ?",
                arrayOf(from.toString(), to.toString()), null, null, "ts DESC", limit.toString())
            c.use {
                while (it.moveToNext()) {
                    rows.add(DiagEvent(
                        id = it.getLong(0), timestamp = it.getLong(1),
                        category = runCatching { DiagCategory.valueOf(it.getString(2)) }.getOrDefault(DiagCategory.SYSTEM),
                        severity = runCatching { DiagSeverity.valueOf(it.getString(3)) }.getOrDefault(DiagSeverity.INFO),
                        title = it.getString(4), detail = it.getString(5), source = it.getString(6),
                        thread = it.getString(7), operationId = it.getString(8)
                    ))
                }
            }
        }
        return rows
    }

    fun clean(now: Long) {
        writableDatabase.use { db ->
            db.delete("events", "ts < ?", arrayOf((now - RETENTION_MS).toString()))
            db.execSQL("DELETE FROM events WHERE _id NOT IN (SELECT _id FROM events ORDER BY ts DESC LIMIT $MAX_ROWS)")
        }
    }
}

object Diagnostics {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val executor = Executors.newSingleThreadExecutor { Thread(it, "mr-diag-write") }
    private val handler = Handler(Looper.getMainLooper())
    private var db: DiagnosticsDb? = null
    private var lastClean = 0L
    private val _recent = MutableStateFlow<List<DiagEvent>>(emptyList())
    val recent: StateFlow<List<DiagEvent>> = _recent.asStateFlow()
    var dropped = 0
        private set
    private val pending = ArrayDeque<DiagEvent>()

    fun init(context: Context) {
        if (db != null) return
        db = DiagnosticsDb(context.applicationContext)
        lastClean = System.currentTimeMillis()
        executor.execute { db?.clean(System.currentTimeMillis()) }
    }

    fun log(category: DiagCategory, severity: DiagSeverity, title: String, detail: String,
            source: String = "", operationId: String = "") {
        val e = DiagEvent(
            timestamp = System.currentTimeMillis(), category = category, severity = severity,
            title = title.take(200), detail = redact(detail),
            source = source.take(250), thread = Thread.currentThread().name, operationId = operationId
        )
        synchronized(pending) {
            if (pending.size >= 500) { dropped++; pending.removeFirst() }
            pending.addLast(e)
        }
        handler.post {
            val list = _recent.value.toMutableList()
            list.add(0, e)
            _recent.value = list.take(120)
        }
        scheduleFlush()
    }

    private val flushRunnable = Runnable {
        val batch = synchronized(pending) { pending.toList().also { pending.clear() } }
        if (batch.isEmpty()) return@Runnable
        scope.launch {
            val store = db ?: return@launch
            batch.forEach { store.insert(it) }
            val now = System.currentTimeMillis()
            if (now - lastClean > 60 * 60 * 1000L) {
                store.clean(now); lastClean = now
            }
        }
    }
    private fun scheduleFlush() { handler.removeCallbacks(flushRunnable); handler.postDelayed(flushRunnable, 300L) }

    suspend fun query(from: Long, to: Long, limit: Int = 500): List<DiagEvent> = withContext(Dispatchers.IO) {
        db?.query(from, to, limit) ?: emptyList()
    }
    suspend fun all24h(): List<DiagEvent> = query(System.currentTimeMillis() - RETENTION_MS, System.currentTimeMillis(), 5000)
}
