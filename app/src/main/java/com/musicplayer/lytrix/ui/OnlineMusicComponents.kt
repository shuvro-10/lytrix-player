package com.musicplayer.lytrix.ui

import com.musicplayer.lytrix.ui.screens.album.MetroAlbumScreen
import com.musicplayer.lytrix.ui.screens.album.MetroPlaylistScreen
import com.musicplayer.lytrix.ui.screens.album.MetroSaavnCollectionScreen
import com.musicplayer.lytrix.ui.screens.downloads.DownloadsScreen
import com.musicplayer.lytrix.ui.screens.profile.ProfileBottomSheet
import com.musicplayer.lytrix.ui.screens.rewards.requestDownloadWithAd
import com.musicplayer.lytrix.ui.component.holidaySnowLedge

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

fun LytrixNavigationRail(
    currentBottomTab: String,
    onTabSelected: (String) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val railHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val tabs = listOf(
        Triple("HOME", Pair(com.musicplayer.lytrix.ui.icons.LytrixIcons.Outlined.Home, com.musicplayer.lytrix.ui.icons.LytrixIcons.Filled.Home), "Home"),
        Triple("EXPLORE", Pair(Icons.Outlined.Explore, Icons.Filled.Explore), "Explore"),
        Triple("SEARCH", Pair(com.musicplayer.lytrix.ui.icons.LytrixIcons.Outlined.Search, com.musicplayer.lytrix.ui.icons.LytrixIcons.Filled.Search), "Search"),
        Triple("LIBRARY", Pair(com.musicplayer.lytrix.ui.icons.LytrixIcons.Outlined.LibraryMusic, com.musicplayer.lytrix.ui.icons.LytrixIcons.Filled.LibraryMusic), "Library")
    )
    Column(
        modifier = modifier
            .width(72.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        tabs.forEach { (tabId, iconPair, label) ->
            val isSelected = currentBottomTab == tabId
            val railInteraction = remember { MutableInteractionSource() }
            val tabBg by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                animationSpec = tween(260),
                label = "railTabBg"
            )
            val iconTint by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = tween(260),
                label = "railIconTint"
            )
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = 34.dp)
                    .tactileSpringPress(railInteraction, 0.90f)
                    .clip(RoundedCornerShape(17.dp))
                    .background(tabBg)
                    .clickable(interactionSource = railInteraction, indication = ripple()) {
                        railHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onTabSelected(tabId)
                    },
                contentAlignment = Alignment.Center
            ) {
                com.musicplayer.lytrix.ui.icons.MorphingMetroIcon(
                    selected = isSelected,
                    outlinedIcon = iconPair.first,
                    filledIcon = iconPair.second,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LytrixTopAppBar(
    logoResId: Int,
    titleOverride: String? = null,
    useRailPadding: Boolean = true,
    onEventClick: () -> Unit = {},
    onHistoryClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        com.musicplayer.lytrix.ui.theme.SeasonalEventManager.ensureLoaded(context)
    }
    val eventState by com.musicplayer.lytrix.ui.theme.SeasonalEventManager.state.collectAsState()
    val eventActive = !eventState.isEnded()
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val topHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = if (isLandscape && useRailPadding) 88.dp else 16.dp, end = 16.dp, top = 0.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!titleOverride.isNullOrBlank()) {
            Text(
                text = titleOverride,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = logoResId),
                contentDescription = "Lytrix Logo",
                modifier = Modifier.height(if (isLandscape) 36.dp else 56.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            com.musicplayer.lytrix.ui.screens.settings.AnimatedSeasonalEventButton(
                isActive = eventActive,
                inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = eventState.eventTitle,
                onClick = {
                    topHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onEventClick()
                },
            )
            IconButton(
                onClick = {
                    topHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onHistoryClick()
                },
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(com.musicplayer.lytrix.ui.icons.LytrixIcons.Outlined.History, contentDescription = "History", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(
                onClick = {
                    topHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onProfileClick()
                },
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(com.musicplayer.lytrix.ui.icons.LytrixIcons.Outlined.AccountCircle, contentDescription = "Profile", tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// ==========================================

// 🔥 Helper & UI Components (Unified & Private)

// ==========================================

@Composable

private fun PremiumLibraryListItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBgColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(iconBgColor.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconBgColor, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = subtitle, color = Color.Gray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

@Composable

private fun LytrixPlaylistListCard(playlistName: String, sourceText: String = "Custom", thumbnailUrl: String, isSynced: Boolean = true, songCount: Int = 0, isPinned: Boolean = false, onClick: () -> Unit, onPlayClick: () -> Unit, onRenameClick: () -> Unit, onDeleteClick: () -> Unit, onPinClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.97f else 1.0f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "Scale")
    var showMenu by remember { mutableStateOf(false) }
    val isCustomPlaylist = sourceText.equals("Custom", ignoreCase = true) || sourceText.equals("Playlist", ignoreCase = true)
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(16.dp)).clickable(interactionSource = interactionSource, indication = null, onClick = onClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(model = thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(Color.DarkGray))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isPinned) { Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp).padding(end = 4.dp)) }
                Text(text = playlistName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.height(4.dp))
            when {
                sourceText.equals("Spotify", ignoreCase = true) -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = com.musicplayer.lytrix.R.drawable.ic_spotify),
                            contentDescription = "Spotify",
                            tint = Color(0xFF1DB954),
                            modifier = Modifier.size(14.dp).padding(end = 4.dp)
                        )
                        Text(
                            text = if (songCount > 0) "Spotify • $songCount tracks" else "Spotify • Tap to sync",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF1DB954), fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                sourceText.equals("YouTube", ignoreCase = true) -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = com.musicplayer.lytrix.R.drawable.ic_youtube_music),
                            contentDescription = "YouTube",
                            tint = Color(0xFFFF0033),
                            modifier = Modifier.size(14.dp).padding(end = 4.dp)
                        )
                        Text(
                            text = if (songCount > 0) "YouTube • $songCount tracks" else "YouTube • Tap to sync",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFFF4D6D), fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                sourceText.equals("JioSaavn", ignoreCase = true) -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = com.musicplayer.lytrix.R.drawable.ic_jiosaavn),
                            contentDescription = "JioSaavn",
                            tint = Color(0xFF2BC5B4),
                            modifier = Modifier.size(14.dp).padding(end = 4.dp)
                        )
                        Text(
                            text = if (songCount > 0) "JioSaavn • $songCount tracks" else "JioSaavn • Tap to sync",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF2BC5B4), fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                else -> {
                    val label = if (sourceText.equals("Custom", ignoreCase = true)) "Playlist" else sourceText
                    Text(text = "$label • ${songCount.coerceAtLeast(0)} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Box {
            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(36.dp)) { Icon(Icons.Default.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                DropdownMenuItem(text = { Text(if (isPinned) "Unpin" else "Pin to top", color = MaterialTheme.colorScheme.onSurface) }, onClick = { showMenu = false; onPinClick() })
                if (isCustomPlaylist) {
                    DropdownMenuItem(text = { Text("Rename Playlist", color = MaterialTheme.colorScheme.onSurface) }, onClick = { showMenu = false; onRenameClick() })
                }
                DropdownMenuItem(text = { Text("Delete", color = MaterialTheme.colorScheme.error) }, onClick = { showMenu = false; onDeleteClick() })
            }
        }
    }
}
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

@Composable

fun LytrixPlaylistGridCard(playlistName: String, sourceText: String = "Custom", songCount: Int, thumbnailUrl: String, isPinned: Boolean = false, onClick: () -> Unit, onPlayClick: () -> Unit, onRenameClick: () -> Unit, onDeleteClick: () -> Unit, onPinClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.97f else 1.0f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "PlaylistGridCardScale")
    var showMenu by remember { mutableStateOf(false) }
    val isCustomPlaylist = sourceText.equals("Custom", ignoreCase = true) || sourceText.equals("Playlist", ignoreCase = true)
    Column(modifier = Modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainer).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(24.dp)).combinedClickable(interactionSource = interactionSource, indication = null, onClick = onClick, onLongClick = { showMenu = true }).padding(12.dp)) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp))) {
            AsyncImage(model = thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().background(Color.DarkGray))
            Box(modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable(onClick = onPlayClick), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
            }
            if (isPinned) {
                Box(modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = playlistName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        when {
            sourceText.equals("Spotify", ignoreCase = true) -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = com.musicplayer.lytrix.R.drawable.ic_spotify),
                        contentDescription = "Spotify",
                        tint = Color(0xFF1DB954),
                        modifier = Modifier.size(13.dp).padding(end = 4.dp)
                    )
                    Text(
                        text = if (songCount > 0) "Spotify • $songCount tracks" else "Spotify • Tap to sync",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF1DB954), fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            sourceText.equals("YouTube", ignoreCase = true) -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = com.musicplayer.lytrix.R.drawable.ic_youtube_music),
                        contentDescription = "YouTube",
                        tint = Color(0xFFFF0033),
                        modifier = Modifier.size(13.dp).padding(end = 4.dp)
                    )
                    Text(
                        text = if (songCount > 0) "YouTube • $songCount tracks" else "YouTube • Tap to sync",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFFF4D6D), fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            sourceText.equals("JioSaavn", ignoreCase = true) -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = com.musicplayer.lytrix.R.drawable.ic_jiosaavn),
                        contentDescription = "JioSaavn",
                        tint = Color(0xFF2BC5B4),
                        modifier = Modifier.size(13.dp).padding(end = 4.dp)
                    )
                    Text(
                        text = if (songCount > 0) "JioSaavn • $songCount tracks" else "JioSaavn • Tap to sync",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF2BC5B4), fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            else -> {
                val label = if (sourceText.equals("Custom", ignoreCase = true)) "Playlist" else sourceText
                Text(text = "$label • ${songCount.coerceAtLeast(0)} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            DropdownMenuItem(text = { Text(if (isPinned) "Unpin" else "Pin to top", color = MaterialTheme.colorScheme.onSurface) }, onClick = { showMenu = false; onPinClick() })
            if (isCustomPlaylist) {
                DropdownMenuItem(text = { Text("Rename Playlist", color = MaterialTheme.colorScheme.onSurface) }, onClick = { showMenu = false; onRenameClick() })
            }
            DropdownMenuItem(text = { Text("Delete", color = MaterialTheme.colorScheme.error) }, onClick = { showMenu = false; onDeleteClick() })
        }
    }
}

@Composable

private fun LytrixArtistCard(name: String, thumbnailUrl: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(16.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(model = thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.DarkGray))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = "Artist", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable

private fun LytrixAlbumCard(title: String, artist: String, thumbnailUrl: String) {
    Column(modifier = Modifier.fillMaxWidth()) { // 🔥 এখানকার ফাঁকা clickable মুছে দেওয়া হয়েছে
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(22.dp))) {
            AsyncImage(model = thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().background(Color.DarkGray))
            Box(modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {

                // 🔥 এখানকার ফাঁকা clickable ও মুছে দেওয়া হয়েছে
                Icon(painter = painterResource(id = android.R.drawable.ic_media_play), contentDescription = null, tint = Color.Black, modifier = Modifier.size(12.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = artist, style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun LytrixBottomSheetListItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: () -> Unit = {}) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = text, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable

internal fun PremiumMenuSquareButton(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.aspectRatio(1.2f).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = text, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable

internal fun YTMusicChip(text: String, isSelected: Boolean, onClick: () -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current
    val unselectedBg = if (isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerHigh
    val unselectedText = if (isDark) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onSurface
    val unselectedBorder = if (isDark) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val chipBg by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else unselectedBg,
        animationSpec = tween(250),
        label = "chipBg"
    )
    val chipContentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else unselectedText,
        animationSpec = tween(250),
        label = "chipText"
    )
    val chipBorderColor by animateColorAsState(
        targetValue = if (isSelected) Color.Transparent else unselectedBorder,
        animationSpec = tween(250),
        label = "chipBorder"
    )
    val isWinterFrostChip = com.musicplayer.lytrix.ui.component.rememberIsWinterFrostActiveFor(
        com.musicplayer.lytrix.ui.component.FrostedIceMath.FrostTarget.TABS_NAV
    )
    Box(
        modifier = Modifier
            .then(
                if (isSelected) {
                    Modifier.holidaySnowLedge(
                        id = "online_explore_chip_$text",
                        cornerRadius = 50.dp,
                        open = true,
                    )
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(50))
            .background(chipBg)
            .border(1.dp, chipBorderColor, RoundedCornerShape(50))
            .clickable {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        com.musicplayer.lytrix.ui.component.FrostedIceSkatersOverlay(
            modifier = Modifier.matchParentSize(),
            cornerRadius = 20.dp,
            isLightSurface = !isDark,
            compact = true,
            skaterCount = 0,
            enabled = isSelected && isWinterFrostChip,
        )
        Text(
            text = text,
            color = if (isSelected && isWinterFrostChip && isDark) Color.White else chipContentColor,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
internal class BannerCounter(val scope: String = "main")

internal fun LazyListScope.rowWithBanner(counter: BannerCounter, content: @Composable () -> Unit) {
    item { content() }
}

internal fun <T> LazyListScope.itemsWithBanner(list: List<T>, scope: String = "main", content: @Composable (T) -> Unit) {
    items(list) { value ->
        content(value)
    }
}

@Composable

private fun HorizontalSongSection(title: String, songs: List<JioSaavnSong>, viewModel: PlayerViewModel, onBgColor: Color, onMoreClick: (JioSaavnSong) -> Unit) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(text = title, color = onBgColor, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(songs) { song ->
                val curOnlineSong = viewModel.currentSong.collectAsState().value
                val isCurOnlinePlaying = viewModel.isPlaying.collectAsState().value
                val isThisOnlineActive = curOnlineSong != null && (curOnlineSong.id.toString() == song.id || curOnlineSong.originalId == song.id || (curOnlineSong.title.equals(song.name, ignoreCase = true) && curOnlineSong.artist.equals(song.artist, ignoreCase = true)))
                Column(modifier = Modifier.animateItem().width(135.dp)) {
                    Box(modifier = Modifier.size(135.dp).clip(RoundedCornerShape(12.dp)).bouncePress().clickable { viewModel.playOnlineSongWithAd(context, song, songs) }) {
                        AsyncImage(model = coil.request.ImageRequest.Builder(LocalContext.current).data(song.imageUrl).crossfade(true).build(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().background(onBgColor.copy(alpha = 0.1f)))
                        if (isThisOnlineActive) {
                            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                                LytrixEqualizerWaves(isPlaying = isCurOnlinePlaying, barColor = Color.White, maxHeight = 24.dp, barWidth = 4.dp, spacing = 3.dp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = song.name, color = onBgColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(text = song.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onMoreClick(song) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

@Composable

internal fun HorizontalYtMusicSection(
    title: String,
    tracks: List<PlayerViewModel.YtMusicTrack>,
    viewModel: PlayerViewModel,
    onBgColor: Color,
    subtitle: String? = null,
    iconUrl: String? = null,
    artistId: String? = null,
    onNavigateToArtist: (String) -> Unit = {},
    onMoreClick: (PlayerViewModel.YtMusicTrack) -> Unit
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp).clickable(enabled = artistId != null) { artistId?.let { onNavigateToArtist(it) } }) {
            if (iconUrl != null) {
                coil.compose.AsyncImage(
                    model = iconUrl,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                if (subtitle != null) {
                    Text(
                        text = subtitle.uppercase(),
                        color = onBgColor.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Text(text = title, color = onBgColor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            if (artistId != null) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = onBgColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(tracks, key = { it.id }) { track ->

                // 🔥 ম্যাজিক ফিক্স: Album • 2023 বা Podcast থাকলেও ধরবে!
                val isEpisode = track.itemType == "Episode"
                val isAlbum = track.itemType == "Album" || (!isEpisode && track.artist.contains("Album", ignoreCase = true))
                val isPodcast = track.itemType == "Podcast" || (!isEpisode && (track.id.startsWith("MPSP") || track.artist.startsWith("Podcast")))
                val isPlaylist = track.itemType == "Playlist" || (!isEpisode && !isPodcast && !isAlbum && (track.artist.contains("Playlist", ignoreCase = true) || track.artist.contains("Station", ignoreCase = true)))
                val isArtist = track.itemType == "Artist" || track.itemType == "Profile" || (!isEpisode && !isPodcast && track.artist.contains("Artist", ignoreCase = true))
                val isPlaylistOrAlbum = !isEpisode && (isAlbum || isPodcast || isPlaylist || isArtist)
                val curPlayingSong = viewModel.currentSong.collectAsState().value
                val isCurPlaying = viewModel.isPlaying.collectAsState().value
                val isThisTrackActive = !isPlaylistOrAlbum && curPlayingSong != null && (
                    (track.id.isNotBlank() && (
                        curPlayingSong.originalId == track.id ||
                        curPlayingSong.id.toString() == track.id ||
                        curPlayingSong.uriString.contains(track.id)
                    )) ||
                    (curPlayingSong.title.equals(track.title, ignoreCase = true) && curPlayingSong.artist.equals(track.artist, ignoreCase = true))
                )
                Column(modifier = Modifier.width(135.dp)) {
                    Box(modifier = Modifier.size(135.dp).clip(RoundedCornerShape(12.dp)).bouncePress().pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                if (isEpisode) {
                                    val cleanArtist = viewModel.cleanArtistDisplayName(track.artist)
                                    val lytrixSong = com.musicplayer.lytrix.LytrixSongItem(videoId = track.id, title = track.title, artist = cleanArtist, duration = "", thumbnailUrl = track.thumbnailUrl)
                                    viewModel.playLytrixSongWithAd(lytrixSong, context)
                                } else if (isPlaylistOrAlbum) {
                                    if (isArtist) onNavigateToArtist(track.id)
                                    else {
                                        globalActiveYtCover = track.thumbnailUrl ?: ""
                                        val type = if (isAlbum) "Album" else if (isPodcast) "Podcast" else "Playlist"
                                        viewModel.loadYtPlaylistDetails(track.id, type, track.title)
                                    }
                                } else {
                                    val songsOnly = tracks.filter { t -> 
                                        t.itemType != "Playlist" && t.itemType != "Album" && t.itemType != "Podcast" && t.itemType != "Artist" &&
                                        !t.artist.contains("Playlist", ignoreCase = true) && 
                                        !t.artist.contains("Album", ignoreCase = true) && 
                                        !t.artist.contains("Station", ignoreCase = true) &&
                                        !t.artist.startsWith("Podcast") &&
                                        !t.artist.contains("Artist", ignoreCase = true)
                                    }
                                    val safeIndex = songsOnly.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: 0
                                    viewModel.playLytrixPlaylistWithAd(songsOnly.ifEmpty { listOf(track) }, safeIndex, context)
                                }
                            },
                            onLongPress = {
                                if (isPlaylistOrAlbum) {
                                    onMoreClick(track)
                                }
                            }
                        )
                    }) {
                        AsyncImage(
                            model = coil.request.ImageRequest.Builder(LocalContext.current).data(track.thumbnailUrl).crossfade(true).build(),
                            contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().blur(16.dp).background(Color.Black.copy(alpha = 0.4f))
                        )
                        AsyncImage(
                            model = coil.request.ImageRequest.Builder(LocalContext.current).data(track.thumbnailUrl).crossfade(true).build(),
                            contentDescription = null, contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isThisTrackActive) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                LytrixEqualizerWaves(isPlaying = isCurPlaying, barColor = Color.White, maxHeight = 24.dp, barWidth = 4.dp, spacing = 3.dp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = track.title, color = onBgColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = if (com.musicplayer.lytrix.ui.theme.LocalAppearanceSettings.current.multilineSongTitles) 2 else 1, overflow = TextOverflow.Ellipsis)
                            Text(text = track.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!isPlaylistOrAlbum) {
                            IconButton(onClick = { onMoreClick(track) }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable

private fun LytrixQuickPicksSection(title: String, tracks: List<PlayerViewModel.YtMusicTrack>, viewModel: PlayerViewModel, context: android.content.Context, onMoreClick: (PlayerViewModel.YtMusicTrack) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(text = title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(tracks, key = { it.id }) { track ->
                Box(
                    modifier = Modifier.animateItem().width(300.dp).height(200.dp).clip(RoundedCornerShape(16.dp)).clickable {
                        viewModel.playLytrixPlaylistWithAd(tracks, tracks.indexOf(track).takeIf { it >= 0 } ?: 0, context)
                    }
                ) {
                    AsyncImage(model = track.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f)), startY = 100f)))
                    IconButton(onClick = { onMoreClick(track) }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color.White)
                    }
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        Text(text = track.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = track.artist, color = Color.LightGray, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable

private fun MusicVideoSection(title: String, tracks: List<PlayerViewModel.YtMusicTrack>, viewModel: PlayerViewModel, context: android.content.Context) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(text = title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(tracks) { track ->
                Column(modifier = Modifier.width(260.dp).clickable {
                    val lytrixSong = com.musicplayer.lytrix.LytrixSongItem(videoId = track.id, title = track.title, artist = track.artist, duration = "", thumbnailUrl = track.thumbnailUrl)
                    viewModel.playLytrixSongWithAd(lytrixSong, context)
                }) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f/9f).clip(RoundedCornerShape(12.dp))) {
                        AsyncImage(model = track.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        Box(modifier = Modifier.align(Alignment.Center).size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = track.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = if (com.musicplayer.lytrix.ui.theme.LocalAppearanceSettings.current.multilineSongTitles) 2 else 1, overflow = TextOverflow.Ellipsis)
                    Text(text = track.artist, color = Color.Gray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable

private fun HorizontalPodcastSection(title: String, episodes: List<com.musicplayer.lytrix.PodcastEpisode>, viewModel: PlayerViewModel, onBgColor: Color, context: Context, isRadio: Boolean = false, isAudiobook: Boolean = false) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(text = title, color = onBgColor, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(episodes) { episode ->
                var isDownloadedLocally by remember { mutableStateOf(false) }
                val file = remember(episode.id) { File(context.getExternalFilesDir(Environment.DIRECTORY_PODCASTS), "${episode.id}.mp3") }
                val abFile = remember(episode.id) { File(context.getExternalFilesDir(Environment.DIRECTORY_PODCASTS), "AB_${episode.id}.mp3") }
                LaunchedEffect(episode.id) { isDownloadedLocally = file.exists() || abFile.exists() }
                val prefKey = if(isAudiobook) "online_liked_audiobooks" else "online_liked_podcasts"
                val prefs = context.getSharedPreferences(prefKey, Context.MODE_PRIVATE)
                var isLiked by remember(episode.id) { mutableStateOf(prefs.getStringSet("liked_ids", mutableSetOf())?.contains(episode.id) == true) }
                Column(modifier = Modifier.width(135.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(135.dp).clip(RoundedCornerShape(12.dp)).bouncePress().clickable {
                        if (isAudiobook) viewModel.playAudiobookWithAd(context, episode, episodes)
                        else viewModel.playPodcastWithAd(context, episode, episodes, isRadio)
                    }) {
                        AsyncImage(model = coil.request.ImageRequest.Builder(LocalContext.current).data(episode.image).crossfade(true).build(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().background(onBgColor.copy(alpha = 0.1f)))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = episode.title_original ?: "Unknown", color = onBgColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!isRadio) {
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Like", tint = if(isLiked) Color.Red else Color.Gray, modifier = Modifier.size(20.dp).clickable { if (isAudiobook) toggleAudiobookFavorite(context, episode) else togglePodcastFavorite(context, episode); isLiked = !isLiked })
                            Icon(Icons.Default.Download, contentDescription = "Download", tint = Color.Gray, modifier = Modifier.size(20.dp).clickable { if(!isDownloadedLocally) { if (isAudiobook) downloadAudiobookSecurely(context, episode) else downloadPodcastSecurely(context, episode); isDownloadedLocally = true } })
                            Icon(Icons.Default.PlaylistAdd, contentDescription = "Playlist", tint = Color.Gray, modifier = Modifier.size(20.dp).clickable { Toast.makeText(context, "Feature coming soon", Toast.LENGTH_SHORT).show() })
                        }
                    }
                }
            }
        }
    }
}

@Composable

private fun HorizontalAudiobookSection(title: String, episodes: List<com.musicplayer.lytrix.PodcastEpisode>, viewModel: PlayerViewModel, onBgColor: Color, context: Context) {
    HorizontalPodcastSection(title, episodes, viewModel, onBgColor, context, isRadio = false, isAudiobook = true)
}

@Composable

internal fun LottieErrorStateScreen(state: PlayerViewModel.OnlineUiState.Error, onRetry: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = state.message, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onRetry, shape = RoundedCornerShape(24.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.White)) { Text("Retry Connection", color = Color.Black, fontWeight = FontWeight.ExtraBold) }
    }
}

@Composable

internal fun LytrixMediaDetailHero(
    title: String,
    songCount: Int,
    thumbnailUrl: String,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onScrollToList: (() -> Unit)? = null,
) {
    val totalMins = songCount * 4
    val hrs = totalMins / 60
    val mins = totalMins % 60
    val timeString = if (hrs > 0) "$hrs hr $mins min" else "$mins min"
    Box(modifier = Modifier.fillMaxWidth().height(420.dp).background(Color(0xFF030303))) {
        if (thumbnailUrl.isNotEmpty()) { AsyncImage(model = coil.request.ImageRequest.Builder(LocalContext.current).data(thumbnailUrl).crossfade(true).build(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.4f), 0.2f to Color.Transparent, 0.5f to Color.Transparent, 0.8f to Color(0xFF030303).copy(alpha = 0.8f), 1f to Color(0xFF030303))))
        Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = title, color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "$songCount songs  •  $timeString", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onShuffle, modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) { Icon(Icons.Default.Shuffle, contentDescription = "Shuffle", tint = Color.White, modifier = Modifier.size(22.dp)) }
                Spacer(modifier = Modifier.width(16.dp))
                Button(onClick = onPlay, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black), contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp), modifier = Modifier.height(52.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Play", modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                if (onScrollToList != null) {
                    Spacer(modifier = Modifier.width(16.dp))
                    IconButton(onClick = onScrollToList, modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) { Icon(Icons.Default.List, contentDescription = "List", tint = Color.White, modifier = Modifier.size(22.dp)) }
                }
            }
        }
    }
}

@Composable

private fun LytrixSongListItem(title: String, artist: String, duration: String, thumbnailUrl: String, isActive: Boolean = false, isPlaying: Boolean = false, onClick: () -> Unit, onMoreClick: () -> Unit) {
    val cornerRadius = if (isActive) 36.dp else 24.dp
    val thumbCorner = if (isActive) 26.dp else 10.dp
    val cardBgColor = if (isActive) Color(0xFF381E72) else Color.Transparent
    val titleColor = if (isActive) Color(0xFFEADDFF) else Color.White
    val artistColor = if (isActive) Color(0xFFEADDFF).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.6f)
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(cornerRadius)).background(cardBgColor).clickable(onClick = onClick).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(thumbCorner)), contentAlignment = Alignment.Center) {
            AsyncImage(model = thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (isActive) { Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)), contentAlignment = Alignment.Center) { Icon(imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) } }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = titleColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = artist, color = artistColor, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {

            // 🔥 ম্যাজিক ফিক্স: ডিউরেশন ফাঁকা থাকলে এই ধূসর বক্সটা আর দেখাবে না!
            if (duration.isNotBlank()) {
                Box(modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = if (isActive) 0.2f else 0.1f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(text = duration, color = titleColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.MoreVert, contentDescription = "More", tint = titleColor) }
        }
    }
}
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

@Composable

internal fun PremiumOnlineSongItem(
    song: JioSaavnSong,
    onBgColor: Color,
    cardBgColor: Color,
    viewModel: PlayerViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit
) {
    val context = LocalContext.current
    var isDownloadedLocally by remember(song.id) { mutableStateOf(false) }
    val coverData = remember(song.id, song.name, song.imageUrl) {
        val resolved = com.musicplayer.lytrix.playback.DownloadFileHelper.resolveCoverFile(context, song.id, song.name)
        resolved ?: song.imageUrl
    }
    LaunchedEffect(song.id) {
        isDownloadedLocally = com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(context, song.id, song.name)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBgColor)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .bouncePress()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val curOnlineSong = viewModel.currentSong.collectAsState().value
        val isCurOnlinePlaying = viewModel.isPlaying.collectAsState().value
        val isThisOnlineActive = curOnlineSong != null && (curOnlineSong.id.toString() == song.id || curOnlineSong.originalId == song.id || (curOnlineSong.title.equals(song.name, ignoreCase = true) && curOnlineSong.artist.equals(song.artist, ignoreCase = true)))
        Box(modifier = Modifier.size(56.dp)) {
            AsyncImage(
                model = coil.request.ImageRequest.Builder(LocalContext.current)
                    .data(coverData)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.DarkGray)
            )
            if (isThisOnlineActive) {
                Box(
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    LytrixEqualizerWaves(isPlaying = isCurOnlinePlaying, barColor = Color.White, maxHeight = 16.dp, barWidth = 3.dp, spacing = 2.dp)
                }
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.name,
                color = onBgColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (song.id.startsWith("spotify_") || song.imageUrl.contains("scdn.co", ignoreCase = true)) {
                    Icon(
                        painter = painterResource(id = com.musicplayer.lytrix.R.drawable.ic_spotify),
                        contentDescription = "Spotify",
                        tint = Color(0xFF1DB954),
                        modifier = Modifier.size(12.dp).padding(end = 3.dp)
                    )
                }
                Text(
                    text = song.artist,
                    color = Color.Gray,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (isDownloadedLocally) {
            Icon(
                Icons.Default.DownloadDone,
                contentDescription = "Downloaded",
                tint = Color(0xFF00E676),
                modifier = Modifier.size(20.dp).padding(end = 4.dp)
            )
        }
        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More",
                tint = Color.Gray
            )
        }
    }
}

@Composable

internal fun PodcastEpisodeItem(episode: com.musicplayer.lytrix.PodcastEpisode, isLiked: Boolean, isDownloadedView: Boolean, onBgColor: Color, cardBgColor: Color, onClick: () -> Unit, onLikeClick: () -> Unit, onDownloadClick: () -> Unit) {
    val context = LocalContext.current
    var isDownloadedLocally by remember(episode.id) { mutableStateOf(false) }
    val file = remember(episode.id) { File(context.getExternalFilesDir(Environment.DIRECTORY_PODCASTS), "${episode.id}.mp3") }
    val abFile = remember(episode.id) { File(context.getExternalFilesDir(Environment.DIRECTORY_PODCASTS), "AB_${episode.id}.mp3") }
    LaunchedEffect(episode.id) { isDownloadedLocally = file.exists() || abFile.exists() }
    var showMenu by remember { mutableStateOf(false) }
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(cardBgColor).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(model = coil.request.ImageRequest.Builder(LocalContext.current).data(episode.image).crossfade(true).build(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).background(Color.DarkGray))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = episode.title_original ?: "Unknown", color = onBgColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = episode.podcast?.publisher_original ?: "Unknown", color = Color.Gray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box {
            IconButton(onClick = { showMenu = true }) { Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More", tint = Color.Gray) }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(cardBgColor)) {
                if (isDownloadedLocally) {
                    DropdownMenuItem(text = { Text("Remove from device", color = Color.Red.copy(alpha = 0.9f)) }, onClick = { if (file.exists()) file.delete(); if (abFile.exists()) abFile.delete(); onDownloadClick(); isDownloadedLocally = false; Toast.makeText(context, "Removed", Toast.LENGTH_SHORT).show(); showMenu = false })
                } else {
                    DropdownMenuItem(text = { Text("Download", color = Color.White) }, onClick = { if (episode.audio?.contains("audiobook", ignoreCase = true) == true) downloadAudiobookSecurely(context, episode) else downloadPodcastSecurely(context, episode); isDownloadedLocally = true; showMenu = false })
                }
                DropdownMenuItem(text = { Text(if (isLiked) "Remove from Liked" else "Like", color = Color.White) }, onClick = { onLikeClick(); showMenu = false })
            }
        }
    }
}

private fun startSingleDownloadDirect(context: Context, song: JioSaavnSong) {
    val isYtSong = !song.imageUrl.contains("saavn", ignoreCase = true)
    // আগের মতোই: আইডি নষ্ট থাকলে ছবির লিংক থেকে আসল ইউটিউব আইডি বের করবে
    val realId = if (isYtSong && song.imageUrl.contains("ytimg.com/vi/")) {
        song.imageUrl.substringAfter("vi/").substringBefore("/")
    } else {
        song.id
    }
    val useDirectUrl = !isYtSong && song.downloadUrl.isNotBlank()
    com.musicplayer.lytrix.playback.OkHttpDownloader.startDownload(
        context = context,
        songId = realId,
        title = song.name,
        artist = song.artist,
        imageUrl = song.imageUrl,
        providedUrl = if (useDirectUrl) song.downloadUrl else ""
    )
}

internal fun downloadSongSecurely(context: Context, song: JioSaavnSong) {
    requestDownloadWithAd(context, song.name, isPlaylist = false) {
        startSingleDownloadDirect(context, song)
        Toast.makeText(context, "Download Started 🚀", Toast.LENGTH_SHORT).show()
    }
}

internal fun downloadSongsBatchSecurely(
    context: Context,
    collectionTitle: String,
    songs: List<JioSaavnSong>,
) {
    val toDownload = songs.filter {
        !com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(context, it.id, it.name)
    }
    if (toDownload.isEmpty()) {
        Toast.makeText(context, "All tracks are already downloaded!", Toast.LENGTH_SHORT).show()
        return
    }
    requestDownloadWithAd(context, collectionTitle, isPlaylist = true) {
        toDownload.forEach { song -> startSingleDownloadDirect(context, song) }
        Toast.makeText(context, "Downloading ${toDownload.size} tracks...", Toast.LENGTH_SHORT).show()
    }
}

internal fun downloadPodcastSecurely(context: Context, episode: com.musicplayer.lytrix.PodcastEpisode) {
    val title = episode.title_original ?: "Podcast_Episode"
    val id = episode.id ?: System.currentTimeMillis().toString()
    if (episode.audio.isNullOrBlank()) {
        val fakeSong = JioSaavnSong(id, title, episode.podcast?.publisher_original ?: "Podcast", episode.image ?: "", "")
        downloadSongSecurely(context, fakeSong)
        return
    }

    // 🔥 OkHttpDownloader দিয়ে ডাউনলোড হবে এবং 'Others' ট্যাবে যাবে
    com.musicplayer.lytrix.playback.OkHttpDownloader.startDownload(
        context = context,
        songId = id,
        title = title,
        artist = episode.podcast?.publisher_original ?: "Podcast",
        imageUrl = episode.image ?: "",
        providedUrl = episode.audio,
        source = com.musicplayer.lytrix.playback.DownloadSource.OTHERS
    )

    // ডাটাবেজে এন্ট্রি রাখা
    CoroutineScope(Dispatchers.IO).launch {
        val db = com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
        val canonicalFile = com.musicplayer.lytrix.playback.DownloadFileHelper.canonicalAudioFile(context, id, title)
        val path = canonicalFile?.absolutePath ?: ""
        val entity = com.musicplayer.lytrix.db.PodcastEntity(
            id = id, title = title, publisher = episode.podcast?.publisher_original ?: "Unknown",
            audioUrl = episode.audio, image = episode.image ?: "", durationMs = (episode.audio_length_sec ?: 0) * 1000L,
            downloadPath = path, language = "Unknown", isDownloaded = true, addedTime = System.currentTimeMillis()
        )
        db.podcastDao().insertPodcast(entity)
    }
    Toast.makeText(context, "Podcast Download Started 🎙️", Toast.LENGTH_SHORT).show()
}

internal fun togglePodcastFavorite(context: Context, episode: com.musicplayer.lytrix.PodcastEpisode) {
    val prefs = context.getSharedPreferences("online_liked_podcasts", Context.MODE_PRIVATE)
    val oldSet = prefs.getStringSet("liked_ids", emptySet()) ?: emptySet()
    val newSet = java.util.HashSet<String>(oldSet)
    val episodeId = episode.id ?: return
    if (newSet.contains(episodeId)) {
        newSet.remove(episodeId)
        prefs.edit()
            .remove("podcast_data_$episodeId")
            .remove("song_data_$episodeId")
            .putStringSet("liked_ids", newSet)
            .apply()
        Toast.makeText(context, "Removed from Liked Podcasts", Toast.LENGTH_SHORT).show()
        try { /* performSilentSync(context) */ } catch(e: Exception){}
    } else {
        newSet.add(episodeId)
        val jsonObj = org.json.JSONObject()
        jsonObj.put("id", episodeId)
        jsonObj.put("title", episode.title_original ?: "")
        jsonObj.put("title_original", episode.title_original ?: "")
        jsonObj.put("name", episode.title_original ?: "")
        jsonObj.put("audio", episode.audio ?: "")
        jsonObj.put("url", episode.audio ?: "")
        jsonObj.put("downloadUrl", episode.audio ?: "")
        jsonObj.put("image", episode.image ?: "")
        jsonObj.put("imageUrl", episode.image ?: "")
        jsonObj.put("audio_length_sec", episode.audio_length_sec ?: 0)
        jsonObj.put("publisher", episode.podcast?.publisher_original ?: "")
        jsonObj.put("artist", episode.podcast?.publisher_original ?: "")
        episode.podcast?.channelId?.let { jsonObj.put("channelId", it) }
        prefs.edit()
            .putString("podcast_data_$episodeId", jsonObj.toString())
            .putString("song_data_$episodeId", jsonObj.toString())
            .putStringSet("liked_ids", newSet)
            .apply()
        Toast.makeText(context, "Saved to Liked Podcasts", Toast.LENGTH_SHORT).show()
        try { performSilentSync(context) } catch(e: Exception){}
    }
}

internal fun toggleAudiobookFavorite(context: Context, episode: com.musicplayer.lytrix.PodcastEpisode) {
    val prefs = context.getSharedPreferences("online_liked_audiobooks", Context.MODE_PRIVATE)
    val oldSet = prefs.getStringSet("liked_ids", emptySet()) ?: emptySet()
    val newSet = java.util.HashSet<String>(oldSet)
    val episodeId = episode.id ?: return
    if (newSet.contains(episodeId)) {
        newSet.remove(episodeId)
        prefs.edit()
            .remove("audiobook_data_$episodeId")
            .remove("song_data_$episodeId")
            .putStringSet("liked_ids", newSet)
            .apply()
        Toast.makeText(context, "Removed from Liked Audiobooks", Toast.LENGTH_SHORT).show()
        try { performSilentSync(context) } catch(e: Exception){}
    } else {
        newSet.add(episodeId)
        val jsonObj = org.json.JSONObject()
        jsonObj.put("id", episodeId)
        jsonObj.put("title", episode.title_original ?: "")
        jsonObj.put("title_original", episode.title_original ?: "")
        jsonObj.put("name", episode.title_original ?: "")
        jsonObj.put("audio", episode.audio ?: "")
        jsonObj.put("url", episode.audio ?: "")
        jsonObj.put("downloadUrl", episode.audio ?: "")
        jsonObj.put("image", episode.image ?: "")
        jsonObj.put("imageUrl", episode.image ?: "")
        jsonObj.put("audio_length_sec", episode.audio_length_sec ?: 0)
        jsonObj.put("publisher", episode.podcast?.publisher_original ?: "")
        jsonObj.put("artist", episode.podcast?.publisher_original ?: "")
        episode.podcast?.channelId?.let { jsonObj.put("channelId", it) }
        prefs.edit()
            .putString("audiobook_data_$episodeId", jsonObj.toString())
            .putString("song_data_$episodeId", jsonObj.toString())
            .putStringSet("liked_ids", newSet)
            .apply()
        Toast.makeText(context, "Saved to Liked Audiobooks", Toast.LENGTH_SHORT).show()
        try { performSilentSync(context) } catch(e: Exception){}
    }
}

internal fun downloadAudiobookSecurely(context: Context, episode: com.musicplayer.lytrix.PodcastEpisode) {
    if (episode.audio.isNullOrBlank()) return
    val title = episode.title_original ?: "Audiobook"
    val id = episode.id ?: System.currentTimeMillis().toString()

    // 🔥 OkHttpDownloader দিয়ে ডাউনলোড হবে এবং 'Others' ট্যাবে যাবে
    com.musicplayer.lytrix.playback.OkHttpDownloader.startDownload(
        context = context,
        songId = id,
        title = title,
        artist = episode.podcast?.publisher_original ?: "Audiobook",
        imageUrl = episode.image ?: "",
        providedUrl = episode.audio,
        source = com.musicplayer.lytrix.playback.DownloadSource.OTHERS
    )
    Toast.makeText(context, "Audiobook Download Started 📖", Toast.LENGTH_SHORT).show()
}

suspend fun extractRealRadioUrl(playlistUrl: String): String {
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            if (playlistUrl.endsWith(".m3u", ignoreCase = true) || playlistUrl.endsWith(".pls", ignoreCase = true)) {
                val connection = java.net.URL(playlistUrl).openConnection() as java.net.HttpURLConnection
                connection.connectTimeout = 3000; connection.readTimeout = 3000
                val reader = connection.inputStream.bufferedReader(); val lines = reader.readLines(); reader.close()
                for (line in lines) { val trimmed = line.trim(); if (trimmed.startsWith("http", ignoreCase = true)) return@withContext trimmed }
            }
        } catch (e: Exception) { e.printStackTrace() }
        return@withContext playlistUrl
    }
}
