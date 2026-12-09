package com.reelfin.android.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelfin.android.data.UnifiedMediaItem
import com.reelfin.android.smb.SmbScrapeProgress
import com.reelfin.android.tv.LocalIsTv
import com.reelfin.android.ui.theme.CarbonSurface
import com.reelfin.android.ui.theme.CinemaAmber
import com.reelfin.android.ui.theme.GlassSurface
import com.reelfin.android.ui.theme.HairlineBorder
import com.reelfin.android.ui.theme.ObsidianBg
import com.reelfin.android.ui.theme.TextMuted
import com.reelfin.android.ui.theme.TextPrimary
import com.reelfin.android.ui.theme.TextSecondary
import com.reelfin.android.viewmodel.NavTab
import com.reelfin.android.viewmodel.SourceFilter

@Composable
internal fun ErrorEmptyState(
    message: String,
    onRetry: () -> Unit,
    onSwitchServer: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CarbonSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, HairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Server Unreachable", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text(message, color = TextSecondary, fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Retry", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(onClick = onSwitchServer, shape = RoundedCornerShape(12.dp)) {
                        Text("Sources", color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeScreen(
    hasBothSources: Boolean,
    hasSmb: Boolean,
    sourceFilter: SourceFilter,
    onSourceFilterChange: (SourceFilter) -> Unit,
    scrapeProgress: SmbScrapeProgress,
    resumeItems: List<UnifiedMediaItem>,
    nextUpItems: List<UnifiedMediaItem>,
    libraryItems: List<UnifiedMediaItem>,
    collections: List<UnifiedMediaItem>,
    downloadBadgeCount: Int,
    onSelect: (UnifiedMediaItem) -> Unit,
    onSelectCollection: (UnifiedMediaItem) -> Unit,
    onPlay: (UnifiedMediaItem) -> Unit,
    onOpenFolders: () -> Unit,
    onOpenDownloads: () -> Unit,
    onRefresh: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val isTv = LocalIsTv.current
    val horizontalPad = if (isTv) 32.dp else 20.dp
    val posterWidth = if (isTv) 156.dp else 132.dp
    val featured = remember(libraryItems) { libraryItems.take(5) }
    val recentlyAdded = remember(libraryItems) {
        libraryItems.sortedByDescending { it.dateAddedMs }.take(15)
    }
    val movies = remember(libraryItems) { libraryItems.filter { it.type == "Movie" } }
    val series = remember(libraryItems) { libraryItems.filter { it.type == "Series" } }
    val favorites = remember(libraryItems) { libraryItems.filter { it.isFavorite } }

    val listState = rememberLazyListState()
    val isHeaderSolid by remember(featured.size) {
        derivedStateOf {
            featured.isEmpty() ||
                listState.firstVisibleItemIndex > 0 ||
                listState.firstVisibleItemScrollOffset > 140
        }
    }
    val headerBg by animateColorAsState(
        targetValue = if (isHeaderSolid) ObsidianBg.copy(alpha = 0.94f) else Color.Transparent,
        animationSpec = tween(180),
        label = "homeHeaderBg"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        if (libraryItems.isEmpty() && resumeItems.isEmpty() && hasSmb) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Your SMB Library is Ready", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Open Folders to connect a NAS/PC share and tap \"Index & Scrape This Folder\" to populate Movies and TV Shows automatically.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onOpenFolders,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Open SMB Folders", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (isTv) 42.dp else 112.dp)
            ) {
                if (featured.isNotEmpty()) {
                    item {
                        HeroCarousel(
                            items = featured,
                            onSelect = onSelect,
                            onPlay = onPlay
                        )
                    }
                } else {
                    item { Spacer(Modifier.statusBarsPadding().height(if (isTv) 24.dp else 72.dp)) }
                }

                if (hasBothSources) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad, vertical = 10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CarbonSurface)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                                .padding(4.dp)
                        ) {
                            SourceFilter.entries.forEach { sf ->
                                val active = sourceFilter == sf
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (active) CinemaAmber else Color.Transparent)
                                        .bouncyClickable(
                                            scaleDown = 0.96f,
                                            focusShape = RoundedCornerShape(9.dp),
                                            focusScale = 1.02f
                                        ) { onSourceFilterChange(sf) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sf.label,
                                        color = if (active) ObsidianBg else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (scrapeProgress.isRunning) {
                    item {
                        Surface(
                            color = CinemaAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CinemaAmber.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                CircularProgressIndicator(color = CinemaAmber, strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Scraping SMB ${scrapeProgress.scannedCount}/${scrapeProgress.totalCount} · ${scrapeProgress.currentLabel}",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (resumeItems.isNotEmpty()) {
                    item {
                        SectionTitle("Continue Watching")
                        LandscapeRow(items = resumeItems, onClick = onPlay)
                    }
                }

                if (nextUpItems.isNotEmpty()) {
                    item {
                        SectionTitle("Next Up")
                        LandscapeRow(items = nextUpItems, onClick = onPlay)
                    }
                }

                if (recentlyAdded.isNotEmpty()) {
                    item {
                        SectionTitle("Recently Added")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 14.dp)
                        ) {
                            items(recentlyAdded, key = { "recent-${it.id}" }) { item ->
                                ModernPosterCard(
                                    item = item,
                                    modifier = Modifier.width(posterWidth),
                                    onClick = { onSelect(item) }
                                )
                            }
                        }
                    }
                }

                if (collections.isNotEmpty()) {
                    item {
                        SectionTitle("Collections & Box Sets")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 14.dp)
                        ) {
                            items(collections, key = { "col-${it.id}" }) { col ->
                                CollectionShelfCard(
                                    collection = col,
                                    modifier = Modifier.width(if (isTv) 280.dp else 236.dp),
                                    onClick = { onSelectCollection(col) }
                                )
                            }
                        }
                    }
                }

                if (movies.isNotEmpty()) {
                    item {
                        SectionTitle("Movies")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 14.dp)
                        ) {
                            items(movies, key = { it.id }) { item ->
                                ModernPosterCard(
                                    item = item,
                                    modifier = Modifier.width(posterWidth),
                                    onClick = { onSelect(item) }
                                )
                            }
                        }
                    }
                }

                if (series.isNotEmpty()) {
                    item {
                        SectionTitle("Series")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 14.dp)
                        ) {
                            items(series, key = { it.id }) { item ->
                                ModernPosterCard(
                                    item = item,
                                    modifier = Modifier.width(posterWidth),
                                    onClick = { onSelect(item) }
                                )
                            }
                        }
                    }
                }

                if (favorites.isNotEmpty() && hasSmb) {
                    item {
                        SectionTitle("My List")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 14.dp)
                        ) {
                            items(favorites, key = { "fav-${it.id}" }) { item ->
                                ModernPosterCard(
                                    item = item,
                                    modifier = Modifier.width(posterWidth),
                                    onClick = { onSelect(item) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isTv) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ReelFin",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box {
                            GlassIconButton(
                                icon = Icons.Default.Download,
                                contentDescription = "Offline downloads",
                                tint = if (downloadBadgeCount > 0) CinemaAmber else TextPrimary,
                                onClick = onOpenDownloads
                            )
                            if (downloadBadgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(CinemaAmber),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = downloadBadgeCount.coerceAtMost(9).toString(),
                                        color = ObsidianBg,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        GlassIconButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            onClick = onRefresh
                        )
                        GlassIconButton(
                            icon = Icons.Default.AccountCircle,
                            contentDescription = "Sources and account",
                            tint = CinemaAmber,
                            onClick = onOpenAccount
                        )
                    }
                }
                if (isHeaderSolid) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(HairlineBorder)
                    )
                }
            }
        }
    }
}

@Composable
internal fun HeroCarousel(
    items: List<UnifiedMediaItem>,
    onSelect: (UnifiedMediaItem) -> Unit,
    onPlay: (UnifiedMediaItem) -> Unit
) {
    val isTv = LocalIsTv.current
    val pagerState = rememberPagerState(pageCount = { items.size })

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isTv) 380.dp else 470.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = items[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!isTv) Modifier.clickable { onSelect(item) } else Modifier)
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
                                    0.0f to ObsidianBg.copy(alpha = 0.58f),
                                    0.28f to Color.Transparent,
                                    0.64f to ObsidianBg.copy(alpha = 0.72f),
                                    1.0f to ObsidianBg
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(
                            start = if (isTv) 32.dp else 20.dp,
                            end = if (isTv) 32.dp else 20.dp,
                            bottom = 32.dp
                        )
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOfNotNull(
                        item.productionYear?.toString(),
                        item.officialRating,
                        item.resolutionLabel,
                        item.origin.label,
                        item.genres.take(2).joinToString(", ").ifBlank { null }
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = CinemaAmber,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.bouncyClickable { onPlay(item) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play", color = ObsidianBg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }

                        Surface(
                            color = GlassSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.bouncyClickable { onSelect(item) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Details", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(items.size) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (active) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) CinemaAmber else Color.White.copy(alpha = 0.28f))
                    )
                }
            }
        }
    }
}

@Composable
internal fun BrowseScreen(
    tab: NavTab,
    libraryItems: List<UnifiedMediaItem>,
    searchQuery: String,
    downloadBadgeCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onSelect: (UnifiedMediaItem) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val isTv = LocalIsTv.current
    val horizontalPad = if (isTv) 32.dp else 20.dp
    var selectedGenre by remember(tab) { mutableStateOf("All") }
    var sortOption by remember(tab) { mutableStateOf(LibrarySortOption.NEWEST) }

    val baseItems = remember(tab, libraryItems) {
        when (tab) {
            NavTab.Movies -> libraryItems.filter { it.type == "Movie" }
            NavTab.Series -> libraryItems.filter { it.type == "Series" }
            NavTab.MyList -> libraryItems.filter { it.isFavorite }
            else -> libraryItems
        }
    }

    val genres = remember(baseItems) {
        listOf("All") + baseItems.flatMap { it.genres }.distinct().sorted().take(12)
    }

    val filtered = remember(baseItems, selectedGenre, searchQuery, sortOption, tab) {
        val matched = baseItems.filter { item ->
            val genreOk = selectedGenre == "All" || item.genres.contains(selectedGenre)
            val queryOk = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.genres.any { it.contains(searchQuery, ignoreCase = true) }
            val unwatchedOk = sortOption != LibrarySortOption.UNWATCHED || !item.isPlayed
            genreOk && queryOk && unwatchedOk
        }
        if (tab == NavTab.Movies || tab == NavTab.Series) {
            when (sortOption) {
                LibrarySortOption.NEWEST -> matched.sortedByDescending { it.dateAddedMs }
                LibrarySortOption.TITLE_AZ -> matched.sortedBy { it.name.lowercase() }
                LibrarySortOption.YEAR_DESC -> matched.sortedByDescending { it.productionYear ?: 0 }
                LibrarySortOption.RATING_DESC -> matched.sortedByDescending { it.communityRating ?: 0f }
                LibrarySortOption.UNWATCHED -> matched.sortedByDescending { it.dateAddedMs }
            }
        } else {
            matched
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad, vertical = if (isTv) 20.dp else 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            if (!isTv) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassIconButton(
                        icon = Icons.Default.Download,
                        contentDescription = "Offline downloads",
                        tint = if (downloadBadgeCount > 0) CinemaAmber else TextPrimary,
                        onClick = onOpenDownloads
                    )
                    GlassIconButton(
                        icon = Icons.Default.AccountCircle,
                        contentDescription = "Sources and account",
                        tint = CinemaAmber,
                        onClick = onOpenAccount
                    )
                }
            }
        }

        if (tab == NavTab.Search) {
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current
            var searchFocused by remember { mutableStateOf(false) }

            TextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search movies, series, genres...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboardController?.hide()
                        focusManager.moveFocus(FocusDirection.Down)
                    },
                    onDone = {
                        keyboardController?.hide()
                        focusManager.moveFocus(FocusDirection.Down)
                    }
                ),
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = CarbonSurface,
                    unfocusedContainerColor = CarbonSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = CinemaAmber
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad)
                    .onFocusChanged { searchFocused = it.isFocused }
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.key) {
                            Key.Enter, Key.NumPadEnter, Key.DirectionDown -> {
                                keyboardController?.hide()
                                focusManager.moveFocus(FocusDirection.Down)
                                true
                            }
                            else -> false
                        }
                    }
                    .border(
                        width = if (searchFocused) 1.5.dp else 1.dp,
                        color = if (searchFocused) CinemaAmber else HairlineBorder,
                        shape = RoundedCornerShape(16.dp)
                    )
            )
            Spacer(Modifier.height(12.dp))
        }

        if (tab == NavTab.Movies || tab == NavTab.Series) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = horizontalPad),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(LibrarySortOption.entries) { opt ->
                    val active = sortOption == opt
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) CinemaAmber.copy(alpha = 0.2f) else CarbonSurface)
                            .border(
                                1.dp,
                                if (active) CinemaAmber else HairlineBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .bouncyClickable(
                                scaleDown = 0.95f,
                                focusShape = RoundedCornerShape(10.dp),
                                focusScale = 1.05f
                            ) { sortOption = opt }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = opt.label,
                            color = if (active) CinemaAmber else TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (genres.size > 2) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = horizontalPad),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                items(genres) { genre ->
                    val active = selectedGenre == genre
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) CinemaAmber else CarbonSurface)
                            .border(
                                1.dp,
                                if (active) CinemaAmber else HairlineBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .bouncyClickable(
                                scaleDown = 0.95f,
                                focusShape = RoundedCornerShape(12.dp),
                                focusScale = 1.05f
                            ) { selectedGenre = genre }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = genre,
                            color = if (active) ObsidianBg else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 100.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (tab == NavTab.MyList) "No favorites saved yet." else "No matching titles.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (isTv) 144.dp else 112.dp),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = 6.dp,
                    bottom = if (isTv) 36.dp else 112.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTv) 22.dp else 18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { item ->
                    ModernPosterCard(
                        item = item,
                        onClick = { onSelect(item) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun LandscapeRow(
    items: List<UnifiedMediaItem>,
    onClick: (UnifiedMediaItem) -> Unit
) {
    val isTv = LocalIsTv.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = if (isTv) 32.dp else 20.dp),
        horizontalArrangement = Arrangement.spacedBy(if (isTv) 18.dp else 14.dp)
    ) {
        items(items, key = { it.id }) { item ->
            Column(
                modifier = Modifier
                    .width(if (isTv) 280.dp else 244.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .bouncyClickable(focusShape = RoundedCornerShape(16.dp)) { onClick(item) }
                    .then(if (isTv) Modifier.padding(4.dp) else Modifier)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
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
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CinemaAmber),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(20.dp))
                    }

                    val pct = (item.playedPercentage / 100.0).toFloat().coerceIn(0f, 1f)
                    if (pct > 0.02f && pct < 0.96f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(pct)
                                    .height(3.5.dp)
                                    .background(CinemaAmber)
                            )
                        }
                    }
                }
                Text(
                    text = item.name,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp)
                )
                val sub = listOfNotNull(
                    item.seriesName,
                    if (item.seasonNumber != null && item.episodeNumber != null) {
                        "S${item.seasonNumber} E${item.episodeNumber}"
                    } else item.resolutionLabel,
                    item.origin.label
                ).joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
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

@Composable
internal fun SectionTitle(title: String) {
    val isTv = LocalIsTv.current
    val horizontalPad = if (isTv) 32.dp else 20.dp
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
        modifier = Modifier.padding(start = horizontalPad, end = horizontalPad, top = 24.dp, bottom = 12.dp)
    )
}

@Composable
internal fun ModernPosterCard(
    item: UnifiedMediaItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isTv = LocalIsTv.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .bouncyClickable(focusShape = RoundedCornerShape(16.dp), onClick = onClick)
            .then(if (isTv) Modifier.padding(4.dp) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
        ) {
            CinemaArtwork(
                url = item.posterUrl.ifBlank { item.backdropUrl },
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize()
            )
            if (!item.resolutionLabel.isNullOrBlank() || !item.hdrLabel.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!item.resolutionLabel.isNullOrBlank()) {
                        val is4k = item.resolutionLabel.equals("4K", ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (is4k) CinemaAmber else ObsidianBg.copy(alpha = 0.84f))
                                .border(
                                    0.75.dp,
                                    if (is4k) CinemaAmber else Color.White.copy(alpha = 0.16f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = item.resolutionLabel,
                                color = if (is4k) ObsidianBg else Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    if (!item.hdrLabel.isNullOrBlank()) {
                        val shortHdr = when (item.hdrLabel) {
                            "Dolby Vision" -> "DV"
                            else -> item.hdrLabel
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ObsidianBg.copy(alpha = 0.84f))
                                .border(0.75.dp, CinemaAmber.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = shortHdr,
                                color = CinemaAmber,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (item.isPlayed) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(ObsidianBg.copy(alpha = 0.82f))
                        .border(1.dp, CinemaAmber.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Watched", tint = CinemaAmber, modifier = Modifier.size(13.dp))
                }
            }
        }
        Text(
            text = item.name,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 7.dp)
        )
        Text(
            text = listOfNotNull(
                item.productionYear?.toString(),
                item.communityRating?.let { String.format("%.1f", it) },
                item.audioLabel
            ).joinToString(" · "),
            color = TextSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
