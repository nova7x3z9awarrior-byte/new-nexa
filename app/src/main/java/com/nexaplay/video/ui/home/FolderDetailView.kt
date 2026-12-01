package com.nexaplay.video.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexaplay.video.data.model.FolderItem
import com.nexaplay.video.data.model.VideoItem
import com.nexaplay.video.data.prefs.PrefsRepository
import com.nexaplay.video.data.prefs.SettingsSnapshot
import com.nexaplay.video.playback.NexaPlayerController
import com.nexaplay.video.ui.components.EmptyStateView
import com.nexaplay.video.ui.components.SortOptionsSheet
import com.nexaplay.video.ui.components.VideoGridCard
import com.nexaplay.video.ui.components.VideoListRow
import com.nexaplay.video.ui.components.formatBytesShort
import com.nexaplay.video.ui.theme.NexaThemeTokens

@Composable
fun FolderDetailView(
    folder: FolderItem,
    videos: List<VideoItem>,
    resumeVideo: VideoItem?,
    selectedKeys: Set<String>,
    settings: SettingsSnapshot,
    prefs: PrefsRepository,
    onBack: () -> Unit,
    onPlayVideos: (List<VideoItem>, Int) -> Unit,
    onToggleGrid: () -> Unit,
    onToggleSelect: (VideoItem) -> Unit,
    onOpenVideoMenu: (VideoItem) -> Unit
) {
    val colors = NexaThemeTokens.colors
    val ui = NexaThemeTokens.uiConfig
    var showSortSheet by remember { mutableStateOf(false) }
    val selectionMode = selectedKeys.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.mainBackground)
    ) {
        // Folder Sub-Header
        Surface(
            color = colors.secondaryBackground,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("folder_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to folders",
                        tint = colors.primaryText
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${videos.size} video(s)  •  ${formatBytesShort(folder.totalSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = { showSortSheet = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("folder_video_sort_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = "Sort videos in ${folder.name}",
                        tint = colors.primaryText
                    )
                }
                IconButton(
                    onClick = onToggleGrid,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("folder_layout_toggle")
                ) {
                    Icon(
                        imageVector = if (settings.isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                        contentDescription = "Toggle grid or list view",
                        tint = colors.primaryText
                    )
                }
            }
        }

        // Folder-Specific Resume Bar + Play All
        if (videos.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (settings.showFolderResumeBar && resumeVideo != null) {
                    val resumePos = prefs.getPosition(resumeVideo.stableKey)
                    Surface(
                        color = colors.primaryAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(ui.buttonCornerDp.dp),
                        border = BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(ui.buttonCornerDp.dp))
                            .testTag("folder_resume_button")
                            .clickable {
                                val idx = videos.indexOfFirst { it.stableKey == resumeVideo.stableKey }.coerceAtLeast(0)
                                onPlayVideos(videos, idx)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = colors.primaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Resume in folder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primaryAccent
                                )
                                Text(
                                    text = buildString {
                                        append(resumeVideo.displayTitle(settings.showFileExtensions))
                                        if (resumePos > 1000L) append(" • ${NexaPlayerController.formatMs(resumePos)}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = { onPlayVideos(videos, 0) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
                    shape = RoundedCornerShape(ui.buttonCornerDp.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("folder_play_all_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Play All", color = Color.White)
                }
            }
        }

        if (videos.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.VideoLibrary,
                title = "No Videos Found",
                subtitle = "This folder currently has no playable videos.",
                modifier = Modifier.weight(1f)
            )
        } else if (settings.isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(ui.gridColumns),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(ui.gridSpacingDp.dp),
                horizontalArrangement = Arrangement.spacedBy(ui.gridSpacingDp.dp),
                modifier = Modifier.weight(1f)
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
                        onClick = {
                            if (selectionMode) onToggleSelect(v) else onPlayVideos(videos, idx)
                        },
                        onLongClick = { onToggleSelect(v) },
                        onMoreClick = { onOpenVideoMenu(v) }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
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
                        onClick = {
                            if (selectionMode) onToggleSelect(v) else onPlayVideos(videos, idx)
                        },
                        onLongClick = { onToggleSelect(v) },
                        onMoreClick = { onOpenVideoMenu(v) }
                    )
                }
            }
        }
    }

    if (showSortSheet) {
        SortOptionsSheet(
            title = "Sort Videos in ${folder.name}",
            isFolderSort = false,
            currentSpec = prefs.getVideoSortForFolder(folder.id),
            onApplyVideoSort = { field, asc ->
                prefs.setVideoSortForFolder(folder.id, field, asc)
            },
            onDismiss = { showSortSheet = false }
        )
    }
}
