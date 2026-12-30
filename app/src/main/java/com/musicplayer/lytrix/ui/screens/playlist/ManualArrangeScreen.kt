package com.musicplayer.lytrix.ui.screens.playlist

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.rememberLibraryCoverArt
import com.musicplayer.lytrix.utils.getString

@Composable
fun ArrangeSongRow(
    song: Song,
    isSelected: Boolean,
    isDragged: Boolean,
    accentColor: Color,
    onToggleSelection: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (change: androidx.compose.ui.input.pointer.PointerInputChange, dragAmount: Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val elevation by animateDpAsState(if (isDragged) 10.dp else 0.dp, label = "arrange_drag_elev")
    val rowBgColor = when {
        isDragged -> MaterialTheme.colorScheme.surfaceContainerHighest
        isSelected -> accentColor.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val checkTint = if (accentColor.luminance() > 0.55f) Color.Black else Color.White
    val artData = rememberLibraryCoverArt(context, song)
    val imageRequest = remember(artData, song.uriString) {
        val dataToLoad = artData ?: song.uriString
        ImageRequest.Builder(context)
            .data(dataToLoad)
            .crossfade(true)
            .apply { if ((artData == null || dataToLoad is String) && song.isVideo) videoFrameMillis(1000) }
            .build()
    }

    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragged) 2f else 0f)
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .shadow(elevation, RoundedCornerShape(16.dp), clip = false)
            .clip(RoundedCornerShape(16.dp))
            .background(rowBgColor)
            .clickable { onToggleSelection() }
            .padding(start = 10.dp, top = 8.dp, end = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Borderless selection circle
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isSelected) accentColor else MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = checkTint,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Album art thumbnail
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontSize = 15.sp,
                fontWeight = if (isSelected || isDragged) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = song.artist,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .pointerInput(song.id) {
                    detectVerticalDragGestures(
                        onDragStart = { currentOnDragStart() },
                        onVerticalDrag = { change, dragAmount -> currentOnDrag(change, dragAmount) },
                        onDragEnd = { currentOnDragEnd() },
                        onDragCancel = { currentOnDragCancel() }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.DragHandle,
                contentDescription = "Drag to reorder",
                tint = if (isDragged) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ManualArrangeScreen(
    type: String,
    idString: String,
    viewModel: PlayerViewModel,
    initialSongs: List<Song>,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val currentSong by viewModel.currentSong.collectAsState()
    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    var songs by remember { mutableStateOf(initialSongs.toList()) }
    var selectedIndices by remember { mutableStateOf(setOf<Int>()) }
    val playlistId = idString.toLongOrNull() ?: 0L

    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()

    fun saveAndExit(showToast: Boolean) {
        if (type == "liked") {
            viewModel.reorderFavorites(songs.map { it.id })
        } else if (type == "custom") {
            viewModel.reorderPlaylist(playlistId, songs.map { it.id })
        }
        if (showToast) {
            Toast.makeText(context, "Order saved", Toast.LENGTH_SHORT).show()
        }
        onNavigateBack()
    }

    BackHandler {
        if (selectedIndices.isNotEmpty()) {
            selectedIndices = emptySet()
        } else {
            saveAndExit(showToast = false)
        }
    }

    fun moveSelectedToTop() {
        if (selectedIndices.isEmpty()) return
        val selectedSongs = selectedIndices.sorted().map { songs[it] }
        val remainingSongs = songs.filterIndexed { index, _ -> !selectedIndices.contains(index) }
        songs = selectedSongs + remainingSongs
        selectedIndices = emptySet()
    }

    fun moveSelectedToBottom() {
        if (selectedIndices.isEmpty()) return
        val selectedSongs = selectedIndices.sorted().map { songs[it] }
        val remainingSongs = songs.filterIndexed { index, _ -> !selectedIndices.contains(index) }
        songs = remainingSongs + selectedSongs
        selectedIndices = emptySet()
    }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        val newSongs = songs.toMutableList()
        val item = newSongs.removeAt(fromIndex)
        newSongs.add(toIndex, item)
        songs = newSongs

        val newSelected = mutableSetOf<Int>()
        for (i in selectedIndices) {
            when {
                i == fromIndex -> newSelected.add(toIndex)
                i in (fromIndex + 1)..toIndex -> newSelected.add(i - 1)
                i in toIndex until fromIndex -> newSelected.add(i + 1)
                else -> newSelected.add(i)
            }
        }
        selectedIndices = newSelected
    }

    val saveBtnContent = if (accentColor.luminance() > 0.55f) Color.Black else Color.White

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = getString("manual_arrange"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = if (selectedIndices.isNotEmpty()) "${selectedIndices.size} selected" else "Drag handle to reorder",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { saveAndExit(showToast = false) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = { saveAndExit(showToast = true) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = saveBtnContent
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .height(36.dp)
                    ) {
                        Text(
                            text = getString("save").ifBlank { "Save" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Generous bottom clearance so MiniPlayer + floating Move pill NEVER obscure the last row!
            val listBottomPadding = when {
                currentSong != null && selectedIndices.isNotEmpty() -> 212.dp
                currentSong != null -> 156.dp
                selectedIndices.isNotEmpty() -> 112.dp
                else -> 48.dp
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = listBottomPadding)
            ) {
                itemsIndexed(items = songs, key = { _, item -> item.id }) { index, song ->
                    var totalDragOffset by remember { mutableStateOf(0f) }

                    val isDragged = draggedIndex == index
                    val isSelected = selectedIndices.contains(index)

                    ArrangeSongRow(
                        song = song,
                        isSelected = isSelected,
                        isDragged = isDragged,
                        accentColor = accentColor,
                        onToggleSelection = {
                            selectedIndices = if (isSelected) {
                                selectedIndices - index
                            } else {
                                selectedIndices + index
                            }
                        },
                        modifier = Modifier.animateItem(),
                        onDragStart = {
                            draggedIndex = index
                            totalDragOffset = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDragOffset += dragAmount
                            val layoutInfo = listState.layoutInfo
                            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == draggedIndex }
                            itemInfo?.let {
                                val y = it.offset + (it.size / 2) + totalDragOffset
                                val targetItem = layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                    y >= info.offset && y <= info.offset + info.size
                                }
                                val currentDragged = draggedIndex
                                if (targetItem != null && currentDragged != null && targetItem.index != currentDragged) {
                                    moveItem(currentDragged, targetItem.index)
                                    draggedIndex = targetItem.index
                                    totalDragOffset = 0f
                                }
                            }
                        },
                        onDragEnd = {
                            draggedIndex = null
                            totalDragOffset = 0f
                        },
                        onDragCancel = {
                            draggedIndex = null
                            totalDragOffset = 0f
                        }
                    )
                }
            }

            // Floating Borderless Move to Top / Move to Bottom Pill Bar — safely ABOVE MiniPlayer!
            AnimatedVisibility(
                visible = selectedIndices.isNotEmpty(),
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = if (currentSong != null) 118.dp else 16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    tonalElevation = 8.dp,
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { moveSelectedToTop() },
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move to top",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = getString("move_to_top").ifBlank { "Move to top" },
                                    color = accentColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            onClick = { moveSelectedToBottom() },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move to bottom",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = getString("move_to_bottom").ifBlank { "Move to bottom" },
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
