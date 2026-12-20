package com.musicplayer.lytrix.ui.screens.settings

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicplayer.lytrix.storage.SongAudioCacheManager
import com.musicplayer.lytrix.storage.StorageOverviewSnapshot
import com.musicplayer.lytrix.storage.StoragePreferences
import compose.icons.TablerIcons
import compose.icons.tablericons.ChevronDown
import compose.icons.tablericons.ChevronUp
import compose.icons.tablericons.Database
import compose.icons.tablericons.Download
import compose.icons.tablericons.Folder
import compose.icons.tablericons.Music
import compose.icons.tablericons.Photo
import compose.icons.tablericons.Trash
import compose.icons.tablericons.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class StorageClearTarget {
    DOWNLOADS,
    SONG_CACHE,
    IMAGE_CACHE,
    CANVAS_CACHE,
    ALL_CACHES,
}

@Composable
fun StorageSettingsScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storageTick by StoragePreferences.storageChangedTick.collectAsState()

    var snapshot by remember { mutableStateOf<StorageOverviewSnapshot?>(null) }
    var songLimitMb by remember { mutableStateOf(StoragePreferences.getSongCacheLimitMb(context)) }
    var imageLimitMb by remember { mutableStateOf(StoragePreferences.getImageCacheLimitMb(context)) }
    var canvasLimitMb by remember { mutableStateOf(StoragePreferences.getCanvasCacheLimitMb(context)) }
    var clearTarget by remember { mutableStateOf<StorageClearTarget?>(null) }
    var showPaths by remember { mutableStateOf(false) }

    suspend fun refreshSnapshot() {
        val fresh = withContext(Dispatchers.IO) {
            SongAudioCacheManager.collectOverview(context)
        }
        snapshot = fresh
        songLimitMb = fresh.songCacheLimitMb
        imageLimitMb = fresh.imageCacheLimitMb
        canvasLimitMb = fresh.canvasCacheLimitMb
    }

    LaunchedEffect(storageTick) {
        refreshSnapshot()
    }

    val current = snapshot
    val totalUsedByLytrix = (current?.downloads?.totalBytes ?: 0L) +
        (current?.songCacheBytes ?: 0L) +
        (current?.imageCacheBytes ?: 0L) +
        (current?.canvasCacheBytes ?: 0L)

    SettingsSubScreen(
        title = "Storage & Cache",
        onNavigateBack = onNavigateBack,
    ) {
        // 1. Storage Summary Card (Metrolist-style)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = TablerIcons.Database,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lytrix Storage",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (current == null) {
                                    "Calculating..."
                                } else {
                                    "${StoragePreferences.formatSize(totalUsedByLytrix)} used • ${StoragePreferences.formatSize(current.deviceAvailableBytes)} device free"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    TextButton(
                        onClick = { clearTarget = StorageClearTarget.ALL_CACHES },
                        enabled = (current?.songCacheBytes ?: 0L) + (current?.imageCacheBytes ?: 0L) + (current?.canvasCacheBytes ?: 0L) > 0L,
                    ) {
                        Text(
                            text = "Clear caches",
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                // Multi-segment bar across Downloads, Song Cache, Image Cache, Canvas Cache
                val downloadsBytes = current?.downloads?.totalBytes ?: 0L
                val songBytes = current?.songCacheBytes ?: 0L
                val imageBytes = current?.imageCacheBytes ?: 0L
                val canvasBytes = current?.canvasCacheBytes ?: 0L
                val barDenominator = totalUsedByLytrix.coerceAtLeast(1L).toFloat()

                val cDownloads = MaterialTheme.colorScheme.primary
                val cSong = MaterialTheme.colorScheme.secondary
                val cImage = MaterialTheme.colorScheme.tertiary
                val cCanvas = Color(0xFFFFB74D)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    if (totalUsedByLytrix == 0L) {
                        Spacer(modifier = Modifier.fillMaxWidth())
                    } else {
                        val segments = listOf(
                            downloadsBytes to cDownloads,
                            songBytes to cSong,
                            imageBytes to cImage,
                            canvasBytes to cCanvas,
                        )
                        segments.forEach { (bytes, color) ->
                            val fraction = (bytes / barDenominator).coerceIn(0f, 1f)
                            if (fraction > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .weight(fraction)
                                        .fillMaxHeight()
                                        .background(color),
                                )
                            }
                        }
                    }
                }

                // Legend row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StorageLegendDot(color = cDownloads, label = "Downloads")
                    StorageLegendDot(color = cSong, label = "Songs")
                    StorageLegendDot(color = cImage, label = "Images")
                    StorageLegendDot(color = cCanvas, label = "Canvas")
                }
            }
        }

        // 2. Downloads Section
        StorageSectionTitle("Offline Library")
        StorageActionCard(
            icon = TablerIcons.Download,
            title = "Downloaded tracks",
            subtitle = if (current == null) {
                "Scanning offline tracks..."
            } else {
                "${current.downloads.songCount} tracks (${current.downloads.fileCount} files) • ${StoragePreferences.formatSize(current.downloads.totalBytes)}"
            },
            caption = "Internal offline downloads & cover art (keeps public Music/Lytrix exports)",
            canClear = (current?.downloads?.fileCount ?: 0) > 0,
            onClearClick = { clearTarget = StorageClearTarget.DOWNLOADS },
        )

        // 3. Song Audio Cache Section (with 0 / Disable & Unlimited)
        StorageSectionTitle("Audio Song Cache")
        StorageCacheCard(
            icon = TablerIcons.Music,
            title = "Song cache",
            usedBytes = current?.songCacheBytes ?: 0L,
            limitMb = songLimitMb,
            presetsMb = StoragePreferences.SONG_CACHE_LIMITS_MB,
            accent = MaterialTheme.colorScheme.secondary,
            helperNote = if (songLimitMb == 0) {
                "Caching is OFF. Songs stream cleanly without saving audio to cache."
            } else {
                "Caches YouTube, JioSaavn & Shows while streaming. Live Radio & local files bypass cache."
            },
            onLimitSelected = { chosenMb ->
                songLimitMb = chosenMb
                scope.launch(Dispatchers.IO) {
                    StoragePreferences.setSongCacheLimitMb(context, chosenMb)
                    refreshSnapshot()
                }
            },
            onClearClick = { clearTarget = StorageClearTarget.SONG_CACHE },
            isFirst = true,
            isLast = true,
        )

        // 4. Image & Canvas Cache Section (with 0 / Disable)
        StorageSectionTitle("Artwork & Canvas Cache")
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            StorageCacheCard(
                icon = TablerIcons.Photo,
                title = "Image cache",
                usedBytes = current?.imageCacheBytes ?: 0L,
                limitMb = imageLimitMb,
                presetsMb = StoragePreferences.IMAGE_CACHE_LIMITS_MB,
                accent = MaterialTheme.colorScheme.tertiary,
                helperNote = if (imageLimitMb == 0) {
                    "Disk cover cache is OFF. Artwork loads in memory for current session only."
                } else {
                    "Album covers, artist portraits & thumbnails cached on disk."
                },
                onLimitSelected = { chosenMb ->
                    imageLimitMb = chosenMb
                    scope.launch(Dispatchers.IO) {
                        StoragePreferences.setImageCacheLimitMb(context, chosenMb)
                        refreshSnapshot()
                    }
                },
                onClearClick = { clearTarget = StorageClearTarget.IMAGE_CACHE },
                isFirst = true,
                isLast = false,
            )

            StorageCacheCard(
                icon = TablerIcons.Video,
                title = "Animated artwork cache",
                usedBytes = current?.canvasCacheBytes ?: 0L,
                limitMb = canvasLimitMb,
                presetsMb = StoragePreferences.CANVAS_CACHE_LIMITS_MB,
                accent = Color(0xFFFFB74D),
                helperNote = if (canvasLimitMb == 0) {
                    "Canvas video disk cache is OFF."
                } else {
                    "Looping animated canvas clips cached for faster Now Playing startup."
                },
                onLimitSelected = { chosenMb ->
                    canvasLimitMb = chosenMb
                    scope.launch(Dispatchers.IO) {
                        StoragePreferences.setCanvasCacheLimitMb(context, chosenMb)
                        refreshSnapshot()
                    }
                },
                onClearClick = { clearTarget = StorageClearTarget.CANVAS_CACHE },
                isFirst = false,
                isLast = true,
            )
        }

        // 5. Folders / Paths Accordion
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { showPaths = !showPaths },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = TablerIcons.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Storage locations",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Icon(
                        imageVector = if (showPaths) TablerIcons.ChevronUp else TablerIcons.ChevronDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                AnimatedVisibility(visible = showPaths && current != null) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StoragePathItem("Downloads", current?.downloadsPath.orEmpty())
                        StoragePathItem("Song Cache", current?.songCachePath.orEmpty())
                        StoragePathItem("Image Cache", current?.imageCachePath.orEmpty())
                        StoragePathItem("Canvas Cache", current?.canvasCachePath.orEmpty())
                    }
                }
            }
        }
    }

    // Confirmation Dialogs
    clearTarget?.let { target ->
        val (title, body) = when (target) {
            StorageClearTarget.DOWNLOADS ->
                "Clear all downloads?" to
                    "This deletes all offline downloaded songs inside the app and clears offline download history. Files exported to Music/Lytrix will not be touched."
            StorageClearTarget.SONG_CACHE ->
                "Clear song cache?" to
                    "Deletes cached audio segments. Your playlists, liked songs, and downloaded tracks remain safe."
            StorageClearTarget.IMAGE_CACHE ->
                "Clear image cache?" to
                    "Deletes cached album covers and artist thumbnails. Covers will reload from the network as needed."
            StorageClearTarget.CANVAS_CACHE ->
                "Clear animated artwork cache?" to
                    "Deletes cached Canvas motion loops. They will re-cache automatically when played."
            StorageClearTarget.ALL_CACHES ->
                "Clear all caches?" to
                    "Clears Song Cache, Image Cache, and Animated Artwork Cache. Downloaded tracks and settings stay untouched."
        }

        AlertDialog(
            onDismissRequest = { clearTarget = null },
            title = { Text(title, fontWeight = FontWeight.SemiBold) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val picked = target
                        clearTarget = null
                        scope.launch {
                            val msg = withContext(Dispatchers.IO) {
                                when (picked) {
                                    StorageClearTarget.DOWNLOADS -> {
                                        val count = SongAudioCacheManager.clearAllDownloads(context)
                                        "Cleared $count downloaded files"
                                    }
                                    StorageClearTarget.SONG_CACHE -> {
                                        val freed = SongAudioCacheManager.clearSongCache(context)
                                        "Cleared song cache (${StoragePreferences.formatSize(freed)})"
                                    }
                                    StorageClearTarget.IMAGE_CACHE -> {
                                        val freed = SongAudioCacheManager.clearImageCache(context)
                                        "Cleared image cache (${StoragePreferences.formatSize(freed)})"
                                    }
                                    StorageClearTarget.CANVAS_CACHE -> {
                                        val freed = SongAudioCacheManager.clearCanvasCache(context)
                                        "Cleared canvas cache (${StoragePreferences.formatSize(freed)})"
                                    }
                                    StorageClearTarget.ALL_CACHES -> {
                                        val freed = SongAudioCacheManager.clearSongCache(context) +
                                            SongAudioCacheManager.clearImageCache(context) +
                                            SongAudioCacheManager.clearCanvasCache(context)
                                        "Cleared caches (${StoragePreferences.formatSize(freed)})"
                                    }
                                }
                            }
                            refreshSnapshot()
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { clearTarget = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun StorageSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp),
    )
}

@Composable
private fun StorageLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StorageActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    caption: String,
    canClear: Boolean,
    onClearClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onClearClick,
                enabled = canClear,
            ) {
                Icon(
                    imageVector = TablerIcons.Trash,
                    contentDescription = "Clear",
                    tint = if (canClear) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun StorageCacheCard(
    icon: ImageVector,
    title: String,
    usedBytes: Long,
    limitMb: Int,
    presetsMb: List<Int>,
    accent: Color,
    helperNote: String,
    onLimitSelected: (Int) -> Unit,
    onClearClick: () -> Unit,
    isFirst: Boolean,
    isLast: Boolean,
) {
    val selectedIndex = presetsMb.indexOf(limitMb).let { idx ->
        if (idx >= 0) idx else (presetsMb.size / 2)
    }
    var sliderPosition by remember(limitMb) { mutableStateOf(selectedIndex.toFloat()) }
    val previewMb = presetsMb[sliderPosition.roundToInt().coerceIn(0, presetsMb.lastIndex)]

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = segmentedGroupShape(isFirst = isFirst, isLast = isLast),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${StoragePreferences.formatSize(usedBytes)} / ${StoragePreferences.formatLimitLabel(previewMb)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (previewMb == 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = "OFF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                IconButton(
                    onClick = onClearClick,
                    enabled = usedBytes > 0L,
                ) {
                    Icon(
                        imageVector = TablerIcons.Trash,
                        contentDescription = "Clear",
                        tint = if (usedBytes > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (previewMb > 0) {
                val ratio = (usedBytes.toFloat() / (previewMb.toFloat() * 1024f * 1024f)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Max size limit",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = StoragePreferences.formatLimitLabel(previewMb),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (previewMb == 0) MaterialTheme.colorScheme.error else accent,
                    )
                }

                Slider(
                    value = sliderPosition,
                    onValueChange = { sliderPosition = it },
                    onValueChangeFinished = {
                        val idx = sliderPosition.roundToInt().coerceIn(0, presetsMb.lastIndex)
                        sliderPosition = idx.toFloat()
                        val committedMb = presetsMb[idx]
                        if (committedMb != limitMb) {
                            onLimitSelected(committedMb)
                        }
                    },
                    valueRange = 0f..presetsMb.lastIndex.toFloat(),
                    steps = (presetsMb.size - 2).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                    ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "0 (Disable)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = StoragePreferences.formatLimitLabel(presetsMb.last()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = helperNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StoragePathItem(label: String, path: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = path,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
