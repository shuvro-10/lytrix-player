package com.musicplayer.lytrix.ui.screens.settings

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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.screens.downloads.m3GroupedCardShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenFilesScreen(
    viewModel: PlayerViewModel,
    onNavigateBack: () -> Unit
) {
    val hiddenSongs by viewModel.hiddenSongsDetailed.collectAsState()
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.loadHiddenSongsDetailed()
    }

    val audioFiles = remember(hiddenSongs) { hiddenSongs.filter { !it.isVideo } }
    val videoFiles = remember(hiddenSongs) { hiddenSongs.filter { it.isVideo } }
    val displayList = if (selectedTabIndex == 0) audioFiles else videoFiles

    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    val onAccentColor = if (accentColor.luminance() > 0.55f) Color.Black else Color.White

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Hidden files",
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // M3 Expressive Borderless Segmented Full-Pill Tabs (Audio | Video)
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
                    val tabItems = listOf("Audio" to audioFiles.size, "Video" to videoFiles.size)
                    tabItems.forEachIndexed { idx, (label, count) ->
                        val isSelected = selectedTabIndex == idx
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) accentColor else Color.Transparent,
                            animationSpec = tween(220),
                            label = "hidden_tab_bg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (isSelected) onAccentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(220),
                            label = "hidden_tab_fg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(bg)
                                .clickable { selectedTabIndex = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = fg
                                )
                                if (count > 0) {
                                    Spacer(Modifier.width(6.dp))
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
                                            color = fg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (displayList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = if (selectedTabIndex == 0) "No hidden audio files" else "No hidden video files",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 156.dp)
                ) {
                    itemsIndexed(displayList, key = { _, it -> it.id }) { index, item ->
                        val shape = m3GroupedCardShape(index, displayList.size)
                        HiddenMediaItem(
                            song = item,
                            accentColor = accentColor,
                            shape = shape,
                            onUnhide = { viewModel.unhideSong(item.id) }
                        )
                        if (index < displayList.lastIndex) {
                            Spacer(Modifier.height(2.5.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HiddenMediaItem(
    song: Song,
    accentColor: Color,
    shape: RoundedCornerShape,
    onUnhide: () -> Unit
) {
    val context = LocalContext.current

    val videoImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(VideoFrameDecoder.Factory()) }
            .build()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (song.isVideo) Icons.Rounded.Videocam else Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp)
            )
            val artModel = song.albumArtUriString?.takeIf { it.isNotBlank() } ?: if (song.isVideo) song.uriString else null
            if (artModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(artModel)
                        .crossfade(true)
                        .build(),
                    imageLoader = if (song.isVideo) videoImageLoader else coil.Coil.imageLoader(context),
                    contentDescription = "Cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (song.isVideo) "Hidden video" else song.artist,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Clean 1-tap borderless tonal Unhide pill
        Surface(
            onClick = onUnhide,
            shape = CircleShape,
            color = accentColor.copy(alpha = 0.16f)
        ) {
            Text(
                text = "Unhide",
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}
