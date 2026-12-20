package com.sajanrana.mrplayer.updates

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import com.sajanrana.mrplayer.BuildConfig

/**
 * GitHub Releases updater for Mr Player.
 * Bound to: https://github.com/sajanrana602-sudo/Mr-player
 */
object UpdateManager {
    private const val OWNER = "sajanrana602-sudo"
    private const val REPO = "Mr-player"
    private const val API = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"
    private const val PREFS = "mrplayer_updates"
    private const val KEY_LATER = "update_later_tag"
    private const val CONNECT_TIMEOUT = 8_000
    private const val READ_TIMEOUT = 15_000

    data class Release(val tag: String, val name: String, val apkUrl: String, val sizeBytes: Long)

    /** True when this release was deliberately postponed by the user. */
    fun isPostponed(context: Context, tag: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LATER, null) == tag
    }

    fun postpone(context: Context, tag: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LATER, tag).apply()
    }

    fun clearPostpone(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY_LATER).apply()
    }

    /**
     * Fetch the latest release. Returns null on any network/parse failure —
     * the app must stay fully usable offline.
     */
    suspend fun check(): Release? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL(API).openConnection() as HttpURLConnection
            conn.connectTimeout = CONNECT_TIMEOUT
            conn.readTimeout = READ_TIMEOUT
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "MrPlayer-Updater")
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                return@runCatching null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "")
            if (tag.isBlank()) return@runCatching null
            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            var size = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", "")
                        size = a.optLong("size", 0L)
                        break
                    }
                }
            }
            if (apkUrl.isNullOrBlank()) return@runCatching null
            Release(tag, json.optString("name", tag), apkUrl, size)
        }.getOrNull()
    }

    /** Numeric version from a tag like v1.0.2 or 1.0.2 → 10002. */
    private fun tagToCode(tag: String): Int? {
        val cleaned = tag.trim().removePrefix("v").removePrefix("V")
        val nums = cleaned.split('.').mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        if (nums.size < 2) return null
        val major = nums[0]
        val minor = nums[1]
        val patch = if (nums.size > 2) nums[2] else 0
        return major * 10_000 + minor * 100 + patch
    }

    /** True when the release is newer than the installed version. */
    fun isNewer(release: Release): Boolean {
        val remote = tagToCode(release.tag) ?: return false
        return remote > BuildConfig.VERSION_CODE
    }

    /** Download with progress callback. Returns the local APK file. */
    suspend fun download(
        context: Context,
        release: Release,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "updates").apply { mkdirs() }
        val out = File(dir, "mrplayer-update.apk")
        if (out.exists()) out.delete()
        val conn = URL(release.apkUrl).openConnection() as HttpURLConnection
        conn.connectTimeout = CONNECT_TIMEOUT
        conn.readTimeout = 60_000
        conn.setRequestProperty("User-Agent", "MrPlayer-Updater")
        conn.connect()
        val total = if (conn.contentLength > 0) conn.contentLength.toLong() else release.sizeBytes
        val input = conn.inputStream
        FileOutputStream(out).use { fos ->
            val buf = ByteArray(16 * 1024)
            var read: Int
            var written = 0L
            while (input.read(buf).also { read = it } != -1) {
                fos.write(buf, 0, read)
                written += read.toLong()
                if (total > 0) onProgress((written.toFloat() / total.toFloat()).coerceIn(0f, 1f))
            }
        }
        input.close()
        conn.disconnect()
        onProgress(1f)
        out
    }

    fun canInstall(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else true

    /** Open the system "install unknown apps" settings for this app. */
    fun permissionIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))

    /** Install the downloaded APK via FileProvider. */
    fun install(context: Context, file: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun currentVersionLabel(): String = BuildConfig.VERSION_NAME
}
