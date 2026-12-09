package com.reelfin.android.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Looper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.FileDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.reelfin.android.MainActivity
import com.reelfin.android.data.JellyfinClient
import com.reelfin.android.data.MediaOrigin
import com.reelfin.android.data.MediaSegmentInfo
import com.reelfin.android.data.OfflineDownloadManager
import com.reelfin.android.data.PlaybackPreferences
import com.reelfin.android.data.PlaybackProgressPayload
import com.reelfin.android.data.ServerSession
import com.reelfin.android.data.SmbShareConfig
import com.reelfin.android.data.UnifiedMediaItem
import com.reelfin.android.player.AudioBoostController
import com.reelfin.android.player.LanguageCatalog
import com.reelfin.android.player.OffsetTextRenderer
import com.reelfin.android.player.SegmentResolver
import com.reelfin.android.player.SkipSegmentType
import com.reelfin.android.player.SubtitleStyleHelper
import com.reelfin.android.player.TvFrameRateMatcher
import com.reelfin.android.smb.CachedSmbSubtitle
import com.reelfin.android.smb.OpenMetadataClient
import com.reelfin.android.smb.SmbCatalogDatabase
import com.reelfin.android.smb.SmbClientManager
import com.reelfin.android.smb.SmbDataSource
import com.reelfin.android.smb.SmbMediaRecord
import com.reelfin.android.tv.LocalIsTv
import com.reelfin.android.tv.TvWatchNextManager
import com.reelfin.android.ui.theme.CarbonElevated
import com.reelfin.android.ui.theme.CarbonSurface
import com.reelfin.android.ui.theme.CinemaAmber
import com.reelfin.android.ui.theme.GlassSurface
import com.reelfin.android.ui.theme.HairlineBorder
import com.reelfin.android.ui.theme.ObsidianBg
import com.reelfin.android.ui.theme.TextMuted
import com.reelfin.android.ui.theme.TextPrimary
import com.reelfin.android.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.util.ArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

private enum class StreamProfile(val label: String, val shortLabel: String, val isHls: Boolean, val bitrate: Int) {
    DIRECT("Direct Play · All Codecs", "DIRECT", false, 0),
    HLS_1080("HLS Transcode · 1080p", "HLS 1080p", true, 14_000_000),
    HLS_720("HLS Transcode · 720p", "HLS 720p", true, 6_000_000),
    HLS_480("HLS Transcode · 480p", "HLS 480p", true, 2_500_000)
}

private enum class PlayerDrawerTab(val label: String) {
    TRACKS("Audio & Subtitles"),
    SETTINGS("Playback & Quality"),
    SPEED("Playback Speed"),
    SLEEP("Sleep Timer"),
    INFO("Media Info")
}

private enum class SleepTimerOption(val label: String, val minutes: Int, val endOfVideo: Boolean = false) {
    OFF("Off", 0),
    MIN_15("15 minutes", 15),
    MIN_30("30 minutes", 30),
    MIN_45("45 minutes", 45),
    MIN_60("60 minutes", 60),
    END_OF_VIDEO("End of video", 0, endOfVideo = true)
}

private data class EmbeddedTrackOption(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
    val selected: Boolean
)

private data class LiveMediaTelemetry(
    val resolutionTag: String = "",
    val dimensionsText: String = "",
    val hdrTag: String = "",
    val videoCodec: String = "Hardware / FFmpeg",
    val frameRate: String = "",
    val videoBitrate: String = "",
    val audioCodec: String = "",
    val audioChannels: String = "",
    val activeSubtitle: String = "Off"
)

/**
 * Routes Media3 requests between custom SMB2/SMB3 DataSource (for smb:// video URIs)
 * and local FileDataSource (for cached .srt / .ass / .vtt subtitles copied from SMB folders).
 */
@UnstableApi
private class SmbAndLocalFileDataSource(
    private val share: SmbShareConfig,
    private val relativePath: String
) : DataSource {
    private var activeDelegate: DataSource? = null

    override fun addTransferListener(transferListener: androidx.media3.datasource.TransferListener) {}

    override fun open(dataSpec: DataSpec): Long {
        val delegate: DataSource = if (dataSpec.uri.scheme == "file") {
            FileDataSource()
        } else {
            SmbDataSource(share, relativePath)
        }
        activeDelegate = delegate
        return delegate.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        return activeDelegate?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT
    }

    override fun getUri(): Uri? = activeDelegate?.uri

    override fun close() {
        runCatching { activeDelegate?.close() }
        activeDelegate = null
    }
}

private data class PlayerErrorDiagnostic(
    val httpStatus: Int?,
    val summary: String,
    val detail: String
)

@OptIn(UnstableApi::class)
private fun extractErrorDiagnostic(error: PlaybackException): PlayerErrorDiagnostic {
    var httpStatus: Int? = null
    var deepestCause: Throwable = error
    var cur: Throwable? = error
    var depth = 0
    while (cur != null && depth < 10) {
        if (cur is HttpDataSource.InvalidResponseCodeException && httpStatus == null) {
            httpStatus = cur.responseCode
        }
        deepestCause = cur
        cur = cur.cause
        depth++
    }
    val causeName = deepestCause.javaClass.simpleName.ifBlank { "Error" }
    val causeMsg = deepestCause.message
        ?.replace(Regex("api_key=[^&\\s]+", RegexOption.IGNORE_CASE), "api_key=***")
        ?.trim()
        ?.take(150)
        .orEmpty()
    val summary = when {
        httpStatus != null -> "HTTP $httpStatus · ${error.errorCodeName}"
        causeName != "ExoPlaybackException" && causeName != "PlaybackException" -> "${error.errorCodeName} ($causeName)"
        else -> error.errorCodeName
    }
    val detail = buildString {
        if (httpStatus != null) append("HTTP $httpStatus · ")
        append(causeName)
        if (causeMsg.isNotBlank() && !causeMsg.equals(causeName, ignoreCase = true)) {
            append(": ")
            append(causeMsg)
        }
    }.take(180)
    return PlayerErrorDiagnostic(httpStatus = httpStatus, summary = summary, detail = detail)
}

private fun launchExternalVideoPlayer(
    context: Context,
    streamUrl: String,
    title: String,
    positionMs: Long
): Boolean {
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(streamUrl), "video/*")
            putExtra("title", title)
            putExtra("position", positionMs.coerceAtLeast(0L).toInt())
            putExtra("from_start", false)
            putExtra("return_result", false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Open video in external player").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format("%d:%02d", mins, secs)
    }
}

private fun resolutionLabelFor(width: Int, height: Int): String {
    return when {
        width >= 3600 || height >= 2000 -> "4K"
        width >= 1800 || height >= 1000 -> "1080p"
        width >= 1200 || height >= 700 -> "720p"
        height > 0 -> "${height}p"
        else -> ""
    }
}

private fun formatAudioCodecLabel(sampleMimeType: String?, codecs: String?): String {
    val mime = sampleMimeType?.lowercase().orEmpty()
    val c = codecs?.lowercase().orEmpty()
    return when {
        mime == MimeTypes.AUDIO_E_AC3_JOC || c.contains("ec+3") || c.contains("atmos") -> "Dolby Atmos"
        mime == MimeTypes.AUDIO_TRUEHD -> "TrueHD"
        mime == MimeTypes.AUDIO_E_AC3 || c.contains("ec-3") -> "Dolby Digital+"
        mime == MimeTypes.AUDIO_AC3 || c.contains("ac-3") -> "Dolby Digital"
        mime == MimeTypes.AUDIO_DTS_X -> "DTS:X"
        mime == MimeTypes.AUDIO_DTS_HD -> "DTS-HD MA"
        mime == MimeTypes.AUDIO_DTS -> "DTS"
        mime == MimeTypes.AUDIO_FLAC -> "FLAC"
        mime == MimeTypes.AUDIO_OPUS -> "Opus"
        mime == MimeTypes.AUDIO_AAC -> "AAC"
        mime.isNotBlank() -> mime.substringAfter("/").uppercase()
        else -> "Audio"
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    jellyfinSession: ServerSession?,
    smbDb: SmbCatalogDatabase,
    initialItem: UnifiedMediaItem,
    nextEpisode: UnifiedMediaItem? = null,
    playbackPreferences: PlaybackPreferences = PlaybackPreferences(),
    onUpdatePreferences: (PlaybackPreferences) -> Unit = {},
    onPlayNext: ((UnifiedMediaItem) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isTv = LocalIsTv.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findActivity() }
    val mainActivity = activity as? MainActivity
    val isInPipMode = !isTv && mainActivity?.isInPipMode == true
    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val scope = rememberCoroutineScope()

    val isOffline = initialItem.origin == MediaOrigin.OFFLINE || !initialItem.localFilePath.isNullOrBlank()
    val isSmb = !isOffline && initialItem.origin == MediaOrigin.SMB

    var jfItem by remember(initialItem.id) { mutableStateOf(initialItem.jellyfinItem) }
    var resolvedLogoUrl by remember(initialItem.id) { mutableStateOf(initialItem.logoUrl) }
    var logoLoadFailed by remember(initialItem.id) { mutableStateOf(false) }

    val directPlayOnly = playbackPreferences.directPlayOnly
    var streamProfile by remember(initialItem.id) { mutableStateOf(StreamProfile.DIRECT) }
    var preferExtensionDecoders by remember(initialItem.id) { mutableStateOf(false) }
    var directEndpointStage by remember(initialItem.id) { mutableIntStateOf(0) }
    var activeDirectEndpointLabel by remember(initialItem.id) { mutableStateOf("Static Stream") }
    var playerErrorDetail by remember(initialItem.id) { mutableStateOf<String?>(null) }
    var activePlaySessionId by remember(initialItem.id) { mutableStateOf<String?>(null) }
    var activeMediaSourceId by remember(initialItem.id) {
        mutableStateOf(initialItem.jellyfinItem?.primaryMediaSource?.id?.takeIf { it.isNotBlank() } ?: initialItem.jellyfinItem?.id)
    }
    var retryCounter by remember(initialItem.id) { mutableIntStateOf(0) }
    var autoRetryCount by remember(initialItem.id) { mutableIntStateOf(0) }
    var selectedServerAudioIndex by remember(initialItem.id) {
        mutableStateOf(
            initialItem.jellyfinItem?.audioStreams?.firstOrNull { it.isDefault }?.index
                ?: initialItem.jellyfinItem?.audioStreams?.firstOrNull()?.index
        )
    }
    var selectedExternalSubIndex by remember(initialItem.id) { mutableStateOf<Int?>(null) }
    var smbExternalSubs by remember(initialItem.id) { mutableStateOf<List<CachedSmbSubtitle>>(emptyList()) }

    LaunchedEffect(directPlayOnly) {
        if (directPlayOnly && streamProfile.isHls) {
            directEndpointStage = 0
            streamProfile = StreamProfile.DIRECT
        }
    }

    // Subtitle sync offset (live, zero-rebuffer), Skip segments, Up Next countdown, Audio Boost & TV Hz
    var subtitleOffsetMs by remember(initialItem.id) { mutableLongStateOf(0L) }
    val subtitleOffsetRef = remember { AtomicLong(0L) }
    LaunchedEffect(subtitleOffsetMs) { subtitleOffsetRef.set(subtitleOffsetMs) }

    var serverSegments by remember(initialItem.id) { mutableStateOf<List<MediaSegmentInfo>>(emptyList()) }
    var autoSkippedIntro by remember(initialItem.id) { mutableStateOf(false) }
    var isPlaybackEnded by remember(initialItem.id) { mutableStateOf(false) }
    var upNextDismissed by remember(initialItem.id) { mutableStateOf(false) }
    var upNextCountdownSec by remember(initialItem.id) { mutableIntStateOf(10) }
    var matchedDisplayHz by remember(initialItem.id) { mutableStateOf<Float?>(null) }
    val audioBoostController = remember { AudioBoostController() }

    // Live ExoPlayer tracks & telemetry
    var embeddedAudioTracks by remember { mutableStateOf<List<EmbeddedTrackOption>>(emptyList()) }
    var embeddedSubtitleTracks by remember { mutableStateOf<List<EmbeddedTrackOption>>(emptyList()) }
    var telemetry by remember(initialItem.id) {
        mutableStateOf(
            LiveMediaTelemetry(
                resolutionTag = initialItem.resolutionLabel.orEmpty(),
                hdrTag = initialItem.hdrLabel.orEmpty(),
                videoCodec = when {
                    isOffline -> "Offline Local · FFmpeg"
                    isSmb -> "SMB Direct · FFmpeg"
                    else -> "Hardware + FFmpeg"
                },
                audioCodec = initialItem.audioLabel.orEmpty()
            )
        )
    }
    var videoWidth by remember { mutableIntStateOf(16) }
    var videoHeight by remember { mutableIntStateOf(9) }

    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var isLandscape by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var showHud by remember { mutableStateOf(true) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    var drawerTab by remember { mutableStateOf<PlayerDrawerTab?>(null) }
    var trackSubTab by remember { mutableIntStateOf(0) } // 0 = Audio, 1 = Subtitles, 2 = Style & Sync
    var showElapsedTime by remember { mutableStateOf(false) }
    var toastLabel by remember { mutableStateOf<String?>(null) }

    val skipBackSeconds = playbackPreferences.skipBackSeconds.coerceIn(5, 60)
    val skipForwardSeconds = playbackPreferences.skipForwardSeconds.coerceIn(5, 60)

    // Sleep timer state
    var sleepOption by remember { mutableStateOf(SleepTimerOption.OFF) }
    var sleepEndMs by remember { mutableLongStateOf(0L) }
    var sleepRemainingMin by remember { mutableIntStateOf(0) }

    // Playback state
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var positionMs by remember(initialItem.id) {
        mutableLongStateOf(
            if (!initialItem.isPlayed && initialItem.playbackPositionSeconds > 10) {
                initialItem.playbackPositionSeconds * 1000L
            } else {
                0L
            }
        )
    }
    var bufferedMs by remember(initialItem.id) { mutableLongStateOf(0L) }
    var durationMs by remember(initialItem.id) { mutableLongStateOf(initialItem.runtimeSeconds * 1000L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }
    var playerError by remember { mutableStateOf<String?>(null) }

    // Volume & Brightness state
    val maxMusicVol = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var volumeFraction by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxMusicVol.toFloat()
        )
    }
    var brightnessLevel by remember { mutableFloatStateOf(0.65f) }
    var showVolumePill by remember { mutableStateOf(false) }
    var showBrightnessPill by remember { mutableStateOf(false) }
    var pillHideTick by remember { mutableIntStateOf(0) }

    // Double-tap seek feedback
    var seekBadgeText by remember { mutableStateOf<String?>(null) }
    var seekBadgeOnLeft by remember { mutableStateOf(false) }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Fill"
    )
    val currentResizeMode = resizeModes[resizeModeIndex].first
    val currentResizeLabel = resizeModes[resizeModeIndex].second

    fun applyVolumeFraction(nextFraction: Float) {
        val clamped = nextFraction.coerceIn(0f, 1f)
        volumeFraction = clamped
        val targetVol = (clamped * maxMusicVol).toInt().coerceIn(0, maxMusicVol)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
        showVolumePill = true
        showBrightnessPill = false
        pillHideTick++
        hudInteractionTick++
    }

    fun applyBrightnessFraction(nextFraction: Float) {
        val clamped = nextFraction.coerceIn(0.05f, 1f)
        brightnessLevel = clamped
        activity?.window?.let { win ->
            val lp = win.attributes
            lp.screenBrightness = clamped
            win.attributes = lp
        }
        showBrightnessPill = true
        showVolumePill = false
        pillHideTick++
        hudInteractionTick++
    }

    BackHandler {
        when {
            drawerTab != null -> drawerTab = null
            isLocked -> {
                showHud = true
                hudInteractionTick++
            }
            isTv && showHud -> {
                showHud = false
            }
            else -> onBack()
        }
    }

    // Keep TV remote focus anchored cleanly between root (HUD hidden) and Play/Pause (HUD shown)
    LaunchedEffect(isTv, showHud, drawerTab, playerError) {
        if (isTv && drawerTab == null && playerError == null) {
            if (showHud) {
                runCatching { playPauseFocusRequester.requestFocus() }
            } else {
                runCatching { rootFocusRequester.requestFocus() }
            }
        }
    }

    // Track PiP availability on MainActivity
    DisposableEffect(mainActivity) {
        mainActivity?.isPlayerActiveForPip = true
        onDispose {
            mainActivity?.isPlayerActiveForPip = false
        }
    }

    // Hide HUD automatically when entering PiP mode
    LaunchedEffect(isInPipMode) {
        if (isInPipMode) {
            showHud = false
            drawerTab = null
            showVolumePill = false
            showBrightnessPill = false
        }
    }

    // Hydrate Jellyfin streams/logo/media segments OR ensure SMB record exists & lazily fetch missing transparent title logo
    LaunchedEffect(initialItem.id) {
        if (!isOffline && !isSmb && jellyfinSession != null && initialItem.jellyfinItem != null) {
            val auth = JellyfinClient.authHeader(jellyfinSession.deviceId, jellyfinSession.accessToken)
            val service = JellyfinClient.createService(jellyfinSession.serverUrl)
            runCatching {
                val full = service.getItemDetail(
                    auth,
                    jellyfinSession.userId,
                    initialItem.jellyfinItem.id
                )
                jfItem = full
                if (resolvedLogoUrl.isBlank()) {
                    resolvedLogoUrl = JellyfinClient.logoUrl(jellyfinSession, full)
                    logoLoadFailed = false
                }
                if (selectedServerAudioIndex == null) {
                    val prefAudio = playbackPreferences.preferredAudioLanguage
                    selectedServerAudioIndex = full.audioStreams.firstOrNull {
                        prefAudio != "auto" && it.language.equals(prefAudio, ignoreCase = true)
                    }?.index
                        ?: full.audioStreams.firstOrNull { it.isDefault }?.index
                        ?: full.audioStreams.firstOrNull()?.index
                }
                if (full.runtimeSeconds > 0) {
                    durationMs = full.runtimeSeconds * 1000L
                }
            }
            // Fetch Jellyfin 10.10+ intro/outro/recap media segments (gracefully ignored on older servers)
            runCatching {
                val segResp = service.getMediaSegments(auth, initialItem.jellyfinItem.id)
                serverSegments = segResp.items
            }
        } else if (isSmb && initialItem.smbShare != null && initialItem.smbRelativePath != null) {
            val existing = smbDb.getMediaById(initialItem.id)
            if (existing == null) {
                val fileName = initialItem.smbRelativePath.substringAfterLast('\\').substringAfterLast('/')
                smbDb.upsertMediaItem(
                    SmbMediaRecord(
                        id = initialItem.id,
                        shareId = initialItem.smbShare.id,
                        relativePath = initialItem.smbRelativePath,
                        fileName = fileName,
                        title = initialItem.name,
                        mediaType = initialItem.type,
                        seriesKey = initialItem.smbSeriesKey,
                        seriesTitle = initialItem.seriesName,
                        seasonNumber = initialItem.seasonNumber,
                        episodeNumber = initialItem.episodeNumber,
                        posterUrl = initialItem.posterUrl.ifBlank { null },
                        backdropUrl = initialItem.backdropUrl.ifBlank { null },
                        logoUrl = initialItem.logoUrl.ifBlank { null }
                    )
                )
            } else if (resolvedLogoUrl.isBlank() && !existing.logoUrl.isNullOrBlank()) {
                resolvedLogoUrl = existing.logoUrl
            }

            // Lazily resolve transparent title logo for already-indexed SMB items missing logo_url
            if (resolvedLogoUrl.isBlank()) {
                val isEp = initialItem.type == "Episode" || !initialItem.seriesName.isNullOrBlank()
                val queryTitle = initialItem.seriesName ?: initialItem.name
                val meta = if (isEp) {
                    OpenMetadataClient.resolveSeries(queryTitle, initialItem.productionYear)
                } else {
                    OpenMetadataClient.resolveMovie(queryTitle, initialItem.productionYear)
                }
                val fetchedLogo = meta?.logoUrl
                if (!fetchedLogo.isNullOrBlank()) {
                    resolvedLogoUrl = fetchedLogo
                    logoLoadFailed = false
                    if (!initialItem.smbSeriesKey.isNullOrBlank()) {
                        smbDb.updateSeriesLogoUrl(initialItem.smbSeriesKey, fetchedLogo)
                    } else {
                        smbDb.updateLogoUrl(initialItem.id, fetchedLogo)
                    }
                }
            }
        }
    }

    // Immersive landscape fullscreen + keep screen awake (skip orientation/brightness overrides on TV)
    DisposableEffect(activity, isLandscape, isInPipMode, isTv) {
        val win = activity?.window
        if (activity != null && win != null && !isInPipMode) {
            if (!isTv) {
                activity.requestedOrientation = if (isLandscape) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
            win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val controller = WindowCompat.getInsetsController(win, win.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {}
    }

    DisposableEffect(isTv) {
        onDispose {
            if (isTv) {
                TvFrameRateMatcher.restoreDefaultMode(activity)
            }
            val win = activity?.window
            if (activity != null && win != null) {
                if (!isTv) {
                    activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    val lp = win.attributes
                    lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    win.attributes = lp
                }
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val controller = WindowCompat.getInsetsController(win, win.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Build All-Codec Media3 ExoPlayer with authenticated Jellyfin HTTP DataSource, OffsetTextRenderer, and FFmpeg fallback
    val exoPlayer = remember(context, preferExtensionDecoders, jellyfinSession?.accessToken, jellyfinSession?.deviceId) {
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildTextRenderers(
                context: Context,
                output: TextOutput,
                outputLooper: Looper,
                extensionRendererMode: Int,
                out: ArrayList<Renderer>
            ) {
                val startIdx = out.size
                super.buildTextRenderers(context, output, outputLooper, extensionRendererMode, out)
                for (i in startIdx until out.size) {
                    out[i] = OffsetTextRenderer(out[i]) { subtitleOffsetRef.get() }
                }
            }
        }
            .setExtensionRendererMode(
                if (preferExtensionDecoders) {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                } else {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                }
            )
            .setEnableDecoderFallback(true)
            .setAllowedVideoJoiningTimeMs(5_000L)

        val streamingOkHttp = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .apply {
                if (jellyfinSession != null) {
                    val targetHost = runCatching { Uri.parse(jellyfinSession.serverUrl).host }.getOrNull()
                    val headers = JellyfinClient.httpHeaders(jellyfinSession)
                    addInterceptor { chain ->
                        val req = chain.request()
                        val shouldAttachAuth = targetHost.isNullOrBlank() ||
                            req.url.host.equals(targetHost, ignoreCase = true)
                        val nextReq = if (shouldAttachAuth) {
                            req.newBuilder().apply {
                                headers.forEach { (k, v) -> header(k, v) }
                            }.build()
                        } else {
                            req
                        }
                        chain.proceed(nextReq)
                    }
                }
            }
            .build()

        val okHttpFactory = OkHttpDataSource.Factory(streamingOkHttp)
            .setUserAgent("ReelFin-Android")
        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
        val mediaSourceFactory = DefaultMediaSourceFactory(
            DefaultDataSource.Factory(context, okHttpFactory),
            extractorsFactory
        )

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 20_000,
                /* maxBufferMs = */ 60_000,
                /* bufferForPlaybackMs = */ 2_500,
                /* bufferForPlaybackAfterRebufferMs = */ 5_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                playWhenReady = true
            }
    }

    // Apply default audio & subtitle language preferences for each item
    LaunchedEffect(exoPlayer, initialItem.id, playbackPreferences.preferredAudioLanguage, playbackPreferences.preferredSubtitleLanguage) {
        val prefAudioIso = LanguageCatalog.toIso2(playbackPreferences.preferredAudioLanguage)
        val prefSubIso = LanguageCatalog.toIso2(playbackPreferences.preferredSubtitleLanguage)
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        if (prefAudioIso != null) {
            builder.setPreferredAudioLanguage(prefAudioIso)
        }
        if (selectedExternalSubIndex == null) {
            if (playbackPreferences.preferredSubtitleLanguage == "off") {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            } else if (prefSubIso != null) {
                builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                builder.setPreferredTextLanguage(prefSubIso)
            }
        }
        exoPlayer.trackSelectionParameters = builder.build()
    }

    // Apply real-time dialogue loudness boost when audio session is ready
    LaunchedEffect(exoPlayer, playbackPreferences.audioBoostDb, isPlaying) {
        audioBoostController.applyBoost(exoPlayer.audioSessionId, playbackPreferences.audioBoostDb)
    }

    // Lifecycle safety: pause cleanly when app goes to background (unless in Picture-in-Picture)
    DisposableEffect(lifecycleOwner, exoPlayer, isInPipMode) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && !isInPipMode) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Load Offline Local File, SMB2/SMB3 stream, OR Jellyfin Direct / Server-Negotiated HLS stream
    val effectiveProfile = if (!isOffline && !isSmb && directPlayOnly) StreamProfile.DIRECT else streamProfile
    val latestDirectPlayOnly by rememberUpdatedState(directPlayOnly)
    val latestEffectiveProfile by rememberUpdatedState(effectiveProfile)
    val latestJfItem by rememberUpdatedState(jfItem ?: initialItem.jellyfinItem)
    val latestSelectedExternalSubIndex by rememberUpdatedState(selectedExternalSubIndex)
    val hlsAudioKey = if (!isOffline && !isSmb && effectiveProfile.isHls) selectedServerAudioIndex else null
    LaunchedEffect(
        initialItem.id,
        effectiveProfile,
        hlsAudioKey,
        selectedExternalSubIndex,
        preferExtensionDecoders,
        directEndpointStage,
        retryCounter
    ) {
        playerError = null
        playerErrorDetail = null
        isBuffering = true
        isPlaybackEnded = false

        val resumeTarget = if (exoPlayer.currentPosition > 2000L) exoPlayer.currentPosition else positionMs

        if (isOffline) {
            val localPath = initialItem.localFilePath
            val videoFile = localPath?.let { File(it) }
            if (videoFile == null || !videoFile.exists()) {
                isBuffering = false
                playerError = "Downloaded video file could not be found on this device."
                return@LaunchedEffect
            }
            val mediaBuilder = MediaItem.Builder().setUri(Uri.fromFile(videoFile))
            val localSubPath = initialItem.localSubtitlePath
            if (!localSubPath.isNullOrBlank()) {
                val subFile = File(localSubPath)
                if (subFile.exists()) {
                    val mime = when (subFile.extension.lowercase()) {
                        "vtt" -> MimeTypes.TEXT_VTT
                        "ass", "ssa" -> MimeTypes.TEXT_SSA
                        else -> MimeTypes.APPLICATION_SUBRIP
                    }
                    val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(subFile))
                        .setMimeType(mime)
                        .setLabel("Downloaded Subtitle")
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                    mediaBuilder.setSubtitleConfigurations(listOf(subConfig))
                }
            }
            exoPlayer.setMediaItem(mediaBuilder.build())
            exoPlayer.prepare()
            if (resumeTarget > 2000L) {
                exoPlayer.seekTo(resumeTarget)
            }
            exoPlayer.setPlaybackSpeed(playbackSpeed)
        } else if (isSmb) {
            val share = initialItem.smbShare
            val relPath = initialItem.smbRelativePath
            if (share == null || relPath.isNullOrBlank()) {
                isBuffering = false
                playerError = "SMB share credentials or file path are missing for this video."
                return@LaunchedEffect
            }

            val cachedSubs = SmbClientManager.findAndCacheSiblingSubtitles(context, share, relPath)
            smbExternalSubs = cachedSubs

            val subConfigs = cachedSubs.mapIndexed { idx, sub ->
                MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(sub.localFile))
                    .setMimeType(sub.mimeType)
                    .setLanguage(sub.language)
                    .setLabel(sub.label)
                    .setSelectionFlags(if (idx == 0) C.SELECTION_FLAG_DEFAULT else 0)
                    .build()
            }

            val virtualUri = Uri.parse("smb://${share.host}/${Uri.encode(relPath)}")
            val mediaItem = MediaItem.Builder()
                .setUri(virtualUri)
                .setSubtitleConfigurations(subConfigs)
                .build()

            val routingFactory = DataSource.Factory {
                SmbAndLocalFileDataSource(share, relPath)
            }
            val mediaSource = DefaultMediaSourceFactory(routingFactory).createMediaSource(mediaItem)

            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            if (resumeTarget > 2000L) {
                exoPlayer.seekTo(resumeTarget)
            }
            exoPlayer.setPlaybackSpeed(playbackSpeed)
        } else {
            val sess = jellyfinSession
            val currentJf = jfItem ?: initialItem.jellyfinItem
            if (sess == null || currentJf == null) {
                isBuffering = false
                playerError = "Jellyfin session unavailable."
                return@LaunchedEffect
            }

            val resolvedUrl: String
            val resolvedSessionId: String?
            val resolvedSourceId: String

            if (effectiveProfile.isHls) {
                val negotiated = withContext(Dispatchers.IO) {
                    JellyfinClient.requestHlsPlayback(
                        session = sess,
                        item = currentJf,
                        maxBitrate = effectiveProfile.bitrate,
                        audioStreamIndex = selectedServerAudioIndex
                    )
                }
                resolvedUrl = negotiated.url
                resolvedSessionId = negotiated.playSessionId
                resolvedSourceId = negotiated.mediaSourceId
            } else {
                resolvedSessionId = null
                resolvedSourceId = currentJf.primaryMediaSource?.id?.takeIf { it.isNotBlank() } ?: currentJf.id
                val candidates = JellyfinClient.directStreamUrls(sess, currentJf)
                val stageIdx = directEndpointStage.coerceIn(0, (candidates.size - 1).coerceAtLeast(0))
                val (stageLabel, stageUrl) = candidates[stageIdx]
                activeDirectEndpointLabel = stageLabel
                resolvedUrl = stageUrl
            }

            activePlaySessionId = resolvedSessionId
            activeMediaSourceId = resolvedSourceId

            val mediaBuilder = MediaItem.Builder().setUri(Uri.parse(resolvedUrl))
            if (effectiveProfile.isHls) {
                mediaBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            val subIndex = selectedExternalSubIndex
            if (subIndex != null) {
                val subTrack = currentJf.subtitleStreams.firstOrNull { it.index == subIndex }
                val subUrl = JellyfinClient.subtitleVttUrl(sess, currentJf, subIndex)
                val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(subUrl))
                    .setMimeType(MimeTypes.TEXT_VTT)
                    .setLanguage(subTrack?.language ?: "en")
                    .setLabel(subTrack?.displayTitle ?: "Subtitles")
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
                mediaBuilder.setSubtitleConfigurations(listOf(subConfig))
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .build()
            }

            exoPlayer.setMediaItem(mediaBuilder.build())
            exoPlayer.prepare()
            if (resumeTarget > 2000L) {
                exoPlayer.seekTo(resumeTarget)
            }
            exoPlayer.setPlaybackSpeed(playbackSpeed)

            runCatching {
                val service = JellyfinClient.createService(sess.serverUrl)
                service.reportPlaybackStart(
                    JellyfinClient.authHeader(sess.deviceId, sess.accessToken),
                    PlaybackProgressPayload(
                        itemId = currentJf.id,
                        mediaSourceId = resolvedSourceId,
                        positionTicks = resumeTarget * 10_000L,
                        isPaused = false,
                        playMethod = if (effectiveProfile.isHls) "Transcode" else "DirectStream",
                        playSessionId = resolvedSessionId
                    )
                )
            }
        }
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    // Auto-hide HUD after 3.8s of inactivity while playing
    LaunchedEffect(showHud, isPlaying, drawerTab, hudInteractionTick, isScrubbing) {
        if (showHud && isPlaying && drawerTab == null && !isScrubbing) {
            delay(3800)
            showHud = false
        }
    }

    // Auto-hide transient seek badge, toast, and gesture pills
    LaunchedEffect(seekBadgeText) {
        if (seekBadgeText != null) {
            delay(850)
            seekBadgeText = null
        }
    }

    LaunchedEffect(toastLabel) {
        if (toastLabel != null) {
            delay(1400)
            toastLabel = null
        }
    }

    LaunchedEffect(pillHideTick) {
        if (showVolumePill || showBrightnessPill) {
            delay(1500)
            showVolumePill = false
            showBrightnessPill = false
        }
    }

    // Sleep timer countdown ticker
    LaunchedEffect(sleepOption, sleepEndMs) {
        if (sleepOption == SleepTimerOption.OFF || sleepOption.endOfVideo) {
            sleepRemainingMin = 0
            return@LaunchedEffect
        }
        while (sleepEndMs > 0L) {
            val leftMs = sleepEndMs - System.currentTimeMillis()
            if (leftMs <= 0L) {
                exoPlayer.pause()
                sleepOption = SleepTimerOption.OFF
                sleepEndMs = 0L
                sleepRemainingMin = 0
                toastLabel = "Sleep timer paused playback"
                break
            }
            sleepRemainingMin = ((leftMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
            delay(5_000)
        }
    }

    // Live 400ms scrubber updater + 10s Jellyfin OR local SMB watch progress saving
    LaunchedEffect(exoPlayer, initialItem.id) {
        var ticks = 0
        while (true) {
            delay(400)
            if (!isScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            isPlaying = exoPlayer.isPlaying
            mainActivity?.isPlayerActiveForPip = exoPlayer.isPlaying
            // Keep volume pill synced with physical hardware volume buttons
            volumeFraction = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxMusicVol.toFloat()

            ticks++
            if (ticks >= 25 && exoPlayer.currentPosition > 0L) {
                ticks = 0
                val curPos = exoPlayer.currentPosition
                val curDur = exoPlayer.duration.coerceAtLeast(durationMs)
                if (isOffline) {
                    OfflineDownloadManager.updateOfflinePosition(context, initialItem.id, curPos, curDur)
                } else if (isSmb) {
                    launch(Dispatchers.IO) {
                        smbDb.updatePlaybackProgress(initialItem.id, curPos, curDur)
                    }
                } else if (jellyfinSession != null && jfItem != null) {
                    val currentJf = jfItem!!
                    runCatching {
                        val service = JellyfinClient.createService(jellyfinSession.serverUrl)
                        service.reportPlaybackProgress(
                            JellyfinClient.authHeader(jellyfinSession.deviceId, jellyfinSession.accessToken),
                            PlaybackProgressPayload(
                                itemId = currentJf.id,
                                mediaSourceId = activeMediaSourceId ?: currentJf.primaryMediaSource?.id?.takeIf { it.isNotBlank() } ?: currentJf.id,
                                positionTicks = curPos * 10_000L,
                                isPaused = !exoPlayer.isPlaying,
                                playMethod = if (effectiveProfile.isHls) "Transcode" else "DirectStream",
                                playSessionId = activePlaySessionId
                            )
                        )
                    }
                }
            }
        }
    }

    // Track inspection + video size + automatic codec fallback + End-of-Video sleep timer listener
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playerError = null
                    autoRetryCount = 0
                    isPlaybackEnded = false
                    if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
                } else if (playbackState == Player.STATE_ENDED) {
                    isPlaybackEnded = true
                    if (sleepOption.endOfVideo) {
                        exoPlayer.pause()
                        sleepOption = SleepTimerOption.OFF
                    }
                    if (isTv) {
                        scope.launch(Dispatchers.IO) {
                            TvWatchNextManager.removeFromWatchNext(context, initialItem.id)
                        }
                    }
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                    mainActivity?.activeVideoWidth = videoSize.width
                    mainActivity?.activeVideoHeight = videoSize.height
                    val tag = resolutionLabelFor(videoSize.width, videoSize.height)
                    telemetry = telemetry.copy(
                        resolutionTag = tag.ifBlank { telemetry.resolutionTag },
                        dimensionsText = "${videoSize.width} × ${videoSize.height}"
                    )
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val audioList = mutableListOf<EmbeddedTrackOption>()
                val subList = mutableListOf<EmbeddedTrackOption>()
                var vCodec = telemetry.videoCodec
                var vRes = telemetry.resolutionTag
                var vDims = telemetry.dimensionsText
                var vHdr = telemetry.hdrTag
                var vFps = telemetry.frameRate
                var vBitrate = telemetry.videoBitrate
                var aCodec = ""
                var aChannels = ""
                var activeSubLabel = "Off"
                var hasAnyAudioGroup = false
                var hasAnySupportedAudio = false

                for (group in tracks.groups) {
                    when (group.type) {
                        C.TRACK_TYPE_VIDEO -> {
                            for (i in 0 until group.length) {
                                if (group.isTrackSelected(i)) {
                                    val fmt = group.getTrackFormat(i)
                                    val rawMime = fmt.sampleMimeType?.substringAfter("/")?.uppercase() ?: "VIDEO"
                                    val rawCodecs = fmt.codecs?.lowercase().orEmpty()
                                    vCodec = when {
                                        fmt.sampleMimeType == MimeTypes.VIDEO_DOLBY_VISION || rawCodecs.startsWith("dvhe") || rawCodecs.startsWith("dvh1") -> "Dolby Vision (HEVC)"
                                        rawMime.contains("HEVC") || rawMime.contains("H265") -> "HEVC (H.265)"
                                        rawMime.contains("AVC") || rawMime.contains("H264") -> "AVC (H.264)"
                                        rawMime.contains("AV01") -> "AV1"
                                        rawMime.contains("VP9") -> "VP9"
                                        else -> rawMime
                                    }
                                    val detectedHdr = when {
                                        fmt.sampleMimeType == MimeTypes.VIDEO_DOLBY_VISION || rawCodecs.startsWith("dvhe") || rawCodecs.startsWith("dvh1") -> "Dolby Vision"
                                        fmt.colorInfo?.colorTransfer == C.COLOR_TRANSFER_ST2084 -> "HDR10"
                                        fmt.colorInfo?.colorTransfer == C.COLOR_TRANSFER_HLG -> "HLG"
                                        else -> ""
                                    }
                                    if (detectedHdr.isNotBlank()) {
                                        vHdr = detectedHdr
                                    }
                                    if (fmt.width > 0 && fmt.height > 0) {
                                        vDims = "${fmt.width} × ${fmt.height}"
                                        vRes = resolutionLabelFor(fmt.width, fmt.height)
                                    }
                                    if (fmt.frameRate > 0f) {
                                        vFps = String.format("%.2f fps", fmt.frameRate)
                                        if (isTv && playbackPreferences.tvAutoFrameRate && matchedDisplayHz == null && fmt.frameRate > 15f) {
                                            val detectedFps = fmt.frameRate
                                            scope.launch(Dispatchers.Main) {
                                                val appliedHz = TvFrameRateMatcher.matchFrameRate(activity, detectedFps)
                                                if (appliedHz != null) {
                                                    matchedDisplayHz = appliedHz
                                                    toastLabel = String.format("Display matched: %.2f Hz", appliedHz)
                                                }
                                            }
                                        }
                                    }
                                    if (fmt.bitrate > 0) {
                                        vBitrate = String.format("%.1f Mbps", fmt.bitrate / 1_000_000f)
                                    }
                                }
                            }
                        }

                        C.TRACK_TYPE_AUDIO -> {
                            hasAnyAudioGroup = true
                            for (i in 0 until group.length) {
                                val supported = group.isTrackSupported(i)
                                if (supported) hasAnySupportedAudio = true
                                val fmt = group.getTrackFormat(i)
                                val lang = fmt.language?.uppercase() ?: "Original"
                                val codec = formatAudioCodecLabel(fmt.sampleMimeType, fmt.codecs)
                                val ch = when (fmt.channelCount) {
                                    8 -> "7.1"
                                    6 -> "5.1"
                                    2 -> "Stereo"
                                    1 -> "Mono"
                                    else -> ""
                                }
                                val title = listOf(fmt.label ?: lang, codec, ch)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                if (group.isTrackSelected(i)) {
                                    aCodec = codec
                                    aChannels = ch
                                }
                                if (supported) {
                                    audioList.add(
                                        EmbeddedTrackOption(
                                            group = group,
                                            trackIndex = i,
                                            label = title,
                                            selected = group.isTrackSelected(i)
                                        )
                                    )
                                }
                            }
                        }

                        C.TRACK_TYPE_TEXT -> {
                            for (i in 0 until group.length) {
                                if (group.isTrackSupported(i)) {
                                    val fmt = group.getTrackFormat(i)
                                    val label = fmt.label ?: fmt.language?.uppercase() ?: "Subtitle ${subList.size + 1}"
                                    val selected = group.isTrackSelected(i)
                                    if (selected) activeSubLabel = label
                                    subList.add(
                                        EmbeddedTrackOption(
                                            group = group,
                                            trackIndex = i,
                                            label = label,
                                            selected = selected
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                embeddedAudioTracks = audioList
                embeddedSubtitleTracks = subList
                val finalRes = vRes.ifBlank { initialItem.resolutionLabel.orEmpty() }
                val finalHdr = vHdr.ifBlank { initialItem.hdrLabel.orEmpty() }
                val finalAudioBadge = when {
                    aCodec.equals("Dolby Atmos", true) || aCodec.equals("DTS:X", true) || aCodec.equals("DTS-HD MA", true) -> aCodec
                    aCodec.isNotBlank() && (aChannels == "5.1" || aChannels == "7.1") -> "$aCodec $aChannels"
                    aCodec.isNotBlank() -> aCodec
                    else -> initialItem.audioLabel.orEmpty()
                }
                telemetry = LiveMediaTelemetry(
                    resolutionTag = finalRes,
                    dimensionsText = vDims,
                    hdrTag = finalHdr,
                    videoCodec = vCodec,
                    frameRate = vFps,
                    videoBitrate = vBitrate,
                    audioCodec = aCodec.ifBlank { initialItem.audioLabel.orEmpty() },
                    audioChannels = aChannels,
                    activeSubtitle = activeSubLabel
                )

                // Persist real Media3-detected resolution, HDR/Dolby Vision, and Dolby/DTS audio badges for SMB library cards
                if (isSmb && (finalRes.isNotBlank() || finalHdr.isNotBlank() || finalAudioBadge.isNotBlank())) {
                    scope.launch(Dispatchers.IO) {
                        smbDb.updateTechSpecs(
                            itemId = initialItem.id,
                            resolution = finalRes.takeIf { it.isNotBlank() },
                            hdrFormat = finalHdr.takeIf { it.isNotBlank() },
                            audioFormat = finalAudioBadge.takeIf { it.isNotBlank() }
                        )
                    }
                }

                if (hasAnyAudioGroup && !hasAnySupportedAudio) {
                    if (!preferExtensionDecoders) {
                        // Prefer on-device FFmpeg audio decoding first before ever asking Jellyfin to transcode
                        preferExtensionDecoders = true
                        toastLabel = "Switched to FFmpeg audio decoder"
                    } else if (!isOffline && !isSmb && !latestDirectPlayOnly && streamProfile == StreamProfile.DIRECT) {
                        streamProfile = StreamProfile.HLS_1080
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val diag = extractErrorDiagnostic(error)
                val curDirectPlayOnly = latestDirectPlayOnly
                val curEffectiveProfile = latestEffectiveProfile
                val curJf = latestJfItem
                val isDecoderIssue = error.errorCode in setOf(
                    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                    PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                    PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                    PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED
                )

                // If an external Jellyfin VTT subtitle failed, detach it and retry the video stream cleanly
                if (!isOffline && !isSmb && latestSelectedExternalSubIndex != null) {
                    selectedExternalSubIndex = null
                    toastLabel = "Subtitle stream failed — retrying video"
                    return
                }

                if (isDecoderIssue && !preferExtensionDecoders) {
                    // Automatically switch to FFmpeg software fallback for maximum codec compatibility
                    preferExtensionDecoders = true
                    toastLabel = "Switched to FFmpeg compatibility mode"
                    return
                }

                if (!isOffline && !isSmb && (streamProfile == StreamProfile.DIRECT || curDirectPlayOnly)) {
                    val candidates = if (jellyfinSession != null && curJf != null) {
                        JellyfinClient.directStreamUrls(jellyfinSession, curJf)
                    } else {
                        emptyList()
                    }
                    if (directEndpointStage + 1 < candidates.size) {
                        val nextStage = directEndpointStage + 1
                        val nextLabel = candidates[nextStage].first
                        directEndpointStage = nextStage
                        autoRetryCount = 0
                        toastLabel = "Trying $nextLabel (${nextStage + 1}/${candidates.size})..."
                        return
                    }
                    if (!curDirectPlayOnly && streamProfile == StreamProfile.DIRECT) {
                        streamProfile = StreamProfile.HLS_1080
                        toastLabel = "Switching to Jellyfin HLS transcode..."
                        return
                    }
                    if (curDirectPlayOnly && !preferExtensionDecoders) {
                        preferExtensionDecoders = true
                        directEndpointStage = 0
                        toastLabel = "Switched to FFmpeg mode (Direct Play)"
                        return
                    }
                }

                if (!isOffline && autoRetryCount < 2) {
                    autoRetryCount++
                    toastLabel = "Reconnecting stream (${autoRetryCount}/2)..."
                    scope.launch {
                        delay(800L * autoRetryCount)
                        retryCounter++
                    }
                    return
                }

                isBuffering = false
                playerErrorDetail = if (!isOffline && !isSmb && !curEffectiveProfile.isHls) {
                    "Endpoint: $activeDirectEndpointLabel · ${diag.detail}"
                } else {
                    diag.detail
                }
                playerError = when {
                    isOffline -> "Offline file playback error (${diag.summary}). Tap FFmpeg Mode or re-download."
                    isSmb -> "SMB stream error (${diag.summary}). Check Wi-Fi or tap Retry / FFmpeg Mode below."
                    curDirectPlayOnly -> "Direct Play interrupted (${diag.summary}). Try Retry or External Player below."
                    curEffectiveProfile.isHls -> "Jellyfin transcoding failed (${diag.summary}). Tap Direct Play, FFmpeg Mode, or External Player below."
                    else -> "Playback interrupted (${diag.summary}). Tap Retry, FFmpeg Mode, or External Player below."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val finalPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val finalDur = exoPlayer.duration.coerceAtLeast(durationMs)
            val stopSessionId = activePlaySessionId
            val stopSourceId = activeMediaSourceId
            val wasTranscoding = latestEffectiveProfile.isHls
            audioBoostController.release()
            if (isTv) {
                TvFrameRateMatcher.restoreDefaultMode(activity)
            }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            scope.launch(Dispatchers.IO) {
                if (isTv && finalDur > 0L && finalPos.toDouble() / finalDur.toDouble() >= 0.92) {
                    TvWatchNextManager.removeFromWatchNext(context, initialItem.id)
                }
                if (isOffline) {
                    if (finalPos > 2000L) {
                        OfflineDownloadManager.updateOfflinePosition(context, initialItem.id, finalPos, finalDur)
                    }
                } else if (isSmb) {
                    if (finalPos > 2000L) {
                        smbDb.updatePlaybackProgress(initialItem.id, finalPos, finalDur)
                    }
                } else if (jellyfinSession != null && jfItem != null) {
                    val currentJf = jfItem!!
                    runCatching {
                        val service = JellyfinClient.createService(jellyfinSession.serverUrl)
                        service.reportPlaybackStopped(
                            JellyfinClient.authHeader(jellyfinSession.deviceId, jellyfinSession.accessToken),
                            PlaybackProgressPayload(
                                itemId = currentJf.id,
                                mediaSourceId = stopSourceId ?: currentJf.primaryMediaSource?.id?.takeIf { it.isNotBlank() } ?: currentJf.id,
                                positionTicks = finalPos * 10_000L,
                                isPaused = true,
                                playMethod = if (wasTranscoding) "Transcode" else "DirectStream",
                                playSessionId = stopSessionId
                            )
                        )
                    }
                }
            }
        }
    }

    val displayedPos = if (isScrubbing) scrubPositionMs else positionMs
    val remainingMs = (durationMs - displayedPos).coerceAtLeast(0L)
    val chapters = jfItem?.chapters.orEmpty()
    val skipSegments = remember(serverSegments, chapters, durationMs) {
        SegmentResolver.resolve(serverSegments, chapters, durationMs)
    }
    val activeSkipSegment = remember(skipSegments, displayedPos) {
        skipSegments.firstOrNull { seg -> displayedPos in seg.startMs..(seg.endMs - 1_000L) }
    }

    LaunchedEffect(activeSkipSegment, playbackPreferences.autoSkipIntro, autoSkippedIntro) {
        val seg = activeSkipSegment
        if (seg != null && seg.type == SkipSegmentType.INTRO && playbackPreferences.autoSkipIntro && !autoSkippedIntro) {
            autoSkippedIntro = true
            exoPlayer.seekTo(seg.endMs)
            positionMs = seg.endMs
            toastLabel = "Skipped Intro"
        }
    }

    val showUpNext = !isInPipMode && nextEpisode != null && onPlayNext != null && !upNextDismissed && (
        isPlaybackEnded ||
            (durationMs > 60_000L && remainingMs in 1L..15_000L) ||
            activeSkipSegment?.type == SkipSegmentType.OUTRO
        )

    LaunchedEffect(showUpNext, playbackPreferences.autoPlayNextEpisode, initialItem.id) {
        if (showUpNext && playbackPreferences.autoPlayNextEpisode) {
            upNextCountdownSec = 10
            while (upNextCountdownSec > 0) {
                delay(1_000L)
                upNextCountdownSec--
            }
            nextEpisode?.let { onPlayNext?.invoke(it) }
        } else {
            upNextCountdownSec = 10
        }
    }

    val hasActiveSub = selectedExternalSubIndex != null || embeddedSubtitleTracks.any { it.selected }
    val qualityBadgeText = remember(telemetry.resolutionTag, telemetry.hdrTag, isOffline, isSmb, effectiveProfile, directPlayOnly) {
        val res = telemetry.resolutionTag.ifBlank { if (isSmb || isOffline) "HD" else "AUTO" }
        val hdrShort = when (telemetry.hdrTag) {
            "Dolby Vision" -> "DV"
            "" -> null
            else -> telemetry.hdrTag
        }
        val left = listOfNotNull(res, hdrShort).joinToString(" ")
        val mode = when {
            isOffline -> "OFFLINE"
            isSmb -> "DIRECT"
            directPlayOnly -> "DIRECT ONLY"
            else -> effectiveProfile.shortLabel
        }
        "$left  |  $mode"
    }

    fun seekByDelta(deltaMs: Long) {
        val target = (exoPlayer.currentPosition + deltaMs)
            .coerceIn(0L, durationMs.coerceAtLeast(1L))
        exoPlayer.seekTo(target)
        positionMs = target
        seekBadgeOnLeft = deltaMs < 0L
        seekBadgeText = if (deltaMs < 0L) "-${skipBackSeconds}s" else "+${skipForwardSeconds}s"
        hudInteractionTick++
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.MediaPlayPause, Key.Spacebar -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        showHud = true
                        hudInteractionTick++
                        true
                    }
                    Key.MediaPlay -> {
                        exoPlayer.play()
                        showHud = true
                        hudInteractionTick++
                        true
                    }
                    Key.MediaPause -> {
                        exoPlayer.pause()
                        showHud = true
                        hudInteractionTick++
                        true
                    }
                    Key.MediaRewind -> {
                        seekByDelta(-skipBackSeconds * 1000L)
                        true
                    }
                    Key.MediaFastForward -> {
                        seekByDelta(skipForwardSeconds * 1000L)
                        true
                    }
                    Key.MediaNext -> {
                        val next = nextEpisode
                        if (next != null && onPlayNext != null) {
                            onPlayNext(next)
                            true
                        } else {
                            false
                        }
                    }
                    Key.Menu, Key.Info -> {
                        if (drawerTab == null) {
                            showHud = true
                            hudInteractionTick++
                            true
                        } else {
                            false
                        }
                    }
                    Key.DirectionCenter, Key.Enter -> {
                        if (!showHud && drawerTab == null && playerError == null) {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            showHud = true
                            hudInteractionTick++
                            true
                        } else {
                            false
                        }
                    }
                    Key.DirectionLeft -> {
                        if (!showHud && drawerTab == null && playerError == null) {
                            seekByDelta(-skipBackSeconds * 1000L)
                            true
                        } else {
                            hudInteractionTick++
                            false
                        }
                    }
                    Key.DirectionRight -> {
                        if (!showHud && drawerTab == null && playerError == null) {
                            seekByDelta(skipForwardSeconds * 1000L)
                            true
                        } else {
                            hudInteractionTick++
                            false
                        }
                    }
                    Key.DirectionUp, Key.DirectionDown -> {
                        if (!showHud && drawerTab == null && playerError == null) {
                            showHud = true
                            hudInteractionTick++
                            true
                        } else {
                            hudInteractionTick++
                            false
                        }
                    }
                    Key.Escape -> {
                        when {
                            drawerTab != null -> drawerTab = null
                            isTv && showHud -> showHud = false
                            else -> onBack()
                        }
                        true
                    }
                    else -> false
                }
            }
    ) {
        // Video Surface with live Subtitle Styling applied via SubtitleStyleHelper
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = currentResizeMode
                    SubtitleStyleHelper.applyStyle(subtitleView, playbackPreferences)
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                view.resizeMode = currentResizeMode
                SubtitleStyleHelper.applyStyle(view.subtitleView, playbackPreferences)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Fullscreen Touch Gesture Layer (phones & tablets only; TV uses hardware remote D-pad)
        if (!isInPipMode && !isTv) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked, drawerTab, skipBackSeconds, skipForwardSeconds) {
                        detectTapGestures(
                            onTap = {
                                if (drawerTab != null) {
                                    drawerTab = null
                                } else {
                                    showHud = !showHud
                                    hudInteractionTick++
                                }
                            },
                            onDoubleTap = { offset ->
                                if (!isLocked && drawerTab == null) {
                                    val isLeft = offset.x < size.width / 2f
                                    val deltaMs = if (isLeft) -skipBackSeconds * 1000L else skipForwardSeconds * 1000L
                                    seekByDelta(deltaMs)
                                }
                            }
                        )
                    }
                    .pointerInput(isLocked, drawerTab) {
                        var dragStartX = 0f
                        detectVerticalDragGestures(
                            onDragStart = { offset -> dragStartX = offset.x },
                            onVerticalDrag = { _, dragAmount ->
                                if (isLocked || drawerTab != null) return@detectVerticalDragGestures
                                val delta = -dragAmount / (size.height * 0.62f)
                                if (dragStartX < size.width / 2f) {
                                    applyBrightnessFraction(brightnessLevel + delta)
                                } else {
                                    applyVolumeFraction(volumeFraction + delta)
                                }
                            }
                        )
                    }
            )
        }

        // Buffering Indicator
        if (isBuffering && playerError == null && !isInPipMode) {
            CircularProgressIndicator(
                color = CinemaAmber,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(44.dp)
                    .align(Alignment.Center)
            )
        }

        // Double-Tap Seek Feedback Badge (-10s / +30s)
        AnimatedVisibility(
            visible = seekBadgeText != null && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (seekBadgeOnLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 64.dp)
        ) {
            Surface(
                color = GlassSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (seekBadgeOnLeft) Icons.Default.Replay10 else Icons.Default.Forward30,
                        contentDescription = null,
                        tint = CinemaAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = seekBadgeText ?: "",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Brief Floating Toast (Fit / Zoom / Fill / Sleep Timer)
        AnimatedVisibility(
            visible = toastLabel != null && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp)
        ) {
            Surface(
                color = GlassSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Text(
                    text = toastLabel ?: "",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }

        // Left-Edge Vertical Brightness Pill (shown on mobile left swipe)
        AnimatedVisibility(
            visible = !isTv && showBrightnessPill && !isInPipMode && !isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp)
        ) {
            SideVerticalSliderPill(
                icon = Icons.Default.Brightness6,
                fraction = brightnessLevel,
                onDragFraction = { applyBrightnessFraction(it) }
            )
        }

        // Right-Edge Vertical Volume Pill (mobile touch devices only; TV uses physical TV remote volume)
        AnimatedVisibility(
            visible = !isTv && (showVolumePill || (showHud && !isLocked && drawerTab == null)) && !isInPipMode && playerError == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp)
        ) {
            SideVerticalSliderPill(
                icon = if (volumeFraction <= 0.01f) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                fraction = volumeFraction,
                onDragFraction = { applyVolumeFraction(it) }
            )
        }

        // Skip Intro / Skip Recap / Skip Credits Pill
        AnimatedVisibility(
            visible = activeSkipSegment != null && !showUpNext && !isLocked && drawerTab == null && !isInPipMode && playerError == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = if (showHud) 122.dp else 44.dp)
        ) {
            val seg = activeSkipSegment
            if (seg != null) {
                Surface(
                    color = GlassSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, CinemaAmber.copy(alpha = 0.72f)),
                    modifier = Modifier.bouncyClickable(
                        scaleDown = 0.94f,
                        focusShape = RoundedCornerShape(14.dp),
                        focusScale = 1.06f
                    ) {
                        exoPlayer.seekTo(seg.endMs)
                        positionMs = seg.endMs
                        toastLabel = seg.type.buttonLabel
                        hudInteractionTick++
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = seg.type.buttonLabel,
                            tint = CinemaAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = seg.type.buttonLabel,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Auto-Play Next Episode Countdown Frosted Card
        AnimatedVisibility(
            visible = showUpNext && !isLocked && drawerTab == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = if (showHud) 118.dp else 36.dp)
        ) {
            val next = nextEpisode
            if (next != null) {
                Surface(
                    color = GlassSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.widthIn(min = 280.dp, max = 360.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val thumbUrl = next.backdropUrl.ifBlank { next.posterUrl }
                            if (thumbUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(thumbUrl).crossfade(true).build(),
                                    contentDescription = next.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(86.dp)
                                        .height(50.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                val epBadge = if (next.seasonNumber != null && next.episodeNumber != null) {
                                    "UP NEXT · S${next.seasonNumber} E${next.episodeNumber}"
                                } else {
                                    "UP NEXT"
                                }
                                Text(
                                    text = epBadge,
                                    color = CinemaAmber,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                )
                                Text(
                                    text = next.name,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (playbackPreferences.autoPlayNextEpisode) {
                                    Text(
                                        text = "Playing in ${upNextCountdownSec}s",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        if (playbackPreferences.autoPlayNextEpisode) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { ((10 - upNextCountdownSec) / 10f).coerceIn(0f, 1f) },
                                color = CinemaAmber,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onPlayNext?.invoke(next) },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play Now", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Surface(
                                color = CarbonElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.bouncyClickable(
                                    scaleDown = 0.94f,
                                    focusShape = RoundedCornerShape(10.dp),
                                    focusScale = 1.04f
                                ) {
                                    upNextDismissed = true
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = TextSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cancel", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cinema Overlay HUD (Reference Minimalist Layout + Cinema Amber Accent)
        AnimatedVisibility(
            visible = showHud && playerError == null && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = GlassSurface,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(20.dp)
                            .bouncyClickable {
                                isLocked = false
                                hudInteractionTick++
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.LockOpen, contentDescription = "Unlock", tint = CinemaAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Unlock Screen", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    // TOP BAR: Back Chevron + Transparent Title Logo + Minimal Utility Icons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            MinimalHudIconButton(
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Back",
                                iconSize = 30.dp,
                                onClick = onBack
                            )
                            Spacer(Modifier.width(10.dp))

                            if (resolvedLogoUrl.isNotBlank() && !logoLoadFailed) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(resolvedLogoUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = initialItem.seriesName ?: initialItem.name,
                                        contentScale = ContentScale.Fit,
                                        onError = { logoLoadFailed = true },
                                        modifier = Modifier
                                            .heightIn(max = 48.dp)
                                            .widthIn(max = 175.dp)
                                    )
                                    if (initialItem.seasonNumber != null && initialItem.episodeNumber != null) {
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "S${initialItem.seasonNumber} E${initialItem.episodeNumber}",
                                            color = TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else {
                                Column {
                                    Text(
                                        text = if (!initialItem.seriesName.isNullOrBlank()) {
                                            initialItem.seriesName
                                        } else {
                                            initialItem.name
                                        },
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!initialItem.seriesName.isNullOrBlank() || (initialItem.seasonNumber != null && initialItem.episodeNumber != null)) {
                                        val subTitle = listOfNotNull(
                                            if (initialItem.seasonNumber != null && initialItem.episodeNumber != null) {
                                                "S${initialItem.seasonNumber} E${initialItem.episodeNumber}"
                                            } else null,
                                            if (!initialItem.seriesName.isNullOrBlank()) initialItem.name else null
                                        ).joinToString(" · ")
                                        if (subTitle.isNotBlank()) {
                                            Text(
                                                text = subTitle,
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isTv) {
                                MinimalHudIconButton(
                                    icon = Icons.Default.Lock,
                                    contentDescription = "Lock screen",
                                    onClick = {
                                        isLocked = true
                                        hudInteractionTick++
                                    }
                                )
                                MinimalHudIconButton(
                                    icon = Icons.Default.ScreenRotation,
                                    contentDescription = "Rotate orientation",
                                    onClick = {
                                        isLandscape = !isLandscape
                                        hudInteractionTick++
                                    }
                                )
                                MinimalHudIconButton(
                                    icon = Icons.Default.PictureInPictureAlt,
                                    contentDescription = "Picture-in-Picture",
                                    onClick = {
                                        mainActivity?.enterPlayerPipMode(videoWidth, videoHeight)
                                    }
                                )
                            }
                            MinimalHudIconButton(
                                icon = Icons.Default.Fullscreen,
                                contentDescription = "Aspect ratio $currentResizeLabel",
                                onClick = {
                                    resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                                    toastLabel = "Aspect: ${resizeModes[resizeModeIndex].second}"
                                    hudInteractionTick++
                                }
                            )
                        }
                    }

                    // CENTER MINIMAL TRANSPORT CONTROLS: -10s  |  Pause/Play  |  +30s
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(42.dp)
                    ) {
                        MinimalHudIconButton(
                            icon = Icons.Default.Replay10,
                            contentDescription = "Rewind $skipBackSeconds seconds",
                            iconSize = 36.dp,
                            hitSize = 56.dp,
                            onClick = {
                                seekByDelta(-skipBackSeconds * 1000L)
                            }
                        )

                        MinimalHudIconButton(
                            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            iconSize = 54.dp,
                            hitSize = 72.dp,
                            modifier = Modifier.focusRequester(playPauseFocusRequester),
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                hudInteractionTick++
                            }
                        )

                        MinimalHudIconButton(
                            icon = Icons.Default.Forward30,
                            contentDescription = "Forward $skipForwardSeconds seconds",
                            iconSize = 36.dp,
                            hitSize = 56.dp,
                            onClick = {
                                seekByDelta(skipForwardSeconds * 1000L)
                            }
                        )
                    }

                    // BOTTOM SCRUBBER & ACTION ICON BAR
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                                )
                            )
                            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 14.dp)
                    ) {
                        // Row 1: Custom Cinema Scrubber + Time Readout on Right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CinemaSeekBar(
                                positionMs = displayedPos,
                                bufferedMs = bufferedMs,
                                durationMs = durationMs,
                                onScrub = { nextMs ->
                                    isScrubbing = true
                                    scrubPositionMs = nextMs
                                    hudInteractionTick++
                                },
                                onScrubEnd = { finalMs ->
                                    exoPlayer.seekTo(finalMs)
                                    positionMs = finalMs
                                    isScrubbing = false
                                    hudInteractionTick++
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = if (showElapsedTime) {
                                    "${formatDurationMs(displayedPos)} / ${formatDurationMs(durationMs)}"
                                } else {
                                    formatDurationMs(remainingMs)
                                },
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        showElapsedTime = !showElapsedTime
                                        hudInteractionTick++
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        // Row 2: Left (Settings, Speed, Sleep) | Right (4K | DIRECT >, Audio/Subs, Media Info)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MinimalHudIconButton(
                                    icon = Icons.Default.Settings,
                                    contentDescription = "Playback settings and quality",
                                    tint = if (streamProfile != StreamProfile.DIRECT) CinemaAmber else Color.White,
                                    onClick = { drawerTab = PlayerDrawerTab.SETTINGS }
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .bouncyClickable(scaleDown = 0.9f) {
                                            drawerTab = PlayerDrawerTab.SPEED
                                        }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = "Playback speed",
                                        tint = if (playbackSpeed != 1f) CinemaAmber else Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    if (playbackSpeed != 1f) {
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${playbackSpeed}x",
                                            color = CinemaAmber,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .bouncyClickable(scaleDown = 0.9f) {
                                            drawerTab = PlayerDrawerTab.SLEEP
                                        }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bedtime,
                                        contentDescription = "Sleep timer",
                                        tint = if (sleepOption != SleepTimerOption.OFF) CinemaAmber else Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    if (sleepOption != SleepTimerOption.OFF) {
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (sleepOption.endOfVideo) "EoV" else "${sleepRemainingMin}m",
                                            color = CinemaAmber,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Live Quality | Direct badge (matching reference screenshot)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .bouncyClickable(scaleDown = 0.94f) {
                                            drawerTab = if (isSmb) PlayerDrawerTab.INFO else PlayerDrawerTab.SETTINGS
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = qualityBadgeText,
                                        color = Color.White.copy(alpha = 0.92f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Stream info",
                                        tint = CinemaAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                // Unified Audio & Subtitles Switcher
                                MinimalHudIconButton(
                                    icon = Icons.Default.Subtitles,
                                    contentDescription = "Audio and subtitles",
                                    tint = if (hasActiveSub) CinemaAmber else Color.White,
                                    onClick = { drawerTab = PlayerDrawerTab.TRACKS }
                                )

                                // Media Info Panel
                                MinimalHudIconButton(
                                    icon = Icons.Default.Info,
                                    contentDescription = "Media info",
                                    onClick = { drawerTab = PlayerDrawerTab.INFO }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Error overlay with Direct Play, FFmpeg Mode, and External Player recovery options
        if (playerError != null && !isInPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 520.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Playback Interrupted", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(playerError!!, color = TextSecondary, fontSize = 13.sp)
                        if (!playerErrorDetail.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianBg.copy(alpha = 0.78f))
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = playerErrorDetail!!,
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    autoRetryCount = 0
                                    directEndpointStage = 0
                                    playerError = null
                                    playerErrorDetail = null
                                    retryCounter++
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Retry", fontWeight = FontWeight.SemiBold)
                            }
                            if (!isOffline && !isSmb && effectiveProfile.isHls) {
                                TextButton(onClick = {
                                    autoRetryCount = 0
                                    directEndpointStage = 0
                                    playerError = null
                                    playerErrorDetail = null
                                    streamProfile = StreamProfile.DIRECT
                                }) {
                                    Text("Direct Play", color = CinemaAmber, fontWeight = FontWeight.SemiBold)
                                }
                            } else if (!preferExtensionDecoders) {
                                TextButton(onClick = {
                                    autoRetryCount = 0
                                    directEndpointStage = 0
                                    playerError = null
                                    playerErrorDetail = null
                                    preferExtensionDecoders = true
                                }) {
                                    Text("FFmpeg Mode", color = CinemaAmber, fontWeight = FontWeight.SemiBold)
                                }
                            } else if (!isOffline && !isSmb && !directPlayOnly) {
                                TextButton(onClick = {
                                    autoRetryCount = 0
                                    streamProfile = StreamProfile.HLS_720
                                    playerError = null
                                    playerErrorDetail = null
                                }) {
                                    Text("HLS 720p", color = CinemaAmber, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            TextButton(onClick = onBack) {
                                Text("Close", color = TextPrimary)
                            }
                        }
                        if (!isOffline && !isSmb && jellyfinSession != null && (jfItem ?: initialItem.jellyfinItem) != null) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = {
                                val currentJf = jfItem ?: initialItem.jellyfinItem
                                if (currentJf != null) {
                                    val directUrl = JellyfinClient.directStreamUrl(jellyfinSession, currentJf)
                                    val opened = launchExternalVideoPlayer(
                                        context = context,
                                        streamUrl = directUrl,
                                        title = initialItem.name,
                                        positionMs = positionMs
                                    )
                                    if (!opened) {
                                        toastLabel = "No external video player found (install VLC or MX Player)"
                                    }
                                }
                            }) {
                                Text("Open in External Player (VLC / MX / Nova)", color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Frosted Slide-In Drawer: Audio & Subtitles / Playback & Quality / Speed / Sleep Timer / Media Info
        AnimatedVisibility(
            visible = drawerTab != null && !isInPipMode,
            enter = fadeIn() + slideInHorizontally { it / 2 },
            exit = fadeOut() + slideOutHorizontally { it / 2 },
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable { drawerTab = null }
            ) {
                Surface(
                    color = GlassSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(348.dp)
                        .clickable(enabled = false) {}
                ) {
                    val activeTab = drawerTab ?: PlayerDrawerTab.TRACKS
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = activeTab.label,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = listOfNotNull(
                                telemetry.resolutionTag.takeIf { it.isNotBlank() },
                                telemetry.videoCodec.takeIf { it.isNotBlank() },
                                telemetry.audioCodec.takeIf { it.isNotBlank() }
                            ).joinToString(" · "),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                        )

                        // Segmented Audio / Subtitles / Style & Sync Switcher inside TRACKS drawer
                        if (activeTab == PlayerDrawerTab.TRACKS) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CarbonSurface)
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                                    .padding(4.dp)
                            ) {
                                listOf("Audio", "Subtitles", "Style & Sync").forEachIndexed { idx, label ->
                                    val selected = trackSubTab == idx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (selected) CinemaAmber else Color.Transparent)
                                            .bouncyClickable(
                                                scaleDown = 0.96f,
                                                focusShape = RoundedCornerShape(9.dp),
                                                focusScale = 1.02f
                                            ) { trackSubTab = idx }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) ObsidianBg else TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (activeTab) {
                                PlayerDrawerTab.TRACKS -> {
                                    if (trackSubTab == 0) {
                                        if ((isOffline || isSmb || !effectiveProfile.isHls) && embeddedAudioTracks.isNotEmpty()) {
                                            items(embeddedAudioTracks) { opt ->
                                                DrawerOptionRow(
                                                    label = opt.label,
                                                    selected = opt.selected,
                                                    onClick = {
                                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                            .buildUpon()
                                                            .setOverrideForType(
                                                                TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex)
                                                            )
                                                            .build()
                                                        drawerTab = null
                                                    }
                                                )
                                            }
                                        } else if (!isOffline && !isSmb && !directPlayOnly && !jfItem?.audioStreams.isNullOrEmpty()) {
                                            items(jfItem?.audioStreams.orEmpty(), key = { "srv-aud-${it.index}" }) { track ->
                                                val title = track.displayTitle
                                                    ?: "${track.language?.uppercase() ?: "Audio"} · ${track.codec?.uppercase() ?: ""}"
                                                DrawerOptionRow(
                                                    label = title,
                                                    selected = selectedServerAudioIndex == track.index,
                                                    onClick = {
                                                        selectedServerAudioIndex = track.index
                                                        if (!streamProfile.isHls) streamProfile = StreamProfile.HLS_1080
                                                        drawerTab = null
                                                    }
                                                )
                                            }
                                        } else {
                                            item {
                                                Text(
                                                    text = if (directPlayOnly && !isOffline && !isSmb) {
                                                        "Direct Play Only active — using embedded audio track."
                                                    } else {
                                                        "Default audio track active."
                                                    },
                                                    color = TextSecondary,
                                                    fontSize = 13.sp,
                                                    modifier = Modifier.padding(vertical = 8.dp)
                                                )
                                            }
                                        }
                                    } else if (trackSubTab == 1) {
                                        item {
                                            DrawerOptionRow(
                                                label = "Off",
                                                selected = !hasActiveSub,
                                                onClick = {
                                                    selectedExternalSubIndex = null
                                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                        .buildUpon()
                                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                                        .build()
                                                    drawerTab = null
                                                }
                                            )
                                        }
                                        if (embeddedSubtitleTracks.isNotEmpty()) {
                                            items(embeddedSubtitleTracks) { opt ->
                                                DrawerOptionRow(
                                                    label = opt.label,
                                                    selected = opt.selected && selectedExternalSubIndex == null,
                                                    onClick = {
                                                        selectedExternalSubIndex = null
                                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                            .buildUpon()
                                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                            .setOverrideForType(
                                                                TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex)
                                                            )
                                                            .build()
                                                        drawerTab = null
                                                    }
                                                )
                                            }
                                        }
                                        if (!isOffline && !isSmb) {
                                            items(jfItem?.subtitleStreams.orEmpty(), key = { "ext-sub-${it.index}" }) { track ->
                                                DrawerOptionRow(
                                                    label = track.displayTitle ?: track.language?.uppercase() ?: "Subtitle ${track.index}",
                                                    selected = selectedExternalSubIndex == track.index,
                                                    onClick = {
                                                        selectedExternalSubIndex = track.index
                                                        drawerTab = null
                                                    }
                                                )
                                            }
                                        }
                                    } else {
                                        // Live Subtitle Sync Delay & Appearance Studio
                                        item {
                                            DrawerSectionHeader("Subtitle Sync Delay")
                                        }
                                        item {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(CarbonElevated.copy(alpha = 0.65f))
                                                    .padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                DrawerMiniPill("-250ms") {
                                                    subtitleOffsetMs = (subtitleOffsetMs - 250L).coerceIn(-10_000L, 10_000L)
                                                }
                                                Text(
                                                    text = String.format("%+.2fs", subtitleOffsetMs / 1000.0),
                                                    color = if (subtitleOffsetMs != 0L) CinemaAmber else TextPrimary,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                DrawerMiniPill("+250ms") {
                                                    subtitleOffsetMs = (subtitleOffsetMs + 250L).coerceIn(-10_000L, 10_000L)
                                                }
                                                DrawerMiniPill("Reset", highlight = subtitleOffsetMs != 0L) {
                                                    subtitleOffsetMs = 0L
                                                }
                                            }
                                        }
                                        item {
                                            DrawerSectionHeader("Text Size")
                                        }
                                        item {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                                listOf("Small" to 0.8f, "Normal" to 1.0f, "Large" to 1.25f, "XL" to 1.5f).forEach { (lbl, scale) ->
                                                    val active = kotlin.math.abs(playbackPreferences.subtitleSizeScale - scale) < 0.05f
                                                    DrawerChipButton(lbl, active, Modifier.weight(1f)) {
                                                        onUpdatePreferences(playbackPreferences.copy(subtitleSizeScale = scale))
                                                    }
                                                }
                                            }
                                        }
                                        item {
                                            DrawerSectionHeader("Text Color")
                                        }
                                        item {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                                listOf("White" to "white", "Amber" to "amber", "Yellow" to "yellow", "Cyan" to "cyan").forEach { (lbl, key) ->
                                                    DrawerChipButton(lbl, playbackPreferences.subtitleColorKey == key, Modifier.weight(1f)) {
                                                        onUpdatePreferences(playbackPreferences.copy(subtitleColorKey = key))
                                                    }
                                                }
                                            }
                                        }
                                        item {
                                            DrawerSectionHeader("Background")
                                        }
                                        item {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                                listOf("None" to "none", "Frosted" to "frosted", "Solid" to "solid").forEach { (lbl, key) ->
                                                    DrawerChipButton(lbl, playbackPreferences.subtitleBgStyle == key, Modifier.weight(1f)) {
                                                        onUpdatePreferences(playbackPreferences.copy(subtitleBgStyle = key))
                                                    }
                                                }
                                            }
                                        }
                                        item {
                                            DrawerSectionHeader("Vertical Position")
                                        }
                                        item {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                                listOf("Low" to 0.06f, "Default" to 0.11f, "High" to 0.18f).forEach { (lbl, pad) ->
                                                    val active = kotlin.math.abs(playbackPreferences.subtitleBottomPadding - pad) < 0.02f
                                                    DrawerChipButton(lbl, active, Modifier.weight(1f)) {
                                                        onUpdatePreferences(playbackPreferences.copy(subtitleBottomPadding = pad))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                PlayerDrawerTab.SETTINGS -> {
                                    item {
                                        DrawerSectionHeader("Dialogue Audio Boost")
                                    }
                                    item {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            listOf(0 to "Off", 3 to "+3dB", 6 to "+6dB", 9 to "+9dB", 12 to "+12dB").forEach { (db, lbl) ->
                                                DrawerChipButton(lbl, playbackPreferences.audioBoostDb == db, Modifier.weight(1f)) {
                                                    onUpdatePreferences(playbackPreferences.copy(audioBoostDb = db))
                                                    toastLabel = if (db == 0) "Audio Boost Off" else "Audio Boost +${db} dB"
                                                }
                                            }
                                        }
                                    }

                                    if (isTv) {
                                        item {
                                            DrawerSectionHeader("TV Display Sync")
                                        }
                                        item {
                                            DrawerOptionRow(
                                                label = "Auto Frame-Rate Matching (24Hz / 60Hz)",
                                                selected = playbackPreferences.tvAutoFrameRate,
                                                onClick = {
                                                    val next = !playbackPreferences.tvAutoFrameRate
                                                    onUpdatePreferences(playbackPreferences.copy(tvAutoFrameRate = next))
                                                    if (!next) {
                                                        TvFrameRateMatcher.restoreDefaultMode(activity)
                                                        matchedDisplayHz = null
                                                    }
                                                    toastLabel = if (next) "TV Frame-Rate Matching On" else "TV Frame-Rate Matching Off"
                                                }
                                            )
                                        }
                                    }

                                    item {
                                        DrawerSectionHeader("Decoder Compatibility")
                                    }
                                    item {
                                        DrawerOptionRow(
                                            label = "Hardware + FFmpeg Fallback (Auto)",
                                            selected = !preferExtensionDecoders,
                                            onClick = {
                                                preferExtensionDecoders = false
                                                drawerTab = null
                                            }
                                        )
                                    }
                                    item {
                                        DrawerOptionRow(
                                            label = "Prefer FFmpeg Software Decoders",
                                            selected = preferExtensionDecoders,
                                            onClick = {
                                                preferExtensionDecoders = true
                                                drawerTab = null
                                            }
                                        )
                                    }

                                    if (!isOffline && !isSmb) {
                                        item {
                                            DrawerSectionHeader("Direct Play & Stream Quality")
                                        }
                                        item {
                                            DrawerOptionRow(
                                                label = "Direct Play Only (No Transcoding)",
                                                selected = directPlayOnly,
                                                onClick = {
                                                    val next = !directPlayOnly
                                                    onUpdatePreferences(playbackPreferences.copy(directPlayOnly = next))
                                                    if (next) {
                                                        streamProfile = StreamProfile.DIRECT
                                                        directEndpointStage = 0
                                                        toastLabel = "Direct Play Only enabled — no server transcoding"
                                                    } else {
                                                        toastLabel = "Server HLS transcoding allowed"
                                                    }
                                                }
                                            )
                                        }
                                        if (directPlayOnly) {
                                            item {
                                                Text(
                                                    text = "Original video plays directly via hardware or built-in FFmpeg decoders. Turn off Direct Play Only above to use HLS transcoding.",
                                                    color = TextSecondary,
                                                    fontSize = 11.sp,
                                                    lineHeight = 15.sp,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        } else {
                                            items(StreamProfile.entries) { profile ->
                                                DrawerOptionRow(
                                                    label = profile.label,
                                                    selected = streamProfile == profile,
                                                    onClick = {
                                                        directEndpointStage = 0
                                                        streamProfile = profile
                                                        drawerTab = null
                                                    }
                                                )
                                            }
                                        }
                                        item {
                                            DrawerSectionHeader("External Player")
                                        }
                                        item {
                                            DrawerOptionRow(
                                                label = "Open in External Player (VLC / MX / Nova)",
                                                selected = false,
                                                onClick = {
                                                    val sess = jellyfinSession
                                                    val currentJf = jfItem ?: initialItem.jellyfinItem
                                                    if (sess != null && currentJf != null) {
                                                        exoPlayer.pause()
                                                        val directUrl = JellyfinClient.directStreamUrl(sess, currentJf)
                                                        val opened = launchExternalVideoPlayer(
                                                            context = context,
                                                            streamUrl = directUrl,
                                                            title = initialItem.name,
                                                            positionMs = exoPlayer.currentPosition
                                                        )
                                                        toastLabel = if (opened) {
                                                            "Opening in external player..."
                                                        } else {
                                                            "No external video player installed"
                                                        }
                                                    }
                                                    drawerTab = null
                                                }
                                            )
                                        }
                                    }

                                    item {
                                        DrawerSectionHeader("Video Aspect Ratio")
                                    }
                                    items(resizeModes.indices.toList()) { idx ->
                                        DrawerOptionRow(
                                            label = resizeModes[idx].second,
                                            selected = resizeModeIndex == idx,
                                            onClick = {
                                                resizeModeIndex = idx
                                                drawerTab = null
                                            }
                                        )
                                    }

                                    if (chapters.isNotEmpty()) {
                                        item {
                                            DrawerSectionHeader("Chapters")
                                        }
                                        items(chapters) { ch ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(CarbonElevated.copy(alpha = 0.65f))
                                                    .bouncyClickable(
                                                        scaleDown = 0.97f,
                                                        focusShape = RoundedCornerShape(12.dp),
                                                        focusScale = 1.02f
                                                    ) {
                                                        val target = ch.startSeconds * 1000L
                                                        exoPlayer.seekTo(target)
                                                        positionMs = target
                                                        drawerTab = null
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = ch.name ?: "Chapter",
                                                    color = TextPrimary,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = formatDurationMs(ch.startSeconds * 1000L),
                                                    color = CinemaAmber,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }

                                PlayerDrawerTab.SPEED -> {
                                    items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)) { rate ->
                                        DrawerOptionRow(
                                            label = if (rate == 1.0f) "Normal (1.0x)" else "${rate}x",
                                            selected = playbackSpeed == rate,
                                            onClick = {
                                                playbackSpeed = rate
                                                drawerTab = null
                                            }
                                        )
                                    }
                                }

                                PlayerDrawerTab.SLEEP -> {
                                    items(SleepTimerOption.entries) { option ->
                                        DrawerOptionRow(
                                            label = option.label,
                                            selected = sleepOption == option,
                                            onClick = {
                                                sleepOption = option
                                                sleepEndMs = if (option.minutes > 0) {
                                                    System.currentTimeMillis() + option.minutes * 60_000L
                                                } else {
                                                    0L
                                                }
                                                toastLabel = if (option == SleepTimerOption.OFF) {
                                                    "Sleep timer off"
                                                } else {
                                                    "Sleep timer: ${option.label}"
                                                }
                                                drawerTab = null
                                            }
                                        )
                                    }
                                }

                                PlayerDrawerTab.INFO -> {
                                    val infoRows = listOfNotNull(
                                        "Title" to (initialItem.seriesName?.let { "$it · ${initialItem.name}" } ?: initialItem.name),
                                        "Source" to when {
                                            isOffline -> "Offline Local Storage"
                                            isSmb -> "SMB2/SMB3 (${initialItem.smbShare?.displayName ?: "Share"})"
                                            directPlayOnly -> "Jellyfin (Direct Play Only · $activeDirectEndpointLabel)"
                                            !effectiveProfile.isHls -> "Jellyfin (Direct · $activeDirectEndpointLabel)"
                                            else -> "Jellyfin (${effectiveProfile.shortLabel})"
                                        },
                                        "Resolution" to listOf(telemetry.resolutionTag, telemetry.dimensionsText)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · ")
                                            .ifBlank { "Detecting..." },
                                        "Dynamic Range" to telemetry.hdrTag.ifBlank { "SDR" },
                                        "Video Codec" to telemetry.videoCodec,
                                        "Decoder Mode" to if (preferExtensionDecoders) "FFmpeg Software Priority" else "Hardware + FFmpeg Fallback",
                                        telemetry.frameRate.takeIf { it.isNotBlank() }?.let { "Frame Rate" to it },
                                        matchedDisplayHz?.let { "TV Refresh Rate" to String.format("%.2f Hz", it) },
                                        telemetry.videoBitrate.takeIf { it.isNotBlank() }?.let { "Video Bitrate" to it },
                                        "Audio" to listOf(telemetry.audioCodec, telemetry.audioChannels)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · ")
                                            .ifBlank { "Hardware / FFmpeg" },
                                        if (playbackPreferences.audioBoostDb > 0) "Audio Boost" to "+${playbackPreferences.audioBoostDb} dB" else null,
                                        "Subtitle" to telemetry.activeSubtitle,
                                        if (subtitleOffsetMs != 0L) "Subtitle Delay" to String.format("%+.2fs", subtitleOffsetMs / 1000.0) else null,
                                        "Aspect Mode" to currentResizeLabel,
                                        initialItem.smbRelativePath?.takeIf { it.isNotBlank() }?.let { "File Path" to it.replace('\\', '/') }
                                    )

                                    items(infoRows) { (k, v) ->
                                        MediaInfoRow(label = k, value = v)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalHudIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = Color.White,
    iconSize: Dp = 23.dp,
    hitSize: Dp = 40.dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(hitSize)
            .clip(RoundedCornerShape(10.dp))
            .bouncyClickable(
                scaleDown = 0.88f,
                focusShape = RoundedCornerShape(10.dp),
                focusScale = 1.1f,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Sleek frosted vertical pill slider for Volume (right edge) and Brightness (left edge),
 * matching the reference screenshot with direct drag control and Cinema Amber fill.
 */
@Composable
private fun SideVerticalSliderPill(
    icon: ImageVector,
    fraction: Float,
    onDragFraction: (Float) -> Unit
) {
    val clamped = fraction.coerceIn(0f, 1f)
    var trackHeightPx by remember { mutableFloatStateOf(1f) }

    Surface(
        color = Color(0xCC111319),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(50.dp)
                .padding(vertical = 14.dp, horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(114.dp)
                    .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val next = 1f - (offset.y / trackHeightPx)
                            onDragFraction(next)
                        }
                    }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { change, _ ->
                            change.consume()
                            val next = 1f - (change.position.y / trackHeightPx)
                            onDragFraction(next)
                        }
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(clamped.coerceIn(0.02f, 1f))
                            .clip(RoundedCornerShape(3.dp))
                            .background(CinemaAmber)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "${(clamped * 100).toInt()}%",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Custom cinema timeline scrubber matching the reference screenshot:
 * slim rounded track, buffered preview, Cinema Amber progress fill, and a crisp vertical pill thumb.
 */
@Composable
private fun CinemaSeekBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    onScrub: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    var lastDraggedMs by remember { mutableLongStateOf(positionMs) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val progressFrac = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val bufferFrac = (bufferedMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(28.dp)
            .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(safeDuration) {
                detectTapGestures { offset ->
                    val frac = (offset.x / barWidthPx).coerceIn(0f, 1f)
                    val target = (frac * safeDuration).toLong()
                    onScrubEnd(target)
                }
            }
            .pointerInput(safeDuration) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val frac = (offset.x / barWidthPx).coerceIn(0f, 1f)
                        lastDraggedMs = (frac * safeDuration).toLong()
                        onScrub(lastDraggedMs)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                        lastDraggedMs = (frac * safeDuration).toLong()
                        onScrub(lastDraggedMs)
                    },
                    onDragEnd = {
                        onScrubEnd(lastDraggedMs)
                    },
                    onDragCancel = {
                        onScrubEnd(lastDraggedMs)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Track background + buffered + Cinema Amber elapsed fill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.22f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(bufferFrac)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.34f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFrac)
                    .fillMaxHeight()
                    .background(CinemaAmber)
            )
        }

        // Tall Crisp Vertical Pill Handle (matching screenshot)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (progressFrac > 0.002f) {
                Spacer(Modifier.weight(progressFrac))
            }
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White)
            )
            val rest = (1f - progressFrac).coerceAtLeast(0f)
            if (rest > 0.002f) {
                Spacer(Modifier.weight(rest))
            }
        }
    }
}

@Composable
private fun DrawerSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        color = TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun MediaInfoRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CarbonElevated.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) CinemaAmber.copy(alpha = 0.16f) else CarbonElevated.copy(alpha = 0.5f))
            .border(
                width = 1.dp,
                color = if (selected) CinemaAmber.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .bouncyClickable(
                scaleDown = 0.97f,
                focusShape = RoundedCornerShape(12.dp),
                focusScale = 1.02f,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = if (selected) CinemaAmber else TextPrimary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(Icons.Default.Check, contentDescription = "Selected", tint = CinemaAmber, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun DrawerMiniPill(
    label: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        color = if (highlight) CinemaAmber.copy(alpha = 0.22f) else CarbonSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (highlight) CinemaAmber.copy(alpha = 0.6f) else HairlineBorder),
        modifier = Modifier.bouncyClickable(
            scaleDown = 0.94f,
            focusShape = RoundedCornerShape(8.dp),
            focusScale = 1.04f,
            onClick = onClick
        )
    ) {
        Text(
            text = label,
            color = if (highlight) CinemaAmber else TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DrawerChipButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) CinemaAmber else CarbonElevated.copy(alpha = 0.65f))
            .border(
                width = 1.dp,
                color = if (selected) CinemaAmber else HairlineBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .bouncyClickable(
                scaleDown = 0.95f,
                focusShape = RoundedCornerShape(10.dp),
                focusScale = 1.04f,
                onClick = onClick
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) ObsidianBg else TextPrimary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
