package com.reelfin.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelfin.android.BuildConfig
import com.reelfin.android.data.AuthRequest
import com.reelfin.android.data.JellyfinClient
import com.reelfin.android.data.JellyfinItem
import com.reelfin.android.data.QuickConnectAuthRequest
import com.reelfin.android.data.ServerSession
import com.reelfin.android.data.SessionManager
import com.reelfin.android.ui.theme.CarbonElevated
import com.reelfin.android.ui.theme.CarbonSurface
import com.reelfin.android.ui.theme.CinemaAmber
import com.reelfin.android.ui.theme.GlassSurface
import com.reelfin.android.ui.theme.HairlineBorder
import com.reelfin.android.ui.theme.ObsidianBg
import com.reelfin.android.ui.theme.TextMuted
import com.reelfin.android.ui.theme.TextPrimary
import com.reelfin.android.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class NavTab(val id: String, val label: String) {
    Home("home", "Home"),
    Movies("movies", "Movies"),
    Series("series", "Series"),
    MyList("mylist", "My List"),
    Search("search", "Search")
}

private data class ActivePlayback(
    val item: JellyfinItem,
    val nextEpisode: JellyfinItem? = null
)

private sealed interface AppRoute {
    data object Connect : AppRoute
    data class Main(val session: ServerSession) : AppRoute
    data class Detail(val session: ServerSession, val item: JellyfinItem) : AppRoute
    data class Player(val session: ServerSession, val playback: ActivePlayback) : AppRoute
}

@Composable
fun ReelFinApp() {
    val context = LocalContext.current
    val sessionManager = remember(context) { SessionManager(context) }
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf(sessionManager.loadSession()) }
    var activeTab by remember { mutableStateOf(NavTab.Home) }
    var resumeItems by remember { mutableStateOf<List<JellyfinItem>>(emptyList()) }
    var nextUpItems by remember { mutableStateOf<List<JellyfinItem>>(emptyList()) }
    var libraryItems by remember { mutableStateOf<List<JellyfinItem>>(emptyList()) }
    var selectedItem by remember { mutableStateOf<JellyfinItem?>(null) }
    var activePlayback by remember { mutableStateOf<ActivePlayback?>(null) }
    var loading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAccountDialog by remember { mutableStateOf(false) }

    val activeSession = session

    // Load Jellyfin shelves whenever signed in or refreshed
    LaunchedEffect(activeSession, refreshTrigger) {
        val sess = activeSession ?: return@LaunchedEffect
        loading = libraryItems.isEmpty()
        loadError = null
        runCatching {
            val service = JellyfinClient.createService(sess.serverUrl)
            val auth = JellyfinClient.authHeader(sess.deviceId, sess.accessToken)
            resumeItems = service.getResumeItems(auth, sess.userId).items
            nextUpItems = runCatching {
                service.getNextUpItems(auth, sess.userId).items
            }.getOrDefault(emptyList())
            libraryItems = service.getLibraryItems(auth, sess.userId).items
        }.onFailure { err ->
            loadError = err.message ?: "Could not reach ${sess.serverName}"
        }
        loading = false
    }

    fun startPlayback(target: JellyfinItem, explicitNext: JellyfinItem? = null) {
        val sess = activeSession ?: return
        scope.launch {
            if (target.type == "Series") {
                val service = JellyfinClient.createService(sess.serverUrl)
                val auth = JellyfinClient.authHeader(sess.deviceId, sess.accessToken)
                val eps = runCatching {
                    service.getSeriesEpisodes(auth, target.id, sess.userId).items
                }.getOrDefault(emptyList())
                val firstToPlay = eps.firstOrNull { it.userData?.played != true } ?: eps.firstOrNull()
                if (firstToPlay != null) {
                    val idx = eps.indexOfFirst { it.id == firstToPlay.id }
                    val nextEp = if (idx >= 0 && idx + 1 < eps.size) eps[idx + 1] else null
                    activePlayback = ActivePlayback(firstToPlay, nextEp)
                }
            } else {
                val nextEp = explicitNext ?: findNextEpisode(sess, target)
                activePlayback = ActivePlayback(target, nextEp)
            }
        }
    }

    val currentRoute: AppRoute = when {
        activeSession == null -> AppRoute.Connect
        activePlayback != null -> AppRoute.Player(activeSession, activePlayback!!)
        selectedItem != null -> AppRoute.Detail(activeSession, selectedItem!!)
        else -> AppRoute.Main(activeSession)
    }

    // Fluid top-level screen transitions
    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = {
            when {
                targetState is AppRoute.Player || initialState is AppRoute.Player ->
                    fadeIn(tween(240)) togetherWith fadeOut(tween(200))
                targetState is AppRoute.Detail ->
                    (fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 10 }) togetherWith fadeOut(tween(180))
                initialState is AppRoute.Detail ->
                    fadeIn(tween(200)) togetherWith (fadeOut(tween(220)) + slideOutVertically(tween(220)) { it / 12 })
                else -> fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            }
        },
        label = "appRouteTransition"
    ) { route ->
        when (route) {
            AppRoute.Connect -> ConnectServerScreen(
                sessionManager = sessionManager,
                onConnected = { saved ->
                    sessionManager.saveSession(saved)
                    session = saved
                }
            )

            is AppRoute.Player -> PlayerScreen(
                session = route.session,
                initialItem = route.playback.item,
                nextEpisode = route.playback.nextEpisode,
                onPlayNext = { nextEp ->
                    scope.launch {
                        val following = findNextEpisode(route.session, nextEp)
                        activePlayback = ActivePlayback(item = nextEp, nextEpisode = following)
                    }
                },
                onBack = {
                    activePlayback = null
                    refreshTrigger++
                }
            )

            is AppRoute.Detail -> {
                BackHandler {
                    selectedItem = null
                    refreshTrigger++
                }
                DetailScreen(
                    session = route.session,
                    initialItem = route.item,
                    onBack = {
                        selectedItem = null
                        refreshTrigger++
                    },
                    onPlay = { itemToPlay, nextEp -> startPlayback(itemToPlay, nextEp) }
                )
            }

            is AppRoute.Main -> {
                val sess = route.session
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBg)
                ) {
                    if (loading) {
                        HomeSkeletonLoader()
                    } else if (loadError != null && libraryItems.isEmpty()) {
                        ErrorEmptyState(
                            message = loadError!!,
                            onRetry = { refreshTrigger++ },
                            onSwitchServer = { showAccountDialog = true }
                        )
                    } else {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "tabCrossfade"
                        ) { tab ->
                            when (tab) {
                                NavTab.Home -> HomeScreen(
                                    session = sess,
                                    resumeItems = resumeItems,
                                    nextUpItems = nextUpItems,
                                    libraryItems = libraryItems,
                                    onSelect = { selectedItem = it },
                                    onPlay = { startPlayback(it) },
                                    onRefresh = { refreshTrigger++ },
                                    onOpenAccount = { showAccountDialog = true }
                                )

                                else -> BrowseScreen(
                                    tab = tab,
                                    session = sess,
                                    libraryItems = libraryItems,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    onSelect = { selectedItem = it },
                                    onOpenAccount = { showAccountDialog = true }
                                )
                            }
                        }
                    }

                    // Modern Floating Translucent Glass Dock
                    FloatingGlassDock(
                        destinations = listOf(
                            DockDestination(NavTab.Home.id, NavTab.Home.label, Icons.Default.Home),
                            DockDestination(NavTab.Movies.id, NavTab.Movies.label, Icons.Default.Movie),
                            DockDestination(NavTab.Series.id, NavTab.Series.label, Icons.Default.Tv),
                            DockDestination(NavTab.MyList.id, NavTab.MyList.label, Icons.Default.Bookmark),
                            DockDestination(NavTab.Search.id, NavTab.Search.label, Icons.Default.Search)
                        ),
                        selectedId = activeTab.id,
                        onSelect = { id ->
                            activeTab = NavTab.entries.firstOrNull { it.id == id } ?: NavTab.Home
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }

    if (showAccountDialog && activeSession != null) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            containerColor = CarbonSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Server Account", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(activeSession.serverName, color = CinemaAmber, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("Signed in as ${activeSession.username}", color = TextPrimary, fontSize = 13.sp)
                    Text(activeSession.serverUrl, color = TextSecondary, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("ReelFin v${BuildConfig.VERSION_NAME} · Hardware + FFmpeg Engine", color = TextMuted, fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAccountDialog = false
                    sessionManager.clearSession()
                    libraryItems = emptyList()
                    resumeItems = emptyList()
                    nextUpItems = emptyList()
                    session = null
                }) {
                    Text("Sign Out", color = Color(0xFFF87171), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Keep Signed In", color = TextPrimary)
                }
            }
        )
    }
}

private suspend fun findNextEpisode(session: ServerSession, episode: JellyfinItem): JellyfinItem? {
    val seriesId = episode.seriesId ?: return null
    return runCatching {
        val service = JellyfinClient.createService(session.serverUrl)
        val eps = service.getSeriesEpisodes(
            JellyfinClient.authHeader(session.deviceId, session.accessToken),
            seriesId,
            session.userId,
            episode.seasonId
        ).items
        val idx = eps.indexOfFirst { it.id == episode.id }
        if (idx >= 0 && idx + 1 < eps.size) eps[idx + 1] else null
    }.getOrNull()
}

@Composable
private fun ErrorEmptyState(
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
                        Text("Account", color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    session: ServerSession,
    resumeItems: List<JellyfinItem>,
    nextUpItems: List<JellyfinItem>,
    libraryItems: List<JellyfinItem>,
    onSelect: (JellyfinItem) -> Unit,
    onPlay: (JellyfinItem) -> Unit,
    onRefresh: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val featured = remember(libraryItems) { libraryItems.take(5) }
    val movies = remember(libraryItems) { libraryItems.filter { it.type == "Movie" } }
    val series = remember(libraryItems) { libraryItems.filter { it.type == "Series" } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp)
        ) {
            if (featured.isNotEmpty()) {
                item {
                    HeroCarousel(
                        session = session,
                        items = featured,
                        onSelect = onSelect,
                        onPlay = onPlay
                    )
                }
            }

            if (resumeItems.isNotEmpty()) {
                item {
                    SectionTitle("Continue Watching")
                    LandscapeRow(session = session, items = resumeItems, onClick = onPlay)
                }
            }

            if (nextUpItems.isNotEmpty()) {
                item {
                    SectionTitle("Next Up")
                    LandscapeRow(session = session, items = nextUpItems, onClick = onPlay)
                }
            }

            if (movies.isNotEmpty()) {
                item {
                    SectionTitle("Movies")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(movies, key = { it.id }) { item ->
                            ModernPosterCard(
                                session = session,
                                item = item,
                                modifier = Modifier.width(132.dp),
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
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(series, key = { it.id }) { item ->
                            ModernPosterCard(
                                session = session,
                                item = item,
                                modifier = Modifier.width(132.dp),
                                onClick = { onSelect(item) }
                            )
                        }
                    }
                }
            }
        }

        // Floating Minimal Top Header over transparent status bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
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
                GlassIconButton(
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    onClick = onRefresh
                )
                GlassIconButton(
                    icon = Icons.Default.AccountCircle,
                    contentDescription = "Server account",
                    tint = CinemaAmber,
                    onClick = onOpenAccount
                )
            }
        }
    }
}

@Composable
private fun HeroCarousel(
    session: ServerSession,
    items: List<JellyfinItem>,
    onSelect: (JellyfinItem) -> Unit,
    onPlay: (JellyfinItem) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { items.size })

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(470.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = items[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onSelect(item) }
            ) {
                CinemaArtwork(
                    url = JellyfinClient.backdropUrl(session, item),
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxSize()
                )
                // Multi-stop cinema vignette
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
                        .padding(start = 20.dp, end = 20.dp, bottom = 36.dp)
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

        // Minimal pager indicator dots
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
private fun BrowseScreen(
    tab: NavTab,
    session: ServerSession,
    libraryItems: List<JellyfinItem>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelect: (JellyfinItem) -> Unit,
    onOpenAccount: () -> Unit
) {
    var selectedGenre by remember(tab) { mutableStateOf("All") }

    val baseItems = remember(tab, libraryItems) {
        when (tab) {
            NavTab.Movies -> libraryItems.filter { it.type == "Movie" }
            NavTab.Series -> libraryItems.filter { it.type == "Series" }
            NavTab.MyList -> libraryItems.filter { it.userData?.isFavorite == true }
            else -> libraryItems
        }
    }

    val genres = remember(baseItems) {
        listOf("All") + baseItems.flatMap { it.genres }.distinct().sorted().take(12)
    }

    val filtered = remember(baseItems, selectedGenre, searchQuery) {
        baseItems.filter { item ->
            val genreOk = selectedGenre == "All" || item.genres.contains(selectedGenre)
            val queryOk = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.genres.any { it.contains(searchQuery, ignoreCase = true) }
            genreOk && queryOk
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            GlassIconButton(
                icon = Icons.Default.AccountCircle,
                contentDescription = "Server account",
                tint = CinemaAmber,
                onClick = onOpenAccount
            )
        }

        if (tab == NavTab.Search) {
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
                    .padding(horizontal = 20.dp)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(12.dp))
        }

        if (genres.size > 2) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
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
                            .clickable { selectedGenre = genre }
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
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { item ->
                    ModernPosterCard(
                        session = session,
                        item = item,
                        onClick = { onSelect(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LandscapeRow(
    session: ServerSession,
    items: List<JellyfinItem>,
    onClick: (JellyfinItem) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(items, key = { it.id }) { item ->
            Column(
                modifier = Modifier
                    .width(244.dp)
                    .bouncyClickable { onClick(item) }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                ) {
                    CinemaArtwork(
                        url = JellyfinClient.backdropUrl(session, item),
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
                    // Subtle play circle bottom-right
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

                    val pct = ((item.userData?.playedPercentage ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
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
                    } else item.resolutionLabel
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
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp)
    )
}

@Composable
private fun ModernPosterCard(
    session: ServerSession,
    item: JellyfinItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(modifier = modifier.bouncyClickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
        ) {
            CinemaArtwork(
                url = JellyfinClient.posterUrl(session, item),
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize()
            )
            if (item.userData?.played == true) {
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
                item.resolutionLabel
            ).joinToString(" · "),
            color = TextSecondary,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun DetailScreen(
    session: ServerSession,
    initialItem: JellyfinItem,
    onBack: () -> Unit,
    onPlay: (JellyfinItem, JellyfinItem?) -> Unit
) {
    val scope = rememberCoroutineScope()
    var item by remember(initialItem.id) { mutableStateOf(initialItem) }
    var isFavorite by remember(initialItem.id) { mutableStateOf(initialItem.userData?.isFavorite == true) }
    var isPlayed by remember(initialItem.id) { mutableStateOf(initialItem.userData?.played == true) }
    var seasons by remember(initialItem.id) { mutableStateOf<List<JellyfinItem>>(emptyList()) }
    var selectedSeasonId by remember(initialItem.id) { mutableStateOf<String?>(null) }
    var episodes by remember(initialItem.id) { mutableStateOf<List<JellyfinItem>>(emptyList()) }

    LaunchedEffect(initialItem.id) {
        val service = JellyfinClient.createService(session.serverUrl)
        val auth = JellyfinClient.authHeader(session.deviceId, session.accessToken)
        runCatching {
            val full = service.getItemDetail(auth, session.userId, initialItem.id)
            item = full
            isFavorite = full.userData?.isFavorite == true
            isPlayed = full.userData?.played == true
        }
        if (initialItem.type == "Series") {
            runCatching {
                val fetchedSeasons = service.getSeriesSeasons(auth, initialItem.id, session.userId).items
                seasons = fetchedSeasons
                val firstSeasonId = fetchedSeasons.firstOrNull()?.id
                selectedSeasonId = firstSeasonId
                episodes = service.getSeriesEpisodes(auth, initialItem.id, session.userId, firstSeasonId).items
            }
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
                        url = JellyfinClient.backdropUrl(session, item),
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
                        .padding(horizontal = 20.dp)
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
                        item.resolutionLabel,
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

                    Spacer(Modifier.height(20.dp))

                    val primaryTarget = if (item.type == "Series") {
                        episodes.firstOrNull { it.userData?.played != true } ?: episodes.firstOrNull() ?: item
                    } else item
                    val primaryNext = if (item.type == "Series") {
                        val idx = episodes.indexOfFirst { it.id == primaryTarget.id }
                        if (idx >= 0 && idx + 1 < episodes.size) episodes[idx + 1] else null
                    } else null

                    Surface(
                        color = CinemaAmber,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable { onPlay(primaryTarget, primaryNext) }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 15.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ObsidianBg, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (item.type == "Series") {
                                    "Play S${primaryTarget.seasonNumber ?: 1} E${primaryTarget.episodeNumber ?: 1}"
                                } else if (!isPlayed && item.playbackPositionSeconds > 15) {
                                    "Resume Playback"
                                } else "Play Now",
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
                                    scope.launch {
                                        runCatching {
                                            val service = JellyfinClient.createService(session.serverUrl)
                                            val auth = JellyfinClient.authHeader(session.deviceId, session.accessToken)
                                            if (nextFav) service.addFavorite(auth, session.userId, item.id)
                                            else service.removeFavorite(auth, session.userId, item.id)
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
                                    scope.launch {
                                        runCatching {
                                            val service = JellyfinClient.createService(session.serverUrl)
                                            val auth = JellyfinClient.authHeader(session.deviceId, session.accessToken)
                                            if (nextPlayed) service.markPlayed(auth, session.userId, item.id)
                                            else service.markUnplayed(auth, session.userId, item.id)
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

                    if (!item.overview.isNullOrBlank()) {
                        Text(
                            text = item.overview!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary.copy(alpha = 0.86f),
                            modifier = Modifier.padding(top = 20.dp)
                        )
                    }

                    val cast = item.people.orEmpty().take(8)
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
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(seasons, key = { it.id }) { season ->
                            val isSelected = season.id == selectedSeasonId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) CinemaAmber else CarbonSurface)
                                    .border(1.dp, if (isSelected) CinemaAmber else HairlineBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedSeasonId = season.id
                                        scope.launch {
                                            runCatching {
                                                val service = JellyfinClient.createService(session.serverUrl)
                                                episodes = service.getSeriesEpisodes(
                                                    JellyfinClient.authHeader(session.deviceId, session.accessToken),
                                                    item.id,
                                                    session.userId,
                                                    season.id
                                                ).items
                                            }
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = season.name,
                                    color = if (isSelected) ObsidianBg else TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (episodes.isNotEmpty()) {
                item { SectionTitle("Episodes") }
                items(episodes.indices.toList(), key = { episodes[it].id }) { idx ->
                    val ep = episodes[idx]
                    val nextEp = if (idx + 1 < episodes.size) episodes[idx + 1] else null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable(scaleDown = 0.97f) { onPlay(ep, nextEp) }
                            .padding(horizontal = 20.dp, vertical = 9.dp),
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
                                url = JellyfinClient.backdropUrl(session, ep),
                                contentDescription = ep.name,
                                modifier = Modifier.fillMaxSize()
                            )
                            val pct = ((ep.userData?.playedPercentage ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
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
                    }
                }
            }
        }

        // Floating glass back button over backdrop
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
}

@Composable
private fun ConnectServerScreen(
    sessionManager: SessionManager,
    onConnected: (ServerSession) -> Unit
) {
    val scope = rememberCoroutineScope()
    val deviceId = remember { sessionManager.getOrCreateDeviceId() }
    var useQuickConnect by remember { mutableStateOf(false) }
    var serverUrl by remember { mutableStateOf(sessionManager.getLastServerUrl()) }
    var username by remember { mutableStateOf(sessionManager.getLastUsername()) }
    var password by remember { mutableStateOf("") }
    var quickConnectCode by remember { mutableStateOf<String?>(null) }
    var quickConnectSecret by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(quickConnectSecret) {
        val secret = quickConnectSecret ?: return@LaunchedEffect
        val normalized = runCatching { JellyfinClient.normalizeUrl(serverUrl) }.getOrNull() ?: return@LaunchedEffect
        val service = JellyfinClient.createService(normalized)
        val auth = JellyfinClient.authHeader(deviceId)
        val info = runCatching { service.getPublicInfo(auth) }.getOrNull()
        while (quickConnectSecret == secret) {
            delay(3000)
            val status = runCatching { service.checkQuickConnect(auth, secret) }.getOrNull()
            if (status?.authenticated == true) {
                val res = runCatching {
                    service.authenticateQuickConnect(auth, QuickConnectAuthRequest(secret))
                }.getOrNull()
                if (res != null) {
                    onConnected(
                        ServerSession(
                            serverUrl = normalized,
                            serverName = info?.serverName ?: "Jellyfin",
                            userId = res.user.id,
                            username = res.user.name,
                            accessToken = res.accessToken,
                            deviceId = deviceId
                        )
                    )
                    return@LaunchedEffect
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF131520), ObsidianBg, ObsidianBg)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            // Minimal Brand Mark
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CinemaAmber.copy(alpha = 0.14f))
                    .border(1.dp, CinemaAmber.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("ReelFin", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                text = "Connect your Jellyfin server. Your login stays saved securely on this device.",
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
            )

            // Segmented Auth Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CarbonSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                listOf(false to "Password", true to "Quick Connect").forEach { (isQc, label) ->
                    val selected = useQuickConnect == isQc
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) CinemaAmber else Color.Transparent)
                            .clickable {
                                useQuickConnect = isQc
                                errorMessage = null
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) ObsidianBg else TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            ModernTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                placeholder = "Server URL (e.g. http://192.168.1.7:8097)"
            )

            if (!useQuickConnect) {
                Spacer(Modifier.height(12.dp))
                ModernTextField(
                    value = username,
                    onValueChange = { username = it },
                    placeholder = "Username"
                )
                Spacer(Modifier.height(12.dp))
                ModernTextField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Password",
                    isPassword = true
                )
            } else if (quickConnectCode != null) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CinemaAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text("Approve in Jellyfin → Quick Connect", color = TextSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = quickConnectCode!!,
                            color = CinemaAmber,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 6.sp
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        errorMessage = null
                        if (!useQuickConnect) {
                            runCatching {
                                val normalized = JellyfinClient.normalizeUrl(serverUrl)
                                val service = JellyfinClient.createService(normalized)
                                val auth = JellyfinClient.authHeader(deviceId)
                                val info = service.getPublicInfo(auth)
                                val res = service.authenticateByName(auth, AuthRequest(username.trim(), password))
                                ServerSession(
                                    serverUrl = normalized,
                                    serverName = info.serverName,
                                    userId = res.user.id,
                                    username = res.user.name,
                                    accessToken = res.accessToken,
                                    deviceId = deviceId
                                )
                            }.onSuccess { onConnected(it) }
                                .onFailure { errorMessage = it.message ?: "Failed to sign in." }
                        } else {
                            runCatching {
                                val normalized = JellyfinClient.normalizeUrl(serverUrl)
                                val service = JellyfinClient.createService(normalized)
                                service.initiateQuickConnect(JellyfinClient.authHeader(deviceId))
                            }.onSuccess {
                                quickConnectCode = it.code
                                quickConnectSecret = it.secret
                            }.onFailure {
                                errorMessage = it.message ?: "Quick Connect unavailable on this server."
                            }
                        }
                        busy = false
                    }
                },
                enabled = !busy && serverUrl.isNotBlank() && (useQuickConnect || username.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = when {
                        busy -> "Connecting..."
                        useQuickConnect -> if (quickConnectCode != null) "Refresh Code" else "Get Quick Connect Code"
                        else -> "Sign In"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun ModernTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = TextMuted, fontSize = 14.sp) },
        singleLine = true,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        shape = RoundedCornerShape(14.dp),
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
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
    )
}
