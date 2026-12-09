package com.reelfin.android.data

import android.content.Context
import android.os.Environment
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.fileinformation.FileStandardInformation
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2CreateOptions
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.share.DiskShare
import com.reelfin.android.smb.OfflineDownloadRecord
import com.reelfin.android.smb.SmbCatalogDatabase
import com.reelfin.android.smb.SmbClientManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.EnumSet
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Manages offline video downloads for Android phones and tablets across both
 * Jellyfin direct streams and local SMB2/SMB3 shares, with live progress and subtitle caching.
 */
object OfflineDownloadManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val _downloads = MutableStateFlow<Map<String, OfflineDownloadRecord>>(emptyMap())
    val downloads: StateFlow<Map<String, OfflineDownloadRecord>> = _downloads.asStateFlow()

    @Volatile
    private var initialized = false

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .build()
    }

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        scope.launch {
            val db = SmbCatalogDatabase(context.applicationContext)
            val rows = db.getAllDownloads()
            val cleaned = LinkedHashMap<String, OfflineDownloadRecord>()
            for (row in rows) {
                val adjusted = when {
                    row.status == OfflineDownloadRecord.STATUS_DOWNLOADING ||
                        row.status == OfflineDownloadRecord.STATUS_QUEUED -> {
                        val failed = row.copy(
                            status = OfflineDownloadRecord.STATUS_FAILED,
                            errorMessage = "Interrupted — tap to retry"
                        )
                        db.upsertDownload(failed)
                        failed
                    }
                    row.status == OfflineDownloadRecord.STATUS_COMPLETED &&
                        (row.localVideoPath.isBlank() || !File(row.localVideoPath).exists()) -> {
                        db.deleteDownload(row.itemId)
                        null
                    }
                    else -> row
                }
                if (adjusted != null) {
                    cleaned[adjusted.itemId] = adjusted
                }
            }
            _downloads.value = cleaned
        }
    }

    fun getCompletedDownload(itemId: String): OfflineDownloadRecord? {
        val rec = _downloads.value[itemId] ?: return null
        if (rec.status != OfflineDownloadRecord.STATUS_COMPLETED) return null
        if (rec.localVideoPath.isBlank() || !File(rec.localVideoPath).exists()) return null
        return rec
    }

    fun totalUsedBytes(): Long {
        return _downloads.value.values.sumOf { rec ->
            if (rec.status == OfflineDownloadRecord.STATUS_COMPLETED) {
                val f = File(rec.localVideoPath)
                if (f.exists()) f.length() else rec.downloadedBytes
            } else {
                0L
            }
        }
    }

    fun toPlayableMediaItem(record: OfflineDownloadRecord): UnifiedMediaItem {
        val durationSec = record.durationMs / 1000L
        val posSec = record.positionMs / 1000L
        val pct = if (record.durationMs > 0L) {
            (record.positionMs.toDouble() / record.durationMs.toDouble()) * 100.0
        } else 0.0
        return UnifiedMediaItem(
            id = record.itemId,
            origin = MediaOrigin.OFFLINE,
            name = record.title,
            type = record.mediaType,
            overview = record.overview,
            productionYear = record.year,
            runtimeSeconds = durationSec,
            playbackPositionSeconds = posSec,
            playedPercentage = pct,
            seriesName = record.seriesName,
            seasonNumber = record.seasonNumber,
            episodeNumber = record.episodeNumber,
            resolutionLabel = record.resolutionLabel,
            hdrLabel = record.hdrLabel,
            audioLabel = record.audioLabel,
            posterUrl = record.posterUrl,
            backdropUrl = record.backdropUrl,
            logoUrl = record.logoUrl,
            localFilePath = record.localVideoPath,
            localSubtitlePath = record.localSubtitlePath
        )
    }

    fun startDownload(
        context: Context,
        item: UnifiedMediaItem,
        jellyfinSession: ServerSession?
    ) {
        val appContext = context.applicationContext
        initialize(appContext)
        if (activeJobs[item.id]?.isActive == true) return

        val downloadsDir = File(
            appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: appContext.filesDir,
            "reelfin_downloads"
        ).apply { mkdirs() }

        val safeBaseName = item.id.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
        val ext = when {
            item.origin == MediaOrigin.SMB && !item.smbRelativePath.isNullOrBlank() -> {
                item.smbRelativePath.substringAfterLast('.', "mkv").lowercase().take(6)
            }
            !item.jellyfinItem?.primaryMediaSource?.container.isNullOrBlank() -> {
                item.jellyfinItem!!.primaryMediaSource!!.container!!.substringBefore(',').lowercase().take(6)
            }
            else -> "mkv"
        }
        val targetFile = File(downloadsDir, "$safeBaseName.$ext")
        val tempFile = File(downloadsDir, "$safeBaseName.$ext.part")

        val initial = OfflineDownloadRecord(
            itemId = item.id,
            origin = item.origin.name,
            title = item.name,
            mediaType = item.type,
            seriesName = item.seriesName,
            seasonNumber = item.seasonNumber,
            episodeNumber = item.episodeNumber,
            overview = item.overview,
            year = item.productionYear,
            resolutionLabel = item.resolutionLabel,
            hdrLabel = item.hdrLabel,
            audioLabel = item.audioLabel,
            posterUrl = item.posterUrl,
            backdropUrl = item.backdropUrl,
            logoUrl = item.logoUrl,
            localVideoPath = targetFile.absolutePath,
            totalBytes = 0L,
            downloadedBytes = 0L,
            status = OfflineDownloadRecord.STATUS_DOWNLOADING,
            durationMs = item.runtimeSeconds * 1000L,
            positionMs = item.playbackPositionSeconds * 1000L,
            createdMs = System.currentTimeMillis()
        )

        val db = SmbCatalogDatabase(appContext)
        updateState(db, initial)

        val job = scope.launch {
            try {
                if (tempFile.exists()) tempFile.delete()
                var currentRecord = initial

                if (item.origin == MediaOrigin.SMB) {
                    val share = item.smbShare ?: error("SMB share configuration unavailable.")
                    val relPath = item.smbRelativePath ?: error("SMB file path missing.")

                    val cachedSub = runCatching {
                        val subs = SmbClientManager.findAndCacheSiblingSubtitles(appContext, share, relPath)
                        subs.firstOrNull()?.localFile?.let { src ->
                            val subOut = File(downloadsDir, "$safeBaseName.${src.extension.ifBlank { "srt" }}")
                            src.copyTo(subOut, overwrite = true)
                            subOut.absolutePath
                        }
                    }.getOrNull()

                    val client = SmbClientManager.createClient()
                    try {
                        client.connect(share.host.trim(), share.port).use { conn ->
                            conn.authenticate(SmbClientManager.buildAuth(share)).use { sess ->
                                val diskShare = sess.connectShare(share.shareName.trim()) as? DiskShare
                                    ?: error("Could not open SMB share.")
                                diskShare.use { ds ->
                                    val safePath = SmbClientManager.sanitizeRelativePath(relPath)
                                    val smbFile = ds.openFile(
                                        safePath,
                                        EnumSet.of(AccessMask.GENERIC_READ),
                                        null,
                                        EnumSet.of(SMB2ShareAccess.FILE_SHARE_READ),
                                        SMB2CreateDisposition.FILE_OPEN,
                                        EnumSet.of(SMB2CreateOptions.FILE_SEQUENTIAL_ONLY)
                                    )
                                    smbFile.use { file ->
                                        val total = file.getFileInformation(FileStandardInformation::class.java).endOfFile
                                        currentRecord = currentRecord.copy(
                                            totalBytes = total,
                                            localSubtitlePath = cachedSub
                                        )
                                        updateState(db, currentRecord)

                                        val buf = ByteArray(64 * 1024)
                                        var offset = 0L
                                        var lastEmit = 0L
                                        FileOutputStream(tempFile).use { out ->
                                            while (isActive) {
                                                val read = file.read(buf, offset, 0, buf.size)
                                                if (read <= 0) break
                                                out.write(buf, 0, read)
                                                offset += read
                                                val now = System.currentTimeMillis()
                                                if (now - lastEmit >= 400L) {
                                                    lastEmit = now
                                                    currentRecord = currentRecord.copy(downloadedBytes = offset)
                                                    updateState(db, currentRecord)
                                                }
                                            }
                                        }
                                        if (!isActive) throw CancellationException("Download cancelled")
                                        currentRecord = currentRecord.copy(
                                            downloadedBytes = offset,
                                            totalBytes = if (total > 0L) total else offset
                                        )
                                    }
                                }
                            }
                        }
                    } finally {
                        runCatching { client.close() }
                    }
                } else {
                    val sess = jellyfinSession ?: error("Jellyfin session unavailable.")
                    val jf = item.jellyfinItem ?: error("Jellyfin item details unavailable.")

                    // Cache first available text subtitle for offline viewing
                    val cachedSub = runCatching {
                        val subTrack = jf.subtitleStreams.firstOrNull { it.isDefault }
                            ?: jf.subtitleStreams.firstOrNull()
                        if (subTrack != null) {
                            val subUrl = JellyfinClient.subtitleVttUrl(sess, jf, subTrack.index)
                            val subReq = Request.Builder().url(subUrl).build()
                            httpClient.newCall(subReq).execute().use { resp ->
                                if (resp.isSuccessful) {
                                    val body = resp.body?.bytes()
                                    if (body != null && body.isNotEmpty()) {
                                        val subOut = File(downloadsDir, "$safeBaseName.vtt")
                                        subOut.writeBytes(body)
                                        subOut.absolutePath
                                    } else null
                                } else null
                            }
                        } else null
                    }.getOrNull()

                    val streamUrl = JellyfinClient.directStreamUrl(sess, jf)
                    val req = Request.Builder().url(streamUrl).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            error("Server returned HTTP ${resp.code}")
                        }
                        val body = resp.body ?: error("Empty download response.")
                        val total = body.contentLength().coerceAtLeast(0L)
                        currentRecord = currentRecord.copy(
                            totalBytes = total,
                            localSubtitlePath = cachedSub
                        )
                        updateState(db, currentRecord)

                        val buf = ByteArray(64 * 1024)
                        var copied = 0L
                        var lastEmit = 0L
                        body.byteStream().use { input ->
                            FileOutputStream(tempFile).use { out ->
                                while (isActive) {
                                    val read = input.read(buf)
                                    if (read <= 0) break
                                    out.write(buf, 0, read)
                                    copied += read
                                    val now = System.currentTimeMillis()
                                    if (now - lastEmit >= 400L) {
                                        lastEmit = now
                                        currentRecord = currentRecord.copy(downloadedBytes = copied)
                                        updateState(db, currentRecord)
                                    }
                                }
                            }
                        }
                        if (!isActive) throw CancellationException("Download cancelled")
                        currentRecord = currentRecord.copy(
                            downloadedBytes = copied,
                            totalBytes = if (total > 0L) total else copied
                        )
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                val finished = currentRecord.copy(
                    localVideoPath = targetFile.absolutePath,
                    status = OfflineDownloadRecord.STATUS_COMPLETED,
                    errorMessage = null
                )
                updateState(db, finished)
            } catch (_: CancellationException) {
                runCatching { tempFile.delete() }
            } catch (err: Throwable) {
                runCatching { tempFile.delete() }
                val failed = initial.copy(
                    status = OfflineDownloadRecord.STATUS_FAILED,
                    errorMessage = err.message?.take(120) ?: "Download failed"
                )
                updateState(db, failed)
            } finally {
                activeJobs.remove(item.id)
            }
        }
        activeJobs[item.id] = job
    }

    fun cancelOrDeleteDownload(context: Context, itemId: String) {
        activeJobs.remove(itemId)?.cancel()
        val appContext = context.applicationContext
        val existing = _downloads.value[itemId]
        val nextMap = _downloads.value.toMutableMap().apply { remove(itemId) }
        _downloads.value = nextMap

        scope.launch {
            val db = SmbCatalogDatabase(appContext)
            val rec = existing ?: db.getDownloadById(itemId)
            if (rec != null) {
                if (rec.localVideoPath.isNotBlank()) {
                    runCatching { File(rec.localVideoPath).delete() }
                    runCatching { File("${rec.localVideoPath}.part").delete() }
                }
                if (!rec.localSubtitlePath.isNullOrBlank()) {
                    runCatching { File(rec.localSubtitlePath).delete() }
                }
            }
            db.deleteDownload(itemId)
        }
    }

    fun updateOfflinePosition(context: Context, itemId: String, positionMs: Long, durationMs: Long) {
        val current = _downloads.value[itemId] ?: return
        val updated = current.copy(
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = if (durationMs > 0L) durationMs else current.durationMs
        )
        _downloads.value = _downloads.value + (itemId to updated)
        scope.launch {
            SmbCatalogDatabase(context.applicationContext)
                .updateDownloadPlaybackPosition(itemId, positionMs, durationMs)
        }
    }

    private fun updateState(db: SmbCatalogDatabase, record: OfflineDownloadRecord) {
        db.upsertDownload(record)
        _downloads.value = _downloads.value + (record.itemId to record)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format("%.2f GB", mb / 1024.0)
        } else {
            String.format("%.0f MB", mb)
        }
    }
}
