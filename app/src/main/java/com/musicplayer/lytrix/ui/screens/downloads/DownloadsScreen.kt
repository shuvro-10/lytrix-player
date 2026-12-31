package com.musicplayer.lytrix.ui.screens.downloads

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.musicplayer.lytrix.playback.DownloadFileHelper
import com.musicplayer.lytrix.playback.DownloadSource
import com.musicplayer.lytrix.playback.DownloadStatus
import com.musicplayer.lytrix.playback.DownloadTask
import com.musicplayer.lytrix.playback.OkHttpDownloader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    onNavigateBack: () -> Unit,
    onPlaySong: (DownloadTask) -> Unit = {}
) {
    val context = LocalContext.current
    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    val downloadTasksMap by OkHttpDownloader.downloadTasks.collectAsState()
    val allTasks = remember(downloadTasksMap) { downloadTasksMap.values.toList().reversed() }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        DownloadSource.YOUTUBE to "YouTube Music",
        DownloadSource.JIOSAAVN to "JioSaavn",
        DownloadSource.OTHERS to "Others"
    )

    val currentSource = tabs[selectedTabIndex].first
    val currentTasks = remember(allTasks, currentSource) { allTasks.filter { it.source == currentSource } }
    val activeTasks = remember(currentTasks) { currentTasks.filter { it.status == DownloadStatus.DOWNLOADING } }
    val finishedTasks = remember(currentTasks) { currentTasks.filter { it.status != DownloadStatus.DOWNLOADING } }
    val activeCount = remember(allTasks) { allTasks.count { it.status == DownloadStatus.DOWNLOADING } }
    val onAccentColor = if (accentColor.luminance() > 0.55f) Color.Black else Color.White

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Downloads",
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (activeCount > 0) {
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                shape = CircleShape,
                                color = accentColor.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "$activeCount active",
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    if (activeCount > 0) {
                        Surface(
                            onClick = { OkHttpDownloader.cancelAllDownloads(context) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Text(
                                text = "Cancel all",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // M3 Expressive Borderless Segmented Full-Pill Tabs
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { index, (source, label) ->
                        val isSelected = selectedTabIndex == index
                        val count = allTasks.count { it.source == source }
                        val tabBg by animateColorAsState(
                            targetValue = if (isSelected) accentColor else Color.Transparent,
                            animationSpec = tween(220),
                            label = "dl_tab_bg"
                        )
                        val tabFg by animateColorAsState(
                            targetValue = if (isSelected) onAccentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(220),
                            label = "dl_tab_fg"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(tabBg)
                                .clickable { selectedTabIndex = index }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (source == DownloadSource.YOUTUBE) "YouTube" else label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = tabFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (count > 0) {
                                    Spacer(Modifier.width(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) onAccentColor.copy(alpha = 0.16f)
                                                else MaterialTheme.colorScheme.surfaceContainerHighest
                                            )
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "$count",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tabFg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (currentTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "No downloads in ${tabs[selectedTabIndex].second}",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Songs downloaded from here will appear live",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 156.dp)
                ) {
                    if (activeTasks.isNotEmpty()) {
                        item(key = "header_downloading") {
                            Text(
                                text = "Downloading",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 8.dp)
                            )
                        }
                        itemsIndexed(activeTasks, key = { _, t -> "active_${t.id}" }) { index, task ->
                            val shape = m3GroupedCardShape(index, activeTasks.size)
                            DownloadItemCard(
                                task = task,
                                accentColor = accentColor,
                                shape = shape,
                                onCancel = { OkHttpDownloader.cancelDownload(task.id, context) },
                                onRetry = {},
                                onPlay = {}
                            )
                            if (index < activeTasks.lastIndex) {
                                Spacer(Modifier.height(2.5.dp))
                            }
                        }
                    }

                    if (finishedTasks.isNotEmpty()) {
                        item(key = "header_completed") {
                            Text(
                                text = "Completed",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    start = 4.dp,
                                    top = if (activeTasks.isNotEmpty()) 18.dp else 6.dp,
                                    bottom = 8.dp
                                )
                            )
                        }
                        itemsIndexed(finishedTasks, key = { _, t -> "done_${t.id}" }) { index, task ->
                            val shape = m3GroupedCardShape(index, finishedTasks.size)
                            DownloadItemCard(
                                task = task,
                                accentColor = accentColor,
                                shape = shape,
                                onCancel = {},
                                onRetry = {
                                    OkHttpDownloader.startDownload(
                                        context = context,
                                        songId = task.id,
                                        title = task.title,
                                        artist = task.artist,
                                        imageUrl = task.imageUrl,
                                        providedUrl = task.providedUrl,
                                        source = task.source
                                    )
                                },
                                onPlay = { onPlaySong(task) }
                            )
                            if (index < finishedTasks.lastIndex) {
                                Spacer(Modifier.height(2.5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun m3GroupedCardShape(index: Int, totalCount: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 4.dp
    return when {
        totalCount <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == totalCount - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

@Composable
private fun DownloadItemCard(
    task: DownloadTask,
    accentColor: Color,
    shape: RoundedCornerShape,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onPlay: () -> Unit
) {
    val context = LocalContext.current
    val onAccentColor = if (accentColor.luminance() > 0.55f) Color.Black else Color.White
    val coverModel = remember(task.id, task.title, task.imageUrl, task.status) {
        DownloadFileHelper.resolveCoverFile(context, task.id, task.title) ?: task.imageUrl
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(if (task.status == DownloadStatus.COMPLETED) Modifier.clickable(onClick = onPlay) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(22.dp)
            )
            AsyncImage(
                model = ImageRequest.Builder(context).data(coverModel).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (com.musicplayer.lytrix.ui.theme.LocalAppearanceSettings.current.multilineSongTitles) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = task.artist,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(7.dp))

            when (task.status) {
                DownloadStatus.DOWNLOADING -> {
                    Column {
                        LinearProgressIndicator(
                            progress = { (task.progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = accentColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(Modifier.height(5.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${task.downloadedMB} / ${task.totalMB} MB",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${task.progress}%",
                                color = accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                DownloadStatus.COMPLETED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF22C55E),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        val displaySize = if (task.totalMB != "0.00") task.totalMB else task.downloadedMB
                        Text(
                            text = "$displaySize MB",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                DownloadStatus.FAILED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = task.errorMessage ?: "Download failed",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        when (task.status) {
            DownloadStatus.DOWNLOADING -> {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            DownloadStatus.COMPLETED -> {
                IconButton(
                    onClick = onPlay,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play",
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            DownloadStatus.FAILED -> {
                IconButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Retry",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
