package com.musicplayer.lytrix.ui

import com.musicplayer.lytrix.ui.component.holidaySnowLedge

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

// ==========================================

// 🔥 Global Cache Variables

// ==========================================
var cachedTrendingList: List<JioSaavnSong>? = null
var cachedNewReleasesList: List<JioSaavnSong>? = null
var cachedBollywoodList: List<JioSaavnSong>? = null
var cachedClassicBollywoodList: List<JioSaavnSong>? = null
var cachedArijitSinghList: List<JioSaavnSong>? = null
var cachedShreyaGhoshalList: List<JioSaavnSong>? = null
var cachedKishoreKumarList: List<JioSaavnSong>? = null
var cachedPritamList: List<JioSaavnSong>? = null
var cachedKailashKherList: List<JioSaavnSong>? = null
var cachedPartyBeatsList: List<JioSaavnSong>? = null
var cachedSadSongsList: List<JioSaavnSong>? = null
var cachedRahmanList: List<JioSaavnSong>? = null
var cachedTamilTeluguList: List<JioSaavnSong>? = null
var cachedLofiList: List<JioSaavnSong>? = null
var cachedBengaliStories: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedSundaySuspense: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedSciFiPodcasts: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedGhostStories: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedMotivationList: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedTrueCrimeList: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedHealthList: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedHistoryList: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedBusinessList: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedEducationList: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedAbMystery: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedAbHorror: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedAbRomance: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedAbSciFi: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedAbSelfHelp: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedAbClassics: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedAbFantasy: List<com.musicplayer.lytrix.PodcastEpisode>? = null
var cachedAbBiography: List<com.musicplayer.lytrix.PodcastEpisode>? = null

data class MoodCacheEntry(
    val songs: List<PlayerViewModel.YtMusicTrack>,
    val playlists: List<PlayerViewModel.YtMusicTrack>,
    val podcasts: List<com.musicplayer.lytrix.PodcastEpisode>,
    val audiobooks: List<com.musicplayer.lytrix.PodcastEpisode>,
    val timestamp: Long = System.currentTimeMillis()
)
var cachedActiveMoodId: String = "auto"
val globalMoodCache = mutableMapOf<String, MoodCacheEntry>()
var globalActiveYtCover: String = ""
var globalShowOnlinePlaylistDialogForSong by androidx.compose.runtime.mutableStateOf<com.musicplayer.lytrix.model.Song?>(null)

private fun generateGradientFromTitle(title: String): List<Color> {
    val hash = title.hashCode()
    val hue1 = ((hash and 0xFF) / 255f) * 360f
    val hue2 = (((hash shr 8) and 0xFF) / 255f) * 360f
    val color1 = hsvToColor(hue1, 0.7f, 0.9f)
    val color2 = hsvToColor(hue2, 0.7f, 0.85f)
    return listOf(color1, color2)
}

fun playlistTitleGradient(title: String): List<Color> = generateGradientFromTitle(title)

private fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
    val h = hue / 60f
    val c = value * saturation
    val x = c * (1 - kotlin.math.abs((h % 2) - 1))
    val m = value - c
    val (r, g, b) = when (h.toInt()) {
        0 -> Triple(c, x, 0f)
        1 -> Triple(x, c, 0f)
        2 -> Triple(0f, c, x)
        3 -> Triple(0f, x, c)
        4 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(red = r + m, green = g + m, blue = b + m, alpha = 1f)
}

fun Modifier.angledGradientBackground(
    colors: List<Color>,
    degrees: Float = 45f
): Modifier = this.drawBehind {
    if (colors.size < 2) return@drawBehind
    val (x, y) = size
    val gamma = kotlin.math.atan2(y, x)
    if (gamma == 0f || gamma == (kotlin.math.PI / 2).toFloat()) return@drawBehind
    val degreesNorm = (degrees % 360).let { if (it < 0) it + 360 else it }
    val alpha = (degreesNorm * kotlin.math.PI / 180).toFloat()
    val gradientLength = when (alpha) {
        in 0f..gamma, in (2 * kotlin.math.PI.toFloat() - gamma)..2 * kotlin.math.PI.toFloat() -> x / kotlin.math.cos(alpha)
        in gamma..(kotlin.math.PI.toFloat() - gamma) -> y / kotlin.math.sin(alpha)
        in (kotlin.math.PI.toFloat() - gamma)..(kotlin.math.PI.toFloat() + gamma) -> x / -kotlin.math.cos(alpha)
        in (kotlin.math.PI.toFloat() + gamma)..(2 * kotlin.math.PI.toFloat() - gamma) -> y / -kotlin.math.sin(alpha)
        else -> kotlin.math.hypot(x, y)
    }
    val centerOffsetX = kotlin.math.cos(alpha) * gradientLength / 2
    val centerOffsetY = kotlin.math.sin(alpha) * gradientLength / 2
    drawRect(
        brush = Brush.linearGradient(
            colors = colors,
            start = Offset(center.x - centerOffsetX, center.y - centerOffsetY),
            end = Offset(center.x + centerOffsetX, center.y + centerOffsetY)
        )
    )
}

@Composable
fun SimpMoodCategoryCard(
    title: String,
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(2f)
            .clip(RoundedCornerShape(10.dp))
            .angledGradientBackground(
                colors = playlistTitleGradient(title),
                degrees = 45f
            )
            .clickable(onClick = onClick)
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 8.dp, y = 12.dp)
                    .size(64.dp)
                    .rotate(25f)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            ),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 68.dp)
        )
    }
}
internal val bottomListPadding: androidx.compose.ui.unit.Dp

    @Composable
    get() {
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
        val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        return if (isLandscape) 72.dp else 120.dp
    }
@OptIn(ExperimentalMaterial3Api::class)

@Composable

fun OnlineMusicScreen(viewModel: PlayerViewModel, onClose: () -> Unit = {}, onNavigateToListenTogether: () -> Unit = {}, onNavigateToFriends: () -> Unit = {}, onNavigateToProfile: () -> Unit = {}, onNavigateToArtist: (String) -> Unit = {}, onNavigateToOnlineSettings: () -> Unit = {}, onNavigateToWinterEvent: () -> Unit = {}) {
    val navController = androidx.navigation.compose.rememberNavController()
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val currentPlayingSong by viewModel.currentSong.collectAsState()
    val hasActiveMiniPlayer = currentPlayingSong != null
    val navBarInset = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val floatingBarBottomPadding = if (isLandscape) {
        if (hasActiveMiniPlayer) 68.dp else 12.dp
    } else {
        if (hasActiveMiniPlayer) 118.dp else (navBarInset + 16.dp).coerceAtLeast(16.dp)
    }
    val bottomListPadding = if (isLandscape) {
        if (hasActiveMiniPlayer) 128.dp else 72.dp
    } else {
        if (hasActiveMiniPlayer) 194.dp else (navBarInset + 104.dp).coerceAtLeast(104.dp)
    }
    var currentBottomTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("HOME") }
    var currentLibraryView by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("MAIN") }
    var selectedLibraryFilter by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf<DiscoverLibraryFilter?>(null)
    }
    var librarySpotifyOnly by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var isLibrarySearchActive by remember { mutableStateOf(false) }
    var librarySearchQuery by remember { mutableStateOf("") }
    var exploreTopChip by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("YouTube Music") }
    var selectedMoodChip by remember { mutableStateOf<com.musicplayer.lytrix.innertube.pages.HomePage.Chip?>(null) }

    // Hoisted scroll states so switching bottom tabs or Explore chips preserves exact scroll positions
    val homeListState = rememberLazyListState()
    val ytExploreListState = rememberLazyListState()
    val spotifyExploreListState = rememberLazyListState()
    val saavnExploreListState = rememberLazyListState()
    val showsExploreListState = rememberLazyListState()
    val radioExploreListState = rememberLazyListState()

    // 🔥 Search Screen States
    var currentSearchTab by remember { mutableStateOf("EXPLORE") }
    var searchFilterContext by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchLoading by remember { mutableStateOf(false) }
    val shazamState by viewModel.shazamState.collectAsState()
    val isShazamActive = shazamState !is com.musicplayer.lytrix.shazam.RecognitionStatus.Ready

    // 🔥 Smooth 1:1 scroll-linked TopBar offset (Meld/M3 enterAlways style) + FAB hysteresis
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topBarBaseHeight = if (isLandscape) 54.dp else 62.dp
    val overlayTopBarHeight = statusBarTop + topBarBaseHeight
    var measuredTopBarHeightPx by remember { mutableFloatStateOf(0f) }
    val currentTopBarMaxCollapsePx by rememberUpdatedState(
        if (measuredTopBarHeightPx > 0f) measuredTopBarHeightPx else with(density) { overlayTopBarHeight.toPx() }
    )
    var isFabExpanded by remember(currentBottomTab) { mutableStateOf(true) }
    var topBarOffsetPx by remember(currentBottomTab) { mutableFloatStateOf(0f) }
    var scrollAccum by remember(currentBottomTab) { mutableFloatStateOf(0f) }
    val nestedScrollConnection = remember(currentBottomTab) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                val dy = available.y
                val maxCollapse = currentTopBarMaxCollapsePx
                if (maxCollapse > 0f && dy != 0f) {
                    topBarOffsetPx = (topBarOffsetPx + dy).coerceIn(-maxCollapse, 0f)
                }
                if (dy < -1f) {
                    scrollAccum = if (scrollAccum > 0f) dy else scrollAccum + dy
                    if (scrollAccum < -55f && isFabExpanded) isFabExpanded = false
                } else if (dy > 1f) {
                    scrollAccum = if (scrollAccum < 0f) dy else scrollAccum + dy
                    if (scrollAccum > 35f && !isFabExpanded) isFabExpanded = true
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): Offset {
                if (available.y > 0f) {
                    val maxCollapse = currentTopBarMaxCollapsePx
                    if (maxCollapse > 0f) {
                        topBarOffsetPx = (topBarOffsetPx + available.y).coerceIn(-maxCollapse, 0f)
                    }
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(exploreTopChip) {
        if (currentBottomTab == "EXPLORE") {
            topBarOffsetPx = 0f
            scrollAccum = 0f
            isFabExpanded = true
        }
    }
    var refreshTriggerLocal by remember { mutableStateOf(0) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showDownloadsScreen by remember { mutableStateOf(false) }
    var showHistoryScreen by remember { mutableStateOf(false) }
    var showPremiumDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // 🔥 Bottom Sheets
    var showBottomSheet by remember { mutableStateOf(false) }
    var showSpeedDialReorderDialog by remember { mutableStateOf(false) }
    var selectedBottomSong by remember { mutableStateOf<JioSaavnSong?>(null) }
    var selectedBottomPodcast by remember { mutableStateOf<com.musicplayer.lytrix.PodcastEpisode?>(null) }
    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var detailsSong by remember { mutableStateOf<JioSaavnSong?>(null) }
    detailsSong?.let { YtSongDetailsSheet(song = it, onDismiss = { detailsSong = null }) }

    // 🔥 ম্যাজিক: একাধিক আর্টিস্টের ডায়ালগ দেখানোর স্টেট (name -> optional exact ID: spotify_artist_... or UC...)
    var artistsListForDialog by remember { mutableStateOf<List<Pair<String, String?>>?>(null) }
    var showYtPlaylistBottomSheet by remember { mutableStateOf(false) }
    var selectedYtPlaylist by remember { mutableStateOf<PlayerViewModel.YtMusicTrack?>(null) }
    val ytPlaylistBottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var selectedPlaylistName by remember { mutableStateOf("") }
    var showPlaylistDialogForSong by remember { mutableStateOf<JioSaavnSong?>(null) }
    var chooseVersionSong by remember { mutableStateOf<JioSaavnSong?>(null) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showCreateShowsPlaylistDialog by remember { mutableStateOf(false) }
    var showAddToShowsPlaylistDialog by remember { mutableStateOf<JioSaavnSong?>(null) }
    var addToSpotifyPlaylistSong by remember { mutableStateOf<JioSaavnSong?>(null) }
    var newShowsPlaylistName by remember { mutableStateOf("") }
    val podcastState by viewModel.podcastState.collectAsState()
    val audiobookState by viewModel.audiobookState.collectAsState()
    var trendingList by remember { mutableStateOf(cachedTrendingList ?: emptyList()) }
    var newReleasesList by remember { mutableStateOf(cachedNewReleasesList ?: emptyList()) }
    var bollywoodList by remember { mutableStateOf(cachedBollywoodList ?: emptyList()) }
    var classicBollywoodList by remember { mutableStateOf(cachedClassicBollywoodList ?: emptyList()) }
    var arijitSinghList by remember { mutableStateOf(cachedArijitSinghList ?: emptyList()) }
    var shreyaGhoshalList by remember { mutableStateOf(cachedShreyaGhoshalList ?: emptyList()) }
    var kishoreKumarList by remember { mutableStateOf(cachedKishoreKumarList ?: emptyList()) }
    var pritamList by remember { mutableStateOf(cachedPritamList ?: emptyList()) }
    var kailashKherList by remember { mutableStateOf(cachedKailashKherList ?: emptyList()) }
    var partyBeatsList by remember { mutableStateOf(cachedPartyBeatsList ?: emptyList()) }
    var sadSongsList by remember { mutableStateOf(cachedSadSongsList ?: emptyList()) }
    var rahmanList by remember { mutableStateOf(cachedRahmanList ?: emptyList()) }
    var tamilTeluguList by remember { mutableStateOf(cachedTamilTeluguList ?: emptyList()) }
    var lofiList by remember { mutableStateOf(cachedLofiList ?: emptyList()) }
    var bengaliStories by remember { mutableStateOf(cachedBengaliStories ?: emptyList()) }
    var sundaySuspense by remember { mutableStateOf(cachedSundaySuspense ?: emptyList()) }
    var sciFiPodcasts by remember { mutableStateOf(cachedSciFiPodcasts ?: emptyList()) }
    var ghostStories by remember { mutableStateOf(cachedGhostStories ?: emptyList()) }
    var motivationList by remember { mutableStateOf(cachedMotivationList ?: emptyList()) }
    var trueCrimeList by remember { mutableStateOf(cachedTrueCrimeList ?: emptyList()) }
    var healthList by remember { mutableStateOf(cachedHealthList ?: emptyList()) }
    var historyList by remember { mutableStateOf(cachedHistoryList ?: emptyList()) }
    var businessList by remember { mutableStateOf(cachedBusinessList ?: emptyList()) }
    var educationList by remember { mutableStateOf(cachedEducationList ?: emptyList()) }
    var abMystery by remember { mutableStateOf(cachedAbMystery ?: emptyList()) }
    var abHorror by remember { mutableStateOf(cachedAbHorror ?: emptyList()) }
    var abRomance by remember { mutableStateOf(cachedAbRomance ?: emptyList()) }
    var abSciFi by remember { mutableStateOf(cachedAbSciFi ?: emptyList()) }
    var abSelfHelp by remember { mutableStateOf(cachedAbSelfHelp ?: emptyList()) }
    var abClassics by remember { mutableStateOf(cachedAbClassics ?: emptyList()) }
    var abFantasy by remember { mutableStateOf(cachedAbFantasy ?: emptyList()) }
    var abBiography by remember { mutableStateOf(cachedAbBiography ?: emptyList()) }
    var activeMood by remember { mutableStateOf(AtmosphereMood.fromId(cachedActiveMoodId)) }
    val initialMoodInfo = getEffectiveMoodInfo(activeMood)
    val initialCacheKey = atmosphereCacheKey(activeMood, initialMoodInfo)
    var moodSongs by remember { mutableStateOf(globalMoodCache[initialCacheKey]?.songs ?: emptyList()) }
    var moodPlaylists by remember { mutableStateOf(globalMoodCache[initialCacheKey]?.playlists ?: emptyList()) }
    var moodPodcasts by remember { mutableStateOf(globalMoodCache[initialCacheKey]?.podcasts ?: emptyList()) }
    var moodAudiobooks by remember { mutableStateOf(globalMoodCache[initialCacheKey]?.audiobooks ?: emptyList()) }
    var isAtmosphereLoading by remember { mutableStateOf(false) }
    val archiveToonMoods by viewModel.archiveToonMoods.collectAsState()
    val homeYtMusicSections by viewModel.homeYtMusicSections.collectAsState()
    val accountPlaylists by viewModel.accountPlaylists.collectAsState()
    val speedDialItems by viewModel.speedDialItems.collectAsState()
    val pinnedIds by viewModel.pinnedIds.collectAsState()
    val notInterestedSongIds by viewModel.notInterestedSongIds.collectAsState()
    val exploreYtMusicSections by viewModel.exploreYtMusicSections.collectAsState()
    val exploreChipFeeds by viewModel.exploreChipFeeds.collectAsState()
    val isLoadingExploreChipFeed by viewModel.isLoadingExploreChipFeed.collectAsState()
    val hasMoreExploreChipFeeds by viewModel.hasMoreExploreChipFeeds.collectAsState()
    val featuredCards by viewModel.featuredCards.collectAsState()
    val explorePageMoods by viewModel.explorePageMoods.collectAsState()
    val exploreMoodSections by viewModel.exploreMoodSections.collectAsState()
    val moodArtworks by viewModel.moodArtworks.collectAsState()
    val exploreCategoryPlaylists by viewModel.exploreCategoryPlaylists.collectAsState()
    var selectedExploreCategoryName by remember { mutableStateOf<String?>(null) }
    var activeMetroSection by remember { mutableStateOf<MetroSectionNavPayload?>(null) }
    var activeSaavnSection by remember { mutableStateOf<com.musicplayer.lytrix.saavn.SaavnHomeSection?>(null) }
    var activeExploreMoodTitle by remember { mutableStateOf<String?>(null) }
    val exploreSuggestions by viewModel.exploreSuggestions.collectAsState()
    val ytPlaylistDetails by viewModel.ytPlaylistDetails.collectAsState()
    val isYtPlaylistLoading by viewModel.isYtPlaylistLoading.collectAsState()
    val ytPlaylistType by viewModel.ytPlaylistType.collectAsState() // 🔥 Type Added
    val context = LocalContext.current
    var saavnLanguageKey by remember {
        mutableStateOf(com.musicplayer.lytrix.saavn.JioSaavnLiveRepository.getSelectedLanguage(context))
    }
    var saavnHomeData by remember {
        mutableStateOf(com.musicplayer.lytrix.saavn.JioSaavnLiveRepository.getCachedHomeData(context, saavnLanguageKey))
    }
    var isSaavnLoading by remember { mutableStateOf(false) }
    var isSaavnRefreshing by remember { mutableStateOf(false) }
    var activeSaavnCollection by remember { mutableStateOf<com.musicplayer.lytrix.saavn.SaavnCardItem?>(null) }
    var activeSaavnCollectionDetails by remember { mutableStateOf<com.musicplayer.lytrix.saavn.SaavnCollectionDetails?>(null) }
    var isSaavnCollectionLoading by remember { mutableStateOf(false) }
    var podcastTopicKey by remember { mutableStateOf("all") }
    var podcastFeedData by remember {
        mutableStateOf(
            com.musicplayer.lytrix.media.MediaHubRepository.getCachedFeed(
                context,
                com.musicplayer.lytrix.media.MediaHubKind.PODCAST,
                "all",
            )
        )
    }
    var isPodcastHubLoading by remember { mutableStateOf(false) }
    var isPodcastHubRefreshing by remember { mutableStateOf(false) }
    var audiobookTopicKey by remember { mutableStateOf("all") }
    var audiobookFeedData by remember {
        mutableStateOf(
            com.musicplayer.lytrix.media.MediaHubRepository.getCachedFeed(
                context,
                com.musicplayer.lytrix.media.MediaHubKind.AUDIOBOOK,
                "all",
            )
        )
    }
    var isAudiobookHubLoading by remember { mutableStateOf(false) }
    var isAudiobookHubRefreshing by remember { mutableStateOf(false) }
    var activeMediaHubSection by remember { mutableStateOf<com.musicplayer.lytrix.media.MediaHubSection?>(null) }
    var activeMediaHubCollectionCard by remember { mutableStateOf<com.musicplayer.lytrix.media.MediaHubCard?>(null) }
    var activeMediaHubCollectionDetails by remember { mutableStateOf<com.musicplayer.lytrix.media.MediaHubCollectionDetails?>(null) }
    var isMediaHubCollectionLoading by remember { mutableStateOf(false) }
    var activeSpotifyCollectionCard by remember { mutableStateOf<com.musicplayer.lytrix.spotify.SpotifyCatalogCard?>(null) }
    var activeSpotifyCollectionTracks by remember { mutableStateOf<List<JioSaavnSong>>(emptyList()) }
    var activeSpotifyCollectionDetails by remember { mutableStateOf<com.musicplayer.lytrix.spotify.SpotifyCollectionDetailsResult?>(null) }
    var isSpotifyCollectionLoading by remember { mutableStateOf(false) }
    var activeSpotifyArtistCard by remember { mutableStateOf<com.musicplayer.lytrix.spotify.SpotifyCatalogCard?>(null) }
    var activeSpotifyArtistOverview by remember { mutableStateOf<com.musicplayer.lytrix.spotify.SpotifyArtistOverview?>(null) }
    var isSpotifyArtistLoading by remember { mutableStateOf(false) }
    var spotifyCopyToLocalTracks by remember { mutableStateOf<List<JioSaavnSong>?>(null) }
    val pendingSpotifyCard by viewModel.pendingSpotifyCollectionCard.collectAsState()
    val spotifyPrefManager = remember { com.musicplayer.lytrix.spotify.SpotifyPreferencesManager.getInstance(context) }
    val isSpotifyLoggedIn by spotifyPrefManager.isActiveFlow.collectAsState(initial = false)
    val spotifyHomeEnabled by spotifyPrefManager.homeEnabled.collectAsState(initial = true)
    val spotifyRowOrder by spotifyPrefManager.exploreRowOrder.collectAsState(initial = emptyList())
    val spotifyHiddenRows by spotifyPrefManager.exploreHiddenRows.collectAsState(initial = emptySet())
    var spotifyHomeShelves by remember { mutableStateOf<List<com.musicplayer.lytrix.spotify.SpotifyHomeShelf>>(emptyList()) }
    val orderedSpotifyShelves = remember(spotifyHomeShelves, spotifyRowOrder, spotifyHiddenRows) {
        com.musicplayer.lytrix.spotify.SpotifyRepository.applyExploreRowOrderAndVisibility(
            shelves = spotifyHomeShelves,
            savedOrder = spotifyRowOrder,
            hiddenRows = spotifyHiddenRows,
        )
    }
    var isSpotifyHomeLoading by remember { mutableStateOf(false) }
    var isSpotifyHomeRefreshing by remember { mutableStateOf(false) }
    var selectedMediaHubSheetCard by remember { mutableStateOf<com.musicplayer.lytrix.media.MediaHubCard?>(null) }
    var selectedMediaHubSheetQueue by remember { mutableStateOf<List<com.musicplayer.lytrix.media.MediaHubCard>>(emptyList()) }
    var selectedSpotifyActionCard by remember { mutableStateOf<com.musicplayer.lytrix.spotify.SpotifyCatalogCard?>(null) }
    val bgColor = MaterialTheme.colorScheme.background
    val onBgColor = MaterialTheme.colorScheme.onBackground
    val cardBgColor = MaterialTheme.colorScheme.surfaceContainer
    val accentColor = MaterialTheme.colorScheme.primary
    val podcastDao = remember { com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).podcastDao() }
    val downloadedPodcasts by podcastDao.getAllDownloadedPodcasts().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    LaunchedEffect(isSpotifyLoggedIn, spotifyHomeEnabled) {
        if (isSpotifyLoggedIn && spotifyHomeEnabled) {
            isSpotifyHomeLoading = true
            spotifyHomeShelves = com.musicplayer.lytrix.spotify.SpotifyRepository.fetchHomeFeed(context)
            isSpotifyHomeLoading = false
        } else {
            spotifyHomeShelves = emptyList()
            isSpotifyHomeLoading = false
        }
    }
    fun openSpotifyCatalogCard(card: com.musicplayer.lytrix.spotify.SpotifyCatalogCard) {
        when (card.type) {
            com.musicplayer.lytrix.spotify.SpotifyCardType.TRACK -> {
                card.song?.let { viewModel.playOnlineSongWithAd(context, it, listOf(it)) }
            }
            com.musicplayer.lytrix.spotify.SpotifyCardType.ARTIST -> {
                val cleanArtistId = card.id.removePrefix("spotify_artist_").removePrefix("spotify:artist:").trim()
                if (cleanArtistId.isNotBlank() && isSpotifyLoggedIn) {
                    activeSpotifyCollectionCard = null
                    activeSpotifyArtistCard = card
                    activeSpotifyArtistOverview = null
                    isSpotifyArtistLoading = true
                    scope.launch(Dispatchers.IO) {
                        val overview = com.musicplayer.lytrix.spotify.SpotifyRepository.fetchArtistOverview(
                            context = context,
                            rawArtistId = cleanArtistId,
                            nameHint = card.title,
                            imageHint = card.imageUrl,
                        )
                        withContext(Dispatchers.Main) {
                            if (activeSpotifyArtistCard?.id == card.id) {
                                activeSpotifyArtistOverview = overview
                                isSpotifyArtistLoading = false
                            }
                        }
                    }
                } else {
                    onNavigateToArtist(card.title)
                }
            }
            com.musicplayer.lytrix.spotify.SpotifyCardType.ALBUM,
            com.musicplayer.lytrix.spotify.SpotifyCardType.PLAYLIST -> {
                activeSpotifyCollectionCard = card
                activeSpotifyCollectionTracks = emptyList()
                activeSpotifyCollectionDetails = null
                isSpotifyCollectionLoading = true
                scope.launch(Dispatchers.IO) {
                    val details = when {
                        card.id == "liked_songs" -> {
                            val liked = com.musicplayer.lytrix.spotify.SpotifyRepository.fetchLikedSongs(context)
                            com.musicplayer.lytrix.spotify.SpotifyCollectionDetailsResult(
                                id = "liked_songs",
                                title = "Liked Songs",
                                subtitle = "Spotify",
                                imageUrl = card.imageUrl,
                                isAlbum = false,
                                totalCount = liked.size,
                                tracks = liked,
                                errorMessage = if (liked.isEmpty() && com.musicplayer.lytrix.spotify.SpotifyAuth.isSessionExpired) {
                                    "Spotify session expired — reconnect in Settings"
                                } else null,
                            )
                        }
                        card.type == com.musicplayer.lytrix.spotify.SpotifyCardType.ALBUM ->
                            com.musicplayer.lytrix.spotify.SpotifyRepository.fetchRemoteAlbumDetails(context, card.id, card.title, card.imageUrl)
                        else ->
                            com.musicplayer.lytrix.spotify.SpotifyRepository.fetchRemotePlaylistDetails(context, card.id, card.title, card.imageUrl)
                    }
                    withContext(Dispatchers.Main) {
                        if (activeSpotifyCollectionCard?.id == card.id) {
                            activeSpotifyCollectionDetails = details
                            activeSpotifyCollectionTracks = details.tracks
                            isSpotifyCollectionLoading = false
                        }
                    }
                }
            }
        }
    }
    LaunchedEffect(pendingSpotifyCard) {
        val target = pendingSpotifyCard ?: return@LaunchedEffect
        viewModel.consumePendingSpotifyCollectionCard()
        openSpotifyCatalogCard(target)
    }
    DisposableEffect(Unit) { onDispose { BannerCache.clear() } }
    var isSearchScreenOpen by remember { mutableStateOf(false) } // 🔥 নতুন লাইন
    var showWrappedStoryDialog by remember { mutableStateOf(false) }
    val pendingShortcutDestination by viewModel.pendingShortcutDestination.collectAsState()
    LaunchedEffect(pendingShortcutDestination) {
        if (pendingShortcutDestination == "SEARCH") {
            showDownloadsScreen = false
            showHistoryScreen = false
            showProfileSheet = false
            activeSaavnCollection = null
            activeMediaHubCollectionCard = null
            activeMetroSection = null
            activeSaavnSection = null
            activeExploreMoodTitle = null
            activeMediaHubSection = null
            viewModel.closeYtPlaylist()
            currentBottomTab = "HOME"
            isSearchScreenOpen = true
            viewModel.consumeShortcutDestination()
        }
    }
    val hideBars = (currentBottomTab == "SEARCH" && selectedExploreCategoryName != null) ||
            (currentBottomTab == "LIBRARY" && currentLibraryView != "MAIN") ||
            (ytPlaylistDetails != null) || (activeSaavnCollection != null) ||
            (activeMetroSection != null) || (activeSaavnSection != null) || (activeExploreMoodTitle != null) ||
            (activeMediaHubSection != null) || (activeMediaHubCollectionCard != null) ||
            (activeSpotifyCollectionCard != null) ||
            isSearchScreenOpen || isShazamActive || showDownloadsScreen || showHistoryScreen
    val discoverBackState = DiscoverBackState(
        hasActiveMetroSection = activeMetroSection != null,
        hasActiveMediaHubCollection = activeMediaHubCollectionCard != null,
        hasActiveExploreMood = activeExploreMoodTitle != null,
        hasActiveSaavnSection = activeSaavnSection != null,
        hasActiveMediaHubSection = activeMediaHubSection != null,
        hasActiveSaavnCollection = activeSaavnCollection != null,
        showDownloadsScreen = showDownloadsScreen,
        showHistoryScreen = showHistoryScreen,
        isSearchScreenOpen = isSearchScreenOpen,
        isYtPlaylistDetailOpen = ytPlaylistDetails != null,
        isShazamActive = isShazamActive,
        currentBottomTab = currentBottomTab,
        hasHomeMoodChip = selectedMoodChip != null,
        exploreTopChip = exploreTopChip,
        hasSelectedExploreCategory = selectedExploreCategoryName != null,
        currentLibraryView = currentLibraryView,
        isLibrarySearchActive = isLibrarySearchActive,
        hasLibraryFilterOrSpotify = selectedLibraryFilter != null || librarySpotifyOnly,
    )
    val tabKeyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    fun loadSaavnLiveHome(langKey: String = saavnLanguageKey, forceRefresh: Boolean = false) {
        val cached = com.musicplayer.lytrix.saavn.JioSaavnLiveRepository.getCachedHomeData(context, langKey)
        if (cached != null) {
            if (saavnLanguageKey == langKey) {
                saavnHomeData = cached
            }
            if (saavnLanguageKey == langKey && cached.trendingSongs.isNotEmpty()) {
                trendingList = cached.trendingSongs
                cachedTrendingList = cached.trendingSongs
            }
            if (saavnLanguageKey == langKey && cached.newReleaseSongs.isNotEmpty()) {
                newReleasesList = cached.newReleaseSongs
                cachedNewReleasesList = cached.newReleaseSongs
            }
        }
        if (!forceRefresh && com.musicplayer.lytrix.saavn.JioSaavnLiveRepository.isCacheFresh(cached)) {
            isSaavnLoading = false
            isSaavnRefreshing = false
            viewModel.setExploreState(PlayerViewModel.OnlineUiState.Success)
            return
        }
        if (cached == null) {
            if (saavnLanguageKey == langKey) {
                saavnHomeData = null
            }
            isSaavnLoading = true
        }
        scope.launch(Dispatchers.IO) {
            try {
                val fresh = com.musicplayer.lytrix.saavn.JioSaavnLiveRepository.fetchHomeData(
                    context = context,
                    languageKey = langKey,
                    forceRefresh = forceRefresh,
                )
                withContext(Dispatchers.Main) {
                    val isCurrent = saavnLanguageKey == langKey
                    if (fresh != null) {
                        if (isCurrent) {
                            saavnHomeData = fresh
                            if (fresh.trendingSongs.isNotEmpty()) {
                                trendingList = fresh.trendingSongs
                                cachedTrendingList = fresh.trendingSongs
                            }
                            if (fresh.newReleaseSongs.isNotEmpty()) {
                                newReleasesList = fresh.newReleaseSongs
                                cachedNewReleasesList = fresh.newReleaseSongs
                            }
                            viewModel.setExploreState(PlayerViewModel.OnlineUiState.Success)
                        }
                    } else if (isCurrent && saavnHomeData == null) {
                        val fallbackAll = com.musicplayer.lytrix.saavn.JioSaavnLiveRepository.getCachedHomeData(context, "all")
                        if (fallbackAll != null && langKey == "all") {
                            saavnHomeData = fallbackAll
                            viewModel.setExploreState(PlayerViewModel.OnlineUiState.Success)
                        } else {
                            viewModel.setExploreState(PlayerViewModel.OnlineUiState.Error("Server is busy or temporarily closed.", false))
                        }
                    }
                    if (isCurrent) {
                        isSaavnLoading = false
                        isSaavnRefreshing = false
                    }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    if (saavnLanguageKey == langKey) {
                        isSaavnLoading = false
                        isSaavnRefreshing = false
                    }
                }
            }
        }
    }

    fun openSaavnCollection(card: com.musicplayer.lytrix.saavn.SaavnCardItem) {
        activeSaavnCollection = card
        activeSaavnCollectionDetails = null
        isSaavnCollectionLoading = true
        scope.launch(Dispatchers.IO) {
            val details = com.musicplayer.lytrix.saavn.JioSaavnLiveRepository.fetchCollectionDetails(
                id = card.id,
                type = card.type,
                titleHint = card.title,
                imageHint = card.imageUrl,
            )
            withContext(Dispatchers.Main) {
                if (activeSaavnCollection?.id == card.id) {
                    activeSaavnCollectionDetails = details
                    isSaavnCollectionLoading = false
                    if (details == null || details.songs.isEmpty()) {
                        Toast.makeText(context, "Could not load tracks", Toast.LENGTH_SHORT).show()
                        activeSaavnCollection = null
                    }
                }
            }
        }
    }

    fun loadPodcastHub(topicKey: String = podcastTopicKey, forceRefresh: Boolean = false) {
        val cached = com.musicplayer.lytrix.media.MediaHubRepository.getCachedFeed(
            context,
            com.musicplayer.lytrix.media.MediaHubKind.PODCAST,
            topicKey,
        )
        if (cached != null) {
            podcastFeedData = cached
            viewModel.setPodcastState(PlayerViewModel.OnlineUiState.Success)
        }
        if (!forceRefresh && com.musicplayer.lytrix.media.MediaHubRepository.isCacheFresh(cached)) {
            isPodcastHubLoading = false
            isPodcastHubRefreshing = false
            return
        }
        if (cached == null) isPodcastHubLoading = true
        scope.launch(Dispatchers.IO) {
            try {
                val fresh = com.musicplayer.lytrix.media.MediaHubRepository.fetchPodcastFeed(
                    context = context,
                    topicKey = topicKey,
                    forceRefresh = forceRefresh,
                )
                withContext(Dispatchers.Main) {
                    if (podcastTopicKey == topicKey) {
                        if (fresh != null && fresh.sections.isNotEmpty()) {
                            podcastFeedData = fresh
                            viewModel.setPodcastState(PlayerViewModel.OnlineUiState.Success)
                        } else if (podcastFeedData == null) {
                            viewModel.setPodcastState(PlayerViewModel.OnlineUiState.Error("No podcasts loaded. Pull to retry.", false))
                        }
                    }
                    isPodcastHubLoading = false
                    isPodcastHubRefreshing = false
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    isPodcastHubLoading = false
                    isPodcastHubRefreshing = false
                }
            }
        }
    }

    fun loadAudiobookHub(topicKey: String = audiobookTopicKey, forceRefresh: Boolean = false) {
        val cached = com.musicplayer.lytrix.media.MediaHubRepository.getCachedFeed(
            context,
            com.musicplayer.lytrix.media.MediaHubKind.AUDIOBOOK,
            topicKey,
        )
        if (cached != null) {
            audiobookFeedData = cached
            viewModel.setAudiobookState(PlayerViewModel.OnlineUiState.Success)
        }
        if (!forceRefresh && com.musicplayer.lytrix.media.MediaHubRepository.isCacheFresh(cached)) {
            isAudiobookHubLoading = false
            isAudiobookHubRefreshing = false
            return
        }
        if (cached == null) isAudiobookHubLoading = true
        scope.launch(Dispatchers.IO) {
            try {
                val fresh = com.musicplayer.lytrix.media.MediaHubRepository.fetchAudiobookFeed(
                    context = context,
                    topicKey = topicKey,
                    forceRefresh = forceRefresh,
                )
                withContext(Dispatchers.Main) {
                    if (audiobookTopicKey == topicKey) {
                        if (fresh != null && fresh.sections.isNotEmpty()) {
                            audiobookFeedData = fresh
                            viewModel.setAudiobookState(PlayerViewModel.OnlineUiState.Success)
                        } else if (audiobookFeedData == null) {
                            viewModel.setAudiobookState(PlayerViewModel.OnlineUiState.Error("No audiobooks loaded. Pull to retry.", false))
                        }
                    }
                    isAudiobookHubLoading = false
                    isAudiobookHubRefreshing = false
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    isAudiobookHubLoading = false
                    isAudiobookHubRefreshing = false
                }
            }
        }
    }

    fun openMediaHubCollection(card: com.musicplayer.lytrix.media.MediaHubCard) {
        activeMediaHubCollectionCard = card
        activeMediaHubCollectionDetails = null
        isMediaHubCollectionLoading = true
        scope.launch(Dispatchers.IO) {
            val details = com.musicplayer.lytrix.media.MediaHubRepository.fetchCollectionDetails(card)
            withContext(Dispatchers.Main) {
                if (activeMediaHubCollectionCard?.id == card.id) {
                    activeMediaHubCollectionDetails = details
                    isMediaHubCollectionLoading = false
                    if (details == null || details.items.isEmpty()) {
                        Toast.makeText(context, "Could not load episodes", Toast.LENGTH_SHORT).show()
                        activeMediaHubCollectionCard = null
                    }
                }
            }
        }
    }

    fun handleMediaHubCardClick(
        card: com.musicplayer.lytrix.media.MediaHubCard,
        sectionCards: List<com.musicplayer.lytrix.media.MediaHubCard>,
    ) {
        if (card.isCollection) {
            openMediaHubCollection(card)
        } else {
            val ep = card.toPodcastEpisode()
            val queue = sectionCards.filter { !it.isCollection }.map { it.toPodcastEpisode() }
            playUnifiedMediaEpisode(context, viewModel, ep, queue.ifEmpty { listOf(ep) })
        }
    }

    fun triggerInitialLoad() {
        CoroutineScope(Dispatchers.IO).launch {
            viewModel.loadExploreMoods()
            viewModel.loadExploreSuggestions(context)
            withContext(Dispatchers.Main) {
                if (viewModel.checkNetworkStatus(context)) {
                    loadSaavnLiveHome(saavnLanguageKey, forceRefresh = false)
                } else if (saavnHomeData == null) {
                    viewModel.setExploreState(PlayerViewModel.OnlineUiState.Error("No Internet Connection,\nPlease Check Your Connection.", true))
                }
            }
        }
    }

    fun loadAtmosphereMood(mood: AtmosphereMood, force: Boolean = false) {
        activeMood = mood
        cachedActiveMoodId = mood.id
        val moodInfo = getEffectiveMoodInfo(mood)
        val cacheKey = atmosphereCacheKey(mood, moodInfo)
        val cached = globalMoodCache[cacheKey]
        val now = System.currentTimeMillis()
        if (!force && cached != null && (now - cached.timestamp < 30 * 60 * 1000L)) {
            moodSongs = cached.songs
            moodPlaylists = cached.playlists
            moodPodcasts = cached.podcasts
            moodAudiobooks = cached.audiobooks
            isAtmosphereLoading = false
            return
        }
        isAtmosphereLoading = true
        scope.launch(Dispatchers.IO) {
            try {
                // 1. YouTube Music Songs
                val searchSongs = com.musicplayer.lytrix.innertube.YouTube.search(
                    moodInfo.songQuery,
                    com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_SONG,
                    useAccountContext = false
                ).getOrNull()
                val songs = searchSongs?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.SongItem>()?.map { item ->
                    PlayerViewModel.YtMusicTrack(
                        id = item.id,
                        title = item.title,
                        artist = item.artists?.joinToString(", ") { it.name } ?: "Unknown",
                        thumbnailUrl = item.thumbnail ?: "",
                        playCount = item.viewCountText ?: "",
                        itemType = "Song"
                    )
                }?.take(15) ?: emptyList()

                // 2. YouTube Music Playlists
                val searchPlaylists = com.musicplayer.lytrix.innertube.YouTube.search(
                    moodInfo.playlistQuery,
                    com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST,
                    useAccountContext = false
                ).getOrNull()
                var playlists = searchPlaylists?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.PlaylistItem>()?.map { item ->
                    PlayerViewModel.YtMusicTrack(
                        id = item.id,
                        title = item.title,
                        artist = "Playlist • YouTube Music",
                        thumbnailUrl = item.thumbnail ?: "",
                        itemType = "Playlist"
                    )
                }?.take(10) ?: emptyList()
                if (playlists.isEmpty()) {
                    val searchCommunity = com.musicplayer.lytrix.innertube.YouTube.search(
                        moodInfo.playlistQuery,
                        com.musicplayer.lytrix.innertube.YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST,
                        useAccountContext = false
                    ).getOrNull()
                    playlists = searchCommunity?.items?.filterIsInstance<com.musicplayer.lytrix.innertube.models.PlaylistItem>()?.map { item ->
                        PlayerViewModel.YtMusicTrack(
                            id = item.id,
                            title = item.title,
                            artist = "Playlist • YouTube Music",
                            thumbnailUrl = item.thumbnail ?: "",
                            itemType = "Playlist"
                        )
                    }?.take(10) ?: emptyList()
                }

                // 3. Apple iTunes Podcasts
                val pods = fetchPodcastsSafely(moodInfo.podcastQuery).shuffled().take(10)

                // 4. Apple iTunes Audiobooks
                val audios = fetchPodcastsSafely("${moodInfo.audiobookQuery} Audiobook").shuffled().take(10)
                withContext(Dispatchers.Main) {
                    moodSongs = songs
                    moodPlaylists = playlists
                    moodPodcasts = pods
                    moodAudiobooks = audios
                    globalMoodCache[cacheKey] = MoodCacheEntry(
                        songs = songs,
                        playlists = playlists,
                        podcasts = pods,
                        audiobooks = audios
                    )
                    isAtmosphereLoading = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isAtmosphereLoading = false
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.initVisitorData(context)
        try { performSilentSync(context) } catch (e: Exception) {}
        triggerInitialLoad()
        viewModel.loadArchiveToonData(null)
    }
    val liveAtmosphereInfo = getEffectiveMoodInfo(activeMood)
    LaunchedEffect(activeMood, liveAtmosphereInfo.phase, liveAtmosphereInfo.title) {
        val currentKey = atmosphereCacheKey(activeMood, liveAtmosphereInfo)
        val cached = globalMoodCache[currentKey]
        val now = System.currentTimeMillis()
        if (cached != null && (now - cached.timestamp < 30 * 60 * 1000L)) {
            moodSongs = cached.songs
            moodPlaylists = cached.playlists
            moodPodcasts = cached.podcasts
            moodAudiobooks = cached.audiobooks
        } else {
            loadAtmosphereMood(activeMood)
        }
    }

    // 🔥 Shazam এর জন্য মাইক্রোফোন পারমিশন লাঞ্চার
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startShazamRecognition(context)
        } else {
            Toast.makeText(context, "Microphone permission required for Music Recognition", Toast.LENGTH_SHORT).show()
        }
    }
    val pendingRecognitionLaunch by viewModel.pendingRecognitionLaunch.collectAsState()
    LaunchedEffect(pendingRecognitionLaunch) {
        if (pendingRecognitionLaunch) {
            showDownloadsScreen = false
            showHistoryScreen = false
            showProfileSheet = false
            isSearchScreenOpen = false
            currentBottomTab = "EXPLORE"
            viewModel.consumeRecognitionFromTile()
            val hasMicPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.RECORD_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (hasMicPermission) {
                viewModel.startShazamRecognition(context)
            } else {
                micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
            }
        }
    }
    val handleYtTrackMore: (PlayerViewModel.YtMusicTrack) -> Unit = { track ->
        val isEpisode = track.itemType == "Episode"
        val isPodcast = track.itemType == "Podcast" || (!isEpisode && (track.id.startsWith("MPSP") || track.artist.startsWith("Podcast")))
        val isAlbum = track.itemType == "Album" || (!isEpisode && !isPodcast && track.artist.contains("Album", ignoreCase = true))
        val isPlaylistOrAlbum = !isEpisode && (isAlbum || isPodcast || track.artist.contains("Playlist", ignoreCase = true) || track.artist.contains("Station", ignoreCase = true))
        if (isPlaylistOrAlbum) {
            selectedYtPlaylist = track
            viewModel.ytPlaylistType.value = if (isAlbum) "Album" else if (isPodcast) "Podcast" else "Playlist"
            showYtPlaylistBottomSheet = true
        } else {
            val isAudiobook = viewModel.currentMediaCategory.value == "AUDIOBOOK"
            val isPod = isEpisode || viewModel.currentMediaCategory.value == "PODCAST"
            selectedBottomSong = JioSaavnSong(
                id = track.id,
                name = track.title,
                artist = track.artist,
                imageUrl = track.thumbnailUrl ?: "",
                downloadUrl = "",
                albumName = if (isAudiobook) "Audiobook" else if (isPod) "Podcast" else null,
                artistId = track.primaryArtistId,
            )
            showBottomSheet = true
        }
    }
    val handleYtTrackTap: (PlayerViewModel.YtMusicTrack, List<PlayerViewModel.YtMusicTrack>, Int) -> Unit = { track, list, idx ->
        if (track.id.startsWith("spotify_")) {
            val spSong = JioSaavnSong(
                id = track.id,
                name = track.title,
                artist = track.artist,
                imageUrl = track.thumbnailUrl.orEmpty(),
                downloadUrl = "",
            )
            viewModel.playOnlineSongWithAd(context, spSong, listOf(spSong))
        } else {
        val isEpisode = track.itemType == "Episode"
        val isArtist = track.itemType == "Artist" || track.itemType == "Profile" ||
            track.artist.equals("Artist", ignoreCase = true) || track.artist.equals("Profile", ignoreCase = true)
        val isPodcast = track.itemType == "Podcast" || (!isEpisode && (track.id.startsWith("MPSP") || track.artist.startsWith("Podcast", ignoreCase = true)))
        val isAlbum = track.itemType == "Album" || (!isEpisode && !isPodcast && track.artist.startsWith("Album", ignoreCase = true))
        val isPlaylist = track.itemType == "Playlist" || (!isEpisode && !isPodcast && !isAlbum &&
            (track.artist.startsWith("Playlist", ignoreCase = true) || track.artist.equals("Station", ignoreCase = true)))
        when {
            isArtist -> onNavigateToArtist(
                track.id.takeIf { it.startsWith("UC") || it.startsWith("HC") } ?: track.title,
            )
            isEpisode -> {
                val item = com.musicplayer.lytrix.LytrixSongItem(
                    videoId = track.id,
                    title = track.title,
                    artist = track.artist,
                    duration = "",
                    thumbnailUrl = track.thumbnailUrl,
                )
                viewModel.playLytrixSongWithAd(item, context)
            }
            isAlbum || isPlaylist || isPodcast -> {
                globalActiveYtCover = track.thumbnailUrl
                val colType = if (isAlbum) "Album" else if (isPodcast) "Podcast" else "Playlist"
                viewModel.ytPlaylistType.value = colType
                viewModel.loadYtPlaylistDetails(track.id, colType, track.title)
            }
            else -> {
                val songsOnly = list.filter { t ->
                    t.itemType != "Album" && t.itemType != "Playlist" && t.itemType != "Podcast" &&
                        t.itemType != "Artist" && t.itemType != "Profile" &&
                        !t.artist.startsWith("Album", ignoreCase = true) &&
                        !t.artist.startsWith("Playlist", ignoreCase = true) &&
                        !t.artist.startsWith("Podcast", ignoreCase = true) &&
                        !t.artist.equals("Artist", ignoreCase = true) &&
                        !t.artist.equals("Station", ignoreCase = true)
                }
                val safeIndex = songsOnly.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: 0
                viewModel.playLytrixPlaylistWithAd(songsOnly.ifEmpty { listOf(track) }, safeIndex, context)
            }
        }
        }
    }
    val paletteAccentColor by viewModel.paletteAccentColor.collectAsState()
    val onlineAccentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    val onlineGlowTint = if (currentPlayingSong != null) paletteAccentColor else onlineAccentColor
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        com.musicplayer.lytrix.ui.component.AmbientThemeGlow(
            tint = onlineGlowTint,
            intensity = 0.20f
        )
        // Isolate top bar per tab: Home/Explore use the 1:1 scroll-linked overlay here;
        // Library renders its own unified collapsing header inside DiscoverLibraryTab;
        // Search has no logo/top bar at all — so tab switching NEVER flashes or leaks the logo.
        val isFullBleedTab = currentBottomTab == "HOME" || currentBottomTab == "EXPLORE"
        val showHomeExploreTopBar = !hideBars && isFullBleedTab
        val topBarCollapseFraction by remember(currentBottomTab) {
            derivedStateOf {
                val maxCollapse = currentTopBarMaxCollapsePx
                if (maxCollapse > 0f) (-topBarOffsetPx / maxCollapse).coerceIn(0f, 1f) else 0f
            }
        }
        val isTopBarNotFullyCollapsed by remember(currentBottomTab) {
            derivedStateOf { topBarCollapseFraction < 0.999f }
        }
        val isHomeExploreTopBarOnScreen = showHomeExploreTopBar && isTopBarNotFullyCollapsed
        val boxTopPadding = when {
            isFullBleedTab -> 0.dp
            currentBottomTab == "LIBRARY" && currentLibraryView == "MAIN" -> 0.dp
            else -> statusBarTop
        }
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
            ),
        snackbarHost = {},
        floatingActionButton = {
            AnimatedVisibility(
                visible = !hideBars && (currentBottomTab == "HOME" || currentBottomTab == "EXPLORE") && isFabExpanded && shazamState is com.musicplayer.lytrix.shazam.RecognitionStatus.Ready,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                FloatingActionButton(
                    onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            viewModel.startShazamRecognition(context)
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    containerColor = accentColor,
                    contentColor = Color.Black,
                    shape = CircleShape,

                    // 🔥 ল্যান্ডস্কেপে নিচে ও ডানে সুন্দরভাবে ডক করা
                    modifier = Modifier.padding(
                        bottom = if (isLandscape) 20.dp else if (hasActiveMiniPlayer) 192.dp else (navBarInset + 92.dp).coerceAtLeast(100.dp),
                        end = if (isLandscape) 16.dp else 8.dp
                    )
                ) {
                    Icon(imageVector = com.musicplayer.lytrix.ui.icons.LytrixIcons.Rounded.Mic, contentDescription = "Recognize Music")
                }
            }
        },
        topBar = {},
        bottomBar = {}
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .clipToBounds()
        ) {
            if (showHomeExploreTopBar) {
                // Soft vertical gradient scrim only as the top bar scrolls away (no hard black band, no double darkening)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(statusBarTop + 26.dp)
                        .zIndex(11f)
                        .graphicsLayer { alpha = topBarCollapseFraction }
                        .background(
                            Brush.verticalGradient(
                                0f to bgColor.copy(alpha = 0.92f),
                                0.58f to bgColor.copy(alpha = 0.56f),
                                1f to Color.Transparent,
                            )
                        )
                )
                if (isHomeExploreTopBarOnScreen) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .zIndex(12f)
                            .onSizeChanged { measuredTopBarHeightPx = it.height.toFloat() }
                            .graphicsLayer {
                                translationY = topBarOffsetPx
                                alpha = 1f - (topBarCollapseFraction * 0.28f)
                            }
                            .background(
                                Brush.verticalGradient(
                                    0f to bgColor.copy(alpha = 0.88f),
                                    0.78f to bgColor.copy(alpha = 0.76f),
                                    1f to Color.Transparent,
                                )
                            )
                    ) {
                        LytrixTopAppBar(
                            logoResId = com.musicplayer.lytrix.R.drawable.lytrix_logo,
                            titleOverride = null,
                            onEventClick = onNavigateToWinterEvent,
                            onHistoryClick = { showHistoryScreen = true },
                            onProfileClick = { showProfileSheet = true }
                        )
                    }
                }
            }
            if (isLandscape && !hideBars) {
                LytrixNavigationRail(
                    currentBottomTab = currentBottomTab,
                    onTabSelected = { tabId ->
                        currentBottomTab = tabId
                        if (tabId == "SEARCH") currentSearchTab = "EXPLORE"
                        if (tabId == "LIBRARY") currentLibraryView = "MAIN"
                    },
                    accentColor = accentColor,
                    modifier = Modifier.align(Alignment.CenterStart).zIndex(15f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = boxTopPadding,
                        start = if (isLandscape && !hideBars) 72.dp else 0.dp
                    )
            ) {
            val tabBackAction = DiscoverBackNavigator.resolveTabAction(discoverBackState)
            BackHandler(
                enabled = tabBackAction != DiscoverBackAction.PASS_THROUGH_TO_SYSTEM &&
                    tabBackAction != DiscoverBackAction.DEFER_TO_SEARCH_SCREEN &&
                    DiscoverBackNavigator.resolveOverlayAction(discoverBackState) == null,
            ) {
                when (tabBackAction) {
                    DiscoverBackAction.EXIT_LIBRARY_SUBVIEW -> {
                        currentLibraryView = "MAIN"
                        viewModel.ytPlaylistType.value = "Playlist"
                    }
                    DiscoverBackAction.CLOSE_LIBRARY_SEARCH -> {
                        isLibrarySearchActive = false
                        librarySearchQuery = ""
                        tabKeyboardController?.hide()
                    }
                    DiscoverBackAction.CLEAR_LIBRARY_FILTER -> {
                        selectedLibraryFilter = null
                        librarySpotifyOnly = false
                    }
                    DiscoverBackAction.CLOSE_SEARCH_CATEGORY -> selectedExploreCategoryName = null
                    DiscoverBackAction.RESET_EXPLORE_CHIP -> exploreTopChip = "YouTube Music"
                    DiscoverBackAction.CLEAR_HOME_MOOD_CHIP -> {
                        selectedMoodChip = null
                        viewModel.loadArchiveToonData(null)
                    }
                    DiscoverBackAction.RETURN_TO_HOME_TAB -> currentBottomTab = "HOME"
                    else -> Unit
                }
            }
            androidx.compose.runtime.CompositionLocalProvider(
                com.musicplayer.lytrix.ui.component.LocalSnowLedgeVisible provides !hideBars,
            ) {
            when (currentBottomTab) {
                "HOME" -> {
                    DiscoverHomeTab(
                        viewModel = viewModel,
                        homeListState = homeListState,
                        selectedMoodChip = selectedMoodChip,
                        onSelectMoodChip = { selectedMoodChip = it },
                        activeMood = activeMood,
                        isAtmosphereLoading = isAtmosphereLoading,
                        onMoodSelected = { loadAtmosphereMood(it, force = false) },
                        moodSongs = moodSongs,
                        moodPlaylists = moodPlaylists,
                        moodPodcasts = moodPodcasts,
                        moodAudiobooks = moodAudiobooks,
                        newReleasesList = newReleasesList,
                        trendingList = trendingList,
                        saavnHomeData = saavnHomeData,
                        nestedScrollConnection = nestedScrollConnection,
                        bottomListPadding = bottomListPadding,
                        topContentPadding = overlayTopBarHeight,
                        onShowWrappedStory = { showWrappedStoryDialog = true },
                        onTrackClick = handleYtTrackTap,
                        onTrackLongClick = handleYtTrackMore,
                        onNavigateToArtist = onNavigateToArtist,
                        onOpenMetroSectionDetail = { activeMetroSection = it },
                        onMediaHubCardClick = { card, queue -> handleMediaHubCardClick(card, queue) },
                        onMediaHubCardLongClick = { card, queue ->
                            selectedMediaHubSheetCard = card
                            selectedMediaHubSheetQueue = queue
                        },
                        onOpenMediaHubSection = { activeMediaHubSection = it },
                        onSongMoreClick = { song ->
                            selectedBottomSong = song
                            showBottomSheet = true
                        },
                        onOpenSaavnSection = { activeSaavnSection = it },
                    )
                }
                "EXPLORE" -> {
                    DiscoverExploreTab(
                        viewModel = viewModel,
                        ytExploreListState = ytExploreListState,
                        spotifyExploreListState = spotifyExploreListState,
                        saavnExploreListState = saavnExploreListState,
                        showsExploreListState = showsExploreListState,
                        radioExploreListState = radioExploreListState,
                        exploreTopChip = exploreTopChip,
                        onExploreTopChipChange = { exploreTopChip = it },
                        onBgColor = onBgColor,
                        nestedScrollConnection = nestedScrollConnection,
                        bottomListPadding = bottomListPadding,
                        topContentPadding = overlayTopBarHeight,
                        saavnLanguageKey = saavnLanguageKey,
                        onSaavnLanguageKeyChange = { saavnLanguageKey = it },
                        saavnHomeData = saavnHomeData,
                        isSaavnLoading = isSaavnLoading,
                        isSaavnRefreshing = isSaavnRefreshing,
                        onLoadSaavnLiveHome = { key, force -> loadSaavnLiveHome(key, forceRefresh = force) },
                        onStartSaavnRefresh = {
                            isSaavnRefreshing = true
                            loadSaavnLiveHome(saavnLanguageKey, forceRefresh = true)
                        },
                        podcastTopicKey = podcastTopicKey,
                        onPodcastTopicKeyChange = { podcastTopicKey = it },
                        audiobookTopicKey = audiobookTopicKey,
                        podcastFeedData = podcastFeedData,
                        audiobookFeedData = audiobookFeedData,
                        isPodcastHubLoading = isPodcastHubLoading,
                        isPodcastHubRefreshing = isPodcastHubRefreshing,
                        isAudiobookHubLoading = isAudiobookHubLoading,
                        isAudiobookHubRefreshing = isAudiobookHubRefreshing,
                        onLoadPodcastHub = { key, force -> loadPodcastHub(key, forceRefresh = force) },
                        onLoadAudiobookHub = { key, force -> loadAudiobookHub(key, forceRefresh = force) },
                        onStartShowsRefresh = {
                            isPodcastHubRefreshing = true
                            isAudiobookHubRefreshing = true
                            loadPodcastHub(podcastTopicKey, forceRefresh = true)
                            loadAudiobookHub(audiobookTopicKey, forceRefresh = true)
                        },
                        onTrackTap = handleYtTrackTap,
                        onTrackMore = handleYtTrackMore,
                        onNavigateToArtist = onNavigateToArtist,
                        onOpenMetroSectionDetail = { activeMetroSection = it },
                        onOpenExploreMood = { moodItem ->
                            activeExploreMoodTitle = moodItem.title
                            viewModel.loadExploreCategory(moodItem.endpoint)
                        },
                        onOpenSearchTab = { currentBottomTab = "SEARCH" },
                        onOpenYtPlaylistSheet = { track ->
                            selectedYtPlaylist = track
                            showYtPlaylistBottomSheet = true
                        },
                        onOpenSongSheet = { song ->
                            selectedBottomSong = song
                            showBottomSheet = true
                        },
                        onOpenSaavnCollection = { openSaavnCollection(it) },
                        onOpenSaavnSection = { activeSaavnSection = it },
                        onMediaHubCardClick = { card, queue -> handleMediaHubCardClick(card, queue) },
                        onMediaHubCardLongClick = { card, queue ->
                            selectedMediaHubSheetCard = card
                            selectedMediaHubSheetQueue = queue
                        },
                        onOpenMediaHubSection = { activeMediaHubSection = it },
                        isSpotifyAvailable = isSpotifyLoggedIn && spotifyHomeEnabled,
                        spotifyHomeShelves = orderedSpotifyShelves,
                        isSpotifyHomeLoading = isSpotifyHomeLoading,
                        isSpotifyHomeRefreshing = isSpotifyHomeRefreshing,
                        isSpotifySessionExpired = com.musicplayer.lytrix.spotify.SpotifyAuth.isSessionExpired,
                        onRefreshSpotifyExplore = {
                            if (isSpotifyLoggedIn) {
                                isSpotifyHomeRefreshing = true
                                scope.launch {
                                    spotifyHomeShelves = com.musicplayer.lytrix.spotify.SpotifyRepository.fetchHomeFeed(
                                        context,
                                        forceRefresh = true,
                                    )
                                    isSpotifyHomeRefreshing = false
                                }
                            }
                        },
                        onOpenSpotifyCard = { card -> openSpotifyCatalogCard(card) },
                        onLongClickSpotifyCard = { card ->
                            if (card.type == com.musicplayer.lytrix.spotify.SpotifyCardType.TRACK && card.song != null) {
                                selectedBottomSong = card.song
                                showBottomSheet = true
                            } else {
                                selectedSpotifyActionCard = card
                            }
                        },
                        onOpenSpotifySettings = onNavigateToOnlineSettings,
                    )
                }
                "SEARCH" -> {
                    DiscoverSearchTab(
                        viewModel = viewModel,
                        selectedExploreCategoryName = selectedExploreCategoryName,
                        onSelectExploreCategoryName = { selectedExploreCategoryName = it },
                        onOpenSearchOverlay = { isSearchScreenOpen = true },
                        onBgColor = onBgColor,
                        bottomListPadding = bottomListPadding,
                        onOpenYtPlaylistSheet = { track, type ->
                            selectedYtPlaylist = track
                            viewModel.ytPlaylistType.value = type
                            showYtPlaylistBottomSheet = true
                        },
                        onOpenSongSheet = { song ->
                            selectedBottomSong = song
                            showBottomSheet = true
                        },
                    )
                }
                "LIBRARY" -> {
                    DiscoverLibraryTab(
                        viewModel = viewModel,
                        currentLibraryView = currentLibraryView,
                        onLibraryViewChange = { currentLibraryView = it },
                        selectedLibraryFilter = selectedLibraryFilter,
                        onSelectLibraryFilter = { selectedLibraryFilter = it },
                        librarySpotifyOnly = librarySpotifyOnly,
                        onLibrarySpotifyOnlyChange = { librarySpotifyOnly = it },
                        isLibrarySearchActive = isLibrarySearchActive,
                        onLibrarySearchActiveChange = { isLibrarySearchActive = it },
                        librarySearchQuery = librarySearchQuery,
                        onLibrarySearchQueryChange = { librarySearchQuery = it },
                        selectedPlaylistName = selectedPlaylistName,
                        onSelectedPlaylistNameChange = { selectedPlaylistName = it },
                        refreshTriggerLocal = refreshTriggerLocal,
                        onRefresh = { refreshTriggerLocal++ },
                        bgColor = bgColor,
                        onBgColor = onBgColor,
                        cardBgColor = cardBgColor,
                        accentColor = accentColor,
                        bottomListPadding = bottomListPadding,
                        nestedScrollConnection = nestedScrollConnection,
                        topBarContent = {
                            if (!hideBars) {
                                LytrixTopAppBar(
                                    logoResId = com.musicplayer.lytrix.R.drawable.lytrix_logo,
                                    titleOverride = "Library",
                                    useRailPadding = false,
                                    onEventClick = onNavigateToWinterEvent,
                                    onHistoryClick = { showHistoryScreen = true },
                                    onProfileClick = { showProfileSheet = true },
                                )
                            }
                        },
                        onShowCreatePlaylistDialog = { showCreatePlaylistDialog = true },
                        onShowCreateShowsPlaylistDialog = { showCreateShowsPlaylistDialog = true },
                        onOpenSongSheet = { song ->
                            selectedBottomPodcast = null
                            selectedBottomSong = song
                            showBottomSheet = true
                        },
                        onOpenPodcastSheet = { ep ->
                            selectedBottomPodcast = ep
                            selectedBottomSong = null
                            showBottomSheet = true
                        },
                        onOpenMediaHubSheet = { card, queue ->
                            selectedMediaHubSheetCard = card
                            selectedMediaHubSheetQueue = queue
                        },
                        onNavigateToArtist = onNavigateToArtist,
                    )
                }
            }
            }
        }
    }

            // 🔥 নতুন সার্চ স্ক্রিনের ওভারলে
            AnimatedVisibility(
                visible = isSearchScreenOpen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.zIndex(30f)
            ) {
                SearchScreen(
                    viewModel = viewModel,
                    onNavigateBack = { isSearchScreenOpen = false },
                    onNavigateToArtist = onNavigateToArtist,
                    onSongMoreClick = { song ->
                        selectedBottomSong = song
                        showBottomSheet = true // 🔥 গানের বটম-শিট ওপেন হবে
                    },
                    onAddToPlaylistClick = { song ->
                        showPlaylistDialogForSong = song
                    },
                    onPlaylistMoreClick = { playlistTrack ->
                        selectedYtPlaylist = playlistTrack

                        // 🔥 ম্যাজিক ফিক্স: টাইপ সেট করা হচ্ছে যাতে এলবাম এলবামে আর প্লেলিস্ট প্লেলিস্টে সেভ হয়!
                        val isAlbum = playlistTrack.itemType.equals("Album", ignoreCase = true) || playlistTrack.artist.contains("Album", ignoreCase = true)
                        val isPodcast = playlistTrack.itemType.equals("Podcast", ignoreCase = true) || playlistTrack.artist.contains("Podcast", ignoreCase = true) || playlistTrack.id.startsWith("MPSP") || searchFilterContext == "Podcasts"
                        viewModel.ytPlaylistType.value = if (isAlbum) "Album" else if (isPodcast) "Podcast" else "Playlist"
                        showYtPlaylistBottomSheet = true
                    },
                    onOpenSpotifyCard = { card -> openSpotifyCatalogCard(card) },
                    onLongClickSpotifyCard = { card ->
                        if (card.type == com.musicplayer.lytrix.spotify.SpotifyCardType.TRACK && card.song != null) {
                            selectedBottomSong = card.song
                            showBottomSheet = true
                        } else {
                            selectedSpotifyActionCard = card
                        }
                    },
                    onOpenSpotifySettings = {
                        isSearchScreenOpen = false
                        onNavigateToOnlineSettings()
                    },
                )
            }

            if (showWrappedStoryDialog) {
                com.musicplayer.lytrix.ui.stats.WrappedStoryDialog(
                    onDismiss = { showWrappedStoryDialog = false },
                )
            }

            // ==========================================

            // 🔥 Choose Artist Premium Dialog (ArchiveToon Style)

            // ==========================================
            if (artistsListForDialog != null) {
                AlertDialog(
                    onDismissRequest = { artistsListForDialog = null },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(24.dp),
                    title = {
                        Text(
                            text = "Choose Artist",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    },
                    text = {
                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                            items(artistsListForDialog ?: emptyList()) { (artistName, exactArtistId) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            artistsListForDialog = null
                                            when {
                                                exactArtistId?.startsWith("spotify_artist_") == true && isSpotifyLoggedIn -> {
                                                    val cleanSpId = exactArtistId.removePrefix("spotify_artist_")
                                                    openSpotifyCatalogCard(
                                                        com.musicplayer.lytrix.spotify.SpotifyCatalogCard(
                                                            id = cleanSpId,
                                                            title = artistName,
                                                            subtitle = "Artist",
                                                            imageUrl = "",
                                                            type = com.musicplayer.lytrix.spotify.SpotifyCardType.ARTIST,
                                                        ),
                                                    )
                                                }
                                                exactArtistId?.startsWith("UC") == true || exactArtistId?.startsWith("HC") == true -> {
                                                    onNavigateToArtist(exactArtistId)
                                                }
                                                else -> onNavigateToArtist(artistName)
                                            }
                                        }
                                        .padding(vertical = 12.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = artistName,
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { artistsListForDialog = null }) {
                            Text("Cancel", color = Color.Gray, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

// ==========================================

            // 🔥 MELD STYLE FULL-SCREEN RECOGNITION UI (DIALOG FIX)

            // ==========================================
            if (isShazamActive) {
                androidx.compose.ui.window.Dialog(
                    onDismissRequest = { viewModel.cancelShazamRecognition() },
                    properties = androidx.compose.ui.window.DialogProperties(
                        usePlatformDefaultWidth = false, // পুরো স্ক্রিন নেবে
                        decorFitsSystemWindows = false // স্ট্যাটাস বার ও মিনি-প্লেয়ার কভার করবে
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF030303).copy(alpha = 0.98f))
                    ) {

                        // 🔥 মাঝখানের কন্টেন্ট
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)
                        ) {
                            when (val state = shazamState) {
                                is com.musicplayer.lytrix.shazam.RecognitionStatus.Listening -> {
                                    val infiniteTransition = rememberInfiniteTransition()
                                    val scale by infiniteTransition.animateFloat(
                                        initialValue = 1f, targetValue = 1.3f,
                                        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse)
                                    )
                                    Box(modifier = Modifier.size(120.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape).background(Color(0xFFE57373).copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                                        Box(modifier = Modifier.size(80.dp).clip(CircleShape).background(Color(0xFFE57373)), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Text("Listening...", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                                is com.musicplayer.lytrix.shazam.RecognitionStatus.Processing -> {
                                    val infiniteTransition = rememberInfiniteTransition()
                                    val rotation by infiniteTransition.animateFloat(initialValue = 0f, targetValue = 360f, animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)))
                                    Box(modifier = Modifier.size(80.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = accentColor, modifier = Modifier.size(40.dp).graphicsLayer { rotationZ = rotation })
                                    }
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Text("Processing...", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                                is com.musicplayer.lytrix.shazam.RecognitionStatus.NoMatch -> {
                                    Box(modifier = Modifier.size(80.dp).clip(CircleShape).background(Color.Gray.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Close, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(40.dp))
                                    }
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Text(state.message, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                                is com.musicplayer.lytrix.shazam.RecognitionStatus.Success -> {
                                    val result = state.result
                                    AsyncImage(
                                        model = result.coverArtHqUrl ?: result.coverArtUrl,
                                        contentDescription = null, contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(240.dp).clip(RoundedCornerShape(16.dp)).shadow(12.dp)
                                    )
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Text(text = result.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(text = result.artist, color = Color.Gray, fontSize = 16.sp, textAlign = TextAlign.Center)
                                    Spacer(modifier = Modifier.height(40.dp))

                                    // Play on Lytrix
                                    Button(
                                        onClick = {
                                            viewModel.cancelShazamRecognition()
                                            val query = "${result.title} ${result.artist}"
                                            searchQuery = query
                                            viewModel.setSearchQuery(query)
                                            currentBottomTab = "SEARCH"
                                            currentSearchTab = "SEARCH_RESULTS"
                                            isSearchScreenOpen = true
                                            viewModel.searchInnerTube(query, "All")
                                        },
                                        modifier = Modifier.fillMaxWidth(0.85f).height(56.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                        shape = RoundedCornerShape(28.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Play on Lytrix", color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                is com.musicplayer.lytrix.shazam.RecognitionStatus.Error -> {
                                    Text(state.message, color = Color.Red, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                                else -> {}
                            }
                        }

                        // 🔥 নিচের বটম বার (Cancel / Re-listen / Close)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(bottom = 48.dp, start = 24.dp, end = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when (shazamState) {
                                is com.musicplayer.lytrix.shazam.RecognitionStatus.Listening,
                                is com.musicplayer.lytrix.shazam.RecognitionStatus.Processing -> {
                                    OutlinedButton(
                                        onClick = { viewModel.cancelShazamRecognition() },
                                        modifier = Modifier.height(50.dp).width(140.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                                    ) {
                                        Text("Cancel", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                else -> { // Success, NoMatch, Error
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                            OutlinedButton(
                                                onClick = { viewModel.startShazamRecognition(context) },
                                                modifier = Modifier.height(50.dp).weight(1f),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                                            ) {
                                                Text("Re-listen", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.cancelShazamRecognition() },
                                                modifier = Modifier.height(50.dp).weight(1f),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                                            ) {
                                                Text("Close", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        TextButton(
                                            onClick = { com.musicplayer.lytrix.utils.QuickSettingsTileHelper.requestRecognizeSongTile(context) }
                                        ) {
                                            Text(
                                                text = "Pin \"Recognize Song\" to Quick Settings",
                                                fontSize = 12.sp,
                                                color = Color(0xFF4FD1C5),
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

// 🔥 প্রিমিয়াম ভাসমান বটম বার (ল্যান্ডস্কেপে হাইড)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(20f),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = !hideBars && !isLandscape,
            enter = slideInVertically(initialOffsetY = { it }) + expandVertically(),
            exit = slideOutVertically(targetOffsetY = { it }) + shrinkVertically(),
            modifier = Modifier.padding(bottom = floatingBarBottomPadding) // 🔥 মিনিপ্লেয়ারের ঠিক উপরে পারফেক্ট গ্যাপ (৭৬ ডিপি বা ১৬ ডিপি)
        ) {
            val isWinterFrostNav = com.musicplayer.lytrix.ui.component.rememberIsWinterFrostActiveFor(
                com.musicplayer.lytrix.ui.component.FrostedIceMath.FrostTarget.TABS_NAV
            )
            val isLightNav = !LocalIsDarkTheme.current
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(64.dp)
                    .holidaySnowLedge(
                        id = "online_bottom_nav",
                        cornerRadius = 32.dp,
                        open = !hideBars && !isLandscape,
                    )
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(elevation = 16.dp, shape = RoundedCornerShape(32.dp), spotColor = Color.Black)
                    .clip(RoundedCornerShape(32.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .then(
                        if (isWinterFrostNav) Modifier
                        else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(32.dp))
                    )
            ) {
                com.musicplayer.lytrix.ui.component.FrostedIceSkatersOverlay(
                    modifier = Modifier.matchParentSize(),
                    cornerRadius = 32.dp,
                    isLightSurface = isLightNav,
                    compact = true,
                    skaterCount = 2,
                    enabled = isWinterFrostNav,
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                val navHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                val tabs = listOf(
                    Triple("HOME", Pair(com.musicplayer.lytrix.ui.icons.LytrixIcons.Outlined.Home, com.musicplayer.lytrix.ui.icons.LytrixIcons.Filled.Home), "Home"),
                    Triple("EXPLORE", Pair(Icons.Outlined.Explore, Icons.Filled.Explore), "Explore"),
                    Triple("SEARCH", Pair(com.musicplayer.lytrix.ui.icons.LytrixIcons.Outlined.Search, com.musicplayer.lytrix.ui.icons.LytrixIcons.Filled.Search), "Search"),
                    Triple("LIBRARY", Pair(com.musicplayer.lytrix.ui.icons.LytrixIcons.Outlined.LibraryMusic, com.musicplayer.lytrix.ui.icons.LytrixIcons.Filled.LibraryMusic), "Library")
                )
                tabs.forEach { (tabId, iconPair, label) ->
                    val isSelected = currentBottomTab == tabId
                    val tabInteraction = remember { MutableInteractionSource() }
                    val tabBg by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        animationSpec = tween(260),
                        label = "onlineTabBg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(260),
                        label = "onlineTabContent"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .tactileSpringPress(tabInteraction, 0.92f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(tabBg)
                            .clickable(interactionSource = tabInteraction, indication = ripple()) {
                                navHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                currentBottomTab = tabId
                                if (tabId == "SEARCH") currentSearchTab = "EXPLORE"
                                if (tabId == "LIBRARY") currentLibraryView = "MAIN"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            com.musicplayer.lytrix.ui.icons.MorphingMetroIcon(
                                selected = isSelected,
                                outlinedIcon = iconPair.first,
                                filledIcon = iconPair.second,
                                contentDescription = label,
                                tint = contentColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                color = contentColor,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
            }
            }
        }
    }
    }
    if (showProfileSheet) {
        val context = LocalContext.current
        val isAdFreeLive by AdManager.isAdFreeFlow.collectAsState()
        val isPremiumUser = remember(showProfileSheet, isAdFreeLive) { isUserPremium(context) }
        val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        ProfileBottomSheet(
            isPremium = isPremiumUser,
            onDismiss = { showProfileSheet = false },
            onMyProfile = {
                showProfileSheet = false
                if (currentUser != null) {
                    onNavigateToProfile()  // ইউজার লগ-ইন করা থাকলে প্রোফাইল পেজে যাবে
                } else {
                    android.widget.Toast.makeText(context, "Please Sign In to view your Profile", android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            onFriends = {
                showProfileSheet = false
                if (currentUser != null) {
                    onNavigateToFriends()  // ইউজার লগ-ইন করা থাকলে ফ্রেন্ড পেজে যাবে
                } else {
                    android.widget.Toast.makeText(context, "Please Sign In first to use Friends feature", android.widget.Toast.LENGTH_SHORT).show() // গেস্ট হলে এই মেসেজ দেখাবে, পেজে যাবে না
                }
            },
            onListenTogether = {
                showProfileSheet = false
                onNavigateToListenTogether()  // 🔥 সরাসরি navigate
            },
            onUpgrade = {
                showProfileSheet = false
                showPremiumDialog = true
            },
            onSettings = {
                showProfileSheet = false
                onNavigateToOnlineSettings()
            },
            onDownloads = {
                showProfileSheet = false
                showDownloadsScreen = true
            },
            onSupport = {
                showProfileSheet = false
                try {
                    val intent = android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://t.me/lytrixsupport")
                    )
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "Could not open Telegram link", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // 🔥 প্রিমিয়াম ডাউনলোড স্ক্রিন ডিসপ্লে (প্রোফাইল শিটের বাইরে আনা হয়েছে)
    if (showDownloadsScreen) {
        DownloadsScreen(
            onNavigateBack = { showDownloadsScreen = false },
            onPlaySong = { task ->
                val song = com.musicplayer.lytrix.model.JioSaavnSong(
                    id = task.id,
                    name = task.title,
                    artist = task.artist,
                    imageUrl = task.imageUrl,
                    downloadUrl = task.providedUrl
                )
                viewModel.playOnlineSongWithAd(context, song, listOf(song))
            }
        )
    }
    if (showHistoryScreen) {
        com.musicplayer.lytrix.ui.screens.HistoryScreen(
            viewModel = viewModel,
            onNavigateBack = { showHistoryScreen = false }
        )
    }
    activeSaavnCollection?.let { card ->
        val details = activeSaavnCollectionDetails
        val colSongs = details?.songs.orEmpty()
        val colTitle = details?.title?.takeIf { it.isNotBlank() } ?: card.title
        val colSubtitle = details?.subtitle?.takeIf { it.isNotBlank() } ?: card.subtitle
        val colArtwork = details?.imageUrl?.takeIf { it.isNotBlank() } ?: card.imageUrl
        val isAlbumCol = card.type == com.musicplayer.lytrix.saavn.SaavnItemType.ALBUM
        val dbName = if (isAlbumCol) "online_albums_meta" else "online_playlists_meta"
        val prefix = if (isAlbumCol) "online_album_" else "online_pl_"
        val plPrefs = context.getSharedPreferences(dbName, Context.MODE_PRIVATE)
        var isSavedCol by remember(colTitle) {
            mutableStateOf(plPrefs.getStringSet("names", emptySet())?.contains(colTitle) == true)
        }
        val isFullyDlCol = remember(colSongs) {
            colSongs.isNotEmpty() && colSongs.all {
                com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(context, it.id, it.name)
            }
        }
        MetroSaavnCollectionScreen(
            viewModel = viewModel,
            collectionId = card.id,
            title = colTitle,
            subtitle = details?.author?.takeIf { it.isNotBlank() } ?: if (isAlbumCol) colSubtitle.removePrefix("Album • ").ifBlank { "JioSaavn" } else "JioSaavn",
            artworkUrl = colArtwork,
            songs = colSongs,
            isLoading = isSaavnCollectionLoading,
            isSaved = isSavedCol,
            isFullyDownloaded = isFullyDlCol,
            isAlbum = isAlbumCol,
            year = details?.year.orEmpty(),
            fansText = details?.fansText.orEmpty(),
            description = details?.description.orEmpty(),
            onBack = { activeSaavnCollection = null },
            onToggleSave = { displayImage ->
                val set = plPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                val songPrefs = context.getSharedPreferences("$prefix$colTitle", Context.MODE_PRIVATE)
                val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
                val timePrefs = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
                val sourcePrefsSave = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
                val idPrefsSave = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
                if (isSavedCol) {
                    set.remove(colTitle)
                    songPrefs.edit().clear().apply()
                    coverPrefs.edit().remove(colTitle).apply()
                    timePrefs.edit().remove(colTitle).apply()
                    sourcePrefsSave.edit().remove(colTitle).apply()
                    idPrefsSave.edit().remove(colTitle).apply()
                    plPrefs.edit().remove("count_$colTitle").apply()
                    Toast.makeText(context, "Removed from Library", Toast.LENGTH_SHORT).show()
                } else {
                    set.add(colTitle)
                    val editor = songPrefs.edit()
                    colSongs.forEach { s ->
                        val obj = JSONObject()
                        obj.put("id", s.id)
                        obj.put("title", s.name)
                        obj.put("name", s.name)
                        obj.put("artist", s.artist)
                        obj.put("imageUrl", s.imageUrl)
                        obj.put("downloadUrl", s.downloadUrl)
                        editor.putString(s.id, obj.toString())
                    }
                    editor.apply()
                    coverPrefs.edit().putString(colTitle, displayImage).apply()
                    timePrefs.edit().putLong(colTitle, System.currentTimeMillis()).apply()
                    sourcePrefsSave.edit().putString(colTitle, "JioSaavn").apply()
                    idPrefsSave.edit().putString(colTitle, "saavn_${if (isAlbumCol) "album" else "playlist"}_${card.id}").apply()
                    plPrefs.edit().putInt("count_$colTitle", colSongs.size).apply()
                    Toast.makeText(context, "Saved to Library", Toast.LENGTH_SHORT).show()
                }
                plPrefs.edit().putStringSet("names", set).apply()
                isSavedCol = !isSavedCol
                refreshTriggerLocal++
            },
            onDownloadAll = {
                if (!isFullyDlCol && colSongs.isNotEmpty()) {
                    requestDownloadWithAd(context, colTitle, isPlaylist = true) {
                        colSongs.forEach { s ->
                            if (!com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(context, s.id, s.name)) {
                                com.musicplayer.lytrix.playback.OkHttpDownloader.startDownload(
                                    context = context,
                                    songId = s.id,
                                    title = s.name,
                                    artist = s.artist,
                                    imageUrl = s.imageUrl,
                                    providedUrl = s.downloadUrl,
                                    source = com.musicplayer.lytrix.playback.DownloadSource.JIOSAAVN,
                                )
                            }
                        }
                        Toast.makeText(context, "Downloading tracks...", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onPlayTrack = { clickedSong, orderedSongs, _ ->
                viewModel.playOnlineSongWithAd(context, clickedSong, orderedSongs)
            },
            onTrackMenuClick = { song ->
                selectedBottomSong = song
                showBottomSheet = true
            },
            bottomPadding = bottomListPadding,
        )
    }
    if (showPremiumDialog) {
        val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
        PremiumActivationDialog(
            accentColor = accentColor,
            onDismiss = { showPremiumDialog = false },
            onSuccess = {
                showPremiumDialog = false
                Toast.makeText(context, "🎉 Premium Activated!", Toast.LENGTH_LONG).show()
            }
        )
    }

// ==========================================

    // 🔥 Dialog: Create Playlist (Called from FAB)

    // ==========================================
    activeSaavnSection?.let { sec ->
        Box(modifier = Modifier.fillMaxSize().zIndex(34f)) {
            MetroSaavnSectionDetailOverlay(
                section = sec,
                onBack = { activeSaavnSection = null },
                onItemClick = { card ->
                    if (card.type == com.musicplayer.lytrix.saavn.SaavnItemType.SONG && card.song != null) {
                        val songList = sec.items.mapNotNull { it.song }
                        scope.launch(Dispatchers.IO) {
                            val playable = com.musicplayer.lytrix.saavn.JioSaavnLiveRepository.resolvePlayableSong(card.song)
                            withContext(Dispatchers.Main) {
                                val queue = songList.map { if (it.id == playable.id) playable else it }
                                viewModel.playOnlineSongWithAd(context, playable, queue.ifEmpty { listOf(playable) })
                            }
                        }
                    } else {
                        openSaavnCollection(card)
                    }
                },
                onSongMoreClick = { song ->
                    selectedBottomSong = song
                    showBottomSheet = true
                },
                bottomPadding = bottomListPadding,
            )
        }
    }
    activeMediaHubSection?.let { sec ->
        Box(modifier = Modifier.fillMaxSize().zIndex(34f)) {
            MetroMediaHubSectionDetailOverlay(
                section = sec,
                onBack = { activeMediaHubSection = null },
                onCardClick = { card -> handleMediaHubCardClick(card, sec.items) },
                onCardLongClick = { card ->
                    selectedMediaHubSheetCard = card
                    selectedMediaHubSheetQueue = sec.items
                },
                bottomPadding = bottomListPadding,
            )
        }
    }
    activeMediaHubCollectionCard?.let { card ->
        Box(modifier = Modifier.fillMaxSize().zIndex(35f)) {
            MetroMediaHubCollectionOverlay(
                card = card,
                details = activeMediaHubCollectionDetails,
                isLoading = isMediaHubCollectionLoading,
                context = context,
                viewModel = viewModel,
                onBack = {
                    activeMediaHubCollectionCard = null
                    activeMediaHubCollectionDetails = null
                },
                onSavedStateChanged = { refreshTriggerLocal++ },
                onDownloadEpisode = { kind, ep ->
                    if (kind == com.musicplayer.lytrix.media.MediaHubKind.AUDIOBOOK) {
                        downloadAudiobookSecurely(context, ep)
                    } else {
                        downloadPodcastSecurely(context, ep)
                    }
                },
                bottomPadding = bottomListPadding,
            )
        }
    }
    selectedMediaHubSheetCard?.let { card ->
        MetroMediaHubCardBottomSheet(
            card = card,
            context = context,
            onDismiss = { selectedMediaHubSheetCard = null },
            onOpenOrPlay = {
                selectedMediaHubSheetCard = null
                handleMediaHubCardClick(card, selectedMediaHubSheetQueue)
            },
            onLikedChanged = { refreshTriggerLocal++ },
            onDownloadEpisode = { kind, ep ->
                if (kind == com.musicplayer.lytrix.media.MediaHubKind.AUDIOBOOK) {
                    downloadAudiobookSecurely(context, ep)
                } else {
                    downloadPodcastSecurely(context, ep)
                }
            },
        )
    }
    selectedSpotifyActionCard?.let { card ->
        val isAlbumCard = card.type == com.musicplayer.lytrix.spotify.SpotifyCardType.ALBUM
        val metaPrefName = if (isAlbumCard) "online_albums_meta" else "online_playlists_meta"
        val metaPrefsCard = context.getSharedPreferences(metaPrefName, Context.MODE_PRIVATE)
        val safeTitleCard = card.title.replace('/', '_')
        val idPrefsCard = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
        val savedIdMatch = metaPrefsCard.getStringSet("names", emptySet())?.any { savedName ->
            savedName == safeTitleCard || idPrefsCard.getString(savedName, "")?.contains(card.id) == true
        } == true
        var isCardSaved by remember(card.id, savedIdMatch) { mutableStateOf(savedIdMatch) }

        fun loadSpotifyCardTracks(onLoaded: (List<JioSaavnSong>) -> Unit) {
            Toast.makeText(context, "Loading Spotify tracks...", Toast.LENGTH_SHORT).show()
            scope.launch(Dispatchers.IO) {
                val tracks = when {
                    card.id == "liked_songs" -> com.musicplayer.lytrix.spotify.SpotifyRepository.fetchLikedSongs(context)
                    isAlbumCard -> com.musicplayer.lytrix.spotify.SpotifyRepository.fetchRemoteAlbumDetails(context, card.id, card.title, card.imageUrl).tracks
                    else -> com.musicplayer.lytrix.spotify.SpotifyRepository.fetchRemotePlaylistDetails(context, card.id, card.title, card.imageUrl).tracks
                }
                withContext(Dispatchers.Main) {
                    if (tracks.isEmpty()) {
                        Toast.makeText(context, "Could not load tracks", Toast.LENGTH_SHORT).show()
                    } else {
                        onLoaded(tracks)
                    }
                }
            }
        }

        com.musicplayer.lytrix.ui.screens.spotify.SpotifyCollectionActionSheet(
            card = card,
            isSavedInLibrary = isCardSaved,
            onDismiss = { selectedSpotifyActionCard = null },
            onOpen = { openSpotifyCatalogCard(card) },
            onPlay = { loadSpotifyCardTracks { tracks -> viewModel.playOnlineSongWithAd(context, tracks.first(), tracks) } },
            onShuffle = {
                loadSpotifyCardTracks { tracks ->
                    val shuffled = tracks.shuffled()
                    viewModel.playOnlineSongWithAd(context, shuffled.first(), shuffled, isShuffle = true)
                }
            },
            onPlayNext = { loadSpotifyCardTracks { tracks -> viewModel.enqueueOnlineSongs(context, tracks, playNext = true) } },
            onAddToQueue = { loadSpotifyCardTracks { tracks -> viewModel.enqueueOnlineSongs(context, tracks, playNext = false) } },
            onToggleSaveLibrary = {
                val willSave = !isCardSaved
                val existing = metaPrefsCard.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                if (!willSave) {
                    existing.remove(safeTitleCard)
                    metaPrefsCard.edit().putStringSet("names", existing).apply()
                    isCardSaved = false
                    Toast.makeText(context, "Removed from Library", Toast.LENGTH_SHORT).show()
                } else {
                    existing.add(safeTitleCard)
                    metaPrefsCard.edit().putStringSet("names", existing).apply()
                    context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit().putString(safeTitleCard, "Spotify").apply()
                    context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE).edit().putLong(safeTitleCard, System.currentTimeMillis()).apply()
                    val rawSavedId = if (isAlbumCard) "spotify_album_${card.id}" else card.id
                    idPrefsCard.edit().putString(safeTitleCard, rawSavedId).apply()
                    if (card.imageUrl.isNotBlank()) {
                        context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE).edit().putString(safeTitleCard, card.imageUrl).apply()
                    }
                    isCardSaved = true
                    Toast.makeText(context, "Saved to Library", Toast.LENGTH_SHORT).show()
                }
                scope.launch {
                    com.musicplayer.lytrix.spotify.SpotifyRepository.setSpotifyCollectionInAccount(
                        context = context,
                        collectionId = card.id,
                        isAlbum = isAlbumCard,
                        save = willSave,
                    )
                }
                refreshTriggerLocal++
            },
            onDownloadAll = {
                loadSpotifyCardTracks { tracks ->
                    downloadSongsBatchSecurely(context, card.title, tracks)
                }
            },
            onShareLink = {
                val cleanId = card.id.removePrefix("spotify_album_").removePrefix("spotify_playlist_")
                    .removePrefix("spotify:album:").removePrefix("spotify:playlist:").trim()
                val sharePath = when (card.type) {
                    com.musicplayer.lytrix.spotify.SpotifyCardType.ALBUM -> "album/$cleanId"
                    com.musicplayer.lytrix.spotify.SpotifyCardType.ARTIST -> "artist/$cleanId"
                    else -> "playlist/$cleanId"
                }
                val shareUrl = "https://open.spotify.com/$sharePath"
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, "${card.title}\n$shareUrl")
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Share"))
            },
        )
    }
    activeExploreMoodTitle?.let { moodTitle ->
        Box(modifier = Modifier.fillMaxSize().zIndex(34f)) {
            MetroMoodCategoryOverlay(
                title = moodTitle,
                sections = exploreCategoryPlaylists,
                onBack = { activeExploreMoodTitle = null },
                onTrackClick = handleYtTrackTap,
                onTrackLongClick = handleYtTrackMore,
                onOpenSectionDetail = { payload -> activeMetroSection = payload },
                bottomPadding = bottomListPadding,
            )
        }
    }
    activeMetroSection?.let { payload ->
        Box(modifier = Modifier.fillMaxSize().zIndex(35f)) {
            MetroSectionDetailOverlay(
                payload = payload,
                viewModel = viewModel,
                onBack = { activeMetroSection = null },
                onTrackClick = handleYtTrackTap,
                onTrackLongClick = handleYtTrackMore,
                bottomPadding = bottomListPadding,
            )
        }
    }
    activeSpotifyCollectionCard?.let { spCard ->
        val details = activeSpotifyCollectionDetails
        val isAlbum = spCard.type == com.musicplayer.lytrix.spotify.SpotifyCardType.ALBUM
        val resolvedTitle = details?.title?.ifBlank { spCard.title } ?: spCard.title
        val resolvedSubtitle = details?.subtitle?.ifBlank { spCard.subtitle } ?: spCard.subtitle
        val resolvedCover = details?.imageUrl?.ifBlank { spCard.imageUrl } ?: spCard.imageUrl
        val plMeta = context.getSharedPreferences(
            if (isAlbum) "online_albums_meta" else "online_playlists_meta",
            Context.MODE_PRIVATE,
        )
        val safeTitle = resolvedTitle.replace('/', '_')
        var isSavedInLib by remember(spCard.id, safeTitle) {
            mutableStateOf(plMeta.getStringSet("names", emptySet())?.contains(safeTitle) == true)
        }
        var spDownloadedCount by remember { mutableStateOf(0) }
        LaunchedEffect(activeSpotifyCollectionTracks) {
            spDownloadedCount = activeSpotifyCollectionTracks.count {
                com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(context, it.id, it.name)
            }
        }
        val resolverVersion by com.musicplayer.lytrix.spotify.SpotifyTrackResolver.matchStateVersion.collectAsState()
        val missingTrackIds = remember(activeSpotifyCollectionTracks, details?.unplayableTrackIds, resolverVersion) {
            com.musicplayer.lytrix.spotify.SpotifyRepository.collectMissingOnYouTubeIds(
                context = context,
                tracks = activeSpotifyCollectionTracks,
                unplayableIds = details?.unplayableTrackIds.orEmpty(),
            )
        }
        Box(modifier = Modifier.fillMaxSize().zIndex(38f)) {
            com.musicplayer.lytrix.ui.screens.spotify.MeldSpotifyCollectionScreen(
                viewModel = viewModel,
                collectionId = spCard.id,
                title = resolvedTitle,
                subtitle = resolvedSubtitle,
                artworkUrl = resolvedCover,
                songs = activeSpotifyCollectionTracks,
                isAlbum = isAlbum,
                isLoading = isSpotifyCollectionLoading,
                isSaved = isSavedInLib,
                isFullyDownloaded = activeSpotifyCollectionTracks.isNotEmpty() && spDownloadedCount == activeSpotifyCollectionTracks.size,
                description = details?.description.orEmpty(),
                missingOnYouTubeCount = missingTrackIds.size,
                missingTrackIds = missingTrackIds,
                errorMessage = details?.errorMessage,
                canEditDetails = details?.canEditDetails == true,
                canEditItems = details?.canEditItems == true,
                canDelete = details?.canDelete == true,
                trackUids = details?.trackUids.orEmpty(),
                onBack = {
                    activeSpotifyCollectionCard = null
                    activeSpotifyCollectionTracks = emptyList()
                    activeSpotifyCollectionDetails = null
                    isSpotifyCollectionLoading = false
                },
                onRetry = { openSpotifyCatalogCard(spCard) },
                onToggleSave = { displayImage ->
                    val existing = plMeta.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                    val willSave = !isSavedInLib
                    if (!willSave) {
                        existing.remove(safeTitle)
                        plMeta.edit().putStringSet("names", existing).apply()
                        isSavedInLib = false
                        Toast.makeText(context, "Removed from Library", Toast.LENGTH_SHORT).show()
                    } else {
                        existing.add(safeTitle)
                        plMeta.edit().putStringSet("names", existing).putInt("count_$safeTitle", activeSpotifyCollectionTracks.size).apply()
                        context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit().putString(safeTitle, "Spotify").apply()
                        context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE).edit().putLong(safeTitle, System.currentTimeMillis()).apply()
                        val rawSavedId = if (isAlbum) "spotify_album_${spCard.id}" else spCard.id
                        context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE).edit().putString(safeTitle, rawSavedId).apply()
                        if (displayImage.isNotBlank()) {
                            context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE).edit().putString(safeTitle, displayImage).apply()
                        }
                        isSavedInLib = true
                        Toast.makeText(context, "Saved to Library", Toast.LENGTH_SHORT).show()
                    }
                    scope.launch {
                        com.musicplayer.lytrix.spotify.SpotifyRepository.setSpotifyCollectionInAccount(
                            context = context,
                            collectionId = spCard.id,
                            isAlbum = isAlbum,
                            save = willSave,
                        )
                    }
                    refreshTriggerLocal++
                },
                onDownloadAll = {
                    downloadSongsBatchSecurely(
                        context = context,
                        collectionTitle = spCard.title,
                        songs = activeSpotifyCollectionTracks,
                    )
                },
                onPlayTrack = { song, list, _ ->
                    com.musicplayer.lytrix.spotify.SpotifyRepository.recordCollectionPlayed(context, resolvedTitle)
                    viewModel.playOnlineSongWithAd(context, song, list)
                },
                onShufflePlay = { list ->
                    com.musicplayer.lytrix.spotify.SpotifyRepository.recordCollectionPlayed(context, resolvedTitle)
                    val shuffled = list.shuffled()
                    if (shuffled.isNotEmpty()) viewModel.playOnlineSongWithAd(context, shuffled.first(), shuffled, isShuffle = true)
                },
                onTrackMenuClick = { song ->
                    selectedBottomSong = song
                    showBottomSheet = true
                },
                onPlayNextAll = { tracks -> viewModel.enqueueOnlineSongs(context, tracks, playNext = true) },
                onAddToQueueAll = { tracks -> viewModel.enqueueOnlineSongs(context, tracks, playNext = false) },
                onCopyToLocalPlaylist = { tracksToCopy -> spotifyCopyToLocalTracks = tracksToCopy },
                onEditDetails = { newName, newDesc ->
                    scope.launch {
                        val ok = com.musicplayer.lytrix.spotify.SpotifyRepository.editSpotifyPlaylistDetails(
                            context = context,
                            playlistId = spCard.id,
                            name = newName,
                            description = newDesc,
                        )
                        Toast.makeText(
                            context,
                            if (ok) "Spotify playlist updated" else "Could not update Spotify playlist",
                            Toast.LENGTH_SHORT,
                        ).show()
                        if (ok) openSpotifyCatalogCard(spCard.copy(title = newName))
                    }
                },
                onDeletePlaylist = {
                    scope.launch {
                        val ok = com.musicplayer.lytrix.spotify.SpotifyRepository.setSpotifyCollectionInAccount(
                            context = context,
                            collectionId = spCard.id,
                            isAlbum = false,
                            save = false,
                        )
                        if (ok) {
                            val existing = plMeta.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                            existing.remove(safeTitle)
                            plMeta.edit().putStringSet("names", existing).apply()
                            refreshTriggerLocal++
                            activeSpotifyCollectionCard = null
                            activeSpotifyCollectionDetails = null
                            activeSpotifyCollectionTracks = emptyList()
                            Toast.makeText(context, "Playlist removed from Spotify", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Could not remove playlist", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onRemoveTrackFromSpotify = { targetSong, uid ->
                    scope.launch {
                        val ok = com.musicplayer.lytrix.spotify.SpotifyRepository.removeTrackFromSpotifyPlaylist(
                            context = context,
                            playlistId = spCard.id,
                            trackUid = uid,
                        )
                        if (ok) {
                            activeSpotifyCollectionTracks = activeSpotifyCollectionTracks.filterNot { it.id == targetSong.id }
                            Toast.makeText(context, "Removed from Spotify playlist", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Could not remove track", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onMoveTrackInSpotify = { fromUid, beforeUid, reordered ->
                    activeSpotifyCollectionTracks = reordered
                    scope.launch {
                        val ok = com.musicplayer.lytrix.spotify.SpotifyRepository.moveTrackInSpotifyPlaylist(
                            context = context,
                            playlistId = spCard.id,
                            fromUid = fromUid,
                            beforeUid = beforeUid,
                        )
                        if (!ok) {
                            Toast.makeText(context, "Reorder failed — reloading", Toast.LENGTH_SHORT).show()
                            openSpotifyCatalogCard(spCard)
                        }
                    }
                },
                bottomPadding = bottomListPadding,
            )
        }
    }
    activeSpotifyArtistCard?.let { artistCard ->
        var isFollowingArtist by remember(artistCard.id, refreshTriggerLocal) {
            mutableStateOf(
                com.musicplayer.lytrix.spotify.SpotifyRepository.isSpotifyArtistFollowed(context, artistCard.id),
            )
        }
        Box(modifier = Modifier.fillMaxSize().zIndex(37f)) {
            com.musicplayer.lytrix.ui.screens.spotify.MeldSpotifyArtistScreen(
                viewModel = viewModel,
                artistCard = artistCard,
                overview = activeSpotifyArtistOverview,
                isLoading = isSpotifyArtistLoading,
                isFollowing = isFollowingArtist,
                onBack = {
                    activeSpotifyArtistCard = null
                    activeSpotifyArtistOverview = null
                    isSpotifyArtistLoading = false
                },
                onRetry = { openSpotifyCatalogCard(artistCard) },
                onToggleFollow = { willFollow, name, img ->
                    isFollowingArtist = willFollow
                    scope.launch {
                        val ok = com.musicplayer.lytrix.spotify.SpotifyRepository.setSpotifyArtistFollowed(
                            context = context,
                            rawArtistId = artistCard.id,
                            follow = willFollow,
                            artistName = name,
                            coverUrl = img,
                        )
                        if (ok) {
                            refreshTriggerLocal++
                            Toast.makeText(
                                context,
                                if (willFollow) "Added to Spotify library" else "Removed from Spotify library",
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            isFollowingArtist = !willFollow
                            Toast.makeText(context, "Could not update Spotify follow", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onDownloadAll = { tracks ->
                    downloadSongsBatchSecurely(
                        context = context,
                        collectionTitle = artistCard.title,
                        songs = tracks,
                    )
                },
                onPlayNextAll = { tracks -> viewModel.enqueueOnlineSongs(context, tracks, playNext = true) },
                onAddToQueueAll = { tracks -> viewModel.enqueueOnlineSongs(context, tracks, playNext = false) },
                onCopyToLocalPlaylist = { tracks -> spotifyCopyToLocalTracks = tracks },
                onOpenOnYouTube = { artistName ->
                    activeSpotifyArtistCard = null
                    onNavigateToArtist(artistName)
                },
                onOpenCatalogCard = { targetCard -> openSpotifyCatalogCard(targetCard) },
                onPlayTrack = { song, list, _ -> viewModel.playOnlineSongWithAd(context, song, list) },
                onShufflePlay = { list ->
                    val shuffled = list.shuffled()
                    if (shuffled.isNotEmpty()) viewModel.playOnlineSongWithAd(context, shuffled.first(), shuffled, isShuffle = true)
                },
                onTrackMenuClick = { song ->
                    selectedBottomSong = song
                    showBottomSheet = true
                },
                bottomPadding = bottomListPadding,
            )
        }
    }
    spotifyCopyToLocalTracks?.let { tracksToCopy ->
        val plMetaLocal = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
        val srcPrefsLocal = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        val customTargets = remember(spotifyCopyToLocalTracks, refreshTriggerLocal) {
            plMetaLocal.getStringSet("names", emptySet()).orEmpty()
                .filter { !srcPrefsLocal.getString(it, "").equals("Spotify", ignoreCase = true) }
                .sorted()
        }
        var newCopyPlName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { spotifyCopyToLocalTracks = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Copy ${tracksToCopy.size} songs to playlist", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (customTargets.isNotEmpty()) {
                        LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                            items(customTargets) { plName ->
                                Text(
                                    text = plName,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val added = com.musicplayer.lytrix.spotify.SpotifyRepository.copySongsToCustomPlaylist(
                                                context, plName, tracksToCopy,
                                            )
                                            refreshTriggerLocal++
                                            spotifyCopyToLocalTracks = null
                                            Toast.makeText(context, "Added $added tracks to $plName", Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(10.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newCopyPlName,
                        onValueChange = { newCopyPlName = it },
                        placeholder = { Text("Or create new playlist...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newCopyPlName.isNotBlank(),
                    onClick = {
                        val name = newCopyPlName.trim()
                        val added = com.musicplayer.lytrix.spotify.SpotifyRepository.copySongsToCustomPlaylist(context, name, tracksToCopy)
                        refreshTriggerLocal++
                        spotifyCopyToLocalTracks = null
                        Toast.makeText(context, "Created & added $added tracks to $name", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Create & Copy") }
            },
            dismissButton = {
                TextButton(onClick = { spotifyCopyToLocalTracks = null }) { Text("Cancel") }
            },
        )
    }
    chooseVersionSong?.let { targetSong ->
        val playingSong by viewModel.currentSong.collectAsState()
        com.musicplayer.lytrix.ui.screens.spotify.SpotifyChooseVersionDialog(
            song = targetSong,
            accentColor = accentColor,
            onDismiss = { chooseVersionSong = null },
            onVersionSelected = { newYtId ->
                if (newYtId != null && playingSong?.originalId == targetSong.id) {
                    viewModel.playOnlineSongWithAd(context, targetSong, listOf(targetSong))
                }
            },
        )
    }
    addToSpotifyPlaylistSong?.let { targetSong ->
        com.musicplayer.lytrix.ui.screens.spotify.SpotifyAddToPlaylistDialog(
            song = targetSong,
            onDismiss = { addToSpotifyPlaylistSong = null },
        )
    }
    if (showCreatePlaylistDialog) {
        val ytmPrefMgr = remember { YoutubePreferencesManager(context) }
        val ytmSyncEnabled by ytmPrefMgr.ytmSync.collectAsState(initial = true)
        val canCreateOnYtm = remember(ytmSyncEnabled) {
            com.musicplayer.lytrix.innertube.YouTube.hasLoginCookie() && ytmSyncEnabled
        }
        var syncNewPlaylistToYtm by remember(showCreatePlaylistDialog, canCreateOnYtm) {
            mutableStateOf(canCreateOnYtm)
        }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            containerColor = cardBgColor,
            title = { Text("New Playlist", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        placeholder = { Text("Title...", color = Color.Gray) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    if (canCreateOnYtm) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { syncNewPlaylistToYtm = !syncNewPlaylistToYtm }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("Sync with YouTube Music", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (syncNewPlaylistToYtm) "Saved to your YouTube account" else "App-only (supports YT + JioSaavn + Spotify)",
                                    color = Color.LightGray.copy(alpha = 0.75f),
                                    fontSize = 12.sp,
                                )
                            }
                            Switch(checked = syncNewPlaylistToYtm, onCheckedChange = { syncNewPlaylistToYtm = it })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = newPlaylistName.trim()
                    if (trimmed.isNotBlank()) {
                        if (canCreateOnYtm && syncNewPlaylistToYtm) {
                            newPlaylistName = ""
                            showCreatePlaylistDialog = false
                            scope.launch {
                                val res = com.musicplayer.lytrix.sync.YtmSyncMutations.createYouTubePlaylist(context, trimmed)
                                refreshTriggerLocal++
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) "YouTube playlist created" else "Could not create playlist on YouTube",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        } else {
                            val plPrefs = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
                            val existing = plPrefs.getStringSet("names", emptySet<String>())?.toMutableSet() ?: mutableSetOf()
                            existing.add(trimmed)
                            plPrefs.edit().putStringSet("names", existing).apply()
                            context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE).edit().putLong(trimmed, System.currentTimeMillis()).apply()
                            context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit().putString(trimmed, "Custom").apply()
                            Toast.makeText(context, "Playlist created", Toast.LENGTH_SHORT).show()
                            newPlaylistName = ""
                            refreshTriggerLocal++
                            showCreatePlaylistDialog = false
                        }
                    }
                }) { Text("Create", color = accentColor) }
            },
            dismissButton = { TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel", color = Color.White) } }
        )
    }
    if (showPlaylistDialogForSong != null) {
        val targetSongForPl = showPlaylistDialogForSong!!
        val isTargetJioSaavn = targetSongForPl.downloadUrl.isNotBlank() ||
            targetSongForPl.imageUrl.contains("saavn", ignoreCase = true)
        val ytmPrefMgrAdd = remember { YoutubePreferencesManager(context) }
        val ytmSyncAdd by ytmPrefMgrAdd.ytmSync.collectAsState(initial = true)
        val canSyncToYtPl = remember(ytmSyncAdd, isTargetJioSaavn) {
            !isTargetJioSaavn && com.musicplayer.lytrix.innertube.YouTube.hasLoginCookie() && ytmSyncAdd
        }
        val plPrefs = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
        val srcPrefsAdd = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        val idPrefsAdd = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
        val eligiblePlaylists = remember(plPrefs.getStringSet("names", emptySet()), refreshTriggerLocal, canSyncToYtPl) {
            (plPrefs.getStringSet("names", emptySet<String>()) ?: emptySet())
                .filterNot { it.equals("Liked Songs", ignoreCase = true) }
                .mapNotNull { plName ->
                    val src = srcPrefsAdd.getString(plName, "").orEmpty()
                    val remoteId = idPrefsAdd.getString(plName, "").orEmpty()
                    val isExplicitCustom = src.equals("Custom", ignoreCase = true) ||
                        (src.isBlank() && remoteId.isBlank())
                    val isEditableYt = (src.startsWith("Playlist • YouTube Sync", ignoreCase = true) ||
                        src.equals("YouTube", ignoreCase = true)) &&
                        remoteId.isNotBlank() &&
                        plPrefs.getBoolean("editable_$plName", false)
                    when {
                        isExplicitCustom -> plName to ""
                        canSyncToYtPl && isEditableYt -> plName to remoteId
                        else -> null
                    }
                }
                .sortedBy { it.first.lowercase() }
        }
        var syncInlineYt by remember(targetSongForPl.id, canSyncToYtPl) { mutableStateOf(canSyncToYtPl) }
        AlertDialog(
            onDismissRequest = { showPlaylistDialogForSong = null },
            containerColor = cardBgColor,
            title = { Text("Add to Playlist", color = Color.White) },
            text = {
                Column {
                    if (eligiblePlaylists.isNotEmpty()) {
                        Text("Existing Playlists:", color = Color.White, fontSize = 14.sp)
                        LazyColumn(modifier = Modifier.heightIn(max = 160.dp).padding(vertical = 8.dp)) {
                            items(eligiblePlaylists) { (plName, remoteYtId) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (remoteYtId.isNotBlank()) {
                                                showPlaylistDialogForSong = null
                                                scope.launch {
                                                    val res = com.musicplayer.lytrix.sync.YtmSyncMutations.addSongToYouTubePlaylist(
                                                        context = context,
                                                        playlistName = plName,
                                                        playlistId = remoteYtId,
                                                        song = targetSongForPl,
                                                    )
                                                    refreshTriggerLocal++
                                                    val msg = when (res) {
                                                        is com.musicplayer.lytrix.sync.YtmSyncMutations.AddToYtPlaylistResult.Added ->
                                                            if (res.syncedRemotely) "Added to $plName (YouTube)" else "Queued for $plName"
                                                        com.musicplayer.lytrix.sync.YtmSyncMutations.AddToYtPlaylistResult.MissingOnYouTube ->
                                                            "Track unavailable on YouTube Music — add to a Custom playlist"
                                                        is com.musicplayer.lytrix.sync.YtmSyncMutations.AddToYtPlaylistResult.Failed ->
                                                            "Could not add to $plName"
                                                    }
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                val songPrefs = context.getSharedPreferences("online_pl_$plName", Context.MODE_PRIVATE)
                                                val obj = JSONObject()
                                                obj.put("id", targetSongForPl.id)
                                                obj.put("title", targetSongForPl.name)
                                                obj.put("name", targetSongForPl.name)
                                                obj.put("artist", targetSongForPl.artist)
                                                obj.put("imageUrl", targetSongForPl.imageUrl)
                                                obj.put("downloadUrl", targetSongForPl.downloadUrl)
                                                obj.put("order_index", songPrefs.all.size)
                                                songPrefs.edit().putString(targetSongForPl.id, obj.toString()).apply()
                                                plPrefs.edit().putInt("count_$plName", songPrefs.all.size).apply()
                                                refreshTriggerLocal++
                                                Toast.makeText(context, "Added to $plName", Toast.LENGTH_SHORT).show()
                                                showPlaylistDialogForSong = null
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(text = plName, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (remoteYtId.isNotBlank()) {
                                        Text(text = "YouTube", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        placeholder = { Text("Or create new playlist...", color = Color.Gray) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    if (canSyncToYtPl) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { syncInlineYt = !syncInlineYt }
                                .padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Sync new playlist to YouTube Music", color = Color.LightGray, fontSize = 12.5.sp)
                            Switch(checked = syncInlineYt, onCheckedChange = { syncInlineYt = it })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = newPlaylistName.trim()
                    if (trimmed.isNotBlank()) {
                        if (canSyncToYtPl && syncInlineYt) {
                            newPlaylistName = ""
                            showPlaylistDialogForSong = null
                            scope.launch {
                                val createRes = com.musicplayer.lytrix.sync.YtmSyncMutations.createYouTubePlaylist(context, trimmed)
                                val remoteId = createRes.getOrNull()
                                if (!remoteId.isNullOrBlank()) {
                                    val addRes = com.musicplayer.lytrix.sync.YtmSyncMutations.addSongToYouTubePlaylist(
                                        context = context,
                                        playlistName = trimmed,
                                        playlistId = remoteId,
                                        song = targetSongForPl,
                                    )
                                    refreshTriggerLocal++
                                    val msg = when (addRes) {
                                        is com.musicplayer.lytrix.sync.YtmSyncMutations.AddToYtPlaylistResult.Added -> "Created & Added on YouTube"
                                        com.musicplayer.lytrix.sync.YtmSyncMutations.AddToYtPlaylistResult.MissingOnYouTube -> "Created on YouTube, but track unavailable on YTM"
                                        is com.musicplayer.lytrix.sync.YtmSyncMutations.AddToYtPlaylistResult.Failed -> "Created on YouTube, add queued"
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Could not create playlist on YouTube", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            val existing = plPrefs.getStringSet("names", emptySet<String>())?.toMutableSet() ?: mutableSetOf()
                            existing.add(trimmed)
                            context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE).edit().putLong(trimmed, System.currentTimeMillis()).apply()
                            context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit().putString(trimmed, "Custom").apply()
                            plPrefs.edit().putStringSet("names", existing).putInt("count_$trimmed", 1).apply()
                            val songPrefs = context.getSharedPreferences("online_pl_$trimmed", Context.MODE_PRIVATE)
                            val obj = JSONObject()
                            obj.put("id", targetSongForPl.id)
                            obj.put("title", targetSongForPl.name)
                            obj.put("name", targetSongForPl.name)
                            obj.put("artist", targetSongForPl.artist)
                            obj.put("imageUrl", targetSongForPl.imageUrl)
                            obj.put("downloadUrl", targetSongForPl.downloadUrl)
                            obj.put("order_index", 0)
                            songPrefs.edit().putString(targetSongForPl.id, obj.toString()).apply()
                            refreshTriggerLocal++
                            Toast.makeText(context, "Created & Added", Toast.LENGTH_SHORT).show()
                            newPlaylistName = ""
                            showPlaylistDialogForSong = null
                        }
                    }
                }) { Text("Create & Add", color = accentColor) }
            },
            dismissButton = { TextButton(onClick = { showPlaylistDialogForSong = null }) { Text("Cancel", color = Color.White) } }
        )
    }

    if (showCreateShowsPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreateShowsPlaylistDialog = false },
            containerColor = cardBgColor,
            title = { Text("New Shows Playlist", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newShowsPlaylistName,
                    onValueChange = { newShowsPlaylistName = it },
                    placeholder = { Text("Playlist name...", color = Color.Gray) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newShowsPlaylistName.isNotBlank()) {
                        val plPrefs = context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE)
                        val existing = plPrefs.getStringSet("names", emptySet<String>())?.toMutableSet() ?: mutableSetOf()
                        val trimmedName = newShowsPlaylistName.trim()
                        existing.add(trimmedName)
                        plPrefs.edit().putStringSet("names", existing).apply()
                        context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE).edit().putLong(trimmedName, System.currentTimeMillis()).apply()
                        context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit().putString(trimmedName, "Shows").apply()
                        Toast.makeText(context, "Shows Playlist created", Toast.LENGTH_SHORT).show()
                        newShowsPlaylistName = ""
                        refreshTriggerLocal++
                        showCreateShowsPlaylistDialog = false
                    }
                }) { Text("Create", color = accentColor) }
            },
            dismissButton = { TextButton(onClick = { showCreateShowsPlaylistDialog = false }) { Text("Cancel", color = Color.White) } }
        )
    }

    if (showAddToShowsPlaylistDialog != null) {
        val targetItem = showAddToShowsPlaylistDialog!!
        AlertDialog(
            onDismissRequest = { showAddToShowsPlaylistDialog = null },
            containerColor = cardBgColor,
            title = { Text("Add to Shows Playlist", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    val plPrefs = context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE)
                    val playlists = plPrefs.getStringSet("names", emptySet<String>())?.toList() ?: emptyList()
                    if (playlists.isNotEmpty()) {
                        Text("Existing Playlists:", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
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
                                            put("downloadUrl", targetItem.downloadUrl)
                                            put("albumName", targetItem.albumName ?: "Shows")
                                            put("timestamp", System.currentTimeMillis())
                                        }
                                        showPlPrefs.edit().putString(targetItem.id, obj.toString()).apply()
                                        Toast.makeText(context, "Added to $plName", Toast.LENGTH_SHORT).show()
                                        refreshTriggerLocal++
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
                        val plPrefs = context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE)
                        val existing = plPrefs.getStringSet("names", emptySet<String>())?.toMutableSet() ?: mutableSetOf()
                        val trimmedName = newShowsPlaylistName.trim()
                        existing.add(trimmedName)
                        plPrefs.edit().putStringSet("names", existing).apply()
                        context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE).edit().putLong(trimmedName, System.currentTimeMillis()).apply()
                        context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit().putString(trimmedName, "Shows").apply()

                        val showPlPrefs = context.getSharedPreferences("online_show_pl_$trimmedName", Context.MODE_PRIVATE)
                        val obj = JSONObject().apply {
                            put("id", targetItem.id)
                            put("title", targetItem.name)
                            put("name", targetItem.name)
                            put("artist", targetItem.artist)
                            put("imageUrl", targetItem.imageUrl)
                            put("downloadUrl", targetItem.downloadUrl)
                            put("albumName", targetItem.albumName ?: "Shows")
                            put("timestamp", System.currentTimeMillis())
                        }
                        showPlPrefs.edit().putString(targetItem.id, obj.toString()).apply()
                        Toast.makeText(context, "Created & Added", Toast.LENGTH_SHORT).show()
                        newShowsPlaylistName = ""
                        refreshTriggerLocal++
                        showAddToShowsPlaylistDialog = null
                    }
                }) { Text("Create & Add", color = accentColor) }
            },
            dismissButton = { TextButton(onClick = { showAddToShowsPlaylistDialog = null }) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        )
    }

    // ==========================================

    // 🔥 1. Bottom Sheet for Songs (GRID Menu)

    // ==========================================
    if (showBottomSheet && (selectedBottomSong != null || selectedBottomPodcast != null)) {
        val isExplicitAudiobook = (selectedBottomSong != null && (selectedBottomSong!!.albumName == "Audiobook" || selectedBottomSong!!.id.startsWith("ab:"))) || (selectedBottomPodcast != null && (selectedBottomPodcast?.audio?.contains("librivox", ignoreCase = true) == true || selectedBottomPodcast?.title_original?.contains("audiobook", ignoreCase = true) == true)) || viewModel.currentMediaCategory.value == "AUDIOBOOK"
        val isExplicitPodcast = (selectedBottomSong != null && (selectedBottomSong!!.albumName == "Podcast" || selectedBottomSong!!.id.startsWith("pod:"))) || selectedBottomPodcast != null || (!isExplicitAudiobook && viewModel.currentMediaCategory.value == "PODCAST")
        val isShowItem = isExplicitAudiobook || isExplicitPodcast
        val isSong = selectedBottomSong != null && !isShowItem
        val isMetroGuest = viewModel.metroManager.roomRole.collectAsState().value == com.musicplayer.lytrix.listentogether.metro.MetroRoomRole.GUEST
        val myFbStatus = viewModel.myRoomStatus.collectAsState().value
        val isRoomGuest = isMetroGuest || (myFbStatus == "approved" || myFbStatus == "co_host")
        val title =
            if (isSong) selectedBottomSong!!.name else (selectedBottomPodcast?.title_original ?: selectedBottomSong?.name ?: "Unknown")
        val artist =
            if (isSong) selectedBottomSong!!.artist else (selectedBottomPodcast?.podcast?.publisher_original ?: selectedBottomSong?.artist ?: "Unknown")
        val image =
            if (isSong) selectedBottomSong!!.imageUrl else (selectedBottomPodcast?.image ?: selectedBottomSong?.imageUrl ?: "")
        val id = if (isSong) selectedBottomSong!!.id else (selectedBottomPodcast?.id ?: selectedBottomSong?.id ?: "")
        val isAudiobookItem = isExplicitAudiobook
        val prefKey = if (isSong) "online_liked_songs" else if (isAudiobookItem) "online_liked_audiobooks" else "online_liked_podcasts"
        val prefs = context.getSharedPreferences(prefKey, Context.MODE_PRIVATE)
        var isLiked by remember(id, prefKey) {
            mutableStateOf(
                prefs.getStringSet("liked_ids", mutableSetOf())?.contains(id) == true
            )
        }

        // 🔥 URL Check for YT vs JioSaavn (Fixed!)
        val isJioSaavn = isSong && (
            selectedBottomSong!!.downloadUrl.isNotBlank() ||
                selectedBottomSong!!.imageUrl.contains("saavn", ignoreCase = true)
            )
        val isSpotifyTrack = isSong && (
            selectedBottomSong!!.id.startsWith("spotify_") ||
                selectedBottomSong!!.imageUrl.contains("scdn.co", ignoreCase = true)
            )
        val isYtItem = isSong && !isJioSaavn

        // 🔥 Dynamic Download/Remove Logic
        var isDownloadedLocally by remember(id) { mutableStateOf(false) }
        LaunchedEffect(id) {
            if (isSong) {
                isDownloadedLocally = com.musicplayer.lytrix.playback.DownloadFileHelper.isSongDownloaded(
                    context,
                    id,
                    selectedBottomSong!!.name
                )
            }
        }
        com.musicplayer.lytrix.ui.component.LytrixFluidBottomSheet(
            onDismissRequest = {
                showBottomSheet = false; selectedBottomSong = null; selectedBottomPodcast = null
            },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 32.dp)
            ) {

                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                            .background(Color.DarkGray)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = artist,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = {
                        if (isSong) {
                            viewModel.toggleOnlineFavorite(context, selectedBottomSong!!)
                        } else {
                            val ep = selectedBottomPodcast ?: selectedBottomSong?.let { s ->
                                com.musicplayer.lytrix.PodcastEpisode(
                                    id = s.id,
                                    title_original = s.name,
                                    audio = s.downloadUrl ?: "",
                                    image = s.imageUrl,
                                    audio_length_sec = 0,
                                    podcast = com.musicplayer.lytrix.PodcastInfo(publisher_original = s.artist)
                                )
                            }
                            if (ep != null) {
                                if (isAudiobookItem) {
                                    toggleAudiobookFavorite(context, ep)
                                } else {
                                    togglePodcastFavorite(context, ep)
                                }
                            }
                        }
                        isLiked = !isLiked
                        refreshTriggerLocal++
                    }) {
                        Icon(
                            if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) Color.Red else Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isSong) {
                        val menuPrimaryArtist = selectedBottomSong?.artist
                            ?.let { com.musicplayer.lytrix.utils.ArtistSeparatorManager.splitArtists(context, it).firstOrNull() }
                            ?.trim()
                            ?.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
                        val menuBlockedCfg = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.read(context)
                        val menuArtistId = selectedBottomSong?.artistId?.takeIf { it.isNotBlank() }
                        val menuArtistBlocked = menuPrimaryArtist != null &&
                            com.musicplayer.lytrix.data.preferences.ContentFilterHelper.isArtistBlocked(
                                artistText = menuPrimaryArtist,
                                blockedArtists = menuBlockedCfg.blockedArtists,
                                artistId = menuArtistId,
                                blockedEntries = menuBlockedCfg.blockedArtistEntries,
                            )
                        YtSongMenuBody(
                            isDownloadedLocally = isDownloadedLocally,
                            isPinnedToSpeedDial = pinnedIds.contains(selectedBottomSong?.id ?: ""),
                            showPinToSpeedDial = !isJioSaavn && !isSpotifyTrack,
                            showNotInterested = !isSpotifyTrack,
                            isArtistBlocked = menuArtistBlocked,
                            onBlockArtist = menuPrimaryArtist?.let { targetArtist ->
                                {
                                    if (menuArtistBlocked) {
                                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.removeBlockedArtist(context, targetArtist, id = menuArtistId)
                                        Toast.makeText(context, "Unblocked \"$targetArtist\"", Toast.LENGTH_SHORT).show()
                                    } else {
                                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.addBlockedArtist(context, targetArtist, id = menuArtistId)
                                        Toast.makeText(context, "Blocked \"$targetArtist\"", Toast.LENGTH_SHORT).show()
                                    }
                                    showBottomSheet = false
                                }
                            },
                            onPlaylist = {
                                showPlaylistDialogForSong = selectedBottomSong
                                showBottomSheet = false
                            },
                            onShare = {
                                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    val shareMsg = when {
                                        isSpotifyTrack -> "https://open.spotify.com/track/${id.removePrefix("spotify_")}"
                                        isJioSaavn -> "Listen to ${selectedBottomSong?.name} by ${selectedBottomSong?.artist} on Lytrix Player!"
                                        else -> "https://music.youtube.com/watch?v=$id"
                                    }
                                    putExtra(android.content.Intent.EXTRA_TEXT, shareMsg)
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
                                    com.musicplayer.lytrix.playback.DownloadFileHelper.deleteSongFiles(context, id, selectedBottomSong!!.name)
                                    context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE).edit().remove("song_$id").apply()
                                    isDownloadedLocally = false
                                    refreshTriggerLocal++
                                    Toast.makeText(context, "Removed from device", Toast.LENGTH_SHORT).show()
                                } else {
                                    downloadSongSecurely(context, selectedBottomSong!!)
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
                            onStartRadio = {
                                selectedBottomSong?.let { viewModel.startSongRadio(context, it) }
                                showBottomSheet = false
                            },
                            onGoToArtist = {
                                val targetSong = selectedBottomSong!!
                                showBottomSheet = false
                                val directYtId = targetSong.artistId?.takeIf { it.startsWith("UC") || it.startsWith("HC") }
                                val directSpId = targetSong.artistId?.takeIf { it.startsWith("spotify_artist_") }
                                val cachedSpArtists = if (isSpotifyTrack) {
                                    com.musicplayer.lytrix.spotify.SpotifyRepository.getCachedTrackArtists(targetSong.id)
                                } else emptyList()
                                val cleanArtist = viewModel.cleanArtistDisplayName(targetSong.artist)
                                val parsedArtists = cleanArtist.split(",", " & ").map { it.trim() }.filter { it.isNotBlank() }

                                when {
                                    // 1. Spotify track with cached/known Spotify artist ID(s) -> open Meld Spotify Artist Page directly
                                    isSpotifyTrack && isSpotifyLoggedIn && cachedSpArtists.size > 1 -> {
                                        artistsListForDialog = cachedSpArtists.map { (spId, spName) -> spName to "spotify_artist_$spId" }
                                    }
                                    isSpotifyTrack && isSpotifyLoggedIn && (cachedSpArtists.size == 1 || directSpId != null) -> {
                                        val spId = cachedSpArtists.firstOrNull()?.first
                                            ?: directSpId!!.removePrefix("spotify_artist_")
                                        val spName = cachedSpArtists.firstOrNull()?.second
                                            ?: parsedArtists.firstOrNull()
                                            ?: targetSong.artist
                                        openSpotifyCatalogCard(
                                            com.musicplayer.lytrix.spotify.SpotifyCatalogCard(
                                                id = spId,
                                                title = spName,
                                                subtitle = "Artist",
                                                imageUrl = "",
                                                type = com.musicplayer.lytrix.spotify.SpotifyCardType.ARTIST,
                                            ),
                                        )
                                    }
                                    // 2. YouTube track with exact UC/HC ID
                                    directYtId != null && parsedArtists.size <= 1 -> {
                                        onNavigateToArtist(directYtId)
                                    }
                                    // 3. Multiple artists -> preserve primary exact ID for first entry
                                    parsedArtists.size > 1 -> {
                                        artistsListForDialog = parsedArtists.mapIndexed { idx, name ->
                                            val idForEntry = if (idx == 0) directYtId else null
                                            name to idForEntry
                                        }
                                    }
                                    // 4. YouTube track missing artistId -> resolve exact channelId from InnerTube instead of blind name search
                                    !isJioSaavn && !isSpotifyTrack && targetSong.id.length == 11 -> {
                                        viewModel.resolveAndOpenArtistForVideo(
                                            videoId = targetSong.id,
                                            context = context,
                                            onNavigateToArtist = onNavigateToArtist,
                                            fallbackArtistName = parsedArtists.firstOrNull(),
                                        )
                                    }
                                    // 5. JioSaavn or fallback name
                                    parsedArtists.isNotEmpty() -> {
                                        onNavigateToArtist(parsedArtists.first())
                                    }
                                    directYtId != null -> {
                                        onNavigateToArtist(directYtId)
                                    }
                                    else -> {
                                        viewModel.resolveAndOpenArtistForVideo(targetSong.id, context, onNavigateToArtist)
                                    }
                                }
                            },
                            onViewAlbum = if (!isJioSaavn) {
                                {
                                    val target = selectedBottomSong
                                    showBottomSheet = false
                                    if (target != null) {
                                        viewModel.openAlbumForOnlineSong(context, target)
                                    }
                                }
                            } else null,
                            onChooseVersion = if (isSpotifyTrack) {
                                {
                                    val target = selectedBottomSong
                                    showBottomSheet = false
                                    chooseVersionSong = target
                                }
                            } else null,
                            onAddToSpotifyPlaylist = if (isSpotifyTrack && isSpotifyLoggedIn) {
                                {
                                    val target = selectedBottomSong
                                    showBottomSheet = false
                                    addToSpotifyPlaylistSong = target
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
                            onReorderSpeedDial = if (pinnedIds.size > 1) {
                                {
                                    showBottomSheet = false
                                    showSpeedDialReorderDialog = true
                                }
                            } else null,
                            onNotInterested = {
                                val songToRemove = selectedBottomSong
                                showBottomSheet = false
                                songToRemove?.let { song ->
                                    viewModel.markSongNotInterested(song.id, song.name, song.artist, song.imageUrl)
                                    viewModel.triggerUndoSnackbar(song.id)
                                }
                            },
                            isMetroGuest = isRoomGuest,
                            onSuggestToHost = {
                                selectedBottomSong?.let { songItem ->
                                    val isSaavn = songItem.downloadUrl.isNotBlank() || songItem.imageUrl.contains("saavn", ignoreCase = true)
                                    val trackId = if (isSaavn) "saavn:${songItem.id}" else songItem.id
                                    val trackAlbum = if (isSaavn && songItem.downloadUrl.isNotBlank()) "saavn_url:${songItem.downloadUrl}" else "JioSaavn"
                                    viewModel.suggestTrackToActiveRoom(
                                        id = trackId,
                                        title = songItem.name,
                                        artist = songItem.artist,
                                        album = trackAlbum,
                                        thumbnail = songItem.imageUrl,
                                        streamUrl = songItem.downloadUrl ?: "",
                                        context = context
                                    )
                                }
                                showBottomSheet = false
                            }
                        )
                    } else {
                        // Dedicated Podcast & Audiobook Menu (MetroList vertical rows)
                        val ep = selectedBottomPodcast ?: selectedBottomSong?.let { s ->
                            com.musicplayer.lytrix.PodcastEpisode(
                                id = s.id,
                                title_original = s.name,
                                audio = s.downloadUrl ?: "",
                                image = s.imageUrl,
                                audio_length_sec = 0,
                                podcast = com.musicplayer.lytrix.PodcastInfo(publisher_original = s.artist)
                            )
                        }
                        val isAbItem = isAudiobookItem
                        val laterPrefix = if (isAbItem) "online_ab_" else "online_podcast_"
                        val laterName = if (isAbItem) "Books for later" else "Episodes for later"
                        val laterPlaylistPrefs = context.getSharedPreferences("$laterPrefix$laterName", Context.MODE_PRIVATE)
                        val metaPrefKey = if (isAbItem) "online_audiobooks_meta" else "online_podcasts_meta"
                        val laterIdsKey = if (isAbItem) "books_for_later_ids" else "episodes_for_later_ids"
                        val laterPrefs = context.getSharedPreferences(metaPrefKey, Context.MODE_PRIVATE)
                        val laterSet = laterPrefs.getStringSet(laterIdsKey, emptySet())?.toMutableSet() ?: mutableSetOf()
                        val isSavedForLater = ep != null && (laterPlaylistPrefs.contains(ep.id) || laterSet.contains(ep.id))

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
                                        if (ep != null) {
                                            val fakeSong = JioSaavnSong(
                                                id = ep.id,
                                                name = ep.title_original ?: "Episode",
                                                artist = ep.podcast?.publisher_original ?: "",
                                                imageUrl = ep.image ?: "",
                                                downloadUrl = ep.audio ?: "",
                                                albumName = if (isAbItem) "Audiobook" else "Podcast"
                                            )
                                            viewModel.playNextOnline(context, fakeSong)
                                        }
                                        showBottomSheet = false
                                    }
                                )
                                LytrixBottomSheetListItem(
                                    icon = if (isSavedForLater) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    text = if (isSavedForLater) (if (isAbItem) "Saved in Books for later" else "Saved in Episodes for later") else (if (isAbItem) "Save to Books for later" else "Save to Episodes for later"),
                                    onClick = {
                                        if (ep != null) {
                                            if (isSavedForLater) {
                                                laterSet.remove(ep.id)
                                                laterPlaylistPrefs.edit().remove(ep.id).apply()
                                                Toast.makeText(context, if (isAbItem) "Removed from Books for Later" else "Removed from Episodes for Later", Toast.LENGTH_SHORT).show()
                                            } else {
                                                laterSet.add(ep.id)
                                                val json = JSONObject().apply {
                                                    put("id", ep.id)
                                                    put("name", ep.title_original ?: "Episode")
                                                    put("title", ep.title_original ?: "Episode")
                                                    put("artist", ep.podcast?.publisher_original ?: "")
                                                    put("publisher", ep.podcast?.publisher_original ?: "")
                                                    put("imageUrl", ep.image ?: "")
                                                    put("downloadUrl", ep.audio ?: "")
                                                    put("albumName", if (isAbItem) "Audiobook" else "Podcast")
                                                    ep.channelId?.let { put("channelId", it) }
                                                }
                                                laterPlaylistPrefs.edit().putString(ep.id, json.toString()).apply()
                                                Toast.makeText(context, if (isAbItem) "Saved to Books for Later" else "Saved to Episodes for Later", Toast.LENGTH_SHORT).show()
                                            }
                                            laterPrefs.edit().putStringSet(laterIdsKey, laterSet).apply()
                                            refreshTriggerLocal++
                                        }
                                        showBottomSheet = false
                                    }
                                )
                                LytrixBottomSheetListItem(
                                    icon = Icons.Default.PlaylistAdd,
                                    text = "Add to playlist",
                                    onClick = {
                                        showBottomSheet = false
                                        val songForPl = selectedBottomSong ?: if (ep != null) JioSaavnSong(
                                            id = ep.id,
                                            name = ep.title_original ?: "Episode",
                                            artist = ep.podcast?.publisher_original ?: "",
                                            imageUrl = ep.image ?: "",
                                            downloadUrl = ep.audio ?: "",
                                            albumName = if (isAbItem) "Audiobook" else "Podcast"
                                        ) else null
                                        showAddToShowsPlaylistDialog = songForPl
                                    }
                                )
                                LytrixBottomSheetListItem(
                                    icon = Icons.Default.Info,
                                    text = "Details & Show Notes",
                                    onClick = {
                                        if (ep != null) {
                                            val fakeSong = JioSaavnSong(
                                                id = ep.id,
                                                name = ep.title_original ?: "Episode",
                                                artist = ep.podcast?.publisher_original ?: "",
                                                imageUrl = ep.image ?: "",
                                                downloadUrl = ep.audio ?: "",
                                                albumName = if (isAbItem) "Audiobook" else "Podcast"
                                            )
                                            detailsSong = fakeSong
                                        }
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
                                    text = if (isAbItem) "Go to Author" else "Go to Channel / Show",
                                    onClick = {
                                        showBottomSheet = false
                                        val target = ep?.podcast?.channelId ?: ep?.podcast?.publisher_original
                                        if (!target.isNullOrBlank()) {
                                            val cleanT = viewModel.cleanArtistDisplayName(target)
                                            val routedTarget = if (!cleanT.startsWith("UC") && !cleanT.startsWith("AUDIOBOOK_") && !cleanT.startsWith("PODCAST_")) {
                                                if (isAbItem) "AUDIOBOOK_$cleanT" else "PODCAST_$cleanT"
                                            } else {
                                                cleanT
                                            }
                                            onNavigateToArtist(routedTarget)
                                        }
                                    }
                                )
                                LytrixBottomSheetListItem(
                                    icon = Icons.Default.Download,
                                    text = if (isAbItem) "Download Audiobook" else "Download Episode",
                                    onClick = {
                                        if (ep != null) {
                                            if (isAbItem) downloadAudiobookSecurely(context, ep) else downloadPodcastSecurely(context, ep)
                                        }
                                        showBottomSheet = false
                                    }
                                )
                                LytrixBottomSheetListItem(
                                    icon = Icons.Default.Share,
                                    text = "Share",
                                    onClick = {
                                        val shareUrl = if (ep?.audio.isNullOrBlank() || ep?.audio?.startsWith("http") != true) "https://music.youtube.com/watch?v=${ep?.id}" else ep?.audio
                                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_TEXT, "${ep?.title_original ?: "Episode"} - $shareUrl")
                                        }
                                        context.startActivity(android.content.Intent.createChooser(intent, "Share"))
                                        showBottomSheet = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

// ==========================================

    // 🔥 2. YT Playlist Custom Sheet (Advanced Background Save)

    // ==========================================
    if (showYtPlaylistBottomSheet && selectedYtPlaylist != null) {
        val playlist = selectedYtPlaylist!!
        com.musicplayer.lytrix.ui.component.LytrixFluidBottomSheet(
            onDismissRequest = { showYtPlaylistBottomSheet = false; selectedYtPlaylist = null },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {

                // Header (Thumbnail, Title, Close)
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = playlist.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = playlist.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(text = playlist.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, maxLines = 1)
                    }
                    IconButton(onClick = { showYtPlaylistBottomSheet = false; selectedYtPlaylist = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                // 🔥 ডাটাবেস ঠিক করা হলো (Album নাকি Playlist)
                val dbType = ytPlaylistType // "Album" or "Playlist"
                val dbName = if (dbType == "Album") "online_albums_meta" else if (dbType == "Podcast") "online_podcasts_meta" else "online_playlists_meta"
                val prefix = if (dbType == "Album") "online_album_" else if (dbType == "Podcast") "online_podcast_" else "online_pl_"
                val plPrefs = context.getSharedPreferences(dbName, Context.MODE_PRIVATE)
                var isSaved by remember(playlist.title) { mutableStateOf(plPrefs.getStringSet("names", emptySet())?.contains(playlist.title) == true) }

                // Top 3 action row (Play next, Save, Share)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    val sheetOnSurface = MaterialTheme.colorScheme.onSurface
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                        showYtPlaylistBottomSheet = false
                        viewModel.playNextYtPlaylist(context, playlist.id, dbType, playlist.title)
                    }.padding(8.dp)) {
                        Icon(Icons.Default.PlaylistPlay, contentDescription = "Play next", tint = sheetOnSurface, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Play next", color = sheetOnSurface, fontSize = 12.sp)
                    }

// 🔥 সলিউশন ৩: 100% ArchiveToon Style Save (Fast & Clean)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                        val targetPrefs = context.getSharedPreferences(dbName, Context.MODE_PRIVATE)
                        val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
                        val timePrefs = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
                        val idPrefs = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
                        val set = targetPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
                        if (isSaved) {
                            val safeName = playlist.title.replace('/', '_')
                            // রিমুভ লজিক
                            set.remove(playlist.title)
                            set.remove(safeName)
                            targetPrefs.edit().putStringSet("names", set).remove("count_${playlist.title}").remove("count_$safeName").remove("editable_${playlist.title}").remove("editable_$safeName").commit()
                            context.getSharedPreferences("$prefix${playlist.title}", Context.MODE_PRIVATE).edit().clear().commit()
                            context.getSharedPreferences("$prefix$safeName", Context.MODE_PRIVATE).edit().clear().commit()
                            coverPrefs.edit().remove(playlist.title).remove(safeName).commit()
                            timePrefs.edit().remove(playlist.title).remove(safeName).commit()
                            idPrefs.edit().remove(playlist.title).remove(safeName).commit()
                            context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit().remove(playlist.title).remove(safeName).commit()
                            Toast.makeText(context, "Removed from $dbType", Toast.LENGTH_SHORT).show()
                            isSaved = false
                            refreshTriggerLocal++
                            val isPodType = dbType.equals("Podcast", ignoreCase = true)
                            val canSyncPodcast = !isPodType || com.musicplayer.lytrix.sync.YtmSyncMutations.isSyncableYouTubePodcastId(playlist.id)
                            if (canSyncPodcast && playlist.id.isNotBlank()) {
                                scope.launch(Dispatchers.IO) {
                                    com.musicplayer.lytrix.sync.YtmSyncMutations.syncCollectionSave(
                                        context = context,
                                        collectionId = playlist.id,
                                        isAlbum = dbType.equals("Album", ignoreCase = true),
                                        isPodcast = isPodType,
                                        saved = false,
                                        collectionTitle = safeName,
                                    )
                                }
                            }
                        } else {

                            // 🔥 ম্যাজিক: Optimistic UI (সাথে সাথে সেভ দেখাবে)
                            isSaved = true
                            refreshTriggerLocal++
                            showYtPlaylistBottomSheet = false // শিট ক্লোজ হয়ে যাবে
                            Toast.makeText(context, "Saving $dbType in background...", Toast.LENGTH_SHORT).show()

                            // 🔥 ব্যাকগ্রাউন্ডে ইনারটিউব দিয়ে পারফেক্টলি সব ডেটা সেভ করবে (NewPipe বাদ!)
                            viewModel.saveYtPlaylistSilently(
                                id = playlist.id,
                                type = dbType,
                                title = playlist.title,
                                thumbnailUrl = playlist.thumbnailUrl,
                                context = context
                            )
                        }
                    }.padding(8.dp)) {
                        Icon(if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "Save", tint = sheetOnSurface, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(if (isSaved) "Saved" else "Save to library", color = sheetOnSurface, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            val searchLink = "https://music.youtube.com/search?q=${java.net.URLEncoder.encode(playlist.title, "UTF-8")}"
                            putExtra(android.content.Intent.EXTRA_TEXT, searchLink)
                        }
                        context.startActivity(android.content.Intent.createChooser(intent, "Share"))
                        showYtPlaylistBottomSheet = false
                    }.padding(8.dp)) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = sheetOnSurface, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Share", color = sheetOnSurface, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), thickness = 1.dp)

                // List Items (Shuffle, Download)
                Row(modifier = Modifier.fillMaxWidth().clickable {
                    showYtPlaylistBottomSheet = false
                    viewModel.playYtPlaylistShuffle(context, playlist.id, dbType, playlist.title)
                }.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shuffle, contentDescription = "Shuffle", tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Shuffle play", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
                }
                Row(modifier = Modifier.fillMaxWidth().clickable {
                    showYtPlaylistBottomSheet = false
                    requestDownloadWithAd(context, playlist.title, isPlaylist = true) {
                        viewModel.downloadYtPlaylistSilently(
                            id = playlist.id,
                            type = dbType,
                            title = playlist.title,
                            context = context
                        )
                    }
                }.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Download, contentDescription = "Download", tint = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Download", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
                }
                val isPlaylistPinned = pinnedIds.contains(playlist.id)
                Row(modifier = Modifier.fillMaxWidth().clickable { 
                    viewModel.toggleSpeedDial(playlist)
                    val msg = if (isPlaylistPinned) "Unpinned from Speed Dial" else "Pinned to Speed Dial"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    showYtPlaylistBottomSheet = false
                }.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (isPlaylistPinned) Icons.Default.Close else Icons.Default.PushPin, 
                        contentDescription = null, tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        if (isPlaylistPinned) "Unpin from Speed Dial" else "Pin to Speed Dial", 
                        color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp
                    )
                }
                if (isPlaylistPinned && pinnedIds.size > 1) {
                    Row(modifier = Modifier.fillMaxWidth().clickable {
                        showYtPlaylistBottomSheet = false
                        showSpeedDialReorderDialog = true
                    }.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.SwapVert,
                            contentDescription = null, tint = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            "Reorder pinned Speed dial",
                            color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
    if (showSpeedDialReorderDialog) {
        SpeedDialReorderDialog(
            viewModel = viewModel,
            onDismiss = { showSpeedDialReorderDialog = false },
        )
    }
    val overlayBackAction = DiscoverBackNavigator.resolveOverlayAction(discoverBackState)
    BackHandler(enabled = overlayBackAction != null) {
        when (overlayBackAction) {
            DiscoverBackAction.CLOSE_METRO_SECTION -> activeMetroSection = null
            DiscoverBackAction.CLOSE_MEDIA_HUB_COLLECTION -> {
                activeMediaHubCollectionCard = null
                activeMediaHubCollectionDetails = null
            }
            DiscoverBackAction.CLOSE_EXPLORE_MOOD -> activeExploreMoodTitle = null
            DiscoverBackAction.CLOSE_SAAVN_SECTION -> activeSaavnSection = null
            DiscoverBackAction.CLOSE_MEDIA_HUB_SECTION -> activeMediaHubSection = null
            DiscoverBackAction.CLOSE_SAAVN_COLLECTION -> activeSaavnCollection = null
            DiscoverBackAction.CLOSE_DOWNLOADS -> showDownloadsScreen = false
            DiscoverBackAction.CLOSE_HISTORY -> showHistoryScreen = false
            else -> Unit
        }
    }
}
}
