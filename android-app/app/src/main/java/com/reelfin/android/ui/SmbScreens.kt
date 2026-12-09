package com.reelfin.android.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reelfin.android.data.AppSourceMode
import com.reelfin.android.data.SmbShareConfig
import com.reelfin.android.data.UnifiedMediaItem
import com.reelfin.android.data.UnifiedMediaMapper
import com.reelfin.android.smb.DiscoveredSmbHost
import com.reelfin.android.smb.IndexedSmbFolder
import com.reelfin.android.smb.MetadataSearchCandidate
import com.reelfin.android.smb.OpenMetadataClient
import com.reelfin.android.smb.SmbCatalogDatabase
import com.reelfin.android.smb.SmbClientManager
import com.reelfin.android.smb.SmbNetworkScanner
import com.reelfin.android.smb.SmbRemoteEntry
import com.reelfin.android.smb.SmbScrapeProgress
import com.reelfin.android.tv.LocalIsTv
import com.reelfin.android.ui.theme.CarbonElevated
import com.reelfin.android.ui.theme.CarbonSurface
import com.reelfin.android.ui.theme.CinemaAmber
import com.reelfin.android.ui.theme.HairlineBorder
import com.reelfin.android.ui.theme.ObsidianBg
import com.reelfin.android.ui.theme.TextMuted
import com.reelfin.android.ui.theme.TextPrimary
import com.reelfin.android.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/**
 * First-launch 3-option mode picker: Jellyfin, SMB (Nova-style), or Both.
 */
@Composable
fun SourceModeOnboardingScreen(
    onSelectMode: (AppSourceMode) -> Unit
) {
    val isTv = LocalIsTv.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF141722), ObsidianBg, ObsidianBg)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = if (isTv) 580.dp else 640.dp)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CinemaAmber.copy(alpha = 0.14f))
                    .border(1.dp, CinemaAmber.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(30.dp))
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Welcome to ReelFin",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Text(
                text = "Choose how you want to stream your media. You can change or add sources anytime in settings.",
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 28.dp)
            )

            SourceOptionCard(
                icon = Icons.Default.Dns,
                title = "Jellyfin Server",
                subtitle = "Stream from your self-hosted Jellyfin server with Quick Connect and watch sync.",
                accent = false,
                onClick = { onSelectMode(AppSourceMode.JELLYFIN) }
            )
            Spacer(Modifier.height(12.dp))
            SourceOptionCard(
                icon = Icons.Default.Storage,
                title = "SMB Network Shares",
                subtitle = "Browse NAS or PC folders and auto-scrape Movies & TV posters like Nova Video Player.",
                accent = false,
                onClick = { onSelectMode(AppSourceMode.SMB) }
            )
            Spacer(Modifier.height(12.dp))
            SourceOptionCard(
                icon = Icons.Default.Layers,
                title = "Both (Jellyfin + SMB)",
                subtitle = "Unify your Jellyfin libraries and local SMB shares in one all-codec cinema player.",
                accent = true,
                onClick = { onSelectMode(AppSourceMode.BOTH) }
            )
        }
    }
}

@Composable
private fun SourceOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (accent) CinemaAmber.copy(alpha = 0.12f) else CarbonSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (accent) CinemaAmber.copy(alpha = 0.5f) else HairlineBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(
                scaleDown = 0.97f,
                focusShape = RoundedCornerShape(18.dp),
                focusScale = 1.025f,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (accent) CinemaAmber else CarbonElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (accent) ObsidianBg else CinemaAmber,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

/**
 * Full Nova-style SMB Network Discovery, Share Manager, Folder Browser, and Folder Indexer.
 * Used both in the initial SMB setup flow and as the live "Folders" tab in the main app.
 */
@Composable
fun SmbFoldersAndManagerScreen(
    shares: List<SmbShareConfig>,
    indexedFolders: List<IndexedSmbFolder>,
    scrapeProgress: SmbScrapeProgress,
    smbDb: SmbCatalogDatabase,
    isSetupFlow: Boolean,
    onAddOrUpdateShare: (SmbShareConfig) -> Unit,
    onDeleteShare: (SmbShareConfig) -> Unit,
    onIndexAndScrapeFolder: (SmbShareConfig, String, String) -> Unit,
    onRemoveIndexedFolder: (String) -> Unit,
    onRescanAll: () -> Unit,
    onPlayRawVideo: (UnifiedMediaItem) -> Unit,
    onFinishSetup: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isTv = LocalIsTv.current
    val horizontalPad = if (isTv) 32.dp else 20.dp
    val scope = rememberCoroutineScope()

    var activeShare by remember { mutableStateOf<SmbShareConfig?>(null) }
    var currentPath by remember { mutableStateOf("") }
    var dirEntries by remember { mutableStateOf<List<SmbRemoteEntry>>(emptyList()) }
    var loadingDir by remember { mutableStateOf(false) }
    var dirError by remember { mutableStateOf<String?>(null) }

    var discoveredHosts by remember { mutableStateOf<List<DiscoveredSmbHost>>(emptyList()) }
    var scanningLan by remember { mutableStateOf(false) }
    var showAddShareDialog by remember { mutableStateOf(false) }
    var prefillHost by remember { mutableStateOf("") }
    var indexTargetPath by remember { mutableStateOf<String?>(null) }

    // Load directory entries whenever user enters a share or subfolder
    LaunchedEffect(activeShare?.id, currentPath) {
        val sh = activeShare ?: return@LaunchedEffect
        loadingDir = true
        dirError = null
        runCatching {
            SmbClientManager.listDirectory(sh, currentPath)
        }.onSuccess { list ->
            dirEntries = list
        }.onFailure { err ->
            dirError = err.message ?: "Unable to read SMB directory."
            dirEntries = emptyList()
        }
        loadingDir = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad, vertical = if (isTv) 18.dp else 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                if (activeShare != null) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Up folder",
                        onClick = {
                            if (currentPath.isBlank()) {
                                activeShare = null
                            } else {
                                currentPath = SmbClientManager.parentPath(currentPath)
                            }
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column {
                    Text(
                        text = activeShare?.displayName ?: if (isSetupFlow) "Connect SMB Shares" else "SMB Folders",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activeShare != null) {
                        Text(
                            text = "/${activeShare!!.shareName}" + if (currentPath.isNotBlank()) "/${currentPath.replace('\\', '/')}" else "",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeShare == null) {
                    GlassIconButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Add SMB Share",
                        tint = CinemaAmber,
                        onClick = {
                            prefillHost = ""
                            showAddShareDialog = true
                        }
                    )
                } else {
                    GlassIconButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Refresh folder",
                        onClick = {
                            val sh = activeShare ?: return@GlassIconButton
                            scope.launch {
                                loadingDir = true
                                dirError = null
                                runCatching { SmbClientManager.listDirectory(sh, currentPath) }
                                    .onSuccess { dirEntries = it }
                                    .onFailure { dirError = it.message }
                                loadingDir = false
                            }
                        }
                    )
                }
            }
        }

        // Live Scraping Status Strip
        if (scrapeProgress.isRunning) {
            Surface(
                color = CinemaAmber.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CinemaAmber.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    CircularProgressIndicator(
                        color = CinemaAmber,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Scraping ${scrapeProgress.scannedCount}/${scrapeProgress.totalCount} · ${scrapeProgress.currentLabel}",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (activeShare != null) {
            // Inside a mounted SMB Share — Nova-style Folder & Video Browser
            val sh = activeShare!!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { indexTargetPath = currentPath },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Index & Scrape This Folder", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            if (loadingDir) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CinemaAmber)
                }
            } else if (dirError != null) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(dirError!!, color = Color(0xFFFCA5A5), fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = 8.dp,
                        bottom = if (isTv) 36.dp else 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val visibleEntries = dirEntries.filter { it.isDirectory || it.isVideo }
                    if (visibleEntries.isEmpty()) {
                        item {
                            Text(
                                text = "No folders or video files found here.",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    }
                    items(visibleEntries, key = { it.relativePath }) { entry ->
                        val record = if (entry.isVideo) {
                            remember(entry.relativePath) {
                                smbDb.getMediaById(SmbCatalogDatabase.makeItemId(sh.id, entry.relativePath))
                            }
                        } else null

                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable(scaleDown = 0.98f) {
                                    if (entry.isDirectory) {
                                        currentPath = entry.relativePath
                                    } else {
                                        val playable = UnifiedMediaMapper.fromRawSmbVideo(
                                            share = sh,
                                            relativePath = entry.relativePath,
                                            fileName = entry.name,
                                            existingRecord = record
                                        )
                                        onPlayRawVideo(playable)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(CarbonElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Movie,
                                        contentDescription = null,
                                        tint = if (entry.isDirectory) CinemaAmber else TextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = record?.title ?: entry.name,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = if (entry.isDirectory) {
                                        "Folder"
                                    } else {
                                        val mb = entry.sizeBytes / (1024L * 1024L)
                                        val sizeText = if (mb >= 1024) String.format("%.1f GB", mb / 1024f) else "$mb MB"
                                        listOfNotNull(
                                            entry.extension.uppercase(),
                                            sizeText,
                                            if (record?.watched == true) "Watched" else null
                                        ).joinToString(" · ")
                                    }
                                    Text(text = meta, color = TextSecondary, fontSize = 11.sp)
                                }
                                if (entry.isVideo) {
                                    Icon(
                                        imageVector = if (record?.watched == true) Icons.Default.Check else Icons.Default.PlayArrow,
                                        contentDescription = "Play",
                                        tint = CinemaAmber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Root SMB Manager: Saved Shares + LAN Discovery + Indexed Folders
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = 6.dp,
                    bottom = if (isSetupFlow || isTv) 32.dp else 112.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // LAN Discovery Card
                item {
                    Surface(
                        color = CarbonSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Local Network Discovery", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    Text(
                                        text = "Scan Wi-Fi for Windows PCs, NAS boxes, and Samba shares.",
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        if (!scanningLan) {
                                            scanningLan = true
                                            discoveredHosts = emptyList()
                                            scope.launch {
                                                val found = SmbNetworkScanner.scanLanForSmbHosts(context) { host ->
                                                    scope.launch {
                                                        if (discoveredHosts.none { it.ip == host.ip }) {
                                                            discoveredHosts = discoveredHosts + host
                                                        }
                                                    }
                                                }
                                                discoveredHosts = found
                                                scanningLan = false
                                            }
                                        }
                                    },
                                    enabled = !scanningLan,
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.WifiFind, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (scanningLan) "Scanning..." else "Scan LAN", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                            }

                            if (discoveredHosts.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                discoveredHosts.forEach { host ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(CarbonElevated)
                                            .bouncyClickable(
                                                scaleDown = 0.97f,
                                                focusShape = RoundedCornerShape(10.dp),
                                                focusScale = 1.02f
                                            ) {
                                                prefillHost = host.ip
                                                showAddShareDialog = true
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(host.hostname, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            Text(host.ip, color = TextSecondary, fontSize = 11.sp)
                                        }
                                        Text("Connect", color = CinemaAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                }
                            }
                        }
                    }
                }

                // Saved Shares Section
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Saved SMB Shares", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        if (indexedFolders.isNotEmpty()) {
                            TextButton(onClick = onRescanAll, enabled = !scrapeProgress.isRunning) {
                                Text("Rescan All", color = CinemaAmber, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (shares.isEmpty()) {
                    item {
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No SMB shares added yet", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Scan your Wi-Fi above or tap Add Share to enter your NAS/PC IP and share name.",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        prefillHost = ""
                                        showAddShareDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Add SMB Share Manually", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(shares, key = { it.id }) { share ->
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable(scaleDown = 0.98f) {
                                    activeShare = share
                                    currentPath = ""
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CarbonElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Storage, contentDescription = null, tint = CinemaAmber, modifier = Modifier.size(21.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(share.displayName, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "smb://${share.host}/${share.shareName}",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteShare(share) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove share", tint = TextMuted, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }

                // Indexed Folders List
                if (indexedFolders.isNotEmpty()) {
                    item {
                        Text(
                            text = "Indexed Library Folders",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(indexedFolders, key = { it.id }) { folder ->
                        val ownerShare = shares.firstOrNull { it.id == folder.shareId }
                        Surface(
                            color = CarbonSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${ownerShare?.displayName ?: "Share"} / ${folder.folderPath.ifBlank { "(Root)" }.replace('\\', '/')}",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Scraper mode: ${folder.mediaKind}",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(onClick = { onRemoveIndexedFolder(folder.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Unindex", tint = TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (isSetupFlow && onFinishSetup != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onOpenSettings != null) {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text("Mode", color = TextPrimary)
                        }
                    }
                    Button(
                        onClick = onFinishSetup,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = if (shares.isEmpty()) "Skip to Library" else "Open ReelFin Library",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }

    // Add Share Dialog
    if (showAddShareDialog) {
        AddSmbShareDialog(
            initialHost = prefillHost,
            onDismiss = { showAddShareDialog = false },
            onSaved = { share ->
                onAddOrUpdateShare(share)
                showAddShareDialog = false
                activeShare = share
                currentPath = ""
            }
        )
    }

    // Index Folder Mode Picker Dialog
    if (indexTargetPath != null && activeShare != null) {
        AlertDialog(
            onDismissRequest = { indexTargetPath = null },
            containerColor = CarbonSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Index & Scrape Folder", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose how ReelFin should scrape files inside /${indexTargetPath!!.ifBlank { activeShare!!.shareName }.replace('\\', '/')}:",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    listOf(
                        "AUTO" to "Auto-Detect Movies & TV Shows",
                        "MOVIE" to "Movies Only",
                        "TV" to "TV Shows Only"
                    ).forEach { (kind, label) ->
                        Surface(
                            color = CarbonElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable(
                                    scaleDown = 0.97f,
                                    focusShape = RoundedCornerShape(12.dp),
                                    focusScale = 1.02f
                                ) {
                                    onIndexAndScrapeFolder(activeShare!!, indexTargetPath!!, kind)
                                    indexTargetPath = null
                                }
                        ) {
                            Text(
                                text = label,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { indexTargetPath = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AddSmbShareDialog(
    initialHost: String,
    onDismiss: () -> Unit,
    onSaved: (SmbShareConfig) -> Unit
) {
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    var displayName by remember { mutableStateOf("") }
    var host by remember { mutableStateOf(initialHost) }
    var shareName by remember { mutableStateOf("") }
    var isGuest by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var domain by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val hostFocus = remember { FocusRequester() }
    val shareNameFocus = remember { FocusRequester() }
    val displayNameFocus = remember { FocusRequester() }
    val usernameFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val domainFocus = remember { FocusRequester() }
    val connectBtnFocus = remember { FocusRequester() }

    val canConnect = !testing && host.isNotBlank() && shareName.isNotBlank()

    fun submitShare() {
        if (!canConnect) return
        keyboardController?.hide()
        scope.launch {
            testing = true
            errorMsg = null
            val candidate = SmbShareConfig(
                displayName = displayName.trim().ifBlank { "${host.trim()} / ${shareName.trim()}" },
                host = host.trim(),
                shareName = shareName.trim().trim('/', '\\'),
                username = username.trim(),
                password = password,
                domain = domain.trim(),
                isGuest = isGuest
            )
            val res = SmbClientManager.testConnection(candidate)
            testing = false
            res.onSuccess { onSaved(candidate) }
                .onFailure { err -> errorMsg = err.message ?: "Could not connect to SMB share." }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Add SMB Share", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding()
            ) {
                SmbDialogField(
                    value = host,
                    onValueChange = { host = it },
                    placeholder = "Host / IP (e.g. 192.168.1.10)",
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                    focusRequester = hostFocus,
                    nextFocusRequester = shareNameFocus
                )
                SmbDialogField(
                    value = shareName,
                    onValueChange = { shareName = it },
                    placeholder = "Share Name (e.g. Media or Movies)",
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                    focusRequester = shareNameFocus,
                    previousFocusRequester = hostFocus,
                    nextFocusRequester = displayNameFocus
                )
                SmbDialogField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    placeholder = "Display Name (optional)",
                    keyboardType = KeyboardType.Text,
                    imeAction = if (isGuest) ImeAction.Done else ImeAction.Next,
                    focusRequester = displayNameFocus,
                    previousFocusRequester = shareNameFocus,
                    nextFocusRequester = if (isGuest) connectBtnFocus else usernameFocus,
                    hideKeyboardOnAdvance = isGuest,
                    onImeAction = if (isGuest) {
                        {
                            keyboardController?.hide()
                            if (canConnect) submitShare() else runCatching { connectBtnFocus.requestFocus() }
                        }
                    } else null
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { isGuest = !isGuest }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Guest / Anonymous Login", color = TextPrimary, fontSize = 13.sp)
                    Switch(
                        checked = isGuest,
                        onCheckedChange = { isGuest = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = CinemaAmber)
                    )
                }

                if (!isGuest) {
                    SmbDialogField(
                        value = username,
                        onValueChange = { username = it },
                        placeholder = "Username",
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                        focusRequester = usernameFocus,
                        previousFocusRequester = displayNameFocus,
                        nextFocusRequester = passwordFocus
                    )
                    SmbDialogField(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = "Password",
                        isPassword = true,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                        focusRequester = passwordFocus,
                        previousFocusRequester = usernameFocus,
                        nextFocusRequester = domainFocus
                    )
                    SmbDialogField(
                        value = domain,
                        onValueChange = { domain = it },
                        placeholder = "Workgroup / Domain (optional)",
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                        focusRequester = domainFocus,
                        previousFocusRequester = passwordFocus,
                        nextFocusRequester = connectBtnFocus,
                        hideKeyboardOnAdvance = true,
                        onImeAction = {
                            keyboardController?.hide()
                            if (canConnect) submitShare() else runCatching { connectBtnFocus.requestFocus() }
                        }
                    )
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = Color(0xFFFCA5A5), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = ::submitShare,
                enabled = canConnect,
                colors = ButtonDefaults.buttonColors(containerColor = CinemaAmber, contentColor = ObsidianBg),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.focusRequester(connectBtnFocus)
            ) {
                Text(if (testing) "Testing..." else "Connect", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

/**
 * Zero-key Nova-style "Fix Match" manual re-scraper dialog for SMB movies & TV shows.
 */
@Composable
fun FixMatchDialog(
    initialQuery: String,
    isTv: Boolean,
    onDismiss: () -> Unit,
    onSelectCandidate: (MetadataSearchCandidate) -> Unit
) {
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf(initialQuery) }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<MetadataSearchCandidate>>(emptyList()) }

    fun runSearch() {
        keyboardController?.hide()
        scope.launch {
            searching = true
            results = OpenMetadataClient.searchCandidates(query, isTv)
            searching = false
        }
    }

    LaunchedEffect(Unit) {
        if (query.isNotBlank()) {
            searching = true
            results = OpenMetadataClient.searchCandidates(query, isTv)
            searching = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Fix Match", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        SmbDialogField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = "Search title...",
                            imeAction = ImeAction.Search,
                            hideKeyboardOnAdvance = true,
                            onImeAction = ::runSearch
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = CinemaAmber,
                        onClick = ::runSearch
                    )
                }
                if (searching) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CinemaAmber, modifier = Modifier.size(24.dp))
                    }
                } else if (results.isEmpty()) {
                    Text(
                        text = "No matches found. Try shortening or editing the title above.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { "${it.source}:${it.id}" }) { candidate ->
                            Surface(
                                color = CarbonElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectCandidate(candidate) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CinemaArtwork(
                                        url = candidate.posterUrl ?: "",
                                        contentDescription = candidate.title,
                                        modifier = Modifier
                                            .width(42.dp)
                                            .height(62.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = listOfNotNull(candidate.title, candidate.year?.toString()).joinToString(" · "),
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!candidate.overview.isNullOrBlank()) {
                                            Text(
                                                text = candidate.overview,
                                                color = TextSecondary,
                                                fontSize = 11.sp,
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
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun SmbDialogField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    focusRequester: FocusRequester? = null,
    nextFocusRequester: FocusRequester? = null,
    previousFocusRequester: FocusRequester? = null,
    hideKeyboardOnAdvance: Boolean = false,
    onImeAction: (() -> Unit)? = null
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }

    fun moveToNext() {
        if (hideKeyboardOnAdvance) keyboardController?.hide()
        if (nextFocusRequester != null) {
            runCatching { nextFocusRequester.requestFocus() }
                .onFailure { focusManager.moveFocus(FocusDirection.Down) }
        } else {
            focusManager.moveFocus(FocusDirection.Down)
        }
    }

    fun moveToPrevious() {
        if (previousFocusRequester != null) {
            runCatching { previousFocusRequester.requestFocus() }
                .onFailure { focusManager.moveFocus(FocusDirection.Up) }
        } else {
            focusManager.moveFocus(FocusDirection.Up)
        }
    }

    fun triggerAction() {
        if (onImeAction != null) {
            onImeAction()
        } else if (imeAction == ImeAction.Next) {
            moveToNext()
        } else {
            keyboardController?.hide()
            moveToNext()
        }
    }

    val fieldModifier = Modifier
        .fillMaxWidth()
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
            if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (keyEvent.key) {
                Key.Enter, Key.NumPadEnter -> {
                    triggerAction()
                    true
                }
                Key.Tab -> {
                    if (keyEvent.isShiftPressed) moveToPrevious() else moveToNext()
                    true
                }
                Key.DirectionDown -> {
                    if (hideKeyboardOnAdvance) keyboardController?.hide()
                    if (!focusManager.moveFocus(FocusDirection.Down)) moveToNext()
                    true
                }
                Key.DirectionUp -> {
                    if (!focusManager.moveFocus(FocusDirection.Up)) moveToPrevious()
                    true
                }
                else -> false
            }
        }
        .border(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = if (isFocused) CinemaAmber else HairlineBorder,
            shape = RoundedCornerShape(12.dp)
        )

    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = TextMuted, fontSize = 13.sp) },
        singleLine = true,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction,
            autoCorrectEnabled = false
        ),
        keyboardActions = KeyboardActions(
            onNext = { moveToNext() },
            onDone = { if (imeAction == ImeAction.Next) moveToNext() else triggerAction() },
            onGo = { triggerAction() },
            onSearch = { triggerAction() }
        ),
        shape = RoundedCornerShape(12.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = CarbonElevated,
            unfocusedContainerColor = CarbonElevated,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = CinemaAmber
        ),
        modifier = fieldModifier
    )
}
