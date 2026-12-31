package com.musicplayer.lytrix.ui

import com.musicplayer.lytrix.ui.screens.trash.PremiumTrashConfirmDialog

import com.musicplayer.lytrix.utils.AnalyticsManager

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import com.musicplayer.lytrix.utils.getString
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.request.videoFrameMillis
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.musicplayer.lytrix.model.Song
import androidx.compose.animation.core.*
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.grid.GridItemSpan
import kotlinx.coroutines.launch
// 🔥 আপনার বানানো ফাস্ট স্ক্রলার ইম্পোর্টের জন্য
import androidx.compose.foundation.lazy.rememberLazyListState

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SongsTabContent(
    filteredSongs: List<com.musicplayer.lytrix.model.Song>,
    currentSong: com.musicplayer.lytrix.model.Song?,
    isPlaying: Boolean,
    accentColor: Color,
    isLoading: Boolean = false,
    onSongClick: (com.musicplayer.lytrix.model.Song) -> Unit,
    onPlayAll: () -> Unit = { filteredSongs.firstOrNull()?.let(onSongClick) },
    onShuffleAll: () -> Unit = { filteredSongs.randomOrNull()?.let(onSongClick) },
    onRenameClick: (Long) -> Unit = {},
    onHideClick: (Set<Long>) -> Unit = {},
    onDeleteClick: (Set<Long>) -> Unit = {},
    onTrashedBySystem: (Set<Long>) -> Unit = onDeleteClick,
    onAddToPlaylistClick: (Set<Long>) -> Unit = {},
    onExploreOnline: (() -> Unit)? = null,
    currentTheme: String = "Solid Default",
    themeFont: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default,
    onRefresh: ((onComplete: () -> Unit) -> Unit) = { it() },
    headerContent: (@Composable () -> Unit)? = null
) {
    // 🔥 ফায়ারবেস অ্যানালিটিক্স - সংস ট্যাব ট্র্যাকিং
    androidx.compose.runtime.LaunchedEffect(Unit) {
        AnalyticsManager.logScreenView("Songs_Tab")
    }

    var selectedSongs by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val isSelectionMode by remember { derivedStateOf { selectedSongs.isNotEmpty() } }
    var showTrashConfirmForSongs by remember { mutableStateOf(false) }
    val context = LocalContext.current

    BackHandler(enabled = isSelectionMode) {
        selectedSongs = emptySet()
    }

    val handlePlayAudio: (com.musicplayer.lytrix.model.Song) -> Unit = { song ->
        onSongClick(song)
    }

    // 🔥 লিস্ট স্টেট অ্যাড করা হলো ফাস্ট স্ক্রলারের জন্য
    val listState = rememberLazyListState()
    val wrappedEligibleHistory by com.musicplayer.lytrix.ui.stats.WrappedHomeCardPrefs.hasEligibleHistoryFlow.collectAsState()
    var hasUserScrolledSongs by remember { mutableStateOf(false) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is androidx.compose.foundation.interaction.DragInteraction.Start) {
                hasUserScrolledSongs = true
            }
        }
    }
    LaunchedEffect(wrappedEligibleHistory) {
        if (wrappedEligibleHistory == true && !hasUserScrolledSongs) {
            listState.scrollToItem(0)
        }
    }
    var isRefreshing by remember { mutableStateOf(false) }
    val isVideoThemeActive = currentTheme != "Solid Default"

    Box(modifier = Modifier.fillMaxSize()) {
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                if (!isSelectionMode) {
                    isRefreshing = true
                    onRefresh {
                        isRefreshing = false
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLoading) {
                LytrixSongListShimmer()
            } else if (filteredSongs.isEmpty()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    headerContent?.invoke()
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        EmptyStateView(onExploreOnline = onExploreOnline)
                    }
                }
            } else {
                val gridViewSize = com.musicplayer.lytrix.ui.theme.LocalGridViewSize.current
                if (gridViewSize <= 1) {

                    // 🔥 ম্যাজিক: আপনার LazyColumn-কে PremiumFastScroller এর ভেতরে ঢুকিয়ে দেওয়া হয়েছে
                    PremiumFastScroller(
                        listState = listState,
                        accentColor = accentColor,
                        currentTheme = currentTheme
                    ) {
                        LazyColumn(
                            state = listState, // 🔥 স্টেট পাস করা হলো
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 148.dp, top = if (isSelectionMode) 68.dp else 0.dp)
                        ) {
                            if (headerContent != null) {
                                item(key = "songs_top_header_card") {
                                    headerContent()
                                }
                            }
                            if (!isSelectionMode) {
                                item(key = "songs_quick_actions") {
                                    SongsQuickActionHeader(
                                        songCount = filteredSongs.size,
                                        accentColor = accentColor,
                                        isVideoThemeActive = isVideoThemeActive,
                                        themeFont = themeFont,
                                        onPlayAll = onPlayAll,
                                        onShuffleAll = onShuffleAll,
                                    )
                                }
                            }
                            itemsIndexed(items = filteredSongs, key = { _, it -> it.id }) { _, song ->
                                val isCurrent = song.id == currentSong?.id
                                val isSelected = selectedSongs.contains(song.id)
                                SongCardItem(
                                    song = song, isActive = isCurrent, isPlaying = isCurrent && isPlaying, activeColor = accentColor,
                                    isSelectionMode = isSelectionMode, isSelected = isSelected, currentTheme = currentTheme, themeFont = themeFont,
                                    onLongClick = { selectedSongs = if (isSelected) selectedSongs - song.id else selectedSongs + song.id },
                                    onClick = {
                                        if (isSelectionMode) {
                                            selectedSongs = if (isSelected) selectedSongs - song.id else selectedSongs + song.id
                                        } else {
                                            handlePlayAudio(song)
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridViewSize),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = if (isSelectionMode) 68.dp else 0.dp,
                            bottom = 148.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (headerContent != null) {
                            item(key = "songs_top_header_card", span = { GridItemSpan(maxLineSpan) }) {
                                headerContent()
                            }
                        }
                        if (!isSelectionMode) {
                            item(key = "songs_quick_actions_grid", span = { GridItemSpan(maxLineSpan) }) {
                                SongsQuickActionHeader(
                                    songCount = filteredSongs.size,
                                    accentColor = accentColor,
                                    isVideoThemeActive = isVideoThemeActive,
                                    themeFont = themeFont,
                                    horizontalPadding = 2.dp,
                                    onPlayAll = onPlayAll,
                                    onShuffleAll = onShuffleAll,
                                )
                            }
                        }
                        items(count = filteredSongs.size, key = { index -> filteredSongs[index].id }) { index ->
                            val song = filteredSongs[index]
                            val isCurrent = song.id == currentSong?.id
                            val isSelected = selectedSongs.contains(song.id)
                            SongGridCardItem(
                                song = song, isActive = isCurrent, isPlaying = isCurrent && isPlaying, activeColor = accentColor,
                                isSelectionMode = isSelectionMode, isSelected = isSelected, currentTheme = currentTheme, themeFont = themeFont,
                                onLongClick = { selectedSongs = if (isSelected) selectedSongs - song.id else selectedSongs + song.id },
                                onClick = {
                                    if (isSelectionMode) {
                                        selectedSongs = if (isSelected) selectedSongs - song.id else selectedSongs + song.id
                                    } else {
                                        handlePlayAudio(song)
                                    }
                                }
                            )
                        }
                    }
                }
            }

        }
        androidx.compose.animation.AnimatedVisibility(
            visible = isSelectionMode,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)) + androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(250)) { -it },
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)) + androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(200)) { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            val allSelected = filteredSongs.isNotEmpty() && selectedSongs.size == filteredSongs.size
            com.musicplayer.lytrix.ui.component.FloatingSelectionBar(
                selectedCount = selectedSongs.size,
                onCloseClick = { selectedSongs = emptySet() },
                onRenameClick = if (selectedSongs.size == 1) {
                    { onRenameClick(selectedSongs.first()); selectedSongs = emptySet() }
                } else null,
                onHideClick = { onHideClick(selectedSongs); selectedSongs = emptySet() },
                onDeleteClick = { showTrashConfirmForSongs = true },
                onShareClick = {
                    val uriList = filteredSongs.filter { selectedSongs.contains(it.id) }.map { android.net.Uri.parse(it.uriString) }
                    if (uriList.isNotEmpty()) {
                        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            type = "audio/*"
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uriList))
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Songs"))
                    }
                    selectedSongs = emptySet()
                },
                onAddToPlaylistClick = { onAddToPlaylistClick(selectedSongs); selectedSongs = emptySet() },
                isAllSelected = allSelected,
                onSelectAllClick = {
                    selectedSongs = if (allSelected) emptySet() else filteredSongs.map { it.id }.toSet()
                }
            )
        }
    }

    if (showTrashConfirmForSongs) {
        val uris = remember(selectedSongs, filteredSongs) {
            filteredSongs.filter { selectedSongs.contains(it.id) }.map { android.net.Uri.parse(it.uriString) }
        }
        PremiumTrashConfirmDialog(
            uris = uris,
            onConfirm = { onDeleteClick(selectedSongs); selectedSongs = emptySet() },
            onTrashedBySystem = { onTrashedBySystem(selectedSongs); selectedSongs = emptySet() },
            onDismiss = { showTrashConfirmForSongs = false }
        )
    }
}

@Composable
private fun SongsQuickActionHeader(
    songCount: Int,
    accentColor: Color,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
) {
    val countColor = if (isVideoThemeActive) {
        Color.White.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val secondaryBg = if (isVideoThemeActive) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val secondaryContent = if (isVideoThemeActive) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val primaryBg = if (isVideoThemeActive) {
        accentColor.copy(alpha = 0.28f)
    } else {
        accentColor.copy(alpha = 0.16f)
    }
    val primaryContent = if (isVideoThemeActive) Color.White else accentColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, top = 0.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (songCount == 1) "1 song" else "$songCount songs",
            fontFamily = themeFont,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = countColor,
            modifier = Modifier.weight(1f),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onPlayAll,
                shape = RoundedCornerShape(12.dp),
                color = primaryBg,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play all",
                        tint = primaryContent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Play",
                        fontFamily = themeFont,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryContent,
                    )
                }
            }

            Surface(
                onClick = onShuffleAll,
                shape = RoundedCornerShape(12.dp),
                color = secondaryBg,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle all",
                        tint = secondaryContent,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "Shuffle",
                        fontFamily = themeFont,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryContent,
                    )
                }
            }
        }
    }
}

internal fun formatSongDuration(durationMs: Long): String {
    if (durationMs <= 0L) return ""
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
    }
}
@Composable
fun EmptyStateView(
    onExploreOnline: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.MusicNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.18f),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            "No Tracks Found",
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (onExploreOnline != null) {
            Spacer(modifier = Modifier.height(22.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Stream Online Music",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Play songs from YouTube, Spotify, JioSaavn & Radio without downloading files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onExploreOnline,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Explore Online",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SongCardItem(
    song: Song,
    isActive: Boolean,
    isPlaying: Boolean,
    activeColor: Color,
    playCountText: String? = null,
    showDragHandle: Boolean = false,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    currentTheme: String = "Solid Default",
    themeFont: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default,
    onRefresh: ((onComplete: () -> Unit) -> Unit) = { it() }
) {
    val isVideoThemeActive = currentTheme != "Solid Default"

    val themeColors = when (currentTheme) {
        "Cyber City" -> listOf(Color(0xFF9D4EDD), Color(0xFF00F2FE))
        "Campside Rain" -> listOf(Color(0xFF10B981), Color(0xFFA5D6A7))
        "Cat Rain" -> listOf(Color(0xFF3B82F6), Color(0xFF87CEEB))
        "Cartoon Walk" -> listOf(Color(0xFFF59E0B), Color(0xFFFFD700))
        "Summer Home" -> listOf(Color(0xFF00E5FF), Color(0xFF84FFFF))
        "Summer Village" -> listOf(Color(0xFF00E676), Color(0xFF69F0AE))
        "Snowy Home" -> listOf(Color(0xFF00BFFF), Color(0xFFE0FFFF))
        else -> listOf(activeColor, activeColor.copy(alpha = 0.5f))
    }

    // Only animate when this exact row is active on a live video theme — zero idle animation cost
    val animatedVideoBrush: Brush? = if (isActive && isVideoThemeActive && !isSelected) {
        val infiniteTransition = rememberInfiniteTransition(label = "glow_anim_card")
        val gradientOffset by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
            label = "gradient_offset_card"
        )
        Brush.linearGradient(
            colors = listOf(themeColors[0].copy(alpha = 0.28f), themeColors[1].copy(alpha = 0.16f)),
            start = androidx.compose.ui.geometry.Offset(gradientOffset, 0f),
            end = androidx.compose.ui.geometry.Offset(gradientOffset + 450f, 300f)
        )
    } else null

    val defaultPanelColor = Color.Transparent
    val activePanelColor = if (isVideoThemeActive) themeColors[0].copy(alpha = 0.24f) else activeColor.copy(alpha = 0.14f)
    val selectedPanelColor = activeColor.copy(alpha = 0.18f)

    val cardBgColor by animateColorAsState(
        targetValue = when {
            isSelected -> selectedPanelColor
            isActive -> activePanelColor
            else -> defaultPanelColor
        },
        animationSpec = tween(250),
        label = "song_card_bg"
    )

    val defaultTextColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val animatedText by animateColorAsState(
        targetValue = when {
            isSelected -> activeColor
            isActive -> if (isVideoThemeActive) themeColors[0] else activeColor
            else -> defaultTextColor
        },
        animationSpec = tween(250),
        label = "song_card_text"
    )

    val context = LocalContext.current

    val artData = rememberLibraryCoverArt(context, song)
    val imageRequest = remember(artData, song.uriString) {
        val dataToLoad = artData ?: song.uriString
        val reqBuilder = ImageRequest.Builder(context)
            .data(dataToLoad)
            .crossfade(true)
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .diskCachePolicy(coil.request.CachePolicy.ENABLED)

        if ((artData == null || dataToLoad is String) && song.isVideo) {
            reqBuilder.videoFrameMillis(1000)
        }
        reqBuilder.build()
    }
    val durationLabel = remember(song.duration) { formatSongDuration(song.duration) }
    val bgModifier = if (animatedVideoBrush != null) {
        Modifier.background(animatedVideoBrush)
    } else {
        Modifier.background(cardBgColor)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(bgModifier)
            .bouncePress()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelectionMode) {
            val isLightAccent = (activeColor.red * 0.299f + activeColor.green * 0.587f + activeColor.blue * 0.114f) > 0.5f
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) activeColor
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = if (isLightAccent) Color.Black else Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
        }

        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(22.dp)
            )
            AsyncImage(
                model = imageRequest,
                contentDescription = "Cover",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    LytrixEqualizerWaves(isPlaying = isPlaying, barColor = if (isVideoThemeActive) themeColors[0] else activeColor, maxHeight = 20.dp, barWidth = 3.5.dp, spacing = 2.5.dp)
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontFamily = themeFont,
                fontSize = 15.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = animatedText,
                maxLines = if (com.musicplayer.lytrix.ui.theme.LocalAppearanceSettings.current.multilineSongTitles) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (song.hasLyrics) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isVideoThemeActive) themeColors[0].copy(alpha = 0.22f) else activeColor.copy(alpha = 0.16f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text("LYRICS", fontFamily = themeFont, fontSize = 8.sp, color = if (isVideoThemeActive) themeColors[0] else activeColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                if (song.artist == "Music Video" || song.album == "Video") {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isVideoThemeActive) themeColors[0].copy(alpha = 0.22f) else activeColor.copy(alpha = 0.16f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text("MV", fontFamily = themeFont, fontSize = 8.sp, color = if (isVideoThemeActive) themeColors[0] else activeColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = playCountText ?: song.artist,
                    fontFamily = themeFont,
                    fontSize = 13.sp,
                    color = if (isActive) (if (isVideoThemeActive) themeColors[0].copy(alpha = 0.85f) else activeColor.copy(alpha = 0.85f)) else defaultTextColor.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (showDragHandle) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.DragHandle,
                contentDescription = "Drag to reorder",
                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                modifier = Modifier.padding(8.dp)
            )
        } else if (durationLabel.isNotEmpty()) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = durationLabel,
                fontFamily = themeFont,
                fontSize = 12.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isActive) (if (isVideoThemeActive) themeColors[0] else activeColor) else defaultTextColor.copy(alpha = 0.52f),
                maxLines = 1,
                modifier = Modifier.padding(end = 2.dp)
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SongGridCardItem(
    song: Song,
    isActive: Boolean,
    isPlaying: Boolean,
    activeColor: Color,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    currentTheme: String = "Solid Default",
    themeFont: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default,
    onRefresh: ((onComplete: () -> Unit) -> Unit) = { it() }
) {
    val isVideoThemeActive = currentTheme != "Solid Default"

    val themeColors = when (currentTheme) {
        "Cyber City" -> listOf(Color(0xFF9D4EDD), Color(0xFF00F2FE))
        "Campside Rain" -> listOf(Color(0xFF10B981), Color(0xFFA5D6A7))
        "Cat Rain" -> listOf(Color(0xFF3B82F6), Color(0xFF87CEEB))
        "Cartoon Walk" -> listOf(Color(0xFFF59E0B), Color(0xFFFFD700))
        "Summer Home" -> listOf(Color(0xFF00E5FF), Color(0xFF84FFFF))
        "Summer Village" -> listOf(Color(0xFF00E676), Color(0xFF69F0AE))
        "Snowy Home" -> listOf(Color(0xFF00BFFF), Color(0xFFE0FFFF))
        else -> listOf(activeColor, activeColor.copy(alpha = 0.5f))
    }

    // Only animate when this exact grid card is active on a live video theme
    val animatedVideoBrush: Brush? = if (isActive && isVideoThemeActive && !isSelected) {
        val infiniteTransition = rememberInfiniteTransition(label = "glow_anim_grid")
        val gradientOffset by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
            label = "gradient_offset_grid"
        )
        Brush.linearGradient(
            colors = listOf(themeColors[0].copy(alpha = 0.28f), themeColors[1].copy(alpha = 0.16f)),
            start = androidx.compose.ui.geometry.Offset(gradientOffset, 0f),
            end = androidx.compose.ui.geometry.Offset(gradientOffset + 450f, 300f)
        )
    } else null

    val defaultPanelColor = Color.Transparent
    val activePanelColor = if (isVideoThemeActive) themeColors[0].copy(alpha = 0.24f) else activeColor.copy(alpha = 0.14f)
    val selectedPanelColor = activeColor.copy(alpha = 0.18f)

    val cardBgColor by animateColorAsState(
        targetValue = when {
            isSelected -> selectedPanelColor
            isActive -> activePanelColor
            else -> defaultPanelColor
        },
        animationSpec = tween(250),
        label = "song_grid_bg"
    )

    val defaultTextColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val animatedText by animateColorAsState(
        targetValue = when {
            isSelected -> activeColor
            isActive -> if (isVideoThemeActive) themeColors[0] else activeColor
            else -> defaultTextColor
        },
        animationSpec = tween(250),
        label = "song_grid_text"
    )

    val context = LocalContext.current

    val artData = rememberLibraryCoverArt(context, song)
    val imageRequest = remember(artData, song.uriString) {
        val dataToLoad = artData ?: song.uriString
        val reqBuilder = ImageRequest.Builder(context)
            .data(dataToLoad)
            .crossfade(true)
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .diskCachePolicy(coil.request.CachePolicy.ENABLED)

        if ((artData == null || dataToLoad is String) && song.isVideo) {
            reqBuilder.videoFrameMillis(1000)
        }
        reqBuilder.build()
    }
    val durationLabel = remember(song.duration) { formatSongDuration(song.duration) }
    val bgModifier = if (animatedVideoBrush != null) {
        Modifier.background(animatedVideoBrush)
    } else {
        Modifier.background(cardBgColor)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .then(bgModifier)
            .bouncePress()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(32.dp)
            )
            AsyncImage(
                model = imageRequest,
                contentDescription = "Cover",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isSelectionMode) {
                val isLightAccent = (activeColor.red * 0.299f + activeColor.green * 0.587f + activeColor.blue * 0.114f) > 0.5f
                Box(
                    modifier = Modifier
                        .padding(8.dp)
                        .size(24.dp)
                        .align(Alignment.TopStart)
                        .clip(CircleShape)
                        .background(if (isSelected) activeColor else Color.Black.copy(alpha = 0.48f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = if (isLightAccent) Color.Black else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            if (durationLabel.isNotEmpty() && !isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = durationLabel,
                        fontFamily = themeFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    LytrixEqualizerWaves(isPlaying = isPlaying, barColor = if (isVideoThemeActive) themeColors[0] else activeColor, maxHeight = 20.dp, barWidth = 3.5.dp, spacing = 2.5.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = song.title,
            fontFamily = themeFont,
            fontSize = 14.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = animatedText,
            maxLines = if (com.musicplayer.lytrix.ui.theme.LocalAppearanceSettings.current.multilineSongTitles) 2 else 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (song.artist == "Music Video" || song.album == "Video") {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isVideoThemeActive) themeColors[0].copy(alpha = 0.22f) else activeColor.copy(alpha = 0.16f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text("MV", fontFamily = themeFont, fontSize = 8.sp, color = if (isVideoThemeActive) themeColors[0] else activeColor, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = song.artist,
                fontFamily = themeFont,
                fontSize = 12.sp,
                color = if (isActive) (if (isVideoThemeActive) themeColors[0].copy(alpha = 0.85f) else activeColor.copy(alpha = 0.85f)) else defaultTextColor.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EqVisualizer(accentColor: Color) {
    Row(
        modifier = Modifier.height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "eq")
        repeat(3) { index ->
            androidx.compose.runtime.key(index) {
                val heightMultiplier by infiniteTransition.animateFloat(
                    initialValue = 0.2f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(
                            durationMillis = 400 + (index * 150),
                            easing = FastOutSlowInEasing
                        ),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "eq_bar_$index"
                )
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleY = heightMultiplier
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                        }
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlaylistsTabContent(
    favoriteCount: Int,
    recentCount: Int,
    mostPlayedCount: Int,
    playlists: List<com.musicplayer.lytrix.db.PlaylistEntity>,
    accentColor: Color,
    likedVisible: Boolean = true,
    recentVisible: Boolean = true,
    mostPlayedVisible: Boolean = true,
    onLikedSongsClick: () -> Unit,
    onRecentSongsClick: () -> Unit,
    onMostPlayedClick: () -> Unit,
    onCustomPlaylistClick: (Long) -> Unit,
    onDeleteCustomPlaylist: (Long) -> Unit,
    onRenameCustomPlaylist: (Long, String) -> Unit = { _, _ -> },
    onAddNewClick: () -> Unit,
    allSongs: List<Song> = emptyList(),
    playlistSongIdsMap: Map<Long, List<Long>> = emptyMap(),
    currentTheme: String = "Solid Default",
    themeFont: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default,
) {
    LaunchedEffect(Unit) { AnalyticsManager.logScreenView("Playlists_Tab") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isVideoThemeActive = currentTheme != "Solid Default"
    val localCovers by com.musicplayer.lytrix.utils.LocalPlaylistCoverStore.observeCovers(context).collectAsState()
    val songsById = remember(allSongs) { allSongs.associateBy { it.id } }

    var optionsPlaylist by remember { mutableStateOf<com.musicplayer.lytrix.db.PlaylistEntity?>(null) }
    var playlistToDelete by remember { mutableStateOf<com.musicplayer.lytrix.db.PlaylistEntity?>(null) }
    var playlistToRename by remember { mutableStateOf<com.musicplayer.lytrix.db.PlaylistEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var pendingCoverPlaylistId by remember { mutableStateOf<Long?>(null) }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        val targetId = pendingCoverPlaylistId
        pendingCoverPlaylistId = null
        if (uri != null && targetId != null) {
            scope.launch {
                val saved = com.musicplayer.lytrix.utils.LocalPlaylistCoverStore.saveCoverFromUri(context, targetId, uri)
                android.widget.Toast.makeText(
                    context,
                    if (saved) "Playlist cover updated" else "Could not update cover",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    if (playlistToDelete != null) {
        val target = playlistToDelete!!
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = { Text(getString("delete_playlist_title"), fontFamily = themeFont, fontWeight = FontWeight.Bold) },
            text = { Text(getString("delete_playlist_text"), fontFamily = themeFont) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCustomPlaylist(target.id)
                        playlistToDelete = null
                    }
                ) {
                    Text(getString("delete"), color = MaterialTheme.colorScheme.error, fontFamily = themeFont)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) {
                    Text(getString("cancel"), fontFamily = themeFont)
                }
            }
        )
    }

    if (playlistToRename != null) {
        val target = playlistToRename!!
        AlertDialog(
            onDismissRequest = { playlistToRename = null },
            title = { Text("Rename playlist", fontFamily = themeFont, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Playlist name", fontFamily = themeFont) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameText.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameCustomPlaylist(target.id, trimmed)
                        }
                        playlistToRename = null
                    }
                ) {
                    Text("Save", fontFamily = themeFont)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToRename = null }) {
                    Text(getString("cancel"), fontFamily = themeFont)
                }
            }
        )
    }

    if (optionsPlaylist != null) {
        val pl = optionsPlaylist!!
        val hasCustomCover = !localCovers[pl.id].isNullOrBlank()
        com.musicplayer.lytrix.ui.component.LytrixFluidBottomSheet(
            onDismissRequest = { optionsPlaylist = null },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp)
            ) {
                Text(
                    text = pl.name,
                    fontFamily = themeFont,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                )
                PlaylistOptionSheetRow(
                    icon = Icons.Rounded.Image,
                    label = "Change cover",
                    themeFont = themeFont,
                    onClick = {
                        optionsPlaylist = null
                        pendingCoverPlaylistId = pl.id
                        coverPickerLauncher.launch("image/*")
                    }
                )
                if (hasCustomCover) {
                    PlaylistOptionSheetRow(
                        icon = Icons.Rounded.HideImage,
                        label = "Remove cover",
                        themeFont = themeFont,
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            optionsPlaylist = null
                            com.musicplayer.lytrix.utils.LocalPlaylistCoverStore.removeCover(context, pl.id)
                            android.widget.Toast.makeText(context, "Custom cover removed", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    )
                }
                PlaylistOptionSheetRow(
                    icon = Icons.Rounded.DriveFileRenameOutline,
                    label = "Rename playlist",
                    themeFont = themeFont,
                    onClick = {
                        optionsPlaylist = null
                        renameText = pl.name
                        playlistToRename = pl
                    }
                )
                PlaylistOptionSheetRow(
                    icon = Icons.Rounded.Delete,
                    label = getString("delete"),
                    themeFont = themeFont,
                    tint = MaterialTheme.colorScheme.error,
                    onClick = {
                        optionsPlaylist = null
                        playlistToDelete = pl
                    }
                )
            }
        }
    }

    val totalCount = (if (likedVisible) 1 else 0) +
        (if (recentVisible) 1 else 0) +
        (if (mostPlayedVisible) 1 else 0) +
        playlists.size
    val gridViewSize = com.musicplayer.lytrix.ui.theme.LocalGridViewSize.current

    if (gridViewSize <= 1) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 0.dp, bottom = 148.dp)
        ) {
            item(key = "playlists_top_bar") {
                PlaylistsTopActionBar(
                    totalCount = totalCount,
                    accentColor = accentColor,
                    isVideoThemeActive = isVideoThemeActive,
                    themeFont = themeFont,
                    onAddNewClick = onAddNewClick,
                )
            }

            if (likedVisible) {
                item(key = "smart_liked") {
                    SmartPlaylistListRow(
                        title = getString("liked_songs"),
                        count = favoriteCount,
                        gradientColors = listOf(Color(0xFFFF4D6D), Color(0xFFB91C1C)),
                        icon = Icons.Rounded.Favorite,
                        isVideoThemeActive = isVideoThemeActive,
                        themeFont = themeFont,
                        onClick = onLikedSongsClick
                    )
                }
            }
            if (recentVisible) {
                item(key = "smart_recent") {
                    SmartPlaylistListRow(
                        title = getString("recently_played"),
                        count = recentCount,
                        gradientColors = listOf(Color(0xFF3B82F6), Color(0xFF3730A3)),
                        icon = Icons.Rounded.History,
                        isVideoThemeActive = isVideoThemeActive,
                        themeFont = themeFont,
                        onClick = onRecentSongsClick
                    )
                }
            }
            if (mostPlayedVisible) {
                item(key = "smart_most_played") {
                    SmartPlaylistListRow(
                        title = getString("most_played"),
                        count = mostPlayedCount,
                        gradientColors = listOf(Color(0xFF10B981), Color(0xFF0F766E)),
                        icon = Icons.Rounded.Leaderboard,
                        isVideoThemeActive = isVideoThemeActive,
                        themeFont = themeFont,
                        onClick = onMostPlayedClick
                    )
                }
            }

            if (playlists.isNotEmpty()) {
                item(key = "playlists_custom_divider_label") {
                    Text(
                        text = "Your playlists",
                        fontFamily = themeFont,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isVideoThemeActive) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
                    )
                }
            }

            items(count = playlists.size, key = { index -> playlists[index].id }) { index ->
                val pl = playlists[index]
                val plSongs = remember(pl.id, playlistSongIdsMap, songsById) {
                    playlistSongIdsMap[pl.id].orEmpty().mapNotNull { songsById[it] }
                }
                val coverFile = remember(pl.id, localCovers) {
                    localCovers[pl.id]?.let { java.io.File(it) }?.takeIf { it.exists() && it.length() > 0L }
                }
                CustomPlaylistListRow(
                    title = pl.name,
                    songCount = pl.songCount,
                    songs = plSongs,
                    customCoverFile = coverFile,
                    isVideoThemeActive = isVideoThemeActive,
                    themeFont = themeFont,
                    onClick = { onCustomPlaylistClick(pl.id) },
                    onMoreClick = { optionsPlaylist = pl }
                )
            }
        }
    } else {
        val cols = gridViewSize.coerceIn(2, 4)
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 0.dp, bottom = 148.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "playlists_top_bar_grid", span = { GridItemSpan(cols) }) {
                PlaylistsTopActionBar(
                    totalCount = totalCount,
                    accentColor = accentColor,
                    isVideoThemeActive = isVideoThemeActive,
                    themeFont = themeFont,
                    horizontalPadding = 2.dp,
                    onAddNewClick = onAddNewClick,
                )
            }

            if (likedVisible) {
                item(key = "smart_liked_grid") {
                    SmartPlaylistGridCard(
                        title = getString("liked_songs"),
                        count = favoriteCount,
                        gradientColors = listOf(Color(0xFFFF4D6D), Color(0xFFB91C1C)),
                        icon = Icons.Rounded.Favorite,
                        isVideoThemeActive = isVideoThemeActive,
                        themeFont = themeFont,
                        onClick = onLikedSongsClick
                    )
                }
            }
            if (recentVisible) {
                item(key = "smart_recent_grid") {
                    SmartPlaylistGridCard(
                        title = getString("recently_played"),
                        count = recentCount,
                        gradientColors = listOf(Color(0xFF3B82F6), Color(0xFF3730A3)),
                        icon = Icons.Rounded.History,
                        isVideoThemeActive = isVideoThemeActive,
                        themeFont = themeFont,
                        onClick = onRecentSongsClick
                    )
                }
            }
            if (mostPlayedVisible) {
                item(key = "smart_most_played_grid") {
                    SmartPlaylistGridCard(
                        title = getString("most_played"),
                        count = mostPlayedCount,
                        gradientColors = listOf(Color(0xFF10B981), Color(0xFF0F766E)),
                        icon = Icons.Rounded.Leaderboard,
                        isVideoThemeActive = isVideoThemeActive,
                        themeFont = themeFont,
                        onClick = onMostPlayedClick
                    )
                }
            }

            items(count = playlists.size, key = { index -> playlists[index].id }) { index ->
                val pl = playlists[index]
                val plSongs = remember(pl.id, playlistSongIdsMap, songsById) {
                    playlistSongIdsMap[pl.id].orEmpty().mapNotNull { songsById[it] }
                }
                val coverFile = remember(pl.id, localCovers) {
                    localCovers[pl.id]?.let { java.io.File(it) }?.takeIf { it.exists() && it.length() > 0L }
                }
                CustomPlaylistGridCard(
                    title = pl.name,
                    songCount = pl.songCount,
                    songs = plSongs,
                    customCoverFile = coverFile,
                    isVideoThemeActive = isVideoThemeActive,
                    themeFont = themeFont,
                    onClick = { onCustomPlaylistClick(pl.id) },
                    onLongClick = { optionsPlaylist = pl }
                )
            }
        }
    }
}

@Composable
private fun PlaylistsTopActionBar(
    totalCount: Int,
    accentColor: Color,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
    onAddNewClick: () -> Unit,
) {
    val countColor = if (isVideoThemeActive) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val pillBg = if (isVideoThemeActive) accentColor.copy(alpha = 0.28f) else accentColor.copy(alpha = 0.16f)
    val pillContent = if (isVideoThemeActive) Color.White else accentColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, top = 0.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (totalCount == 1) "1 playlist" else "$totalCount playlists",
            fontFamily = themeFont,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = countColor,
            modifier = Modifier.weight(1f)
        )
        Surface(
            onClick = onAddNewClick,
            shape = RoundedCornerShape(12.dp),
            color = pillBg
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New playlist",
                    tint = pillContent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = getString("add_new"),
                    fontFamily = themeFont,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = pillContent
                )
            }
        }
    }
}

@Composable
private fun SmartPlaylistListRow(
    title: String,
    count: Int,
    gradientColors: List<Color>,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
) {
    val titleColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isVideoThemeActive) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant
    val countText = if (count == 1) "1 song" else "$count songs"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .bouncePress()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(gradientColors)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = themeFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = countText,
                fontFamily = themeFont,
                fontSize = 13.sp,
                color = subColor,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = subColor.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CustomPlaylistListRow(
    title: String,
    songCount: Int,
    songs: List<Song>,
    customCoverFile: java.io.File?,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val titleColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isVideoThemeActive) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant
    val countText = if (songCount == 1) "1 song" else "$songCount songs"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .bouncePress()
            .combinedClickable(onClick = onClick, onLongClick = onMoreClick)
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CustomPlaylistCoverBox(
            songs = songs,
            customCoverFile = customCoverFile,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = themeFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = countText,
                fontFamily = themeFont,
                fontSize = 13.sp,
                color = subColor,
                maxLines = 1
            )
        }
        IconButton(onClick = onMoreClick, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Playlist options",
                tint = subColor.copy(alpha = 0.7f),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun SmartPlaylistGridCard(
    title: String,
    count: Int,
    gradientColors: List<Color>,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
) {
    val titleColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isVideoThemeActive) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .bouncePress()
            .clickable(onClick = onClick)
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(gradientColors)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(44.dp)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.48f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$count",
                    fontFamily = themeFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            fontFamily = themeFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (count == 1) "1 song" else "$count songs",
            fontFamily = themeFont,
            fontSize = 12.sp,
            color = subColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CustomPlaylistGridCard(
    title: String,
    songCount: Int,
    songs: List<Song>,
    customCoverFile: java.io.File?,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val titleColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isVideoThemeActive) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .bouncePress()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
        ) {
            CustomPlaylistCoverBox(
                songs = songs,
                customCoverFile = customCoverFile,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$songCount",
                    fontFamily = themeFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            fontFamily = themeFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (songCount == 1) "1 song" else "$songCount songs",
            fontFamily = themeFont,
            fontSize = 12.sp,
            color = subColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun CustomPlaylistCoverBox(
    songs: List<Song>,
    customCoverFile: java.io.File?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    when {
        customCoverFile != null -> {
            AsyncImage(
                model = ImageRequest.Builder(context).data(customCoverFile).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
        }
        songs.size >= 4 -> {
            com.musicplayer.lytrix.ui.screens.playlist.PlaylistCollageArt(
                songs = remember(songs) { songs.take(4) },
                modifier = modifier
            )
        }
        songs.isNotEmpty() -> {
            val firstSong = songs.first()
            val artData = rememberLibraryCoverArt(context, firstSong)
            val req = remember(artData, firstSong.uriString) {
                val dataToLoad = artData ?: firstSong.uriString
                ImageRequest.Builder(context)
                    .data(dataToLoad)
                    .crossfade(true)
                    .apply { if ((artData == null || dataToLoad is String) && firstSong.isVideo) videoFrameMillis(1000) }
                    .build()
            }
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                    modifier = Modifier.size(26.dp)
                )
                AsyncImage(
                    model = req,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        else -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun PlaylistOptionSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            fontFamily = themeFont,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AlbumsTabContent(
    albums: List<Pair<String, List<com.musicplayer.lytrix.model.Song>>>,
    onAlbumClick: (String) -> Unit = {},
    currentTheme: String = "Solid Default",
    themeFont: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default,
    onRefresh: ((onComplete: () -> Unit) -> Unit) = { it() }
) {
    LaunchedEffect(Unit) { AnalyticsManager.logScreenView("Albums_Tab") }

    val listState = rememberLazyListState()
    var isRefreshing by remember { mutableStateOf(false) }
    val isVideoThemeActive = currentTheme != "Solid Default"

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            onRefresh { isRefreshing = false }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        if (albums.isEmpty()) {
            EmptyStateView()
        } else {
            val gridViewSize = com.musicplayer.lytrix.ui.theme.LocalGridViewSize.current
            if (gridViewSize <= 1) {
                PremiumFastScroller(
                    listState = listState,
                    accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current,
                    currentTheme = currentTheme
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 0.dp, bottom = 148.dp)
                    ) {
                        item(key = "albums_count_header") {
                            LibrarySectionCountHeader(
                                label = if (albums.size == 1) "1 album" else "${albums.size} albums",
                                isVideoThemeActive = isVideoThemeActive,
                                themeFont = themeFont,
                            )
                        }
                        itemsIndexed(items = albums, key = { _, it -> it.first }) { _, (albumName, songs) ->
                            AlbumListRow(
                                albumName = albumName,
                                songs = songs,
                                isVideoThemeActive = isVideoThemeActive,
                                themeFont = themeFont,
                                onClick = { onAlbumClick(albumName) }
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridViewSize),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 0.dp, bottom = 148.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "albums_count_header_grid", span = { GridItemSpan(maxLineSpan) }) {
                        LibrarySectionCountHeader(
                            label = if (albums.size == 1) "1 album" else "${albums.size} albums",
                            isVideoThemeActive = isVideoThemeActive,
                            themeFont = themeFont,
                            horizontalPadding = 2.dp,
                        )
                    }
                    items(count = albums.size, key = { index -> albums[index].first }) { index ->
                        val (albumName, songs) = albums[index]
                        AlbumGridCard(
                            albumName = albumName,
                            songs = songs,
                            isVideoThemeActive = isVideoThemeActive,
                            themeFont = themeFont,
                            onClick = { onAlbumClick(albumName) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ArtistsTabContent(
    artists: List<Pair<String, List<com.musicplayer.lytrix.model.Song>>>,
    onArtistClick: (String) -> Unit = {},
    currentTheme: String = "Solid Default",
    themeFont: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default,
    onRefresh: ((onComplete: () -> Unit) -> Unit) = { it() }
) {
    LaunchedEffect(Unit) { AnalyticsManager.logScreenView("Artists_Tab") }

    val listState = rememberLazyListState()
    var isRefreshing by remember { mutableStateOf(false) }
    val isVideoThemeActive = currentTheme != "Solid Default"

    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            onRefresh { isRefreshing = false }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        if (artists.isEmpty()) {
            EmptyStateView()
        } else {
            val gridViewSize = com.musicplayer.lytrix.ui.theme.LocalGridViewSize.current
            if (gridViewSize <= 1) {
                PremiumFastScroller(
                    listState = listState,
                    accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current,
                    currentTheme = currentTheme
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 0.dp, bottom = 148.dp)
                    ) {
                        item(key = "artists_count_header") {
                            LibrarySectionCountHeader(
                                label = if (artists.size == 1) "1 artist" else "${artists.size} artists",
                                isVideoThemeActive = isVideoThemeActive,
                                themeFont = themeFont,
                            )
                        }
                        itemsIndexed(items = artists, key = { _, it -> it.first }) { _, (artistName, songs) ->
                            ArtistListRow(
                                artistName = artistName,
                                songs = songs,
                                isVideoThemeActive = isVideoThemeActive,
                                themeFont = themeFont,
                                onClick = { onArtistClick(artistName) }
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridViewSize),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 0.dp, bottom = 148.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "artists_count_header_grid", span = { GridItemSpan(maxLineSpan) }) {
                        LibrarySectionCountHeader(
                            label = if (artists.size == 1) "1 artist" else "${artists.size} artists",
                            isVideoThemeActive = isVideoThemeActive,
                            themeFont = themeFont,
                            horizontalPadding = 2.dp,
                        )
                    }
                    items(count = artists.size, key = { index -> artists[index].first }) { index ->
                        val (artistName, songs) = artists[index]
                        ArtistGridCard(
                            artistName = artistName,
                            songs = songs,
                            isVideoThemeActive = isVideoThemeActive,
                            themeFont = themeFont,
                            onClick = { onArtistClick(artistName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibrarySectionCountHeader(
    label: String,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
) {
    val textColor = if (isVideoThemeActive) {
        Color.White.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = label,
        fontFamily = themeFont,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = textColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = horizontalPadding, end = horizontalPadding, top = 2.dp, bottom = 6.dp)
    )
}

@Composable
private fun AlbumListRow(
    albumName: String,
    songs: List<Song>,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val firstSong = remember(songs) { songs.firstOrNull() }
    val artData = rememberLibraryCoverArt(context, firstSong)
    val imageRequest = remember(artData, firstSong?.uriString) {
        firstSong?.let { s ->
            val dataToLoad = artData ?: s.uriString
            ImageRequest.Builder(context)
                .data(dataToLoad)
                .crossfade(true)
                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                .apply { if ((artData == null || dataToLoad is String) && s.isVideo) videoFrameMillis(1000) }
                .build()
        }
    }
    val artistSummary = remember(songs) {
        com.musicplayer.lytrix.utils.MediaFileOps.resolveAlbumArtistSummary(songs.map { it.artist })
    }
    val totalDur = remember(songs) {
        com.musicplayer.lytrix.utils.MediaFileOps.formatTotalDuration(songs.sumOf { it.duration.coerceAtLeast(0L) })
    }
    val titleColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isVideoThemeActive) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant
    val trackWord = if (songs.size == 1) "1 song" else "${songs.size} songs"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .bouncePress()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Album,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.size(26.dp)
            )
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = albumName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = albumName,
                fontFamily = themeFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "$artistSummary • $trackWord",
                fontFamily = themeFont,
                fontSize = 13.sp,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (totalDur.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = totalDur,
                fontFamily = themeFont,
                fontSize = 12.sp,
                color = subColor.copy(alpha = 0.8f),
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = subColor.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun AlbumGridCard(
    albumName: String,
    songs: List<Song>,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val firstSong = remember(songs) { songs.firstOrNull() }
    val artData = rememberLibraryCoverArt(context, firstSong)
    val imageRequest = remember(artData, firstSong?.uriString) {
        firstSong?.let { s ->
            val dataToLoad = artData ?: s.uriString
            ImageRequest.Builder(context)
                .data(dataToLoad)
                .crossfade(true)
                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                .apply { if ((artData == null || dataToLoad is String) && s.isVideo) videoFrameMillis(1000) }
                .build()
        }
    }
    val artistSummary = remember(songs) {
        com.musicplayer.lytrix.utils.MediaFileOps.resolveAlbumArtistSummary(songs.map { it.artist })
    }
    val titleColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isVideoThemeActive) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .bouncePress()
            .clickable(onClick = onClick)
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Album,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(38.dp)
            )
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = albumName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${songs.size}",
                    fontFamily = themeFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = albumName,
            fontFamily = themeFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = artistSummary,
            fontFamily = themeFont,
            fontSize = 12.sp,
            color = subColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun ArtistListRow(
    artistName: String,
    songs: List<Song>,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val firstSong = remember(songs) { songs.firstOrNull() }
    val artData = rememberLibraryCoverArt(context, firstSong)
    val imageRequest = remember(artData, firstSong?.uriString) {
        firstSong?.let { s ->
            val dataToLoad = artData ?: s.uriString
            ImageRequest.Builder(context)
                .data(dataToLoad)
                .crossfade(true)
                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                .apply { if ((artData == null || dataToLoad is String) && s.isVideo) videoFrameMillis(1000) }
                .build()
        }
    }
    val subtitle = remember(songs) {
        val albumCount = songs
            .map { com.musicplayer.lytrix.utils.MediaFileOps.normalizeAlbumName(it.album) }
            .filter { it != "Unknown Album" }
            .distinctBy { it.lowercase() }
            .size
        val songLabel = if (songs.size == 1) "1 song" else "${songs.size} songs"
        if (albumCount > 1) "$albumCount albums • $songLabel" else songLabel
    }
    val titleColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isVideoThemeActive) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .bouncePress()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f),
                modifier = Modifier.size(26.dp)
            )
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = artistName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artistName,
                fontFamily = themeFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                fontFamily = themeFont,
                fontSize = 13.sp,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = subColor.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ArtistGridCard(
    artistName: String,
    songs: List<Song>,
    isVideoThemeActive: Boolean,
    themeFont: androidx.compose.ui.text.font.FontFamily,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val firstSong = remember(songs) { songs.firstOrNull() }
    val artData = rememberLibraryCoverArt(context, firstSong)
    val imageRequest = remember(artData, firstSong?.uriString) {
        firstSong?.let { s ->
            val dataToLoad = artData ?: s.uriString
            ImageRequest.Builder(context)
                .data(dataToLoad)
                .crossfade(true)
                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                .diskCachePolicy(coil.request.CachePolicy.ENABLED)
                .apply { if ((artData == null || dataToLoad is String) && s.isVideo) videoFrameMillis(1000) }
                .build()
        }
    }
    val subtitle = remember(songs) {
        if (songs.size == 1) "1 song" else "${songs.size} songs"
    }
    val cardBg = if (isVideoThemeActive) {
        Color.Black.copy(alpha = 0.34f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val titleColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (isVideoThemeActive) Color.White.copy(alpha = 0.68f) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .bouncePress()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(36.dp)
            )
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = artistName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = artistName,
            fontFamily = themeFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            fontFamily = themeFont,
            fontSize = 12.sp,
            color = subColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun GroupCardItem(
    title: String,
    songs: List<Song>,
    countText: String,
    onClick: () -> Unit = {},
    currentTheme: String = "Solid Default",
    themeFont: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default,
    onRefresh: ((onComplete: () -> Unit) -> Unit) = { it() }
) {
    val isVideoThemeActive = currentTheme != "Solid Default"
    val isSystemDark = androidx.compose.foundation.isSystemInDarkTheme()

    val defaultTextColor = if (isVideoThemeActive) Color.White else MaterialTheme.colorScheme.onSurface
    val panelBg = if (isVideoThemeActive) Color.Black.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer

    val context = LocalContext.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(panelBg)
            .then(if (!isVideoThemeActive) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(20.dp)) else Modifier)
            .bouncePress()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            val firstSong = remember(songs) { songs.firstOrNull() }
            if (firstSong != null) {
                val artData = rememberLibraryCoverArt(context, firstSong)
                val imageRequest = remember(artData, firstSong.uriString) {
                    val dataToLoad = artData ?: firstSong.uriString
                    val reqBuilder = ImageRequest.Builder(context)
                        .data(dataToLoad)
                        .crossfade(true)
                        .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                        .diskCachePolicy(coil.request.CachePolicy.ENABLED)

                    if ((artData == null || dataToLoad is String) && firstSong.isVideo) {
                        reqBuilder.videoFrameMillis(1000)
                    }
                    reqBuilder.build()
                }
                AsyncImage(
                    model = imageRequest,
                    contentDescription = "Cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = themeFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = defaultTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))

            val previewSongs = remember(songs) { songs.take(2) }
            for (song in previewSongs) {
                key(song.id) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = defaultTextColor.copy(alpha = 0.5f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = song.title,
                            fontFamily = themeFont,
                            fontSize = 12.sp,
                            color = defaultTextColor.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = countText,
            fontFamily = themeFont,
            color = defaultTextColor.copy(alpha = 0.4f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun GroupGridCardItem(
    title: String,
    songs: List<Song>,
    countText: String,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.9f)
            .bouncePress()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(
                    modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    val firstSong = remember(songs) { songs.firstOrNull() }
                    if (firstSong != null) {
                        val context = LocalContext.current
                        val artData = rememberLibraryCoverArt(context, firstSong)
                        val imageRequest = remember(artData, firstSong.uriString) {
                            val dataToLoad = artData ?: firstSong.uriString
                            val reqBuilder = ImageRequest.Builder(context)
                                .data(dataToLoad)
                                .crossfade(true)
                                .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
                                .diskCachePolicy(coil.request.CachePolicy.ENABLED)

                            if ((artData == null || dataToLoad is String) && firstSong.isVideo) {
                                reqBuilder.videoFrameMillis(1000)
                            }
                            reqBuilder.build()
                        }
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = "Cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(countText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(10.dp))
                Spacer(modifier = Modifier.width(4.dp))
                val firstPreview = remember(songs) { songs.firstOrNull()?.title ?: "Unknown" }
                Text(firstPreview, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}
private val noEmbeddedArtLibraryCache = java.util.concurrent.ConcurrentHashMap.newKeySet<Long>()

@androidx.compose.runtime.Composable
internal fun rememberLibraryCoverArt(context: android.content.Context, song: com.musicplayer.lytrix.model.Song?): Any? {
    if (song == null) return null
    val preferredArt = androidx.compose.runtime.remember(
        song.id,
        song.uriString,
        song.albumArtUriString,
        song.originalId,
        song.filePath,
        song.title
    ) {
        com.musicplayer.lytrix.playback.DownloadFileHelper.resolvePreferredArtworkModel(
            context = context,
            song = song,
            isRadioStream = false
        )
    }
    if (preferredArt != null) {
        return preferredArt
    }
    val customArt = song.albumArtUriString?.takeIf { it.isNotBlank() && it != "null" }
    if (song.uriString.startsWith("http")) {
        return customArt ?: song.uriString
    }

    var artData by androidx.compose.runtime.remember(song.id, song.uriString) {
        val safeName = song.uriString.hashCode().toString()
        val cacheFile = java.io.File(context.cacheDir, "lytrix_lib_$safeName.jpg")
        val initial = if (cacheFile.exists() && cacheFile.length() > 0) cacheFile.absolutePath else (customArt ?: song.uriString)
        androidx.compose.runtime.mutableStateOf<Any?>(initial)
    }

    if (noEmbeddedArtLibraryCache.contains(song.id)) return artData

    androidx.compose.runtime.LaunchedEffect(song.id, song.uriString) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            var retriever: android.media.MediaMetadataRetriever? = null
            try {
                val safeName = song.uriString.hashCode().toString()
                val cacheFile = java.io.File(context.cacheDir, "lytrix_lib_$safeName.jpg")

                if (cacheFile.exists() && cacheFile.length() > 0) {
                    artData = cacheFile.absolutePath
                    return@withContext
                }

                if (noEmbeddedArtLibraryCache.contains(song.id)) return@withContext

                if (!song.uriString.startsWith("http")) {
                    retriever = android.media.MediaMetadataRetriever()
                    retriever.setDataSource(context, android.net.Uri.parse(song.uriString))

                    // 🔥 শুধু রেডিমেড ছবি খুঁজবে (VidMate/SnapTube কভার), ভারী ফ্রেম কাটবে না।
                    val pic = retriever.embeddedPicture

                    if (pic != null && pic.isNotEmpty()) {
                        java.io.FileOutputStream(cacheFile).use { it.write(pic) }
                        artData = cacheFile.absolutePath
                    } else {
                        noEmbeddedArtLibraryCache.add(song.id)
                    }
                }
            } catch (e: Exception) {
                noEmbeddedArtLibraryCache.add(song.id)
            } finally {
                try { retriever?.release() } catch (e: Exception) {}
            }
        }
    }
    return artData
}