package com.scoreorbit.android.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.scoreorbit.android.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A newer GitHub release with an APK asset to download. */
data class UpdateRelease(
    val versionName: String,
    val apkUrl: String,
    val sizeBytes: Long,
    val releaseNotes: String,
)

/**
 * In-app update flow: ask the GitHub releases API for the latest release,
 * download its APK to the cache, then hand the file to Android's package
 * installer. Uses only HttpURLConnection and org.json — no new dependency.
 */
object AppUpdater {
    private const val REPO = "hannad4/score-orbit"
    private const val LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"
    private const val UPDATES_DIR = "updates"
    private const val PREFS = "score_orbit"
    private const val KEY_IGNORED_VERSION = "ignored_update_version"

    /** True when the user chose to ignore this version on an earlier launch. */
    fun isIgnored(context: Context, version: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_IGNORED_VERSION, null) == version

    /** Remembers the version the user chose to ignore at launch. */
    fun ignore(context: Context, version: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_IGNORED_VERSION, version)
            .apply()
    }

    /** Latest published release with an APK asset, or null if none/unreachable. */
    suspend fun fetchLatest(): UpdateRelease? = withContext(Dispatchers.IO) {
        val conn = (URL(LATEST_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "ScoreOrbit/${BuildConfig.VERSION_NAME}")
        }
        try {
            if (conn.responseCode != 200) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            if (json.optBoolean("draft") || json.optBoolean("prerelease")) return@withContext null
            val tag = json.optString("tag_name").removePrefix("v").trim()
            val assets = json.optJSONArray("assets") ?: return@withContext null
            // Prefer the asset that matches this build type; fall back to any APK.
            var chosen: JSONObject? = null
            var fallback: JSONObject? = null
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val name = a.optString("name").lowercase()
                if (!name.endsWith(".apk")) continue
                if (BuildConfig.DEBUG && name.contains("debug")) { chosen = a; break }
                if (!BuildConfig.DEBUG && name.contains("release")) { chosen = a; break }
                if (fallback == null) fallback = a
            }
            val asset = chosen ?: fallback ?: return@withContext null
            val url = asset.optString("browser_download_url")
            if (url.isBlank()) return@withContext null
            UpdateRelease(
                versionName = tag,
                apkUrl = url,
                sizeBytes = asset.optLong("size"),
                releaseNotes = json.optString("body").trim(),
            )
        } finally {
            conn.disconnect()
        }
    }

    /** True when [remote] is a higher dotted version than [current]. */
    fun isNewer(remote: String, current: String): Boolean {
        fun parts(v: String): List<Int> = v.removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .split('.')
            .map { it.toIntOrNull() ?: 0 }
        val r = parts(remote)
        val c = parts(current)
        for (i in 0 until maxOf(r.size, c.size)) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    /** Downloads the release APK into the cache and returns the saved file. */
    suspend fun download(
        context: Context,
        release: UpdateRelease,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, UPDATES_DIR).apply { mkdirs() }
        val target = File(dir, "score-orbit-${release.versionName}.apk")
        val tmp = File(dir, "download.tmp")
        val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "ScoreOrbit/${BuildConfig.VERSION_NAME}")
        }
        try {
            if (conn.responseCode != 200) throw IOException("Download failed (${conn.responseCode})")
            val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.sizeBytes
            conn.inputStream.use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(16 * 1024)
                    var done = 0L
                    var lastPct = -1
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0) {
                            val pct = ((done * 100) / total).toInt()
                            if (pct != lastPct) {
                                lastPct = pct
                                onProgress(pct / 100f)
                            }
                        }
                    }
                }
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) throw IOException("Could not save the update")
            target
        } finally {
            conn.disconnect()
            if (tmp.exists()) tmp.delete()
        }
    }

    /** Android 8+ needs the user to allow installs from this app once. */
    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** Hands the downloaded APK to Android's installer. */
    fun install(context: Context, apk: File): Boolean = try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}
