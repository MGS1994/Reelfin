package com.reelfin.android.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.reelfin.android.data.AuthRequest
import com.reelfin.android.data.JellyfinClient
import com.reelfin.android.data.JellyfinItem
import com.reelfin.android.data.QuickConnectAuthRequest
import com.reelfin.android.data.ServerSession
import com.reelfin.android.ui.theme.CarbonElevated
import com.reelfin.android.ui.theme.CarbonSurface
import com.reelfin.android.ui.theme.CinemaAmber
import com.reelfin.android.ui.theme.ObsidianBg
import com.reelfin.android.ui.theme.TextPrimary
import com.reelfin.android.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

private enum class NavTab(val label: String) {
    Home("Home"),
    Movies("Movies"),
    Series("Series"),
    MyList("My List"),
    Search("Search")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelFinApp() {
    var session by remember { mutableStateOf<ServerSession?>(null) }
    var activeTab by remember { mutableStateOf(NavTab.Home) }
    var resumeItems by remember { mutableStateOf<List<JellyfinItem>>(emptyList()) }
    var libraryItems by remember { mutableStateOf<List<JellyfinItem>>(emptyList()) }
    var selectedItem by remember { mutableStateOf<JellyfinItem?>(null) }
    var playingItem by remember { mutableStateOf<JellyfinItem?>(null) }
    var loading by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val activeSession = session
    if (activeSession == null) {
        ConnectServerScreen(onConnected = { session = it })
        return
    }

    if (playingItem != null) {
        PlayerScreen(
            session = activeSession,
            item = playingItem!!,
            onBack = { playingItem = null }
        )
        return
    }

    LaunchedEffect(activeSession) {
        loading = true
        runCatching {
            val service = JellyfinClient.createService(activeSession.serverUrl)
            val auth = JellyfinClient.authHeader(activeSession.deviceId, activeSession.accessToken)
            resumeItems = service.getResumeItems(auth, activeSession.userId).items
            libraryItems = service.getLibraryItems(auth, activeSession.userId).items
        }
        loading = false
    }

    if (selectedItem != null) {
        DetailScreen(
            session = activeSession,
            item = selectedItem!!,
            onBack = { selectedItem = null },
            onPlay = { playingItem = it }
        )
        return
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ReelFin",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                },
                actions = {
                    TextButton(onClick = { session = null }) {
                        Text(activeSession.serverName, color = CinemaAmber, maxLines = 1)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = CarbonSurface) {
                val tabs = listOf(
                    NavTab.Home to Icons.Default.Home,
                    NavTab.Movies to Icons.Default.Movie,
                    NavTab.Series to Icons.Default.Tv,
                    NavTab.MyList to Icons.Default.Bookmark,
                    NavTab.Search to Icons.Default.Search
                )
                tabs.forEach { (tab, icon) ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) }
                    )
                }
            }
        }
    ) { padding ->
        if (loading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CinemaAmber)
            }
        } else {
            when (activeTab) {
                NavTab.Home -> HomeContent(
                    modifier = Modifier.padding(padding),
                    session = activeSession,
                    resumeItems = resumeItems,
                    libraryItems = libraryItems,
                    onSelect = { selectedItem = it },
                    onPlay = { playingItem = it }
                )

                else -> {
                    val filtered = remember(activeTab, libraryItems, searchQuery) {
                        val base = when (activeTab) {
                            NavTab.Movies -> libraryItems.filter { it.type == "Movie" }
                            NavTab.Series -> libraryItems.filter { it.type == "Series" }
                            NavTab.MyList -> libraryItems.filter { it.userData?.isFavorite == true }
                            else -> libraryItems
                        }
                        if (searchQuery.isBlank()) base
                        else base.filter {
                            it.name.contains(searchQuery, ignoreCase = true) ||
                                it.genres.any { g -> g.contains(searchQuery, ignoreCase = true) }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(horizontal = 16.dp)
                    ) {
                        if (activeTab == NavTab.Search) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search movies, series, genres...") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 112.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(filtered, key = { it.id }) { item ->
                                PosterTile(session = activeSession, item = item, onClick = { selectedItem = item })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectServerScreen(onConnected: (ServerSession) -> Unit) {
    val scope = rememberCoroutineScope()
    val deviceId = remember { UUID.randomUUID().toString() }
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "ReelFin",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = "Connect directly to your Jellyfin server.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
        )

        OutlinedTextField(
            value = serverUrl,
            onValueChange = { serverUrl = it },
            label = { Text("Server URL (e.g. http://192.168.1.50:8096)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        if (quickConnectCode != null) {
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CarbonElevated)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Quick Connect Code", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                Text(
                    text = quickConnectCode!!,
                    color = CinemaAmber,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = Color(0xFFFCA5A5),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                scope.launch {
                    busy = true
                    errorMessage = null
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
                    busy = false
                }
            },
            enabled = !busy && serverUrl.isNotBlank() && username.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(if (busy) "Connecting..." else "Sign In", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                scope.launch {
                    busy = true
                    errorMessage = null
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
                    busy = false
                }
            },
            enabled = !busy && serverUrl.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Sign In with Quick Connect", color = TextPrimary)
        }
    }
}

@Composable
private fun HomeContent(
    modifier: Modifier,
    session: ServerSession,
    resumeItems: List<JellyfinItem>,
    libraryItems: List<JellyfinItem>,
    onSelect: (JellyfinItem) -> Unit,
    onPlay: (JellyfinItem) -> Unit
) {
    val featured = libraryItems.firstOrNull()
    val movies = remember(libraryItems) { libraryItems.filter { it.type == "Movie" } }
    val series = remember(libraryItems) { libraryItems.filter { it.type == "Series" } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        if (featured != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clickable { onSelect(featured) }
                ) {
                    AsyncImage(
                        model = JellyfinClient.backdropUrl(session, featured),
                        contentDescription = featured.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.7f), ObsidianBg)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(20.dp)
                    ) {
                        Text(
                            text = featured.name,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = listOfNotNull(
                                featured.productionYear?.toString(),
                                featured.officialRating,
                                featured.genres.take(2).joinToString(", ").ifBlank { null }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onPlay(featured) },
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (resumeItems.isNotEmpty()) {
            item {
                ShelfHeader("Continue Watching")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(resumeItems, key = { it.id }) { item ->
                        Column(
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { onPlay(item) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CarbonSurface)
                            ) {
                                AsyncImage(
                                    model = JellyfinClient.backdropUrl(session, item),
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                val progress = ((item.userData?.playedPercentage ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = CinemaAmber,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .height(3.dp)
                                )
                            }
                            Text(
                                text = item.name,
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (movies.isNotEmpty()) {
            item {
                ShelfHeader("Movies")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(movies, key = { it.id }) { item ->
                        PosterTile(
                            session = session,
                            item = item,
                            modifier = Modifier.width(124.dp),
                            onClick = { onSelect(item) }
                        )
                    }
                }
            }
        }

        if (series.isNotEmpty()) {
            item {
                ShelfHeader("Series")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(series, key = { it.id }) { item ->
                        PosterTile(
                            session = session,
                            item = item,
                            modifier = Modifier.width(124.dp),
                            onClick = { onSelect(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp)
    )
}

@Composable
private fun PosterTile(
    session: ServerSession,
    item: JellyfinItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(modifier = modifier.clickable(onClick = onClick)) {
        AsyncImage(
            model = JellyfinClient.posterUrl(session, item),
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(CarbonSurface)
        )
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            text = listOfNotNull(
                item.productionYear?.toString(),
                item.communityRating?.let { String.format("%.1f", it) }
            ).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailScreen(
    session: ServerSession,
    item: JellyfinItem,
    onBack: () -> Unit,
    onPlay: (JellyfinItem) -> Unit
) {
    var episodes by remember { mutableStateOf<List<JellyfinItem>>(emptyList()) }

    LaunchedEffect(item.id) {
        if (item.type == "Series") {
            runCatching {
                val service = JellyfinClient.createService(session.serverUrl)
                episodes = service.getSeriesEpisodes(
                    JellyfinClient.authHeader(session.deviceId, session.accessToken),
                    item.id,
                    session.userId
                ).items
            }
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                AsyncImage(
                    model = JellyfinClient.backdropUrl(session, item),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                )
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = listOfNotNull(
                            item.productionYear?.toString(),
                            item.officialRating,
                            item.genres.joinToString(", ").ifBlank { null }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { onPlay(if (item.type == "Series") episodes.firstOrNull() ?: item else item) },
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (item.type == "Series") "Play Episode 1" else "Play Now", fontWeight = FontWeight.SemiBold)
                    }
                    if (!item.overview.isNullOrBlank()) {
                        Text(
                            text = item.overview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.padding(top = 18.dp)
                        )
                    }
                }
            }

            if (episodes.isNotEmpty()) {
                item { ShelfHeader("Episodes") }
                items(episodes, key = { it.id }) { ep ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlay(ep) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = JellyfinClient.backdropUrl(session, ep),
                            contentDescription = ep.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(120.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CarbonSurface)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ep.episodeNumber ?: ""}. ${ep.name}".trimStart('.', ' '),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!ep.overview.isNullOrBlank()) {
                                Text(
                                    text = ep.overview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
