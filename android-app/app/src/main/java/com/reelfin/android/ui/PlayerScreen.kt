package com.reelfin.android.ui

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.reelfin.android.data.JellyfinClient
import com.reelfin.android.data.JellyfinItem
import com.reelfin.android.data.PlaybackProgressPayload
import com.reelfin.android.data.ServerSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    session: ServerSession,
    item: JellyfinItem,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var useHls by remember { mutableStateOf(false) }

    val streamUrl = remember(item.id, useHls) {
        if (useHls) JellyfinClient.hlsStreamUrl(session, item.id)
        else JellyfinClient.directStreamUrl(session, item.id)
    }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    LaunchedEffect(streamUrl) {
        val mediaItem = MediaItem.fromUri(streamUrl)
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        if (item.playbackPositionSeconds > 10) {
            exoPlayer.seekTo(item.playbackPositionSeconds * 1000L)
        }
        runCatching {
            val service = JellyfinClient.createService(session.serverUrl)
            service.reportPlaybackStart(
                JellyfinClient.authHeader(session.deviceId, session.accessToken),
                PlaybackProgressPayload(
                    itemId = item.id,
                    positionTicks = item.playbackPositionSeconds * 10_000_000L,
                    isPaused = false,
                    playMethod = if (useHls) "Transcode" else "DirectStream"
                )
            )
        }
    }

    // Periodic progress sync to Jellyfin every 10 seconds
    LaunchedEffect(exoPlayer, item.id) {
        val service = JellyfinClient.createService(session.serverUrl)
        val auth = JellyfinClient.authHeader(session.deviceId, session.accessToken)
        while (true) {
            delay(10_000)
            val posMs = exoPlayer.currentPosition
            if (posMs > 0) {
                runCatching {
                    service.reportPlaybackProgress(
                        auth,
                        PlaybackProgressPayload(
                            itemId = item.id,
                            positionTicks = posMs * 10_000L,
                            isPaused = !exoPlayer.isPlaying,
                            playMethod = if (useHls) "Transcode" else "DirectStream"
                        )
                    )
                }
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (!useHls) {
                    useHls = true
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val finalPosMs = exoPlayer.currentPosition
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            scope.launch {
                runCatching {
                    val service = JellyfinClient.createService(session.serverUrl)
                    service.reportPlaybackStopped(
                        JellyfinClient.authHeader(session.deviceId, session.accessToken),
                        PlaybackProgressPayload(
                            itemId = item.id,
                            positionTicks = finalPosMs * 10_000L,
                            isPaused = true,
                            playMethod = if (useHls) "Transcode" else "DirectStream"
                        )
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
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
                        contentDescription = "Exit player",
                        tint = Color.White
                    )
                }
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            TextButton(onClick = { useHls = !useHls }) {
                Text(
                    text = if (useHls) "HLS" else "Direct",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
