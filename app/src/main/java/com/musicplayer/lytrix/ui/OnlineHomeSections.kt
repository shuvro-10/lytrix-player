package com.musicplayer.lytrix.ui

import com.musicplayer.lytrix.ui.screens.album.MetroAlbumScreen
import com.musicplayer.lytrix.ui.screens.album.MetroPlaylistScreen
import com.musicplayer.lytrix.ui.screens.album.MetroSaavnCollectionScreen
import com.musicplayer.lytrix.ui.screens.downloads.DownloadsScreen
import com.musicplayer.lytrix.ui.screens.profile.ProfileBottomSheet
import com.musicplayer.lytrix.ui.screens.rewards.requestDownloadWithAd

import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager
import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.ripple
import com.musicplayer.lytrix.ui.component.tactileSpringPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import com.musicplayer.lytrix.ui.library.*
import com.musicplayer.lytrix.R
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.musicplayer.lytrix.RetrofitInstance
import com.musicplayer.lytrix.model.JioSaavnSong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.musicplayer.lytrix.ui.screens.explore.DiscoverExploreTab
import com.musicplayer.lytrix.ui.screens.home.DiscoverHomeTab
import com.musicplayer.lytrix.ui.screens.library.DiscoverLibraryFilter
import com.musicplayer.lytrix.ui.screens.library.DiscoverLibraryTab
import com.musicplayer.lytrix.ui.screens.search.DiscoverSearchTab
import org.json.JSONObject
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.rounded.SwapHoriz
import compose.icons.TablerIcons
import compose.icons.tablericons.ChevronRight
import compose.icons.tablericons.History
import compose.icons.tablericons.Playlist
import compose.icons.tablericons.Search
import compose.icons.tablericons.X


@Composable

internal fun MixesSection(items: List<PlayerViewModel.YtMusicTrack>, viewModel: PlayerViewModel, onBgColor: Color) {
    val context = LocalContext.current
    val prefsManager = remember { YoutubePreferencesManager(context) }
    val accountName by prefsManager.accountName.collectAsState(initial = "")
    val accountAvatarUrl by prefsManager.accountAvatarUrl.collectAsState(initial = "")
    val initial = if (accountName.isNotBlank()) accountName.take(1).uppercase() else "U"
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initial,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (accountAvatarUrl.isNotBlank()) {
                    coil.compose.AsyncImage(
                        model = accountAvatarUrl,
                        contentDescription = accountName.ifBlank { "Account" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MIXES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = "Your Liked Music",
                    style = MaterialTheme.typography.titleLarge,
                    color = onBgColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        MetroYtMultiBrowseCarousel(
            tracks = items,
            onTrackClick = { item, _ ->
                viewModel.ytPlaylistType.value = "Playlist"
                viewModel.loadYtPlaylistDetails(item.id, "Playlist", item.title)
            },
            onTrackLongClick = { item ->
                viewModel.ytPlaylistType.value = "Playlist"
                viewModel.loadYtPlaylistDetails(item.id, "Playlist", item.title)
            },
        )
    }
}

@Composable
internal fun SpeedDialReorderDialog(
    viewModel: PlayerViewModel,
    onDismiss: () -> Unit,
) {
    var reorderList by remember { mutableStateOf(viewModel.getPinnedSpeedDialTracks()) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Reorder pinned Speed dial", fontWeight = FontWeight.Bold) },
        text = {
            if (reorderList.size <= 1) {
                Text(
                    "Pin at least 2 tracks to reorder your Speed dial.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(reorderList, key = { _, t -> t.id }) { idx, track ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            coil.compose.AsyncImage(
                                model = track.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    viewModel.movePinnedSpeedDialTrack(track.id, -1)
                                    reorderList = viewModel.getPinnedSpeedDialTracks()
                                },
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up")
                            }
                            IconButton(
                                enabled = idx < reorderList.lastIndex,
                                onClick = {
                                    viewModel.movePinnedSpeedDialTrack(track.id, +1)
                                    reorderList = viewModel.getPinnedSpeedDialTracks()
                                },
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", fontWeight = FontWeight.Bold) }
        },
    )
}

@Composable
@kotlin.OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

internal fun SpeedDialSection(items: List<PlayerViewModel.YtMusicTrack>, viewModel: PlayerViewModel, onClick: (PlayerViewModel.YtMusicTrack) -> Unit, onLongClick: (PlayerViewModel.YtMusicTrack) -> Unit) {
    val pinnedIds by viewModel.pinnedIds.collectAsState()
    if (items.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(
            text = "Speed dial",
            color = Color(0xFFFF8A80),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
        )
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
        val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val columns = if (isLandscape) 6 else 3
        val rows = if (isLandscape) 2 else 3
        val itemsPerPage = columns * rows
        val totalSlots = items.size + 1 // +1 for randomize dice
        val pageCountCalc = (totalSlots + itemsPerPage - 1) / itemsPerPage
        val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { pageCountCalc })
        var isRandomizing by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        androidx.compose.foundation.pager.HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            Column(modifier = Modifier.fillMaxWidth()) {
                for (row in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (col in 0 until columns) {
                            val itemIndexInPage = row * columns + col
                            val absoluteSlotIndex = (page * itemsPerPage) + itemIndexInPage
                            val isRandomizeSlot = (absoluteSlotIndex == itemsPerPage - 1)
                            if (isRandomizeSlot) {
                                Box(modifier = Modifier.weight(1f).aspectRatio(1f).padding(bottom = 8.dp)) {
                                    RandomizeGridItem(isLoading = isRandomizing) {
                                        if (isRandomizing) return@RandomizeGridItem
                                        scope.launch {
                                            isRandomizing = true
                                            kotlinx.coroutines.delay(1000)
                                            val randomTrack = items.randomOrNull()
                                            if (randomTrack != null) onClick(randomTrack)
                                            isRandomizing = false
                                        }
                                    }
                                }
                            } else {
                                val dataIndex = if (absoluteSlotIndex > (itemsPerPage - 1)) absoluteSlotIndex - 1 else absoluteSlotIndex
                                if (dataIndex < items.size) {
                                    val track = items[dataIndex]
                                    val isEpisode = track.itemType == "Episode"
                                    val isArtist = track.itemType == "Artist" || track.itemType == "Profile" || (!isEpisode && track.artist == "Artist")
                                    val isPodcast = track.itemType == "Podcast" || (!isEpisode && (track.id.startsWith("MPSP") || track.artist.startsWith("Podcast")))
                                    val isAlbum = track.itemType == "Album" || (!isEpisode && !isPodcast && track.artist.contains("Album", ignoreCase = true))
                                    val isPlaylist = track.itemType == "Playlist" || (!isEpisode && !isPodcast && !isArtist && !isAlbum && (track.artist.contains("Playlist", ignoreCase = true) || track.artist.contains("Station", ignoreCase = true)))
                                    val isPlaylistOrAlbum = !isEpisode && (isPlaylist || isAlbum || isPodcast)
                                    Box(
                                        modifier = Modifier.weight(1f).aspectRatio(1f).padding(bottom = 8.dp)
                                            .clip(if (isArtist) CircleShape else RoundedCornerShape(8.dp))
                                            .background(Color(0xFF2A2A2A))
                                            .combinedClickable(
                                                onClick = { onClick(track) },
                                                onLongClick = { onLongClick(track) }
                                            )
                                    ) {
                                        coil.compose.AsyncImage(
                                            model = track.thumbnailUrl, contentDescription = null,
                                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                                        )
                                        Box(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)), startY = 50f)))
                                        if (pinnedIds.contains(track.id)) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.55f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PushPin,
                                                    contentDescription = "Pinned",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = track.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                            modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 8.dp, end = 24.dp),
                                            maxLines = 2, overflow = TextOverflow.Ellipsis
                                        )
                                        if (isPlaylistOrAlbum) {
                                            androidx.compose.material3.Icon(
                                                imageVector = androidx.compose.material.icons.Icons.Filled.KeyboardArrowRight,
                                                contentDescription = "Playlist",
                                                tint = Color.White,
                                                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).size(16.dp)
                                            )
                                        }
                                        if (pinnedIds.contains(track.id)) {
                                            androidx.compose.material3.Icon(
                                                imageVector = androidx.compose.material.icons.Icons.Filled.PushPin,
                                                contentDescription = "Pinned",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp)
                                                    .size(16.dp)
                                            )
                                        }
                                    }
                                } else { Spacer(modifier = Modifier.weight(1f).aspectRatio(1f)) }
                            }
                        }
                    }
                }
            }
        }
        if (pageCountCalc > 1) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
                repeat(pageCountCalc) { iteration ->
                    val color = if (pagerState.currentPage == iteration) Color(0xFFFF8A80) else Color.Gray.copy(alpha = 0.5f)
                    Box(modifier = Modifier.padding(2.dp).clip(CircleShape).background(color).size(6.dp))
                }
            }
        }
    }
}

@Composable

private fun RandomizeGridItem(isLoading: Boolean, onClick: () -> Unit) {
    val dotOffsetMultiplier by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isLoading) 0f else 1f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 600),
        label = "dotOffset"
    )
    Box(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color(0xFF5A4444)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val dotColor = Color(0xFFFFCDD2)
        val dotSize = 12.dp
        val padding = 16.dp
        val offset = padding * dotOffsetMultiplier
        Box(modifier = Modifier.align(Alignment.Center).offset(x = -offset, y = -offset).size(dotSize).clip(CircleShape).background(dotColor))
        Box(modifier = Modifier.align(Alignment.Center).offset(x = offset, y = -offset).size(dotSize).clip(CircleShape).background(dotColor))
        Box(modifier = Modifier.align(Alignment.Center).size(dotSize).clip(CircleShape).background(dotColor))
        Box(modifier = Modifier.align(Alignment.Center).offset(x = -offset, y = offset).size(dotSize).clip(CircleShape).background(dotColor))
        Box(modifier = Modifier.align(Alignment.Center).offset(x = offset, y = offset).size(dotSize).clip(CircleShape).background(dotColor))
    }
}

@Composable

internal fun YtSongMenuBody(
    isDownloadedLocally: Boolean,
    isPinnedToSpeedDial: Boolean = false,
    showPinToSpeedDial: Boolean = true,
    showNotInterested: Boolean = true,
    onPlaylist: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    onPlayNext: () -> Unit,
    onDownloadToggle: () -> Unit,
    onStartRadio: () -> Unit,
    onGoToArtist: () -> Unit,
    onViewAlbum: (() -> Unit)? = null,
    onChooseVersion: (() -> Unit)? = null,
    onAddToSpotifyPlaylist: (() -> Unit)? = null,
    onPinToSpeedDial: () -> Unit,
    onReorderSpeedDial: (() -> Unit)? = null,
    onNotInterested: () -> Unit = {},
    isArtistBlocked: Boolean = false,
    onBlockArtist: (() -> Unit)? = null,
    isMetroGuest: Boolean = false,
    onSuggestToHost: () -> Unit = {},
    onExportToStorage: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PremiumMenuSquareButton(icon = Icons.Default.PlaylistAdd, text = "Playlist", modifier = Modifier.weight(1f), onClick = onPlaylist)
            PremiumMenuSquareButton(icon = Icons.Default.Share, text = "Share", modifier = Modifier.weight(1f), onClick = onShare)
            PremiumMenuSquareButton(icon = Icons.Default.Info, text = "Details", modifier = Modifier.weight(1f), onClick = onDetails)
        }
        if (isMetroGuest) {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                LytrixBottomSheetListItem(icon = Icons.Default.MusicNote, text = "Suggest to host", onClick = onSuggestToHost)
            }
        }
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            LytrixBottomSheetListItem(icon = Icons.Default.PlaylistPlay, text = "Play next", onClick = onPlayNext)
            LytrixBottomSheetListItem(
                icon = if (isDownloadedLocally) Icons.Default.Delete else Icons.Default.Download,
                text = if (isDownloadedLocally) "Remove from device" else "Download",
                onClick = onDownloadToggle
            )
            if (isDownloadedLocally && onExportToStorage != null) {
                LytrixBottomSheetListItem(
                    icon = Icons.Default.Download,
                    text = "Save to Storage 👑",
                    onClick = onExportToStorage
                )
            }
        }
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            LytrixBottomSheetListItem(icon = Icons.Default.Radio, text = "Start radio", onClick = onStartRadio)
            LytrixBottomSheetListItem(icon = Icons.Default.Person, text = "Go to Artist", onClick = onGoToArtist)
            if (onViewAlbum != null) {
                LytrixBottomSheetListItem(
                    icon = com.musicplayer.lytrix.ui.icons.LytrixIcons.Outlined.Album,
                    text = "View album",
                    onClick = onViewAlbum
                )
            }
            if (onChooseVersion != null) {
                LytrixBottomSheetListItem(
                    icon = Icons.Rounded.SwapHoriz,
                    text = "Choose YouTube version",
                    onClick = onChooseVersion
                )
            }
            if (onAddToSpotifyPlaylist != null) {
                LytrixBottomSheetListItem(
                    icon = compose.icons.TablerIcons.Playlist,
                    text = "Add to Spotify playlists",
                    onClick = onAddToSpotifyPlaylist
                )
            }
        }
        if (showPinToSpeedDial || showNotInterested || onBlockArtist != null) {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                if (showPinToSpeedDial) {
                    LytrixBottomSheetListItem(
                        icon = if (isPinnedToSpeedDial) Icons.Default.Close else Icons.Default.PushPin,
                        text = if (isPinnedToSpeedDial) "Unpin from Speed Dial" else "Pin to Speed Dial",
                        onClick = onPinToSpeedDial
                    )
                    if (isPinnedToSpeedDial && onReorderSpeedDial != null) {
                        LytrixBottomSheetListItem(
                            icon = Icons.Rounded.SwapVert,
                            text = "Reorder pinned Speed dial",
                            onClick = onReorderSpeedDial
                        )
                    }
                }
                if (showNotInterested) {
                    LytrixBottomSheetListItem(
                        icon = Icons.Default.Block,
                        text = "Not interested",
                        onClick = onNotInterested
                    )
                }
                if (onBlockArtist != null) {
                    LytrixBottomSheetListItem(
                        icon = Icons.Default.Block,
                        text = if (isArtistBlocked) "Unblock artist" else "Block artist",
                        onClick = onBlockArtist
                    )
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)

@Composable

internal fun YtSongDetailsSheet(song: JioSaavnSong, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val resolvedYtId = remember(song.id) {
        if (song.id.startsWith("spotify_")) {
            com.musicplayer.lytrix.spotify.SpotifyTrackResolver.getCurrentMatchId(context, song.id) ?: ""
        } else {
            song.id
        }
    }
    val detailsSong = remember(song.id, resolvedYtId) {
        val resolvedAlbum = song.albumName?.takeIf { it.isNotBlank() }
            ?: if (song.id.startsWith("spotify_")) {
                com.musicplayer.lytrix.spotify.SpotifyRepository.getCachedTrackAlbum(song.id, context)?.second ?: "Spotify"
            } else {
                "YouTube Music"
            }
        com.musicplayer.lytrix.model.Song(
            id = song.id.hashCode().toLong(),
            title = song.name,
            artist = song.artist,
            album = resolvedAlbum,
            duration = 0L,
            uriString = if (resolvedYtId.isNotBlank()) "https://www.youtube.com/watch?v=$resolvedYtId" else "",
            filePath = "ONLINE_LYTRIX",
            albumArtUriString = song.imageUrl,
            isVideo = false,
            hasLyrics = false,
            originalId = song.id
        )
    }
    com.musicplayer.lytrix.ui.component.LytrixFluidBottomSheet(
        onDismissRequest = onDismiss, 
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow, 
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        MeldDetailsScreen(song = detailsSong, accentColor = Color(0xFF00E676), onDismiss = onDismiss)
    }
}
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

@Composable
internal fun CommunityPlaylistSection(
    cards: List<PlayerViewModel.FeaturedPlaylistCard>,
    viewModel: PlayerViewModel,
    context: android.content.Context,
    onBgColor: Color,
    onCardClick: (PlayerViewModel.FeaturedPlaylistCard) -> Unit,
    onCardLongClick: (PlayerViewModel.FeaturedPlaylistCard) -> Unit,
    onSongClick: (PlayerViewModel.YtMusicTrack, PlayerViewModel.FeaturedPlaylistCard) -> Unit,
    onSongLongClick: (PlayerViewModel.YtMusicTrack) -> Unit,
    onSeeAllClick: (() -> Unit)? = null,
) {
    if (cards.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onSeeAllClick != null) Modifier.clickable { onSeeAllClick() } else Modifier
                )
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Trending community playlists",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TablerIcons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(cards) { card ->
                CommunityPlaylistCard(
                    card = card,
                    viewModel = viewModel,
                    context = context,
                    onBgColor = onBgColor,
                    onClick = { onCardClick(card) },
                    onLongClick = { onCardLongClick(card) },
                    onSongClick = { song -> onSongClick(song, card) },
                    onSongLongClick = { song -> onSongLongClick(song) }
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CommunityPlaylistCard(
    card: PlayerViewModel.FeaturedPlaylistCard,
    viewModel: PlayerViewModel,
    context: android.content.Context,
    onBgColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSongClick: (PlayerViewModel.YtMusicTrack) -> Unit,
    onSongLongClick: (PlayerViewModel.YtMusicTrack) -> Unit
) {
    val screenWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
    // Balanced YouTube Music card width: wide enough for readable titles while still peeking next card
    val cardWidth = (screenWidth * 0.87f).coerceIn(300.dp, 380.dp)
    val notInterestedSongIds by viewModel.notInterestedSongIds.collectAsState()
    val curPlayingSong by viewModel.currentSong.collectAsState()
    val isCurPlaying by viewModel.isPlaying.collectAsState()
    val visibleSongs = card.previewSongs.filterNot { notInterestedSongIds.contains(it.id) }.take(3)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.width(cardWidth)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Concept B header: larger cover + metadata + inline Play pill & Shuffle button
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            ) {
                coil.compose.AsyncImage(
                    model = card.thumbnailUrl.replace("w226-h226", "w320-h320"),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(92.dp).clip(RoundedCornerShape(14.dp))
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = card.title,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onLongClick,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (card.subtitle.isNotBlank()) {
                        Text(
                            text = card.subtitle,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                if (card.previewSongs.isNotEmpty()) {
                                    viewModel.playLytrixPlaylistWithAd(card.previewSongs, 0, context)
                                    Toast.makeText(context, "Playing playlist...", Toast.LENGTH_SHORT).show()
                                } else {
                                    onClick()
                                }
                            },
                            shape = RoundedCornerShape(100.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.height(36.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play",
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Play",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        FilledTonalIconButton(
                            onClick = {
                                if (card.previewSongs.isNotEmpty()) {
                                    viewModel.playLytrixPlaylistWithAd(card.previewSongs.shuffled(), 0, context)
                                    Toast.makeText(context, "Shuffling playlist...", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.size(36.dp),
                            colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (visibleSongs.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            }

            // Preview Songs (first 3 non-hidden songs)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                visibleSongs.forEach { song ->
                    val isThisSongActive = curPlayingSong != null && (
                        (song.id.isNotBlank() && (
                            curPlayingSong?.originalId == song.id ||
                                curPlayingSong?.id.toString() == song.id ||
                                curPlayingSong?.uriString?.contains(song.id) == true
                            )) ||
                            (curPlayingSong?.title.equals(song.title, ignoreCase = true) && curPlayingSong?.artist.equals(song.artist, ignoreCase = true))
                        )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = { onSongClick(song) },
                                onLongClick = { onSongLongClick(song) }
                            )
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))) {
                            coil.compose.AsyncImage(
                                model = song.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isThisSongActive) {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LytrixEqualizerWaves(
                                        isPlaying = isCurPlaying,
                                        barColor = MaterialTheme.colorScheme.primary,
                                        maxHeight = 16.dp,
                                        barWidth = 3.dp,
                                        spacing = 2.dp
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitleText = if (song.playCount.isNotBlank()) "${song.artist} • ${song.playCount}" else song.artist
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (song.explicit) {
                                    LytrixExplicitBadge(tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = subtitleText,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = { onSongLongClick(song) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HorizontalSaavnLiveSection(
    title: String,
    items: List<com.musicplayer.lytrix.saavn.SaavnCardItem>,
    onBgColor: Color,
    onItemClick: (com.musicplayer.lytrix.saavn.SaavnCardItem) -> Unit,
    onSongMoreClick: (JioSaavnSong) -> Unit,
) {
    if (items.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp)) {
        Text(
            text = title,
            color = onBgColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(items, key = { "${it.type.name}_${it.id}" }) { card ->
                val badgeText = when (card.type) {
                    com.musicplayer.lytrix.saavn.SaavnItemType.ALBUM -> "Album"
                    com.musicplayer.lytrix.saavn.SaavnItemType.PLAYLIST -> "Playlist"
                    com.musicplayer.lytrix.saavn.SaavnItemType.SONG -> null
                }
                Column(
                    modifier = Modifier
                        .width(148.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .combinedClickable(
                            onClick = { onItemClick(card) },
                            onLongClick = {
                                card.song?.let(onSongMoreClick)
                            }
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .size(148.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        AsyncImage(
                            model = card.imageUrl,
                            contentDescription = card.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (badgeText != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.68f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        } else if (card.song != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .clickable { onSongMoreClick(card.song) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = card.title,
                        color = onBgColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (card.subtitle.isNotBlank()) {
                        Text(
                            text = card.subtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
