package com.reelfin.android.smb

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.fileinformation.FileStandardInformation
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import com.hierynomus.smbj.share.File as SmbFile
import com.reelfin.android.data.SmbShareConfig
import java.io.IOException
import java.util.EnumSet
import kotlin.math.min

/**
 * Custom seekable Media3 DataSource streaming raw MKV/MP4/AVI/TS media over SMB2/SMB3
 * with a 512 KB read-ahead buffer for smooth scrubbing and instant FFmpeg all-codec playback.
 */
@UnstableApi
class SmbDataSource(
    private val share: SmbShareConfig,
    private val relativePath: String
) : BaseDataSource(/* isNetwork = */ true) {

    private var uri: Uri? = null
    private var client: SMBClient? = null
    private var connection: Connection? = null
    private var session: Session? = null
    private var diskShare: DiskShare? = null
    private var smbFile: SmbFile? = null

    private var fileSize: Long = 0L
    private var currentPosition: Long = 0L
    private var bytesRemaining: Long = 0L
    private var opened: Boolean = false

    // 512 KB read-ahead buffer to minimize SMB round-trips during playback & MKV header seeks
    private val readBuffer = ByteArray(512 * 1024)
    private var bufferStartOffset: Long = -1L
    private var bufferValidLength: Int = 0

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        transferInitializing(dataSpec)

        try {
            val safePath = SmbClientManager.sanitizeRelativePath(relativePath)
            val smbClient = SmbClientManager.createClient()
            client = smbClient

            val conn = smbClient.connect(share.host.trim(), share.port)
            connection = conn

            val sess = conn.authenticate(SmbClientManager.buildAuth(share))
            session = sess

            val ds = sess.connectShare(share.shareName.trim()) as? DiskShare
                ?: throw IOException("SMB share '${share.shareName}' is not accessible as a disk share.")
            diskShare = ds

            val file = ds.openFile(
                safePath,
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                EnumSet.of(SMB2ShareAccess.FILE_SHARE_READ),
                SMB2CreateDisposition.FILE_OPEN,
                null
            )
            smbFile = file

            fileSize = file.getFileInformation(FileStandardInformation::class.java).endOfFile
            if (dataSpec.position > fileSize) {
                throw IOException("Requested SMB seek offset ${dataSpec.position} exceeds file size $fileSize")
            }

            currentPosition = dataSpec.position
            bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                min(dataSpec.length, fileSize - currentPosition)
            } else {
                fileSize - currentPosition
            }

            bufferStartOffset = -1L
            bufferValidLength = 0
            opened = true
            transferStarted(dataSpec)
            return bytesRemaining
        } catch (e: Exception) {
            close()
            if (e is IOException) throw e
            throw IOException("Unable to open SMB media: ${e.message}", e)
        }
    }

    override fun read(target: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining <= 0L) return C.RESULT_END_OF_INPUT

        val file = smbFile ?: throw IOException("SMB file handle is not open.")
        val toRead = min(length.toLong(), bytesRemaining).toInt()

        // Serve from read-ahead buffer if currentPosition lies inside cached window
        if (bufferStartOffset >= 0L &&
            currentPosition >= bufferStartOffset &&
            currentPosition < bufferStartOffset + bufferValidLength
        ) {
            val bufIdx = (currentPosition - bufferStartOffset).toInt()
            val avail = bufferValidLength - bufIdx
            val copyLen = min(toRead, avail)
            System.arraycopy(readBuffer, bufIdx, target, offset, copyLen)
            currentPosition += copyLen
            bytesRemaining -= copyLen
            bytesTransferred(copyLen)
            return copyLen
        }

        // Refill read-ahead buffer at currentPosition
        val chunkMax = min(readBuffer.size.toLong(), fileSize - currentPosition).toInt()
        if (chunkMax <= 0) return C.RESULT_END_OF_INPUT

        val filled = try {
            file.read(readBuffer, currentPosition, 0, chunkMax)
        } catch (e: Exception) {
            throw IOException("SMB read error at offset $currentPosition: ${e.message}", e)
        }

        if (filled <= 0) return C.RESULT_END_OF_INPUT

        bufferStartOffset = currentPosition
        bufferValidLength = filled

        val copyLen = min(toRead, filled)
        System.arraycopy(readBuffer, 0, target, offset, copyLen)
        currentPosition += copyLen
        bytesRemaining -= copyLen
        bytesTransferred(copyLen)
        return copyLen
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        uri = null
        runCatching { smbFile?.close() }
        smbFile = null
        runCatching { diskShare?.close() }
        diskShare = null
        runCatching { session?.close() }
        session = null
        runCatching { connection?.close() }
        connection = null
        runCatching { client?.close() }
        client = null
        bufferStartOffset = -1L
        bufferValidLength = 0
        if (opened) {
            opened = false
            transferEnded()
        }
    }
}

@UnstableApi
class SmbDataSourceFactory(
    private val share: SmbShareConfig,
    private val relativePath: String
) : DataSource.Factory {
    override fun createDataSource(): DataSource = SmbDataSource(share, relativePath)
}
