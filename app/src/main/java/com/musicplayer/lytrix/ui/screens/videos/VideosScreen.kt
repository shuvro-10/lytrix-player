@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.musicplayer.lytrix.ui.screens.videos

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.musicplayer.lytrix.db.AppDatabase
import com.musicplayer.lytrix.db.VideoHistoryEntity
import com.musicplayer.lytrix.feature.video.VideoLayoutMode
import com.musicplayer.lytrix.feature.video.VideoPreferences
import com.musicplayer.lytrix.feature.video.VideoSortField
import com.musicplayer.lytrix.feature.video.VideoViewMode
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.model.Video
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.PremiumFastScroller
import com.musicplayer.lytrix.ui.VideosViewModel
import com.musicplayer.lytrix.ui.theme.LocalAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

/**
 * Redesigned Next Player-inspired Material 3 Videos library screen.
 * Supports Folders / All Videos views, List / Grid layouts, numeric sorting,
 * resume progress bars, multi-select actions, and clean video info/actions sheets.
 */
@Composable
fun VideosScreen(
    videosViewModel: VideosViewModel = viewModel(),
    playerViewModel: PlayerViewModel,
    searchQuery: String = "",
    sortOption: PlayerViewModel.SortOption = PlayerViewModel.SortOption.NEWEST,
    onNavigateToSettings: () -> Unit,
    onPlayVideo: (Video) -> Unit = {},
    currentTheme: String = "Solid Default",
    themeFont: FontFamily = FontFamily.Default,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accentColor = LocalAccentColor.current

    val allVideos by videosViewModel.videosList.collectAsState()
    val isLoading by videosViewModel.isLoading.collectAsState()
    val hasLoadedOnce by videosViewModel.hasLoadedOnce.collectAsState()
    val hiddenIds by playerViewModel.hiddenSongIds.collectAsState()
    val videoCfg by VideoPreferences.observe(context).collectAsState()

    var activeFolderPath by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedVideoIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val isSelectionMode = selectedVideoIds.isNotEmpty()

    var actionSheetVideo by remember { mutableStateOf<Video?>(null) }
    var detailsDialogVideo by remember { mutableStateOf<Video?>(null) }
    var showSortSheet by remember { mutableStateOf(false) }
    var renameDialogVideo by remember { mutableStateOf<Video?>(null) }
    var renameText by remember { mutableStateOf("") }
    var pendingRenameVideo by remember { mutableStateOf<Video?>(null) }
    var pendingRenameName by remember { mutableStateOf("") }
    var pendingTrashVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var showTrashConfirm by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    val db = remember { AppDatabase.getDatabase(context) }
    val appPrefs = remember { context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE) }
    var showVideoHistoryPref by remember { mutableStateOf(appPrefs.getBoolean("show_video_history", true)) }
    var videoHistory by remember { mutableStateOf<List<VideoHistoryEntity>>(emptyList()) }

    val renameLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val video = pendingRenameVideo
        val targetName = pendingRenameName
        pendingRenameVideo = null
        pendingRenameName = ""
        if (result.resultCode == Activity.RESULT_OK && video != null && targetName.isNotBlank()) {
            scope.launch {
                when (val outcome = videosViewModel.renameVideoDetailed(context, video, targetName)) {
                    is com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Success -> {
                        Toast.makeText(context, "Renamed to ${outcome.newTitle}", Toast.LENGTH_SHORT).show()
                    }
                    is com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed -> {
                        Toast.makeText(context, outcome.reason, Toast.LENGTH_SHORT).show()
                    }
                    is com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.NeedsWritePermission -> {
                        Toast.makeText(context, "Permission denied to rename video", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val trashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val targets = pendingTrashVideos
        pendingTrashVideos = emptyList()
        if (result.resultCode == Activity.RESULT_OK && targets.isNotEmpty()) {
            videosViewModel.onVideosTrashedBySystem(context, targets)
            playerViewModel.onSongsTrashedBySystem(targets.map { -it.id }.toSet(), showToast = false)
            Toast.makeText(
                context,
                if (targets.size == 1) "Moved to Trash" else "Moved ${targets.size} videos to Trash",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    // Load MediaStore videos cleanly once (and re-query on hiddenIds or Trash restore!)
    val trashRestoreVersion by com.musicplayer.lytrix.utils.TrashManager.restoreVersion.collectAsState()
    LaunchedEffect(hiddenIds, trashRestoreVersion) {
        videosViewModel.loadVideos(context, hiddenIds, forceRefresh = trashRestoreVersion > 0L)
        withContext(Dispatchers.IO) {
            val showPref = appPrefs.getBoolean("show_video_history", true)
            val history = if (showPref) db.videoHistoryDao().getRecentVideos() else emptyList()
            withContext(Dispatchers.Main) {
                showVideoHistoryPref = showPref
                videoHistory = history
            }
        }
    }

    BackHandler(enabled = isSelectionMode || activeFolderPath != null) {
        when {
            isSelectionMode -> selectedVideoIds = emptySet()
            activeFolderPath != null -> activeFolderPath = null
        }
    }

    val filteredSortedAll = remember(allVideos, searchQuery, videoCfg.sortField, videoCfg.sortAscending) {
        VideosViewModel.filterAndSort(allVideos, searchQuery, videoCfg.sortField, videoCfg.sortAscending)
    }

    val folders = remember(filteredSortedAll, videoCfg.sortField, videoCfg.sortAscending) {
        VideosViewModel.groupIntoFolders(filteredSortedAll, videoCfg.sortField, videoCfg.sortAscending)
    }

    val activeFolder = remember(folders, activeFolderPath) {
        activeFolderPath?.let { path -> folders.firstOrNull { it.folderPath == path } }
    }

    // If active folder became empty after delete/search filter, fall back to folder root cleanly
    LaunchedEffect(activeFolderPath, activeFolder, hasLoadedOnce) {
        if (activeFolderPath != null && activeFolder == null && hasLoadedOnce && searchQuery.isBlank()) {
            activeFolderPath = null
        }
    }

    val visibleVideos = remember(activeFolder, filteredSortedAll, videoCfg.viewMode, searchQuery) {
        when {
            activeFolder != null -> activeFolder.videos
            videoCfg.viewMode == VideoViewMode.ALL_VIDEOS || searchQuery.isNotBlank() -> filteredSortedAll
            else -> emptyList()
        }
    }

    val showFoldersGrid = activeFolder == null &&
        videoCfg.viewMode == VideoViewMode.FOLDERS &&
        searchQuery.isBlank()

    val validVideoMap = remember(allVideos) { allVideos.associateBy { it.uriString } }
    val recentEntries = remember(videoHistory, validVideoMap, searchQuery) {
        if (searchQuery.isNotBlank()) emptyList()
        else videoHistory.filter { validVideoMap.containsKey(it.uriString) }.take(12)
    }

    val handlePlayVideo: (Video) -> Unit = { video ->
        if (showVideoHistoryPref) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    db.videoHistoryDao().insertVideoHistory(
                        VideoHistoryEntity(
                            uriString = video.uriString,
                            title = video.title,
                            duration = video.durationMs,
                            timestamp = System.currentTimeMillis(),
                        ),
                    )
                    val refreshed = db.videoHistoryDao().getRecentVideos()
                    withContext(Dispatchers.Main) { videoHistory = refreshed }
                }
            }
        }
        onPlayVideo(video)
        scope.launch {
            delay(400)
            appPrefs.edit().putBoolean("is_video_playing", true).apply()
        }
    }

    val handlePlayAsAudio: (Video) -> Unit = { video ->
        val sg = Song(
            id = -video.id,
            title = video.title,
            artist = video.folderName.ifBlank { "Local Video" },
            album = "Video",
            duration = video.durationMs.takeIf { it > 0L } ?: -1L,
            uriString = video.uriString,
            albumArtUriString = null,
            filePath = video.path,
            isVideo = true,
        )
        playerViewModel.playSong(sg)
        Toast.makeText(context, "Playing as audio", Toast.LENGTH_SHORT).show()
    }

    val toggleSelection: (Long) -> Unit = { id ->
        selectedVideoIds = if (id in selectedVideoIds) selectedVideoIds - id else selectedVideoIds + id
    }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val bottomPadding = PaddingValues(top = 0.dp, bottom = 156.dp)

    val toolbarContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            AnimatedVisibility(visible = isSelectionMode, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { selectedVideoIds = emptySet() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
                        }
                        Text(
                            text = "${selectedVideoIds.size} selected",
                            fontFamily = themeFont,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                val allVisibleIds = visibleVideos.map { it.id }.toSet()
                                selectedVideoIds = if (selectedVideoIds.size == allVisibleIds.size) emptySet() else allVisibleIds
                            },
                        ) {
                            Icon(Icons.Rounded.SelectAll, contentDescription = "Select all")
                        }
                        IconButton(
                            onClick = {
                                val items = allVideos.filter { it.id in selectedVideoIds }
                                selectedVideoIds = emptySet()
                                videosViewModel.hideVideos(context, items)
                                playerViewModel.hideSongs(items.map { -it.id }.toSet(), showToast = true)
                            },
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide")
                        }
                        IconButton(
                            onClick = {
                                val items = allVideos.filter { it.id in selectedVideoIds }
                                shareVideos(context, items)
                            },
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share")
                        }
                        IconButton(onClick = { showTrashConfirm = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Move to trash",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            if (!isSelectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, top = 0.dp, bottom = 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (activeFolder != null) {
                        IconButton(
                            onClick = { activeFolderPath = null },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to folders",
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeFolder.folderName,
                                fontFamily = themeFont,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (activeFolder.videoCount == 1) "1 video" else "${activeFolder.videoCount} videos",
                                fontFamily = themeFont,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = videoCfg.viewMode == VideoViewMode.FOLDERS,
                                onClick = { VideoPreferences.setViewMode(context, VideoViewMode.FOLDERS) },
                                label = { Text("Folders", fontFamily = themeFont, fontWeight = FontWeight.Medium) },
                                shape = RoundedCornerShape(12.dp),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = accentColor.copy(alpha = 0.2f),
                                    selectedLabelColor = accentColor,
                                ),
                            )
                            FilterChip(
                                selected = videoCfg.viewMode == VideoViewMode.ALL_VIDEOS,
                                onClick = { VideoPreferences.setViewMode(context, VideoViewMode.ALL_VIDEOS) },
                                label = {
                                    Text(
                                        text = if (allVideos.isNotEmpty()) "Videos (${allVideos.size})" else "Videos",
                                        fontFamily = themeFont,
                                        fontWeight = FontWeight.Medium,
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = accentColor.copy(alpha = 0.2f),
                                    selectedLabelColor = accentColor,
                                ),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val next = if (videoCfg.layoutMode == VideoLayoutMode.LIST) {
                                VideoLayoutMode.GRID
                            } else {
                                VideoLayoutMode.LIST
                            }
                            VideoPreferences.setLayoutMode(context, next)
                        },
                    ) {
                        Icon(
                            imageVector = if (videoCfg.layoutMode == VideoLayoutMode.LIST) {
                                Icons.Rounded.GridView
                            } else {
                                Icons.AutoMirrored.Rounded.ViewList
                            },
                            contentDescription = "Toggle layout",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { showSortSheet = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort videos",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    val recentStripContent: @Composable () -> Unit = {
        if (activeFolder == null && showVideoHistoryPref && recentEntries.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 0.dp, bottom = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Continue watching",
                        fontFamily = themeFont,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "Clear",
                        fontFamily = themeFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = accentColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showClearHistoryDialog = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(recentEntries, key = { "recent_${it.uriString}" }) { hist ->
                        val video = validVideoMap[hist.uriString] ?: return@items
                        RecentVideoCard(
                            title = video.title,
                            uriString = video.uriString,
                            durationMs = video.durationMs,
                            resumeEntry = videoCfg.resumePositions[video.uriString],
                            accentColor = accentColor,
                            themeFont = themeFont,
                            onClick = { handlePlayVideo(video) },
                        )
                    }
                }
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = isLoading && hasLoadedOnce,
        onRefresh = { videosViewModel.loadVideos(context, hiddenIds, forceRefresh = true) },
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            !hasLoadedOnce && allVideos.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accentColor)
                }
            }
            allVideos.isEmpty() || (searchQuery.isNotBlank() && filteredSortedAll.isEmpty()) -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    toolbarContent()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No matching videos" else "No local videos found",
                            fontFamily = themeFont,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "Try a different title or folder keyword."
                            } else {
                                "Pull down to refresh after adding videos to your device."
                            },
                            fontFamily = themeFont,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            videoCfg.layoutMode == VideoLayoutMode.LIST -> {
                PremiumFastScroller(
                    listState = listState,
                    accentColor = accentColor,
                    currentTheme = currentTheme,
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = bottomPadding,
                    ) {
                        item(key = "videos_toolbar") { toolbarContent() }
                        item(key = "videos_recent") { recentStripContent() }
                        if (showFoldersGrid) {
                            items(folders, key = { "folder_${it.folderPath}" }) { folder ->
                                VideoFolderListRow(
                                    folder = folder,
                                    accentColor = accentColor,
                                    themeFont = themeFont,
                                    onClick = { activeFolderPath = folder.folderPath },
                                )
                            }
                        } else {
                            items(visibleVideos, key = { "video_${it.id}" }) { video ->
                                VideoListItemRow(
                                    video = video,
                                    resumeEntry = videoCfg.resumePositions[video.uriString],
                                    isSelected = video.id in selectedVideoIds,
                                    accentColor = accentColor,
                                    themeFont = themeFont,
                                    showFolderInMeta = activeFolder == null,
                                    onClick = {
                                        if (isSelectionMode) toggleSelection(video.id) else handlePlayVideo(video)
                                    },
                                    onLongClick = { toggleSelection(video.id) },
                                    onMoreClick = { actionSheetVideo = video },
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 0.dp, bottom = 156.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "grid_toolbar", span = { GridItemSpan(maxLineSpan) }) {
                        Box(modifier = Modifier.padding(horizontal = 0.dp)) { toolbarContent() }
                    }
                    item(key = "grid_recent", span = { GridItemSpan(maxLineSpan) }) { recentStripContent() }
                    if (showFoldersGrid) {
                        items(folders, key = { "gfolder_${it.folderPath}" }) { folder ->
                            VideoFolderGridCard(
                                folder = folder,
                                accentColor = accentColor,
                                themeFont = themeFont,
                                onClick = { activeFolderPath = folder.folderPath },
                            )
                        }
                    } else {
                        items(visibleVideos, key = { "gvideo_${it.id}" }) { video ->
                            VideoGridItemCard(
                                video = video,
                                resumeEntry = videoCfg.resumePositions[video.uriString],
                                isSelected = video.id in selectedVideoIds,
                                accentColor = accentColor,
                                themeFont = themeFont,
                                onClick = {
                                    if (isSelectionMode) toggleSelection(video.id) else handlePlayVideo(video)
                                },
                                onLongClick = { toggleSelection(video.id) },
                                onMoreClick = { actionSheetVideo = video },
                            )
                        }
                    }
                }
            }
        }
    }

    // Video 3-dot Action Bottom Sheet
    actionSheetVideo?.let { video ->
        ModalBottomSheet(
            onDismissRequest = { actionSheetVideo = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VideoThumbnailBox(
                        uriString = video.uriString,
                        durationText = video.durationText,
                        qualityBadge = video.resolutionBadge,
                        resumeProgress = videoCfg.resumePositions[video.uriString]?.takeIf { it.isMeaningful }?.progressFraction,
                        accentColor = accentColor,
                        isSelected = false,
                        durationMs = video.durationMs,
                        modifier = Modifier
                            .width(96.dp)
                            .height(54.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = video.title,
                            fontFamily = themeFont,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = listOfNotNull(video.resolutionBadge, video.sizeText, video.extensionBadge).joinToString(" • "),
                            fontFamily = themeFont,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(bottom = 6.dp))
                VideoSheetRow(Icons.Rounded.PlayArrow, "Play", themeFont) {
                    actionSheetVideo = null
                    handlePlayVideo(video)
                }
                VideoSheetRow(Icons.Rounded.Headphones, "Play as audio", themeFont) {
                    actionSheetVideo = null
                    handlePlayAsAudio(video)
                }
                VideoSheetRow(Icons.Rounded.Share, "Share", themeFont) {
                    actionSheetVideo = null
                    shareVideos(context, listOf(video))
                }
                VideoSheetRow(Icons.Rounded.DriveFileRenameOutline, "Rename", themeFont) {
                    actionSheetVideo = null
                    renameText = video.title
                    renameDialogVideo = video
                }
                VideoSheetRow(Icons.Rounded.VisibilityOff, "Hide", themeFont) {
                    actionSheetVideo = null
                    videosViewModel.hideVideos(context, listOf(video))
                    playerViewModel.hideSongs(setOf(-video.id), showToast = true)
                }
                VideoSheetRow(Icons.Rounded.Info, "Details", themeFont) {
                    actionSheetVideo = null
                    detailsDialogVideo = video
                }
                VideoSheetRow(
                    icon = Icons.Rounded.Delete,
                    title = "Move to Trash",
                    themeFont = themeFont,
                    tint = MaterialTheme.colorScheme.error,
                ) {
                    actionSheetVideo = null
                    selectedVideoIds = setOf(video.id)
                    showTrashConfirm = true
                }
            }
        }
    }

    // Sort Options Bottom Sheet
    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
            ) {
                Text(
                    text = "Sort by",
                    fontFamily = themeFont,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                VideoSortField.entries.forEach { field ->
                    val isSelected = videoCfg.sortField == field
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                VideoPreferences.setSort(context, field, videoCfg.sortAscending)
                                showSortSheet = false
                            }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = field.label,
                            fontFamily = themeFont,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = accentColor)
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilterChip(
                        selected = videoCfg.sortAscending,
                        onClick = {
                            VideoPreferences.setSort(context, videoCfg.sortField, true)
                            showSortSheet = false
                        },
                        leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Ascending", fontFamily = themeFont) },
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = accentColor.copy(alpha = 0.2f),
                            selectedLabelColor = accentColor,
                            selectedLeadingIconColor = accentColor,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = !videoCfg.sortAscending,
                        onClick = {
                            VideoPreferences.setSort(context, videoCfg.sortField, false)
                            showSortSheet = false
                        },
                        leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Descending", fontFamily = themeFont) },
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = accentColor.copy(alpha = 0.2f),
                            selectedLabelColor = accentColor,
                            selectedLeadingIconColor = accentColor,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    // Rename Dialog
    renameDialogVideo?.let { video ->
        AlertDialog(
            onDismissRequest = { renameDialogVideo = null },
            title = { Text("Rename video", fontFamily = themeFont, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    label = { Text("File name", fontFamily = themeFont) },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameText.trim()
                        renameDialogVideo = null
                        if (trimmed.isNotEmpty() && trimmed != video.title) {
                            scope.launch {
                                when (val outcome = videosViewModel.renameVideoDetailed(context, video, trimmed)) {
                                    is com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Success -> {
                                        Toast.makeText(context, "Renamed to ${outcome.newTitle}", Toast.LENGTH_SHORT).show()
                                    }
                                    is com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.NeedsWritePermission -> {
                                        pendingRenameVideo = video
                                        pendingRenameName = trimmed
                                        renameLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                                    }
                                    is com.musicplayer.lytrix.utils.MediaFileOps.RenameResult.Failed -> {
                                        Toast.makeText(context, outcome.reason, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    },
                ) {
                    Text("Rename", fontFamily = themeFont)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameDialogVideo = null }) {
                    Text("Cancel", fontFamily = themeFont)
                }
            },
        )
    }

    // Details / File Info Dialog
    detailsDialogVideo?.let { video ->
        val dateText = remember(video.dateModified) {
            if (video.dateModified > 0L) {
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(Date(video.dateModified * 1000L))
            } else "Unknown"
        }
        AlertDialog(
            onDismissRequest = { detailsDialogVideo = null },
            title = { Text("Video details", fontFamily = themeFont, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoDetailLine("Title", video.title, themeFont)
                    VideoDetailLine("Duration", video.durationText, themeFont)
                    VideoDetailLine("Size", video.sizeText, themeFont)
                    if (video.width > 0 && video.height > 0) {
                        VideoDetailLine("Resolution", "${video.width} × ${video.height}${video.resolutionBadge?.let { " ($it)" }.orEmpty()}", themeFont)
                    }
                    if (video.mimeType.isNotBlank()) {
                        VideoDetailLine("Format", video.mimeType, themeFont)
                    }
                    VideoDetailLine("Modified", dateText, themeFont)
                    VideoDetailLine("Location", video.path.ifBlank { video.folderName }, themeFont)
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsDialogVideo = null }) {
                    Text("Close", fontFamily = themeFont)
                }
            },
        )
    }

    // Trash Confirmation
    if (showTrashConfirm && selectedVideoIds.isNotEmpty()) {
        val count = selectedVideoIds.size
        AlertDialog(
            onDismissRequest = { showTrashConfirm = false },
            title = { Text("Move to Trash?", fontFamily = themeFont, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = if (count == 1) "Move 1 selected video to Recently Deleted?" else "Move $count selected videos to Recently Deleted?",
                    fontFamily = themeFont,
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val targets = allVideos.filter { it.id in selectedVideoIds }
                        showTrashConfirm = false
                        selectedVideoIds = emptySet()
                        val contentUris = targets.mapNotNull {
                            val uri = Uri.parse(it.uriString)
                            uri.takeIf { u -> u.scheme.equals("content", ignoreCase = true) }
                        }
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && contentUris.isNotEmpty()) {
                            runCatching {
                                val pi = android.provider.MediaStore.createTrashRequest(context.contentResolver, contentUris, true)
                                pendingTrashVideos = targets
                                trashLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                            }.onFailure {
                                videosViewModel.deleteVideos(context, targets) { movedCount ->
                                    if (movedCount > 0) {
                                        playerViewModel.onSongsTrashedBySystem(targets.map { -it.id }.toSet(), showToast = false)
                                        Toast.makeText(
                                            context,
                                            if (movedCount == 1) "Moved to Trash" else "Moved $movedCount videos to Trash",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    } else {
                                        Toast.makeText(context, "Could not move video to Trash", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        } else {
                            videosViewModel.deleteVideos(context, targets) { movedCount ->
                                if (movedCount > 0) {
                                    playerViewModel.onSongsTrashedBySystem(targets.map { -it.id }.toSet(), showToast = false)
                                    Toast.makeText(
                                        context,
                                        if (movedCount == 1) "Moved to Trash" else "Moved $movedCount videos to Trash",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                } else {
                                    Toast.makeText(context, "Could not move video to Trash", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                ) {
                    Text("Move to Trash", fontFamily = themeFont, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTrashConfirm = false }) {
                    Text("Cancel", fontFamily = themeFont)
                }
            },
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear watch history?", fontFamily = themeFont, fontWeight = FontWeight.Bold) },
            text = { Text("This clears your Continue watching strip and saved resume positions without deleting any video files.", fontFamily = themeFont) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearHistoryDialog = false
                        VideoPreferences.clearAllResumePositions(context)
                        scope.launch(Dispatchers.IO) {
                            runCatching { db.videoHistoryDao().clearHistory() }
                            withContext(Dispatchers.Main) { videoHistory = emptyList() }
                        }
                    },
                ) {
                    Text("Clear", fontFamily = themeFont)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel", fontFamily = themeFont)
                }
            },
        )
    }
}

@Composable
private fun VideoSheetRow(
    icon: ImageVector,
    title: String,
    themeFont: FontFamily,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(
            text = title,
            fontFamily = themeFont,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint,
        )
    }
}

@Composable
private fun VideoDetailLine(label: String, value: String, themeFont: FontFamily) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontFamily = themeFont,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            fontFamily = themeFont,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun shareVideos(context: Context, videos: List<Video>) {
    if (videos.isEmpty()) return
    runCatching {
        val intent = if (videos.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = videos.first().mimeType.ifBlank { "video/*" }
                putExtra(Intent.EXTRA_STREAM, Uri.parse(videos.first().uriString))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val uris = ArrayList(videos.map { Uri.parse(it.uriString) })
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "video/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Share video"))
    }.onFailure {
        Toast.makeText(context, "Unable to share selected video", Toast.LENGTH_SHORT).show()
    }
}
