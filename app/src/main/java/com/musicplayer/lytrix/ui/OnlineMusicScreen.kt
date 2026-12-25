package com.musicplayer.lytrix.ui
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
private val bottomListPadding: androidx.compose.ui.unit.Dp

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
    var selectedBottomSong by remember { mutableStateOf<JioSaavnSong?>(null) }
    var selectedBottomPodcast by remember { mutableStateOf<com.musicplayer.lytrix.PodcastEpisode?>(null) }
    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var detailsSong by remember { mutableStateOf<JioSaavnSong?>(null) }
    detailsSong?.let { YtSongDetailsSheet(song = it, onDismiss = { detailsSong = null }) }

    // 🔥 ম্যাজিক: একাধিক আর্টিস্টের ডায়ালগ দেখানোর স্টেট
    var artistsListForDialog by remember { mutableStateOf<List<String>?>(null) }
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
    var spotifyCopyToLocalTracks by remember { mutableStateOf<List<JioSaavnSong>?>(null) }
    val pendingSpotifyCard by viewModel.pendingSpotifyCollectionCard.collectAsState()
    val spotifyPrefManager = remember { com.musicplayer.lytrix.spotify.SpotifyPreferencesManager.getInstance(context) }
    val isSpotifyLoggedIn by spotifyPrefManager.isLoggedIn.collectAsState(initial = false)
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
                onNavigateToArtist(card.title)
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
            ?: com.musicplayer.lytrix.saavn.JioSaavnLiveRepository.getCachedHomeData(context, "all")
        if (cached != null) {
            saavnHomeData = cached
            if (cached.trendingSongs.isNotEmpty()) {
                trendingList = cached.trendingSongs
                cachedTrendingList = cached.trendingSongs
            }
            if (cached.newReleaseSongs.isNotEmpty()) {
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
        if (cached == null) isSaavnLoading = true
        scope.launch(Dispatchers.IO) {
            try {
                val fresh = com.musicplayer.lytrix.saavn.JioSaavnLiveRepository.fetchHomeData(
                    context = context,
                    languageKey = langKey,
                    forceRefresh = forceRefresh,
                )
                withContext(Dispatchers.Main) {
                    if (fresh != null) {
                        if (saavnLanguageKey == langKey || saavnHomeData == null) {
                            saavnHomeData = fresh
                        }
                        if (fresh.trendingSongs.isNotEmpty()) {
                            trendingList = fresh.trendingSongs
                            cachedTrendingList = fresh.trendingSongs
                        }
                        if (fresh.newReleaseSongs.isNotEmpty()) {
                            newReleasesList = fresh.newReleaseSongs
                            cachedNewReleasesList = fresh.newReleaseSongs
                        }
                        viewModel.setExploreState(PlayerViewModel.OnlineUiState.Success)
                    } else if (saavnHomeData == null) {
                        viewModel.setExploreState(PlayerViewModel.OnlineUiState.Error("Server is busy or temporarily closed.", false))
                    }
                    isSaavnLoading = false
                    isSaavnRefreshing = false
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    isSaavnLoading = false
                    isSaavnRefreshing = false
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
                albumName = if (isAudiobook) "Audiobook" else if (isPod) "Podcast" else null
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
            isArtist -> onNavigateToArtist(track.title)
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
                        .height(statusBarTop + 20.dp)
                        .zIndex(11f)
                        .graphicsLayer { alpha = topBarCollapseFraction }
                        .background(
                            Brush.verticalGradient(
                                0f to bgColor.copy(alpha = 0.78f),
                                0.55f to bgColor.copy(alpha = 0.34f),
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
            when (currentBottomTab) {
                "HOME" -> {
                    DiscoverHomeTab(
                        viewModel = viewModel,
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
                            items(artistsListForDialog ?: emptyList()) { artistName ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            artistsListForDialog = null
                                            onNavigateToArtist(artistName) // 🔥 ক্লিক করলেই আর্টিস্ট পেজ ওপেন হবে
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
        Box(modifier = Modifier.fillMaxSize().zIndex(36f)) {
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
                onPlayTrack = { song, list, _ -> viewModel.playOnlineSongWithAd(context, song, list) },
                onShufflePlay = { list ->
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
                        YtSongMenuBody(
                            isDownloadedLocally = isDownloadedLocally,
                            isPinnedToSpeedDial = pinnedIds.contains(selectedBottomSong?.id ?: ""),
                            showPinToSpeedDial = !isJioSaavn && !isSpotifyTrack,
                            showNotInterested = !isSpotifyTrack,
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
                                val cleanArtist = viewModel.cleanArtistDisplayName(selectedBottomSong!!.artist)
                                val parsedArtists = cleanArtist.split(",", " & ").map { it.trim() }.filter { it.isNotBlank() }
                                if (parsedArtists.size == 1) {
                                    showBottomSheet = false
                                    onNavigateToArtist(parsedArtists.first())
                                } else if (parsedArtists.size > 1) {
                                    showBottomSheet = false
                                    artistsListForDialog = parsedArtists
                                } else {
                                    Toast.makeText(context, "Artist not found", Toast.LENGTH_SHORT).show()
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
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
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

private fun PremiumMenuSquareButton(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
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

private fun <T> LazyListScope.itemsWithBanner(list: List<T>, scope: String = "main", content: @Composable (T) -> Unit) {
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
                            Text(text = track.title, color = onBgColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    Text(text = track.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

private fun PremiumOnlineSongItem(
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

private fun PodcastEpisodeItem(episode: com.musicplayer.lytrix.PodcastEpisode, isLiked: Boolean, isDownloadedView: Boolean, onBgColor: Color, cardBgColor: Color, onClick: () -> Unit, onLikeClick: () -> Unit, onDownloadClick: () -> Unit) {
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

private fun togglePodcastFavorite(context: Context, episode: com.musicplayer.lytrix.PodcastEpisode) {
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

private fun toggleAudiobookFavorite(context: Context, episode: com.musicplayer.lytrix.PodcastEpisode) {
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
enum class AtmosphereMood(
    val id: String,
    val emoji: String,
    val title: String,
    val subtitle: String,
    val defaultSongQuery: String,
    val defaultPlaylistQuery: String,
    val podcastQuery: String,
    val audiobookQuery: String
) {
    CLEAR(
        id = "auto",
        emoji = "☀️",
        title = "Auto Atmosphere",
        subtitle = "Harmonious soundscapes tuned to current time",
        defaultSongQuery = "Popular Trending Hits",
        defaultPlaylistQuery = "Top Hits Playlist",
        podcastQuery = "Daily Stories",
        audiobookQuery = "Adventure Novel"
    ),
    RAIN(
        id = "rain",
        emoji = "🌧️",
        title = "Rainy Melodies",
        subtitle = "Gentle rain & cozy acoustic melodies",
        defaultSongQuery = "Rainy Day Lofi",
        defaultPlaylistQuery = "Rain Lofi Beats",
        podcastQuery = "Rain Sounds Sleep",
        audiobookQuery = "Mystery Thriller"
    ),
    STORM(
        id = "storm",
        emoji = "⛈️",
        title = "Stormy Beats",
        subtitle = "Heavy rain & deep atmospheric vibes",
        defaultSongQuery = "Dark Moody Beats",
        defaultPlaylistQuery = "Cinematic Ambient Soundscapes",
        podcastQuery = "Horror Stories",
        audiobookQuery = "Dark Mystery"
    ),
    SNOW(
        id = "snow",
        emoji = "❄️",
        title = "Winter Chill",
        subtitle = "Crisp snowfall & cozy winter acoustic",
        defaultSongQuery = "Cozy Winter Acoustic",
        defaultPlaylistQuery = "Winter Coffeehouse Beats",
        podcastQuery = "Calm Meditation",
        audiobookQuery = "Classic Literature"
    ),
    CHILL(
        id = "chill",
        emoji = "☕",
        title = "Chill & Lo-Fi",
        subtitle = "Relax, study, and unwind with soothing sounds",
        defaultSongQuery = "Chill Lofi Study Beats",
        defaultPlaylistQuery = "Lofi Instrumental Chill",
        podcastQuery = "Life Stories",
        audiobookQuery = "Personal Growth"
    );
    companion object {
        fun fromId(id: String): AtmosphereMood = values().find { it.id == id } ?: CLEAR
    }
}
enum class DayPhase {
    SUNRISE,
    DAY,
    SUNSET,
    NIGHT,
    RAIN,
    STORM,
    SNOW,
    CHILL
}

data class MoodDisplayInfo(
    val title: String,
    val subtitle: String,
    val badge: String,
    val emoji: String,
    val phase: DayPhase,
    val songQuery: String,
    val playlistQuery: String,
    val podcastQuery: String,
    val audiobookQuery: String
)

private fun atmosphereCacheKey(mood: AtmosphereMood, info: MoodDisplayInfo): String =
    if (mood == AtmosphereMood.CLEAR) "auto_${info.phase.name}_${info.title}" else mood.id

fun getEffectiveMoodInfo(
    mood: AtmosphereMood,
    hourOfDay: Int = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
): MoodDisplayInfo {
    return when (mood) {
        AtmosphereMood.CLEAR -> {
            when (hourOfDay) {
                in 5..7 -> MoodDisplayInfo(
                    title = "Golden Sunrise",
                    subtitle = "Morning dawn & uplifting acoustic melodies",
                    badge = "🌅 Morning Dawn",
                    emoji = "🌅",
                    phase = DayPhase.SUNRISE,
                    songQuery = "Morning Acoustic Melodies",
                    playlistQuery = "Morning Acoustic Chill",
                    podcastQuery = "Morning Routine",
                    audiobookQuery = "Inspirational Journey"
                )
                in 8..16 -> MoodDisplayInfo(
                    title = "Daylight Energy",
                    subtitle = "Bright sunny skies & energetic vibrant tunes",
                    badge = "☀️ Daylight Focus",
                    emoji = "☀️",
                    phase = DayPhase.DAY,
                    songQuery = "Daytime Upbeat Pop Hits",
                    playlistQuery = "Feel Good Pop Hits",
                    podcastQuery = "Comedy and Fun",
                    audiobookQuery = "Adventure Novel"
                )
                in 17..18 -> MoodDisplayInfo(
                    title = "Golden Sunset",
                    subtitle = "Twilight breeze & relaxing sunset chill",
                    badge = "🌇 Golden Twilight",
                    emoji = "🌇",
                    phase = DayPhase.SUNSET,
                    songQuery = "Sunset Chill Vibes",
                    playlistQuery = "Golden Hour Chill",
                    podcastQuery = "Evening Reflection",
                    audiobookQuery = "Relaxing Stories"
                )
                in 19..23 -> MoodDisplayInfo(
                    title = "Night Serenade",
                    subtitle = "Starry evening breeze & relaxing night melodies",
                    badge = "🌙 Night Calm",
                    emoji = "🌙",
                    phase = DayPhase.NIGHT,
                    songQuery = "Night Chill Lofi Vibes",
                    playlistQuery = "Evening Acoustic Chill",
                    podcastQuery = "Evening Reflection",
                    audiobookQuery = "Calm Philosophy"
                )
                else -> MoodDisplayInfo(
                    title = "Midnight Serenade",
                    subtitle = "Starry night calm & soothing midnight melodies",
                    badge = "🌙 Midnight Calm",
                    emoji = "🌙",
                    phase = DayPhase.NIGHT,
                    songQuery = "Late Night Lofi Chill",
                    playlistQuery = "Peaceful Sleep Piano",
                    podcastQuery = "Deep Sleep Stories",
                    audiobookQuery = "Calm Philosophy"
                )
            }
        }
        AtmosphereMood.RAIN -> MoodDisplayInfo(
            title = mood.title,
            subtitle = mood.subtitle,
            badge = "🌧️ Rainy Mood",
            emoji = mood.emoji,
            phase = DayPhase.RAIN,
            songQuery = mood.defaultSongQuery,
            playlistQuery = mood.defaultPlaylistQuery,
            podcastQuery = mood.podcastQuery,
            audiobookQuery = mood.audiobookQuery
        )
        AtmosphereMood.STORM -> MoodDisplayInfo(
            title = mood.title,
            subtitle = mood.subtitle,
            badge = "⛈️ Stormy Beats",
            emoji = mood.emoji,
            phase = DayPhase.STORM,
            songQuery = mood.defaultSongQuery,
            playlistQuery = mood.defaultPlaylistQuery,
            podcastQuery = mood.podcastQuery,
            audiobookQuery = mood.audiobookQuery
        )
        AtmosphereMood.SNOW -> MoodDisplayInfo(
            title = mood.title,
            subtitle = mood.subtitle,
            badge = "❄️ Winter Breeze",
            emoji = mood.emoji,
            phase = DayPhase.SNOW,
            songQuery = mood.defaultSongQuery,
            playlistQuery = mood.defaultPlaylistQuery,
            podcastQuery = mood.podcastQuery,
            audiobookQuery = mood.audiobookQuery
        )
        AtmosphereMood.CHILL -> MoodDisplayInfo(
            title = mood.title,
            subtitle = mood.subtitle,
            badge = "☕ Cozy Lo-Fi",
            emoji = mood.emoji,
            phase = DayPhase.CHILL,
            songQuery = mood.defaultSongQuery,
            playlistQuery = mood.defaultPlaylistQuery,
            podcastQuery = mood.podcastQuery,
            audiobookQuery = mood.audiobookQuery
        )
    }
}

@Composable
internal fun AtmosphericMoodCard(
    activeMood: AtmosphereMood,
    isLoading: Boolean = false,
    onMoodSelected: (AtmosphereMood) -> Unit = {}
) {
    val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val effectiveInfo = getEffectiveMoodInfo(activeMood, currentHour)
    val currentDateTime = remember {
        val now = java.util.Date()
        val dFmt = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.ENGLISH)
        val tFmt = java.text.SimpleDateFormat("h:mm a", java.util.Locale.ENGLISH)
        Pair(dFmt.format(now), tFmt.format(now))
    }
    val infiniteTransition = rememberInfiniteTransition(label = "cardPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .border(
                1.2.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.15f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.22f)
                    )
                ),
                RoundedCornerShape(26.dp)
            ),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(234.dp)
                .clip(RoundedCornerShape(26.dp))
        ) {
            // 1. Dynamic Landscape Artwork + Live Particle Animation Backdrop
            AtmosphericSkyBackground(phase = effectiveInfo.phase)

            // 2. Interactive Overlay
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Dynamic Atmosphere Badge + Live Date & Time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Frosted Glass Atmosphere Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isLoading) Color(0xFFFFD54F) else Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isLoading) "Updating Vibes..." else effectiveInfo.badge,
                            color = Color.White.copy(alpha = if (isLoading) pulseAlpha else 1f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Live Date & Time
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = currentDateTime.first,
                            color = Color.White.copy(alpha = 0.90f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = currentDateTime.second,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }

                // Middle Row: 3D Animated Orb + Mood Title & Subtitle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 2.dp)
                ) {
                    // 3D Weather/Mood Icon
                    Atmospheric3DIcon(phase = effectiveInfo.phase)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = effectiveInfo.title,
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = effectiveInfo.subtitle,
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Bottom Row: Horizontally Scrollable Interactive Effect Pills (Only 5 essential pills!)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(AtmosphereMood.values()) { moodItem ->
                        val isSelected = activeMood == moodItem
                        val pillBg = if (isSelected) Color.White.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.22f)
                        val pillBorderColor = if (isSelected) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.16f)
                        val pillTextColor = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f)
                        val pillLabel = when (moodItem) {
                            AtmosphereMood.CLEAR -> "Auto"
                            AtmosphereMood.RAIN -> "Rain"
                            AtmosphereMood.STORM -> "Storm"
                            AtmosphereMood.SNOW -> "Snow"
                            AtmosphereMood.CHILL -> "Chill"
                        }
                        val pillEmoji = if (moodItem == AtmosphereMood.CLEAR) {
                            getEffectiveMoodInfo(AtmosphereMood.CLEAR, currentHour).emoji
                        } else {
                            moodItem.emoji
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(pillBg)
                                .border(if (isSelected) 1.5.dp else 1.dp, pillBorderColor, RoundedCornerShape(50))
                                .clickable {
                                    onMoodSelected(moodItem)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = pillEmoji,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = pillLabel,
                                color = pillTextColor,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AtmosphericSkyBackground(phase: DayPhase) {
    val bgRes = when (phase) {
        DayPhase.SUNRISE -> com.musicplayer.lytrix.R.drawable.bg_atmosphere_sunrise
        DayPhase.DAY -> com.musicplayer.lytrix.R.drawable.bg_atmosphere_day
        DayPhase.SUNSET -> com.musicplayer.lytrix.R.drawable.bg_atmosphere_sunset
        DayPhase.NIGHT -> com.musicplayer.lytrix.R.drawable.bg_atmosphere_night
        DayPhase.RAIN -> com.musicplayer.lytrix.R.drawable.bg_atmosphere_rain
        DayPhase.STORM -> com.musicplayer.lytrix.R.drawable.bg_atmosphere_storm
        DayPhase.SNOW -> com.musicplayer.lytrix.R.drawable.bg_atmosphere_snow
        DayPhase.CHILL -> com.musicplayer.lytrix.R.drawable.bg_atmosphere_chill
    }
    Box(modifier = Modifier.fillMaxSize()) {
        // 1. High-Definition Scenic Photographic Art Backdrop (Photorealistic, majestic mountain ridges!)
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = bgRes),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Live 60 FPS Particle Animation & Dynamic Atmosphere Canvas Overlay
        AtmosphericParticleCanvas(phase = phase)
    }
}

@Composable
private fun AtmosphericParticleCanvas(phase: DayPhase) {
    val infiniteTransition = rememberInfiniteTransition(label = "particleAnim")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rainFall by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 400f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (phase == DayPhase.STORM) 400 else 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rainFall"
    )
    val snowFall by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 350f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snowFall"
    )
    val thunderPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "thunderPhase"
    )
    val thunderFlash = if (thunderPhase in 0.70f..0.73f) {
        0.55f
    } else if (thunderPhase in 0.76f..0.79f) {
        0.80f
    } else {
        0.0f
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. NIGHT: Twinkling Starfield over the sky
        if (phase == DayPhase.NIGHT) {
            val stars = listOf(
                Offset(w * 0.48f, h * 0.12f),
                Offset(w * 0.58f, h * 0.22f),
                Offset(w * 0.65f, h * 0.08f),
                Offset(w * 0.72f, h * 0.26f),
                Offset(w * 0.78f, h * 0.14f),
                Offset(w * 0.86f, h * 0.10f),
                Offset(w * 0.94f, h * 0.20f),
                Offset(w * 0.62f, h * 0.36f)
            )
            stars.forEachIndexed { i, pt ->
                val starAlpha = if (i % 2 == 0) 0.85f * pulse else 0.45f
                drawCircle(color = Color.White.copy(alpha = starAlpha), radius = if (i == 2 || i == 5) 2.2f else 1.3f, center = pt)
            }
        }

        // 2. RAIN / STORM: Slanted falling rain streaks
        if (phase == DayPhase.RAIN || phase == DayPhase.STORM) {
            val dropCount = if (phase == DayPhase.STORM) 36 else 22
            val slant = if (phase == DayPhase.STORM) -11f else -7f
            val dropLen = if (phase == DayPhase.STORM) 28f else 18f
            val strokeW = if (phase == DayPhase.STORM) 2.8f else 2.0f
            val rainAlpha = if (phase == DayPhase.STORM) 0.35f else 0.22f
            for (i in 0 until dropCount) {
                val rx = w * 0.25f + (i * w * 0.75f / dropCount.toFloat())
                val ry = (rainFall * (1f + (i % 5) * 0.15f) + (i * 65f)) % h
                drawLine(
                    color = Color.White.copy(alpha = rainAlpha),
                    start = Offset(rx, ry),
                    end = Offset(rx + slant, ry + dropLen),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
        }

        // 3. STORM: Ambient Lightning Flash
        if (phase == DayPhase.STORM && thunderFlash > 0.05f) {
            drawRect(
                color = Color(0xFFE0F7FA).copy(alpha = thunderFlash * 0.45f),
                size = size
            )
        }

        // 4. SNOW: Swaying falling snowflakes with horizontal sine drift
        if (phase == DayPhase.SNOW) {
            val flakeCount = 30
            for (i in 0 until flakeCount) {
                val baseX = w * 0.30f + (i * w * 0.70f / flakeCount.toFloat())
                val sway = kotlin.math.sin((snowFall * 0.03f + i).toDouble()).toFloat() * 12f
                val sy = (snowFall * (0.6f + (i % 4) * 0.15f) + (i * 55f)) % h
                val flakeR = 1.6f + (i % 3) * 0.9f
                val flakeAlpha = 0.40f + (i % 4) * 0.15f
                drawCircle(
                    color = Color.White.copy(alpha = flakeAlpha),
                    radius = flakeR,
                    center = Offset(baseX + sway, sy)
                )
            }
        }

        // 5. CHILL: Warm floating ambient bokeh orbs
        if (phase == DayPhase.CHILL) {
            val orbs = listOf(
                Offset(w * 0.65f, h * 0.25f),
                Offset(w * 0.78f, h * 0.20f),
                Offset(w * 0.88f, h * 0.38f)
            )
            orbs.forEachIndexed { idx, pt ->
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFB74D).copy(alpha = 0.28f * pulse), Color.Transparent),
                        center = pt,
                        radius = 45f + idx * 15f
                    ),
                    radius = 45f + idx * 15f,
                    center = pt
                )
            }
        }

        // 6. LEFT VIGNETTE GRADIENT: Ensures 100% crisp typography and 3D icon visibility against the artwork!
        val vignetteDark = when (phase) {
            DayPhase.SUNRISE -> Color(0xFF1E1526)
            DayPhase.DAY -> Color(0xFF0D1D30)
            DayPhase.SUNSET -> Color(0xFF1E0A1A)
            DayPhase.NIGHT -> Color(0xFF060914)
            DayPhase.RAIN, DayPhase.STORM -> Color(0xFF080D16)
            DayPhase.SNOW -> Color(0xFF0F1722)
            DayPhase.CHILL -> Color(0xFF181120)
        }
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(
                    vignetteDark.copy(alpha = 0.96f),
                    vignetteDark.copy(alpha = 0.88f),
                    vignetteDark.copy(alpha = 0.48f),
                    Color.Transparent
                ),
                startX = 0f,
                endX = w * 0.65f
            )
        )
    }
}

@Composable
private fun Atmospheric3DIcon(
    phase: DayPhase,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "3d_atmosphere")
    val floatAnim by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatAnim"
    )
    val dropAnim by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 24f,
        animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing)),
        label = "dropAnim"
    )
    Box(
        modifier = modifier
            .size(76.dp)
            .background(Color(0xFF0B1728).copy(alpha = 0.45f), CircleShape)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.32f),
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                ),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val w = size.width
            val h = size.height
            val minDim = minOf(w, h)
            val cx = w / 2f
            val cy = h / 2f + floatAnim

            // 1. Ambient Frosted Glass Outer Backdrop Circle
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = minDim * 0.48f
                ),
                radius = minDim * 0.48f,
                center = Offset(cx, cy)
            )
            when (phase) {
                DayPhase.SUNSET -> {
                    // Sunset warm radial glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFF5722).copy(alpha = 0.65f), Color(0xFFE91E63).copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(cx, cy - minDim * 0.02f),
                            radius = minDim * 0.44f
                        ),
                        radius = minDim * 0.44f,
                        center = Offset(cx, cy - minDim * 0.02f)
                    )
                    // Radiant Golden Sun dipping into the horizon
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFF59D), Color(0xFFFF9800), Color(0xFFD84315)),
                            center = Offset(cx, cy - minDim * 0.05f),
                            radius = minDim * 0.22f
                        ),
                        radius = minDim * 0.22f,
                        center = Offset(cx, cy - minDim * 0.05f)
                    )
                    // Horizon / Mountain ridge silhouette in front of the sun
                    val sunsetHorizon = Path().apply {
                        moveTo(cx - minDim * 0.44f, cy + minDim * 0.40f)
                        lineTo(cx - minDim * 0.44f, cy + minDim * 0.08f)
                        lineTo(cx - minDim * 0.20f, cy + minDim * 0.02f)
                        lineTo(cx, cy + minDim * 0.06f)
                        lineTo(cx + minDim * 0.22f, cy - minDim * 0.01f)
                        lineTo(cx + minDim * 0.44f, cy + minDim * 0.07f)
                        lineTo(cx + minDim * 0.44f, cy + minDim * 0.40f)
                        close()
                    }
                    drawPath(
                        sunsetHorizon,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF3E1F47).copy(alpha = 0.95f), Color(0xFF1B0B20)),
                            startY = cy,
                            endY = cy + minDim * 0.40f
                        )
                    )
                    // Golden twilight water/horizon reflection lines
                    drawLine(
                        color = Color(0xFFFFB74D).copy(alpha = 0.70f),
                        start = Offset(cx - minDim * 0.18f, cy + minDim * 0.13f),
                        end = Offset(cx + minDim * 0.18f, cy + minDim * 0.13f),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFFF7043).copy(alpha = 0.45f),
                        start = Offset(cx - minDim * 0.11f, cy + minDim * 0.21f),
                        end = Offset(cx + minDim * 0.11f, cy + minDim * 0.21f),
                        strokeWidth = 1.8f,
                        cap = StrokeCap.Round
                    )
                }
                DayPhase.SUNRISE -> {
                    // Morning glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFD54F).copy(alpha = 0.60f), Color(0xFFFF9800).copy(alpha = 0.18f), Color.Transparent),
                            center = Offset(cx, cy + minDim * 0.02f),
                            radius = minDim * 0.44f
                        ),
                        radius = minDim * 0.44f,
                        center = Offset(cx, cy + minDim * 0.02f)
                    )
                    // Morning sun rising above dawn ridge
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFF9C4), Color(0xFFFFD54F), Color(0xFFFF9800)),
                            center = Offset(cx, cy - minDim * 0.03f),
                            radius = minDim * 0.20f
                        ),
                        radius = minDim * 0.20f,
                        center = Offset(cx, cy - minDim * 0.03f)
                    )
                    // Soft upward dawn sun rays
                    for (i in -2..2) {
                        val angle = (i * 24f - 90f) * (Math.PI / 180f)
                        val startR = minDim * 0.24f
                        val endR = minDim * 0.35f
                        drawLine(
                            color = Color(0xFFFFD54F).copy(alpha = 0.55f),
                            start = Offset(cx + (startR * Math.cos(angle)).toFloat(), cy - minDim * 0.03f + (startR * Math.sin(angle)).toFloat()),
                            end = Offset(cx + (endR * Math.cos(angle)).toFloat(), cy - minDim * 0.03f + (endR * Math.sin(angle)).toFloat()),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Dawn hill silhouette
                    val sunriseRidge = Path().apply {
                        moveTo(cx - minDim * 0.44f, cy + minDim * 0.40f)
                        lineTo(cx - minDim * 0.44f, cy + minDim * 0.10f)
                        lineTo(cx - minDim * 0.14f, cy + minDim * 0.03f)
                        lineTo(cx + minDim * 0.16f, cy + minDim * 0.09f)
                        lineTo(cx + minDim * 0.44f, cy + minDim * 0.05f)
                        lineTo(cx + minDim * 0.44f, cy + minDim * 0.40f)
                        close()
                    }
                    drawPath(
                        sunriseRidge,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF422E1A).copy(alpha = 0.94f), Color(0xFF21150A)),
                            startY = cy,
                            endY = cy + minDim * 0.40f
                        )
                    )
                    // Morning horizon line
                    drawLine(
                        color = Color(0xFFFFE082).copy(alpha = 0.70f),
                        start = Offset(cx - minDim * 0.16f, cy + minDim * 0.12f),
                        end = Offset(cx + minDim * 0.16f, cy + minDim * 0.12f),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round
                    )
                }
                DayPhase.DAY -> {
                    // Radiant Sun
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFEE58).copy(alpha = 0.65f), Color(0xFFFFA726).copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = minDim * 0.44f
                        ),
                        radius = minDim * 0.44f,
                        center = Offset(cx, cy)
                    )
                    // 8 corona rays
                    for (i in 0 until 8) {
                        val angle = (i * 45f) * (Math.PI / 180f)
                        val startR = minDim * 0.25f
                        val endR = minDim * 0.35f
                        drawLine(
                            color = Color(0xFFFFCA28).copy(alpha = 0.75f),
                            start = Offset(cx + (startR * Math.cos(angle)).toFloat(), cy + (startR * Math.sin(angle)).toFloat()),
                            end = Offset(cx + (endR * Math.cos(angle)).toFloat(), cy + (endR * Math.sin(angle)).toFloat()),
                            strokeWidth = 2.2f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Sun core
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFFDE7), Color(0xFFFFEB3B), Color(0xFFFB8C00)),
                            center = Offset(cx - minDim * 0.05f, cy - minDim * 0.05f),
                            radius = minDim * 0.22f
                        ),
                        radius = minDim * 0.22f,
                        center = Offset(cx, cy)
                    )
                }
                DayPhase.NIGHT -> {
                    // Starry glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFE0F7FA).copy(alpha = 0.45f), Color(0xFF80DEEA).copy(alpha = 0.15f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = minDim * 0.42f
                        ),
                        radius = minDim * 0.42f,
                        center = Offset(cx, cy)
                    )
                    // Crescent moon path
                    val moonPath = Path().apply {
                        moveTo(cx - minDim * 0.04f, cy - minDim * 0.24f)
                        cubicTo(
                            cx + minDim * 0.22f, cy - minDim * 0.20f,
                            cx + minDim * 0.22f, cy + minDim * 0.20f,
                            cx - minDim * 0.04f, cy + minDim * 0.24f
                        )
                        cubicTo(
                            cx + minDim * 0.08f, cy + minDim * 0.14f,
                            cx + minDim * 0.08f, cy - minDim * 0.14f,
                            cx - minDim * 0.04f, cy - minDim * 0.24f
                        )
                        close()
                    }
                    drawPath(
                        moonPath,
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFFFFFFF), Color(0xFFE1F5FE), Color(0xFF81D4FA))
                        )
                    )
                    // Twinkling stars
                    drawCircle(Color.White.copy(alpha = 0.90f), radius = 2.2f, center = Offset(cx - minDim * 0.18f, cy - minDim * 0.12f))
                    drawCircle(Color.White.copy(alpha = 0.75f), radius = 1.6f, center = Offset(cx - minDim * 0.10f, cy + minDim * 0.16f))
                }
                DayPhase.RAIN -> {
                    val cloudCenter = Offset(cx, cy - minDim * 0.05f)
                    drawCircle(Color(0xFF78909C), radius = minDim * 0.22f, center = Offset(cloudCenter.x - minDim * 0.14f, cloudCenter.y))
                    drawCircle(Color(0xFF90A4AE), radius = minDim * 0.28f, center = Offset(cloudCenter.x + minDim * 0.02f, cloudCenter.y - minDim * 0.08f))
                    drawCircle(Color(0xFF607D8B), radius = minDim * 0.20f, center = Offset(cloudCenter.x + minDim * 0.16f, cloudCenter.y + minDim * 0.02f))
                    for (d in 0..2) {
                        val dx = cx - minDim * 0.14f + d * minDim * 0.14f
                        val dy = cy + minDim * 0.14f + (dropAnim + d * 8f) % 20f
                        drawLine(
                            color = Color(0xFF64B5F6),
                            start = Offset(dx, dy),
                            end = Offset(dx - 3f, dy + 8f),
                            strokeWidth = 2.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                DayPhase.STORM -> {
                    val cloudCenter = Offset(cx, cy - minDim * 0.06f)
                    drawCircle(Color(0xFF37474F), radius = minDim * 0.22f, center = Offset(cloudCenter.x - minDim * 0.14f, cloudCenter.y))
                    drawCircle(Color(0xFF455A64), radius = minDim * 0.28f, center = Offset(cloudCenter.x + minDim * 0.02f, cloudCenter.y - minDim * 0.08f))
                    drawCircle(Color(0xFF263238), radius = minDim * 0.20f, center = Offset(cloudCenter.x + minDim * 0.16f, cloudCenter.y + minDim * 0.02f))
                    val boltPath = Path().apply {
                        moveTo(cx + 2f, cy)
                        lineTo(cx - 5f, cy + minDim * 0.16f)
                        lineTo(cx + 1f, cy + minDim * 0.16f)
                        lineTo(cx - 3f, cy + minDim * 0.32f)
                    }
                    drawPath(boltPath, color = Color(0xFFFFEB3B), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f, cap = StrokeCap.Round))
                }
                DayPhase.SNOW -> {
                    val cloudCenter = Offset(cx, cy - minDim * 0.05f)
                    drawCircle(Color(0xFFB0BEC5), radius = minDim * 0.22f, center = Offset(cloudCenter.x - minDim * 0.14f, cloudCenter.y))
                    drawCircle(Color(0xFFECEFF1), radius = minDim * 0.28f, center = Offset(cloudCenter.x + minDim * 0.02f, cloudCenter.y - minDim * 0.08f))
                    drawCircle(Color(0xFFCFD8DC), radius = minDim * 0.20f, center = Offset(cloudCenter.x + minDim * 0.16f, cloudCenter.y + minDim * 0.02f))
                    for (d in 0..2) {
                        val dx = cx - minDim * 0.14f + d * minDim * 0.14f
                        val dy = cy + minDim * 0.16f + (dropAnim * 0.7f + d * 7f) % 18f
                        drawCircle(Color.White, radius = 2.4f, center = Offset(dx, dy))
                    }
                }
                DayPhase.CHILL -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFCC80).copy(alpha = 0.55f), Color(0xFFFF8A65).copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = minDim * 0.40f
                        ),
                        radius = minDim * 0.40f,
                        center = Offset(cx, cy)
                    )
                    drawRoundRect(
                        color = Color(0xFFFFE0B2),
                        topLeft = Offset(cx - minDim * 0.18f, cy - minDim * 0.08f),
                        size = Size(minDim * 0.36f, minDim * 0.30f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    for (s in -1..1) {
                        val sx = cx + s * 10f
                        val sy = cy - minDim * 0.12f - (dropAnim * 0.5f + (s + 1) * 6f) % 14f
                        drawCircle(Color.White.copy(alpha = 0.6f), radius = 2.2f, center = Offset(sx, sy))
                    }
                }
            }
        }
    }
}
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
                        YtSongMenuBody(
                            isDownloadedLocally = isDownloadedLocally,
                            isPinnedToSpeedDial = pinnedIds.contains(selectedBottomSong?.id ?: ""),
                            showPinToSpeedDial = !isJioSaavnItem && !isSpotifyOverlaySong,
                            showNotInterested = !isSpotifyOverlaySong,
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
                                val cleanArtist = viewModel.cleanArtistDisplayName(selectedBottomSong!!.artist)
                                val parsedArtists = cleanArtist.split(",", " & ").map { it.trim() }.filter { it.isNotBlank() }
                                if (parsedArtists.isNotEmpty()) {
                                    onNavigateToArtist(parsedArtists.first())
                                }
                                showBottomSheet = false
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

suspend fun fetchSongs(query: String, limit: Int = 30): List<JioSaavnSong> {
    val parsedSongs = mutableListOf<JioSaavnSong>()
    try {
        withContext(Dispatchers.IO) {
            val response = RetrofitInstance.api.searchSongs(query = query, limit = limit)
            var resultsArray: com.google.gson.JsonArray? = null
            if (response.has("data")) {
                val dataElem = response.get("data")
                if (dataElem.isJsonObject && dataElem.asJsonObject.has("results")) resultsArray = dataElem.asJsonObject.getAsJsonArray("results")
                else if (dataElem.isJsonArray) resultsArray = dataElem.asJsonArray
            } else if (response.has("results")) resultsArray = response.getAsJsonArray("results")
            if (resultsArray != null) {
                for (i in 0 until resultsArray.size()) {
                    try {
                        val songObj = resultsArray.get(i).asJsonObject
                        val id = if (songObj.has("id")) songObj.get("id").asString else ""
                        val name = when {
                            songObj.has("name") -> songObj.get("name").asString
                            songObj.has("title") -> songObj.get("title").asString
                            else -> "Unknown"
                        }.replace("&quot;", "\"").replace("&amp;", "&")
                        var artistName = "Unknown Artist"
                        if (songObj.has("primaryArtists") && songObj.get("primaryArtists").isJsonPrimitive) {
                            artistName = songObj.get("primaryArtists").asString
                        } else if (songObj.has("artists")) {
                            val artistsElement = songObj.get("artists")
                            if (artistsElement.isJsonObject && artistsElement.asJsonObject.has("primary") && artistsElement.asJsonObject.getAsJsonArray("primary").size() > 0) {
                                artistName = artistsElement.asJsonObject.getAsJsonArray("primary").get(0).asJsonObject.get("name").asString
                            } else if (artistsElement.isJsonPrimitive) {
                                artistName = artistsElement.asString
                            }
                        } else if (songObj.has("subtitle")) {
                            artistName = songObj.get("subtitle").asString
                        }
                        var imageUrl = ""
                        if (songObj.has("image") && songObj.get("image").isJsonArray) {
                            val imgArr = songObj.getAsJsonArray("image")
                            if (imgArr.size() > 0) {
                                val lastImg = imgArr.get(imgArr.size() - 1).asJsonObject
                                imageUrl = if (lastImg.has("url")) lastImg.get("url").asString else if (lastImg.has("link")) lastImg.get("link").asString else ""
                            }
                        } else if (songObj.has("image") && songObj.get("image").isJsonPrimitive) imageUrl = songObj.get("image").asString
                        var downloadUrl = ""
                        if (songObj.has("downloadUrl") && songObj.get("downloadUrl").isJsonArray) {
                            val dlArr = songObj.getAsJsonArray("downloadUrl")
                            if (dlArr.size() > 0) {
                                val lastDl = dlArr.get(dlArr.size() - 1).asJsonObject
                                downloadUrl = if (lastDl.has("url")) lastDl.get("url").asString else if (lastDl.has("link")) lastDl.get("link").asString else ""
                            }
                        } else if (songObj.has("downloadUrl") && songObj.get("downloadUrl").isJsonPrimitive) downloadUrl = songObj.get("downloadUrl").asString
                        else if (songObj.has("media_url")) downloadUrl = songObj.get("media_url").asString
                        if (id.isNotBlank()) parsedSongs.add(JioSaavnSong(id, name, artistName, imageUrl, downloadUrl))
                    } catch (e: Exception) { continue }
                }
            }
        }
    } catch (e: Exception) { e.printStackTrace() }
    return parsedSongs
}
suspend fun fetchPodcastsSafely(query: String): List<com.musicplayer.lytrix.PodcastEpisode> {
    val parsedEpisodes = mutableListOf<com.musicplayer.lytrix.PodcastEpisode>()
    try {
        withContext(Dispatchers.IO) {
            val response = RetrofitInstance.podcastApi.searchPodcastsRaw(query)
            if (response.has("results") && response.get("results").isJsonArray) {
                val resultsArray = response.getAsJsonArray("results")
                for (i in 0 until resultsArray.size()) {
                    try {
                        val epObj = resultsArray.get(i).asJsonObject
                        val id = if (epObj.has("trackId") && !epObj.get("trackId").isJsonNull) epObj.get("trackId").asString else System.currentTimeMillis().toString()
                        val title = if (epObj.has("trackName") && !epObj.get("trackName").isJsonNull) epObj.get("trackName").asString else "Unknown Episode"
                        val audio = if (epObj.has("episodeUrl") && !epObj.get("episodeUrl").isJsonNull) epObj.get("episodeUrl").asString else ""
                        var image = ""
                        if (epObj.has("artworkUrl600") && !epObj.get("artworkUrl600").isJsonNull) image = epObj.get("artworkUrl600").asString
                        else if (epObj.has("artworkUrl100") && !epObj.get("artworkUrl100").isJsonNull) image = epObj.get("artworkUrl100").asString
                        val durationSec = if (epObj.has("trackTimeMillis") && !epObj.get("trackTimeMillis").isJsonNull) epObj.get("trackTimeMillis").asInt / 1000 else 0
                        val publisher = if (epObj.has("collectionName") && !epObj.get("collectionName").isJsonNull) epObj.get("collectionName").asString else "Unknown Publisher"
                        if (audio.isNotBlank()) parsedEpisodes.add(com.musicplayer.lytrix.PodcastEpisode(id, title, audio, image, durationSec, com.musicplayer.lytrix.PodcastInfo(publisher)))
                    } catch (e: Exception) { continue }
                }
            }
        }
    } catch (e: Exception) { e.printStackTrace() }
    return parsedEpisodes
}

// ==========================================

// 🔥 Dedicated Search Screen (ArchiveToon Style)

// ==========================================
@OptIn(ExperimentalMaterial3Api::class)

@Composable

fun SearchScreen(
    viewModel: PlayerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onSongMoreClick: (JioSaavnSong) -> Unit,
    onPlaylistMoreClick: (PlayerViewModel.YtMusicTrack) -> Unit,
    onOpenSpotifyCard: (com.musicplayer.lytrix.spotify.SpotifyCatalogCard) -> Unit = {},
    onLongClickSpotifyCard: (com.musicplayer.lytrix.spotify.SpotifyCatalogCard) -> Unit = {},
    onOpenSpotifySettings: () -> Unit = {},
) {
    val context = LocalContext.current
    val bgColor = MaterialTheme.colorScheme.background
    val cardBgColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val accentColor = MaterialTheme.colorScheme.primary
    val onBgColor = MaterialTheme.colorScheme.onBackground
    var searchQuery by remember { mutableStateOf(viewModel.searchQuery.value) }
    var globalSearchSource by remember { mutableStateOf("YouTube Music") }
    var showGlobalSearchFilter by remember { mutableStateOf(false) }
    var currentSearchTab by remember { mutableStateOf(if (viewModel.searchQuery.value.isNotBlank()) "SEARCH_RESULTS" else "YT_SUGGESTIONS") }
    var searchFilterContext by remember { mutableStateOf("All") }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    BackHandler {
        if (currentSearchTab == "SEARCH_RESULTS" || searchQuery.isNotBlank()) {
            searchQuery = ""
            viewModel.setSearchQuery("")
            currentSearchTab = "YT_SUGGESTIONS"
            keyboardController?.hide()
        } else {
            viewModel.setSearchQuery("")
            keyboardController?.hide()
            onNavigateBack()
        }
    }
    LaunchedEffect(Unit) {
        viewModel.loadSearchHistory(context)
        kotlinx.coroutines.delay(100)

        // 🔥 ম্যাজিক: যদি আগে থেকেই গানের নাম থাকে, তবে কীবোর্ড ওপেন করবে না!
        if (searchQuery.isBlank()) {
            focusRequester.requestFocus()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Meld-style pill SearchBar with comfortable vertical breathing room above filter chips
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(54.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        viewModel.setSearchQuery("")
                        onNavigateBack()
                    }) {
                        Icon(
                            imageVector = com.musicplayer.lytrix.ui.icons.LytrixIcons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = onBgColor,
                        )
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            viewModel.setSearchQuery(it)
                            if (it.trim().length > 1 && globalSearchSource == "YouTube Music") {
                                viewModel.fetchSearchSuggestions(it.trim())
                            }
                            if (currentSearchTab != "YT_SUGGESTIONS") {
                                currentSearchTab = "YT_SUGGESTIONS"
                            }
                        },
                        modifier = Modifier.weight(1f).focusRequester(focusRequester),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = onBgColor, fontSize = 15.5.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(accentColor),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onSearch = {
                                if (searchQuery.trim().isNotEmpty()) {
                                    if (globalSearchSource == "YouTube Music" && searchQuery.trim().length > 2) {
                                        viewModel.prepareInnerTubeSearch()
                                    }
                                    viewModel.saveSearchQuery(context, searchQuery.trim())
                                    keyboardController?.hide()
                                    currentSearchTab = "SEARCH_RESULTS"
                                }
                            }
                        ),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search $globalSearchSource...",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        fontSize = 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            viewModel.setSearchQuery("")
                            currentSearchTab = "YT_SUGGESTIONS"
                        }) {
                            Icon(
                                imageVector = TablerIcons.X,
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { showGlobalSearchFilter = true }) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filter",
                                tint = if (globalSearchSource == "Spotify") Color(0xFF1DB954) else accentColor,
                            )
                        }
                        DropdownMenu(expanded = showGlobalSearchFilter, onDismissRequest = { showGlobalSearchFilter = false }, modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            DropdownMenuItem(text = { Text("YouTube Music", color = if (globalSearchSource == "YouTube Music") accentColor else MaterialTheme.colorScheme.onSurface) }, onClick = { globalSearchSource = "YouTube Music"; showGlobalSearchFilter = false })
                            DropdownMenuItem(text = { Text("Spotify", color = if (globalSearchSource == "Spotify") Color(0xFF1DB954) else MaterialTheme.colorScheme.onSurface) }, onClick = { globalSearchSource = "Spotify"; showGlobalSearchFilter = false })
                            DropdownMenuItem(text = { Text("JioSaavn", color = if (globalSearchSource == "JioSaavn") accentColor else MaterialTheme.colorScheme.onSurface) }, onClick = { globalSearchSource = "JioSaavn"; showGlobalSearchFilter = false })
                            DropdownMenuItem(text = { Text("Podcasts", color = if (globalSearchSource == "Podcasts") accentColor else MaterialTheme.colorScheme.onSurface) }, onClick = { globalSearchSource = "Podcasts"; showGlobalSearchFilter = false })
                            DropdownMenuItem(text = { Text("Audiobooks", color = if (globalSearchSource == "Audiobooks") accentColor else MaterialTheme.colorScheme.onSurface) }, onClick = { globalSearchSource = "Audiobooks"; showGlobalSearchFilter = false })
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            when (currentSearchTab) {
                "YT_SUGGESTIONS" -> {
                    val suggestions by viewModel.searchSuggestions.collectAsState()
                    val history by viewModel.searchHistory.collectAsState()
                    val searchHistoryClearedAt by viewModel.searchHistoryClearedAt.collectAsState()
                    val onlineHistoryDao = remember { com.musicplayer.lytrix.db.AppDatabase.getDatabase(context).onlineHistoryDao() }
                    val allOnlineHistory by onlineHistoryDao.getAllOnlineHistory().collectAsState(initial = emptyList())
                    val recentPlayedCards = remember(allOnlineHistory, searchHistoryClearedAt) {
                        allOnlineHistory
                            .filter { it.timestamp > searchHistoryClearedAt }
                            .distinctBy { it.songId }
                            .take(12)
                            .map { h ->
                                JioSaavnSong(
                                    id = h.songId,
                                    name = h.title,
                                    artist = h.artist,
                                    imageUrl = h.imageUrl,
                                    downloadUrl = h.uriString,
                                )
                            }
                    }
                    val filteredHistory = if (searchQuery.isNotBlank()) {
                        history.filter { it.contains(searchQuery, ignoreCase = true) }
                    } else {
                        history
                    }
                    var confirmClearSearchHistory by remember { mutableStateOf(false) }
                    if (confirmClearSearchHistory) {
                        AlertDialog(
                            onDismissRequest = { confirmClearSearchHistory = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            title = { Text("Clear recent searches?") },
                            text = { Text("Remove all recent search queries from history?") },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.clearSearchHistory(context)
                                    confirmClearSearchHistory = false
                                }) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmClearSearchHistory = false }) { Text("Cancel") }
                            },
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 120.dp),
                    ) {
                        if (searchQuery.isBlank() && recentPlayedCards.isNotEmpty()) {
                            item(key = "recent_played_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Recent from searches",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            item(key = "recent_played_carousel") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    items(recentPlayedCards, key = { "rec_${it.id}" }) { song ->
                                        Column(
                                            modifier = Modifier
                                                .width(128.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .combinedClickable(
                                                    onClick = {
                                                        keyboardController?.hide()
                                                        viewModel.playOnlineSongWithAd(context, song, recentPlayedCards)
                                                    },
                                                    onLongClick = { onSongMoreClick(song) },
                                                )
                                                .padding(4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(120.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                AsyncImage(
                                                    model = song.imageUrl,
                                                    contentDescription = song.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = song.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = song.artist,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                            }
                        }
                        if (searchQuery.isNotBlank() && globalSearchSource != "YouTube Music") {
                            item(key = "direct_source_search") {
                                val trimmed = searchQuery.trim()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .padding(horizontal = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            viewModel.saveSearchQuery(context, trimmed)
                                            keyboardController?.hide()
                                            currentSearchTab = "SEARCH_RESULTS"
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = TablerIcons.Search,
                                        contentDescription = null,
                                        tint = if (globalSearchSource == "Spotify") Color(0xFF1DB954) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = "Search \"$trimmed\" on $globalSearchSource",
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (filteredHistory.isNotEmpty()) {
                            item(key = "recent_searches_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Recent searches",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { confirmClearSearchHistory = true }) {
                                        Icon(
                                            imageVector = TablerIcons.X,
                                            contentDescription = "Clear search history",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            items(filteredHistory, key = { "hist_$it" }) { text ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .padding(horizontal = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (globalSearchSource == "YouTube Music" && text.trim().length > 2) {
                                                viewModel.prepareInnerTubeSearch()
                                            }
                                            searchQuery = text
                                            viewModel.saveSearchQuery(context, text)
                                            keyboardController?.hide()
                                            currentSearchTab = "SEARCH_RESULTS"
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = TablerIcons.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = text,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { viewModel.removeSearchQuery(context, text) },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = TablerIcons.X,
                                            contentDescription = "Remove",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            searchQuery = text
                                            viewModel.setSearchQuery(text)
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = androidx.compose.material.icons.Icons.Rounded.NorthWest,
                                            contentDescription = "Insert query",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                        if (suggestions.isNotEmpty() && searchQuery.isNotBlank() && globalSearchSource == "YouTube Music") {
                            item(key = "suggestions_header") {
                                Text(
                                    text = "Suggestions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp),
                                )
                            }
                            items(suggestions, key = { "sug_$it" }) { text ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .padding(horizontal = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (text.trim().length > 2) {
                                                viewModel.prepareInnerTubeSearch()
                                            }
                                            searchQuery = text
                                            viewModel.saveSearchQuery(context, text)
                                            keyboardController?.hide()
                                            currentSearchTab = "SEARCH_RESULTS"
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = TablerIcons.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = text,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            searchQuery = text
                                            viewModel.setSearchQuery(text)
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = androidx.compose.material.icons.Icons.Rounded.NorthWest,
                                            contentDescription = "Insert suggestion",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        } else if (searchQuery.isBlank() && recentPlayedCards.isEmpty() && filteredHistory.isEmpty()) {
                            item(key = "start_typing") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Start typing to search",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 15.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                "SEARCH_RESULTS" -> {
                    var localJioResults by remember { mutableStateOf<List<JioSaavnSong>>(emptyList()) }
                    var localPodcastResults by remember { mutableStateOf<List<com.musicplayer.lytrix.PodcastEpisode>>(emptyList()) }
                    var spotifyCatalog by remember { mutableStateOf(com.musicplayer.lytrix.spotify.SpotifySearchCatalog()) }
                    val spotifyPrefs = remember { com.musicplayer.lytrix.spotify.SpotifyPreferencesManager.getInstance(context) }
                    val isSpotifyConnected by spotifyPrefs.isLoggedIn.collectAsState(initial = false)
                    val activePlaybackSong by viewModel.currentSong.collectAsState()
                    val isPlaybackPlaying by viewModel.isPlaying.collectAsState()
                    var isLocalSearching by remember { mutableStateOf(false) }
                    var lastCompletedLocalKey by remember { mutableStateOf("") }
                    val innerTubeResults by viewModel.innerTubeSearchResults.collectAsState()
                    val isSearchingInnerTube by viewModel.isSearchingInnerTube.collectAsState()
                    val lastCompletedYtKey by viewModel.lastCompletedInnerTubeSearchKey.collectAsState()
                    var previousYtQuery by remember { mutableStateOf("") }
                    val trimmedYtQuery = searchQuery.trim()
                    val currentYtSearchKey = "$trimmedYtQuery|$searchFilterContext"
                    val currentLocalSearchKey = "$trimmedYtQuery|$globalSearchSource"
                    val isYtPendingRender = globalSearchSource == "YouTube Music" &&
                        trimmedYtQuery.length > 2 &&
                        (isSearchingInnerTube || lastCompletedYtKey != currentYtSearchKey)
                    val isLocalPendingRender = globalSearchSource != "YouTube Music" &&
                        trimmedYtQuery.length > 2 &&
                        (isLocalSearching || lastCompletedLocalKey != currentLocalSearchKey)
                    LaunchedEffect(searchQuery, globalSearchSource, searchFilterContext) {
                        val trimmed = searchQuery.trim()
                        if (trimmed.length > 2) {
                            if (globalSearchSource == "YouTube Music") {
                                val debounceMs = if (trimmed != previousYtQuery && previousYtQuery.isNotEmpty()) 400L else 0L
                                previousYtQuery = trimmed
                                viewModel.searchInnerTube(trimmed, searchFilterContext, debounceMs = debounceMs)
                            } else {
                                isLocalSearching = true
                                try {
                                    kotlinx.coroutines.delay(500)
                                    if (globalSearchSource == "JioSaavn") localJioResults = fetchSongs(trimmed, 30)
                                    else if (globalSearchSource == "Spotify") spotifyCatalog = com.musicplayer.lytrix.spotify.SpotifyRepository.searchCatalog(context, trimmed)
                                    else if (globalSearchSource == "Podcasts") localPodcastResults = fetchPodcastsSafely(trimmed)
                                    else if (globalSearchSource == "Audiobooks") localPodcastResults = fetchPodcastsSafely("$trimmed audiobook")
                                } finally {
                                    lastCompletedLocalKey = "$trimmed|$globalSearchSource"
                                    isLocalSearching = false
                                }
                            }
                        }
                    }
                    if (globalSearchSource == "YouTube Music") {
                        val searchChips = listOf("All", "Songs", "Videos", "Albums", "Artists", "Featured Playlists", "Community playlists", "Podcasts", "Episodes", "Profiles")
                        LazyRow(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(searchChips) { chip ->
                                val isSelected = searchFilterContext == chip
                                val isDark = LocalIsDarkTheme.current
                                val chipBg = if (isSelected) {
                                    if (isDark) Color.White else MaterialTheme.colorScheme.primary
                                } else {
                                    if (isDark) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                                val chipBorderModifier = if (!isSelected) {
                                    Modifier.border(
                                        1.dp,
                                        if (isDark) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        RoundedCornerShape(24.dp)
                                    )
                                } else Modifier
                                val chipTextColor = if (isSelected) {
                                    if (isDark) Color.Black else MaterialTheme.colorScheme.onPrimary
                                } else {
                                    if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
                                }
                                Box(modifier = Modifier.clip(RoundedCornerShape(24.dp)).background(chipBg)
                                    .then(chipBorderModifier)
                                    .clickable {
                                        if (!isSelected) {
                                            if (searchQuery.trim().length > 2) {
                                                viewModel.prepareInnerTubeSearch()
                                            }
                                            searchFilterContext = chip
                                        }
                                    }.padding(horizontal = 16.dp, vertical = 8.dp)
                                ) { Text(text = chip, color = chipTextColor, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                            }
                        }
                        if (isYtPendingRender) {
                            LytrixSongListShimmer()
                        } else if (innerTubeResults.all { it.tracks.isEmpty() }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Text(
                                    text = if (searchQuery.trim().length <= 2) "Type more characters to search"
                                    else "No results found for \"${searchQuery.trim()}\"",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 15.sp
                                )
                            }
                        } else {
                            val allSearchQueue = remember(innerTubeResults) {
                                filterQueueableYtSongs(innerTubeResults.flatMap { it.tracks })
                            }
                            val filteredTabQueue = remember(innerTubeResults) {
                                filterQueueableYtSongs(innerTubeResults.firstOrNull()?.tracks ?: emptyList())
                            }
                            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomListPadding)) {
                                if (searchFilterContext == "All") {
                                    val ads = BannerCounter("search")
                                    innerTubeResults.forEach { section ->
                                        val isVerticalSection = section.title.equals("Top results", ignoreCase = true) || section.title.equals("Songs", ignoreCase = true) || section.title.equals("Videos", ignoreCase = true) || section.title.equals("Episodes", ignoreCase = true)
                                        if (isVerticalSection) {
                                            item {
                                                Text(text = section.title, color = MaterialTheme.colorScheme.onBackground, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp))
                                            }
                                            section.tracks.forEach { track ->
                                                rowWithBanner(ads) {
                                                    val kind = classifyYtTrack(track)
                                                    val isArtist = kind == YtTrackKind.ARTIST_OR_PROFILE
                                                    val isContainer = kind == YtTrackKind.ALBUM || kind == YtTrackKind.PLAYLIST || kind == YtTrackKind.PODCAST
                                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                                        SearchSongListItem(
                                                            title = track.title,
                                                            artist = track.artist,
                                                            playCount = track.playCount,
                                                            thumbnailUrl = track.thumbnailUrl ?: "",
                                                            isCircleShape = isArtist,
                                                            trackId = track.id,
                                                            explicit = track.explicit,
                                                            showMoreButton = !isContainer && !isArtist,
                                                            viewModel = viewModel,
                                                            onClick = {
                                                                handleSearchYtTrackClick(
                                                                    track = track,
                                                                    queueCandidates = allSearchQueue,
                                                                    viewModel = viewModel,
                                                                    context = context,
                                                                    onNavigateToArtist = onNavigateToArtist
                                                                )
                                                            },
                                                            onMoreClick = {
                                                                if (isContainer) onPlaylistMoreClick(track)
                                                                else {
                                                                    val isEp = kind == YtTrackKind.EPISODE || searchFilterContext == "Episodes" || section.title.equals("Episodes", ignoreCase = true)
                                                                    val albumTag = if (isEp) "Podcast" else null
                                                                    onSongMoreClick(JioSaavnSong(id = track.id, name = track.title, artist = track.artist, imageUrl = track.thumbnailUrl ?: "", downloadUrl = "", albumName = albumTag))
                                                                }
                                                            },
                                                            onLongClick = {
                                                                if (isContainer) onPlaylistMoreClick(track)
                                                                else if (!isArtist) {
                                                                    val isEp = kind == YtTrackKind.EPISODE || searchFilterContext == "Episodes" || section.title.equals("Episodes", ignoreCase = true)
                                                                    val albumTag = if (isEp) "Podcast" else null
                                                                    onSongMoreClick(JioSaavnSong(id = track.id, name = track.title, artist = track.artist, imageUrl = track.thumbnailUrl ?: "", downloadUrl = "", albumName = albumTag))
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            rowWithBanner(ads) {
                                                SearchHorizontalSection(title = section.title, tracks = section.tracks, viewModel = viewModel, onNavigateToArtist = onNavigateToArtist, onSongMoreClick = onSongMoreClick, onPlaylistMoreClick = onPlaylistMoreClick, queueTracksOverride = allSearchQueue)
                                            }
                                        }
                                    }
                                } else {
                                    val tracks = innerTubeResults.firstOrNull()?.tracks ?: emptyList()
                                    itemsWithBanner(tracks, "search") { track ->
                                        val kind = classifyYtTrack(track)
                                        val isArtist = kind == YtTrackKind.ARTIST_OR_PROFILE
                                        val isContainer = kind == YtTrackKind.ALBUM || kind == YtTrackKind.PLAYLIST || kind == YtTrackKind.PODCAST
                                        SearchSongListItem(
                                            title = track.title,
                                            artist = track.artist,
                                            playCount = track.playCount,
                                            thumbnailUrl = track.thumbnailUrl ?: "",
                                            isCircleShape = isArtist,
                                            trackId = track.id,
                                            explicit = track.explicit,
                                            showMoreButton = !isContainer && !isArtist,
                                            viewModel = viewModel,
                                            onClick = {
                                                handleSearchYtTrackClick(
                                                    track = track,
                                                    queueCandidates = filteredTabQueue,
                                                    viewModel = viewModel,
                                                    context = context,
                                                    onNavigateToArtist = onNavigateToArtist
                                                )
                                            },
                                            onMoreClick = {
                                                if (isContainer) onPlaylistMoreClick(track)
                                                else {
                                                    val isEp = kind == YtTrackKind.EPISODE || searchFilterContext == "Episodes"
                                                    val albumTag = if (isEp) "Podcast" else null
                                                    onSongMoreClick(JioSaavnSong(id = track.id, name = track.title, artist = track.artist, imageUrl = track.thumbnailUrl ?: "", downloadUrl = "", albumName = albumTag))
                                                }
                                            },
                                            onLongClick = {
                                                if (isContainer) onPlaylistMoreClick(track)
                                                else if (!isArtist) {
                                                    val isEp = kind == YtTrackKind.EPISODE || searchFilterContext == "Episodes"
                                                    val albumTag = if (isEp) "Podcast" else null
                                                    onSongMoreClick(JioSaavnSong(id = track.id, name = track.title, artist = track.artist, imageUrl = track.thumbnailUrl ?: "", downloadUrl = "", albumName = albumTag))
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else if (globalSearchSource == "Spotify") {
                        com.musicplayer.lytrix.ui.screens.spotify.SpotifySearchResultsContent(
                            searchQuery = searchQuery,
                            isLoggedIn = isSpotifyConnected,
                            isLoading = isLocalPendingRender,
                            catalog = spotifyCatalog,
                            activeSongId = activePlaybackSong?.originalId,
                            isPlaying = isPlaybackPlaying,
                            bottomListPadding = bottomListPadding,
                            onLoginClick = onOpenSpotifySettings,
                            onTrackClick = { song, list -> viewModel.playOnlineSongWithAd(context, song, list) },
                            onTrackMoreClick = onSongMoreClick,
                            onCardClick = onOpenSpotifyCard,
                            onCardLongClick = onLongClickSpotifyCard,
                        )
                    } else {
                        if (isLocalPendingRender) {
                            LytrixSongListShimmer()
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottomListPadding)) {
                                if (globalSearchSource == "JioSaavn") {
                                    itemsWithBanner(localJioResults, "search") { song ->
                                        PremiumOnlineSongItem(song = song, onBgColor = onBgColor, cardBgColor = cardBgColor, onClick = { viewModel.playOnlineSongWithAd(context, song, localJioResults) }, onMoreClick = { onSongMoreClick(song) })
                                    }
                                } else {
                                    itemsWithBanner(localPodcastResults, "search") { ep ->
                                        val isAbSearch = globalSearchSource == "Audiobooks"
                                        val epId = ep.id.orEmpty()
                                        var isEpLiked by remember(epId, isAbSearch) {
                                            mutableStateOf(
                                                if (epId.isBlank()) false
                                                else {
                                                    val pName = if (isAbSearch) "online_liked_audiobooks" else "online_liked_podcasts"
                                                    context.getSharedPreferences(pName, Context.MODE_PRIVATE)
                                                        .getStringSet("liked_ids", emptySet())?.contains(epId) == true
                                                }
                                            )
                                        }
                                        PodcastEpisodeItem(
                                            episode = ep,
                                            isLiked = isEpLiked,
                                            isDownloadedView = false,
                                            onBgColor = onBgColor,
                                            cardBgColor = cardBgColor,
                                            onClick = {
                                                if (isAbSearch) viewModel.playAudiobookWithAd(context, ep, localPodcastResults)
                                                else viewModel.playPodcastWithAd(context, ep, localPodcastResults)
                                            },
                                            onLikeClick = {
                                                if (isAbSearch) toggleAudiobookFavorite(context, ep)
                                                else togglePodcastFavorite(context, ep)
                                                isEpLiked = !isEpLiked
                                            },
                                            onDownloadClick = {
                                                if (isAbSearch) downloadAudiobookSecurely(context, ep)
                                                else downloadPodcastSecurely(context, ep)
                                            }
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
}

@Composable

private fun VerticalYtSongListSection(
    title: String,
    tracks: List<PlayerViewModel.YtMusicTrack>,
    viewModel: PlayerViewModel,
    onBgColor: Color,
    context: Context,
    subtitle: String? = null,
    iconUrl: String? = null,
    artistId: String? = null,
    onNavigateToArtist: (String) -> Unit = {},
    onMoreClick: (PlayerViewModel.YtMusicTrack) -> Unit
) {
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
                    Text(text = subtitle, color = onBgColor.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp))
                }
                Text(text = title, color = onBgColor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(8.dp))
            androidx.compose.material3.OutlinedButton(
                onClick = { 
                    if (tracks.isNotEmpty()) {
                        viewModel.playLytrixPlaylistWithAd(tracks, 0, context)
                    }
                },
                border = androidx.compose.foundation.BorderStroke(1.dp, onBgColor.copy(alpha = 0.5f)),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
            ) {
                Text(text = "Play all", color = onBgColor, fontSize = 12.sp)
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(tracks.chunked(4), key = { chunk -> chunk.joinToString(",") { it.id } }) { chunk ->
                Column(modifier = Modifier.animateItem().width(320.dp)) {
                    chunk.forEach { track ->
                        SearchSongListItem(
                            title = track.title,
                            artist = track.artist,
                            playCount = track.playCount,
                            thumbnailUrl = track.thumbnailUrl ?: "",
                            trackId = track.id,
                            explicit = track.explicit,
                            viewModel = viewModel,
                            onClick = {
                                viewModel.playLytrixPlaylistWithAd(tracks, tracks.indexOf(track).takeIf { it >= 0 } ?: 0, context)
                            },
                            onMoreClick = { onMoreClick(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable

private fun SearchSongListItem(
    title: String,
    artist: String,
    playCount: String,
    thumbnailUrl: String,
    isCircleShape: Boolean = false,
    trackId: String = "",
    explicit: Boolean = false,
    showMoreButton: Boolean = true,
    viewModel: PlayerViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val subtitleText = if (playCount.isNotBlank()) "$artist • $playCount" else artist
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .bouncePress()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val curPlayingSong = viewModel.currentSong.collectAsState().value
        val isCurPlaying = viewModel.isPlaying.collectAsState().value
        val videoIdFromThumb = if (thumbnailUrl.contains("ytimg.com/vi/")) {
            thumbnailUrl.substringAfter("vi/").substringBefore("/")
        } else ""
        val isThisSongActive = curPlayingSong != null && (
            (trackId.isNotBlank() && (
                curPlayingSong.originalId == trackId ||
                curPlayingSong.id.toString() == trackId ||
                curPlayingSong.uriString.contains(trackId)
            )) ||
            (videoIdFromThumb.isNotBlank() && (
                curPlayingSong.originalId == videoIdFromThumb ||
                curPlayingSong.uriString.contains(videoIdFromThumb)
            )) ||
            (trackId.isBlank() && curPlayingSong.title.equals(title, ignoreCase = true) && (
                artist.isBlank() || curPlayingSong.artist.isBlank() ||
                curPlayingSong.artist.equals(artist, ignoreCase = true)
            ))
        )
        val thumbContext = LocalContext.current
        val thumbRequest = remember(thumbnailUrl) {
            coil.request.ImageRequest.Builder(thumbContext)
                .data(thumbnailUrl)
                .size(226)
                .crossfade(true)
                .build()
        }
        Box(modifier = Modifier.size(52.dp).clip(if (isCircleShape) CircleShape else RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            AsyncImage(model = thumbRequest, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (isThisSongActive) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    LytrixEqualizerWaves(isPlaying = isCurPlaying, barColor = Color.White, maxHeight = 16.dp, barWidth = 3.dp, spacing = 2.dp)
                }
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (explicit) {
                    LytrixExplicitBadge(tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(text = subtitleText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (showMoreButton) {
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private enum class YtTrackKind {
    SONG_OR_VIDEO,
    EPISODE,
    PODCAST,
    ALBUM,
    ARTIST_OR_PROFILE,
    PLAYLIST
}

private fun classifyYtTrack(track: PlayerViewModel.YtMusicTrack): YtTrackKind {
    val type = track.itemType.trim()
    if (type.equals("Episode", ignoreCase = true)) return YtTrackKind.EPISODE
    if (type.equals("Podcast", ignoreCase = true)) return YtTrackKind.PODCAST
    if (type.equals("Album", ignoreCase = true)) return YtTrackKind.ALBUM
    if (type.equals("Artist", ignoreCase = true) || type.equals("Profile", ignoreCase = true)) {
        return YtTrackKind.ARTIST_OR_PROFILE
    }
    if (type.equals("Playlist", ignoreCase = true)) return YtTrackKind.PLAYLIST
    if (type.equals("Song", ignoreCase = true) || type.equals("Video", ignoreCase = true)) {
        return YtTrackKind.SONG_OR_VIDEO
    }

    return when {
        track.id.startsWith("MPSP") || track.artist.startsWith("Podcast", ignoreCase = true) -> YtTrackKind.PODCAST
        track.artist.contains("Album", ignoreCase = true) -> YtTrackKind.ALBUM
        track.artist.contains("Artist", ignoreCase = true) || track.artist.contains("Profile", ignoreCase = true) -> YtTrackKind.ARTIST_OR_PROFILE
        track.artist.contains("Playlist", ignoreCase = true) || track.artist.contains("Station", ignoreCase = true) -> YtTrackKind.PLAYLIST
        else -> YtTrackKind.SONG_OR_VIDEO
    }
}

private fun filterQueueableYtSongs(tracks: List<PlayerViewModel.YtMusicTrack>): List<PlayerViewModel.YtMusicTrack> {
    return tracks
        .filter {
            val kind = classifyYtTrack(it)
            it.id.isNotBlank() && (kind == YtTrackKind.SONG_OR_VIDEO || kind == YtTrackKind.EPISODE)
        }
        .distinctBy { it.id }
}

private fun handleSearchYtTrackClick(
    track: PlayerViewModel.YtMusicTrack,
    queueCandidates: List<PlayerViewModel.YtMusicTrack>,
    viewModel: PlayerViewModel,
    context: Context,
    onNavigateToArtist: (String) -> Unit
) {
    when (val kind = classifyYtTrack(track)) {
        YtTrackKind.ARTIST_OR_PROFILE -> {
            onNavigateToArtist(track.id)
        }
        YtTrackKind.ALBUM, YtTrackKind.PODCAST, YtTrackKind.PLAYLIST -> {
            com.musicplayer.lytrix.ui.globalActiveYtCover = track.thumbnailUrl ?: ""
            val type = when (kind) {
                YtTrackKind.ALBUM -> "Album"
                YtTrackKind.PODCAST -> "Podcast"
                else -> "Playlist"
            }
            viewModel.loadYtPlaylistDetails(track.id, type, track.title)
        }
        YtTrackKind.EPISODE, YtTrackKind.SONG_OR_VIDEO -> {
            val songsOnly = filterQueueableYtSongs(queueCandidates)
            val safeIndex = songsOnly.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: 0
            viewModel.playLytrixPlaylistWithAd(
                songsOnly.ifEmpty { listOf(track) },
                safeIndex,
                context,
                albumTitle = "YouTube Music"
            )
        }
    }
}

@Composable
private fun SearchHorizontalSection(
    title: String,
    tracks: List<PlayerViewModel.YtMusicTrack>,
    viewModel: PlayerViewModel,
    onNavigateToArtist: (String) -> Unit,
    onSongMoreClick: (JioSaavnSong) -> Unit,
    onPlaylistMoreClick: (PlayerViewModel.YtMusicTrack) -> Unit,
    queueTracksOverride: List<PlayerViewModel.YtMusicTrack>? = null
) {
    val context = LocalContext.current
    val sectionQueue = remember(tracks, queueTracksOverride) {
        queueTracksOverride ?: filterQueueableYtSongs(tracks)
    }
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(text = title, color = MaterialTheme.colorScheme.onBackground, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(tracks) { track ->
                val kind = classifyYtTrack(track)
                val isArtist = kind == YtTrackKind.ARTIST_OR_PROFILE
                val isPlaylistOrAlbum = kind != YtTrackKind.SONG_OR_VIDEO && kind != YtTrackKind.EPISODE
                val curPlayingSong = viewModel.currentSong.collectAsState().value
                val isCurPlaying = viewModel.isPlaying.collectAsState().value
                val isThisSongActive = !isPlaylistOrAlbum && curPlayingSong != null && (
                    (track.id.isNotBlank() && (
                        curPlayingSong.originalId == track.id ||
                        curPlayingSong.id.toString() == track.id ||
                        curPlayingSong.uriString.contains(track.id)
                    )) ||
                    (curPlayingSong.title.equals(track.title, ignoreCase = true) && curPlayingSong.artist.equals(track.artist, ignoreCase = true))
                )
                val subtitleText = if (track.playCount.isNotBlank()) "${track.artist} • ${track.playCount}" else track.artist
                Column(modifier = Modifier.width(135.dp)) {
                    Box(modifier = Modifier.size(135.dp).clip(if (isArtist) CircleShape else RoundedCornerShape(12.dp)).combinedClickable(
                        onClick = {
                            handleSearchYtTrackClick(
                                track = track,
                                queueCandidates = sectionQueue,
                                viewModel = viewModel,
                                context = context,
                                onNavigateToArtist = onNavigateToArtist
                            )
                        },
                        onLongClick = {
                            if (isPlaylistOrAlbum) {
                                onPlaylistMoreClick(track)
                            } else if (!isArtist) {
                                val albumTag = if (kind == YtTrackKind.EPISODE) "Podcast" else null
                                onSongMoreClick(JioSaavnSong(id = track.id, name = track.title, artist = track.artist, imageUrl = track.thumbnailUrl ?: "", downloadUrl = "", albumName = albumTag))
                            }
                        }
                    )) {
                        val cardThumbRequest = remember(track.thumbnailUrl) {
                            coil.request.ImageRequest.Builder(context)
                                .data(track.thumbnailUrl)
                                .size(544)
                                .crossfade(true)
                                .build()
                        }
                        AsyncImage(model = cardThumbRequest, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        if (isThisSongActive) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                LytrixEqualizerWaves(isPlaying = isCurPlaying, barColor = Color.White, maxHeight = 24.dp, barWidth = 4.dp, spacing = 3.dp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = track.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = subtitleText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable

internal fun MixesSection(items: List<PlayerViewModel.YtMusicTrack>, viewModel: PlayerViewModel, onBgColor: Color) {
    val context = LocalContext.current
    val prefsManager = remember { YoutubePreferencesManager(context) }
    val accountName by prefsManager.accountName.collectAsState(initial = "")
    val accountAvatarUrl by prefsManager.accountAvatarUrl.collectAsState(initial = "")
    val initial = if (accountName.isNotBlank()) accountName.take(1).uppercase() else "U"
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1976D2)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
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
            Column {
                Text(text = "Mixes", color = Color.Gray, fontSize = 12.sp)
                Text(text = "Your Liked Music", color = onBgColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(items) { item ->
                Column(
                    modifier = Modifier.width(135.dp).clickable {
                        viewModel.ytPlaylistType.value = "Playlist"
                        viewModel.loadYtPlaylistDetails(item.id, "Playlist", item.title)
                    }
                ) {
                    Box(modifier = Modifier.size(135.dp).clip(RoundedCornerShape(12.dp))) {
                        coil.compose.AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = item.title, color = onBgColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = item.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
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
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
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

private fun YtSongMenuBody(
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
    onNotInterested: () -> Unit = {},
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
        if (showPinToSpeedDial || showNotInterested) {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                if (showPinToSpeedDial) {
                    LytrixBottomSheetListItem(
                        icon = if (isPinnedToSpeedDial) Icons.Default.Close else Icons.Default.PushPin,
                        text = if (isPinnedToSpeedDial) "Unpin from Speed Dial" else "Pin to Speed Dial",
                        onClick = onPinToSpeedDial
                    )
                }
                if (showNotInterested) {
                    LytrixBottomSheetListItem(
                        icon = Icons.Default.Block,
                        text = "Not interested",
                        onClick = onNotInterested
                    )
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)

@Composable

private fun YtSongDetailsSheet(song: JioSaavnSong, onDismiss: () -> Unit) {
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
