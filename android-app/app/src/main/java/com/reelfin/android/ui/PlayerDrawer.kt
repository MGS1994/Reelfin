package com.reelfin.android.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelfin.android.data.ChapterInfo
import com.reelfin.android.data.JellyfinItem
import com.reelfin.android.data.PlaybackPreferences
import com.reelfin.android.data.UnifiedMediaItem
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
internal fun PlayerSettingsDrawer(
    visible: Boolean,
    drawerTab: PlayerDrawerTab?,
    trackSubTab: Int,
    onSelectTrackSubTab: (Int) -> Unit,
    telemetry: LiveMediaTelemetry,
    isTv: Boolean,
    isOffline: Boolean,
    isSmb: Boolean,
    directPlayOnly: Boolean,
    effectiveProfile: StreamProfile,
    streamProfile: StreamProfile,
    preferExtensionDecoders: Boolean,
    activeDirectEndpointLabel: String,
    embeddedAudioTracks: List<EmbeddedTrackOption>,
    embeddedSubtitleTracks: List<EmbeddedTrackOption>,
    jfItem: JellyfinItem?,
    selectedServerAudioIndex: Int?,
    selectedExternalSubIndex: Int?,
    hasActiveSub: Boolean,
    subtitleOffsetMs: Long,
    playbackPreferences: PlaybackPreferences,
    matchedDisplayHz: Float?,
    resizeLabels: List<String>,
    resizeModeIndex: Int,
    chapters: List<ChapterInfo>,
    playbackSpeed: Float,
    sleepOption: SleepTimerOption,
    initialItem: UnifiedMediaItem,
    onDismiss: () -> Unit,
    onSelectEmbeddedAudio: (EmbeddedTrackOption) -> Unit,
    onSelectServerAudio: (Int) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSelectEmbeddedSubtitle: (EmbeddedTrackOption) -> Unit,
    onSelectExternalSubtitle: (Int) -> Unit,
    onUpdateSubtitleOffset: (Long) -> Unit,
    onUpdatePreferences: (PlaybackPreferences) -> Unit,
    onToggleTvAutoFrameRate: (Boolean) -> Unit,
    onSetPreferExtensionDecoders: (Boolean) -> Unit,
    onToggleDirectPlayOnly: (Boolean) -> Unit,
    onSelectStreamProfile: (StreamProfile) -> Unit,
    onOpenExternalPlayer: () -> Unit,
    onSelectResizeMode: (Int) -> Unit,
    onSeekChapter: (Long) -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectSleepOption: (SleepTimerOption) -> Unit,
    onShowToast: (String) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInHorizontally { it / 2 },
        exit = fadeOut() + slideOutHorizontally { it / 2 },
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(onClick = onDismiss)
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
                val currentResizeLabel = resizeLabels.getOrElse(resizeModeIndex) { "Fit" }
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
                                        ) { onSelectTrackSubTab(idx) }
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
                                                onClick = { onSelectEmbeddedAudio(opt) }
                                            )
                                        }
                                    } else if (!isOffline && !isSmb && !directPlayOnly && !jfItem?.audioStreams.isNullOrEmpty()) {
                                        items(jfItem?.audioStreams.orEmpty(), key = { "srv-aud-${it.index}" }) { track ->
                                            val title = track.displayTitle
                                                ?: "${track.language?.uppercase() ?: "Audio"} · ${track.codec?.uppercase() ?: ""}"
                                            DrawerOptionRow(
                                                label = title,
                                                selected = selectedServerAudioIndex == track.index,
                                                onClick = { onSelectServerAudio(track.index) }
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
                                            onClick = onDisableSubtitles
                                        )
                                    }
                                    if (embeddedSubtitleTracks.isNotEmpty()) {
                                        items(embeddedSubtitleTracks) { opt ->
                                            DrawerOptionRow(
                                                label = opt.label,
                                                selected = opt.selected && selectedExternalSubIndex == null,
                                                onClick = { onSelectEmbeddedSubtitle(opt) }
                                            )
                                        }
                                    }
                                    if (!isOffline && !isSmb) {
                                        items(jfItem?.subtitleStreams.orEmpty(), key = { "ext-sub-${it.index}" }) { track ->
                                            DrawerOptionRow(
                                                label = track.displayTitle ?: track.language?.uppercase() ?: "Subtitle ${track.index}",
                                                selected = selectedExternalSubIndex == track.index,
                                                onClick = { onSelectExternalSubtitle(track.index) }
                                            )
                                        }
                                    }
                                } else {
                                    item { DrawerSectionHeader("Subtitle Sync Delay") }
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
                                                onUpdateSubtitleOffset((subtitleOffsetMs - 250L).coerceIn(-10_000L, 10_000L))
                                            }
                                            Text(
                                                text = String.format("%+.2fs", subtitleOffsetMs / 1000.0),
                                                color = if (subtitleOffsetMs != 0L) CinemaAmber else TextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            DrawerMiniPill("+250ms") {
                                                onUpdateSubtitleOffset((subtitleOffsetMs + 250L).coerceIn(-10_000L, 10_000L))
                                            }
                                            DrawerMiniPill("Reset", highlight = subtitleOffsetMs != 0L) {
                                                onUpdateSubtitleOffset(0L)
                                            }
                                        }
                                    }
                                    item { DrawerSectionHeader("Text Size") }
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
                                    item { DrawerSectionHeader("Text Color") }
                                    item {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            listOf("White" to "white", "Amber" to "amber", "Yellow" to "yellow", "Cyan" to "cyan").forEach { (lbl, key) ->
                                                DrawerChipButton(lbl, playbackPreferences.subtitleColorKey == key, Modifier.weight(1f)) {
                                                    onUpdatePreferences(playbackPreferences.copy(subtitleColorKey = key))
                                                }
                                            }
                                        }
                                    }
                                    item { DrawerSectionHeader("Background") }
                                    item {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            listOf("None" to "none", "Frosted" to "frosted", "Solid" to "solid").forEach { (lbl, key) ->
                                                DrawerChipButton(lbl, playbackPreferences.subtitleBgStyle == key, Modifier.weight(1f)) {
                                                    onUpdatePreferences(playbackPreferences.copy(subtitleBgStyle = key))
                                                }
                                            }
                                        }
                                    }
                                    item { DrawerSectionHeader("Vertical Position") }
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
                                item { DrawerSectionHeader("Dialogue Audio Boost") }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        listOf(0 to "Off", 3 to "+3dB", 6 to "+6dB", 9 to "+9dB", 12 to "+12dB").forEach { (db, lbl) ->
                                            DrawerChipButton(lbl, playbackPreferences.audioBoostDb == db, Modifier.weight(1f)) {
                                                onUpdatePreferences(playbackPreferences.copy(audioBoostDb = db))
                                                onShowToast(if (db == 0) "Audio Boost Off" else "Audio Boost +${db} dB")
                                            }
                                        }
                                    }
                                }

                                if (isTv) {
                                    item { DrawerSectionHeader("TV Display Sync") }
                                    item {
                                        DrawerOptionRow(
                                            label = "Auto Frame-Rate Matching (24Hz / 60Hz)",
                                            selected = playbackPreferences.tvAutoFrameRate,
                                            onClick = { onToggleTvAutoFrameRate(!playbackPreferences.tvAutoFrameRate) }
                                        )
                                    }
                                }

                                item { DrawerSectionHeader("Decoder Compatibility") }
                                item {
                                    DrawerOptionRow(
                                        label = "Hardware + FFmpeg Fallback (Auto)",
                                        selected = !preferExtensionDecoders,
                                        onClick = { onSetPreferExtensionDecoders(false) }
                                    )
                                }
                                item {
                                    DrawerOptionRow(
                                        label = "Prefer FFmpeg Software Decoders",
                                        selected = preferExtensionDecoders,
                                        onClick = { onSetPreferExtensionDecoders(true) }
                                    )
                                }

                                if (!isOffline && !isSmb) {
                                    item { DrawerSectionHeader("Direct Play & Stream Quality") }
                                    item {
                                        DrawerOptionRow(
                                            label = "Direct Play Only (No Transcoding)",
                                            selected = directPlayOnly,
                                            onClick = { onToggleDirectPlayOnly(!directPlayOnly) }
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
                                                onClick = { onSelectStreamProfile(profile) }
                                            )
                                        }
                                    }
                                    item { DrawerSectionHeader("External Player") }
                                    item {
                                        DrawerOptionRow(
                                            label = "Open in External Player (VLC / MX / Nova)",
                                            selected = false,
                                            onClick = onOpenExternalPlayer
                                        )
                                    }
                                }

                                item { DrawerSectionHeader("Video Aspect Ratio") }
                                items(resizeLabels.indices.toList()) { idx ->
                                    DrawerOptionRow(
                                        label = resizeLabels[idx],
                                        selected = resizeModeIndex == idx,
                                        onClick = { onSelectResizeMode(idx) }
                                    )
                                }

                                if (chapters.isNotEmpty()) {
                                    item { DrawerSectionHeader("Chapters") }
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
                                                    onSeekChapter(ch.startSeconds * 1000L)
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
                                        onClick = { onSelectPlaybackSpeed(rate) }
                                    )
                                }
                            }

                            PlayerDrawerTab.SLEEP -> {
                                items(SleepTimerOption.entries) { option ->
                                    DrawerOptionRow(
                                        label = option.label,
                                        selected = sleepOption == option,
                                        onClick = { onSelectSleepOption(option) }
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

@Composable
internal fun DrawerSectionHeader(title: String) {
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
internal fun MediaInfoRow(label: String, value: String) {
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
internal fun DrawerOptionRow(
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
internal fun DrawerMiniPill(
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
internal fun DrawerChipButton(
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
