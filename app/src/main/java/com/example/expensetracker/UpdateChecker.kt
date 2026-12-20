package com.example.expensetracker

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Checks GitHub Releases (shaddhow/SpendSnap) for newer APK versions and handles
 * in-app APK download + Android PackageInstaller handoff.
 */
object UpdateChecker {

    private const val RELEASES_API = "https://api.github.com/repos/shaddhow/SpendSnap/releases/latest"

    data class ReleaseInfo(
        val tagName: String,
        val displayVersion: String,
        val notes: List<String>,
        val apkUrl: String?,
        val htmlUrl: String,
        val apkSizeBytes: Long
    )

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val latestParts = parseVersionParts(latestTag)
        val currentParts = parseVersionParts(currentVersion)
        if (latestParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return cleaned.split(".")
            .mapNotNull { it.trim().toIntOrNull() }
    }

    fun formatReleaseNotes(rawBody: String): List<String> {
        val lines = rawBody.lines()
            .map { it.trim().removePrefix("-").removePrefix("*").removePrefix("•").trim() }
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .take(4)
        return if (lines.isNotEmpty()) lines else listOf("Bug fixes and performance improvements")
    }

    fun parseLatestRelease(jsonText: String): ReleaseInfo? {
        return try {
            val obj = JSONObject(jsonText)
            if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) return null
            val tag = obj.optString("tag_name", "").trim()
            val htmlUrl = obj.optString("html_url", "").trim()
            if (tag.isEmpty() || htmlUrl.isEmpty()) return null

            var apkUrl: String? = null
            var apkSize = 0L
            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "").lowercase(Locale.ROOT)
                    if (name.endsWith(".apk")) {
                        apkUrl = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            val display = if (tag.startsWith("v", ignoreCase = true)) tag else "v$tag"
            ReleaseInfo(
                tagName = tag,
                displayVersion = display,
                notes = formatReleaseNotes(obj.optString("body", "")),
                apkUrl = apkUrl,
                htmlUrl = htmlUrl,
                apkSizeBytes = apkSize
            )
        } catch (_: Exception) {
            null
        }
    }

    fun currentVersionName(context: Context): String {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    fun checkLatestRelease(context: Context, onUpdateAvailable: (ReleaseInfo) -> Unit) {
        val appCtx = context.applicationContext
        val current = currentVersionName(appCtx)
        val skipped = UserManager.getSkippedUpdateVersion(appCtx)
        executor.execute {
            try {
                val conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 3500
                    readTimeout = 3500
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "SpendSnap-Android")
                }
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@execute
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val info = parseLatestRelease(body) ?: return@execute
                if (info.tagName == skipped || info.displayVersion == skipped) return@execute
                if (isNewerVersion(info.tagName, current)) {
                    mainHandler.post { onUpdateAvailable(info) }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun downloadAndInstallApk(
        context: Context,
        apkUrl: String,
        cancelled: AtomicBoolean,
        onProgress: (percent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
        onReadyToInstall: (Intent) -> Unit,
        onError: (String) -> Unit
    ) {
        val appCtx = context.applicationContext
        executor.execute {
            try {
                val updatesDir = File(appCtx.cacheDir, "updates").apply { mkdirs() }
                val outFile = File(updatesDir, "SpendSnap-update.apk")

                val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 15000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "SpendSnap-Android")
                }
                if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                    mainHandler.post { onError("Download failed (${conn.responseCode})") }
                    return@execute
                }

                val totalBytes = conn.contentLengthLong.coerceAtLeast(0L)
                var downloaded = 0L
                var lastPct = -1

                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buf = ByteArray(8192)
                        while (true) {
                            if (cancelled.get()) return@execute
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            val pct = if (totalBytes > 0L) ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100) else 0
                            if (pct != lastPct) {
                                lastPct = pct
                                val dl = downloaded
                                mainHandler.post { onProgress(pct, dl, totalBytes) }
                            }
                        }
                    }
                }

                if (cancelled.get()) return@execute
                val uri = FileProvider.getUriForFile(
                    appCtx,
                    "${appCtx.packageName}.fileprovider",
                    outFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                mainHandler.post { onReadyToInstall(installIntent) }
            } catch (e: Exception) {
                if (!cancelled.get()) {
                    mainHandler.post { onError(e.localizedMessage ?: "Download failed") }
                }
            }
        }
    }
}
