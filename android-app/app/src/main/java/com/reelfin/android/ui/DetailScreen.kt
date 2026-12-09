package com.reelfin.android.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelfin.android.data.JellyfinClient
import com.reelfin.android.data.MediaOrigin
import com.reelfin.android.data.ServerSession
import com.reelfin.android.data.UnifiedMediaItem
import com.reelfin.android.data.UnifiedMediaMapper
import com.reelfin.android.smb.OfflineDownloadRecord
import com.reelfin.android.smb.SmbCatalogDatabase
import com.reelfin.android.smb.SmbLibraryScraper
import com.reelfin.android.tv.LocalIsTv
import com.reelfin.android.ui.theme.CarbonElevated
import com.reelfin.android.ui.theme.CarbonSurface
import com.reelfin.android.ui.theme.CinemaAmber
import com.reelfin.android.ui.theme.HairlineBorder
import com.reelfin.android.ui.theme.ObsidianBg
import com.reelfin.android.ui.theme.TextPrimary
import com.reelfin.android.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
internal fun DetailScreen(
    jellyfinSession: ServerSession?,
    smbDb: SmbCatalogDatabase,
    initialItem: UnifiedMediaItem,
    offlineDownloads: Map<String, OfflineDownloadRecord>,
    onStartDownload: (UnifiedMediaItem) -> Unit,
    onCancelOrDeleteDownload: (String) -> Unit,
    onBack: () -> Unit,
    onPlay: (UnifiedMediaItem, UnifiedMediaItem?) -> Unit,
    onMetadataUpdated: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val isTv = LocalIsTv.current
    val horizontalPad = if (isTv) 36.dp else 20.dp
    val isSmb = initialItem.origin == MediaOrigin.SMB

    var item by remember(initialItem.id) { mutableStateOf(initialItem) }
    var isFavorite by remember(initialItem.id) { mutableStateOf(initialItem.isFavorite) }
    var isPlayed by remember(initialItem.id) { mutableStateOf(initialItem.isPlayed) }
    var seasons by remember(initialItem.id) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var selectedSeasonKey by remember(initialItem.id) { mutableStateOf<String?>(null) }
    var episodes by remember(initialItem.id) { mutableStateOf<List<UnifiedMediaItem>>(initialItem.smbEpisodes) }
    var isLoadingEpisodes by remember(initialItem.id) {
        mutableStateOf(!isSmb && initialItem.type == "Series")
    }
    var episodesError by remember(initialItem.id) { mutableStateOf<String?>(null) }
    var episodesReloadTick by remember(initialItem.id) { mutableIntStateOf(0) }
    var showFixMatch by remember { mutableStateOf(false) }

    fun inheritTechSpecsFrom(eps: List<UnifiedMediaItem>) {
        val epSpec = eps.firstOrNull {
            !it.resolutionLabel.isNullOrBlank() || !it.hdrLabel.isNullOrBlank() || !it.audioLabel.isNullOrBlank()
        } ?: return
        if (item.resolutionLabel.isNullOrBlank() || item.hdrLabel.isNullOrBlank() || item.audioLabel.isNullOrBlank()) {
            item = item.copy(
                resolutionLabel = item.resolutionLabel ?: epSpec.resolutionLabel,
                hdrLabel = item.hdrLabel ?: epSpec.hdrLabel,
                audioLabel = item.audioLabel ?: epSpec.audioLabel
            )
        }
    }

    LaunchedEffect(initialItem.id, episodesReloadTick) {
        if (!isSmb && jellyfinSession != null && initialItem.jellyfinItem != null) {
            val service = JellyfinClient.createService(jellyfinSession.serverUrl)
            val auth = JellyfinClient.authHeader(jellyfinSession.deviceId, jellyfinSession.accessToken)
            if (episodesReloadTick == 0) {
                runCatching {
                    val full = service.getItemDetail(auth, jellyfinSession.userId, initialItem.jellyfinItem.id)
                    val mapped = UnifiedMediaMapper.fromJellyfin(jellyfinSession, full)
                    item = mapped
                    isFavorite = mapped.isFavorite
                    isPlayed = mapped.isPlayed
                }
            }
            if (initialItem.type == "Series") {
                isLoadingEpisodes = true
                episodesError = null
                runCatching {
                    val fetchedSeasons = runCatching {
                        service.getSeriesSeasons(auth, initialItem.jellyfinItem.id, jellyfinSession.userId).items
                    }.getOrDefault(emptyList())
                    seasons = fetchedSeasons.map { it.id to it.name }

                    val defaultSeason = fetchedSeasons.firstOrNull { it.episodeNumber == 1 }
                        ?: fetchedSeasons.firstOrNull {
                            val num = it.episodeNumber
                            (num != null && num > 0) && !it.name.equals("Specials", ignoreCase = true)
                        }
                        ?: fetchedSeasons.firstOrNull()

                    val targetSeasonId = selectedSeasonKey?.takeIf { key ->
                        fetchedSeasons.any { it.id == key }
                    } ?: defaultSeason?.id
                    selectedSeasonKey = targetSeasonId

                    var fetchedEps = service.getSeriesEpisodes(
                        auth,
                        initialItem.jellyfinItem.id,
                        jellyfinSession.userId,
                        targetSeasonId
                    ).items.map { UnifiedMediaMapper.fromJellyfin(jellyfinSession, it) }

                    if (fetchedEps.isEmpty() && targetSeasonId != null) {
                        val allSeriesEps = service.getSeriesEpisodes(
                            auth,
                            initialItem.jellyfinItem.id,
                            jellyfinSession.userId,
                            null
                        ).items.map { UnifiedMediaMapper.fromJellyfin(jellyfinSession, it) }
                        if (allSeriesEps.isNotEmpty()) {
                            fetchedEps = allSeriesEps
                        }
                    }

                    episodes = fetchedEps
                    inheritTechSpecsFrom(fetchedEps)
                }.onFailure { err ->
                    episodesError = err.message?.takeIf { it.isNotBlank() } ?: "Could not load episodes from Jellyfin."
                }
                isLoadingEpisodes = false
            }
        } else if (isSmb && initialItem.type == "Series") {
            val seasonNums = initialItem.smbEpisodes.map { it.seasonNumber ?: 1 }.distinct().sorted()
            seasons = seasonNums.map { num ->
                num.toString() to if (num == 0) "Specials" else "Season $num"
            }
            val defaultSeason = (seasonNums.firstOrNull { it > 0 } ?: seasonNums.firstOrNull())?.toString()
            selectedSeasonKey = defaultSeason
            episodes = initialItem.smbEpisodes.filter { (it.seasonNumber ?: 1).toString() == defaultSeason }
            isLoadingEpisodes = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 44.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    CinemaArtwork(
                        url = item.backdropUrl.ifBlank { item.posterUrl },
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to ObsidianBg.copy(alpha = 0.55f),
                                        0.35f to Color.Transparent,
                                        1.0f to ObsidianBg
                                    )
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .padding(horizontal = horizontalPad)
                        .navigationBarsPadding()
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    val meta = listOfNotNull(
                        item.productionYear?.toString(),
                        item.officialRating,
                        if (item.runtimeSeconds > 0 && item.type != "Series") "${item.runtimeSeconds / 60}m" else null,
                        item.communityRating?.let { "${String.format("%.1f", it)} / 10" },
                        item.genres.take(3).joinToString(", ").ifBlank { null }
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    val techBadges = listOfNotNull(
                        item.resolutionLabel?.let { it to it.equals("4K", ignoreCase = true) },
                        item.hdrLabel?.let { it to true },
                        item.audioLabel?.let { it to (it.contains("Dolby", ignoreCase = true) || it.contains("DTS", ignoreCase = true) || it.contains("TrueHD", ignoreCase = true)) },
                        item.origin.label to false
                    )
                    if (techBadges.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            techBadges.forEach { (label, highlighted) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (highlighted) CinemaAmber.copy(alpha = 0.14f) else CarbonSurface)
                                        .border(
                                            1.dp,
                                            if (highlighted) CinemaAmber.copy(alpha = 0.52f) else HairlineBorder,
                                            RoundedCornerShape(7.dp)
                                        )
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (highlighted) CinemaAmber else TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.3.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    val primaryEpisode = if (item.type == "Series") {
                        episodes.firstOrNull { !it.isPlayed } ?: episodes.firstOrNull()
                    } else null
                    val primaryTarget = primaryEpisode ?: item
                    val primaryNext = if (item.type == "Series" && primaryEpisode != null) {
                        val idx = episodes.indexOfFirst { it.id == primaryEpisode.id }
                        if (idx >= 0 && idx + 1 < episodes.size) episodes[idx + 1] else null
                    } else null

                    val playButtonLabel = when {
                        item.type == "Series" && isLoadingEpisodes && episodes.isEmpty() -> "Loading Episodes..."
                        item.type == "Series" && episodesError != null && episodes.isEmpty() -> "Retry Loading Episodes"
                        item.type == "Series" && primaryEpisode != null -> {
                            val prefix = if (!primaryEpisode.isPlayed && primaryEpisode.playbackPositionSeconds > 15) "Resume" else "Play"
                            "$prefix S${primaryEpisode.seasonNumber ?: 1} E${primaryEpisode.episodeNumber ?: 1}"
                        }
                        item.type == "Series" -> "Play S1 E1"
                        !isPlayed && item.playbackPositionSeconds > 15 -> "Resume Playback"
                        else -> "Play Now"
                    }

                    Surface(
                        color = if (item.type == "Series" && isLoadingEpisodes && episodes.isEmpty()) {
                            CinemaAmber.copy(alpha = 0.65f)
                        } else CinemaAmber,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable {
                                when {
                                    item.type == "Series" && isLoadingEpisodes && episodes.isEmpty() -> Unit
                                    item.type == "Series" && episodesError != null && episodes.isEmpty() -> {
                                        episodesReloadTick++
                                    }
                                    else -> onPlay(primaryTarget, primaryNext)
                                }
                            }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 15.dp)
                        ) {
                            if (item.type == "Series" && isLoadingEpisodes && episodes.isEmpty()) {
                                CircularProgressIndicator(
                                    color = ObsidianBg,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = playButtonLabel,
                                color = ObsidianBg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (isFavorite) CinemaAmber.copy(alpha = 0.5f) else HairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .bouncyClickable {
                                    val nextFav = !isFavorite
                                    isFavorite = nextFav
                                    scope.launch(Dispatchers.IO) {
                                        if (isSmb) {
                                            if (item.type == "Series" && item.smbSeriesKey != null) {
                                                smbDb.setSeriesFavorite(item.smbSeriesKey!!, nextFav)
                                            } else {
                                                smbDb.setFavorite(item.id, nextFav)
                                            }
                                        } else if (jellyfinSession != null && item.jellyfinItem != null) {
                                            runCatching {
                                                val service = JellyfinClient.createService(jellyfinSession.serverUrl)
                                                val auth = JellyfinClient.authHeader(jellyfinSession.deviceId, jellyfinSession.accessToken)
                                                if (nextFav) service.addFavorite(auth, jellyfinSession.userId, item.jellyfinItem!!.id)
                                                else service.removeFavorite(auth, jellyfinSession.userId, item.jellyfinItem!!.id)
                                            }
                                        }
                                    }
                                }
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = null,
                                    tint = if (isFavorite) CinemaAmber else TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isFavorite) "In My List" else "My List", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .bouncyClickable {
                                    val nextPlayed = !isPlayed
                                    isPlayed = nextPlayed
                                    scope.launch(Dispatchers.IO) {
                                        if (isSmb) {
                                            if (item.type == "Series") {
                                                item.smbEpisodes.forEach { ep -> smbDb.setWatched(ep.id, nextPlayed) }
                                            } else {
                                                smbDb.setWatched(item.id, nextPlayed)
                                            }
                                        } else if (jellyfinSession != null && item.jellyfinItem != null) {
                                            runCatching {
                                                val service = JellyfinClient.createService(jellyfinSession.serverUrl)
                                                val auth = JellyfinClient.authHeader(jellyfinSession.deviceId, jellyfinSession.accessToken)
                                                if (nextPlayed) service.markPlayed(auth, jellyfinSession.userId, item.jellyfinItem!!.id)
                                                else service.markUnplayed(auth, jellyfinSession.userId, item.jellyfinItem!!.id)
                                            }
                                        }
                                    }
                                }
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlayed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isPlayed) "Unwatched" else "Watched", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (!isTv && item.type != "Series") {
                        Spacer(Modifier.height(10.dp))
                        DownloadActionButton(
                            record = offlineDownloads[item.id],
                            onStartDownload = { onStartDownload(item) },
                            onCancelOrDelete = { onCancelOrDeleteDownload(item.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (isSmb) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable { showFixMatch = true }
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 11.dp)
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Fix Match", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (!item.overview.isNullOrBlank()) {
                        Text(
                            text = item.overview!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary.copy(alpha = 0.86f),
                            modifier = Modifier.padding(top = 20.dp)
                        )
                    }

                    val cast = item.cast.take(8)
                    if (cast.isNotEmpty()) {
                        Text(
                            text = "Cast & Crew",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(top = 22.dp, bottom = 10.dp)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(cast) { person ->
                                Surface(
                                    color = CarbonSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, HairlineBorder)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                        Text(person.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text(person.role ?: person.type ?: "Cast", color = TextSecondary, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (seasons.size > 1) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(seasons, key = { it.first.ifBlank { it.second } }) { (seasonKey, seasonLabel) ->
                            val isSelected = seasonKey == selectedSeasonKey
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) CinemaAmber else CarbonSurface)
                                    .border(1.dp, if (isSelected) CinemaAmber else HairlineBorder, RoundedCornerShape(12.dp))
                                    .bouncyClickable(
                                        scaleDown = 0.95f,
                                        focusShape = RoundedCornerShape(12.dp),
                                        focusScale = 1.05f
                                    ) {
                                        selectedSeasonKey = seasonKey
                                        if (isSmb) {
                                            episodes = item.smbEpisodes.filter { (it.seasonNumber ?: 1).toString() == seasonKey }
                                        } else if (jellyfinSession != null && item.jellyfinItem != null) {
                                            scope.launch {
                                                isLoadingEpisodes = true
                                                episodesError = null
                                                runCatching {
                                                    val service = JellyfinClient.createService(jellyfinSession.serverUrl)
                                                    val fetched = service.getSeriesEpisodes(
                                                        JellyfinClient.authHeader(jellyfinSession.deviceId, jellyfinSession.accessToken),
                                                        item.jellyfinItem!!.id,
                                                        jellyfinSession.userId,
                                                        seasonKey
                                                    ).items.map { UnifiedMediaMapper.fromJellyfin(jellyfinSession, it) }
                                                    episodes = fetched
                                                    inheritTechSpecsFrom(fetched)
                                                }.onFailure { err ->
                                                    episodesError = err.message?.takeIf { it.isNotBlank() }
                                                        ?: "Could not load season episodes."
                                                }
                                                isLoadingEpisodes = false
                                            }
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = seasonLabel,
                                    color = if (isSelected) ObsidianBg else TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (item.type == "Series") {
                item { SectionTitle("Episodes") }

                if (isLoadingEpisodes) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = CinemaAmber,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Loading episodes...",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else if (episodesError != null) {
                    item {
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Could not load episodes",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = episodesError!!,
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Button(
                                    onClick = { episodesReloadTick++ },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Retry", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                } else if (episodes.isEmpty()) {
                    item {
                        Text(
                            text = "No episodes found for this season.",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    items(episodes.indices.toList(), key = { idx -> "${episodes[idx].id}-$idx" }) { idx ->
                        val ep = episodes[idx]
                        val nextEp = if (idx + 1 < episodes.size) episodes[idx + 1] else null
                        val runtimeMin = if (ep.runtimeSeconds >= 60L) "${ep.runtimeSeconds / 60L}m" else null
                        val epBadges = listOfNotNull(
                            ep.resolutionLabel?.let { it to it.equals("4K", ignoreCase = true) },
                            ep.hdrLabel?.let { (if (it == "Dolby Vision") "DV" else it) to true },
                            ep.audioLabel?.let {
                                it to (it.contains("Dolby", ignoreCase = true) || it.contains("DTS", ignoreCase = true) || it.contains("TrueHD", ignoreCase = true))
                            }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad, vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .bouncyClickable(
                                    scaleDown = 0.98f,
                                    focusShape = RoundedCornerShape(14.dp),
                                    focusScale = 1.015f
                                ) { onPlay(ep, nextEp) }
                                .padding(horizontal = if (isTv) 10.dp else 0.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(136.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                            ) {
                                CinemaArtwork(
                                    url = ep.backdropUrl.ifBlank { ep.posterUrl },
                                    contentDescription = ep.name,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (ep.isPlayed) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(ObsidianBg.copy(alpha = 0.82f))
                                            .border(1.dp, CinemaAmber.copy(alpha = 0.5f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Watched",
                                            tint = CinemaAmber,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                val pct = (ep.playedPercentage / 100.0).toFloat().coerceIn(0f, 1f)
                                if (pct > 0.02f && pct < 0.96f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .background(Color.White.copy(alpha = 0.2f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct)
                                                .height(3.dp)
                                                .background(CinemaAmber)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ep.episodeNumber ?: ""}. ${ep.name}".trimStart('.', ' '),
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (runtimeMin != null || epBadges.isNotEmpty()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        if (runtimeMin != null) {
                                            Text(
                                                text = runtimeMin,
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        epBadges.forEach { (badgeText, highlighted) ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(
                                                        if (highlighted) CinemaAmber.copy(alpha = 0.14f) else CarbonElevated
                                                    )
                                                    .border(
                                                        0.75.dp,
                                                        if (highlighted) CinemaAmber.copy(alpha = 0.48f) else HairlineBorder,
                                                        RoundedCornerShape(5.dp)
                                                    )
                                                    .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                            ) {
                                                Text(
                                                    text = badgeText,
                                                    color = if (highlighted) CinemaAmber else TextSecondary,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                                if (!ep.overview.isNullOrBlank()) {
                                    Text(
                                        text = ep.overview!!,
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                            }
                            if (!isTv) {
                                Spacer(Modifier.width(8.dp))
                                EpisodeDownloadIconButton(
                                    record = offlineDownloads[ep.id],
                                    onStartDownload = { onStartDownload(ep) },
                                    onCancelOrDelete = { onCancelOrDeleteDownload(ep.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        GlassIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .align(Alignment.TopStart)
        )
    }

    if (showFixMatch && isSmb) {
        FixMatchDialog(
            initialQuery = item.name,
            isTv = item.type == "Series",
            onDismiss = { showFixMatch = false },
            onSelectCandidate = { candidate ->
                showFixMatch = false
                scope.launch {
                    SmbLibraryScraper.applyManualMatch(
                        candidate = candidate,
                        isTv = item.type == "Series",
                        targetRecord = item.smbRecord,
                        targetSeriesKey = item.smbSeriesKey,
                        db = smbDb
                    )
                    onMetadataUpdated()
                }
            }
        )
    }
}
