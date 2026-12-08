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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.media3.common.util.UnstableApi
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
import com.reelfin.android.ui.theme.ObsidianBg
import com.reelfin.android.ui.theme.TextPrimary
import com.reelfin.android.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class StreamProfile(val label: String, val isHls: Boolean, val bitrate: Int) {
    DIRECT("Direct Play (Original)", false, 0),
    HLS_1080("HLS 1080p · 12 Mbps", true, 12_000_000),
    HLS_720("HLS 720p · 6 Mbps", true, 6_000_000),
    HLS_480("HLS 480p · 2.5 Mbps", true, 2_500_000)
}

private enum class PlayerSheet {
    NONE, TRACKS, SETTINGS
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

    // Fetch full item details (MediaSources, Audio/Subtitle tracks, Chapters)
    var item by remember(initialItem.id) { mutableStateOf(initialItem) }
    var streamProfile by remember(initialItem.id) { mutableStateOf(StreamProfile.DIRECT) }
    var selectedAudioIndex by remember(initialItem.id) {
        mutableStateOf(
            initialItem.audioStreams.firstOrNull { it.isDefault }?.index
                ?: initialItem.audioStreams.firstOrNull()?.index
        )
    }
    var selectedSubtitleIndex by remember(initialItem.id) {
        mutableStateOf<Int?>(null)
    }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var resizeModeIndex by remember { mutableIntStateOf(0) } // 0=Fit, 1=Zoom, 2=Fill
    var isLandscape by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var showHud by remember { mutableStateOf(true) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    var activeSheet by remember { mutableStateOf(PlayerSheet.NONE) }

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
    var durationMs by remember(initialItem.id) {
        mutableLongStateOf(initialItem.runtimeSeconds * 1000L)
    }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }
    var playerError by remember { mutableStateOf<String?>(null) }

    // Gesture feedback indicators
    var seekBadgeText by remember { mutableStateOf<String?>(null) }
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var gestureHudPercent by remember { mutableIntStateOf(0) }
    var brightnessLevel by remember { mutableFloatStateOf(0.6f) }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Fill"
    )
    val currentResizeMode = resizeModes[resizeModeIndex].first
    val currentResizeLabel = resizeModes[resizeModeIndex].second

    // Handle system Back button
    BackHandler {
        when {
            activeSheet != PlayerSheet.NONE -> activeSheet = PlayerSheet.NONE
            isLocked -> {
                showHud = true
                hudInteractionTick++
            }
            else -> onBack()
        }
    }

    // Hydrate full MediaSources & Chapters from Jellyfin if not present
    LaunchedEffect(initialItem.id) {
        runCatching {
            val service = JellyfinClient.createService(session.serverUrl)
            val full = service.getItemDetail(
                JellyfinClient.authHeader(session.deviceId, session.accessToken),
                session.userId,
                initialItem.id
            )
            item = full
            if (selectedAudioIndex == null) {
                selectedAudioIndex = full.audioStreams.firstOrNull { it.isDefault }?.index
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

    // Restore orientation, brightness, and system bars on exit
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

    // Build ExoPlayer with media audio focus & noisy audio handling
    val exoPlayer = remember(context) {
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        ExoPlayer.Builder(context)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                playWhenReady = true
            }
    }

    // Reload stream cleanly whenever item, quality profile, audio track, or subtitle changes
    LaunchedEffect(item.id, streamProfile, selectedAudioIndex, selectedSubtitleIndex) {
        playerError = null
        isBuffering = true

        val resumeTarget = if (exoPlayer.currentPosition > 2000L) {
            exoPlayer.currentPosition
        } else {
            positionMs
        }

        val url = if (streamProfile.isHls) {
            JellyfinClient.hlsStreamUrl(
                session = session,
                item = item,
                maxBitrate = streamProfile.bitrate,
                audioStreamIndex = selectedAudioIndex
            )
        } else {
            JellyfinClient.directStreamUrl(session, item)
        }

        val mediaBuilder = MediaItem.Builder().setUri(Uri.parse(url))
        val subIndex = selectedSubtitleIndex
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
        }

        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, subIndex == null)
            .build()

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

    // Auto-hide HUD after 3.5 seconds while playing
    LaunchedEffect(showHud, isPlaying, activeSheet, hudInteractionTick) {
        if (showHud && isPlaying && activeSheet == PlayerSheet.NONE) {
            delay(3500)
            showHud = false
        }
    }

    // Clear temporary seek & gesture indicators
    LaunchedEffect(seekBadgeText) {
        if (seekBadgeText != null) {
            delay(850)
            seekBadgeText = null
        }
    }

    LaunchedEffect(gestureHudLabel, gestureHudPercent) {
        if (gestureHudLabel != null) {
            delay(1100)
            gestureHudLabel = null
        }
    }

    // Live 500ms position updater + 10s Jellyfin progress reporting
    LaunchedEffect(exoPlayer, item.id) {
        val service = JellyfinClient.createService(session.serverUrl)
        val auth = JellyfinClient.authHeader(session.deviceId, session.accessToken)
        var ticksSinceReport = 0
        while (true) {
            delay(500)
            if (!isScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            if (exoPlayer.duration > 0L) {
                durationMs = exoPlayer.duration
            }
            isPlaying = exoPlayer.isPlaying
            ticksSinceReport++
            if (ticksSinceReport >= 20 && exoPlayer.currentPosition > 0L) {
                ticksSinceReport = 0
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

    // ExoPlayer listener + cleanup
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playerError = null
                    if (exoPlayer.duration > 0L) {
                        durationMs = exoPlayer.duration
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                if (streamProfile == StreamProfile.DIRECT) {
                    // Auto fallback to HLS transcoding for MKV/DTS/AC3/HEVC files
                    streamProfile = StreamProfile.HLS_1080
                } else {
                    isBuffering = false
                    playerError = "Playback error (${error.errorCodeName}). Try switching stream quality."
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Native Media3 Video + Subtitle Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    resizeMode = currentResizeMode
                }
            },
            update = { view ->
                view.resizeMode = currentResizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        // Full-screen Touch Gesture Layer (Tap, Double-Tap ±10s, Left Brightness, Right Volume)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked, activeSheet) {
                    detectTapGestures(
                        onTap = {
                            if (activeSheet != PlayerSheet.NONE) {
                                activeSheet = PlayerSheet.NONE
                            } else {
                                showHud = !showHud
                                hudInteractionTick++
                            }
                        },
                        onDoubleTap = { offset ->
                            if (!isLocked && activeSheet == PlayerSheet.NONE) {
                                val deltaMs = if (offset.x < size.width / 2f) -10_000L else 10_000L
                                val nextPos = (exoPlayer.currentPosition + deltaMs)
                                    .coerceIn(0L, durationMs.coerceAtLeast(1L))
                                exoPlayer.seekTo(nextPos)
                                positionMs = nextPos
                                seekBadgeText = if (deltaMs < 0) "-10s" else "+10s"
                            }
                        }
                    )
                }
                .pointerInput(isLocked, activeSheet) {
                    var dragStartX = 0f
                    detectVerticalDragGestures(
                        onDragStart = { offset -> dragStartX = offset.x },
                        onVerticalDrag = { _, dragAmount ->
                            if (isLocked || activeSheet != PlayerSheet.NONE) return@detectVerticalDragGestures
                            val delta = -dragAmount / (size.height * 0.7f)
                            if (dragStartX < size.width / 2f) {
                                // Left side: Brightness
                                val nextB = (brightnessLevel + delta).coerceIn(0.05f, 1f)
                                brightnessLevel = nextB
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    lp.screenBrightness = nextB
                                    win.attributes = lp
                                }
                                gestureHudLabel = "Brightness"
                                gestureHudPercent = (nextB * 100).toInt()
                            } else {
                                // Right side: Media Volume
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val step = if (dragAmount < -18f) 1 else if (dragAmount > 18f) -1 else 0
                                if (step != 0 && maxVol > 0) {
                                    val nextVol = (curVol + step).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    gestureHudLabel = "Volume"
                                    gestureHudPercent = ((nextVol.toFloat() / maxVol) * 100).toInt()
                                }
                            }
                        }
                    )
                }
        )

        // Buffering Spinner
        if (isBuffering && playerError == null) {
            CircularProgressIndicator(
                color = CinemaAmber,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Double-tap seek indicator
        if (seekBadgeText != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = seekBadgeText!!,
                    color = CinemaAmber,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // Brightness / Volume gesture indicator
        if (gestureHudLabel != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (gestureHudLabel == "Brightness") Icons.Default.Brightness6 else Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = CinemaAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$gestureHudLabel · $gestureHudPercent%",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Up Next Prompt
        if (showUpNext && !isLocked && activeSheet == PlayerSheet.NONE) {
            Surface(
                color = CarbonSurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 92.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Column(modifier = Modifier.width(180.dp)) {
                        Text("Up Next", color = CinemaAmber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = nextEpisode!!.name,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { onPlayNext?.invoke(nextEpisode) },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg)
                    ) {
                        Text("Play", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Cinema HUD Overlay
        AnimatedVisibility(
            visible = showHud && playerError == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(20.dp)
                    ) {
                        TextButton(onClick = {
                            isLocked = false
                            hudInteractionTick++
                        }) {
                            Icon(Icons.Default.LockOpen, contentDescription = "Unlock screen", tint = CinemaAmber)
                            Spacer(Modifier.width(6.dp))
                            Text("Unlock", color = TextPrimary)
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                            Column(modifier = Modifier.padding(start = 4.dp)) {
                                Text(
                                    text = if (!item.seriesName.isNullOrBlank()) {
                                        "${item.seriesName} · ${item.name}"
                                    } else {
                                        item.name
                                    },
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
                                        } else {
                                            item.productionYear?.toString()
                                        },
                                        item.resolutionLabel,
                                        if (streamProfile.isHls) "HLS" else "Direct",
                                        if (playbackSpeed != 1f) "${playbackSpeed}x" else null
                                    ).joinToString(" · "),
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                                hudInteractionTick++
                            }) {
                                Icon(Icons.Default.AspectRatio, contentDescription = "Aspect ratio $currentResizeLabel", tint = Color.White)
                            }
                            IconButton(onClick = {
                                isLandscape = !isLandscape
                                hudInteractionTick++
                            }) {
                                Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate screen", tint = Color.White)
                            }
                            IconButton(onClick = {
                                isLocked = true
                                hudInteractionTick++
                            }) {
                                Icon(Icons.Default.Lock, contentDescription = "Lock screen", tint = Color.White)
                            }
                            IconButton(onClick = { activeSheet = PlayerSheet.TRACKS }) {
                                Icon(
                                    Icons.Default.ClosedCaption,
                                    contentDescription = "Audio and Subtitles",
                                    tint = if (selectedSubtitleIndex != null) CinemaAmber else Color.White
                                )
                            }
                            IconButton(onClick = { activeSheet = PlayerSheet.SETTINGS }) {
                                Icon(Icons.Default.Settings, contentDescription = "Playback settings", tint = Color.White)
                            }
                        }
                    }

                    // Center Transport Controls (-10s | Play/Pause | +10s)
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                exoPlayer.seekTo(target)
                                positionMs = target
                                hudInteractionTick++
                            },
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Default.Replay10, contentDescription = "Rewind 10 seconds", tint = Color.White, modifier = Modifier.size(30.dp))
                        }

                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                hudInteractionTick++
                            },
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(CinemaAmber)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = ObsidianBg,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                val target = (exoPlayer.currentPosition + 10_000L)
                                    .coerceAtMost(durationMs.coerceAtLeast(1L))
                                exoPlayer.seekTo(target)
                                positionMs = target
                                hudInteractionTick++
                            },
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Default.Forward10, contentDescription = "Forward 10 seconds", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }

                    // Bottom Timeline & Timecodes
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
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
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${formatDurationMs(displayedPos)} / ${formatDurationMs(durationMs)}",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "$currentResizeLabel · -${formatDurationMs(remainingMs)}",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                                if (nextEpisode != null && onPlayNext != null) {
                                    Spacer(Modifier.width(12.dp))
                                    TextButton(onClick = { onPlayNext(nextEpisode) }) {
                                        Icon(Icons.Default.SkipNext, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Next", color = CinemaAmber, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Error Overlay
        if (playerError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(16.dp),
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
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg)
                            ) {
                                Text("Try HLS 720p")
                            }
                            TextButton(onClick = onBack) {
                                Text("Close", color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Side Drawer for Audio & Subtitles / Playback Settings
        if (activeSheet != PlayerSheet.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { activeSheet = PlayerSheet.NONE }
            ) {
                Surface(
                    color = CarbonSurface,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(320.dp)
                        .clickable(enabled = false) {}
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (activeSheet == PlayerSheet.TRACKS) {
                            item {
                                Text("Subtitles", color = CinemaAmber, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Spacer(Modifier.height(4.dp))
                                TrackOptionRow(
                                    label = "Off",
                                    selected = selectedSubtitleIndex == null,
                                    onClick = {
                                        selectedSubtitleIndex = null
                                        activeSheet = PlayerSheet.NONE
                                    }
                                )
                            }
                            items(item.subtitleStreams, key = { "sub-${it.index}" }) { track ->
                                TrackOptionRow(
                                    label = track.displayTitle ?: track.language?.uppercase() ?: "Track ${track.index}",
                                    selected = selectedSubtitleIndex == track.index,
                                    onClick = {
                                        selectedSubtitleIndex = track.index
                                        activeSheet = PlayerSheet.NONE
                                    }
                                )
                            }

                            if (item.audioStreams.isNotEmpty()) {
                                item {
                                    Spacer(Modifier.height(12.dp))
                                    Text("Audio Track", color = CinemaAmber, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Spacer(Modifier.height(4.dp))
                                }
                                items(item.audioStreams, key = { "aud-${it.index}" }) { track ->
                                    TrackOptionRow(
                                        label = track.displayTitle ?: "${track.language?.uppercase() ?: "Audio"} · ${track.codec?.uppercase() ?: ""}",
                                        selected = selectedAudioIndex == track.index,
                                        onClick = {
                                            selectedAudioIndex = track.index
                                            if (!streamProfile.isHls) {
                                                streamProfile = StreamProfile.HLS_1080
                                            }
                                            activeSheet = PlayerSheet.NONE
                                        }
                                    )
                                }
                            }
                        } else {
                            item {
                                Text("Stream Quality", color = CinemaAmber, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Spacer(Modifier.height(4.dp))
                            }
                            items(StreamProfile.entries) { profile ->
                                TrackOptionRow(
                                    label = profile.label,
                                    selected = streamProfile == profile,
                                    onClick = {
                                        streamProfile = profile
                                        activeSheet = PlayerSheet.NONE
                                    }
                                )
                            }

                            item {
                                Spacer(Modifier.height(12.dp))
                                Text("Playback Speed", color = CinemaAmber, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                                        val isCurrent = playbackSpeed == speed
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isCurrent) CinemaAmber else CarbonElevated)
                                                .clickable { playbackSpeed = speed }
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = "${speed}x",
                                                color = if (isCurrent) ObsidianBg else TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            val chapters = item.chapters.orEmpty()
                            if (chapters.isNotEmpty()) {
                                item {
                                    Spacer(Modifier.height(14.dp))
                                    Text("Chapters", color = CinemaAmber, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                                items(chapters) { ch ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                val target = ch.startSeconds * 1000L
                                                exoPlayer.seekTo(target)
                                                positionMs = target
                                                activeSheet = PlayerSheet.NONE
                                            }
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = ch.name ?: "Chapter",
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = formatDurationMs(ch.startSeconds * 1000L),
                                            color = TextSecondary,
                                            fontSize = 12.sp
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

@Composable
private fun TrackOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) CinemaAmber.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = if (selected) CinemaAmber else TextPrimary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = CinemaAmber,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
