package com.reelfin.android.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.reelfin.android.data.JellyfinClient
import com.reelfin.android.data.JellyfinItem
import com.reelfin.android.data.PlaybackProgressPayload
import com.reelfin.android.data.ServerSession
import com.reelfin.android.ui.theme.CarbonElevated
import com.reelfin.android.ui.theme.CarbonSurface
import com.reelfin.android.ui.theme.CinemaAmber
import com.reelfin.android.ui.theme.GlassSurface
import com.reelfin.android.ui.theme.HairlineBorder
import com.reelfin.android.ui.theme.ObsidianBg
import com.reelfin.android.ui.theme.TextPrimary
import com.reelfin.android.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class StreamProfile(val label: String, val shortLabel: String, val isHls: Boolean, val bitrate: Int) {
    DIRECT("Direct Play · All Codecs", "Direct", false, 0),
    HLS_1080("HLS Transcode · 1080p", "1080p", true, 14_000_000),
    HLS_720("HLS Transcode · 720p", "720p", true, 6_000_000),
    HLS_480("HLS Transcode · 480p", "480p", true, 2_500_000)
}

private enum class PlayerDrawerTab(val label: String) {
    AUDIO("Audio"),
    SUBTITLES("Subtitles"),
    QUALITY("Quality"),
    SPEED("Speed"),
    CHAPTERS("Chapters")
}

private data class EmbeddedTrackOption(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
    val selected: Boolean
)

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

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    session: ServerSession,
    initialItem: JellyfinItem,
    nextEpisode: JellyfinItem? = null,
    onPlayNext: ((JellyfinItem) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val scope = rememberCoroutineScope()

    var item by remember(initialItem.id) { mutableStateOf(initialItem) }
    var streamProfile by remember(initialItem.id) { mutableStateOf(StreamProfile.DIRECT) }
    var selectedServerAudioIndex by remember(initialItem.id) {
        mutableStateOf(
            initialItem.audioStreams.firstOrNull { it.isDefault }?.index
                ?: initialItem.audioStreams.firstOrNull()?.index
        )
    }
    var selectedExternalSubIndex by remember(initialItem.id) { mutableStateOf<Int?>(null) }

    // Live ExoPlayer embedded tracks (instant zero-rebuffer switching for MKV/MP4!)
    var embeddedAudioTracks by remember { mutableStateOf<List<EmbeddedTrackOption>>(emptyList()) }
    var embeddedSubtitleTracks by remember { mutableStateOf<List<EmbeddedTrackOption>>(emptyList()) }
    var activeCodecInfo by remember { mutableStateOf("Hardware + FFmpeg") }

    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var isLandscape by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var showHud by remember { mutableStateOf(true) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    var drawerTab by remember { mutableStateOf<PlayerDrawerTab?>(null) }

    // Playback state
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var positionMs by remember(initialItem.id) {
        mutableLongStateOf(
            if (initialItem.userData?.played != true && initialItem.playbackPositionSeconds > 10) {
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

    // Gesture feedback indicators
    var seekBadgeText by remember { mutableStateOf<String?>(null) }
    var seekBadgeOnLeft by remember { mutableStateOf(false) }
    var gestureType by remember { mutableStateOf<String?>(null) }
    var gestureFraction by remember { mutableFloatStateOf(0f) }
    var brightnessLevel by remember { mutableFloatStateOf(0.6f) }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Fill"
    )
    val currentResizeMode = resizeModes[resizeModeIndex].first
    val currentResizeLabel = resizeModes[resizeModeIndex].second

    BackHandler {
        when {
            drawerTab != null -> drawerTab = null
            isLocked -> {
                showHud = true
                hudInteractionTick++
            }
            else -> onBack()
        }
    }

    // Hydrate full MediaSources, Streams, and Chapters from Jellyfin
    LaunchedEffect(initialItem.id) {
        runCatching {
            val service = JellyfinClient.createService(session.serverUrl)
            val full = service.getItemDetail(
                JellyfinClient.authHeader(session.deviceId, session.accessToken),
                session.userId,
                initialItem.id
            )
            item = full
            if (selectedServerAudioIndex == null) {
                selectedServerAudioIndex = full.audioStreams.firstOrNull { it.isDefault }?.index
                    ?: full.audioStreams.firstOrNull()?.index
            }
            if (full.runtimeSeconds > 0) {
                durationMs = full.runtimeSeconds * 1000L
            }
        }
    }

    // Immersive landscape fullscreen + keep screen awake
    DisposableEffect(activity, isLandscape) {
        val win = activity?.window
        if (activity != null && win != null) {
            activity.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val controller = WindowCompat.getInsetsController(win, win.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {}
    }

    DisposableEffect(Unit) {
        onDispose {
            val win = activity?.window
            if (activity != null && win != null) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val lp = win.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                win.attributes = lp
                val controller = WindowCompat.getInsetsController(win, win.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Build All-Codec Media3 ExoPlayer: Hardware acceleration first + Jellyfin FFmpeg decoder fallback (AC3/EAC3/DTS/TrueHD/FLAC/Opus/HEVC/AV1)
    val exoPlayer = remember(context) {
        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                playWhenReady = true
            }
    }

    // Load stream when item, quality, HLS audio, or external WebVTT subtitle changes
    val hlsAudioKey = if (streamProfile.isHls) selectedServerAudioIndex else null
    LaunchedEffect(item.id, streamProfile, hlsAudioKey, selectedExternalSubIndex) {
        playerError = null
        isBuffering = true

        val resumeTarget = if (exoPlayer.currentPosition > 2000L) exoPlayer.currentPosition else positionMs

        val url = if (streamProfile.isHls) {
            JellyfinClient.hlsStreamUrl(
                session = session,
                item = item,
                maxBitrate = streamProfile.bitrate,
                audioStreamIndex = selectedServerAudioIndex
            )
        } else {
            JellyfinClient.directStreamUrl(session, item)
        }

        val mediaBuilder = MediaItem.Builder().setUri(Uri.parse(url))
        val subIndex = selectedExternalSubIndex
        if (subIndex != null) {
            val subTrack = item.subtitleStreams.firstOrNull { it.index == subIndex }
            val subUrl = JellyfinClient.subtitleVttUrl(session, item, subIndex)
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
            val service = JellyfinClient.createService(session.serverUrl)
            service.reportPlaybackStart(
                JellyfinClient.authHeader(session.deviceId, session.accessToken),
                PlaybackProgressPayload(
                    itemId = item.id,
                    mediaSourceId = item.primaryMediaSource?.id ?: item.id,
                    positionTicks = resumeTarget * 10_000L,
                    isPaused = false,
                    playMethod = if (streamProfile.isHls) "Transcode" else "DirectStream"
                )
            )
        }
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(showHud, isPlaying, drawerTab, hudInteractionTick) {
        if (showHud && isPlaying && drawerTab == null) {
            delay(3600)
            showHud = false
        }
    }

    LaunchedEffect(seekBadgeText) {
        if (seekBadgeText != null) {
            delay(850)
            seekBadgeText = null
        }
    }

    LaunchedEffect(gestureType, gestureFraction) {
        if (gestureType != null) {
            delay(1000)
            gestureType = null
        }
    }

    // Live 400ms scrubber updater + 10s Jellyfin watch progress reporting
    LaunchedEffect(exoPlayer, item.id) {
        val service = JellyfinClient.createService(session.serverUrl)
        val auth = JellyfinClient.authHeader(session.deviceId, session.accessToken)
        var ticks = 0
        while (true) {
            delay(400)
            if (!isScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            isPlaying = exoPlayer.isPlaying
            ticks++
            if (ticks >= 25 && exoPlayer.currentPosition > 0L) {
                ticks = 0
                runCatching {
                    service.reportPlaybackProgress(
                        auth,
                        PlaybackProgressPayload(
                            itemId = item.id,
                            mediaSourceId = item.primaryMediaSource?.id ?: item.id,
                            positionTicks = exoPlayer.currentPosition * 10_000L,
                            isPaused = !exoPlayer.isPlaying,
                            playMethod = if (streamProfile.isHls) "Transcode" else "DirectStream"
                        )
                    )
                }
            }
        }
    }

    // Track inspection + automatic all-codec fallback listener
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playerError = null
                    if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val audioList = mutableListOf<EmbeddedTrackOption>()
                val subList = mutableListOf<EmbeddedTrackOption>()
                var videoCodecStr: String? = null
                var audioCodecStr: String? = null
                var hasAnyAudioGroup = false
                var hasAnySupportedAudio = false

                for (group in tracks.groups) {
                    when (group.type) {
                        C.TRACK_TYPE_VIDEO -> {
                            for (i in 0 until group.length) {
                                if (group.isTrackSelected(i)) {
                                    val fmt = group.getTrackFormat(i)
                                    val codec = fmt.sampleMimeType?.substringAfter("/")?.uppercase() ?: "VIDEO"
                                    val h = if (fmt.height > 0) "${fmt.height}p" else ""
                                    videoCodecStr = listOf(h, codec).filter { it.isNotBlank() }.joinToString(" ")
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
                                val codec = fmt.sampleMimeType?.substringAfter("/")?.uppercase() ?: "Audio"
                                val ch = when (fmt.channelCount) {
                                    8 -> "7.1"
                                    6 -> "5.1"
                                    2 -> "Stereo"
                                    else -> ""
                                }
                                val title = listOf(fmt.label ?: lang, codec, ch)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                if (group.isTrackSelected(i)) {
                                    audioCodecStr = listOf(codec, ch).filter { it.isNotBlank() }.joinToString(" ")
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
                                    val label = fmt.label ?: fmt.language?.uppercase() ?: "Track ${subList.size + 1}"
                                    subList.add(
                                        EmbeddedTrackOption(
                                            group = group,
                                            trackIndex = i,
                                            label = label,
                                            selected = group.isTrackSelected(i)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                embeddedAudioTracks = audioList
                embeddedSubtitleTracks = subList
                val parts = listOfNotNull(videoCodecStr, audioCodecStr)
                if (parts.isNotEmpty()) {
                    activeCodecInfo = parts.joinToString(" · ")
                }

                // Silent-audio safety net: if file has audio tracks but zero decoders could decode it, auto-transcode via HLS
                if (hasAnyAudioGroup && !hasAnySupportedAudio && streamProfile == StreamProfile.DIRECT) {
                    streamProfile = StreamProfile.HLS_1080
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (streamProfile == StreamProfile.DIRECT) {
                    streamProfile = StreamProfile.HLS_1080
                } else {
                    isBuffering = false
                    playerError = "Playback interrupted (${error.errorCodeName}). Switch quality below to resume."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val finalPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            scope.launch {
                runCatching {
                    val service = JellyfinClient.createService(session.serverUrl)
                    service.reportPlaybackStopped(
                        JellyfinClient.authHeader(session.deviceId, session.accessToken),
                        PlaybackProgressPayload(
                            itemId = item.id,
                            mediaSourceId = item.primaryMediaSource?.id ?: item.id,
                            positionTicks = finalPos * 10_000L,
                            isPaused = true,
                            playMethod = if (streamProfile.isHls) "Transcode" else "DirectStream"
                        )
                    )
                }
            }
        }
    }

    val displayedPos = if (isScrubbing) scrubPositionMs else positionMs
    val remainingMs = (durationMs - displayedPos).coerceAtLeast(0L)
    val showUpNext = nextEpisode != null && onPlayNext != null && durationMs > 60_000L && remainingMs in 1L..20_000L
    val hasActiveSub = selectedExternalSubIndex != null || embeddedSubtitleTracks.any { it.selected }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Native Media3 Video + Hardware/FFmpeg Decoded Subtitles Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = currentResizeMode
                }
            },
            update = { view -> view.resizeMode = currentResizeMode },
            modifier = Modifier.fillMaxSize()
        )

        // Fullscreen Gesture Layer (Tap, Double-Tap ±10s, Brightness & Volume Swipes)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked, drawerTab) {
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
                                val deltaMs = if (isLeft) -10_000L else 10_000L
                                val nextPos = (exoPlayer.currentPosition + deltaMs)
                                    .coerceIn(0L, durationMs.coerceAtLeast(1L))
                                exoPlayer.seekTo(nextPos)
                                positionMs = nextPos
                                seekBadgeOnLeft = isLeft
                                seekBadgeText = if (isLeft) "-10s" else "+10s"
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
                            val delta = -dragAmount / (size.height * 0.65f)
                            if (dragStartX < size.width / 2f) {
                                val nextB = (brightnessLevel + delta).coerceIn(0.05f, 1f)
                                brightnessLevel = nextB
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    lp.screenBrightness = nextB
                                    win.attributes = lp
                                }
                                gestureType = "Brightness"
                                gestureFraction = nextB
                            } else {
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val step = if (dragAmount < -18f) 1 else if (dragAmount > 18f) -1 else 0
                                if (step != 0 && maxVol > 0) {
                                    val nextVol = (curVol + step).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    gestureType = "Volume"
                                    gestureFraction = nextVol.toFloat() / maxVol
                                }
                            }
                        }
                    )
                }
        )

        // Buffering spinner
        if (isBuffering && playerError == null) {
            CircularProgressIndicator(
                color = CinemaAmber,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(44.dp)
                    .align(Alignment.Center)
            )
        }

        // Double-Tap Seek Indicator (left or right side)
        AnimatedVisibility(
            visible = seekBadgeText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (seekBadgeOnLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 56.dp)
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
                        imageVector = if (seekBadgeOnLeft) Icons.Default.Replay10 else Icons.Default.Forward10,
                        contentDescription = null,
                        tint = CinemaAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = seekBadgeText ?: "",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Vertical Glass Bar for Brightness (right edge) / Volume (left edge)
        AnimatedVisibility(
            visible = gestureType != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (gestureType == "Brightness") Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 28.dp)
        ) {
            Surface(
                color = GlassSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = if (gestureType == "Brightness") Icons.Default.Brightness6 else Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = CinemaAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(110.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(gestureFraction.coerceIn(0.02f, 1f))
                                .clip(RoundedCornerShape(3.dp))
                                .background(CinemaAmber)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${(gestureFraction * 100).toInt()}%",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Up Next Floating Glass Card
        AnimatedVisibility(
            visible = showUpNext && !isLocked && drawerTab == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 118.dp)
        ) {
            Surface(
                color = GlassSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.width(180.dp)) {
                        Text("Up Next", color = CinemaAmber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = nextEpisode?.name ?: "",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = { nextEpisode?.let { onPlayNext?.invoke(it) } },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Play", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Modern Glass Cinema HUD
        AnimatedVisibility(
            visible = showHud && playerError == null,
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
                    // Top Gradient + Glass Controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.82f), Color.Transparent)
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
                            GlassIconButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Exit player",
                                onClick = onBack
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (!item.seriesName.isNullOrBlank()) {
                                        "${item.seriesName} · ${item.name}"
                                    } else item.name,
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOfNotNull(
                                        if (item.seasonNumber != null && item.episodeNumber != null) {
                                            "S${item.seasonNumber} E${item.episodeNumber}"
                                        } else item.productionYear?.toString(),
                                        activeCodecInfo,
                                        streamProfile.shortLabel
                                    ).joinToString(" · "),
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassIconButton(
                                icon = Icons.Default.AspectRatio,
                                contentDescription = "Aspect ratio $currentResizeLabel",
                                onClick = {
                                    resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                                    hudInteractionTick++
                                }
                            )
                            GlassIconButton(
                                icon = Icons.Default.ScreenRotation,
                                contentDescription = "Rotate orientation",
                                onClick = {
                                    isLandscape = !isLandscape
                                    hudInteractionTick++
                                }
                            )
                            GlassIconButton(
                                icon = Icons.Default.Lock,
                                contentDescription = "Lock screen",
                                onClick = {
                                    isLocked = true
                                    hudInteractionTick++
                                }
                            )
                        }
                    }

                    // Center Modern Transport Cluster
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(34.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(GlassSurface)
                                .border(1.dp, HairlineBorder, CircleShape)
                                .bouncyClickable(scaleDown = 0.88f) {
                                    val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                    exoPlayer.seekTo(target)
                                    positionMs = target
                                    hudInteractionTick++
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Replay10, contentDescription = "Rewind 10s", tint = TextPrimary, modifier = Modifier.size(28.dp))
                        }

                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(CinemaAmber)
                                .bouncyClickable(scaleDown = 0.9f) {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    hudInteractionTick++
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = ObsidianBg,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(GlassSurface)
                                .border(1.dp, HairlineBorder, CircleShape)
                                .bouncyClickable(scaleDown = 0.88f) {
                                    val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(1L))
                                    exoPlayer.seekTo(target)
                                    positionMs = target
                                    hudInteractionTick++
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Forward10, contentDescription = "Forward 10s", tint = TextPrimary, modifier = Modifier.size(28.dp))
                        }
                    }

                    // Bottom Glass Scrubber + Quick Action Pills
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f))
                                )
                            )
                            .padding(horizontal = 22.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatDurationMs(displayedPos),
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${currentResizeLabel} · -${formatDurationMs(remainingMs)}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }

                        val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            // Subtle buffered progress indicator behind slider
                            val bufFrac = (bufferedMs.toFloat() / sliderMax).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(bufFrac)
                                        .fillMaxHeight()
                                        .background(Color.White.copy(alpha = 0.30f))
                                )
                            }

                            Slider(
                                value = displayedPos.coerceIn(0L, durationMs.coerceAtLeast(1L)).toFloat(),
                                onValueChange = { value ->
                                    isScrubbing = true
                                    scrubPositionMs = value.toLong()
                                    hudInteractionTick++
                                },
                                onValueChangeFinished = {
                                    exoPlayer.seekTo(scrubPositionMs)
                                    positionMs = scrubPositionMs
                                    isScrubbing = false
                                    hudInteractionTick++
                                },
                                valueRange = 0f..sliderMax,
                                colors = SliderDefaults.colors(
                                    thumbColor = CinemaAmber,
                                    activeTrackColor = CinemaAmber,
                                    inactiveTrackColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Modern Quick Action Pill Row (horizontally scrollable for portrait & compact screens)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerActionChip(
                                icon = Icons.Default.Audiotrack,
                                label = "Audio",
                                onClick = { drawerTab = PlayerDrawerTab.AUDIO }
                            )
                            PlayerActionChip(
                                icon = Icons.Default.ClosedCaption,
                                label = "Subtitles",
                                active = hasActiveSub,
                                onClick = { drawerTab = PlayerDrawerTab.SUBTITLES }
                            )
                            PlayerActionChip(
                                icon = Icons.Default.HighQuality,
                                label = streamProfile.shortLabel,
                                onClick = { drawerTab = PlayerDrawerTab.QUALITY }
                            )
                            PlayerActionChip(
                                icon = Icons.Default.Speed,
                                label = "${playbackSpeed}x",
                                active = playbackSpeed != 1f,
                                onClick = { drawerTab = PlayerDrawerTab.SPEED }
                            )
                            if (!item.chapters.isNullOrEmpty()) {
                                PlayerActionChip(
                                    icon = Icons.AutoMirrored.Filled.List,
                                    label = "Chapters",
                                    onClick = { drawerTab = PlayerDrawerTab.CHAPTERS }
                                )
                            }
                            if (nextEpisode != null && onPlayNext != null) {
                                PlayerActionChip(
                                    icon = Icons.Default.SkipNext,
                                    label = "Next",
                                    active = true,
                                    onClick = { onPlayNext(nextEpisode) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Error overlay
        if (playerError != null) {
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
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Playback Interrupted", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(playerError!!, color = TextSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    streamProfile = StreamProfile.HLS_720
                                    playerError = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Switch to HLS 720p", fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(onClick = onBack) {
                                Text("Close", color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Modern Frosted Slide-In Settings & Tracks Drawer
        AnimatedVisibility(
            visible = drawerTab != null,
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
                        .width(340.dp)
                        .clickable(enabled = false) {}
                ) {
                    val activeTab = drawerTab ?: PlayerDrawerTab.AUDIO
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
                            text = activeCodecInfo,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                        )

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (activeTab) {
                                PlayerDrawerTab.AUDIO -> {
                                    if (streamProfile == StreamProfile.DIRECT && embeddedAudioTracks.isNotEmpty()) {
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
                                    } else {
                                        items(item.audioStreams, key = { "srv-aud-${it.index}" }) { track ->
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
                                    }
                                }

                                PlayerDrawerTab.SUBTITLES -> {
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
                                                label = "${opt.label} (Embedded)",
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
                                    items(item.subtitleStreams, key = { "ext-sub-${it.index}" }) { track ->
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

                                PlayerDrawerTab.QUALITY -> {
                                    items(StreamProfile.entries) { profile ->
                                        DrawerOptionRow(
                                            label = profile.label,
                                            selected = streamProfile == profile,
                                            onClick = {
                                                streamProfile = profile
                                                drawerTab = null
                                            }
                                        )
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

                                PlayerDrawerTab.CHAPTERS -> {
                                    items(item.chapters.orEmpty()) { ch ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(CarbonElevated.copy(alpha = 0.65f))
                                                .clickable {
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
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerActionChip(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) CinemaAmber.copy(alpha = 0.22f) else GlassSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) CinemaAmber.copy(alpha = 0.55f) else HairlineBorder
        ),
        modifier = Modifier.bouncyClickable(scaleDown = 0.93f, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) CinemaAmber else TextPrimary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                color = if (active) CinemaAmber else TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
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
            .clickable(onClick = onClick)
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
