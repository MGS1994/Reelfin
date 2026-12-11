package com.reelfin.android.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Brightness6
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.reelfin.android.data.UnifiedMediaItem
import com.reelfin.android.player.SkipSegment
import com.reelfin.android.ui.theme.CarbonElevated
import com.reelfin.android.ui.theme.CarbonSurface
import com.reelfin.android.ui.theme.CinemaAmber
import com.reelfin.android.ui.theme.GlassSurface
import com.reelfin.android.ui.theme.HairlineBorder
import com.reelfin.android.ui.theme.ObsidianBg
import com.reelfin.android.ui.theme.TextMuted
import com.reelfin.android.ui.theme.TextPrimary
import com.reelfin.android.ui.theme.TextSecondary

@Composable
internal fun BoxScope.PlayerFloatingFeedback(
    isTv: Boolean,
    isInPipMode: Boolean,
    isLocked: Boolean,
    hasDrawerOpen: Boolean,
    hasPlayerError: Boolean,
    seekBadgeText: String?,
    seekBadgeOnLeft: Boolean,
    toastLabel: String?,
    showBrightnessPill: Boolean,
    brightnessLevel: Float,
    onApplyBrightness: (Float) -> Unit,
    showVolumePill: Boolean,
    volumeFraction: Float,
    onApplyVolume: (Float) -> Unit
) {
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

    // Brief Floating Toast (Fit / Zoom / Fill / Sleep Timer / Mode switches)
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
        visible = !isTv && showBrightnessPill && !isInPipMode && !isLocked && !hasDrawerOpen && !hasPlayerError,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterStart)
            .padding(start = 18.dp)
    ) {
        SideVerticalSliderPill(
            icon = Icons.Default.Brightness6,
            fraction = brightnessLevel,
            onDragFraction = onApplyBrightness
        )
    }

    // Right-Edge Vertical Volume Pill (shown on mobile right swipe; TV uses physical TV remote volume)
    AnimatedVisibility(
        visible = !isTv && showVolumePill && !isInPipMode && !isLocked && !hasDrawerOpen && !hasPlayerError,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(end = 18.dp)
    ) {
        SideVerticalSliderPill(
            icon = if (volumeFraction <= 0.01f) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
            fraction = volumeFraction,
            onDragFraction = onApplyVolume
        )
    }
}

@Composable
internal fun BoxScope.PlayerSkipSegmentPill(
    segment: SkipSegment?,
    visible: Boolean,
    showHud: Boolean,
    onSkip: (SkipSegment) -> Unit
) {
    AnimatedVisibility(
        visible = visible && segment != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 24.dp, bottom = if (showHud) 122.dp else 44.dp)
    ) {
        if (segment != null) {
            Surface(
                color = GlassSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, CinemaAmber.copy(alpha = 0.72f)),
                modifier = Modifier.bouncyClickable(
                    scaleDown = 0.94f,
                    focusShape = RoundedCornerShape(14.dp),
                    focusScale = 1.06f
                ) {
                    onSkip(segment)
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = segment.type.buttonLabel,
                        tint = CinemaAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = segment.type.buttonLabel,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.PlayerUpNextCard(
    nextEpisode: UnifiedMediaItem?,
    visible: Boolean,
    showHud: Boolean,
    autoPlayEnabled: Boolean,
    countdownSec: Int,
    onPlayNow: (UnifiedMediaItem) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    AnimatedVisibility(
        visible = visible && nextEpisode != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 24.dp, bottom = if (showHud) 118.dp else 36.dp)
    ) {
        if (nextEpisode != null) {
            Surface(
                color = GlassSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.widthIn(min = 280.dp, max = 360.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val thumbUrl = nextEpisode.backdropUrl.ifBlank { nextEpisode.posterUrl }
                        if (thumbUrl.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(thumbUrl).crossfade(true).build(),
                                contentDescription = nextEpisode.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            val epBadge = if (nextEpisode.seasonNumber != null && nextEpisode.episodeNumber != null) {
                                "UP NEXT · S${nextEpisode.seasonNumber} E${nextEpisode.episodeNumber}"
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
                                text = nextEpisode.name,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (autoPlayEnabled) {
                                Text(
                                    text = "Playing in ${countdownSec}s",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    if (autoPlayEnabled) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { ((10 - countdownSec) / 10f).coerceIn(0f, 1f) },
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
                            onClick = { onPlayNow(nextEpisode) },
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
                                focusScale = 1.04f,
                                onClick = onCancel
                            )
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
}

@Composable
internal fun PlayerCinemaHud(
    visible: Boolean,
    isTv: Boolean,
    isSmb: Boolean,
    isLocked: Boolean,
    isPlaying: Boolean,
    initialItem: UnifiedMediaItem,
    resolvedLogoUrl: String,
    logoLoadFailed: Boolean,
    onLogoError: () -> Unit,
    currentResizeLabel: String,
    skipBackSeconds: Int,
    skipForwardSeconds: Int,
    displayedPos: Long,
    bufferedMs: Long,
    durationMs: Long,
    remainingMs: Long,
    showElapsedTime: Boolean,
    streamProfile: StreamProfile,
    playbackSpeed: Float,
    sleepOption: SleepTimerOption,
    sleepRemainingMin: Int,
    qualityBadgeText: String,
    hasActiveSub: Boolean,
    playPauseFocusRequester: FocusRequester,
    onBack: () -> Unit,
    onUnlock: () -> Unit,
    onLock: () -> Unit,
    onToggleOrientation: () -> Unit,
    onEnterPip: () -> Unit,
    onCycleResize: () -> Unit,
    onSeekByDelta: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onScrub: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onToggleElapsedTime: () -> Unit,
    onOpenDrawer: (PlayerDrawerTab) -> Unit
) {
    val context = LocalContext.current
    AnimatedVisibility(
        visible = visible,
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
                        .bouncyClickable(onClick = onUnlock)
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
                                    onError = { onLogoError() },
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
                                onClick = onLock
                            )
                            MinimalHudIconButton(
                                icon = Icons.Default.ScreenRotation,
                                contentDescription = "Rotate orientation",
                                onClick = onToggleOrientation
                            )
                            MinimalHudIconButton(
                                icon = Icons.Default.PictureInPictureAlt,
                                contentDescription = "Picture-in-Picture",
                                onClick = onEnterPip
                            )
                        }
                        MinimalHudIconButton(
                            icon = Icons.Default.Fullscreen,
                            contentDescription = "Aspect ratio $currentResizeLabel",
                            onClick = onCycleResize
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
                        onClick = { onSeekByDelta(-skipBackSeconds * 1000L) }
                    )

                    MinimalHudIconButton(
                        icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        iconSize = 54.dp,
                        hitSize = 72.dp,
                        modifier = Modifier.focusRequester(playPauseFocusRequester),
                        onClick = onTogglePlayPause
                    )

                    MinimalHudIconButton(
                        icon = Icons.Default.Forward30,
                        contentDescription = "Forward $skipForwardSeconds seconds",
                        iconSize = 36.dp,
                        hitSize = 56.dp,
                        onClick = { onSeekByDelta(skipForwardSeconds * 1000L) }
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CinemaSeekBar(
                            positionMs = displayedPos,
                            bufferedMs = bufferedMs,
                            durationMs = durationMs,
                            onScrub = onScrub,
                            onScrubEnd = onScrubEnd,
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
                                .clickable(onClick = onToggleElapsedTime)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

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
                                onClick = { onOpenDrawer(PlayerDrawerTab.SETTINGS) }
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .bouncyClickable(scaleDown = 0.9f) {
                                        onOpenDrawer(PlayerDrawerTab.SPEED)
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
                                        onOpenDrawer(PlayerDrawerTab.SLEEP)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .bouncyClickable(scaleDown = 0.94f) {
                                        onOpenDrawer(if (isSmb) PlayerDrawerTab.INFO else PlayerDrawerTab.SETTINGS)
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

                            MinimalHudIconButton(
                                icon = Icons.Default.Subtitles,
                                contentDescription = "Audio and subtitles",
                                tint = if (hasActiveSub) CinemaAmber else Color.White,
                                onClick = { onOpenDrawer(PlayerDrawerTab.TRACKS) }
                            )

                            MinimalHudIconButton(
                                icon = Icons.Default.Info,
                                contentDescription = "Media info",
                                onClick = { onOpenDrawer(PlayerDrawerTab.INFO) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlayerErrorOverlay(
    errorMessage: String,
    errorDetail: String?,
    isOffline: Boolean,
    isSmb: Boolean,
    isHls: Boolean,
    directPlayOnly: Boolean,
    preferExtensionDecoders: Boolean,
    canOpenExternalPlayer: Boolean,
    onRetry: () -> Unit,
    onSwitchDirectPlay: () -> Unit,
    onEnableFfmpegMode: () -> Unit,
    onSwitchHls720: () -> Unit,
    onOpenExternalPlayer: () -> Unit,
    onClose: () -> Unit
) {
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
                Text(errorMessage, color = TextSecondary, fontSize = 13.sp)
                if (!errorDetail.isNullOrBlank()) {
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
                            text = errorDetail,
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
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Retry", fontWeight = FontWeight.SemiBold)
                    }
                    if (!isOffline && !isSmb && isHls) {
                        TextButton(onClick = onSwitchDirectPlay) {
                            Text("Direct Play", color = CinemaAmber, fontWeight = FontWeight.SemiBold)
                        }
                    } else if (!preferExtensionDecoders) {
                        TextButton(onClick = onEnableFfmpegMode) {
                            Text("FFmpeg Mode", color = CinemaAmber, fontWeight = FontWeight.SemiBold)
                        }
                    } else if (!isOffline && !isSmb && !directPlayOnly) {
                        TextButton(onClick = onSwitchHls720) {
                            Text("HLS 720p", color = CinemaAmber, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    TextButton(onClick = onClose) {
                        Text("Close", color = TextPrimary)
                    }
                }
                if (canOpenExternalPlayer) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onOpenExternalPlayer) {
                        Text("Open in External Player (VLC / MX / Nova)", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun MinimalHudIconButton(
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

@Composable
internal fun SideVerticalSliderPill(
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

@Composable
internal fun CinemaSeekBar(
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
                    onDragEnd = { onScrubEnd(lastDraggedMs) },
                    onDragCancel = { onScrubEnd(lastDraggedMs) }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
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
