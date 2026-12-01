package com.nexaplay.video.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FiberNew
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexaplay.video.R
import com.nexaplay.video.data.model.BottomTab
import com.nexaplay.video.data.model.FolderItem
import com.nexaplay.video.data.model.HomeCategory
import com.nexaplay.video.data.model.PlaylistItem
import com.nexaplay.video.data.model.VideoItem
import com.nexaplay.video.data.prefs.CategoryIndicatorStyle
import com.nexaplay.video.data.prefs.NavLabelMode
import com.nexaplay.video.data.prefs.SettingsSnapshot
import com.nexaplay.video.playback.NexaPlayerController
import com.nexaplay.video.ui.components.ConfirmationDialog
import com.nexaplay.video.ui.components.EmptyStateView
import com.nexaplay.video.ui.components.FolderGridCard
import com.nexaplay.video.ui.components.FolderListRow
import com.nexaplay.video.ui.components.PlaylistPickerDialog
import com.nexaplay.video.ui.components.SortOptionsSheet
import com.nexaplay.video.ui.components.TextInputDialog
import com.nexaplay.video.ui.components.VideoGridCard
import com.nexaplay.video.ui.components.VideoListRow
import com.nexaplay.video.ui.theme.NexaThemeTokens

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    uiState: HomeUiState,
    settings: SettingsSnapshot,
    libraryVersion: Long,
    onRequestPermission: () -> Unit,
    onLaunchSafFolderPicker: () -> Unit,
    onPlayQueue: (List<VideoItem>, Int, Boolean, String?) -> Unit,
    onShareVideos: (List<VideoItem>) -> Unit
) {
    val colors = NexaThemeTokens.colors
    val ui = NexaThemeTokens.uiConfig
    val prefs = viewModel.prefs
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.toastMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    // Dialog / BottomSheet states
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showRootSortSheet by remember { mutableStateOf(false) }
    var activeVideoMenu by remember { mutableStateOf<VideoItem?>(null) }
    var activeFolderMenu by remember { mutableStateOf<FolderItem?>(null) }
    var videoPropertiesTarget by remember { mutableStateOf<VideoItem?>(null) }
    var folderPropertiesTarget by remember { mutableStateOf<FolderItem?>(null) }
    var renameTarget by remember { mutableStateOf<VideoItem?>(null) }
    var deleteConfirmTargets by remember { mutableStateOf<List<VideoItem>?>(null) }
    var playlistPickerTargets by remember { mutableStateOf<List<VideoItem>?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renamePlaylistTarget by remember { mutableStateOf<PlaylistItem?>(null) }
    var deletePlaylistTarget by remember { mutableStateOf<PlaylistItem?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    // Derived library state keyed on libraryVersion + uiState
    val sortedFolders = remember(uiState.allFolders, settings.folderSort, libraryVersion) {
        viewModel.sortFolders(uiState.allFolders, settings.folderSort)
    }
    val allVideosSorted = remember(uiState.allVideos, settings.defaultVideoSort, libraryVersion) {
        viewModel.sortVideos(uiState.allVideos, settings.defaultVideoSort)
    }
    val openFolder = remember(uiState.openFolderId, uiState.allFolders) {
        uiState.openFolderId?.let { id -> uiState.allFolders.firstOrNull { it.id == id } }
    }
    val openFolderVideos = remember(openFolder, settings.perFolderSort, settings.defaultVideoSort, libraryVersion) {
        openFolder?.let { viewModel.sortVideosForFolder(it.videos, it.id) } ?: emptyList()
    }
    val homeResumeVideo = remember(uiState.allVideos, libraryVersion) { viewModel.getHomeResumeVideo() }

    val selectionMode = uiState.selectedVideoKeys.isNotEmpty()
    val selectedVideosList = remember(uiState.selectedVideoKeys, uiState.allVideos) {
        uiState.allVideos.filter { it.stableKey in uiState.selectedVideoKeys }
    }

    if (uiState.searchActive) {
        val activeScope = uiState.searchScopeOverride ?: settings.searchScope
        val matchedVideos = remember(uiState.searchQuery, uiState.allVideos, settings.searchIncludeMetadata) {
            viewModel.searchVideos(uiState.searchQuery)
        }
        val matchedFolders = remember(uiState.searchQuery, uiState.allFolders) {
            viewModel.searchFolders(uiState.searchQuery)
        }
        val matchedPlaylists = remember(uiState.searchQuery, libraryVersion) {
            viewModel.searchPlaylists(uiState.searchQuery)
        }
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            SearchOverlay(
                query = uiState.searchQuery,
                activeScope = activeScope,
                matchedVideos = matchedVideos,
                matchedFolders = matchedFolders,
                matchedPlaylists = matchedPlaylists,
                settings = settings,
                prefs = prefs,
                onQueryChange = viewModel::updateSearchQuery,
                onScopeChange = viewModel::setSearchScope,
                onClose = viewModel::closeSearch,
                onPlayVideo = { list, idx -> onPlayQueue(list, idx, false, null) },
                onOpenFolder = { viewModel.openFolder(it.id) },
                onOpenPlaylist = { viewModel.openPlaylist(it.id) },
                onOpenVideoMenu = { activeVideoMenu = it },
                onOpenFolderMenu = { activeFolderMenu = it }
            )
        }
        return
    }

    Scaffold(
        containerColor = colors.mainBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.secondaryBackground)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                if (selectionMode) {
                    // Multi-select Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = viewModel::clearSelection, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Exit selection", tint = colors.primaryText)
                        }
                        Text(
                            text = "${uiState.selectedVideoKeys.size} selected",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val targetPool = openFolder?.videos ?: uiState.allVideos
                                viewModel.selectAll(targetPool)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.SelectAll, contentDescription = "Select all", tint = colors.primaryAccent)
                        }
                    }
                } else {
                    // Main Top Toolbar: Logo + "Nexa Player" on left, Search + 3-dot Overflow on right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_logo),
                            contentDescription = "Nexa Player Logo",
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Nexa Player",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = viewModel::openSearch,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("toolbar_search_button")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search", tint = colors.primaryText)
                        }
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("toolbar_overflow_button")
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = colors.primaryText)
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                                containerColor = colors.elevatedSurface
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Scan Library Now", color = colors.primaryText) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.scanLibraryNow()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Add Folder (SAF)", color = colors.primaryText) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onLaunchSafFolderPicker()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Select Videos", color = colors.primaryText) },
                                    onClick = {
                                        showOverflowMenu = false
                                        val first = (openFolderVideos.firstOrNull() ?: uiState.allVideos.firstOrNull())
                                        if (first != null) viewModel.toggleVideoSelection(first)
                                        else viewModel.showToast("No videos to select")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Clear New Indicators", color = colors.primaryText) },
                                    onClick = {
                                        showOverflowMenu = false
                                        prefs.clearNewMediaIndicators()
                                        viewModel.showToast("Cleared new badges")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Settings", color = colors.primaryText) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.openSettings()
                                    }
                                )
                            }
                        }
                    }

                    // Horizontal Scrollable Category Bar on Local Tab
                    if (uiState.bottomTab == BottomTab.LOCAL) {
                        val visibleCategories = settings.categoryOrder.filter { it.visible }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleCategories.forEach { cp ->
                                val selected = uiState.selectedCategory == cp.category
                                CategoryChip(
                                    label = cp.category.label,
                                    selected = selected,
                                    style = ui.categoryIndicatorStyle,
                                    testTag = "category_chip_${cp.category.id}",
                                    onClick = { viewModel.selectCategory(cp.category) }
                                )
                            }
                        }
                    }
                }

                if (uiState.isScanning) {
                    LinearProgressIndicator(
                        color = colors.primaryAccent,
                        trackColor = colors.cardBackground,
                        modifier = Modifier.fillMaxWidth().height(2.dp)
                    )
                }
                if (uiState.vaultBusyMessage != null) {
                    LinearProgressIndicator(
                        color = colors.successPlaying,
                        trackColor = colors.cardBackground,
                        modifier = Modifier.fillMaxWidth().height(3.dp)
                    )
                }
            }
        },
        floatingActionButton = {
            if (!selectionMode &&
                uiState.bottomTab == BottomTab.LOCAL &&
                uiState.openFolderId == null &&
                uiState.selectedCategory == null &&
                settings.showHomeResumeButton &&
                homeResumeVideo != null
            ) {
                val pos = prefs.getPosition(homeResumeVideo.stableKey)
                ExtendedFloatingActionButton(
                    onClick = {
                        val idx = allVideosSorted.indexOfFirst { it.stableKey == homeResumeVideo.stableKey }.coerceAtLeast(0)
                        val queue = if (allVideosSorted.isNotEmpty()) allVideosSorted else listOf(homeResumeVideo)
                        onPlayQueue(queue, idx, false, null)
                    },
                    containerColor = colors.primaryAccent,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("home_resume_fab")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pos > 1000L) "Resume ${NexaPlayerController.formatMs(pos)}" else "Resume",
                        maxLines = 1
                    )
                }
            }
        },
        bottomBar = {
            if (selectionMode) {
                // Batch Multi-Select Action Bar
                Surface(
                    color = colors.secondaryBackground,
                    border = BorderStroke(1.dp, colors.borderDivider),
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(onClick = {
                            selectedVideosList.forEach { prefs.setFavorite(it.stableKey, true) }
                            viewModel.clearSelection()
                            viewModel.showToast("Added to Favorites")
                        }) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = colors.warning, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Favorite", color = colors.primaryText)
                        }
                        TextButton(onClick = { playlistPickerTargets = selectedVideosList }) {
                            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Playlist", color = colors.primaryText)
                        }
                        TextButton(onClick = { viewModel.moveVideosToVault(selectedVideosList) }) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.successPlaying, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Vault", color = colors.primaryText)
                        }
                        TextButton(onClick = {
                            onShareVideos(selectedVideosList)
                            viewModel.clearSelection()
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = colors.primaryText, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", color = colors.primaryText)
                        }
                        TextButton(onClick = {
                            if (settings.confirmDestructiveActions) deleteConfirmTargets = selectedVideosList
                            else viewModel.deleteVideos(selectedVideosList)
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = colors.errorDelete, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete", color = colors.errorDelete)
                        }
                    }
                }
            } else {
                // Fixed Bottom Navigation Bar: EXACTLY TWO Destinations (Local and Me)
                NavigationBar(
                    containerColor = colors.secondaryBackground,
                    tonalElevation = 0.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    val alwaysLabel = ui.navLabelMode == NavLabelMode.ALWAYS
                    NavigationBarItem(
                        selected = uiState.bottomTab == BottomTab.LOCAL,
                        onClick = { viewModel.selectBottomTab(BottomTab.LOCAL) },
                        icon = { Icon(Icons.Filled.Folder, contentDescription = "Local") },
                        label = if (alwaysLabel || uiState.bottomTab == BottomTab.LOCAL) {
                            { Text("Local") }
                        } else null,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.selectedNavColor,
                            selectedTextColor = colors.selectedNavColor,
                            indicatorColor = colors.selectedNavColor.copy(alpha = 0.16f),
                            unselectedIconColor = colors.secondaryText,
                            unselectedTextColor = colors.secondaryText
                        ),
                        modifier = Modifier.testTag("bottom_nav_local")
                    )
                    NavigationBarItem(
                        selected = uiState.bottomTab == BottomTab.ME,
                        onClick = { viewModel.selectBottomTab(BottomTab.ME) },
                        icon = { Icon(Icons.Filled.Person, contentDescription = "Me") },
                        label = if (alwaysLabel || uiState.bottomTab == BottomTab.ME) {
                            { Text("Me") }
                        } else null,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.selectedNavColor,
                            selectedTextColor = colors.selectedNavColor,
                            indicatorColor = colors.selectedNavColor.copy(alpha = 0.16f),
                            unselectedIconColor = colors.secondaryText,
                            unselectedTextColor = colors.secondaryText
                        ),
                        modifier = Modifier.testTag("bottom_nav_me")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.bottomTab == BottomTab.ME) {
                MeScreen(
                    vaultVideoCount = viewModel.vaultManager.getVaultVideos().size,
                    hasVaultPin = viewModel.vaultManager.hasPin(),
                    onOpenSettings = viewModel::openSettings,
                    onOpenVault = viewModel::openVault
                )
            } else if (uiState.permissionDenied && uiState.allVideos.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.VideoLibrary,
                    title = "Video Permission Needed",
                    subtitle = "Grant video access so Nexa Player can display your local folders and offline videos, or add a folder via SAF.",
                    actionLabel = "Grant Video Access",
                    onAction = onRequestPermission,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (openFolder != null) {
                FolderDetailView(
                    folder = openFolder,
                    videos = openFolderVideos,
                    resumeVideo = viewModel.getFolderResumeVideo(openFolder),
                    selectedKeys = uiState.selectedVideoKeys,
                    settings = settings,
                    prefs = prefs,
                    onBack = viewModel::closeFolder,
                    onPlayVideos = { list, idx -> onPlayQueue(list, idx, false, openFolder.id) },
                    onToggleGrid = { prefs.setGridView(!settings.isGridView) },
                    onToggleSelect = viewModel::toggleVideoSelection,
                    onOpenVideoMenu = { activeVideoMenu = it }
                )
            } else {
                when (uiState.selectedCategory) {
                    null -> {
                        // Main Local Content Area: Prioritizes Local Folders (or All Videos toggle)
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Local Browser Sub-bar: Folders / All Videos toggle + Sort + Layout Toggle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = colors.cardBackground,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, colors.borderDivider.copy(alpha = 0.5f))
                                ) {
                                    Row(modifier = Modifier.padding(3.dp)) {
                                        val fSel = !uiState.showAllVideosRoot
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (fSel) colors.primaryAccent else Color.Transparent)
                                                .testTag("root_folders_tab")
                                                .clickable { viewModel.setShowAllVideosRoot(false) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "Folders (${sortedFolders.size})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (fSel) Color.White else colors.secondaryText
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (!fSel) colors.primaryAccent else Color.Transparent)
                                                .testTag("root_videos_tab")
                                                .clickable { viewModel.setShowAllVideosRoot(true) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "All Videos (${allVideosSorted.size})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (!fSel) Color.White else colors.secondaryText
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { showRootSortSheet = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("root_sort_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort", tint = colors.primaryText)
                                }
                                IconButton(
                                    onClick = { prefs.setGridView(!settings.isGridView) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("root_layout_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (settings.isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                                        contentDescription = "Toggle grid or list view",
                                        tint = colors.primaryText
                                    )
                                }
                            }

                            if (!uiState.showAllVideosRoot) {
                                if (sortedFolders.isEmpty()) {
                                    EmptyStateView(
                                        icon = Icons.Filled.Folder,
                                        title = "No Video Folders Found",
                                        subtitle = "Add videos to your device or pick an external folder via SAF.",
                                        actionLabel = "Scan Now",
                                        onAction = viewModel::scanLibraryNow,
                                        modifier = Modifier.weight(1f)
                                    )
                                } else if (settings.isGridView) {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(ui.gridColumns),
                                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 84.dp),
                                        verticalArrangement = Arrangement.spacedBy(ui.gridSpacingDp.dp),
                                        horizontalArrangement = Arrangement.spacedBy(ui.gridSpacingDp.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        itemsIndexed(sortedFolders, key = { _, f -> f.id }) { _, folder ->
                                            FolderGridCard(
                                                folder = folder,
                                                newCount = viewModel.newCountForFolder(folder),
                                                onClick = { viewModel.openFolder(folder.id) },
                                                onMoreClick = { activeFolderMenu = folder }
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 84.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        itemsIndexed(sortedFolders, key = { _, f -> f.id }) { _, folder ->
                                            FolderListRow(
                                                folder = folder,
                                                newCount = viewModel.newCountForFolder(folder),
                                                onClick = { viewModel.openFolder(folder.id) },
                                                onMoreClick = { activeFolderMenu = folder }
                                            )
                                        }
                                    }
                                }
                            } else {
                                VideoCollectionContent(
                                    videos = allVideosSorted,
                                    selectedKeys = uiState.selectedVideoKeys,
                                    settings = settings,
                                    prefs = prefs,
                                    emptyIcon = Icons.Filled.VideoLibrary,
                                    emptyTitle = "No Local Videos",
                                    emptySubtitle = "No video files detected on this device.",
                                    onPlay = { list, idx -> onPlayQueue(list, idx, false, null) },
                                    onToggleSelect = viewModel::toggleVideoSelection,
                                    onMore = { activeVideoMenu = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    HomeCategory.RECENTLY_PLAYED -> {
                        val recent = remember(uiState.allVideos, libraryVersion) { viewModel.getRecentlyPlayedVideos() }
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (recent.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${recent.size} recently played", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                                    TextButton(onClick = { showClearHistoryDialog = true }) {
                                        Text("Clear History", color = colors.errorDelete)
                                    }
                                }
                            }
                            VideoCollectionContent(
                                videos = recent,
                                selectedKeys = uiState.selectedVideoKeys,
                                settings = settings,
                                prefs = prefs,
                                emptyIcon = Icons.Filled.History,
                                emptyTitle = "No Recently Played Videos",
                                emptySubtitle = "Videos you watch will appear here in chronological order.",
                                onPlay = { list, idx -> onPlayQueue(list, idx, false, null) },
                                onToggleSelect = viewModel::toggleVideoSelection,
                                onMore = { activeVideoMenu = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HomeCategory.FAVORITES -> {
                        val favs = remember(uiState.allVideos, settings.defaultVideoSort, libraryVersion) { viewModel.getFavoriteVideos() }
                        VideoCollectionContent(
                            videos = favs,
                            selectedKeys = uiState.selectedVideoKeys,
                            settings = settings,
                            prefs = prefs,
                            emptyIcon = Icons.Filled.Star,
                            emptyTitle = "No Favorite Videos",
                            emptySubtitle = "Star any video from its menu or the player to keep it handy here.",
                            onPlay = { list, idx -> onPlayQueue(list, idx, false, null) },
                            onToggleSelect = viewModel::toggleVideoSelection,
                            onMore = { activeVideoMenu = it },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    HomeCategory.RECENTLY_ADDED -> {
                        val added = remember(uiState.allVideos, libraryVersion) { viewModel.getRecentlyAddedVideos() }
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (added.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${added.size} new video(s)", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                                    TextButton(onClick = { prefs.clearNewMediaIndicators() }) {
                                        Text("Mark All Seen", color = colors.primaryAccent)
                                    }
                                }
                            }
                            VideoCollectionContent(
                                videos = added,
                                selectedKeys = uiState.selectedVideoKeys,
                                settings = settings,
                                prefs = prefs,
                                emptyIcon = Icons.Filled.FiberNew,
                                emptyTitle = "No Newly Added Videos",
                                emptySubtitle = "New videos added to your device will show up here.",
                                onPlay = { list, idx -> onPlayQueue(list, idx, false, null) },
                                onToggleSelect = viewModel::toggleVideoSelection,
                                onMore = { activeVideoMenu = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HomeCategory.UNPLAYED -> {
                        val unplayed = remember(uiState.allVideos, settings.defaultVideoSort, libraryVersion) { viewModel.getUnplayedVideos() }
                        VideoCollectionContent(
                            videos = unplayed,
                            selectedKeys = uiState.selectedVideoKeys,
                            settings = settings,
                            prefs = prefs,
                            emptyIcon = Icons.Filled.CheckCircle,
                            emptyTitle = "All Caught Up",
                            emptySubtitle = "You have started or watched all videos in your library.",
                            onPlay = { list, idx -> onPlayQueue(list, idx, false, null) },
                            onToggleSelect = viewModel::toggleVideoSelection,
                            onMore = { activeVideoMenu = it },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    HomeCategory.PLAYLISTS -> {
                        val playlists = remember(libraryVersion) { prefs.getPlaylists() }
                        val activePl = uiState.activePlaylistId?.let { id -> playlists.firstOrNull { it.id == id } }
                        if (activePl != null) {
                            val plVideos = remember(activePl, uiState.allVideos) { viewModel.resolvePlaylistVideos(activePl) }
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = viewModel::closePlaylist, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to playlists", tint = colors.primaryText)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(activePl.name, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                                        Text("${plVideos.size} video(s)", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                    }
                                    if (plVideos.isNotEmpty()) {
                                        Button(
                                            onClick = { onPlayQueue(plVideos, 0, false, null) },
                                            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent)
                                        ) {
                                            Text("Play All", color = Color.White)
                                        }
                                    }
                                }
                                if (plVideos.isEmpty()) {
                                    EmptyStateView(
                                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                                        title = "Playlist is Empty",
                                        subtitle = "Add videos to \"${activePl.name}\" from any video's menu.",
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        itemsIndexed(plVideos, key = { idx, v -> "${idx}_${v.stableKey}" }) { idx, v ->
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Column {
                                                    IconButton(
                                                        enabled = idx > 0,
                                                        onClick = { prefs.reorderPlaylist(activePl.id, idx, idx - 1) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) colors.primaryText else colors.disabledText, modifier = Modifier.size(16.dp))
                                                    }
                                                    IconButton(
                                                        enabled = idx < plVideos.lastIndex,
                                                        onClick = { prefs.reorderPlaylist(activePl.id, idx, idx + 1) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = if (idx < plVideos.lastIndex) colors.primaryText else colors.disabledText, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                                Box(modifier = Modifier.weight(1f)) {
                                                    VideoListRow(
                                                        video = v,
                                                        savedPosMs = prefs.getPosition(v.stableKey),
                                                        isFavorite = prefs.isFavorite(v.stableKey),
                                                        isCompleted = prefs.isCompleted(v.stableKey),
                                                        isSelected = false,
                                                        selectionMode = false,
                                                        showExtension = settings.showFileExtensions,
                                                        showBadges = settings.showVideoBadges,
                                                        onClick = { onPlayQueue(plVideos, idx, false, null) },
                                                        onLongClick = { activeVideoMenu = v },
                                                        onMoreClick = { activeVideoMenu = v }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${playlists.size} Playlist(s)", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                    Button(
                                        onClick = { showCreatePlaylistDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
                                        shape = RoundedCornerShape(ui.buttonCornerDp.dp),
                                        modifier = Modifier.testTag("create_playlist_button")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("New Playlist", color = Color.White)
                                    }
                                }
                                if (playlists.isEmpty()) {
                                    EmptyStateView(
                                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                                        title = "No Playlists Yet",
                                        subtitle = "Create a playlist to group your favorite videos together.",
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        items(playlists, key = { it.id }) { pl ->
                                            Surface(
                                                color = colors.cardBackground,
                                                shape = RoundedCornerShape(ui.cardCornerDp.dp),
                                                border = BorderStroke(1.dp, colors.borderDivider.copy(alpha = 0.5f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { viewModel.openPlaylist(pl.id) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(28.dp))
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                                        Text("${pl.videoPaths.size} video(s)", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                                    }
                                                    IconButton(onClick = { renamePlaylistTarget = pl }, modifier = Modifier.size(40.dp)) {
                                                        Icon(Icons.Filled.DriveFileRenameOutline, contentDescription = "Rename playlist", tint = colors.secondaryText)
                                                    }
                                                    IconButton(onClick = { deletePlaylistTarget = pl }, modifier = Modifier.size(40.dp)) {
                                                        Icon(Icons.Filled.Delete, contentDescription = "Delete playlist", tint = colors.errorDelete)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeCategory.PRIVATE_VAULT -> {}
                }
            }
        }
    }

    // ---------- Sheets & Dialogs ----------
    if (showRootSortSheet) {
        val isFolder = !uiState.showAllVideosRoot && uiState.selectedCategory == null
        SortOptionsSheet(
            title = if (isFolder) "Sort Folders" else "Sort Videos",
            isFolderSort = isFolder,
            currentSpec = if (isFolder) settings.folderSort else settings.defaultVideoSort,
            onApplyFolderSort = { f, asc -> prefs.setFolderSort(f, asc) },
            onApplyVideoSort = { f, asc -> prefs.setDefaultVideoSort(f, asc) },
            onDismiss = { showRootSortSheet = false }
        )
    }

    activeVideoMenu?.let { v ->
        val plId = uiState.activePlaylistId
        VideoActionsSheet(
            video = v,
            prefs = prefs,
            isRecentTab = uiState.selectedCategory == HomeCategory.RECENTLY_PLAYED,
            isInPlaylist = plId != null,
            onDismiss = { activeVideoMenu = null },
            onPlay = {
                val pool = openFolderVideos.ifEmpty { uiState.allVideos }
                val idx = pool.indexOfFirst { it.stableKey == v.stableKey }.coerceAtLeast(0)
                onPlayQueue(pool, idx, false, openFolder?.id)
            },
            onPlayBackground = {
                val pool = openFolderVideos.ifEmpty { uiState.allVideos }
                val idx = pool.indexOfFirst { it.stableKey == v.stableKey }.coerceAtLeast(0)
                onPlayQueue(pool, idx, true, openFolder?.id)
            },
            onToggleFavorite = {
                val nowFav = prefs.toggleFavorite(v.stableKey)
                viewModel.showToast(if (nowFav) "Added to Favorites" else "Removed from Favorites")
            },
            onAddToPlaylist = { playlistPickerTargets = listOf(v) },
            onToggleCompleted = {
                val next = !prefs.isCompleted(v.stableKey)
                prefs.markCompleted(v.stableKey, next)
                viewModel.showToast(if (next) "Marked as watched" else "Marked as unplayed")
            },
            onClearPosition = {
                prefs.savePosition(v.stableKey, 0L)
                viewModel.showToast("Saved position cleared")
            },
            onMoveToVault = { viewModel.moveVideosToVault(listOf(v)) },
            onShare = { onShareVideos(listOf(v)) },
            onRename = { renameTarget = v },
            onShowDetails = { videoPropertiesTarget = v },
            onDelete = {
                if (settings.confirmDestructiveActions) deleteConfirmTargets = listOf(v)
                else viewModel.deleteVideos(listOf(v))
            },
            onRemoveFromHistory = { prefs.removeHistoryItem(v.stableKey) },
            onRemoveFromPlaylist = if (plId != null) { { prefs.removeFromPlaylist(plId, v.stableKey) } } else null
        )
    }

    activeFolderMenu?.let { f ->
        FolderActionsSheet(
            folder = f,
            hasLastPlayed = viewModel.getFolderResumeVideo(f) != null,
            onDismiss = { activeFolderMenu = null },
            onPlayAll = {
                val sorted = viewModel.sortVideosForFolder(f.videos, f.id)
                onPlayQueue(sorted, 0, false, f.id)
            },
            onResumeFolder = {
                val sorted = viewModel.sortVideosForFolder(f.videos, f.id)
                val res = viewModel.getFolderResumeVideo(f)
                val idx = if (res != null) sorted.indexOfFirst { it.stableKey == res.stableKey }.coerceAtLeast(0) else 0
                onPlayQueue(sorted, idx, false, f.id)
            },
            onHideFolder = { viewModel.hideFolder(f) },
            onShowProperties = { folderPropertiesTarget = f }
        )
    }

    videoPropertiesTarget?.let { VideoPropertiesDialog(it) { videoPropertiesTarget = null } }
    folderPropertiesTarget?.let { FolderPropertiesDialog(it) { folderPropertiesTarget = null } }

    renameTarget?.let { v ->
        TextInputDialog(
            title = "Rename Video",
            label = "New filename",
            initialValue = v.title,
            confirmLabel = "Rename",
            onConfirm = { newName -> viewModel.renameVideo(v, newName) },
            onDismiss = { renameTarget = null }
        )
    }

    deleteConfirmTargets?.let { targets ->
        ConfirmationDialog(
            title = "Delete Video(s)?",
            message = "Permanently delete ${targets.size} selected video(s) from storage?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = { viewModel.deleteVideos(targets) },
            onDismiss = { deleteConfirmTargets = null }
        )
    }

    playlistPickerTargets?.let { targets ->
        PlaylistPickerDialog(
            playlists = prefs.getPlaylists(),
            onSelectPlaylist = { pl ->
                prefs.addToPlaylist(pl.id, targets.map { it.stableKey })
                viewModel.clearSelection()
                viewModel.showToast("Added to \"${pl.name}\"")
            },
            onCreatePlaylist = { name ->
                prefs.createPlaylist(name, targets.map { it.stableKey })
                viewModel.clearSelection()
                viewModel.showToast("Created playlist \"$name\"")
            },
            onDismiss = { playlistPickerTargets = null }
        )
    }

    if (showCreatePlaylistDialog) {
        TextInputDialog(
            title = "New Playlist",
            label = "Playlist name",
            initialValue = "",
            confirmLabel = "Create",
            onConfirm = { name -> prefs.createPlaylist(name) },
            onDismiss = { showCreatePlaylistDialog = false }
        )
    }

    renamePlaylistTarget?.let { pl ->
        TextInputDialog(
            title = "Rename Playlist",
            label = "Playlist name",
            initialValue = pl.name,
            confirmLabel = "Save",
            onConfirm = { name -> prefs.renamePlaylist(pl.id, name) },
            onDismiss = { renamePlaylistTarget = null }
        )
    }

    deletePlaylistTarget?.let { pl ->
        ConfirmationDialog(
            title = "Delete Playlist?",
            message = "Delete playlist \"${pl.name}\"? Videos on your device will not be deleted.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = { prefs.deletePlaylist(pl.id) },
            onDismiss = { deletePlaylistTarget = null }
        )
    }

    if (showClearHistoryDialog) {
        ConfirmationDialog(
            title = "Clear Playback History?",
            message = "Remove all entries from Recently Played?",
            confirmLabel = "Clear",
            isDestructive = true,
            onConfirm = { prefs.clearHistory() },
            onDismiss = { showClearHistoryDialog = false }
        )
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    style: CategoryIndicatorStyle,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    val shape = RoundedCornerShape(20.dp)
    val bgColor = when {
        selected && style == CategoryIndicatorStyle.FILLED_PILL -> colors.primaryAccent
        selected && style == CategoryIndicatorStyle.OUTLINED -> colors.primaryAccent.copy(alpha = 0.14f)
        selected && style == CategoryIndicatorStyle.UNDERLINE -> colors.cardBackground
        else -> colors.cardBackground
    }
    val border = when {
        selected && style == CategoryIndicatorStyle.OUTLINED -> BorderStroke(1.5.dp, colors.primaryAccent)
        selected && style == CategoryIndicatorStyle.FILLED_PILL -> null
        else -> BorderStroke(1.dp, colors.borderDivider.copy(alpha = 0.65f))
    }
    val textColor = when {
        selected && style == CategoryIndicatorStyle.FILLED_PILL -> Color.White
        selected -> colors.primaryAccent
        else -> colors.secondaryText
    }

    Surface(
        color = bgColor,
        shape = shape,
        border = border,
        modifier = Modifier
            .testTag(testTag)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
            if (selected && style == CategoryIndicatorStyle.UNDERLINE) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.primaryAccent)
                )
            }
        }
    }
}

@Composable
private fun VideoCollectionContent(
    videos: List<VideoItem>,
    selectedKeys: Set<String>,
    settings: SettingsSnapshot,
    prefs: com.nexaplay.video.data.prefs.PrefsRepository,
    emptyIcon: androidx.compose.ui.graphics.vector.ImageVector,
    emptyTitle: String,
    emptySubtitle: String,
    onPlay: (List<VideoItem>, Int) -> Unit,
    onToggleSelect: (VideoItem) -> Unit,
    onMore: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = NexaThemeTokens.uiConfig
    val selectionMode = selectedKeys.isNotEmpty()
    if (videos.isEmpty()) {
        EmptyStateView(
            icon = emptyIcon,
            title = emptyTitle,
            subtitle = emptySubtitle,
            modifier = modifier
        )
    } else if (settings.isGridView) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(ui.gridColumns),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(ui.gridSpacingDp.dp),
            horizontalArrangement = Arrangement.spacedBy(ui.gridSpacingDp.dp),
            modifier = modifier
        ) {
            itemsIndexed(videos, key = { _, v -> v.stableKey }) { idx, v ->
                VideoGridCard(
                    video = v,
                    savedPosMs = prefs.getPosition(v.stableKey),
                    isFavorite = prefs.isFavorite(v.stableKey),
                    isCompleted = prefs.isCompleted(v.stableKey),
                    isSelected = v.stableKey in selectedKeys,
                    selectionMode = selectionMode,
                    showExtension = settings.showFileExtensions,
                    showBadges = settings.showVideoBadges,
                    onClick = { if (selectionMode) onToggleSelect(v) else onPlay(videos, idx) },
                    onLongClick = { onToggleSelect(v) },
                    onMoreClick = { onMore(v) }
                )
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier
        ) {
            itemsIndexed(videos, key = { _, v -> v.stableKey }) { idx, v ->
                VideoListRow(
                    video = v,
                    savedPosMs = prefs.getPosition(v.stableKey),
                    isFavorite = prefs.isFavorite(v.stableKey),
                    isCompleted = prefs.isCompleted(v.stableKey),
                    isSelected = v.stableKey in selectedKeys,
                    selectionMode = selectionMode,
                    showExtension = settings.showFileExtensions,
                    showBadges = settings.showVideoBadges,
                    onClick = { if (selectionMode) onToggleSelect(v) else onPlay(videos, idx) },
                    onLongClick = { onToggleSelect(v) },
                    onMoreClick = { onMore(v) }
                )
            }
        }
    }
}
