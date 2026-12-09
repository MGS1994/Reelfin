package com.reelfin.android.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.reelfin.android.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long
)

data class UpdateDownloadProgress(
    val isDownloading: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val fraction: Float = 0f,
    val downloadedFile: File? = null,
    val error: String? = null
)

enum class InstallLaunchStatus {
    LAUNCHED,
    NEEDS_INSTALL_PERMISSION,
    FAILED
}

/**
 * In-app automatic GitHub Release updater for ReelFin Android.
 * Checks latest release metadata, streams the signed APK with live progress,
 * and launches Android's native package installer via FileProvider.
 */
object AppUpdater {

    private const val LATEST_RELEASE_API = "https://api.github.com/repos/MGS1994/Reelfin/releases/latest"

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun checkForUpdate(): AppReleaseInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "ReelFin/${BuildConfig.VERSION_NAME} (Android)")
                .build()

            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) return@use null

                val json = JSONObject(raw)
                val tag = json.optString("tag_name").trim()
                val version = tag.removePrefix("v").removePrefix("V")
                if (version.isBlank() || !isNewerVersion(version, BuildConfig.VERSION_NAME)) {
                    return@use null
                }

                val assets = json.optJSONArray("assets") ?: return@use null
                var apkUrl = ""
                var apkName = "ReelFin-$tag.apk"
                var apkSize = 0L
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name").trim()
                    val url = asset.optString("browser_download_url").trim()
                    if (name.endsWith(".apk", ignoreCase = true) && isAllowedDownloadUrl(url)) {
                        apkName = name
                        apkUrl = url
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
                if (apkUrl.isBlank()) return@use null

                val rawNotes = json.optString("body").trim()
                val cleanNotes = rawNotes
                    .lineSequence()
                    .filterNot { it.startsWith("## ") || it.startsWith("**Full Changelog**") }
                    .joinToString("\n")
                    .trim()
                    .ifBlank { "Includes the latest ReelFin improvements and fixes." }

                AppReleaseInfo(
                    versionName = version,
                    tagName = tag,
                    releaseNotes = cleanNotes,
                    apkName = apkName,
                    apkDownloadUrl = apkUrl,
                    apkSizeBytes = apkSize
                )
            }
        }.getOrNull()
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (UpdateDownloadProgress) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        if (!isAllowedDownloadUrl(release.apkDownloadUrl)) {
            onProgress(UpdateDownloadProgress(error = "Untrusted update download URL."))
            return@withContext null
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean old cached APKs to keep storage lean
        updatesDir.listFiles()?.forEach { old ->
            if (old.name != release.apkName) runCatching { old.delete() }
        }
        val targetFile = File(updatesDir, release.apkName)
        if (targetFile.exists() && release.apkSizeBytes > 0L && targetFile.length() == release.apkSizeBytes) {
            onProgress(
                UpdateDownloadProgress(
                    isDownloading = false,
                    downloadedBytes = release.apkSizeBytes,
                    totalBytes = release.apkSizeBytes,
                    fraction = 1f,
                    downloadedFile = targetFile
                )
            )
            return@withContext targetFile
        }

        onProgress(UpdateDownloadProgress(isDownloading = true, totalBytes = release.apkSizeBytes))

        runCatching {
            val req = Request.Builder()
                .url(release.apkDownloadUrl)
                .header("User-Agent", "ReelFin/${BuildConfig.VERSION_NAME} (Android)")
                .build()

            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Download failed (HTTP ${resp.code})")
                }
                val body = resp.body ?: throw IllegalStateException("Empty update response")
                val total = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes
                val tmpFile = File(updatesDir, "${release.apkName}.part")

                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastEmitMs = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs > 120L) {
                                lastEmitMs = now
                                val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                onProgress(
                                    UpdateDownloadProgress(
                                        isDownloading = true,
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                        fraction = frac
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tmpFile.renameTo(targetFile)) {
                    tmpFile.copyTo(targetFile, overwrite = true)
                    tmpFile.delete()
                }

                val finalSize = targetFile.length()
                onProgress(
                    UpdateDownloadProgress(
                        isDownloading = false,
                        downloadedBytes = finalSize,
                        totalBytes = finalSize,
                        fraction = 1f,
                        downloadedFile = targetFile
                    )
                )
                targetFile
            }
        }.onFailure { err ->
            onProgress(
                UpdateDownloadProgress(
                    isDownloading = false,
                    error = err.message ?: "Unable to download update APK."
                )
            )
        }.getOrNull()
    }

    fun launchApkInstaller(context: Context, apkFile: File): InstallLaunchStatus {
        if (!apkFile.exists()) return InstallLaunchStatus.FAILED

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            runCatching {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(permIntent)
            }
            return InstallLaunchStatus.NEEDS_INSTALL_PERMISSION
        }

        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchStatus.LAUNCHED
        }.getOrDefault(InstallLaunchStatus.FAILED)
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val r = parseSemver(remote)
        val c = parseSemver(current)
        for (i in 0 until 3) {
            if (r[i] != c[i]) return r[i] > c[i]
        }
        return false
    }

    private fun parseSemver(raw: String): IntArray {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore('-')
        val parts = cleaned.split('.')
        return IntArray(3) { idx -> parts.getOrNull(idx)?.toIntOrNull() ?: 0 }
    }

    private fun isAllowedDownloadUrl(url: String): Boolean {
        return url.startsWith("https://github.com/MGS1994/Reelfin/", ignoreCase = true) ||
            url.startsWith("https://objects.githubusercontent.com/", ignoreCase = true) ||
            url.startsWith("https://release-assets.githubusercontent.com/", ignoreCase = true)
    }
}
