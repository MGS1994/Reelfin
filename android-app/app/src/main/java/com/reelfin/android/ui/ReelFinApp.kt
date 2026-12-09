package com.reelfin.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelfin.android.BuildConfig
import com.reelfin.android.data.AppReleaseInfo
import com.reelfin.android.data.AppSourceMode
import com.reelfin.android.data.AppUpdater
import com.reelfin.android.data.AuthRequest
import com.reelfin.android.data.InstallLaunchStatus
import com.reelfin.android.data.JellyfinClient
import com.reelfin.android.data.JellyfinItem
import com.reelfin.android.data.MediaOrigin
import com.reelfin.android.data.OfflineDownloadManager
import com.reelfin.android.data.PlaybackPreferences
import com.reelfin.android.data.QuickConnectAuthRequest
import com.reelfin.android.data.ServerSession
import com.reelfin.android.data.SessionManager
import com.reelfin.android.data.SmbShareConfig
import com.reelfin.android.data.UnifiedMediaItem
import com.reelfin.android.data.UnifiedMediaMapper
import com.reelfin.android.data.UpdateDownloadProgress
import com.reelfin.android.smb.IndexedSmbFolder
import com.reelfin.android.smb.OfflineDownloadRecord
import com.reelfin.android.smb.SmbCatalogDatabase
import com.reelfin.android.smb.SmbLibraryScraper
import com.reelfin.android.smb.SmbScrapeProgress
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

private enum class NavTab(val id: String, val label: String) {
    Home("home", "Home"),
    Movies("movies", "Movies"),
    Series("series", "Series"),
    Folders("folders", "Folders"),
    MyList("mylist", "My List"),
    Search("search", "Search")
}

private enum class SourceFilter(val label: String) {
    ALL("All"),
    JELLYFIN("Jellyfin"),
    SMB("SMB")
}

private data class ActivePlayback(
    val item: UnifiedMediaItem,
    val nextEpisode: UnifiedMediaItem? = null
)

private sealed interface AppRoute {
    data object Onboarding : AppRoute
    data class ConnectJellyfin(val mode: AppSourceMode) : AppRoute
    data class SmbSetup(val mode: AppSourceMode) : AppRoute
    data class Main(val mode: AppSourceMode, val session: ServerSession?) : AppRoute
    data class CollectionDetail(val session: ServerSession?, val collection: UnifiedMediaItem) : AppRoute
    data object Downloads : AppRoute
    data class Detail(val mode: AppSourceMode, val session: ServerSession?, val item: UnifiedMediaItem) : AppRoute
    data class Player(val session: ServerSession?, val playback: ActivePlayback) : AppRoute
}

@Composable
fun ReelFinApp(
    deepLinkPlayItemId: String? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val isTv = LocalIsTv.current
    val sessionManager = remember(context) { SessionManager(context) }
    val smbDb = remember(context) { SmbCatalogDatabase(context) }
    val scope = rememberCoroutineScope()

    var sourceMode by remember { mutableStateOf(sessionManager.loadSourceMode()) }
    var savedSessions by remember { mutableStateOf(sessionManager.loadSavedSessions()) }
    var session by remember { mutableStateOf(sessionManager.loadSession()) }
    var addingNewAccount by remember { mutableStateOf(false) }
    var playbackPreferences by remember { mutableStateOf(sessionManager.loadPlaybackPreferences()) }
    var showPreferencesDialog by remember { mutableStateOf(false) }
    var smbShares by remember { mutableStateOf(sessionManager.loadSmbShares()) }
    var indexedFolders by remember { mutableStateOf(smbDb.getIndexedFolders()) }
    var smbSetupDismissed by remember { mutableStateOf(smbShares.isNotEmpty()) }
    var jellyfinSetupSkipped by remember { mutableStateOf(false) }

    var activeTab by remember { mutableStateOf(NavTab.Home) }
    var sourceFilter by remember { mutableStateOf(SourceFilter.ALL) }
    var resumeItems by remember { mutableStateOf<List<UnifiedMediaItem>>(emptyList()) }
    var nextUpItems by remember { mutableStateOf<List<UnifiedMediaItem>>(emptyList()) }
    var libraryItems by remember { mutableStateOf<List<UnifiedMediaItem>>(emptyList()) }
    var collections by remember { mutableStateOf<List<UnifiedMediaItem>>(emptyList()) }
    var selectedCollection by remember { mutableStateOf<UnifiedMediaItem?>(null) }
    var showDownloadsScreen by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<UnifiedMediaItem?>(null) }
    var activePlayback by remember { mutableStateOf<ActivePlayback?>(null) }
    var loading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var scrapeProgress by remember { mutableStateOf(SmbScrapeProgress()) }
    var hasAutoBackfilled by remember { mutableStateOf(false) }

    val offlineDownloads by OfflineDownloadManager.downloads.collectAsState()

    // In-app automatic updater state
    var availableUpdate by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatusNote by remember { mutableStateOf<String?>(null) }
    var updateProgress by remember { mutableStateOf(UpdateDownloadProgress()) }
    var installLaunchStatus by remember { mutableStateOf<InstallLaunchStatus?>(null) }

    fun updatePlaybackPreferences(next: PlaybackPreferences) {
        playbackPreferences = next
        sessionManager.savePlaybackPreferences(next)
    }

    LaunchedEffect(Unit) {
        OfflineDownloadManager.initialize(context)
        val latest = AppUpdater.checkForUpdate()
        if (latest != null) {
            availableUpdate = latest
            showUpdateDialog = true
        }
    }

    val activeSession = session
    val activeMode = sourceMode

    fun triggerScrapeFolder(share: SmbShareConfig, folderPath: String, mediaKind: String) {
        val folder = IndexedSmbFolder(
            shareId = share.id,
            folderPath = folderPath,
            mediaKind = mediaKind
        )
        smbDb.upsertIndexedFolder(folder)
        indexedFolders = smbDb.getIndexedFolders()
        scope.launch {
            SmbLibraryScraper.scrapeIndexedFolder(
                context = context,
                share = share,
                folder = folder,
                db = smbDb,
                onProgress = { prog -> scrapeProgress = prog }
            )
            indexedFolders = smbDb.getIndexedFolders()
            refreshTrigger++
        }
    }

    fun triggerRescanAllSmb() {
        val currentShares = smbShares.associateBy { it.id }
        val folders = smbDb.getIndexedFolders()
        scope.launch {
            if (folders.isNotEmpty()) {
                for (folder in folders) {
                    val share = currentShares[folder.shareId] ?: continue
                    SmbLibraryScraper.scrapeIndexedFolder(
                        context = context,
                        share = share,
                        folder = folder,
                        db = smbDb,
                        onProgress = { prog -> scrapeProgress = prog }
                    )
                }
                indexedFolders = smbDb.getIndexedFolders()
            } else {
                SmbLibraryScraper.backfillMissingMetadata(
                    db = smbDb,
                    onProgress = { prog -> scrapeProgress = prog }
                )
            }
            refreshTrigger++
        }
    }

    // Automatically backfill missing posters & details on launch for any previously indexed SMB titles
    LaunchedEffect(activeMode) {
        val mode = activeMode ?: return@LaunchedEffect
        val wantsSmb = mode == AppSourceMode.SMB || mode == AppSourceMode.BOTH
        if (wantsSmb && !hasAutoBackfilled) {
            hasAutoBackfilled = true
            val updated = SmbLibraryScraper.backfillMissingMetadata(
                db = smbDb,
                onProgress = { prog -> scrapeProgress = prog }
            )
            if (updated > 0) {
                refreshTrigger++
            }
        }
    }

    // Load unified Jellyfin + SMB libraries whenever mode, session, shares, or refresh changes
    LaunchedEffect(activeMode, activeSession, smbShares, refreshTrigger) {
        val mode = activeMode ?: return@LaunchedEffect
        val wantsJellyfin = (mode == AppSourceMode.JELLYFIN || mode == AppSourceMode.BOTH) && activeSession != null
        val wantsSmb = mode == AppSourceMode.SMB || mode == AppSourceMode.BOTH

        loading = libraryItems.isEmpty() && wantsJellyfin
        loadError = null

        val combinedResume = mutableListOf<UnifiedMediaItem>()
        val combinedNextUp = mutableListOf<UnifiedMediaItem>()
        val combinedLibrary = mutableListOf<UnifiedMediaItem>()
        val combinedCollections = mutableListOf<UnifiedMediaItem>()

        // 1. Load local SMB scraped catalog instantaneously from SQLite
        if (wantsSmb) {
            val smbProjection = withContext(Dispatchers.IO) {
                val records = smbDb.getAllMediaItems()
                UnifiedMediaMapper.buildSmbLibrary(records, smbShares.associateBy { it.id })
            }
            combinedResume.addAll(smbProjection.resumeItems)
            combinedNextUp.addAll(smbProjection.nextUpItems)
            combinedLibrary.addAll(smbProjection.libraryItems)
        }

        // 2. Load Jellyfin shelves & Box Set Collections if signed in
        if (wantsJellyfin && activeSession != null) {
            runCatching {
                val service = JellyfinClient.createService(activeSession.serverUrl)
                val auth = JellyfinClient.authHeader(activeSession.deviceId, activeSession.accessToken)
                val jfResume = service.getResumeItems(auth, activeSession.userId).items
                    .map { UnifiedMediaMapper.fromJellyfin(activeSession, it) }
                val jfNextUp = runCatching {
                    service.getNextUpItems(auth, activeSession.userId).items
                        .map { UnifiedMediaMapper.fromJellyfin(activeSession, it) }
                }.getOrDefault(emptyList())
                val jfLibrary = service.getLibraryItems(auth, activeSession.userId).items
                    .map { UnifiedMediaMapper.fromJellyfin(activeSession, it) }
                val jfCollections = runCatching {
                    service.getCollections(auth, activeSession.userId).items
                        .map { UnifiedMediaMapper.fromJellyfin(activeSession, it) }
                }.getOrDefault(emptyList())

                combinedResume.addAll(0, jfResume)
                combinedNextUp.addAll(0, jfNextUp)
                combinedLibrary.addAll(0, jfLibrary)
                combinedCollections.addAll(jfCollections)
            }.onFailure { err ->
                if (!wantsSmb || combinedLibrary.isEmpty()) {
                    loadError = err.message ?: "Could not reach ${activeSession.serverName}"
                }
            }
        }

        resumeItems = combinedResume
        nextUpItems = combinedNextUp
        libraryItems = combinedLibrary
        collections = combinedCollections
        loading = false
    }

    fun startPlayback(target: UnifiedMediaItem, explicitNext: UnifiedMediaItem? = null) {
        scope.launch {
            runCatching {
                // Direct offline file playback (from Downloads screen)
                if (target.origin == MediaOrigin.OFFLINE || !target.localFilePath.isNullOrBlank()) {
                    activePlayback = ActivePlayback(target, explicitNext)
                    return@runCatching
                }

                // Prefer locally downloaded offline copy automatically when available
                val localCopy = if (target.type != "Series") {
                    OfflineDownloadManager.getCompletedDownload(target.id)
                } else null

                if (target.origin == MediaOrigin.SMB) {
                    if (target.type == "Series") {
                        val eps = target.smbEpisodes
                        val firstToPlay = eps.firstOrNull { !it.isPlayed } ?: eps.firstOrNull()
                        if (firstToPlay != null) {
                            val idx = eps.indexOfFirst { it.id == firstToPlay.id }
                            val nextEp = if (idx >= 0 && idx + 1 < eps.size) eps[idx + 1] else null
                            val epOffline = OfflineDownloadManager.getCompletedDownload(firstToPlay.id)
                            val playable = if (epOffline != null) {
                                firstToPlay.copy(
                                    origin = MediaOrigin.OFFLINE,
                                    localFilePath = epOffline.localVideoPath,
                                    localSubtitlePath = epOffline.localSubtitlePath
                                )
                            } else firstToPlay
                            activePlayback = ActivePlayback(playable, nextEp)
                        }
                    } else {
                        val nextEp = explicitNext ?: findNextSmbEpisode(target, smbDb, smbShares)
                        val playable = if (localCopy != null) {
                            target.copy(
                                origin = MediaOrigin.OFFLINE,
                                localFilePath = localCopy.localVideoPath,
                                localSubtitlePath = localCopy.localSubtitlePath
                            )
                        } else target
                        activePlayback = ActivePlayback(playable, nextEp)
                    }
                } else {
                    if (localCopy != null) {
                        val nextEp = explicitNext ?: if (activeSession != null && target.jellyfinItem != null) {
                            findNextJellyfinEpisode(activeSession, target.jellyfinItem)
                        } else null
                        activePlayback = ActivePlayback(
                            target.copy(
                                origin = MediaOrigin.OFFLINE,
                                localFilePath = localCopy.localVideoPath,
                                localSubtitlePath = localCopy.localSubtitlePath
                            ),
                            nextEp
                        )
                        return@runCatching
                    }
                    val sess = activeSession ?: return@runCatching
                    val jf = target.jellyfinItem ?: return@runCatching
                    if (jf.type == "Series") {
                        val service = JellyfinClient.createService(sess.serverUrl)
                        val auth = JellyfinClient.authHeader(sess.deviceId, sess.accessToken)
                        val allEps = service.getSeriesEpisodes(auth, jf.id, sess.userId).items
                        // Prefer regular episodes (season > 0) over Specials (season 0) when starting a series
                        val regularEps = allEps.filter { (it.seasonNumber ?: 1) > 0 }
                        val pool = regularEps.ifEmpty { allEps }
                        val firstToPlay = pool.firstOrNull { it.userData?.played != true } ?: pool.firstOrNull()
                        if (firstToPlay != null) {
                            val idx = pool.indexOfFirst { it.id == firstToPlay.id }
                            val nextEp = if (idx >= 0 && idx + 1 < pool.size) {
                                UnifiedMediaMapper.fromJellyfin(sess, pool[idx + 1])
                            } else null
                            val mappedFirst = UnifiedMediaMapper.fromJellyfin(sess, firstToPlay)
                            val epOffline = OfflineDownloadManager.getCompletedDownload(mappedFirst.id)
                            val playable = if (epOffline != null) {
                                mappedFirst.copy(
                                    origin = MediaOrigin.OFFLINE,
                                    localFilePath = epOffline.localVideoPath,
                                    localSubtitlePath = epOffline.localSubtitlePath
                                )
                            } else mappedFirst
                            activePlayback = ActivePlayback(playable, nextEp)
                        }
                    } else {
                        val nextEp = explicitNext ?: findNextJellyfinEpisode(sess, jf)
                        activePlayback = ActivePlayback(target, nextEp)
                    }
                }
            }
        }
    }

    // Keep Android TV & Google TV "Play Next" home screen row synced with Continue Watching & Next Up
    LaunchedEffect(isTv, resumeItems, nextUpItems) {
        if (isTv) {
            TvWatchNextManager.syncWatchNext(context, resumeItems, nextUpItems)
        }
    }

    // Resolve incoming Google TV Play Next deep links (reelfin://play?id=...)
    LaunchedEffect(deepLinkPlayItemId, activeMode, activeSession, resumeItems, nextUpItems, libraryItems, loading) {
        val targetId = deepLinkPlayItemId ?: return@LaunchedEffect
        if (activeMode == null) return@LaunchedEffect

        val directMatch = resumeItems.firstOrNull { it.id == targetId }
            ?: nextUpItems.firstOrNull { it.id == targetId }
            ?: libraryItems.firstOrNull { it.id == targetId }
            ?: libraryItems.asSequence().flatMap { it.smbEpisodes.asSequence() }.firstOrNull { it.id == targetId }

        if (directMatch != null) {
            onConsumeDeepLink()
            startPlayback(directMatch)
            return@LaunchedEffect
        }

        if (!loading) {
            val smbRecord = withContext(Dispatchers.IO) { smbDb.getMediaById(targetId) }
            if (smbRecord != null) {
                val share = smbShares.firstOrNull { it.id == smbRecord.shareId }
                if (share != null) {
                    onConsumeDeepLink()
                    startPlayback(UnifiedMediaMapper.fromSmbRecord(smbRecord, share))
                    return@LaunchedEffect
                }
            }
            if (activeSession != null && targetId.startsWith("jf:")) {
                val jfId = targetId.removePrefix("jf:")
                val fetched = runCatching {
                    val service = JellyfinClient.createService(activeSession.serverUrl)
                    val auth = JellyfinClient.authHeader(activeSession.deviceId, activeSession.accessToken)
                    val full = service.getItemDetail(auth, activeSession.userId, jfId)
                    UnifiedMediaMapper.fromJellyfin(activeSession, full)
                }.getOrNull()
                if (fetched != null) {
                    onConsumeDeepLink()
                    startPlayback(fetched)
                    return@LaunchedEffect
                }
            }
            if (libraryItems.isNotEmpty() || loadError != null) {
                onConsumeDeepLink()
            }
        }
    }

    val currentRoute: AppRoute = when {
        activeMode == null -> AppRoute.Onboarding
        activePlayback != null -> AppRoute.Player(activeSession, activePlayback!!)
        addingNewAccount -> AppRoute.ConnectJellyfin(activeMode)
        showDownloadsScreen -> AppRoute.Downloads
        selectedItem != null -> AppRoute.Detail(activeMode, activeSession, selectedItem!!)
        selectedCollection != null -> AppRoute.CollectionDetail(activeSession, selectedCollection!!)
        (activeMode == AppSourceMode.JELLYFIN || (activeMode == AppSourceMode.BOTH && !jellyfinSetupSkipped)) && activeSession == null ->
            AppRoute.ConnectJellyfin(activeMode)
        (activeMode == AppSourceMode.SMB || activeMode == AppSourceMode.BOTH) && !smbSetupDismissed && smbShares.isEmpty() ->
            AppRoute.SmbSetup(activeMode)
        else -> AppRoute.Main(activeMode, activeSession)
    }

    val downloadBadgeCount = remember(offlineDownloads) {
        offlineDownloads.values.count {
            it.status == OfflineDownloadRecord.STATUS_DOWNLOADING ||
                it.status == OfflineDownloadRecord.STATUS_COMPLETED
        }
    }

    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = {
            when {
                targetState is AppRoute.Player || initialState is AppRoute.Player ->
                    fadeIn(tween(240)) togetherWith fadeOut(tween(200))
                targetState is AppRoute.Detail || targetState is AppRoute.CollectionDetail || targetState is AppRoute.Downloads ->
                    (fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 10 }) togetherWith fadeOut(tween(180))
                initialState is AppRoute.Detail || initialState is AppRoute.CollectionDetail || initialState is AppRoute.Downloads ->
                    fadeIn(tween(200)) togetherWith (fadeOut(tween(220)) + slideOutVertically(tween(220)) { it / 12 })
                else -> fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            }
        },
        label = "appRouteTransition"
    ) { route ->
        when (route) {
            AppRoute.Onboarding -> SourceModeOnboardingScreen(
                onSelectMode = { chosen ->
                    sessionManager.saveSourceMode(chosen)
                    sourceMode = chosen
                    jellyfinSetupSkipped = false
                    smbSetupDismissed = smbShares.isNotEmpty()
                    activeTab = NavTab.Home
                    sourceFilter = SourceFilter.ALL
                }
            )

            is AppRoute.ConnectJellyfin -> {
                if (addingNewAccount) {
                    BackHandler { addingNewAccount = false }
                }
                ConnectServerScreen(
                    sessionManager = sessionManager,
                    canSkipToSmb = !addingNewAccount && route.mode == AppSourceMode.BOTH,
                    onChangeMode = {
                        if (addingNewAccount) {
                            addingNewAccount = false
                        } else {
                            sessionManager.clearSourceMode()
                            sourceMode = null
                        }
                    },
                    onSkipToSmb = {
                        jellyfinSetupSkipped = true
                    },
                    onConnected = { saved ->
                        sessionManager.saveSession(saved)
                        savedSessions = sessionManager.loadSavedSessions()
                        session = saved
                        addingNewAccount = false
                        collections = emptyList()
                        libraryItems = emptyList()
                        resumeItems = emptyList()
                        nextUpItems = emptyList()
                        refreshTrigger++
                    }
                )
            }

            is AppRoute.SmbSetup -> SmbFoldersAndManagerScreen(
                shares = smbShares,
                indexedFolders = indexedFolders,
                scrapeProgress = scrapeProgress,
                smbDb = smbDb,
                isSetupFlow = true,
                onAddOrUpdateShare = { share ->
                    smbShares = sessionManager.upsertSmbShare(share)
                },
                onDeleteShare = { share ->
                    smbShares = sessionManager.removeSmbShare(share.id)
                    smbDb.deleteByShare(share.id)
                    indexedFolders = smbDb.getIndexedFolders()
                    refreshTrigger++
                },
                onIndexAndScrapeFolder = { share, path, kind ->
                    triggerScrapeFolder(share, path, kind)
                },
                onRemoveIndexedFolder = { folderId ->
                    smbDb.removeIndexedFolder(folderId)
                    indexedFolders = smbDb.getIndexedFolders()
                },
                onRescanAll = { triggerRescanAllSmb() },
                onPlayRawVideo = { video -> startPlayback(video) },
                onFinishSetup = {
                    smbSetupDismissed = true
                    refreshTrigger++
                },
                onOpenSettings = {
                    sessionManager.clearSourceMode()
                    sourceMode = null
                }
            )

            is AppRoute.Player -> PlayerScreen(
                jellyfinSession = route.session,
                smbDb = smbDb,
                initialItem = route.playback.item,
                nextEpisode = route.playback.nextEpisode,
                playbackPreferences = playbackPreferences,
                onUpdatePreferences = ::updatePlaybackPreferences,
                onPlayNext = { nextEp ->
                    scope.launch {
                        val following = if (nextEp.origin == MediaOrigin.SMB) {
                            findNextSmbEpisode(nextEp, smbDb, smbShares)
                        } else if (route.session != null && nextEp.jellyfinItem != null) {
                            findNextJellyfinEpisode(route.session, nextEp.jellyfinItem)
                        } else null
                        val offlineNext = OfflineDownloadManager.getCompletedDownload(nextEp.id)
                        val playableNext = if (offlineNext != null) {
                            nextEp.copy(
                                origin = MediaOrigin.OFFLINE,
                                localFilePath = offlineNext.localVideoPath,
                                localSubtitlePath = offlineNext.localSubtitlePath
                            )
                        } else nextEp
                        activePlayback = ActivePlayback(item = playableNext, nextEpisode = following)
                    }
                },
                onBack = {
                    activePlayback = null
                    refreshTrigger++
                }
            )

            is AppRoute.CollectionDetail -> {
                BackHandler { selectedCollection = null }
                CollectionDetailScreen(
                    jellyfinSession = route.session,
                    collection = route.collection,
                    onBack = { selectedCollection = null },
                    onSelectItem = { item -> selectedItem = item }
                )
            }

            AppRoute.Downloads -> {
                BackHandler { showDownloadsScreen = false }
                DownloadsScreen(
                    downloads = offlineDownloads,
                    onBack = { showDownloadsScreen = false },
                    onPlayOffline = { rec ->
                        startPlayback(OfflineDownloadManager.toPlayableMediaItem(rec))
                    },
                    onDeleteOrCancel = { id ->
                        OfflineDownloadManager.cancelOrDeleteDownload(context, id)
                    }
                )
            }

            is AppRoute.Detail -> {
                BackHandler {
                    selectedItem = null
                    refreshTrigger++
                }
                DetailScreen(
                    jellyfinSession = route.session,
                    smbDb = smbDb,
                    initialItem = route.item,
                    offlineDownloads = offlineDownloads,
                    onStartDownload = { target ->
                        OfflineDownloadManager.startDownload(context, target, route.session)
                    },
                    onCancelOrDeleteDownload = { id ->
                        OfflineDownloadManager.cancelOrDeleteDownload(context, id)
                    },
                    onBack = {
                        selectedItem = null
                        refreshTrigger++
                    },
                    onPlay = { itemToPlay, nextEp -> startPlayback(itemToPlay, nextEp) },
                    onMetadataUpdated = {
                        refreshTrigger++
                        // Reload updated SMB item if still viewing detail
                        if (route.item.origin == MediaOrigin.SMB) {
                            val records = smbDb.getAllMediaItems()
                            val proj = UnifiedMediaMapper.buildSmbLibrary(records, smbShares.associateBy { it.id })
                            val refreshed = proj.libraryItems.firstOrNull {
                                it.id == route.item.id || (route.item.smbSeriesKey != null && it.tmdbOrPathMatches(route.item))
                            }
                            if (refreshed != null) selectedItem = refreshed
                        }
                    }
                )
            }

            is AppRoute.Main -> {
                val mode = route.mode
                val hasSmb = mode == AppSourceMode.SMB || mode == AppSourceMode.BOTH
                val hasBoth = mode == AppSourceMode.BOTH

                val effectiveFilter = if (hasBoth) sourceFilter else SourceFilter.ALL
                val filteredResume = remember(resumeItems, effectiveFilter) {
                    resumeItems.filterByOrigin(effectiveFilter)
                }
                val filteredNextUp = remember(nextUpItems, effectiveFilter) {
                    nextUpItems.filterByOrigin(effectiveFilter)
                }
                val filteredLibrary = remember(libraryItems, effectiveFilter) {
                    libraryItems.filterByOrigin(effectiveFilter)
                }

                val dockDestinations = remember(hasSmb) {
                    if (hasSmb) {
                        listOf(
                            DockDestination(NavTab.Home.id, NavTab.Home.label, Icons.Default.Home),
                            DockDestination(NavTab.Movies.id, NavTab.Movies.label, Icons.Default.Movie),
                            DockDestination(NavTab.Series.id, NavTab.Series.label, Icons.Default.Tv),
                            DockDestination(NavTab.Folders.id, NavTab.Folders.label, Icons.Default.Folder),
                            DockDestination(NavTab.Search.id, NavTab.Search.label, Icons.Default.Search)
                        )
                    } else {
                        listOf(
                            DockDestination(NavTab.Home.id, NavTab.Home.label, Icons.Default.Home),
                            DockDestination(NavTab.Movies.id, NavTab.Movies.label, Icons.Default.Movie),
                            DockDestination(NavTab.Series.id, NavTab.Series.label, Icons.Default.Tv),
                            DockDestination(NavTab.MyList.id, NavTab.MyList.label, Icons.Default.Bookmark),
                            DockDestination(NavTab.Search.id, NavTab.Search.label, Icons.Default.Search)
                        )
                    }
                }

                val mainContent: @Composable (Modifier) -> Unit = { contentModifier ->
                    Box(
                        modifier = contentModifier
                            .fillMaxSize()
                            .background(ObsidianBg)
                    ) {
                        if (loading && activeTab != NavTab.Folders) {
                            HomeSkeletonLoader()
                        } else if (loadError != null && filteredLibrary.isEmpty() && activeTab != NavTab.Folders) {
                            ErrorEmptyState(
                                message = loadError!!,
                                onRetry = { refreshTrigger++ },
                                onSwitchServer = { showSettingsDialog = true }
                            )
                        } else {
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                label = "tabCrossfade"
                            ) { tab ->
                                when (tab) {
                                    NavTab.Home -> HomeScreen(
                                        hasBothSources = hasBoth,
                                        hasSmb = hasSmb,
                                        sourceFilter = sourceFilter,
                                        onSourceFilterChange = { sourceFilter = it },
                                        scrapeProgress = scrapeProgress,
                                        resumeItems = filteredResume,
                                        nextUpItems = filteredNextUp,
                                        libraryItems = filteredLibrary,
                                        collections = if (effectiveFilter == SourceFilter.SMB) emptyList() else collections,
                                        downloadBadgeCount = downloadBadgeCount,
                                        onSelect = { selectedItem = it },
                                        onSelectCollection = { selectedCollection = it },
                                        onPlay = { startPlayback(it) },
                                        onOpenFolders = { activeTab = NavTab.Folders },
                                        onOpenDownloads = { showDownloadsScreen = true },
                                        onRefresh = {
                                            refreshTrigger++
                                            if (hasSmb && !scrapeProgress.isRunning) {
                                                triggerRescanAllSmb()
                                            }
                                        },
                                        onOpenAccount = { showSettingsDialog = true }
                                    )

                                    NavTab.Folders -> SmbFoldersAndManagerScreen(
                                        shares = smbShares,
                                        indexedFolders = indexedFolders,
                                        scrapeProgress = scrapeProgress,
                                        smbDb = smbDb,
                                        isSetupFlow = false,
                                        onAddOrUpdateShare = { share ->
                                            smbShares = sessionManager.upsertSmbShare(share)
                                        },
                                        onDeleteShare = { share ->
                                            smbShares = sessionManager.removeSmbShare(share.id)
                                            smbDb.deleteByShare(share.id)
                                            indexedFolders = smbDb.getIndexedFolders()
                                            refreshTrigger++
                                        },
                                        onIndexAndScrapeFolder = { share, path, kind ->
                                            triggerScrapeFolder(share, path, kind)
                                        },
                                        onRemoveIndexedFolder = { folderId ->
                                            smbDb.removeIndexedFolder(folderId)
                                            indexedFolders = smbDb.getIndexedFolders()
                                        },
                                        onRescanAll = { triggerRescanAllSmb() },
                                        onPlayRawVideo = { video -> startPlayback(video) }
                                    )

                                    else -> BrowseScreen(
                                        tab = tab,
                                        libraryItems = filteredLibrary,
                                        searchQuery = searchQuery,
                                        downloadBadgeCount = downloadBadgeCount,
                                        onSearchQueryChange = { searchQuery = it },
                                        onSelect = { selectedItem = it },
                                        onOpenDownloads = { showDownloadsScreen = true },
                                        onOpenAccount = { showSettingsDialog = true }
                                    )
                                }
                            }
                        }

                        if (!isTv) {
                            FloatingGlassDock(
                                destinations = dockDestinations,
                                selectedId = activeTab.id,
                                onSelect = { id ->
                                    activeTab = NavTab.entries.firstOrNull { it.id == id } ?: NavTab.Home
                                },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }

                if (isTv) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianBg)
                    ) {
                        TvNavigationRail(
                            destinations = dockDestinations,
                            selectedId = activeTab.id,
                            onSelect = { id ->
                                activeTab = NavTab.entries.firstOrNull { it.id == id } ?: NavTab.Home
                            },
                            onRefresh = {
                                refreshTrigger++
                                if (hasSmb && !scrapeProgress.isRunning) {
                                    triggerRescanAllSmb()
                                }
                            },
                            onOpenAccount = { showSettingsDialog = true }
                        )
                        mainContent(Modifier.weight(1f))
                    }
                } else {
                    mainContent(Modifier)
                }
            }
        }
    }

    // Unified Sources, Multi-Profile Switcher, Playback Preferences & Account Dialog
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = CarbonSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Sources & Account", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Active Source Mode", color = TextSecondary, fontSize = 12.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CarbonElevated)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppSourceMode.entries.forEach { m ->
                            val active = sourceMode == m
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (active) CinemaAmber else Color.Transparent)
                                    .bouncyClickable(
                                        scaleDown = 0.96f,
                                        focusShape = RoundedCornerShape(9.dp),
                                        focusScale = 1.02f
                                    ) {
                                        sessionManager.saveSourceMode(m)
                                        sourceMode = m
                                        jellyfinSetupSkipped = false
                                        if (m == AppSourceMode.JELLYFIN && activeTab == NavTab.Folders) {
                                            activeTab = NavTab.Home
                                        }
                                        if ((m == AppSourceMode.SMB || m == AppSourceMode.BOTH) && smbShares.isEmpty()) {
                                            smbSetupDismissed = false
                                        }
                                        showSettingsDialog = false
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (m) {
                                        AppSourceMode.JELLYFIN -> "Jellyfin"
                                        AppSourceMode.SMB -> "SMB"
                                        AppSourceMode.BOTH -> "Both"
                                    },
                                    color = if (active) ObsidianBg else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Multi-Server & User Profile Switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Jellyfin Servers & Profiles", color = TextSecondary, fontSize = 12.sp)
                        Surface(
                            color = CinemaAmber.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CinemaAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.bouncyClickable(focusShape = RoundedCornerShape(8.dp)) {
                                if (sourceMode == AppSourceMode.SMB) {
                                    sessionManager.saveSourceMode(AppSourceMode.BOTH)
                                    sourceMode = AppSourceMode.BOTH
                                }
                                showSettingsDialog = false
                                addingNewAccount = true
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Add Account", color = CinemaAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (savedSessions.isEmpty()) {
                        Text("No Jellyfin account connected yet.", color = TextMuted, fontSize = 11.5.sp)
                    } else {
                        savedSessions.forEach { profile ->
                            val isCurrent = activeSession?.profileKey == profile.profileKey
                            Surface(
                                color = if (isCurrent) CinemaAmber.copy(alpha = 0.14f) else CarbonElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrent) CinemaAmber.copy(alpha = 0.55f) else HairlineBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClickable(focusShape = RoundedCornerShape(12.dp)) {
                                        if (!isCurrent) {
                                            val switched = sessionManager.switchActiveSession(profile.profileKey)
                                            if (switched != null) {
                                                session = switched
                                                collections = emptyList()
                                                libraryItems = emptyList()
                                                resumeItems = emptyList()
                                                nextUpItems = emptyList()
                                                refreshTrigger++
                                            }
                                            showSettingsDialog = false
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${profile.username} · ${profile.serverName}",
                                            color = if (isCurrent) CinemaAmber else TextPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = profile.serverUrl,
                                            color = TextSecondary,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isCurrent) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Active",
                                            tint = CinemaAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            val nextActive = sessionManager.removeSavedSession(profile.profileKey)
                                            savedSessions = sessionManager.loadSavedSessions()
                                            session = nextActive
                                            collections = emptyList()
                                            libraryItems = emptyList()
                                            resumeItems = emptyList()
                                            nextUpItems = emptyList()
                                            refreshTrigger++
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Remove profile",
                                            tint = Color(0xFFF87171),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (sourceMode == AppSourceMode.SMB || sourceMode == AppSourceMode.BOTH) {
                        Text(
                            text = "SMB Shares: ${smbShares.size} connected · ${indexedFolders.size} indexed folder(s)",
                            color = TextPrimary,
                            fontSize = 12.sp
                        )
                    }

                    // Playback Preferences & Defaults shortcut
                    Surface(
                        color = CarbonElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable(focusShape = RoundedCornerShape(12.dp)) {
                                showSettingsDialog = false
                                showPreferencesDialog = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = CinemaAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Playback Preferences",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Languages · Subtitles · Skip -${playbackPreferences.skipBackSeconds}s/+${playbackPreferences.skipForwardSeconds}s · Boost",
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Offline Downloads Hub shortcut (Phones & Tablets)
                    if (!isTv) {
                        val readyCount = offlineDownloads.values.count { it.status == OfflineDownloadRecord.STATUS_COMPLETED }
                        Surface(
                            color = CarbonElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable(focusShape = RoundedCornerShape(12.dp)) {
                                    showSettingsDialog = false
                                    showDownloadsScreen = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    tint = CinemaAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Offline Downloads",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$readyCount ready · ${OfflineDownloadManager.formatBytes(OfflineDownloadManager.totalUsedBytes())}",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = CarbonElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (availableUpdate != null) CinemaAmber.copy(alpha = 0.5f) else HairlineBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !checkingUpdate) {
                                if (availableUpdate != null) {
                                    showSettingsDialog = false
                                    showUpdateDialog = true
                                } else {
                                    scope.launch {
                                        checkingUpdate = true
                                        updateStatusNote = null
                                        val found = AppUpdater.checkForUpdate()
                                        checkingUpdate = false
                                        if (found != null) {
                                            availableUpdate = found
                                            showSettingsDialog = false
                                            showUpdateDialog = true
                                        } else {
                                            updateStatusNote = "ReelFin v${BuildConfig.VERSION_NAME} is up to date."
                                        }
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = CinemaAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = when {
                                            checkingUpdate -> "Checking for updates..."
                                            availableUpdate != null -> "Update Ready (${availableUpdate!!.tagName})"
                                            else -> "Check for Updates"
                                        },
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = updateStatusNote ?: "Current: v${BuildConfig.VERSION_NAME}",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            if (checkingUpdate) {
                                CircularProgressIndicator(color = CinemaAmber, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Text("ReelFin v${BuildConfig.VERSION_NAME} · Media3 + FFmpeg + SMB2/3", color = TextMuted, fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Done", color = CinemaAmber, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showPreferencesDialog) {
        PlaybackPreferencesDialog(
            prefs = playbackPreferences,
            onUpdate = ::updatePlaybackPreferences,
            onDismiss = { showPreferencesDialog = false }
        )
    }

    // In-App Automatic Update Dialog
    if (showUpdateDialog && availableUpdate != null) {
        val rel = availableUpdate!!
        val sizeMb = if (rel.apkSizeBytes > 0L) String.format("%.1f MB", rel.apkSizeBytes / (1024f * 1024f)) else ""
        val isSigMismatch = installLaunchStatus == InstallLaunchStatus.SIGNATURE_MISMATCH
        AlertDialog(
            onDismissRequest = {
                if (!updateProgress.isDownloading) showUpdateDialog = false
            },
            containerColor = CarbonSurface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Update Available · ${rel.tagName}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = listOfNotNull("Current: v${BuildConfig.VERSION_NAME}", sizeMb.takeIf { it.isNotBlank() }).joinToString(" · "),
                        color = CinemaAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = rel.releaseNotes.take(420),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    if (updateProgress.isDownloading) {
                        val dlMb = updateProgress.downloadedBytes / (1024f * 1024f)
                        val totMb = updateProgress.totalBytes.coerceAtLeast(1L) / (1024f * 1024f)
                        LinearProgressIndicator(
                            progress = { updateProgress.fraction.coerceIn(0f, 1f) },
                            color = CinemaAmber,
                            trackColor = CarbonElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = String.format("Downloading %.0f%% (%.1f / %.1f MB)...", updateProgress.fraction * 100f, dlMb, totMb),
                            color = TextPrimary,
                            fontSize = 12.sp
                        )
                    }
                    when (installLaunchStatus) {
                        InstallLaunchStatus.NEEDS_INSTALL_PERMISSION -> {
                            Text(
                                text = "Enable \"Allow from this source\" for ReelFin in Android Settings, then return and tap Install Now.",
                                color = CinemaAmber,
                                fontSize = 12.sp
                            )
                        }
                        InstallLaunchStatus.SIGNATURE_MISMATCH -> {
                            Surface(
                                color = CinemaAmber.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CinemaAmber.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Text(
                                        text = "One-Time Reinstall Required",
                                        color = CinemaAmber,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "This release uses a new consistent signing key so future updates can install in-place. Tap Open Release Page to download the APK, uninstall this older ReelFin build once, then install the new APK.",
                                        color = TextPrimary,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                        InstallLaunchStatus.INVALID_APK -> {
                            Text(
                                text = "The downloaded APK was incomplete or invalid. Tap Update Now to download it again.",
                                color = Color(0xFFFCA5A5),
                                fontSize = 12.sp
                            )
                        }
                        InstallLaunchStatus.FAILED -> {
                            Text(
                                text = "Could not open Android's package installer. Tap Install Now to retry or download from GitHub Releases.",
                                color = Color(0xFFFCA5A5),
                                fontSize = 12.sp
                            )
                        }
                        InstallLaunchStatus.LAUNCHED -> {
                            Text(
                                text = "Installer opened. Tap Update when prompted by Android to finish installing ${rel.tagName}.",
                                color = CinemaAmber,
                                fontSize = 12.sp
                            )
                        }
                        null -> Unit
                    }
                    if (updateProgress.error != null) {
                        Text(
                            text = updateProgress.error!!,
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !updateProgress.isDownloading,
                    onClick = {
                        if (isSigMismatch) {
                            AppUpdater.openReleasePage(context, rel)
                            return@Button
                        }
                        val readyFile = updateProgress.downloadedFile
                        if (readyFile != null && readyFile.exists()) {
                            val status = AppUpdater.launchApkInstaller(context, readyFile)
                            installLaunchStatus = status
                            if (status == InstallLaunchStatus.INVALID_APK) {
                                runCatching { readyFile.delete() }
                                updateProgress = UpdateDownloadProgress()
                            }
                        } else {
                            installLaunchStatus = null
                            scope.launch {
                                val file = AppUpdater.downloadApk(context, rel) { prog ->
                                    updateProgress = prog
                                }
                                if (file != null) {
                                    val status = AppUpdater.launchApkInstaller(context, file)
                                    installLaunchStatus = status
                                    if (status == InstallLaunchStatus.INVALID_APK) {
                                        runCatching { file.delete() }
                                        updateProgress = UpdateDownloadProgress()
                                    }
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    val label = when {
                        updateProgress.isDownloading -> "Downloading..."
                        isSigMismatch -> "Open Release Page"
                        updateProgress.downloadedFile != null -> "Install Now"
                        else -> "Update Now"
                    }
                    Text(label, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                if (!updateProgress.isDownloading) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (isSigMismatch && updateProgress.downloadedFile?.exists() == true) {
                            TextButton(onClick = {
                                val file = updateProgress.downloadedFile!!
                                installLaunchStatus = AppUpdater.launchApkInstaller(
                                    context = context,
                                    apkFile = file,
                                    bypassSignatureCheck = true
                                )
                            }) {
                                Text("Try Anyway", color = CinemaAmber, fontSize = 12.sp)
                            }
                        }
                        TextButton(onClick = { showUpdateDialog = false }) {
                            Text("Later", color = TextSecondary)
                        }
                    }
                }
            }
        )
    }
}

private fun UnifiedMediaItem.tmdbOrPathMatches(other: UnifiedMediaItem): Boolean {
    return (smbRelativePath != null && smbRelativePath == other.smbRelativePath) ||
        (smbSeriesKey != null && other.smbEpisodes.any { ep -> smbEpisodes.any { it.id == ep.id } })
}

private fun List<UnifiedMediaItem>.filterByOrigin(filter: SourceFilter): List<UnifiedMediaItem> {
    return when (filter) {
        SourceFilter.ALL -> this
        SourceFilter.JELLYFIN -> filter { it.origin == MediaOrigin.JELLYFIN }
        SourceFilter.SMB -> filter { it.origin == MediaOrigin.SMB }
    }
}

private suspend fun findNextJellyfinEpisode(session: ServerSession, episode: JellyfinItem): UnifiedMediaItem? {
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
        if (idx >= 0 && idx + 1 < eps.size) {
            UnifiedMediaMapper.fromJellyfin(session, eps[idx + 1])
        } else null
    }.getOrNull()
}

private suspend fun findNextSmbEpisode(
    episode: UnifiedMediaItem,
    smbDb: SmbCatalogDatabase,
    shares: List<SmbShareConfig>
): UnifiedMediaItem? {
    val key = episode.smbSeriesKey ?: return null
    return withContext(Dispatchers.IO) {
        val sharesById = shares.associateBy { it.id }
        val sorted = smbDb.getAllMediaItems()
            .filter { it.seriesKey == key }
            .sortedWith(compareBy({ it.seasonNumber ?: 0 }, { it.episodeNumber ?: 0 }, { it.fileName }))
        val idx = sorted.indexOfFirst { it.id == episode.id }
        if (idx >= 0 && idx + 1 < sorted.size) {
            val next = sorted[idx + 1]
            UnifiedMediaMapper.fromSmbRecord(next, sharesById[next.shareId])
        } else null
    }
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
                        Text("Sources", color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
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
            // Empty state for SMB mode when shares haven't been indexed yet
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

                // Clean segmented source switcher in Both mode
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

        // Scroll-aware Top Header on mobile/tablets (TV uses left TvNavigationRail)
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
private fun HeroCarousel(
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
private fun BrowseScreen(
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
                LibrarySortOption.RATING_DESC -> matched.sortedByDescending { it.communityRating ?: 0.0 }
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
                    .padding(horizontal = horizontalPad)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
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
private fun LandscapeRow(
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
private fun SectionTitle(title: String) {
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
            // Top-left crisp Quality & HDR overlay badges on both Movies & Series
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

@Composable
private fun DetailScreen(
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

                    // Prefer Season 1 (first regular season > 0, not Specials) by default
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

                    // Flat anime/folder fallback: if season filter returned empty, query all series episodes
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

                    // Technical Media Badges: Resolution (4K/1080p) · HDR / Dolby Vision · Dolby Atmos / Digital+ / DTS · Source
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

                    // Offline Download action for Movies on Android Phones & Tablets
                    if (!isTv && item.type != "Series") {
                        Spacer(Modifier.height(10.dp))
                        DownloadActionButton(
                            record = offlineDownloads[item.id],
                            onStartDownload = { onStartDownload(item) },
                            onCancelOrDelete = { onCancelOrDeleteDownload(item.id) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Nova-style manual key-free "Fix Match" action for SMB items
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
                            ep.hdrLabel?.let {
                                (if (it == "Dolby Vision") "DV" else it) to true
                            },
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

@Composable
private fun ConnectServerScreen(
    sessionManager: SessionManager,
    canSkipToSmb: Boolean,
    onChangeMode: () -> Unit,
    onSkipToSmb: () -> Unit,
    onConnected: (ServerSession) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isTv = LocalIsTv.current
    val deviceId = remember { sessionManager.getOrCreateDeviceId() }
    var useQuickConnect by remember(isTv) { mutableStateOf(isTv) }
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
        GlassIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Change source mode",
            onClick = onChangeMode,
            modifier = Modifier
                .padding(if (isTv) 28.dp else 16.dp)
                .align(Alignment.TopStart)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = if (isTv) 540.dp else 600.dp)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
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
            Text("Connect Jellyfin", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                text = if (isTv) {
                    "Use Quick Connect to sign in effortlessly from your phone or computer — no TV typing needed."
                } else {
                    "Sign in once to your Jellyfin server. Your credentials stay saved securely on this device."
                },
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CarbonSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp)
            ) {
                val modes = if (isTv) {
                    listOf(true to "Quick Connect", false to "Password")
                } else {
                    listOf(false to "Password", true to "Quick Connect")
                }
                modes.forEach { (isQc, label) ->
                    val selected = useQuickConnect == isQc
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) CinemaAmber else Color.Transparent)
                            .bouncyClickable(
                                scaleDown = 0.96f,
                                focusShape = RoundedCornerShape(10.dp),
                                focusScale = 1.02f
                            ) {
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
                        modifier = Modifier.padding(if (isTv) 24.dp else 20.dp)
                    ) {
                        Text("Approve in Jellyfin → Quick Connect", color = TextSecondary, fontSize = if (isTv) 14.sp else 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = quickConnectCode!!,
                            color = CinemaAmber,
                            fontSize = if (isTv) 44.sp else 34.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 8.sp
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

            if (canSkipToSmb) {
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = onSkipToSmb,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Skip for now & set up SMB Shares", color = TextSecondary, fontSize = 13.sp)
                }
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
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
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
