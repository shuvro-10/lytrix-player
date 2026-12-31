package com.musicplayer.lytrix.ui.screens.playlist

import com.musicplayer.lytrix.ui.component.holidaySnowLedge

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.model.Song
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.SongCardItem
import com.musicplayer.lytrix.ui.component.FloatingSelectionBar
import com.musicplayer.lytrix.ui.component.FrostedIceSkatersOverlay
import com.musicplayer.lytrix.ui.component.LytrixFluidBottomSheet
import com.musicplayer.lytrix.ui.component.rememberIsWinterFrostActive
import com.musicplayer.lytrix.ui.rememberLibraryCoverArt
import com.musicplayer.lytrix.ui.screens.trash.PremiumTrashConfirmDialog
import com.musicplayer.lytrix.utils.LocalPlaylistCoverStore
import com.musicplayer.lytrix.utils.MediaFileOps
import com.musicplayer.lytrix.utils.getString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    viewModel: PlayerViewModel,
    type: String,
    idString: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val playlistId = idString.toLongOrNull() ?: 0L
    val songsList by viewModel.songsList.collectAsState()
    val hiddenIds by viewModel.hiddenSongIds.collectAsState()
    val favIds by viewModel.favoriteSongIds.collectAsState()
    val recentIds by viewModel.recentSongIds.collectAsState()
    val mostPlayedIds by viewModel.mostPlayedSongIds.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playCounts by viewModel.playCounts.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val currentPremiumTheme by viewModel.playerTheme.collectAsState()
    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    val localPlaylistCovers by LocalPlaylistCoverStore.observeCovers(context).collectAsState()
    val customPlaylistCoverFile = remember(type, playlistId, localPlaylistCovers) {
        if (type == "custom") {
            localPlaylistCovers[playlistId]?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        } else null
    }

    var playlistCustomSongs by remember { mutableStateOf<List<Long>>(emptyList()) }
    var sortBy by remember { mutableStateOf("Default") }
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedArtistAlbumFilter by remember(type, idString) { mutableStateOf<String?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

    var selectedSongs by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val isSelectionMode by remember { derivedStateOf { selectedSongs.isNotEmpty() } }
    var showTrashConfirm by remember { mutableStateOf(false) }

    var showMenuSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showCoverOptionsSheet by remember { mutableStateOf(false) }
    var showAddSongsSheet by remember { mutableStateOf(false) }
    var showManageSheet by remember { mutableStateOf(false) }
    var showRenamePlaylistDialog by remember { mutableStateOf(false) }
    var renamePlaylistText by remember { mutableStateOf("") }
    var showAddToPlaylistPicker by remember { mutableStateOf(false) }
    var isManualArrangeMode by remember { mutableStateOf(false) }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && type == "custom" && playlistId > 0L) {
            scope.launch {
                val saved = LocalPlaylistCoverStore.saveCoverFromUri(context, playlistId, uri)
                Toast.makeText(
                    context,
                    if (saved) "Playlist cover updated" else "Could not update cover",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = isSelectionMode || isSearchOpen) {
        when {
            isSelectionMode -> selectedSongs = emptySet()
            isSearchOpen -> {
                isSearchOpen = false
                searchQuery = ""
            }
        }
    }

    val poppinsFont = remember { FontFamily(Font(R.font.font_poppins)) }
    val quanticoFont = remember { FontFamily(Font(R.font.font_quantico)) }
    val montserratFont = remember { FontFamily(Font(R.font.font_montserrat)) }
    val themeFont = when (currentPremiumTheme) {
        "Cyber City" -> quanticoFont
        "Campside Rain", "Cat Rain", "Snowy Home" -> poppinsFont
        "Cartoon Walk", "Summer Home", "Summer Village" -> montserratFont
        else -> FontFamily.Default
    }

    LaunchedEffect(type, playlistId) {
        if (type == "custom") {
            viewModel.getPlaylistSongsFlow(playlistId).collect { ids ->
                playlistCustomSongs = ids
            }
        }
    }

    val visibleSongs = remember(songsList, hiddenIds) {
        val hiddenSet = hiddenIds.toHashSet()
        songsList.filterNot { hiddenSet.contains(it.id) }
    }

    val onlinePlaylistSongs = remember(type, idString, context) {
        if (type != "online") {
            emptyList()
        } else {
            val sp = context.getSharedPreferences("online_pl_$idString", android.content.Context.MODE_PRIVATE)
            sp.all.values.mapNotNull { raw ->
                runCatching {
                    val obj = org.json.JSONObject(raw.toString())
                    val trackId = obj.optString("id").takeIf { it.isNotBlank() } ?: return@runCatching null
                    val trackTitle = obj.optString("title", obj.optString("name", "Unknown"))
                    val trackArtist = obj.optString("artist", "Unknown Artist")
                    val img = obj.optString("imageUrl", "")
                    val dlUrl = obj.optString("downloadUrl", obj.optString("url", ""))
                    val localFile = com.musicplayer.lytrix.playback.DownloadFileHelper.resolveAudioFile(context, trackId, trackTitle)
                    val isOffline = localFile != null && localFile.exists()
                    val isSaavn = dlUrl.contains("saavn", ignoreCase = true) || img.contains("saavn", ignoreCase = true)
                    val resolvedUri = when {
                        isOffline -> "file://${localFile.absolutePath}"
                        dlUrl.startsWith("http", ignoreCase = true) -> dlUrl
                        dlUrl.startsWith("yt:") -> "https://www.youtube.com/watch?v=${dlUrl.removePrefix("yt:").trim()}"
                        else -> "https://www.youtube.com/watch?v=$trackId"
                    }
                    Song(
                        id = trackId.hashCode().toLong(),
                        title = trackTitle,
                        artist = trackArtist,
                        album = idString,
                        duration = 0L,
                        uriString = resolvedUri,
                        filePath = when {
                            isOffline -> "OFFLINE"
                            isSaavn && dlUrl.startsWith("http", ignoreCase = true) -> "ONLINE"
                            else -> "ONLINE_LYTRIX"
                        },
                        albumArtUriString = img.ifBlank { null },
                        isVideo = false,
                        hasLyrics = false,
                        originalId = trackId
                    )
                }.getOrNull()
            }.sortedBy { it.title.lowercase() }
        }
    }

    val allCollectionSongs = remember(
        type, visibleSongs, favIds, recentIds, mostPlayedIds, playlistCustomSongs, onlinePlaylistSongs, idString
    ) {
        val visibleById = visibleSongs.associateBy { it.id }
        when (type) {
            "liked" -> favIds.mapNotNull { visibleById[it] }
            "recent" -> recentIds.mapNotNull { visibleById[it] }
            "most_played" -> mostPlayedIds.mapNotNull { visibleById[it] }
            "custom" -> playlistCustomSongs.mapNotNull { visibleById[it] }
            "online" -> onlinePlaylistSongs
            "artist" -> {
                val target = MediaFileOps.normalizeArtistName(idString)
                visibleSongs.filter { MediaFileOps.normalizeArtistName(it.artist).equals(target, ignoreCase = true) }
            }
            "album" -> {
                val target = MediaFileOps.normalizeAlbumName(idString)
                visibleSongs.filter { MediaFileOps.normalizeAlbumName(it.album).equals(target, ignoreCase = true) }
            }
            "folder" -> {
                val target = idString.trim()
                visibleSongs.filter { MediaFileOps.normalizeFolderName(it.filePath).equals(target, ignoreCase = true) }
            }
            else -> emptyList()
        }
    }

    val artistAlbums = remember(type, allCollectionSongs) {
        if (type != "artist") {
            emptyList()
        } else {
            allCollectionSongs
                .groupBy { MediaFileOps.normalizeAlbumName(it.album) }
                .entries
                .filter { it.key != "Unknown Album" }
                .sortedBy { it.key.lowercase() }
                .map { it.key to it.value }
        }
    }

    // Most Played & Recently Played have fixed inherent ordering — no Sort needed!
    val showSortControl = type != "most_played" && type != "recent"

    val displaySongs = remember(allCollectionSongs, selectedArtistAlbumFilter, searchQuery, sortBy, mostPlayedIds, showSortControl) {
        var list = allCollectionSongs
        if (type == "artist" && selectedArtistAlbumFilter != null) {
            list = list.filter {
                MediaFileOps.normalizeAlbumName(it.album).equals(selectedArtistAlbumFilter, ignoreCase = true)
            }
        }
        val q = searchQuery.trim()
        if (q.isNotEmpty()) {
            list = list.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.artist.contains(q, ignoreCase = true) ||
                    it.album.contains(q, ignoreCase = true)
            }
        }
        if (!showSortControl) {
            list
        } else {
            when (sortBy) {
                "A to Z" -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.trim() })
                "Most played" -> list.sortedByDescending { song ->
                    val idx = mostPlayedIds.indexOf(song.id)
                    if (idx == -1) Int.MIN_VALUE else (mostPlayedIds.size - idx)
                }
                "Longest" -> list.sortedByDescending { it.duration }
                else -> list
            }
        }
    }

    var pendingPlaylistExportFormat by remember { mutableStateOf<com.musicplayer.lytrix.playlist.ExportFormat?>(null) }
    val exportPlaylistLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val fmt = pendingPlaylistExportFormat
        pendingPlaylistExportFormat = null
        if (destUri != null && fmt != null) {
            val content = com.musicplayer.lytrix.playlist.PlaylistPortabilityManager.formatSongs(displaySongs, fmt)
            runCatching {
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
            }.onSuccess {
                Toast.makeText(context, "Exported ${displaySongs.size} songs (${fmt.extension.uppercase()})", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (isManualArrangeMode) {
        ManualArrangeScreen(
            type = type,
            idString = idString,
            viewModel = viewModel,
            initialSongs = allCollectionSongs,
            onNavigateBack = { isManualArrangeMode = false }
        )
        return
    }

    val likedLabel = getString("liked_songs").ifBlank { "Liked Songs" }
    val recentLabel = getString("recently_played").ifBlank { "Recently Played" }
    val mostPlayedLabel = getString("most_played").ifBlank { "Most Played" }
    val title = remember(type, idString, playlists, playlistId, likedLabel, recentLabel, mostPlayedLabel) {
        when (type) {
            "liked" -> likedLabel
            "recent" -> recentLabel
            "most_played" -> mostPlayedLabel
            "online" -> idString.ifBlank { "Playlist" }
            "artist" -> MediaFileOps.normalizeArtistName(idString)
            "album" -> MediaFileOps.normalizeAlbumName(idString)
            "folder" -> idString.ifBlank { "Folder" }
            else -> playlists.find { it.id == playlistId }?.name ?: "Playlist"
        }
    }

    val totalDurationText = remember(allCollectionSongs) {
        MediaFileOps.formatTotalDuration(allCollectionSongs.sumOf { it.duration.coerceAtLeast(0L) })
    }
    val heroSubtitle = remember(type, allCollectionSongs, artistAlbums, totalDurationText) {
        val songWord = if (allCollectionSongs.size == 1) "1 song" else "${allCollectionSongs.size} songs"
        val parts = mutableListOf<String>()
        when (type) {
            "album" -> {
                val artistSummary = MediaFileOps.resolveAlbumArtistSummary(allCollectionSongs.map { it.artist })
                if (artistSummary != "Unknown Artist") parts.add(artistSummary)
                parts.add(songWord)
            }
            "artist" -> {
                if (artistAlbums.size > 1) parts.add("${artistAlbums.size} albums")
                parts.add(songWord)
            }
            else -> parts.add(songWord)
        }
        if (totalDurationText.isNotEmpty()) parts.add(totalDurationText)
        parts.joinToString(" • ")
    }

    val heroSong = remember(allCollectionSongs) { allCollectionSongs.firstOrNull() }
    val heroSongArtData = rememberLibraryCoverArt(context, heroSong)
    val backdropModel: Any? = customPlaylistCoverFile ?: heroSongArtData ?: heroSong?.uriString

    val semanticHeroTint = when (type) {
        "liked" -> Color(0xFFE11D48)
        "recent" -> Color(0xFF2563EB)
        "most_played" -> Color(0xFF10B981)
        "folder" -> Color(0xFFF59E0B)
        else -> accentColor
    }

    var dynamicTint by remember(type, idString) { mutableStateOf(semanticHeroTint) }
    LaunchedEffect(backdropModel, customPlaylistCoverFile?.absolutePath, heroSong?.id) {
        if (backdropModel == null) {
            dynamicTint = semanticHeroTint
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(backdropModel)
                    .size(160)
                    .allowHardware(false)
                    .apply {
                        if (customPlaylistCoverFile == null &&
                            (heroSongArtData == null || backdropModel is String) &&
                            heroSong?.isVideo == true
                        ) {
                            videoFrameMillis(1000)
                        }
                    }
                    .build()
                val res = context.imageLoader.execute(req)
                val bmp = (res.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                if (bmp != null) {
                    val palette = Palette.from(bmp).maximumColorCount(12).generate()
                    val colorInt = palette.vibrantSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb
                        ?: palette.mutedSwatch?.rgb
                        ?: palette.darkVibrantSwatch?.rgb
                    if (colorInt != null) {
                        dynamicTint = Color(colorInt)
                    }
                }
            }
        }
    }

    val surfaceColor = MaterialTheme.colorScheme.background
    val isDarkSurface = surfaceColor.luminance() < 0.5f
    val listState = rememberLazyListState()
    val canEditPlaylist = type == "custom"
    val canManualArrange = type == "custom" || type == "liked"
    val isOfflineCollection = type != "online"

    val hasOptionsInMenu = canEditPlaylist || canManualArrange || displaySongs.isNotEmpty()
    val isWinterFrost = rememberIsWinterFrostActive()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColor)
    ) {
        val headerImageHeight = minOf(maxWidth, 356.dp)
        val headerImagePx = with(androidx.compose.ui.platform.LocalDensity.current) { headerImageHeight.toPx() }
        val showCollapsedTopBar by remember(headerImagePx) {
            derivedStateOf {
                listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > (headerImagePx * 0.72f)
            }
        }

        // 1. PINNED FULL-BLEED HERO ARTWORK (Exact YT Music ArtistProfileScreen parallax architecture!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerImageHeight)
                .clipToBounds()
        ) {
            PinnedFullBleedHeroArtwork(
                type = type,
                songs = allCollectionSongs,
                heroSongArtData = heroSongArtData,
                customCoverFile = customPlaylistCoverFile,
                fallbackTint = dynamicTint,
                surfaceColor = surfaceColor,
                canChangeCover = canEditPlaylist,
                onChangeCoverClick = { showCoverOptionsSheet = true }
            )
        }

        // 2. SCROLLABLE 28.dp SLIDING ROUNDED SHEET (Slides cleanly OVER the pinned hero!)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val coverTop = if (listState.firstVisibleItemIndex == 0) {
                        headerImageHeight.toPx() - listState.firstVisibleItemScrollOffset
                    } else {
                        0f
                    }
                    val top = coverTop.coerceAtLeast(0f)
                    val radius = minOf(28.dp.toPx(), top)
                    drawRoundRect(
                        color = surfaceColor,
                        topLeft = Offset(0f, top),
                        size = Size(size.width, size.height - top + radius),
                        cornerRadius = CornerRadius(radius),
                    )
                },
            contentPadding = PaddingValues(
                bottom = if (currentSong != null) 164.dp else 56.dp
            )
        ) {
            // Hero reveal spacer + Separated Sliding Sheet Header (Title + Meta + Action Deck + Search)
            item(key = "detail_sliding_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Transparent spacer revealing the pinned full-bleed hero behind it
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(headerImageHeight)
                            .then(
                                if (canEditPlaylist) {
                                    Modifier.clickable(
                                        indication = null,
                                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                    ) { showCoverOptionsSheet = true }
                                } else Modifier
                            )
                    ) {
                        // Subtle bottom badge on hero (category cue or Edit Cover pill for custom playlists)
                        val badgeLabel = when (type) {
                            "liked" -> "LIKED SONGS"
                            "recent" -> "RECENTLY PLAYED"
                            "most_played" -> "MOST PLAYED"
                            "album" -> "ALBUM"
                            "artist" -> "ARTIST"
                            "folder" -> "FOLDER"
                            "custom" -> if (customPlaylistCoverFile != null) "EDIT COVER" else "ADD COVER"
                            else -> "PLAYLIST"
                        }
                        val badgeIcon = when (type) {
                            "liked" -> Icons.Rounded.Favorite
                            "recent" -> Icons.Rounded.History
                            "most_played" -> Icons.Rounded.Leaderboard
                            "album" -> Icons.Rounded.Album
                            "artist" -> Icons.Rounded.Person
                            "folder" -> Icons.Rounded.Folder
                            "custom" -> Icons.Rounded.PhotoCamera
                            else -> Icons.AutoMirrored.Rounded.QueueMusic
                        }
                        Surface(
                            onClick = { if (canEditPlaylist) showCoverOptionsSheet = true },
                            enabled = canEditPlaylist,
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 18.dp, bottom = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = badgeLabel,
                                    fontFamily = themeFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Separated Sheet Header Content (Title + Metadata + Action Row + Expandable Search Bar)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp)
                    ) {
                        Text(
                            text = title,
                            fontFamily = themeFont,
                            fontSize = 28.sp,
                            lineHeight = 33.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = heroSubtitle,
                            fontFamily = themeFont,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Harmonious Borderless Action Row (Single Sort ONLY on sortable types!)
                        val hasSongs = displaySongs.isNotEmpty()
                        val playBg = if (isDarkSurface) {
                            if (dynamicTint.luminance() > 0.35f) dynamicTint else MaterialTheme.colorScheme.primary
                        } else {
                            if (dynamicTint.luminance() > 0.65f) MaterialTheme.colorScheme.primary else dynamicTint
                        }
                        val playContent = if (playBg.luminance() > 0.55f) Color(0xFF0E1014) else Color.White

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { if (hasSongs) viewModel.playSongsInOrder(displaySongs) },
                                enabled = hasSongs,
                                shape = CircleShape,
                                color = if (hasSongs) playBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play",
                                        tint = if (hasSongs) playContent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Play",
                                        fontFamily = themeFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = if (hasSongs) playContent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    )
                                }
                            }

                            Surface(
                                onClick = { if (hasSongs) viewModel.shuffleAndPlaySongs(displaySongs) },
                                enabled = hasSongs,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = "Shuffle",
                                        tint = if (hasSongs) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Shuffle",
                                        fontFamily = themeFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = if (hasSongs) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    if (isSearchOpen) {
                                        isSearchOpen = false
                                        searchQuery = ""
                                    } else {
                                        isSearchOpen = true
                                    }
                                },
                                enabled = allCollectionSongs.isNotEmpty(),
                                shape = CircleShape,
                                color = if (isSearchOpen) accentColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = "Search",
                                        tint = if (isSearchOpen) accentColor else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (showSortControl) {
                                Surface(
                                    onClick = { showSortSheet = true },
                                    enabled = allCollectionSongs.isNotEmpty(),
                                    shape = CircleShape,
                                    color = if (sortBy != "Default") accentColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = "Sort",
                                            tint = if (sortBy != "Default") accentColor else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Expandable 24.dp Pill Search Bar WITH Winter Event FrostedIceSkatersOverlay!
                        AnimatedVisibility(
                            visible = isSearchOpen,
                            enter = expandVertically(tween(240)) + fadeIn(tween(220)),
                            exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
                        ) {
                            val isLightSearchSurface = !isDarkSurface
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .holidaySnowLedge(
                                        id = "playlist_detail_search_bar",
                                        cornerRadius = 24.dp,
                                        open = isSearchOpen,
                                    )
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            ) {
                                FrostedIceSkatersOverlay(
                                    modifier = Modifier.matchParentSize(),
                                    cornerRadius = 24.dp,
                                    isLightSurface = isLightSearchSurface,
                                    compact = true,
                                    enabled = isWinterFrost,
                                )
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = {
                                        Text(
                                            text = "Search in $title...",
                                            fontFamily = themeFont,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Clear",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        cursorColor = accentColor,
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedContainerColor = if (isWinterFrost) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHighest,
                                        unfocusedContainerColor = if (isWinterFrost) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester)
                                )
                            }
                        }
                    }

                    // Artist Albums Horizontal Filter Strip (when Artist has 2+ distinct albums)
                    if (type == "artist" && artistAlbums.size >= 2) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 6.dp)
                        ) {
                            Text(
                                text = "Albums",
                                fontFamily = themeFont,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "artist_album_all") {
                                    val selected = selectedArtistAlbumFilter == null
                                    Surface(
                                        onClick = { selectedArtistAlbumFilter = null },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) accentColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = "All (${allCollectionSongs.size})",
                                            fontFamily = themeFont,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                items(artistAlbums, key = { it.first }) { (albName, albSongs) ->
                                    val selected = selectedArtistAlbumFilter == albName
                                    Surface(
                                        onClick = {
                                            selectedArtistAlbumFilter = if (selected) null else albName
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) accentColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = "$albName (${albSongs.size})",
                                            fontFamily = themeFont,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .widthIn(max = 200.dp)
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Active filter/sort status cue if searching or sorted
                    if (allCollectionSongs.isNotEmpty() && (searchQuery.isNotBlank() || selectedArtistAlbumFilter != null || (showSortControl && sortBy != "Default"))) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${displaySongs.size} of ${allCollectionSongs.size} songs",
                                fontFamily = themeFont,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            if (showSortControl && sortBy != "Default") {
                                Surface(
                                    onClick = { showSortSheet = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = accentColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = sortBy,
                                        fontFamily = themeFont,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Empty State OR Songs List
            if (displaySongs.isEmpty()) {
                item(key = "detail_empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (searchQuery.isNotBlank()) Icons.Rounded.SearchOff else Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No matching songs" else "No songs here yet",
                            fontFamily = themeFont,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (searchQuery.isNotBlank()) {
                            FilledTonalButton(
                                onClick = { searchQuery = "" },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Clear search", fontFamily = themeFont)
                            }
                        } else if (canEditPlaylist) {
                            Button(
                                onClick = { showAddSongsSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(getString("add_songs"), fontFamily = themeFont)
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(items = displaySongs, key = { _, it -> it.id }) { index, song ->
                    val isCurrent = currentSong?.id == song.id
                    val isSelected = selectedSongs.contains(song.id)
                    val playCountText = if (type == "most_played") {
                        "${playCounts[song.id] ?: 0} ${getString("times").lowercase()}"
                    } else null

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (type == "most_played" && !isSelectionMode) {
                            Text(
                                text = "${index + 1}",
                                fontFamily = themeFont,
                                fontSize = 13.sp,
                                fontWeight = if (index < 3) FontWeight.Bold else FontWeight.Medium,
                                color = if (index < 3) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(start = 14.dp)
                                    .width(24.dp)
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            SongCardItem(
                                song = song,
                                isActive = isCurrent,
                                isPlaying = isCurrent && isPlaying,
                                activeColor = accentColor,
                                playCountText = playCountText,
                                isSelectionMode = isSelectionMode,
                                isSelected = isSelected,
                                currentTheme = "Solid Default",
                                themeFont = themeFont,
                                onLongClick = if (isOfflineCollection) {
                                    {
                                        selectedSongs = if (isSelected) selectedSongs - song.id else selectedSongs + song.id
                                    }
                                } else null,
                                onClick = {
                                    if (isSelectionMode) {
                                        selectedSongs = if (isSelected) selectedSongs - song.id else selectedSongs + song.id
                                    } else {
                                        viewModel.playSong(song, displaySongs)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. FLOATING TOP BAR (Translucent pill buttons over hero; solid title bar when scrolled!)
        TopAppBar(
            title = {
                AnimatedVisibility(
                    visible = showCollapsedTopBar,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(150))
                ) {
                    Text(
                        text = title,
                        fontFamily = themeFont,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            navigationIcon = {
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (showCollapsedTopBar) Color.Transparent else Color.Black.copy(alpha = 0.42f)
                        )
                        .clickable { onNavigateBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = if (showCollapsedTopBar) MaterialTheme.colorScheme.onSurface else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            actions = {
                if (hasOptionsInMenu) {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (showCollapsedTopBar) Color.Transparent else Color.Black.copy(alpha = 0.42f)
                            )
                            .clickable { showMenuSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = if (showCollapsedTopBar) MaterialTheme.colorScheme.onSurface else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = if (showCollapsedTopBar) surfaceColor.copy(alpha = 0.96f) else Color.Transparent
            ),
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // 4. FLOATING SELECTION BAR
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = fadeIn(tween(200)) + slideInVertically(tween(250)) { -it },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 6.dp)
        ) {
            val allSelected = displaySongs.isNotEmpty() && selectedSongs.size == displaySongs.size
            FloatingSelectionBar(
                selectedCount = selectedSongs.size,
                onCloseClick = { selectedSongs = emptySet() },
                onRenameClick = null,
                onHideClick = {
                    if (canEditPlaylist) {
                        viewModel.removeSongsFromPlaylist(playlistId, selectedSongs.toList())
                        Toast.makeText(context, "Removed from playlist", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.hideSongs(selectedSongs)
                    }
                    selectedSongs = emptySet()
                },
                onDeleteClick = { showTrashConfirm = true },
                onShareClick = {
                    val uriList = displaySongs.filter { selectedSongs.contains(it.id) }.map { android.net.Uri.parse(it.uriString) }
                    if (uriList.isNotEmpty()) {
                        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            this.type = "audio/*"
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uriList))
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Songs"))
                    }
                    selectedSongs = emptySet()
                },
                onAddToPlaylistClick = if (!canEditPlaylist && playlists.isNotEmpty()) {
                    { showAddToPlaylistPicker = true }
                } else null,
                isAllSelected = allSelected,
                onSelectAllClick = {
                    selectedSongs = if (allSelected) emptySet() else displaySongs.map { it.id }.toSet()
                }
            )
        }
    }

    // Cover Options Sheet (Choose from Gallery + Remove Cover — matches Online Playlists!)
    if (showCoverOptionsSheet && canEditPlaylist) {
        LytrixFluidBottomSheet(
            onDismissRequest = { showCoverOptionsSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Playlist cover",
                    fontFamily = themeFont,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                )
                FilledTonalButton(
                    onClick = {
                        showCoverOptionsSheet = false
                        coverPickerLauncher.launch("image/*")
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Choose from Gallery", fontFamily = themeFont, fontWeight = FontWeight.SemiBold)
                }
                if (customPlaylistCoverFile != null) {
                    FilledTonalButton(
                        onClick = {
                            showCoverOptionsSheet = false
                            LocalPlaylistCoverStore.removeCover(context, playlistId)
                            Toast.makeText(context, "Custom cover removed", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.HideImage, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Remove cover", fontFamily = themeFont, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showTrashConfirm && selectedSongs.isNotEmpty()) {
        val uris = remember(selectedSongs, displaySongs) {
            displaySongs.filter { selectedSongs.contains(it.id) }.map { android.net.Uri.parse(it.uriString) }
        }
        val targetIds = selectedSongs
        PremiumTrashConfirmDialog(
            uris = uris,
            onConfirm = { viewModel.deleteSongs(targetIds); selectedSongs = emptySet() },
            onTrashedBySystem = { viewModel.onSongsTrashedBySystem(targetIds); selectedSongs = emptySet() },
            onDismiss = { showTrashConfirm = false }
        )
    }

    if (showAddToPlaylistPicker && selectedSongs.isNotEmpty()) {
        LytrixFluidBottomSheet(
            onDismissRequest = { showAddToPlaylistPicker = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Add to playlist",
                    fontFamily = themeFont,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
                )
                playlists.forEach { pl ->
                    DetailSheetActionRow(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = pl.name,
                        themeFont = themeFont,
                        onClick = {
                            viewModel.addMultipleToPlaylist(pl.id, selectedSongs)
                            Toast.makeText(context, "Added to ${pl.name}", Toast.LENGTH_SHORT).show()
                            selectedSongs = emptySet()
                            showAddToPlaylistPicker = false
                        }
                    )
                }
            }
        }
    }

    if (showRenamePlaylistDialog && canEditPlaylist) {
        AlertDialog(
            onDismissRequest = { showRenamePlaylistDialog = false },
            title = { Text("Rename playlist", fontFamily = themeFont, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renamePlaylistText,
                    onValueChange = { renamePlaylistText = it },
                    singleLine = true,
                    label = { Text("Playlist name", fontFamily = themeFont) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renamePlaylistText.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.renamePlaylist(playlistId, trimmed)
                            Toast.makeText(context, "Renamed playlist", Toast.LENGTH_SHORT).show()
                        }
                        showRenamePlaylistDialog = false
                    }
                ) {
                    Text("Save", fontFamily = themeFont)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenamePlaylistDialog = false }) {
                    Text("Cancel", fontFamily = themeFont)
                }
            }
        )
    }

    // Modernized Borderless 3-dot Options Sheet (NO duplicate Sort!)
    if (showMenuSheet) {
        LytrixFluidBottomSheet(
            onDismissRequest = { showMenuSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = themeFont,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                )
                if (canEditPlaylist) {
                    DetailSheetActionRow(
                        icon = Icons.Rounded.Add,
                        label = getString("add_songs"),
                        themeFont = themeFont,
                        onClick = { showMenuSheet = false; showAddSongsSheet = true }
                    )
                    DetailSheetActionRow(
                        icon = Icons.Rounded.PlaylistRemove,
                        label = getString("manage_remove"),
                        themeFont = themeFont,
                        onClick = { showMenuSheet = false; showManageSheet = true }
                    )
                    DetailSheetActionRow(
                        icon = Icons.Rounded.Image,
                        label = "Change cover",
                        themeFont = themeFont,
                        onClick = {
                            showMenuSheet = false
                            showCoverOptionsSheet = true
                        }
                    )
                    DetailSheetActionRow(
                        icon = Icons.Rounded.DriveFileRenameOutline,
                        label = "Rename playlist",
                        themeFont = themeFont,
                        onClick = {
                            showMenuSheet = false
                            renamePlaylistText = title
                            showRenamePlaylistDialog = true
                        }
                    )
                }
                if (canManualArrange) {
                    DetailSheetActionRow(
                        icon = Icons.Rounded.Reorder,
                        label = getString("manual_arrange"),
                        themeFont = themeFont,
                        onClick = { showMenuSheet = false; isManualArrangeMode = true }
                    )
                }
                if (displaySongs.isNotEmpty()) {
                    DetailSheetActionRow(
                        icon = Icons.Rounded.Download,
                        label = "Export as M3U8",
                        themeFont = themeFont,
                        onClick = {
                            showMenuSheet = false
                            pendingPlaylistExportFormat = com.musicplayer.lytrix.playlist.ExportFormat.M3U8
                            exportPlaylistLauncher.launch("Lytrix_${type}_${MediaFileOps.sanitizeMediaFileName(title)}.m3u8")
                        }
                    )
                    DetailSheetActionRow(
                        icon = Icons.Rounded.TableChart,
                        label = "Export as CSV",
                        themeFont = themeFont,
                        onClick = {
                            showMenuSheet = false
                            pendingPlaylistExportFormat = com.musicplayer.lytrix.playlist.ExportFormat.CSV
                            exportPlaylistLauncher.launch("Lytrix_${type}_${MediaFileOps.sanitizeMediaFileName(title)}.csv")
                        }
                    )
                }
            }
        }
    }

    // Modernized Borderless Sort Sheet
    if (showSortSheet && showSortControl) {
        LytrixFluidBottomSheet(
            onDismissRequest = { showSortSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = getString("sort_by"),
                    fontFamily = themeFont,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                )
                val sortOptions = listOf(
                    "Default" to "Default order",
                    "A to Z" to getString("a_to_z"),
                    "Most played" to getString("most_played"),
                    "Longest" to "Longest duration"
                )
                sortOptions.forEach { (optionKey, optionLabel) ->
                    val isSelected = sortBy == optionKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) accentColor.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable {
                                sortBy = optionKey
                                showSortSheet = false
                            }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = optionLabel,
                            fontFamily = themeFont,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddSongsSheet) {
        MultiSelectSongsSheet(
            title = getString("add_songs"),
            allSongs = visibleSongs,
            preSelectedIds = playlistCustomSongs,
            onDismiss = { showAddSongsSheet = false },
            onSave = { selectedIds ->
                val newIds = selectedIds.filter { !playlistCustomSongs.contains(it) }
                viewModel.addSongsToPlaylist(playlistId, newIds)
                showAddSongsSheet = false
            },
            saveButtonText = getString("save"),
            themeFont = themeFont
        )
    }

    if (showManageSheet) {
        MultiSelectSongsSheet(
            title = getString("manage_remove"),
            allSongs = allCollectionSongs,
            preSelectedIds = emptyList(),
            onDismiss = { showManageSheet = false },
            onSave = { selectedIds ->
                viewModel.removeSongsFromPlaylist(playlistId, selectedIds)
                showManageSheet = false
            },
            saveButtonText = getString("remove_selected"),
            themeFont = themeFont
        )
    }
}

@Composable
private fun PinnedFullBleedHeroArtwork(
    type: String,
    songs: List<Song>,
    heroSongArtData: Any?,
    customCoverFile: File?,
    fallbackTint: Color,
    surfaceColor: Color,
    canChangeCover: Boolean,
    onChangeCoverClick: () -> Unit,
) {
    val context = LocalContext.current
    val firstSong = songs.firstOrNull()

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            customCoverFile != null -> {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(customCoverFile).crossfade(true).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            type == "album" || type == "artist" -> {
                val req = remember(heroSongArtData, firstSong?.uriString) {
                    firstSong?.let { s ->
                        val dataToLoad = heroSongArtData ?: s.uriString
                        ImageRequest.Builder(context)
                            .data(dataToLoad)
                            .crossfade(true)
                            .apply { if ((heroSongArtData == null || dataToLoad is String) && s.isVideo) videoFrameMillis(1000) }
                            .build()
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(fallbackTint.copy(alpha = 0.55f), MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (type == "artist") Icons.Rounded.Person else Icons.Rounded.Album,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(96.dp)
                    )
                    if (req != null) {
                        AsyncImage(
                            model = req,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            songs.size >= 4 -> {
                PlaylistCollageArt(
                    songs = remember(songs) { songs.take(4) },
                    modifier = Modifier.fillMaxSize()
                )
            }
            firstSong != null -> {
                val req = remember(heroSongArtData, firstSong.uriString) {
                    val dataToLoad = heroSongArtData ?: firstSong.uriString
                    ImageRequest.Builder(context)
                        .data(dataToLoad)
                        .crossfade(true)
                        .apply { if ((heroSongArtData == null || dataToLoad is String) && firstSong.isVideo) videoFrameMillis(1000) }
                        .build()
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(fallbackTint.copy(alpha = 0.55f), MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(90.dp)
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
                val (icon, gradientColors) = when (type) {
                    "liked" -> Icons.Rounded.Favorite to listOf(Color(0xFFFF4D6D), Color(0xFFB91C1C))
                    "recent" -> Icons.Rounded.History to listOf(Color(0xFF3B82F6), Color(0xFF3730A3))
                    "most_played" -> Icons.Rounded.Leaderboard to listOf(Color(0xFF10B981), Color(0xFF0F766E))
                    "folder" -> Icons.Rounded.Folder to listOf(Color(0xFFF59E0B), Color(0xFFB45309))
                    else -> Icons.AutoMirrored.Rounded.QueueMusic to listOf(fallbackTint, fallbackTint.copy(alpha = 0.5f))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(gradientColors))
                        .then(if (canChangeCover) Modifier.clickable(onClick = onChangeCoverClick) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.size(92.dp)
                    )
                }
            }
        }

        // Exact MetroList ArtistProfileScreen top/bottom gradient fade into the sliding sheet surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.32f),
                        0.22f to Color.Transparent,
                        0.72f to Color.Transparent,
                        0.92f to surfaceColor.copy(alpha = 0.70f),
                        1f to surfaceColor
                    )
                )
        )
    }
}

@Composable
internal fun PlaylistCollageArt(
    songs: List<Song>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            CollageTile(song = songs.getOrNull(0), modifier = Modifier.weight(1f).fillMaxHeight())
            CollageTile(song = songs.getOrNull(1), modifier = Modifier.weight(1f).fillMaxHeight())
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            CollageTile(song = songs.getOrNull(2), modifier = Modifier.weight(1f).fillMaxHeight())
            CollageTile(song = songs.getOrNull(3), modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun CollageTile(song: Song?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val artData = rememberLibraryCoverArt(context, song)
    val imageRequest = remember(artData, song?.uriString) {
        song?.let { s ->
            val dataToLoad = artData ?: s.uriString
            ImageRequest.Builder(context)
                .data(dataToLoad)
                .crossfade(true)
                .apply { if ((artData == null || dataToLoad is String) && s.isVideo) videoFrameMillis(1000) }
                .build()
        }
    }
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp)
        )
        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun DetailSheetActionRow(
    icon: ImageVector,
    label: String,
    themeFont: FontFamily,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (tint == MaterialTheme.colorScheme.error) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            fontFamily = themeFont,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiSelectSongsSheet(
    title: String,
    allSongs: List<Song>,
    preSelectedIds: List<Long>,
    onDismiss: () -> Unit,
    onSave: (List<Long>) -> Unit,
    saveButtonText: String = "Save",
    themeFont: FontFamily = FontFamily.Default
) {
    val context = LocalContext.current
    var selectedIds by remember { mutableStateOf(preSelectedIds.toSet()) }
    var filterQuery by remember { mutableStateOf("") }
    val isRemove = title.contains("remove", ignoreCase = true) || saveButtonText.contains("remove", ignoreCase = true)
    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    val isWinterFrost = rememberIsWinterFrostActive()
    val isLightSurface = MaterialTheme.colorScheme.surfaceContainerLow.luminance() > 0.5f

    val filteredList = remember(allSongs, filterQuery) {
        val q = filterQuery.trim()
        if (q.isEmpty()) allSongs
        else allSongs.filter {
            it.title.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
        }
    }

    LytrixFluidBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    fontFamily = themeFont,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.width(12.dp))

                val buttonText = if (selectedIds.isNotEmpty()) {
                    if (isRemove) "Remove (${selectedIds.size})" else "Save (${selectedIds.size})"
                } else {
                    saveButtonText
                }

                val hasSelection = selectedIds.isNotEmpty()
                val btnBgColor = if (isRemove) {
                    if (hasSelection) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    if (hasSelection) accentColor else MaterialTheme.colorScheme.surfaceContainerHighest
                }
                val btnContentColor = if (hasSelection) {
                    if (btnBgColor.luminance() > 0.55f) Color.Black else Color.White
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                }

                Button(
                    onClick = {
                        if (hasSelection || !isRemove) {
                            onSave(selectedIds.toList())
                        }
                    },
                    enabled = hasSelection || !isRemove,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = btnBgColor,
                        contentColor = btnContentColor,
                        disabledContainerColor = btnBgColor,
                        disabledContentColor = btnContentColor
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Text(
                        text = buttonText,
                        fontFamily = themeFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // 24.dp Pill Search Field WITH Winter Event FrostedIceSkatersOverlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .holidaySnowLedge(
                        id = "playlist_manage_search_bar",
                        cornerRadius = 24.dp,
                        open = true,
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                FrostedIceSkatersOverlay(
                    modifier = Modifier.matchParentSize(),
                    cornerRadius = 24.dp,
                    isLightSurface = isLightSurface,
                    compact = true,
                    enabled = isWinterFrost,
                )
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = {
                        Text(
                            text = "Search songs...",
                            fontFamily = themeFont,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = accentColor,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = if (isWinterFrost) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = if (isWinterFrost) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 72.dp)
            ) {
                items(items = filteredList, key = { it.id }) { song ->
                    val isSelected = selectedIds.contains(song.id)
                    val artData = rememberLibraryCoverArt(context, song)
                    val req = remember(artData, song.uriString) {
                        val dataToLoad = artData ?: song.uriString
                        ImageRequest.Builder(context)
                            .data(dataToLoad)
                            .crossfade(true)
                            .apply { if ((artData == null || dataToLoad is String) && song.isVideo) videoFrameMillis(1000) }
                            .build()
                    }
                    val checkBg = if (isRemove) MaterialTheme.colorScheme.error else accentColor
                    val checkTint = if (checkBg.luminance() > 0.55f) Color.Black else Color.White

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) checkBg.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable {
                                selectedIds = if (isSelected) selectedIds - song.id else selectedIds + song.id
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                                model = req,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                maxLines = if (com.musicplayer.lytrix.ui.theme.LocalAppearanceSettings.current.multilineSongTitles) 2 else 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isSelected) checkBg else MaterialTheme.colorScheme.onSurface,
                                fontFamily = themeFont,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = song.artist,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = themeFont
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) checkBg else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = checkTint,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
