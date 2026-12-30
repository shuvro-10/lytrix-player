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


@OptIn(ExperimentalMaterial3Api::class)

@Composable

fun GlobalYtPlaylistOverlay(viewModel: PlayerViewModel, onNavigateToArtist: (String) -> Unit = {}) {
    val ytPlaylistDetails by viewModel.ytPlaylistDetails.collectAsState()
    val pinnedIds by viewModel.pinnedIds.collectAsState()
    val isYtPlaylistLoading by viewModel.isYtPlaylistLoading.collectAsState()
    if (ytPlaylistDetails == null) return
    val ytPlaylistName by viewModel.ytPlaylistName.collectAsState()
    val ytPlaylistId by viewModel.ytPlaylistId.collectAsState()
    val ytPlaylistType by viewModel.ytPlaylistType.collectAsState()
    val ytAlbumPageDetails by viewModel.ytAlbumPageDetails.collectAsState()
    val ytPlaylistPageDetails by viewModel.ytPlaylistPageDetails.collectAsState()
    val context = LocalContext.current
    val bgColor = MaterialTheme.colorScheme.background
    val onBgColor = MaterialTheme.colorScheme.onBackground
    val cardBgColor = MaterialTheme.colorScheme.surfaceContainer
    val accentColor = MaterialTheme.colorScheme.primary
    val detailsList = ytPlaylistDetails!!
    var isYtPlaylistSearchActive by remember { mutableStateOf(false) }
    var ytPlaylistSearchQuery by remember { mutableStateOf("") }
    BackHandler {
        if (isYtPlaylistSearchActive) {
            isYtPlaylistSearchActive = false
            ytPlaylistSearchQuery = ""
        } else {
            viewModel.closeYtPlaylist()
        }
    }
    val filteredYtSongs = if (ytPlaylistSearchQuery.isNotBlank()) {
        detailsList.filter { it.title.contains(ytPlaylistSearchQuery, ignoreCase = true) || it.artist.contains(ytPlaylistSearchQuery, ignoreCase = true) }
    } else { detailsList }
    val dbName = if (ytPlaylistType == "Album") "online_albums_meta" else if (ytPlaylistType == "Podcast") "online_podcasts_meta" else "online_playlists_meta"
    val prefix = if (ytPlaylistType == "Album") "online_album_" else if (ytPlaylistType == "Podcast") "online_podcast_" else "online_pl_"
    val plPrefs = context.getSharedPreferences(dbName, Context.MODE_PRIVATE)
    val overlayScope = rememberCoroutineScope()
    val safeYtPlaylistName = ytPlaylistName.replace('/', '_')
    val ytPrefMgrOverlay = remember { YoutubePreferencesManager(context) }
    val ytmSyncEnabledOverlay by ytPrefMgrOverlay.ytmSync.collectAsState(initial = true)
    val ytmSyncVersionOverlay by com.musicplayer.lytrix.sync.YoutubeSyncManager.syncVersion.collectAsState()
    var isSaved by remember(ytPlaylistName, ytmSyncVersionOverlay) {
        val names = plPrefs.getStringSet("names", emptySet()) ?: emptySet()
        mutableStateOf(names.contains(safeYtPlaylistName) || names.contains(ytPlaylistName))
    }
    var downloadedCount by remember { mutableStateOf(0) }
    LaunchedEffect(detailsList) {
        downloadedCount = detailsList.count { track ->
            com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(context, track.id, track.title)
        }
    }
    val isFullyDownloaded = detailsList.isNotEmpty() && downloadedCount == detailsList.size
    var showBottomSheet by remember { mutableStateOf(false) }
    var selectedBottomSong by remember { mutableStateOf<com.musicplayer.lytrix.model.JioSaavnSong?>(null) }
    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var detailsSong by remember { mutableStateOf<com.musicplayer.lytrix.model.JioSaavnSong?>(null) }
    var showAddToShowsPlaylistDialog by remember { mutableStateOf<com.musicplayer.lytrix.model.JioSaavnSong?>(null) }
    var newShowsPlaylistName by remember { mutableStateOf("") }
    detailsSong?.let { YtSongDetailsSheet(song = it, onDismiss = { detailsSong = null }) }

    if (showAddToShowsPlaylistDialog != null) {
        val targetItem = showAddToShowsPlaylistDialog!!
        AlertDialog(
            onDismissRequest = { showAddToShowsPlaylistDialog = null },
            containerColor = cardBgColor,
            title = { Text("Add to Shows Playlist", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    val plMetaPrefs = context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE)
                    val playlists = plMetaPrefs.getStringSet("names", emptySet<String>())?.toList() ?: emptyList()
                    if (playlists.isNotEmpty()) {
                        Text("Existing Playlists:", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        LazyColumn(modifier = Modifier.heightIn(max = 160.dp).padding(vertical = 8.dp)) {
                            items(playlists) { plName ->
                                Text(
                                    text = plName,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        val showPlPrefs = context.getSharedPreferences("online_show_pl_$plName", Context.MODE_PRIVATE)
                                        val obj = JSONObject().apply {
                                            put("id", targetItem.id)
                                            put("title", targetItem.name)
                                            put("name", targetItem.name)
                                            put("artist", targetItem.artist)
                                            put("imageUrl", targetItem.imageUrl)
                                            put("downloadUrl", targetItem.downloadUrl ?: "")
                                            put("albumName", targetItem.albumName ?: "Shows")
                                            put("timestamp", System.currentTimeMillis())
                                        }
                                        showPlPrefs.edit().putString(targetItem.id, obj.toString()).apply()
                                        Toast.makeText(context, "Added to $plName", Toast.LENGTH_SHORT).show()
                                        showAddToShowsPlaylistDialog = null
                                    }.padding(8.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newShowsPlaylistName,
                        onValueChange = { newShowsPlaylistName = it },
                        placeholder = { Text("Or create new shows playlist...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newShowsPlaylistName.isNotBlank()) {
                        val plMetaPrefs = context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE)
                        val existing = plMetaPrefs.getStringSet("names", emptySet<String>())?.toMutableSet() ?: mutableSetOf()
                        val trimmedName = newShowsPlaylistName.trim()
                        existing.add(trimmedName)
                        plMetaPrefs.edit().putStringSet("names", existing).apply()
                        context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE).edit().putLong(trimmedName, System.currentTimeMillis()).apply()
                        context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit().putString(trimmedName, "Shows").apply()

                        val showPlPrefs = context.getSharedPreferences("online_show_pl_$trimmedName", Context.MODE_PRIVATE)
                        val obj = JSONObject().apply {
                            put("id", targetItem.id)
                            put("title", targetItem.name)
                            put("name", targetItem.name)
                            put("artist", targetItem.artist)
                            put("imageUrl", targetItem.imageUrl)
                            put("downloadUrl", targetItem.downloadUrl ?: "")
                            put("albumName", targetItem.albumName ?: "Shows")
                            put("timestamp", System.currentTimeMillis())
                        }
                        showPlPrefs.edit().putString(targetItem.id, obj.toString()).apply()
                        Toast.makeText(context, "Created & Added", Toast.LENGTH_SHORT).show()
                        newShowsPlaylistName = ""
                        showAddToShowsPlaylistDialog = null
                    }
                }) { Text("Create & Add", color = accentColor) }
            },
            dismissButton = { TextButton(onClick = { showAddToShowsPlaylistDialog = null }) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        )
    }
    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        if (ytPlaylistType == "Album") {
            MetroAlbumScreen(
                viewModel = viewModel,
                albumPage = ytAlbumPageDetails,
                albumTitle = ytPlaylistName,
                albumId = ytPlaylistId,
                tracks = detailsList,
                isLoading = isYtPlaylistLoading,
                isSaved = isSaved,
                isFullyDownloaded = isFullyDownloaded,
                onBack = { viewModel.closeYtPlaylist() },
                onToggleSave = { displayImage ->
                    val willSave = !isSaved
                    val safeAlbumName = ytPlaylistName.replace('/', '_')
                    val set = plPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                    val songPrefs = context.getSharedPreferences("$prefix$safeAlbumName", Context.MODE_PRIVATE)
                    val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
                    val timePrefs = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
                    val sourcePrefsSave = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
                    val idPrefsSave = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
                    if (!willSave) {
                        set.remove(safeAlbumName)
                        set.remove(ytPlaylistName)
                        songPrefs.edit().clear().commit()
                        coverPrefs.edit().remove(safeAlbumName).remove(ytPlaylistName).commit()
                        timePrefs.edit().remove(safeAlbumName).remove(ytPlaylistName).commit()
                        sourcePrefsSave.edit().remove(safeAlbumName).remove(ytPlaylistName).commit()
                        idPrefsSave.edit().remove(safeAlbumName).remove(ytPlaylistName).commit()
                        plPrefs.edit().remove("count_$safeAlbumName").remove("count_$ytPlaylistName").commit()
                        Toast.makeText(context, "Removed from Album", Toast.LENGTH_SHORT).show()
                    } else {
                        set.add(safeAlbumName)
                        val editor = songPrefs.edit()
                        detailsList.forEachIndexed { idx, track ->
                            val obj = org.json.JSONObject()
                            obj.put("id", track.id); obj.put("title", track.title); obj.put("name", track.title); obj.put("artist", track.artist); obj.put("imageUrl", track.thumbnailUrl); obj.put("downloadUrl", ""); obj.put("order_index", idx)
                            editor.putString(track.id, obj.toString())
                        }
                        editor.apply()
                        coverPrefs.edit().putString(safeAlbumName, displayImage).commit()
                        timePrefs.edit().putLong(safeAlbumName, System.currentTimeMillis()).commit()
                        val albumSourceLabel = if (com.musicplayer.lytrix.innertube.YouTube.hasLoginCookie() && ytmSyncEnabledOverlay && ytPlaylistId.isNotBlank()) {
                            "Album • YouTube Sync"
                        } else {
                            "YouTube"
                        }
                        sourcePrefsSave.edit().putString(safeAlbumName, albumSourceLabel).commit()
                        if (ytPlaylistId.isNotBlank()) idPrefsSave.edit().putString(safeAlbumName, ytPlaylistId).commit()
                        plPrefs.edit().putInt("count_$safeAlbumName", detailsList.size).commit()
                        Toast.makeText(context, "Saved to Album", Toast.LENGTH_SHORT).show()
                    }
                    plPrefs.edit().putStringSet("names", set).commit()
                    isSaved = willSave
                    if (ytPlaylistId.isNotBlank()) {
                        overlayScope.launch(Dispatchers.IO) {
                            com.musicplayer.lytrix.sync.YtmSyncMutations.syncCollectionSave(
                                context = context,
                                collectionId = ytPlaylistId,
                                playlistIdHint = ytAlbumPageDetails?.album?.playlistId,
                                isAlbum = true,
                                saved = willSave,
                                collectionTitle = safeAlbumName,
                            )
                        }
                    }
                },
                onDownloadAll = {
                    if (!isFullyDownloaded) {
                        requestDownloadWithAd(context, ytPlaylistName, isPlaylist = true) {
                            detailsList.forEach { track ->
                                if (!com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(context, track.id, track.title)) {
                                    com.musicplayer.lytrix.playback.OkHttpDownloader.startDownload(
                                        context, track.id, track.title, track.artist, track.thumbnailUrl, ""
                                    )
                                }
                            }
                            Toast.makeText(context, "Downloading tracks...", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onNavigateToArtist = { artistName ->
                    viewModel.closeYtPlaylist()
                    onNavigateToArtist(artistName)
                },
                onOpenOtherVersion = { otherAlbum ->
                    viewModel.loadYtPlaylistDetails(otherAlbum.browseId, "Album", otherAlbum.title)
                },
                onTrackClick = { _, playlist, startIdx ->
                    viewModel.playLytrixPlaylistWithAd(playlist, startIdx, context)
                },
                onTrackMenuClick = { jioSong ->
                    selectedBottomSong = jioSong
                    showBottomSheet = true
                },
                onPlayNext = {
                    viewModel.playNextYtPlaylist(context, ytPlaylistId, ytPlaylistType, ytPlaylistName)
                },
                bottomPadding = bottomListPadding,
            )
        } else {
            val isPodcastCollection = ytPlaylistType == "Podcast"
            MetroPlaylistScreen(
                viewModel = viewModel,
                playlistPage = ytPlaylistPageDetails,
                playlistTitle = ytPlaylistName,
                playlistId = ytPlaylistId,
                tracks = detailsList,
                isLoading = isYtPlaylistLoading,
                isSaved = isSaved,
                isFullyDownloaded = isFullyDownloaded,
                isPodcast = isPodcastCollection,
                onBack = { viewModel.closeYtPlaylist() },
                onToggleSave = { displayImage ->
                    val willSave = !isSaved
                    val safePlName = ytPlaylistName.replace('/', '_')
                    val set = plPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                    val songPrefs = context.getSharedPreferences("$prefix$safePlName", Context.MODE_PRIVATE)
                    val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
                    val timePrefs = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
                    val sourcePrefsSave = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
                    val idPrefsSave = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
                    if (!willSave) {
                        set.remove(safePlName)
                        set.remove(ytPlaylistName)
                        songPrefs.edit().clear().commit()
                        coverPrefs.edit().remove(safePlName).remove(ytPlaylistName).commit()
                        timePrefs.edit().remove(safePlName).remove(ytPlaylistName).commit()
                        sourcePrefsSave.edit().remove(safePlName).remove(ytPlaylistName).commit()
                        idPrefsSave.edit().remove(safePlName).remove(ytPlaylistName).commit()
                        plPrefs.edit().remove("count_$safePlName").remove("count_$ytPlaylistName").remove("editable_$safePlName").remove("editable_$ytPlaylistName").commit()
                        Toast.makeText(context, if (isPodcastCollection) "Removed from Podcast" else "Removed from Playlist", Toast.LENGTH_SHORT).show()
                    } else {
                        set.add(safePlName)
                        val editor = songPrefs.edit()
                        detailsList.forEachIndexed { idx, track ->
                            val obj = org.json.JSONObject()
                            obj.put("id", track.id); obj.put("title", track.title); obj.put("name", track.title); obj.put("artist", track.artist); obj.put("imageUrl", track.thumbnailUrl); obj.put("downloadUrl", ""); obj.put("order_index", idx)
                            if (!track.setVideoId.isNullOrBlank()) obj.put("setVideoId", track.setVideoId)
                            val entryKey = if (!track.setVideoId.isNullOrBlank()) "song_${track.id}_${track.setVideoId}" else track.id
                            editor.putString(entryKey, obj.toString())
                        }
                        editor.apply()
                        coverPrefs.edit().putString(safePlName, displayImage).commit()
                        timePrefs.edit().putLong(safePlName, System.currentTimeMillis()).commit()
                        val isSyncablePod = isPodcastCollection &&
                            com.musicplayer.lytrix.sync.YtmSyncMutations.isSyncableYouTubePodcastId(ytPlaylistId)
                        val plSourceLabel = if (
                            com.musicplayer.lytrix.innertube.YouTube.hasLoginCookie() &&
                            ytmSyncEnabledOverlay &&
                            ytPlaylistId.isNotBlank() &&
                            (!isPodcastCollection || isSyncablePod)
                        ) {
                            if (isPodcastCollection) "Podcast • YouTube Sync" else "Playlist • YouTube Sync"
                        } else {
                            "YouTube"
                        }
                        sourcePrefsSave.edit().putString(safePlName, plSourceLabel).commit()
                        if (ytPlaylistId.isNotBlank()) idPrefsSave.edit().putString(safePlName, ytPlaylistId).commit()
                        plPrefs.edit()
                            .putInt("count_$safePlName", detailsList.size)
                            .putBoolean("editable_$safePlName", ytPlaylistPageDetails?.playlist?.isEditable == true)
                            .commit()
                        Toast.makeText(context, if (isPodcastCollection) "Saved to Podcast" else "Saved to Playlist", Toast.LENGTH_SHORT).show()
                    }
                    plPrefs.edit().putStringSet("names", set).commit()
                    isSaved = willSave
                    val canSyncRemote = ytPlaylistId.isNotBlank() &&
                        (!isPodcastCollection || com.musicplayer.lytrix.sync.YtmSyncMutations.isSyncableYouTubePodcastId(ytPlaylistId))
                    if (canSyncRemote) {
                        overlayScope.launch(Dispatchers.IO) {
                            com.musicplayer.lytrix.sync.YtmSyncMutations.syncCollectionSave(
                                context = context,
                                collectionId = ytPlaylistId,
                                isAlbum = false,
                                isPodcast = isPodcastCollection,
                                saved = willSave,
                                collectionTitle = safePlName,
                            )
                        }
                    }
                },
                onDownloadAll = {
                    if (!isFullyDownloaded) {
                        requestDownloadWithAd(context, ytPlaylistName, isPlaylist = true) {
                            detailsList.forEach { track ->
                                if (!com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(context, track.id, track.title)) {
                                    com.musicplayer.lytrix.playback.OkHttpDownloader.startDownload(
                                        context, track.id, track.title, track.artist, track.thumbnailUrl, ""
                                    )
                                }
                            }
                            Toast.makeText(context, "Downloading tracks...", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onNavigateToArtist = { artistName ->
                    viewModel.closeYtPlaylist()
                    onNavigateToArtist(artistName)
                },
                onTrackClick = { _, playlist, startIdx ->
                    viewModel.playLytrixPlaylistWithAd(playlist, startIdx, context)
                },
                onTrackMenuClick = { jioSong ->
                    selectedBottomSong = if (isPodcastCollection) {
                        jioSong.copy(albumName = "Podcast")
                    } else jioSong
                    showBottomSheet = true
                },
                onPlayNext = {
                    viewModel.playNextYtPlaylist(context, ytPlaylistId, ytPlaylistType, ytPlaylistName)
                },
                bottomPadding = bottomListPadding,
            )
        }

        // Bottom Sheet (available for Album, Playlist, and Podcast)
        if (showBottomSheet && selectedBottomSong != null) {
                val selectedSong = selectedBottomSong!!
                val isDownloadedLocally = com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(
                    context,
                    selectedSong.id,
                    selectedSong.name
                )

                val isPodcastOverlay = ytPlaylistType == "Podcast" || selectedBottomSong?.albumName == "Podcast"
                val isAudiobookOverlay = ytPlaylistType == "Audiobook" || selectedBottomSong?.albumName == "Audiobook"
                val isShowOverlay = isPodcastOverlay || isAudiobookOverlay

                // 🔥 ম্যাজিক ১: আগে থেকেই লাইক করা আছে কি না তার রিয়েল-টাইম স্টেট
                val onlineLikedPrefs = if (isAudiobookOverlay) {
                    context.getSharedPreferences("online_liked_audiobooks", Context.MODE_PRIVATE)
                } else if (isPodcastOverlay) {
                    context.getSharedPreferences("online_liked_podcasts", Context.MODE_PRIVATE)
                } else {
                    context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
                }
                var isOnlineLiked by remember(selectedBottomSong) {
                    mutableStateOf(onlineLikedPrefs.getStringSet("liked_ids", emptySet())?.contains(selectedBottomSong!!.id) == true)
                }
                com.musicplayer.lytrix.ui.component.LytrixFluidBottomSheet(
                    onDismissRequest = { showBottomSheet = false; selectedBottomSong = null },
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(model = selectedBottomSong!!.imageUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)))
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = selectedBottomSong!!.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(text = selectedBottomSong!!.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, maxLines = 1)
                            }

                            // 🔥 ম্যাজিক ২: ডানপাশে লাইক বাটন এবং বাগ-ফ্রি সেভ লজিক
                            IconButton(onClick = {
                                val targetSong = selectedBottomSong!!
                                if (!isShowOverlay) {
                                    viewModel.toggleOnlineFavorite(context, targetSong)
                                    isOnlineLiked = !isOnlineLiked
                                } else {
                                    val currentLikedIds = onlineLikedPrefs.getStringSet("liked_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
                                    val songIdStr = targetSong.id
                                    if (isOnlineLiked) {
                                        currentLikedIds.remove(songIdStr)
                                        onlineLikedPrefs.edit()
                                            .remove("song_data_$songIdStr")
                                            .remove("podcast_data_$songIdStr")
                                            .remove("audiobook_data_$songIdStr")
                                            .putStringSet("liked_ids", currentLikedIds)
                                            .apply()
                                        isOnlineLiked = false
                                        Toast.makeText(context, "Removed from Liked Shows", Toast.LENGTH_SHORT).show()
                                    } else {
                                        currentLikedIds.add(songIdStr)
                                        val jsonObj = org.json.JSONObject()
                                        jsonObj.put("id", songIdStr)
                                        jsonObj.put("originalId", songIdStr)
                                        jsonObj.put("title", targetSong.name)
                                        jsonObj.put("title_original", targetSong.name)
                                        jsonObj.put("name", targetSong.name)
                                        jsonObj.put("subtitle", targetSong.artist)
                                        jsonObj.put("artist", targetSong.artist)
                                        jsonObj.put("publisher", targetSong.artist)
                                        jsonObj.put("image", targetSong.imageUrl)
                                        jsonObj.put("imageUrl", targetSong.imageUrl)
                                        jsonObj.put("url", targetSong.downloadUrl ?: "")
                                        jsonObj.put("downloadUrl", targetSong.downloadUrl ?: "")
                                        val editor = onlineLikedPrefs.edit()
                                            .putString("song_data_$songIdStr", jsonObj.toString())
                                            .putStringSet("liked_ids", currentLikedIds)
                                        if (isAudiobookOverlay) {
                                            editor.putString("audiobook_data_$songIdStr", jsonObj.toString())
                                        } else {
                                            editor.putString("podcast_data_$songIdStr", jsonObj.toString())
                                        }
                                        editor.apply()
                                        isOnlineLiked = true
                                        Toast.makeText(context, "Saved to Liked Shows", Toast.LENGTH_SHORT).show()
                                    }
                                    try { performSilentSync(context) } catch (e: Exception) { e.printStackTrace() }
                                }
                            }) {
                                Icon(
                                    imageVector = if (isOnlineLiked) androidx.compose.material.icons.Icons.Default.Favorite else androidx.compose.material.icons.Icons.Default.FavoriteBorder,
                                    contentDescription = "Like",
                                    tint = if (isOnlineLiked) Color.Red else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Spacer(modifier = Modifier.height(16.dp))
                        if (isShowOverlay) {
                            val epSong = selectedBottomSong!!
                            val laterPrefix = if (isAudiobookOverlay) "online_ab_" else "online_podcast_"
                            val laterName = if (isAudiobookOverlay) "Books for later" else "Episodes for later"
                            val laterPlaylistPrefs = context.getSharedPreferences("$laterPrefix$laterName", Context.MODE_PRIVATE)
                            val metaPrefKey = if (isAudiobookOverlay) "online_audiobooks_meta" else "online_podcasts_meta"
                            val laterIdsKey = if (isAudiobookOverlay) "books_for_later_ids" else "episodes_for_later_ids"
                            val laterPrefs = context.getSharedPreferences(metaPrefKey, Context.MODE_PRIVATE)
                            val laterSet = laterPrefs.getStringSet(laterIdsKey, emptySet())?.toMutableSet() ?: mutableSetOf()
                            val isSavedForLater = laterPlaylistPrefs.contains(epSong.id) || laterSet.contains(epSong.id)

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    LytrixBottomSheetListItem(
                                        icon = Icons.Default.PlaylistPlay,
                                        text = "Play next",
                                        onClick = {
                                            viewModel.playNextOnline(context, epSong)
                                            showBottomSheet = false
                                        }
                                    )
                                    LytrixBottomSheetListItem(
                                        icon = if (isSavedForLater) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        text = if (isSavedForLater) {
                                            if (isAudiobookOverlay) "Saved in Books for later" else "Saved in Episodes for later"
                                        } else {
                                            if (isAudiobookOverlay) "Save to Books for later" else "Save to Episodes for later"
                                        },
                                        onClick = {
                                            if (isSavedForLater) {
                                                laterSet.remove(epSong.id)
                                                laterPlaylistPrefs.edit().remove(epSong.id).apply()
                                                Toast.makeText(context, if (isAudiobookOverlay) "Removed from Books for Later" else "Removed from Episodes for Later", Toast.LENGTH_SHORT).show()
                                            } else {
                                                laterSet.add(epSong.id)
                                                val json = JSONObject().apply {
                                                    put("id", epSong.id)
                                                    put("name", epSong.name)
                                                    put("title", epSong.name)
                                                    put("artist", epSong.artist)
                                                    put("publisher", epSong.artist)
                                                    put("imageUrl", epSong.imageUrl)
                                                    put("downloadUrl", epSong.downloadUrl ?: "")
                                                    put("albumName", if (isAudiobookOverlay) "Audiobook" else "Podcast")
                                                }
                                                laterPlaylistPrefs.edit().putString(epSong.id, json.toString()).apply()
                                                Toast.makeText(context, if (isAudiobookOverlay) "Saved to Books for Later" else "Saved to Episodes for Later", Toast.LENGTH_SHORT).show()
                                            }
                                            laterPrefs.edit().putStringSet(laterIdsKey, laterSet).apply()
                                            try { performSilentSync(context) } catch(e: Exception){}
                                            showBottomSheet = false
                                        }
                                    )
                                    LytrixBottomSheetListItem(
                                        icon = Icons.Default.PlaylistAdd,
                                        text = "Add to playlist",
                                        onClick = {
                                            showBottomSheet = false
                                            showAddToShowsPlaylistDialog = epSong
                                        }
                                    )
                                    LytrixBottomSheetListItem(
                                        icon = Icons.Default.Info,
                                        text = "Details & Show Notes",
                                        onClick = {
                                            detailsSong = epSong
                                            showBottomSheet = false
                                        }
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                ) {
                                    LytrixBottomSheetListItem(
                                        icon = Icons.Default.Person,
                                        text = if (isAudiobookOverlay) "Go to Author" else "Go to Channel / Show",
                                        onClick = {
                                            showBottomSheet = false
                                            val cleanArtist = viewModel.cleanArtistDisplayName(epSong.artist)
                                            val target = if (isAudiobookOverlay) "AUDIOBOOK_$cleanArtist" else "PODCAST_$cleanArtist"
                                            onNavigateToArtist(target)
                                        }
                                    )
                                    LytrixBottomSheetListItem(
                                        icon = Icons.Default.Download,
                                        text = if (isAudiobookOverlay) "Download Audiobook" else "Download Episode",
                                        onClick = {
                                            downloadSongSecurely(context, epSong)
                                            showBottomSheet = false
                                        }
                                    )
                                    LytrixBottomSheetListItem(
                                        icon = Icons.Default.Share,
                                        text = "Share",
                                        onClick = {
                                            val shareUrl = "https://music.youtube.com/watch?v=${epSong.id}"
                                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(android.content.Intent.EXTRA_TEXT, "${epSong.name} - $shareUrl")
                                            }
                                            context.startActivity(android.content.Intent.createChooser(intent, "Share"))
                                            showBottomSheet = false
                                        }
                                    )
                                }
                            }
                        } else {
                        val isMetroGuest = viewModel.metroManager.roomRole.collectAsState().value == com.musicplayer.lytrix.listentogether.metro.MetroRoomRole.GUEST
                        val myFbStatus = viewModel.myRoomStatus.collectAsState().value
                        val isRoomGuest = isMetroGuest || (myFbStatus == "approved" || myFbStatus == "co_host")
                        val isJioSaavnItem = selectedBottomSong!!.downloadUrl.isNotBlank() ||
                            selectedBottomSong!!.imageUrl.contains("saavn", ignoreCase = true)
                        val isSpotifyOverlaySong = selectedBottomSong!!.id.startsWith("spotify_") ||
                            selectedBottomSong!!.imageUrl.contains("scdn.co", ignoreCase = true)
                        val ovPrimaryArtist = selectedBottomSong?.artist
                            ?.let { com.musicplayer.lytrix.utils.ArtistSeparatorManager.splitArtists(context, it).firstOrNull() }
                            ?.trim()
                            ?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
                        val ovBlockedCfg = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(context)
                        val ovArtistId = selectedBottomSong?.artistId?.takeIf { it.isNotBlank() }
                        val ovArtistBlocked = ovPrimaryArtist != null &&
                            com.musicplayer.lytrix.data.preferences.ContentFilterHelper.isArtistBlocked(
                                artistText = ovPrimaryArtist,
                                blockedArtists = ovBlockedCfg.blockedArtists,
                                artistId = ovArtistId,
                                blockedEntries = ovBlockedCfg.blockedArtistEntries,
                            )
                        YtSongMenuBody(
                            isDownloadedLocally = isDownloadedLocally,
                            isPinnedToSpeedDial = pinnedIds.contains(selectedBottomSong?.id ?: ""),
                            showPinToSpeedDial = !isJioSaavnItem && !isSpotifyOverlaySong,
                            showNotInterested = !isSpotifyOverlaySong,
                            isArtistBlocked = ovArtistBlocked,
                            onBlockArtist = ovPrimaryArtist?.let { targetArtist ->
                                {
                                    if (ovArtistBlocked) {
                                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.removeBlockedArtist(context, targetArtist, id = ovArtistId)
                                        Toast.makeText(context, "Unblocked \"$targetArtist\"", Toast.LENGTH_SHORT).show()
                                    } else {
                                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.addBlockedArtist(context, targetArtist, id = ovArtistId)
                                        Toast.makeText(context, "Blocked \"$targetArtist\"", Toast.LENGTH_SHORT).show()
                                    }
                                    showBottomSheet = false
                                }
                            },
                            isMetroGuest = isRoomGuest,
                            onSuggestToHost = {
                                selectedBottomSong?.let { jio ->
                                    val isSaavn = jio.downloadUrl.isNotBlank() || jio.imageUrl.contains("saavn", ignoreCase = true)
                                    val trackId = if (isSaavn) "saavn:${jio.id}" else jio.id
                                    val trackAlbum = if (isSaavn && jio.downloadUrl.isNotBlank()) "saavn_url:${jio.downloadUrl}" else "JioSaavn"
                                    viewModel.suggestTrackToActiveRoom(
                                        id = trackId,
                                        title = jio.name,
                                        artist = jio.artist,
                                        album = trackAlbum,
                                        thumbnail = jio.imageUrl,
                                        streamUrl = jio.downloadUrl ?: "",
                                        context = context
                                    )
                                }
                                showBottomSheet = false
                            },
                            onExportToStorage = {
                                selectedBottomSong?.let { songItem ->
                                    if (!isUserPremium(context)) {
                                        Toast.makeText(context, "👑 Save to Storage is exclusive to Lytrix Premium users!", Toast.LENGTH_LONG).show()
                                        return@let
                                    }
                                    Toast.makeText(context, "Saving...", Toast.LENGTH_SHORT).show()
                                    CoroutineScope(Dispatchers.IO).launch {
                                        val success = com.musicplayer.lytrix.playback.OkHttpDownloader.exportSongToStorage(
                                            context = context,
                                            songId = songItem.id,
                                            title = songItem.name,
                                            artist = songItem.artist
                                        )
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(
                                                context,
                                                if (success) "Saved to Music/Lytrix 🎵" else "Export failed",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                                showBottomSheet = false
                            },
                            onPlaylist = {
                                Toast.makeText(context, "Use main library to add to playlist", Toast.LENGTH_SHORT).show()
                                showBottomSheet = false
                            },
                            onShare = {
                                val songItem = selectedBottomSong!!
                                val shareUrl = if (isSpotifyOverlaySong) {
                                    "https://open.spotify.com/track/${songItem.id.removePrefix("spotify_")}"
                                } else {
                                    "https://music.youtube.com/watch?v=${songItem.id}"
                                }
                                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, shareUrl)
                                }
                                context.startActivity(android.content.Intent.createChooser(intent, "Share"))
                                showBottomSheet = false
                            },
                            onDetails = {
                                detailsSong = selectedBottomSong
                                showBottomSheet = false
                            },
                            onPlayNext = {
                                viewModel.playNextOnline(context, selectedBottomSong!!)
                                showBottomSheet = false
                            },
                            onDownloadToggle = {
                                if (isDownloadedLocally) {
                                    com.musicplayer.lytrix.playback.DownloadFileHelper.deleteSongFiles(context, selectedBottomSong!!.id, selectedBottomSong!!.name)
                                    context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE).edit().remove("song_${selectedBottomSong!!.id}").apply()
                                    Toast.makeText(context, "Removed from device", Toast.LENGTH_SHORT).show()
                                } else {
                                    downloadSongSecurely(context, selectedBottomSong!!)
                                }
                                showBottomSheet = false
                            },
                            onStartRadio = {
                                selectedBottomSong?.let { viewModel.startSongRadio(context, it) }
                                showBottomSheet = false
                            },
                            onGoToArtist = {
                                val target = selectedBottomSong!!
                                showBottomSheet = false
                                val directYtId = target.artistId?.takeIf { it.startsWith("UC") || it.startsWith("HC") }
                                val cleanArtist = viewModel.cleanArtistDisplayName(target.artist)
                                val parsedArtists = cleanArtist.split(",", " & ").map { it.trim() }.filter { it.isNotBlank() }
                                val spId = if (target.id.startsWith("spotify_") && com.musicplayer.lytrix.spotify.SpotifyPreferencesManager.isActive(context)) {
                                    com.musicplayer.lytrix.spotify.SpotifyRepository.findCachedSpotifyArtistId(target.id, parsedArtists.firstOrNull())
                                        ?: target.artistId?.removePrefix("spotify_artist_")?.takeIf { it.isNotBlank() && it != target.artistId }
                                } else null
                                when {
                                    !spId.isNullOrBlank() -> {
                                        viewModel.closeYtPlaylist()
                                        onNavigateToArtist("SPOTIFY_ARTIST|$spId|${parsedArtists.firstOrNull() ?: target.artist}")
                                    }
                                    directYtId != null -> {
                                        viewModel.closeYtPlaylist()
                                        onNavigateToArtist(directYtId)
                                    }
                                    !isJioSaavnItem && !target.id.startsWith("spotify_") && target.id.length == 11 -> {
                                        viewModel.closeYtPlaylist()
                                        viewModel.resolveAndOpenArtistForVideo(
                                            videoId = target.id,
                                            context = context,
                                            onNavigateToArtist = onNavigateToArtist,
                                            fallbackArtistName = parsedArtists.firstOrNull(),
                                        )
                                    }
                                    parsedArtists.isNotEmpty() -> {
                                        viewModel.closeYtPlaylist()
                                        onNavigateToArtist(parsedArtists.first())
                                    }
                                }
                            },
                            onViewAlbum = if (!isJioSaavnItem) {
                                {
                                    val target = selectedBottomSong
                                    showBottomSheet = false
                                    if (target != null) {
                                        viewModel.openAlbumForOnlineSong(context, target)
                                    }
                                }
                            } else null,
                            onPinToSpeedDial = {
                                selectedBottomSong?.let { song ->
                                    val isPinned = pinnedIds.contains(song.id)
                                    viewModel.toggleSpeedDial(PlayerViewModel.YtMusicTrack(
                                        id = song.id, title = song.name, artist = song.artist, thumbnailUrl = song.imageUrl
                                    ))
                                    val msg = if (isPinned) "Unpinned from Speed Dial" else "Pinned to Speed Dial"
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                                showBottomSheet = false
                            },
                            onNotInterested = {
                                val songToRemove = selectedBottomSong
                                showBottomSheet = false
                                songToRemove?.let { song ->
                                    viewModel.markSongNotInterested(song.id, song.name, song.artist, song.imageUrl)
                                    viewModel.triggerUndoSnackbar(song.id)
                                }
                            }
                        )
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
    }
}

@Composable
fun AlbumTrackRow(
    trackNumber: Int,
    title: String,
    artist: String,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) accentColor.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isCurrent && isPlaying) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Playing",
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            } else if (isCurrent) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Selected",
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = trackNumber.toString(),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isCurrent) accentColor else Color.White,
                fontSize = 15.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = artist,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
