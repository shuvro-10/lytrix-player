package com.musicplayer.lytrix.ui

import com.musicplayer.lytrix.ui.display.supportedRefreshRatesLabel
import com.musicplayer.lytrix.ui.screens.rewards.ReferralScreen
import com.musicplayer.lytrix.ui.screens.rewards.ShopScreen
import com.musicplayer.lytrix.ui.screens.settings.HiddenFilesScreen
import com.musicplayer.lytrix.ui.screens.settings.OnlineSettingsScreen
import com.musicplayer.lytrix.ui.screens.settings.OnlineSettingsSubPage
import com.musicplayer.lytrix.ui.screens.settings.SearchableLocalePickerDialog
import com.musicplayer.lytrix.ui.screens.trash.TrashScreen

import com.musicplayer.lytrix.backup.BackupSyncState
import com.musicplayer.lytrix.backup.CloudMergeConflict
import com.musicplayer.lytrix.utils.AnalyticsManager
import com.musicplayer.lytrix.data.preferences.DataStoreManager
import com.musicplayer.lytrix.data.preferences.dataStore
import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager
import com.musicplayer.lytrix.utils.getString

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.ui.screens.settings.ExpressiveSwitch
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreen
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreenGroup
import com.musicplayer.lytrix.ui.screens.settings.SettingsSubScreenItem
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import compose.icons.TablerIcons
import compose.icons.tablericons.*
import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.*
import androidx.compose.foundation.border
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import android.util.Log
import kotlinx.coroutines.tasks.await
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.Icons
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import com.musicplayer.lytrix.BuildConfig
import com.musicplayer.lytrix.ui.screens.settings.StorageSettingsScreen
import com.musicplayer.lytrix.ui.screens.settings.UpdatesScreen
import com.musicplayer.lytrix.ui.screens.settings.UpdateDetailsScreen

enum class LayoutMode { LIST, GRID_2, GRID_3 }

@Composable
fun SettingsNavGraph(
    playerViewModel: PlayerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToOnlineSettings: () -> Unit = {},
    onNavigateToLogin: () -> Unit = {},
    onNavigateToSwitchChannel: () -> Unit = {},
    onNavigateToAiSettings: () -> Unit = {},
    onNavigateToPrivacySettings: () -> Unit = {},
    onNavigateToBlockedArtists: () -> Unit = onNavigateToPrivacySettings,
    onNavigateToNotInterested: () -> Unit = onNavigateToPrivacySettings,
    onNavigateToSpotifyLogin: () -> Unit = {},
    onNavigateToArtworkSettings: () -> Unit = {},
    onOpenSleepTimer: () -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(
        factory = ViewModelProvider.AndroidViewModelFactory.getInstance(context.applicationContext as Application)
    )

    NavHost(navController = navController, startDestination = "settings_main") {
        composable("settings_main") {
            SettingsMainScreen(
                navController = navController,
                viewModel = viewModel,
                playerViewModel = playerViewModel,
                onNavigateBack = onNavigateBack,
                onNavigateToOnlineSettings = onNavigateToOnlineSettings,
                onNavigateToAiSettings = onNavigateToAiSettings,
                onNavigateToPrivacySettings = onNavigateToPrivacySettings,
                onNavigateToBlockedArtists = onNavigateToBlockedArtists,
                onNavigateToNotInterested = onNavigateToNotInterested,
                onNavigateToArtworkSettings = onNavigateToArtworkSettings,
                onOpenSleepTimer = onOpenSleepTimer
            )
        }
        composable("settings_youtube") {
            OnlineSettingsScreen(
                initialSubPage = OnlineSettingsSubPage.YOUTUBE,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLogin = onNavigateToLogin,
                onNavigateToAiSettings = onNavigateToAiSettings,
                onNavigateToPrivacySettings = onNavigateToPrivacySettings,
                onNavigateToSpotifyLogin = onNavigateToSpotifyLogin,
                onNavigateToArtworkSettings = onNavigateToArtworkSettings,
                onSwitchChannel = onNavigateToSwitchChannel,
            )
        }
        composable("settings_spotify") {
            OnlineSettingsScreen(
                initialSubPage = OnlineSettingsSubPage.SPOTIFY,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLogin = onNavigateToLogin,
                onNavigateToAiSettings = onNavigateToAiSettings,
                onNavigateToPrivacySettings = onNavigateToPrivacySettings,
                onNavigateToSpotifyLogin = onNavigateToSpotifyLogin,
                onNavigateToArtworkSettings = onNavigateToArtworkSettings,
            )
        }
        composable("settings_streaming") {
            OnlineSettingsScreen(
                initialSubPage = OnlineSettingsSubPage.STREAMING,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLogin = onNavigateToLogin,
                onNavigateToAiSettings = onNavigateToAiSettings,
                onNavigateToPrivacySettings = onNavigateToPrivacySettings,
                onNavigateToSpotifyLogin = onNavigateToSpotifyLogin,
                onNavigateToArtworkSettings = onNavigateToArtworkSettings,
            )
        }
        composable("settings_releases_downloads") {
            OnlineSettingsScreen(
                initialSubPage = OnlineSettingsSubPage.RELEASES_DOWNLOADS,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLogin = onNavigateToLogin,
                onNavigateToAiSettings = onNavigateToAiSettings,
                onNavigateToPrivacySettings = onNavigateToPrivacySettings,
                onNavigateToSpotifyLogin = onNavigateToSpotifyLogin,
                onNavigateToArtworkSettings = onNavigateToArtworkSettings,
            )
        }
        composable("settings_customize_home") {
            OnlineSettingsScreen(
                initialSubPage = OnlineSettingsSubPage.CUSTOMIZE_HOME,
                playerViewModel = playerViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLogin = onNavigateToLogin,
                onNavigateToAiSettings = onNavigateToAiSettings,
                onNavigateToPrivacySettings = onNavigateToPrivacySettings,
                onNavigateToSpotifyLogin = onNavigateToSpotifyLogin,
                onNavigateToArtworkSettings = onNavigateToArtworkSettings,
            )
        }
        composable("settings_lyrics") {
            com.musicplayer.lytrix.ui.screens.settings.LyricsSettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToAiSettings = onNavigateToAiSettings,
                playerViewModel = playerViewModel,
            )
        }
        composable("settings_appearance") {
            com.musicplayer.lytrix.ui.screens.settings.AppearanceSettingsScreen(
                viewModel = viewModel,
                playerViewModel = playerViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToMiniPlayer = { navController.navigate("settings_mini_player") },
                onNavigateToVideoScenes = { navController.navigate("settings_theme_scenes") },
                onNavigateToFloatingPlayer = { navController.navigate("settings_theme_floating") },
                onNavigateToSurfaceEffects = { navController.navigate("settings_surface_effects") },
                onNavigateToWinterEvent = { navController.navigate("settings_winter_frost_event") },
            )
        }
        composable("settings_mini_player") {
            com.musicplayer.lytrix.ui.screens.settings.MiniPlayerSettingsScreen(
                viewModel = viewModel,
                playerViewModel = playerViewModel,
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable("settings_theme") {
            com.musicplayer.lytrix.ui.screens.settings.AppearanceSettingsScreen(
                viewModel = viewModel,
                playerViewModel = playerViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToMiniPlayer = { navController.navigate("settings_mini_player") },
                onNavigateToVideoScenes = { navController.navigate("settings_theme_scenes") },
                onNavigateToFloatingPlayer = { navController.navigate("settings_theme_floating") },
                onNavigateToSurfaceEffects = { navController.navigate("settings_surface_effects") },
                onNavigateToWinterEvent = { navController.navigate("settings_winter_frost_event") },
            )
        }
        composable("settings_surface_effects") {
            com.musicplayer.lytrix.ui.screens.settings.SurfaceEffectsScreen(
                playerViewModel = playerViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToWinterEvent = { navController.navigate("settings_winter_frost_event") },
            )
        }
        composable("settings_theme_scenes") {
            com.musicplayer.lytrix.ui.screens.settings.ScenesAndFloatingScreen(
                viewModel = viewModel,
                playerViewModel = playerViewModel,
                onNavigateBack = { navController.popBackStack() },
                initialTab = 0,
            )
        }
        composable("settings_theme_floating") {
            com.musicplayer.lytrix.ui.screens.settings.ScenesAndFloatingScreen(
                viewModel = viewModel,
                playerViewModel = playerViewModel,
                onNavigateBack = { navController.popBackStack() },
                initialTab = 1,
            )
        }
        composable("settings_winter_frost_event") {
            com.musicplayer.lytrix.ui.screens.settings.SeasonalEventScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable("settings_language") {
            LanguageScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("settings_content_locale") {
            ContentRegionSettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                playerViewModel = playerViewModel,
            )
        }
        composable("settings_playtime") {
            PlaytimeScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("settings_hidden") {
            HiddenFilesScreen(
                viewModel = playerViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("settings_trash") {
            TrashScreen(
                onBack = { navController.popBackStack() },
                accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
            )
        }
        composable("settings_backup") {
            BackupRestoreScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("settings_shop") {
            ShopScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable("settings_referral") {
            ReferralScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable("settings_preference") {
            PreferenceScreen(
                onNavigateBack = { navController.popBackStack() },
                playerViewModel = playerViewModel
            )
        }
        composable("settings_storage") {
            StorageSettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("settings_android_auto") {
            com.musicplayer.lytrix.ui.screens.settings.AndroidAutoSettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("settings_about") {
            AboutScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToUpdates = { navController.navigate("settings_updates") }
            )
        }
        composable("settings_feedback") {
            FeedbackScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToFaq = { navController.navigate("settings_faq") },
                onNavigateToHistory = { navController.navigate("settings_feedback_history") }
            )
        }
        composable("settings_feedback_history") {
            FeedbackHistoryScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("settings_faq") {
            FaqScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("settings_updates") {
            UpdatesScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenDetails = { navController.navigate("settings_update_details") }
            )
        }
        composable("settings_update_details") {
            UpdateDetailsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMainScreen(
    navController: NavController,
    viewModel: SettingsViewModel,
    playerViewModel: PlayerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToOnlineSettings: () -> Unit = {},
    onNavigateToAiSettings: () -> Unit = {},
    onNavigateToPrivacySettings: () -> Unit = {},
    onNavigateToBlockedArtists: () -> Unit = onNavigateToPrivacySettings,
    onNavigateToNotInterested: () -> Unit = onNavigateToPrivacySettings,
    onNavigateToArtworkSettings: () -> Unit = {},
    onOpenSleepTimer: () -> Unit
) {
    BackHandler { onNavigateBack() }

    LaunchedEffect(Unit) {
        com.musicplayer.lytrix.utils.AnalyticsManager.logScreenView("Settings_Screen")
    }

    val themeMode by viewModel.appThemeMode.collectAsState()
    val languageCode by viewModel.languageCode.collectAsState()
    val sleepTimer by playerViewModel.currentSleepTimerMinutes.collectAsState()

    val langDisplay = when(languageCode) {
        "bn" -> "à¦¬à¦¾à¦‚à¦²à¦¾ (Bengali)"
        "hi" -> "à¤¹à¤¿à¤‚à¤¦à¥€ (Hindi)"
        else -> "English"
    }
    val sleepDisplay = if (sleepTimer > 0) "$sleepTimer mins" else "Off"

    val context = LocalContext.current
    val activity = context as? android.app.Activity
    var showPremiumDialog by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val dataStoreManager = remember { DataStoreManager(context) }
    val isPremiumActive by dataStoreManager.isPremiumFlow.collectAsState(initial = false)
    val expiryTime by dataStoreManager.subscriptionExpiryFlow.collectAsState(initial = 0L)
    val eventState by com.musicplayer.lytrix.ui.theme.SeasonalEventManager.state.collectAsState()

    DisposableEffect(Unit) {
        val detach = attachPremiumListener(context)
        onDispose { detach() }
    }
    LaunchedEffect(Unit) {
        performSilentSync(context)
        com.musicplayer.lytrix.ui.theme.SeasonalEventManager.ensureLoaded(context)
    }

    val premiumStatus = remember(isPremiumActive, expiryTime) {
        val currentTime = System.currentTimeMillis()
        val isPermFromPrefs = context.getSharedPreferences("premium_prefs", Context.MODE_PRIVATE).getBoolean("is_permanent", false)
        if (isPremiumActive || isPermFromPrefs) {
            val isPremPerm = expiryTime == Long.MAX_VALUE || isPermFromPrefs
            if (isPremPerm) {
                "Lifetime 👑"
            } else if (expiryTime > currentTime) {
                val premiumDays = kotlin.math.ceil((expiryTime - currentTime).toDouble() / (1000L * 60 * 60 * 24)).toInt().coerceAtLeast(1)
                "$premiumDays Days Left"
            } else {
                "Not Active"
            }
        } else {
            "Not Active"
        }
    }
    val bgColor = MaterialTheme.colorScheme.surface
    val isPremiumUser = isPremiumActive && (expiryTime == Long.MAX_VALUE || expiryTime > System.currentTimeMillis())

    var searchQuery by remember { mutableStateOf("") }

    // Live status for unified online integrations & streaming toggles
    val ytPrefManager = remember { YoutubePreferencesManager(context) }
    val ytCookieState by ytPrefManager.cookie.collectAsState(initial = "")
    val ytAccountNameState by ytPrefManager.accountName.collectAsState(initial = "")
    val isYtLoggedIn = remember(ytCookieState) {
        ytCookieState.isNotBlank() && "SAPISID" in com.musicplayer.lytrix.innertube.utils.parseCookieString(ytCookieState)
    }

    val spotifyPrefManager = remember { com.musicplayer.lytrix.spotify.SpotifyPreferencesManager.getInstance(context) }
    val isSpotifyLoggedIn by spotifyPrefManager.isLoggedIn.collectAsState(initial = false)
    val isSpotifyUseEnabled by spotifyPrefManager.useSpotify.collectAsState(initial = true)
    val spotifyAccountName by spotifyPrefManager.accountName.collectAsState(initial = "")

    val onlineAppPrefs = remember { context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE) }
    val downloadPrefs = remember { context.getSharedPreferences("download_settings", Context.MODE_PRIVATE) }
    var onlinePrefTick by remember { mutableIntStateOf(0) }
    DisposableEffect(onlineAppPrefs, downloadPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            onlinePrefTick++
        }
        onlineAppPrefs.registerOnSharedPreferenceChangeListener(listener)
        downloadPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            onlineAppPrefs.unregisterOnSharedPreferenceChangeListener(listener)
            downloadPrefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val streamingSummary = remember(onlinePrefTick) {
        buildList {
            if (onlineAppPrefs.getBoolean("preload_next_stream", true)) add("Preloader On")
            if (onlineAppPrefs.getBoolean("video_background_preload", true)) add("Video Buffer")
            if (onlineAppPrefs.getBoolean("sponsorblock_enabled", false)) add("SponsorBlock")
        }.joinToString(" • ").ifEmpty { "Preloading, Sticky Video & SponsorBlock" }
    }
    val alertsDownloadsSummary = remember(onlinePrefTick) {
        val alertsOn = com.musicplayer.lytrix.sync.NewReleaseChecker.isEnabled(context)
        val autoExportOn = downloadPrefs.getBoolean("auto_export_to_storage", false)
        buildList {
            add(if (alertsOn) "Release alerts on" else "Release alerts off")
            if (autoExportOn) add("Auto export MP3")
        }.joinToString(" • ")
    }

    val sections = remember(
        themeMode,
        premiumStatus,
        isPremiumUser,
        eventState,
        langDisplay,
        sleepDisplay,
        isYtLoggedIn,
        ytAccountNameState,
        isSpotifyLoggedIn,
        isSpotifyUseEnabled,
        spotifyAccountName,
        streamingSummary,
        alertsDownloadsSummary,
        onNavigateToArtworkSettings,
        onNavigateToAiSettings,
        onNavigateToPrivacySettings,
    ) {
        listOf(
            MetrolistSettingsSection(
                title = "Accounts & Sync",
                items = listOf(
                    MetrolistSettingsEntry(
                        icon = TablerIcons.BrandYoutube,
                        title = "YouTube Account",
                        subtitle = if (isYtLoggedIn) {
                            "${ytAccountNameState.ifBlank { "Signed in" }} • Sync & token"
                        } else {
                            "Login, paste cookie token & library sync"
                        },
                        keywords = "youtube account login token cookie sapisid logout sync more content",
                        tint = Color(0xFFFF4E45),
                        onClick = { navController.navigate("settings_youtube") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.BrandSpotify,
                        title = "Spotify Integration",
                        subtitle = if (isSpotifyLoggedIn) {
                            if (isSpotifyUseEnabled) {
                                "${spotifyAccountName.ifBlank { "Connected" }} • Lyrics & playlists"
                            } else {
                                "${spotifyAccountName.ifBlank { "Connected" }} • Paused"
                            }
                        } else {
                            "Connect for Spotify Lyrics, Canvas & Playlists"
                        },
                        keywords = "spotify login sp_dc lyrics canvas playlists connect",
                        tint = Color(0xFF1DB954),
                        onClick = { navController.navigate("settings_spotify") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.CloudUpload,
                        title = "Backup & restore",
                        subtitle = "Cloud sync & local export",
                        keywords = "backup restore export import cloud sync json",
                        onClick = { navController.navigate("settings_backup") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.ChartBar,
                        title = "Statistics",
                        subtitle = "Listening time, activity & Wrapped",
                        keywords = "stats statistics history playtime wrapped listening hours heatmap hourly receiptify",
                        onClick = { navController.navigate("settings_playtime") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.BuildingStore,
                        title = "Lytrix Rewards",
                        subtitle = "Coins & store",
                        keywords = "coins store rewards shop",
                        onClick = { navController.navigate("settings_shop") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Gift,
                        title = "Share For Premium",
                        subtitle = "Invite friends to unlock",
                        keywords = "referral invite share friends free premium",
                        onClick = { navController.navigate("settings_referral") },
                    ),
                ),
            ),
            MetrolistSettingsSection(
                title = "Personalization",
                items = listOf(
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Palette,
                        title = "Appearance",
                        subtitle = "$themeMode • Colors, MiniPlayer, Now Playing, scenes & effects",
                        keywords = "appearance theme mode dark light pure black amoled material you dynamic color palette miniplayer now playing seekbar thickness multiline swipe haptics app icon layout video scenes floating player custom wallpaper frosted ice snowfall surface effects",
                        onClick = { navController.navigate("settings_appearance") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Snowflake,
                        title = "Seasonal Events",
                        subtitle = if (eventState.isEnded()) {
                            "${eventState.eventTitle} • Ended"
                        } else {
                            "${eventState.eventTitle} • ${eventState.daysLeft()}d left • ${eventState.tokens} ❄️"
                        },
                        keywords = "winter frost event missions spin tokens metro train snow express frosted ice rewards",
                        tint = Color(0xFF38BDF8),
                        onClick = { navController.navigate("settings_winter_frost_event") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Photo,
                        title = "Artwork & Canvas",
                        subtitle = "Animated covers, Spotify Canvas & artist visuals",
                        keywords = "artwork canvas animated cover itunes spotify apple artist video",
                        onClick = onNavigateToArtworkSettings,
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Crown,
                        title = "Premium",
                        subtitle = premiumStatus,
                        keywords = "premium subscription pro unlock lossless",
                        tint = Color(0xFF03A9F4),
                        onClick = { showPremiumDialog = true },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.EyeOff,
                        title = "Hidden files",
                        subtitle = "Manage hidden tracks & folders",
                        keywords = "hidden files folders hide unhide",
                        onClick = { navController.navigate("settings_hidden") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Language,
                        title = "Language",
                        subtitle = langDisplay,
                        keywords = "language english bengali hindi bangla",
                        onClick = { navController.navigate("settings_language") },
                    ),
                ),
            ),
            MetrolistSettingsSection(
                title = "Streaming & Online",
                items = listOf(
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Bolt,
                        title = "Streaming & SponsorBlock",
                        subtitle = streamingSummary,
                        keywords = "next stream preloader video buffer preload sticky video sponsorblock auto skip intro outro toast categories",
                        onClick = { navController.navigate("settings_streaming") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Bell,
                        title = "Releases & Auto-Export",
                        subtitle = alertsDownloadsSummary,
                        keywords = "release alerts subscribed artists feed auto export mp3 id3",
                        onClick = { navController.navigate("settings_releases_downloads") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Home,
                        title = "Customize Home & Explore",
                        subtitle = "Show/hide sections & reorder Speed dial",
                        keywords = "customize home explore sections hide show speed dial reorder atmosphere mixes community online",
                        onClick = { navController.navigate("settings_customize_home") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Wand,
                        title = "Lyrics & Translation",
                        subtitle = "Display, romanization, providers & AI translation",
                        keywords = "lyrics translation ai gemini free language romanize font size align blur providers betterlyrics lrclib",
                        onClick = { navController.navigate("settings_lyrics") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Language,
                        title = "Content language & country",
                        subtitle = "Region for YouTube Music Home, Explore & Charts",
                        keywords = "content language country region locale gl hl youtube music charts",
                        onClick = { navController.navigate("settings_content_locale") },
                    ),
                ),
            ),
            MetrolistSettingsSection(
                title = "Playback, Storage & Privacy",
                items = listOf(
                    MetrolistSettingsEntry(
                        icon = TablerIcons.AdjustmentsHorizontal,
                        title = "Preferences",
                        subtitle = "Playback, equalizer, AOD & gestures",
                        keywords = "preferences equalizer crossfade gapless normalization skip silence aod sleep timer gestures background",
                        onClick = { navController.navigate("settings_preference") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Database,
                        title = "Storage",
                        subtitle = "Downloaded tracks, song, image & canvas cache",
                        keywords = "storage cache song image canvas artwork clear space limit downloads disable",
                        onClick = { navController.navigate("settings_storage") },
                    ),
                    MetrolistSettingsEntry(
                        icon = Icons.Rounded.DirectionsCar,
                        title = "Android Auto",
                        subtitle = "Pinned playlists, playback mode & voice search",
                        keywords = "android auto car driving pinned playlists quick add voice search assistant radio",
                        onClick = { navController.navigate("settings_android_auto") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Shield,
                        title = "Privacy",
                        subtitle = "Online & local history, not interested & diagnostics",
                        keywords = "privacy pause clear search listen video history online local not interested screenshot crash",
                        onClick = onNavigateToPrivacySettings,
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Trash,
                        title = "Recently deleted",
                        subtitle = "Restore deleted songs",
                        keywords = "trash deleted restore",
                        onClick = { navController.navigate("settings_trash") },
                    ),
                ),
            ),
            MetrolistSettingsSection(
                title = "About",
                items = listOf(
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Message,
                        title = "Feedback",
                        subtitle = "Report bugs or request features",
                        keywords = "feedback bug report faq support",
                        onClick = { navController.navigate("settings_feedback") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.Refresh,
                        title = "Updates",
                        subtitle = "v${BuildConfig.VERSION_NAME}",
                        keywords = "update version changelog check update",
                        onClick = { navController.navigate("settings_updates") },
                    ),
                    MetrolistSettingsEntry(
                        icon = TablerIcons.InfoCircle,
                        title = "About Lytrix Player",
                        subtitle = "v${BuildConfig.VERSION_NAME}",
                        keywords = "about version developer license",
                        onClick = { navController.navigate("settings_about") },
                    ),
                ),
            ),
        )
    }

    val deepIndex = remember(sections) {
        buildList {
            // Appearance & MiniPlayer inner settings
            add(MetrolistSettingsEntry(TablerIcons.PlayerPlay, "MiniPlayer Customization", "Appearance • Style, Song Gradient / Themed / Blur / Black & buttons", "miniplayer mini player style expressive modern classic themed gradient blurred artwork solid black cookie buttons reorder preview", onClick = { navController.navigate("settings_mini_player") }))
            add(MetrolistSettingsEntry(TablerIcons.Moon, "App Theme Mode & Pure Black (AMOLED)", "Appearance • System, Light, Dark & AMOLED Pure Black", "dark light system mode appearance pure black amoled oled", onClick = { navController.navigate("settings_appearance") }))
            add(MetrolistSettingsEntry(TablerIcons.ColorPicker, "Material You, Accent & Palette Style", "Appearance • Dynamic wallpaper color & tonal styles", "material you dynamic color accent palette style tonal vibrant expressive neutral monochrome", onClick = { navController.navigate("settings_appearance") }))
            add(MetrolistSettingsEntry(TablerIcons.LayoutGrid, "Library Grid & List View", "Appearance • List, 2-Column & 3-Column grid", "grid list view columns layout", onClick = { navController.navigate("settings_appearance") }))
            add(MetrolistSettingsEntry(TablerIcons.FileText, "Multiline Song Titles", "Appearance • Show up to 2 lines for long track names", "multiline song titles two lines wrap ellipsis", onClick = { navController.navigate("settings_appearance") }))
            add(MetrolistSettingsEntry(Icons.Rounded.TouchApp, "MiniPlayer Swipe & Haptics", "Appearance • Swipe sensitivity, track swipe & haptic feedback", "swipe sensitivity miniplayer gesture haptic feedback vibration", onClick = { navController.navigate("settings_appearance") }))
            add(MetrolistSettingsEntry(TablerIcons.Palette, "Now Playing design", "Appearance • Material 3, M3 Expressive, Apple Music & Cinema", "now playing style apple music cinema m3 expressive layout", onClick = { navController.navigate("settings_appearance") }))
            add(MetrolistSettingsEntry(TablerIcons.Wand, "Seekbar Style & Track Thickness", "Appearance • Classic, Wavy, Metro Train, Snow Express & thickness", "seekbar style metro train snow express wavy slider progress bar thickness", onClick = { navController.navigate("settings_appearance") }))
            add(MetrolistSettingsEntry(TablerIcons.Apps, "App Icon Style", "Appearance • Change launcher icon appearance", "app icon launcher logo style winter christmas classic", onClick = { navController.navigate("settings_appearance") }))

            // Themes & Effects inner settings (now inside Appearance)
            add(MetrolistSettingsEntry(TablerIcons.Wand, "Surface Effects (Frosted Ice & Snowfall)", "Appearance • Frosted Ice skaters & interactive touch-clear snowfall", "frosted ice skaters snowfall interactive snow bottom bar surface effects overlay search miniplayer tabs navbar", onClick = { navController.navigate("settings_surface_effects") }))
            add(MetrolistSettingsEntry(TablerIcons.Wand, "Winter Frost Event", "Seasonal Event • Missions, Lucky Spin, Exchange Shop & Vault", "winter frost event missions snowflake spin exchange vault ad", onClick = { navController.navigate("settings_winter_frost_event") }))
            add(MetrolistSettingsEntry(TablerIcons.Palette, "Video Scenes", "Appearance • Cyber City, Campside Rain, Snowy Home...", "video background scenes cyber city campside rain cat cartoon summer snowy", onClick = { navController.navigate("settings_theme_scenes") }))
            add(MetrolistSettingsEntry(TablerIcons.Wand, "Floating Player Themes", "Appearance • None (Classic), Cartoon, Ocean Wave, Neon Gradient", "floating player widget bubble mini cartoon ocean wave neon gradient classic theme", onClick = { navController.navigate("settings_theme_floating") }))
            add(MetrolistSettingsEntry(TablerIcons.Photo, "Custom Background Wallpaper", "Appearance • Pick gallery image as app backdrop", "custom wallpaper background photo image gallery", onClick = { navController.navigate("settings_appearance") }))

            // Statistics & Wrapped inner settings
            add(MetrolistSettingsEntry(TablerIcons.Star, "Lytrix Wrapped", "Statistics • Animated year-in-review story reel", "wrapped story rewind year review recap share", onClick = { navController.navigate("settings_playtime") }))
            add(MetrolistSettingsEntry(TablerIcons.FileText, "Listening Receipt (Receiptify)", "Statistics • Printable music receipt card", "receiptify receipt share stats", onClick = { navController.navigate("settings_playtime") }))
            add(MetrolistSettingsEntry(TablerIcons.ChartBar, "Overview, Heatmap & Hourly Stats", "Statistics • Total playtime, activity heatmap & hourly chart", "audio video weekly hours analytics playtime heatmap hourly", onClick = { navController.navigate("settings_playtime") }))

            // Preferences inner settings
            add(MetrolistSettingsEntry(TablerIcons.DeviceMobile, "Keep screen on", "Preferences • Stay on while on the player screen", "keep screen awake player", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Lock, "Lock screen playing", "Preferences • Show now playing on lock screen", "lock screen player notification", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Wand, "Next song track transition", "Preferences • Animated flower deck transition", "transition animation next song flower deck", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(Icons.Rounded.TouchApp, "Player gestures", "Preferences • Double tap cover to seek/play, swipe to skip", "gestures double tap swipe cover seek", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerPlay, "Continuous Background Play & Wake Lock", "Preferences • Prevent background interruption & task clear", "continuous background play battery optimization cpu awake stop music task clear play together", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Bolt, "Gapless Playback & Crossfade", "Preferences • Smooth transitions between tracks", "gapless playback crossfade fade duration", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.AdjustmentsHorizontal, "Parametric Equalizer & AutoEq", "Preferences • 10-band EQ & headphone profiles", "equalizer eq bass boost autoeq parametric audio", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Volume, "Target loudness level", "Preferences • Adjust volume normalization dB target", "target loudness level db normalization volume", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerTrackNext, "Skip silence", "Preferences • Trim silent passages & dead air", "skip silence dead air trim podcast", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerTrackNext, "Instant skip long silences", "Preferences • Jump directly over extended silent gaps", "instant skip long silences dead air", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Bolt, "Refresh rate", "Preferences • System, Maximum, 90, 120, 144Hz", "refresh rate hz 90 120 144 165 display smoothness", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerSkipForward, "Seek duration", "Preferences • Skip forward/back increment (5–30s)", "seek duration skip increment seconds 5 10 15 30", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerTrackNext, "Auto-skip on error", "Preferences • Skip broken tracks automatically", "auto skip next error playback fail", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Playlist, "Prevent duplicate songs in queue", "Preferences • Avoid duplicate entries when queueing", "prevent duplicate songs queue play next", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Headphones, "Resume on Bluetooth connect", "Preferences • Auto-resume when earbuds connect", "resume bluetooth connect headphones earbuds speaker", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Volume, "Pause when media is muted", "Preferences • Pause on zero volume & resume on unmute", "pause mute zero volume silent auto resume", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerPlay, "Play together with other apps", "Preferences • Allow audio mixing with other apps", "play together other apps audio focus mix", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerPause, "Stop music on task clear", "Preferences • Stop playback when swiping app away", "stop music task clear swipe close kill", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Bolt, "Keep CPU awake during playback", "Preferences • Hold wake lock to prevent stuttering", "keep cpu awake wake lock playback stutter", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerPause, "Keep paused on song change", "Preferences • Stay paused when skipping while paused", "keep paused song change skip", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Refresh, "Remember shuffle & repeat", "Preferences • Restore shuffle & repeat across restarts", "remember shuffle repeat persistent", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Clock, "Always-On Display (AOD) & Pocket Lock", "Preferences • AMOLED clock, burn-in pixel shift, proximity & quick tile", "aod always on display dream service screensaver pocket lock proximity pixel shift quick tile burn in", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Lock, "Pocket Touch Lock", "Preferences • Prevent accidental touches in pocket", "pocket touch lock proximity blackout unlock gesture", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.DeviceMobile, "System Screensaver (DreamService)", "Preferences • Use Lytrix AOD as system screensaver", "system screensaver dreamservice daydream aod", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Bell, "Music Alarm Clock", "Preferences • Wake up with your favorite song", "alarm clock wake music", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Users, "Artist Separators", "Preferences • Configure multi-artist split tokens", "artist separators split feat", onClick = { navController.navigate("settings_preference") }))
            add(MetrolistSettingsEntry(TablerIcons.Clock, "Sleep timer", "Player • Stop playback after a set duration", "sleep timer stop auto off minutes", onClick = onOpenSleepTimer))

            // Content Language, Country & Filtering
            add(MetrolistSettingsEntry(TablerIcons.Language, "Content language", "Content language & country • YouTube Music UI & feed language", "content language hl youtube music region locale", onClick = { navController.navigate("settings_content_locale") }))
            add(MetrolistSettingsEntry(TablerIcons.Home, "Content country", "Content language & country • YouTube Music region & charts", "content country gl youtube music region charts locale", onClick = { navController.navigate("settings_content_locale") }))
            add(MetrolistSettingsEntry(TablerIcons.EyeOff, "Hide explicit", "Content language & country • Hide explicit tracks from shelves & search", "hide explicit filter clean songs albums videos", onClick = { navController.navigate("settings_content_locale") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerSkipForward, "Hide short songs", "Content language & country • Filter out short clips & intros", "hide short songs filter clips intros duration", onClick = { navController.navigate("settings_content_locale") }))
            add(MetrolistSettingsEntry(TablerIcons.Clock, "Minimum song duration", "Content language & country • Minimum track length (15–180s)", "minimum song duration short seconds length filter", onClick = { navController.navigate("settings_content_locale") }))

            // Privacy inner items (Online + Local separated clearly)
            add(MetrolistSettingsEntry(TablerIcons.EyeOff, "Blocked artists", "Privacy • View, open & unblock blocked artists", "blocked artists block unblock hide artist filter", onClick = onNavigateToBlockedArtists))
            add(MetrolistSettingsEntry(TablerIcons.EyeOff, "Not interested songs", "Privacy • Manage hidden recommendations", "not interested hidden songs hide recommendations", onClick = onNavigateToNotInterested))
            add(MetrolistSettingsEntry(TablerIcons.PlayerPause, "Pause online listen history", "Privacy • Stop recording YouTube & online plays", "pause online listen history youtube jiosaavn", onClick = onNavigateToPrivacySettings))
            add(MetrolistSettingsEntry(TablerIcons.CloudUpload, "Queue YouTube history when offline", "Privacy • Sync YouTube listen history once back online", "queue youtube history offline sync listen", onClick = onNavigateToPrivacySettings))
            add(MetrolistSettingsEntry(TablerIcons.Clock, "History duration", "Privacy • Minimum playtime before counting history (5–60s)", "history duration seconds threshold playtime count", onClick = onNavigateToPrivacySettings))
            add(MetrolistSettingsEntry(TablerIcons.Trash, "Clear online listen history", "Privacy • Delete saved online playback history", "clear online listen history delete youtube jiosaavn", onClick = onNavigateToPrivacySettings))
            add(MetrolistSettingsEntry(TablerIcons.Search, "Pause online search history", "Privacy • Stop saving music search queries", "pause online search history query", onClick = onNavigateToPrivacySettings))
            add(MetrolistSettingsEntry(TablerIcons.EyeOff, "Hide recent searches", "Privacy • Hide recent searches UI without deleting", "hide recent searches history search ui", onClick = onNavigateToPrivacySettings))
            add(MetrolistSettingsEntry(TablerIcons.Trash, "Clear online search history", "Privacy • Delete saved search queries", "clear online search history delete query", onClick = onNavigateToPrivacySettings))
            add(MetrolistSettingsEntry(TablerIcons.History, "Pause & Clear Local Listen History", "Privacy • Separate controls for local device songs", "pause clear local offline listen history device recently most played", onClick = onNavigateToPrivacySettings))
            add(MetrolistSettingsEntry(TablerIcons.Video, "Local Video Playback History", "Privacy • Keep track of recently watched device videos", "local video playback history videos tab", onClick = onNavigateToPrivacySettings))
            add(MetrolistSettingsEntry(TablerIcons.Shield, "Disable Screenshot & Crash Reporting", "Privacy • Screen security & anonymous crash reports", "disable screenshot secure flag crash reporting diagnostics", onClick = onNavigateToPrivacySettings))

            // Streaming, Online & Storage inner items
            add(MetrolistSettingsEntry(Icons.Rounded.DirectionsCar, "Android Auto Driving Playlists & Voice Search", "Android Auto • Quick add playlist, pinned playlists & song mode", "android auto car driving pinned playlists quick add voice search conflict song playback mode", onClick = { navController.navigate("settings_android_auto") }))
            add(MetrolistSettingsEntry(TablerIcons.Login, "YouTube Login & Cookie Token", "YouTube Account • Sign in or edit SAPISID token", "youtube login cookie sapisid token", onClick = { navController.navigate("settings_youtube") }))
            add(MetrolistSettingsEntry(TablerIcons.Users, "Switch YouTube channel", "YouTube Account • Choose active brand or personal channel", "switch youtube channel brand account", onClick = { navController.navigate("settings_youtube") }))
            add(MetrolistSettingsEntry(TablerIcons.Refresh, "More content & Auto-sync", "YouTube Account • Personalized browse & library sync", "more content auto sync youtube", onClick = { navController.navigate("settings_youtube") }))
            add(MetrolistSettingsEntry(TablerIcons.Refresh, "Sync now", "YouTube Account • Manually sync library with YouTube", "sync now youtube library refresh", onClick = { navController.navigate("settings_youtube") }))
            add(MetrolistSettingsEntry(TablerIcons.CloudUpload, "Upload pre-login saves to YouTube", "YouTube Account • Push local likes & saves to YouTube", "upload pre login saves youtube migrate", onClick = { navController.navigate("settings_youtube") }))
            add(MetrolistSettingsEntry(TablerIcons.Music, "Enable Spotify Lyrics & Playlists", "Spotify Integration • Synced lyrics & Discover playlists", "spotify lyrics playlists discover sp_dc", onClick = { navController.navigate("settings_spotify") }))
            add(MetrolistSettingsEntry(TablerIcons.Home, "Show Spotify in Library & Explore", "Spotify Integration • Toggle Spotify tabs & row order", "show spotify library explore order rows android auto", onClick = { navController.navigate("settings_spotify") }))
            add(MetrolistSettingsEntry(TablerIcons.Heart, "Like on Spotify & Sync Likes", "Spotify Integration • Mirror likes & transfer between Spotify & YouTube", "like on spotify bring transfer send likes youtube music report", onClick = { navController.navigate("settings_spotify") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerSkipForward, "Next Stream Preloader", "Streaming & SponsorBlock • Pre-resolve upcoming tracks", "preloader next stream gapless youtube", onClick = { navController.navigate("settings_streaming") }))
            add(MetrolistSettingsEntry(TablerIcons.Video, "Smart Video Pre-loading & Sticky Video Mode", "Streaming & SponsorBlock • Background video buffer & sticky video", "smart video preload buffer sticky video mode keep video across tracks", onClick = { navController.navigate("settings_streaming") }))
            add(MetrolistSettingsEntry(TablerIcons.Cut, "SponsorBlock Auto-Skip & Categories", "Streaming & SponsorBlock • Auto-skip sponsors, intros, outros & toast", "sponsorblock skip intro outro segments category toast", onClick = { navController.navigate("settings_streaming") }))
            add(MetrolistSettingsEntry(TablerIcons.BellRinging, "Artist New Release Alerts & Feed", "Releases & Auto-Export • Notify when subscribed artists drop music", "release alerts notification subscribe artist feed", onClick = { navController.navigate("settings_releases_downloads") }))
            add(MetrolistSettingsEntry(TablerIcons.Download, "Auto Export to Music/Lytrix", "Releases & Auto-Export • Save ID3-tagged MP3 automatically", "download export id3 mp3 auto storage", onClick = { navController.navigate("settings_releases_downloads") }))
            add(MetrolistSettingsEntry(TablerIcons.Home, "Customize Home & Explore", "Streaming & Online • Show/hide Home & Explore sections", "customize home explore sections hide show speed dial atmosphere mixes community online discover reset", onClick = { navController.navigate("settings_customize_home") }))
            add(MetrolistSettingsEntry(TablerIcons.Home, "Reorder pinned Speed dial", "Customize Home & Explore • Arrange pinned Speed dial tiles", "speed dial reorder pin order arrange explore", onClick = { navController.navigate("settings_customize_home") }))

            // Lyrics & Translation inner items
            add(MetrolistSettingsEntry(TablerIcons.Wand, "Lyrics alignment", "Lyrics & Translation • Align lyrics left, center or right", "lyrics alignment align left center right", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.Users, "Respect singer positioning", "Lyrics & Translation • Duet singer left/right alignment", "respect singer positioning duet alignment vocalists", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.Wand, "Click line to seek", "Lyrics & Translation • Tap any lyric line to jump playback", "click line seek tap lyrics jump", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.PlayerTrackNext, "Auto-scroll lyrics", "Lyrics & Translation • Automatically follow the active lyric line", "auto scroll lyrics follow active line", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.InfoCircle, "Show provider badge", "Lyrics & Translation • Display active lyrics source badge", "show provider badge source lyrics", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.Wand, "Lyrics animation style", "Lyrics & Translation • Choose karaoke/highlight animation style", "lyrics animation style highlight glow karaoke", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.AdjustmentsHorizontal, "Lyrics line spacing", "Lyrics & Translation • Adjust vertical gap between lyric lines", "lyrics line spacing gap vertical", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.EyeOff, "Blur inactive lines", "Lyrics & Translation • Progressive blur on non-active lyrics", "blur inactive lines lyrics focus fade", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.Search, "Lyrics source preference", "Lyrics & Translation • Provider priority (BetterLyrics, LRCLIB, etc.)", "lyrics source preference provider priority betterlyrics lrclib paxsenix simpmusic", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.Language, "Translation target language", "Lyrics & Translation • Choose target language for lyric translations", "translation target language lyrics translate", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.Language, "Auto-romanize & Romanize languages", "Lyrics & Translation • Convert Korean, Japanese, Hindi, Bengali scripts", "auto romanize romanization languages hangul korean japanese hindi bengali cyrillic", onClick = { navController.navigate("settings_lyrics") }))
            add(MetrolistSettingsEntry(TablerIcons.Refresh, "Reset lyrics defaults", "Lyrics & Translation • Reset display & provider defaults", "reset lyrics display provider defaults", onClick = { navController.navigate("settings_lyrics") }))

            // AI & Artwork inner items
            add(MetrolistSettingsEntry(TablerIcons.Wand, "AI & Free lyrics translation", "AI & Gemini • Provider, API key, DeepL, model & system prompt", "ai gemini deepl free translation provider api key base url formality model mode system prompt", onClick = onNavigateToAiSettings))
            add(MetrolistSettingsEntry(TablerIcons.Photo, "Animated covers & Spotify Canvas", "Artwork & Canvas • Enable animated covers, mobile data & resolution", "animated covers spotify canvas disable mobile data resolution playback", onClick = onNavigateToArtworkSettings))
            add(MetrolistSettingsEntry(TablerIcons.Video, "YouTube video canvas", "Artwork & Canvas • Quality & display mode for video canvas", "youtube video canvas quality mode", onClick = onNavigateToArtworkSettings))
            add(MetrolistSettingsEntry(TablerIcons.Users, "Apple Music artist images & videos", "Artwork & Canvas • High-res artist hero visuals & motion quality", "apple music artist images videos motion quality", onClick = onNavigateToArtworkSettings))

            add(MetrolistSettingsEntry(TablerIcons.Database, "Song, Image & Canvas Cache Limits", "Storage • Manage limits (0 Disable / Unlimited), clear caches & downloads", "storage song cache image cache animated artwork canvas cache clear downloads disable unlimited", onClick = { navController.navigate("settings_storage") }))

            // Backup, Feedback, Updates & About
            add(MetrolistSettingsEntry(TablerIcons.CloudUpload, "Cloud Sync & JSON Backup", "Backup & restore • Save or restore playlists & history", "cloud firebase json export import restore", onClick = { navController.navigate("settings_backup") }))
            add(MetrolistSettingsEntry(TablerIcons.Help, "FAQ & Support", "Feedback • Common questions & feedback history", "faq help question history bug", onClick = { navController.navigate("settings_faq") }))
            add(MetrolistSettingsEntry(TablerIcons.Bug, "Crash & Playback Logs", "About • Inspect or share redacted crash & playback error reports", "crash log error playback bug trace telegram", onClick = { com.musicplayer.lytrix.crash.CrashHandler.openLogs(context) }))
            add(MetrolistSettingsEntry(TablerIcons.BrandTelegram, "Telegram Support", "About • Chat with support at @lytrixsupport", "telegram support help contact channel", onClick = { navController.navigate("settings_about") }))
        }
    }

    val filteredSections = remember(sections, searchQuery) {
        val tokens = searchQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) sections
        else sections.mapNotNull { sec ->
            val matched = sec.items.filter { item ->
                val haystack = "${item.title} ${item.subtitle} ${item.keywords}".lowercase()
                tokens.all { token -> haystack.contains(token) }
            }
            if (matched.isEmpty()) null else sec.copy(items = matched)
        }
    }

    val matchedDeepSettings = remember(deepIndex, searchQuery) {
        val tokens = searchQuery.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) emptyList()
        else deepIndex.filter { item ->
            val haystack = "${item.title} ${item.subtitle} ${item.keywords}".lowercase()
            tokens.all { token -> haystack.contains(token) }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = TablerIcons.ArrowLeft,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = bgColor,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                )
            },
            containerColor = bgColor,
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(top = 4.dp, bottom = 36.dp),
            ) {
                item(key = "settings_search_bar") {
                    MetrolistSettingsSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }

                if (searchQuery.isNotBlank()) {
                    if (filteredSections.isEmpty() && matchedDeepSettings.isEmpty()) {
                        item(key = "settings_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = TablerIcons.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = "No matching settings",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Try \"Equalizer\", \"Wrapped\", \"SponsorBlock\", or \"Floating\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        if (matchedDeepSettings.isNotEmpty()) {
                            item(key = "sec_hdr_deep_matches") {
                                Text(
                                    text = "In-page settings",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 16.dp, end = 32.dp, top = 10.dp, bottom = 10.dp),
                                )
                            }
                            items(
                                count = matchedDeepSettings.size,
                                key = { idx -> "deep_${matchedDeepSettings[idx].title}_$idx" },
                            ) { index ->
                                val item = matchedDeepSettings[index]
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .padding(bottom = if (index == matchedDeepSettings.lastIndex) 0.dp else 4.dp),
                                ) {
                                    MetrolistSegmentedSettingsRow(
                                        item = item,
                                        isFirst = index == 0,
                                        isLast = index == matchedDeepSettings.lastIndex,
                                        highlightQuery = searchQuery,
                                    )
                                }
                            }
                        }
                        filteredSections.forEachIndexed { secIndex, section ->
                            item(key = "sec_hdr_${section.title}") {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(
                                        start = 16.dp,
                                        end = 32.dp,
                                        top = if (secIndex == 0 && matchedDeepSettings.isEmpty()) 10.dp else 20.dp,
                                        bottom = 10.dp,
                                    ),
                                )
                            }
                            items(
                                count = section.items.size,
                                key = { idx -> "${section.title}_${section.items[idx].title}" },
                            ) { index ->
                                val item = section.items[index]
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .padding(bottom = if (index == section.items.lastIndex) 0.dp else 4.dp),
                                ) {
                                    MetrolistSegmentedSettingsRow(
                                        item = item,
                                        isFirst = index == 0,
                                        isLast = index == section.items.lastIndex,
                                        highlightQuery = searchQuery,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    filteredSections.forEachIndexed { secIndex, section ->
                        item(key = "sec_hdr_${section.title}") {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 32.dp,
                                    top = if (secIndex == 0) 10.dp else 20.dp,
                                    bottom = 10.dp,
                                ),
                            )
                        }

                        items(
                            count = section.items.size,
                            key = { idx -> "${section.title}_${section.items[idx].title}" },
                        ) { index ->
                            val item = section.items[index]
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = if (index == section.items.lastIndex) 0.dp else 4.dp),
                            ) {
                                MetrolistSegmentedSettingsRow(
                                    item = item,
                                    isFirst = index == 0,
                                    isLast = index == section.items.lastIndex,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPremiumDialog) {
        PremiumActivationDialog(
            accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current,
            onDismiss = { showPremiumDialog = false },
            onSuccess = {
                showPremiumDialog = false
            }
        )
    }
}

internal data class MetrolistSettingsSection(
    val title: String,
    val items: List<MetrolistSettingsEntry>,
)

internal data class MetrolistSettingsEntry(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val keywords: String = "",
    val tint: Color? = null,
    val onClick: () -> Unit,
)

@Composable
internal fun MetrolistSettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        val appBg = MaterialTheme.colorScheme.background
        val isLightSearchSurface = (appBg.red + appBg.green + appBg.blue) > 1.5f
        Box(modifier = Modifier.fillMaxSize()) {
            com.musicplayer.lytrix.ui.component.FrostedIceSkatersOverlay(
                cornerRadius = 24.dp,
                isLightSurface = isLightSearchSurface,
                compact = true,
                enabled = com.musicplayer.lytrix.ui.component.rememberIsWinterFrostActive(),
            )
            Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = TablerIcons.Search,
                contentDescription = "Search settings",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search settings...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = TablerIcons.X,
                        contentDescription = "Clear",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        }
    }
}

private fun highlightMatchedText(
    text: String,
    query: String,
    highlightColor: Color,
): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return AnnotatedString(text)
    val startIdx = text.indexOf(q, ignoreCase = true)
    if (startIdx < 0) return AnnotatedString(text)
    val endIdx = (startIdx + q.length).coerceAtMost(text.length)
    return buildAnnotatedString {
        append(text.substring(0, startIdx))
        withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
            append(text.substring(startIdx, endIdx))
        }
        append(text.substring(endIdx))
    }
}

@Composable
internal fun MetrolistSegmentedSettingsRow(
    item: MetrolistSettingsEntry,
    isFirst: Boolean,
    isLast: Boolean,
    highlightQuery: String = "",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = com.musicplayer.lytrix.ui.screens.settings.segmentedGroupShape(
        isFirst = isFirst,
        isLast = isLast,
        pressed = isPressed,
        outer = 20.dp,
        inner = 5.dp,
    )
    val containerBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val pressedBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
    val backgroundColor by animateColorAsState(
        targetValue = if (isPressed) pressedBg else containerBg,
        label = "metrolistSettingsRowBg",
    )

    val iconTint = item.tint ?: MaterialTheme.colorScheme.onSurfaceVariant
    val titleColor = item.tint ?: MaterialTheme.colorScheme.onSurface
    val subColor = item.tint?.copy(alpha = 0.85f) ?: MaterialTheme.colorScheme.onSurfaceVariant
    val highlightColor = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color = backgroundColor, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = item.onClick,
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = highlightMatchedText(item.title, highlightQuery, highlightColor),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.W500,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    letterSpacing = 0.15.sp,
                    color = titleColor,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = highlightMatchedText(item.subtitle, highlightQuery, highlightColor),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.W400,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.4.sp,
                        color = subColor,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = TablerIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun SettingsCardGroup(bgColor: Color, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        elevation = CardDefaults.elevatedCardElevation(0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun PremiumSettingsItem(icon: ImageVector, title: String, value: String, isPremium: Boolean = false, isAdFree: Boolean = false, onClick: () -> Unit) {
    val premiumColor = Color(0xFF03A9F4)
    val adFreeColor = Color(0xFFFFB74D)

    val isLightMode = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val defaultIconColor = if (isLightMode) {
        Color.Black.copy(alpha = 0.65f)
    } else {
        Color.White.copy(alpha = 0.7f)
    }

    val iconTint = when {
        isPremium -> premiumColor
        isAdFree -> adFreeColor
        else -> defaultIconColor
    }

    val textColor = when {
        isPremium -> premiumColor
        isAdFree -> adFreeColor
        else -> MaterialTheme.colorScheme.onBackground
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 18.dp, horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1.5f)) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
            if (value.isNotEmpty()) {
                Text(
                    text = value,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Icon(imageVector = TablerIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f), modifier = Modifier.size(20.dp))
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferenceScreen(
    onNavigateBack: () -> Unit,
    playerViewModel: PlayerViewModel? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val dataStoreManager = remember { DataStoreManager(context) }
    val keepScreenOn by dataStoreManager.keepScreenOnFlow.collectAsState(initial = false)
    val lockScreenPlaying by dataStoreManager.lockScreenPlayingFlow.collectAsState(initial = false)
    val nextSongTransitionAnimation by dataStoreManager.nextSongTransitionAnimationFlow.collectAsState(initial = true)
    val playerGesturesEnabled by dataStoreManager.playerGesturesEnabledFlow.collectAsState(initial = true)

    val prefs = remember { context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE) }
    var keepCpuAwake by remember { mutableStateOf(prefs.getBoolean("keep_cpu_awake", false)) }
    var stopMusicOnTaskClear by remember { mutableStateOf(prefs.getBoolean("stop_music_on_task_clear", false)) }
    var playTogether by remember { mutableStateOf(prefs.getBoolean("play_together", false)) }
    var gaplessPlayback by remember { mutableStateOf(prefs.getBoolean("gapless_playback", false)) }
    var crossfade by remember { mutableStateOf(prefs.getBoolean("crossfade", false)) }
    var crossfadeDuration by remember { mutableFloatStateOf(prefs.getFloat("crossfade_duration", 4f)) }
    var audioNormalization by remember { mutableStateOf(prefs.getBoolean("audio_normalization", false)) }
    var loudnessLevel by remember { mutableStateOf(com.musicplayer.lytrix.service.audio.LoudnessLevel.fromStored(prefs.getString("loudness_level", null))) }
    var skipSilence by remember { mutableStateOf(prefs.getBoolean("skip_silence", false)) }
    var skipSilenceInstant by remember { mutableStateOf(prefs.getBoolean("skip_silence_instant", false)) }
    val playbackLocaleCfg by com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.observe(context).collectAsState()
    var showRefreshRateDialog by remember { mutableStateOf(false) }
    var aodConfig by remember { mutableStateOf(com.musicplayer.lytrix.aod.AodPreferences.read(context)) }
    var showLoudnessDialog by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }
    var showSeparatorsDialog by remember { mutableStateOf(false) }
    var alarmCount by remember { mutableIntStateOf(com.musicplayer.lytrix.alarm.MusicAlarmStore.loadAll(context).size) }
    var separatorsPreview by remember { mutableStateOf(com.musicplayer.lytrix.utils.ArtistSeparatorManager.loadSeparators(context).joinToString("  ")) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val pm = remember { context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager }
    var continuousPlay by remember { mutableStateOf(pm.isIgnoringBatteryOptimizations(context.packageName)) }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                continuousPlay = pm.isIgnoringBatteryOptimizations(context.packageName)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current

    @Composable
    fun preferenceSwitchItem(
        title: String,
        description: String? = null,
        icon: ImageVector,
        checked: Boolean,
        bottomContent: (@Composable () -> Unit)? = null,
        onCheckedChange: (Boolean) -> Unit,
    ): SettingsSubScreenItem = SettingsSubScreenItem(
        title = title,
        description = description,
        icon = icon,
        checked = checked,
        bottomContent = bottomContent,
        trailingContent = {
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = null,
                modifier = Modifier.clearAndSetSemantics { },
            )
        },
        onClick = { onCheckedChange(!checked) },
    )

    @Composable
    fun preferenceActionItem(
        title: String,
        description: String? = null,
        icon: ImageVector,
        trailingIcon: ImageVector? = TablerIcons.ChevronRight,
        trailingTint: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        onClick: () -> Unit,
    ): SettingsSubScreenItem = SettingsSubScreenItem(
        title = title,
        description = description,
        icon = icon,
        trailingContent = trailingIcon?.let { tIcon ->
            {
                Icon(
                    imageVector = tIcon,
                    contentDescription = null,
                    tint = trailingTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
        onClick = onClick,
    )

    SettingsSubScreen(
        title = "Preferences",
        onNavigateBack = onNavigateBack,
    ) {
        SettingsSubScreenGroup(
            title = "Display & player",
            items = listOf(
                preferenceSwitchItem(
                    title = "Keep screen on",
                    description = "Stay on while on the player screen",
                    icon = TablerIcons.Sun,
                    checked = keepScreenOn,
                    onCheckedChange = { coroutineScope.launch { dataStoreManager.setKeepScreenOn(it) } },
                ),
                preferenceSwitchItem(
                    title = "Lock screen playing",
                    description = "Show now playing when lock screen",
                    icon = TablerIcons.Lock,
                    checked = lockScreenPlaying,
                    onCheckedChange = { coroutineScope.launch { dataStoreManager.setLockScreenPlaying(it) } },
                ),
                preferenceSwitchItem(
                    title = "Next song track transition",
                    description = "Animated flower deck transition before song ends",
                    icon = TablerIcons.Disc,
                    checked = nextSongTransitionAnimation,
                    onCheckedChange = { coroutineScope.launch { dataStoreManager.setNextSongTransitionAnimation(it) } },
                ),
                preferenceActionItem(
                    title = "Refresh rate",
                    description = run {
                        val supported = (context as? android.app.Activity)?.supportedRefreshRatesLabel().orEmpty()
                        if (supported.isNotBlank()) "${playbackLocaleCfg.refreshRateMode.label} • Device: $supported"
                        else playbackLocaleCfg.refreshRateMode.label
                    },
                    icon = TablerIcons.Bolt,
                    onClick = { showRefreshRateDialog = true },
                ),
            ),
        )

        val eqSummary = if (playerViewModel != null) {
            val eqEnabledState by playerViewModel.isEqEnabled.collectAsState()
            val eqModeState by playerViewModel.eqMode.collectAsState()
            val activeEqProfileState by playerViewModel.activeEqProfile.collectAsState()
            val eqPresetState by playerViewModel.selectedPreset.collectAsState()
            when {
                !eqEnabledState -> "Off · Tap to tune"
                eqModeState == com.musicplayer.lytrix.eq.data.EqMode.PROFILE && activeEqProfileState != null ->
                    "AutoEq · ${activeEqProfileState?.deviceModel.orEmpty()}"
                else -> "On · $eqPresetState"
            }
        } else null

        val playbackItems = buildList {
            add(
                preferenceSwitchItem(
                    title = "Player gestures",
                    description = "Double tap cover to seek ${playbackLocaleCfg.seekDurationSeconds}s / play-pause, swipe to change track",
                    icon = Icons.Rounded.TouchApp,
                    checked = playerGesturesEnabled,
                    onCheckedChange = { coroutineScope.launch { dataStoreManager.setPlayerGesturesEnabled(it) } },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Ensure continuous background play",
                    description = "Grant permission to prevent background play from being forcibly interrupted",
                    icon = TablerIcons.PlayerPlay,
                    checked = continuousPlay,
                    onCheckedChange = {
                        if (!continuousPlay) {
                            val intent = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = android.net.Uri.parse("package:${context.packageName}")
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Permission request failed", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            context.startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                    },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Keep CPU awake during playback",
                    description = "Hold a partial CPU wake lock while playing to prevent aggressive background stops",
                    icon = TablerIcons.Bolt,
                    checked = keepCpuAwake,
                    onCheckedChange = {
                        keepCpuAwake = it
                        prefs.edit().putBoolean("keep_cpu_awake", it).apply()
                    },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Stop music on task clear",
                    description = "Stop playback when Lytrix is swiped away from recent apps",
                    icon = TablerIcons.CircleOff,
                    checked = stopMusicOnTaskClear,
                    onCheckedChange = {
                        stopMusicOnTaskClear = it
                        prefs.edit().putBoolean("stop_music_on_task_clear", it).apply()
                    },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Play together with other apps",
                    icon = TablerIcons.Headphones,
                    checked = playTogether,
                    onCheckedChange = {
                        playTogether = it
                        prefs.edit().putBoolean("play_together", it).apply()
                    },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Gapless playback",
                    description = "Removes any gaps or pauses that may occur in between tracks",
                    icon = TablerIcons.Activity,
                    checked = gaplessPlayback,
                    onCheckedChange = { isChecked ->
                        gaplessPlayback = isChecked
                        prefs.edit().putBoolean("gapless_playback", isChecked).apply()
                        if (isChecked && crossfade) {
                            crossfade = false
                            prefs.edit().putBoolean("crossfade", false).apply()
                        }
                    },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Crossfade",
                    description = if (crossfade) "Set the fade and overlap (${crossfadeDuration.toInt()}s)" else "Set the fade and overlap between tracks",
                    icon = TablerIcons.ArrowsRightLeft,
                    checked = crossfade,
                    bottomContent = if (crossfade) {
                        {
                            Column(modifier = Modifier.padding(start = 44.dp, top = 8.dp)) {
                                Text(
                                    text = "${crossfadeDuration.toInt()}s",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Slider(
                                    value = crossfadeDuration,
                                    onValueChange = { crossfadeDuration = it },
                                    onValueChangeFinished = {
                                        prefs.edit().putFloat("crossfade_duration", crossfadeDuration).apply()
                                    },
                                    valueRange = 1f..10f,
                                    steps = 8,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                    ),
                                )
                            }
                        }
                    } else null,
                    onCheckedChange = { isChecked ->
                        crossfade = isChecked
                        prefs.edit().putBoolean("crossfade", isChecked).apply()
                        if (isChecked && gaplessPlayback) {
                            gaplessPlayback = false
                            prefs.edit().putBoolean("gapless_playback", false).apply()
                        }
                    },
                )
            )
            if (eqSummary != null) {
                add(
                    preferenceActionItem(
                        title = "Parametric Equalizer & AutoEq",
                        description = eqSummary,
                        icon = TablerIcons.AdjustmentsHorizontal,
                        onClick = { showEqualizerSheet = true },
                    )
                )
            }
            add(
                preferenceSwitchItem(
                    title = "Volume normalization",
                    description = "Balance loudness across local, JioSaavn & YouTube tracks",
                    icon = TablerIcons.Volume,
                    checked = audioNormalization,
                    onCheckedChange = { isChecked ->
                        audioNormalization = isChecked
                        prefs.edit().putBoolean("audio_normalization", isChecked).apply()
                    },
                )
            )
            if (audioNormalization) {
                add(
                    preferenceActionItem(
                        title = "Target loudness level",
                        description = "${loudnessLevel.displayName} (${loudnessLevel.description})",
                        icon = TablerIcons.Volume,
                        onClick = { showLoudnessDialog = true },
                    )
                )
            }
            add(
                preferenceSwitchItem(
                    title = "Skip silence",
                    description = "Trim silent passages in local & online audio / podcasts",
                    icon = TablerIcons.PlayerSkipForward,
                    checked = skipSilence,
                    onCheckedChange = { isChecked ->
                        skipSilence = isChecked
                        prefs.edit().putBoolean("skip_silence", isChecked).apply()
                    },
                )
            )
            if (skipSilence) {
                add(
                    preferenceSwitchItem(
                        title = "Instant skip long silences",
                        description = "Jump ahead when dead air exceeds 2 seconds",
                        icon = TablerIcons.Bolt,
                        checked = skipSilenceInstant,
                    onCheckedChange = { isChecked ->
                        skipSilenceInstant = isChecked
                        prefs.edit().putBoolean("skip_silence_instant", isChecked).apply()
                    },
                )
            )
        }
            add(
                preferenceSwitchItem(
                    title = "Auto-skip on error",
                    description = "Automatically skip to the next track when playback fails",
                    icon = TablerIcons.PlayerTrackNext,
                    checked = playbackLocaleCfg.autoSkipNextOnError,
                    onCheckedChange = { isChecked ->
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setBoolean(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.KEY_AUTO_SKIP_ON_ERROR,
                            isChecked,
                        )
                    },
                )
            )
            add(
                SettingsSubScreenItem(
                    title = "Seek duration",
                    description = "Skip forward and backward increment (${playbackLocaleCfg.seekDurationSeconds}s)",
                    icon = TablerIcons.PlayerSkipForward,
                    trailingContent = {
                        Text(
                            text = "${playbackLocaleCfg.seekDurationSeconds}s",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    bottomContent = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        ) {
                            Slider(
                                value = playbackLocaleCfg.seekDurationSeconds.toFloat(),
                                onValueChange = { raw ->
                                    com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setSeekDurationSeconds(
                                        context,
                                        raw.toInt(),
                                    )
                                },
                                valueRange = 5f..30f,
                                steps = 4,
                                colors = SliderDefaults.colors(
                                    thumbColor = accentColor,
                                    activeTrackColor = accentColor,
                                ),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("5s", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("10s (default)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("30s", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    onClick = {
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setSeekDurationSeconds(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.DEFAULT_SEEK_DURATION_SECONDS,
                        )
                    },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Prevent duplicate songs in queue",
                    description = "Remove existing copies before adding a track to the queue",
                    icon = TablerIcons.Playlist,
                    checked = playbackLocaleCfg.preventDuplicateTracksInQueue,
                    onCheckedChange = { isChecked ->
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setBoolean(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.KEY_PREVENT_DUPLICATES,
                            isChecked,
                        )
                    },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Resume on Bluetooth connect",
                    description = "Resume paused playback when headphones or Bluetooth speakers connect",
                    icon = TablerIcons.Headphones,
                    checked = playbackLocaleCfg.resumeOnBluetoothConnect,
                    onCheckedChange = { isChecked ->
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setBoolean(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.KEY_RESUME_ON_BT_CONNECT,
                            isChecked,
                        )
                    },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Pause when media is muted",
                    description = "Pause when media volume hits zero and resume when unmuted",
                    icon = TablerIcons.Volume,
                    checked = playbackLocaleCfg.pauseOnMute,
                    onCheckedChange = { isChecked ->
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setBoolean(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.KEY_PAUSE_ON_MUTE,
                            isChecked,
                        )
                    },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Keep paused on song change",
                    description = "Stay paused when skipping to the next or previous song while paused",
                    icon = TablerIcons.PlayerPause,
                    checked = playbackLocaleCfg.keepPausedOnSongChange,
                    onCheckedChange = { isChecked ->
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setBoolean(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.KEY_KEEP_PAUSED_ON_SONG_CHANGE,
                            isChecked,
                        )
                    },
                )
            )
            add(
                preferenceSwitchItem(
                    title = "Remember shuffle & repeat",
                    description = "Restore your last shuffle and repeat mode after restarting the app",
                    icon = TablerIcons.Refresh,
                    checked = playbackLocaleCfg.rememberShuffleAndRepeat,
                    onCheckedChange = { isChecked ->
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setBoolean(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.KEY_REMEMBER_SHUFFLE_REPEAT,
                            isChecked,
                        )
                    },
                )
            )
        }
        SettingsSubScreenGroup(
            title = "Playback settings",
            items = playbackItems,
        )

        SettingsSubScreenGroup(
            title = "Always-On Display & Pocket Lock",
            items = listOf(
                preferenceActionItem(
                    title = "Launch Always-On Display",
                    description = "AMOLED pure-black player with live clock & lyrics",
                    icon = TablerIcons.BatteryAutomotive,
                    onClick = { com.musicplayer.lytrix.aod.AodLaunchTrigger.launch(initialLocked = false) },
                ),
                preferenceActionItem(
                    title = "Pocket Touch Lock",
                    description = "Lock screen touches & arm proximity blackout",
                    icon = TablerIcons.Lock,
                    onClick = { com.musicplayer.lytrix.aod.AodLaunchTrigger.launch(initialLocked = true) },
                ),
                preferenceSwitchItem(
                    title = "System Screensaver (DreamService)",
                    description = "Show AOD automatically while charging or docked",
                    icon = TablerIcons.Sun,
                    checked = aodConfig.dreamEnabled,
                    onCheckedChange = { checked ->
                        com.musicplayer.lytrix.aod.AodPreferences.setDreamEnabled(context, checked)
                        aodConfig = com.musicplayer.lytrix.aod.AodPreferences.read(context)
                    },
                ),
                preferenceActionItem(
                    title = "Open System Screensaver Settings",
                    description = "Select Lytrix Always-On Display as Android Dream",
                    icon = TablerIcons.Settings,
                    trailingIcon = TablerIcons.ExternalLink,
                    onClick = {
                        try {
                            context.startActivity(Intent(android.provider.Settings.ACTION_DREAM_SETTINGS))
                        } catch (_: Exception) {
                            Toast.makeText(context, "Screensaver settings unavailable on this device", Toast.LENGTH_SHORT).show()
                        }
                    },
                ),
                preferenceSwitchItem(
                    title = "Burn-in pixel shift",
                    description = "Subtle periodic OLED offset protection",
                    icon = TablerIcons.Eye,
                    checked = aodConfig.pixelShiftEnabled,
                    onCheckedChange = { checked ->
                        com.musicplayer.lytrix.aod.AodPreferences.setPixelShiftEnabled(context, checked)
                        aodConfig = com.musicplayer.lytrix.aod.AodPreferences.read(context)
                    },
                ),
                preferenceSwitchItem(
                    title = "Proximity pocket blackout",
                    description = "Turn black & engage touch lock when covered in pocket",
                    icon = TablerIcons.ShieldLock,
                    checked = aodConfig.proximityPocketLock,
                    onCheckedChange = { checked ->
                        com.musicplayer.lytrix.aod.AodPreferences.setProximityPocketLock(context, checked)
                        aodConfig = com.musicplayer.lytrix.aod.AodPreferences.read(context)
                    },
                ),
                preferenceActionItem(
                    title = "Pocket lock unlock gesture",
                    description = if (aodConfig.unlockMethod == com.musicplayer.lytrix.aod.AodPreferences.UNLOCK_HOLD) {
                        "Long press (Hold 1.5s)"
                    } else {
                        "Slide to unlock"
                    },
                    icon = TablerIcons.ArrowsRightLeft,
                    trailingIcon = null,
                    onClick = {
                        val next = if (aodConfig.unlockMethod == com.musicplayer.lytrix.aod.AodPreferences.UNLOCK_HOLD) {
                            com.musicplayer.lytrix.aod.AodPreferences.UNLOCK_SLIDE
                        } else {
                            com.musicplayer.lytrix.aod.AodPreferences.UNLOCK_HOLD
                        }
                        com.musicplayer.lytrix.aod.AodPreferences.setUnlockMethod(context, next)
                        aodConfig = com.musicplayer.lytrix.aod.AodPreferences.read(context)
                    },
                ),
                preferenceActionItem(
                    title = "Add \"Always-On Player\" Quick Tile",
                    description = "Pin directly to Android Quick Settings panel",
                    icon = TablerIcons.LayoutGrid,
                    trailingIcon = TablerIcons.Plus,
                    trailingTint = MaterialTheme.colorScheme.primary,
                    onClick = { com.musicplayer.lytrix.utils.QuickSettingsTileHelper.requestAodTile(context) },
                ),
                preferenceActionItem(
                    title = "Add \"Recognize Song\" Quick Tile",
                    description = "Launch Shazam recognition from notification shade",
                    icon = TablerIcons.Music,
                    trailingIcon = TablerIcons.Plus,
                    trailingTint = MaterialTheme.colorScheme.primary,
                    onClick = { com.musicplayer.lytrix.utils.QuickSettingsTileHelper.requestRecognizeSongTile(context) },
                ),
            ),
        )

        SettingsSubScreenGroup(
            title = "Personalization & utilities",
            items = listOf(
                preferenceActionItem(
                    title = "Music Alarm Clock",
                    description = if (alarmCount == 0) "Wake up to any playlist with gentle fade-in" else "$alarmCount alarm(s) configured",
                    icon = TablerIcons.Alarm,
                    onClick = { showAlarmDialog = true },
                ),
                preferenceActionItem(
                    title = "Artist Separators",
                    description = "Active tokens: $separatorsPreview",
                    icon = TablerIcons.Users,
                    onClick = { showSeparatorsDialog = true },
                ),
            ),
        )
    }

    if (showAlarmDialog) {
        com.musicplayer.lytrix.ui.component.MusicAlarmDialog(
            accentColor = accentColor,
            onDismiss = {
                showAlarmDialog = false
                alarmCount = com.musicplayer.lytrix.alarm.MusicAlarmStore.loadAll(context).size
            }
        )
    }

    if (showSeparatorsDialog) {
        com.musicplayer.lytrix.ui.component.ArtistSeparatorsDialog(
            accentColor = accentColor,
            onDismiss = { showSeparatorsDialog = false },
            onSaved = { updated -> separatorsPreview = updated.joinToString("  ") }
        )
    }

    if (showRefreshRateDialog) {
        val supportedRatesText = (context as? android.app.Activity)?.supportedRefreshRatesLabel()
        AlertDialog(
            onDismissRequest = { showRefreshRateDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Refresh rate", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    if (!supportedRatesText.isNullOrBlank()) {
                        Text(
                            text = "Device supports: $supportedRatesText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    com.musicplayer.lytrix.data.preferences.AndroidRefreshRateMode.entries.forEach { mode ->
                        val selected = playbackLocaleCfg.refreshRateMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setRefreshRateMode(context, mode)
                                    showRefreshRateDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setRefreshRateMode(context, mode)
                                    showRefreshRateDialog = false
                                },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = mode.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRefreshRateDialog = false }) { Text("Close") }
            },
        )
    }

    if (showLoudnessDialog) {
        AlertDialog(
            onDismissRequest = { showLoudnessDialog = false },
            title = { Text("Target Loudness Level", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    com.musicplayer.lytrix.service.audio.LoudnessLevel.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    loudnessLevel = option
                                    prefs.edit().putString("loudness_level", option.name).apply()
                                    showLoudnessDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = loudnessLevel == option,
                                onClick = {
                                    loudnessLevel = option
                                    prefs.edit().putString("loudness_level", option.name).apply()
                                    showLoudnessDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(option.displayName, fontWeight = FontWeight.SemiBold)
                                Text(option.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLoudnessDialog = false }) { Text("Close") }
            }
        )
    }

    if (showEqualizerSheet && playerViewModel != null) {
        EqualizerBottomSheet(
            viewModel = playerViewModel,
            onDismiss = { showEqualizerSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(viewModel: SettingsViewModel, onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isProcessing by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }

    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val loginMethod by viewModel.loginMethod.collectAsStateWithLifecycle()
    val isEmailLoading by viewModel.isEmailLoading.collectAsStateWithLifecycle()
    val resendCooldown by viewModel.resendCooldown.collectAsStateWithLifecycle()

    val WEB_CLIENT_ID = "597739659905-rql30u499qhg4drtmsobb34tkp9d0cgg.apps.googleusercontent.com"

    var showEmailDialog by remember { mutableStateOf(false) }
    var emailTab by remember { mutableIntStateOf(0) }
    var nameField by remember { mutableStateOf("") }
    var emailField by remember { mutableStateOf("") }
    var passwordField by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var dialogError by remember { mutableStateOf<String?>(null) }

    // NEW: Verification success state
    var showVerifyScreen by remember { mutableStateOf(false) }
    var verifyEmailSentTo by remember { mutableStateOf("") }
    var pendingLocalRestore by remember { mutableStateOf<PendingLocalRestore?>(null) }
    val pendingCloudConflict by BackupSyncState.pendingCloudConflict.collectAsStateWithLifecycle()
    var autoBackupStatus by remember { mutableStateOf(com.musicplayer.lytrix.backup.ScheduledBackupManager.getStatus(context)) }
    var showPlaylistPortabilityDialog by remember { mutableStateOf(false) }
    BackHandler(enabled = isProcessing) { /* Ignore back press while backup/restore I/O is in progress */ }
    val autoBackupFolderLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            com.musicplayer.lytrix.backup.ScheduledBackupManager.setTreeUri(context, uri)
            autoBackupStatus = com.musicplayer.lytrix.backup.ScheduledBackupManager.getStatus(context)
            Toast.makeText(context, "Auto-backup folder linked!", Toast.LENGTH_SHORT).show()
        }
    }

    fun applyLocalRestore(
        restore: PendingLocalRestore,
        mergeWithCurrent: Boolean,
        restoreOfflineDb: Boolean
    ) {
        isProcessing = true
        val appCtx = context.applicationContext
        val currentlyLoggedIn = isUserLoggedIn
        coroutineScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    var waited = 0
                    while (BackupSyncState.isSyncing && waited < 6000) {
                        delay(200)
                        waited += 200
                    }
                    val payload = if (mergeWithCurrent) {
                        val currentLocal = generateBackupData(appCtx, includeRoom = false)
                        buildMergedLocalRestorePayload(
                            currentLocalWithoutRoom = currentLocal,
                            fileBackupJson = restore.backupJson,
                            restoreOfflineDb = restoreOfflineDb
                        )
                    } else {
                        restore.backupJson
                    }
                    restoreBackupData(appCtx, payload, restoreRoom = restoreOfflineDb)
                    if (currentlyLoggedIn) {
                        val user = FirebaseAuth.getInstance().currentUser
                        if (user != null) {
                            BackupSyncState.lastSyncTime = 0L
                            val backupPrefs = appCtx.getSharedPreferences("backup_prefs", Context.MODE_PRIVATE)
                            backupPrefs.edit()
                                .putString("last_synced_uid", user.uid)
                                .putString("last_backup_hash", "")
                                .commit()
                            runCatching {
                                kotlinx.coroutines.withTimeoutOrNull(12_000L) {
                                    val cloudPayload = generateBackupData(appCtx, includeRoom = false)
                                    val userRef = FirebaseDatabase.getInstance().reference.child("users").child(user.uid)
                                    uploadBackupJsonToCloud(appCtx, userRef, cloudPayload, forceUpload = true)
                                }
                            }
                        }
                    }
                }
                Toast.makeText(context, "Restore Successful! Restarting...", Toast.LENGTH_LONG).show()
                delay(1200)
                restartApp(appCtx)
            } catch (e: Exception) {
                Toast.makeText(context, "Restore Failed: ${e.localizedMessage ?: "Invalid File."}", Toast.LENGTH_LONG).show()
            } finally {
                isProcessing = false
            }
        }
    }

    fun prepareParsedLocalBackup(label: String, parsedJson: JSONObject) {
        coroutineScope.launch {
            try {
                if (!isValidLytrixBackup(parsedJson)) {
                    throw Exception("Not a valid Lytrix backup file")
                }
                val (songs, playlists) = countBackupSongsAndPlaylists(parsedJson)
                val pending = PendingLocalRestore(
                    sourceLabel = label,
                    backupJson = parsedJson,
                    songCount = songs,
                    playlistCount = playlists,
                    hasRoomDb = parsedJson.has("room_databases") &&
                        (parsedJson.optJSONObject("room_databases")?.length() ?: 0) > 0
                )
                val hasExistingData = withContext(Dispatchers.IO) {
                    hasLocalCloudSyncData(context.applicationContext)
                }
                if (hasExistingData || isUserLoggedIn) {
                    isProcessing = false
                    pendingLocalRestore = pending
                } else {
                    applyLocalRestore(
                        restore = pending,
                        mergeWithCurrent = false,
                        restoreOfflineDb = pending.hasRoomDb
                    )
                }
            } catch (e: Exception) {
                isProcessing = false
                Toast.makeText(context, "Restore Failed: ${e.localizedMessage ?: "Invalid File."}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun importLocalBackupUri(uri: android.net.Uri) {
        isProcessing = true
        coroutineScope.launch {
            try {
                val parsedJson = withContext(Dispatchers.IO) {
                    val jsonString = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                        ?: throw Exception("Cannot read file")
                    JSONObject(jsonString)
                }
                val fileName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "Selected backup"
                prepareParsedLocalBackup(fileName, parsedJson)
            } catch (e: Exception) {
                isProcessing = false
                Toast.makeText(context, "Restore Failed: ${e.localizedMessage ?: "Invalid File."}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun openEmailApp() {
        try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_EMAIL)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("mailto:")))
            } catch (_: Exception) {
                Toast.makeText(context, "Please open Gmail manually", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.CreateDocument("*/*")) { uri ->
        if (uri != null) {
            isProcessing = true
            coroutineScope.launch {
                try {
                    val backupData = generateBackupData(context, includeRoom = true)
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri)
                            ?: throw Exception("Cannot open destination file")
                        stream.use { out ->
                            val writer = java.io.OutputStreamWriter(out, Charsets.UTF_8)
                            writer.write(backupData.toString())
                            writer.flush()
                        }
                    }
                    Toast.makeText(context, "Backup Successful! ✨", Toast.LENGTH_SHORT).show()
                } catch (t: Throwable) {
                    Toast.makeText(context, "Backup Failed: ${t.localizedMessage ?: "Error saving backup"}", Toast.LENGTH_LONG).show()
                } finally { isProcessing = false }
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            importLocalBackupUri(uri)
        }
    }

    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    val isLightMode = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup & Sync", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(TablerIcons.ArrowLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = if (isLightMode) Color(0xFFF3F4F6) else Color(0xFF1E1E1E))) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(80.dp).background(accentColor.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(TablerIcons.CloudUpload, contentDescription = null, tint = accentColor, modifier = Modifier.size(40.dp))
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Cloud Sync", color = MaterialTheme.colorScheme.onBackground, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Securely backup your playlists, likes, and history.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f), fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)
                        Spacer(modifier = Modifier.height(24.dp))

                        if (isUserLoggedIn) {
                            Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f), RoundedCornerShape(16.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(TablerIcons.User, contentDescription = null, tint = accentColor, modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(userName, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                                    Text(userEmail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val methodLabel = if (loginMethod == "google") "Google Account" else "Email Account"
                                    Text(methodLabel, fontSize = 10.sp, color = accentColor, fontWeight = FontWeight.Bold, modifier = Modifier.background(accentColor.copy(alpha=0.12f), RoundedCornerShape(6.dp)).padding(horizontal=6.dp, vertical=2.dp))
                                }
                                IconButton(onClick = {
                                    if (!isProcessing) {
                                        isProcessing = true
                                        coroutineScope.launch {
                                            viewModel.signOut() // আগে signOut
                                            kotlinx.coroutines.delay(500)
                                            withContext(Dispatchers.IO) {
                                                context.dataStore.edit { prefs ->
                                                    val accountKeys = prefs.asMap().keys.filter { key ->
                                                        key.name.startsWith("claimed_task_") ||
                                                            key.name in setOf(
                                                                "daily_task_audio_ms",
                                                                "daily_task_video_ms",
                                                                "audio_ms",
                                                                "video_ms",
                                                                "weekly_ms",
                                                                "daily_task_song_download_count",
                                                                "daily_task_podcast_download_count",
                                                                "daily_task_ad_count",
                                                                "last_ad_date",
                                                                "task_tracked_date",
                                                                "is_premium",
                                                                "is_permanent",
                                                                "is_premium_plus",
                                                                "subscription_expiry",
                                                                "ad_free_expiry",
                                                                "is_code_applied",
                                                                "has_applied_code"
                                                            )
                                                    }
                                                    accountKeys.forEach { prefs.remove(it) }
                                                }
                                                clearAccountBackupDataOnLogout(context)
                                                BackupSyncState.pendingCloudConflict.value = null
                                            }
                                            withContext(Dispatchers.Main) {
                                                Toast.makeText(context, "Logged out!", Toast.LENGTH_SHORT).show()
                                                kotlinx.coroutines.delay(300)
                                                val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                                                context.startActivity(Intent.makeRestartActivityTask(intent?.component))
                                                Runtime.getRuntime().exit(0)
                                            }
                                        }
                                    }
                                }) { Icon(TablerIcons.Logout, contentDescription = "Logout", tint = Color.Red.copy(alpha=0.7f)) }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = {
                                if (isProcessing) return@Button
                                isProcessing = true
                                coroutineScope.launch(Dispatchers.IO) {
                                    val backupData = generateBackupData(context, includeRoom = false)
                                    withContext(Dispatchers.Main) {
                                        viewModel.uploadBackupToFirebase(backupData, onSuccess = { isProcessing = false; Toast.makeText(context, "Cloud Sync Successful! ☁️", Toast.LENGTH_SHORT).show() }, onError = { err -> isProcessing = false; Toast.makeText(context, "Sync Error: $err", Toast.LENGTH_LONG).show() })
                                    }
                                }
                            }, enabled = !isProcessing, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = accentColor), shape = CircleShape) {
                                Icon(TablerIcons.CloudUpload, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sync Now", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(onClick = {
                                if (isProcessing) return@OutlinedButton
                                isProcessing = true
                                viewModel.downloadBackupFromFirebase(onSuccess = { backupData ->
                                    coroutineScope.launch {
                                        withContext(Dispatchers.IO) {
                                            var waited = 0
                                            while (BackupSyncState.isSyncing && waited < 6000) { delay(200); waited += 200 }
                                            restoreBackupData(context, backupData, restoreRoom = false)
                                        }
                                        isProcessing = false
                                        Toast.makeText(context, "Data Restored! Restarting...", Toast.LENGTH_LONG).show()
                                        delay(1200)
                                        restartApp(context.applicationContext)
                                    }
                                }, onError = { err -> isProcessing = false; Toast.makeText(context, "Restore Error: $err", Toast.LENGTH_LONG).show() })
                            }, enabled = !isProcessing, modifier = Modifier.fillMaxWidth().height(50.dp), shape = CircleShape, border = androidx.compose.foundation.BorderStroke(1.dp, accentColor)) {
                                Icon(TablerIcons.CloudDownload, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Restore from Cloud", color = accentColor, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(onClick = {
                                if (isProcessing || isGoogleLoading) return@Button
                                isGoogleLoading = true
                                viewModel.signInWithGoogle(context as? android.app.Activity ?: context, WEB_CLIENT_ID, onSuccess = {
                                    isGoogleLoading = false
                                    Toast.makeText(context, "Welcome ${viewModel.userName.value}!", Toast.LENGTH_SHORT).show()
                                    BackupSyncState.lastSyncTime = 0L   // 60s throttle বাইপাস
                                    performSilentSync(context, interactiveLogin = true)
                                }, onError = { error -> isGoogleLoading = false; Toast.makeText(context, "Login Failed: $error", Toast.LENGTH_LONG).show() })
                            }, enabled = !isProcessing && !isGoogleLoading, modifier = Modifier.fillMaxWidth().height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = if (isLightMode) Color.White else Color(0xFF2C2C2C)), shape = CircleShape) {
                                if (isGoogleLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = accentColor, strokeWidth = 2.dp)
                                else {
                                    Icon(TablerIcons.BrandGoogle, contentDescription = "Google", tint = if (isLightMode) Color.Black else Color.White, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Sign in with Google", color = if (isLightMode) Color.Black else Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(onClick = { dialogError = null; showVerifyScreen = false; showEmailDialog = true }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = CircleShape, border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha=0.5f))) {
                                Icon(TablerIcons.Mail, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Sign in with Email", color = accentColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = accentColor.copy(alpha = 0.12f))
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(TablerIcons.AlertTriangle, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Cloud backup only includes online data (playlists, liked songs, subscribe artists, album etc.). For local data like local playlists, playtime & history, please use Local Backup.",
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
                Text("Local Backup (Manual)", modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Card(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(enabled = !isProcessing) {
                    try {
                        createDocumentLauncher.launch("Lytrix_Backup_${System.currentTimeMillis()}.json")
                    } catch (e: Exception) {
                        Toast.makeText(context, "File manager not available: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f))) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f), CircleShape), contentAlignment = Alignment.Center) { Icon(TablerIcons.DeviceFloppy, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp)) }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export Backup", color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("Save to phone's storage", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f), fontSize = 12.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Card(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(enabled = !isProcessing) { openDocumentLauncher.launch("*/*") }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f))) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f), CircleShape), contentAlignment = Alignment.Center) { Icon(TablerIcons.FileImport, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp)) }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Import Backup", color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("Restore from local file", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f), fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Text("Scheduled Auto-Backup", modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Auto-backup cadence (saves both local & online data)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            com.musicplayer.lytrix.backup.AutoBackupInterval.entries.forEach { option ->
                                val selected = autoBackupStatus.interval == option
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) accentColor else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                                        .clickable {
                                            com.musicplayer.lytrix.backup.ScheduledBackupManager.setInterval(context, option)
                                            autoBackupStatus = com.musicplayer.lytrix.backup.ScheduledBackupManager.getStatus(context)
                                        }
                                        .padding(vertical = 9.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option.displayName,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        val lastLabel = if (autoBackupStatus.lastBackupAtMs > 0L) {
                            val dt = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(autoBackupStatus.lastBackupAtMs))
                            "Last auto-backup: $dt (${autoBackupStatus.lastLocationLabel})"
                        } else {
                            val destHint = if (autoBackupStatus.treeUriString != null) "Custom SAF folder linked" else "Default: App External Backups"
                            "No scheduled run yet • $destHint"
                        }
                        Text(lastLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f))
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { if (!isProcessing) runCatching { autoBackupFolderLauncher.launch(null) } },
                                enabled = !isProcessing,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (autoBackupStatus.treeUriString != null) "Change Folder" else "Choose Folder", fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    if (isProcessing) return@Button
                                    isProcessing = true
                                    coroutineScope.launch {
                                        runCatching { com.musicplayer.lytrix.backup.ScheduledBackupManager.runAutoBackupNow(context) }
                                            .onSuccess { dest ->
                                                autoBackupStatus = com.musicplayer.lytrix.backup.ScheduledBackupManager.getStatus(context)
                                                Toast.makeText(context, "Saved $dest", Toast.LENGTH_LONG).show()
                                            }
                                            .onFailure { Toast.makeText(context, "Backup failed: ${it.localizedMessage}", Toast.LENGTH_LONG).show() }
                                        isProcessing = false
                                    }
                                },
                                enabled = !isProcessing,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Backup Now", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (isProcessing) return@OutlinedButton
                                isProcessing = true
                                coroutineScope.launch {
                                    val found = com.musicplayer.lytrix.backup.ScheduledBackupManager.loadLatestAutoBackupJson(context)
                                    if (found == null) {
                                        isProcessing = false
                                        Toast.makeText(context, "No auto-backup file found yet", Toast.LENGTH_SHORT).show()
                                    } else {
                                        val (fileName, json) = found
                                        prepareParsedLocalBackup(fileName, json)
                                    }
                                }
                            },
                            enabled = !isProcessing,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(TablerIcons.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = accentColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Restore Latest Auto-Backup", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = accentColor)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                Text("Playlist Portability (CSV / M3U)", modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable { showPlaylistPortabilityDialog = true },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.04f))
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(48.dp).background(accentColor.copy(alpha = 0.16f), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(TablerIcons.FileExport, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Import / Export Playlists", color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("Transfer playlists cleanly via .csv, .m3u, and .m3u8 files", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f), fontSize = 12.sp)
                        }
                        Icon(TablerIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f))
                    }
                }

                Spacer(modifier = Modifier.height(80.dp))
            }
            if (isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    LytrixExpressiveSpinner(color = accentColor, size = 42.dp)
                }
            }
        }
    }

    if (showPlaylistPortabilityDialog) {
        com.musicplayer.lytrix.ui.component.PlaylistPortabilityDialog(
            accentColor = accentColor,
            onDismiss = { showPlaylistPortabilityDialog = false }
        )
    }

    pendingLocalRestore?.let { pending ->
        var restoreOfflineDb by remember(pending) { mutableStateOf(pending.hasRoomDb) }
        AlertDialog(
            onDismissRequest = { pendingLocalRestore = null },
            title = { Text("Restore Local Backup", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This backup (${pending.sourceLabel}) has ${pending.songCount} liked songs & ${pending.playlistCount} playlists.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    if (isUserLoggedIn) {
                        Text(
                            "You're signed in — the restored or merged online data will also sync to your Cloud backup.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            lineHeight = 16.sp
                        )
                    }
                    if (pending.hasRoomDb) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { restoreOfflineDb = !restoreOfflineDb }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = restoreOfflineDb,
                                onCheckedChange = { restoreOfflineDb = it },
                                colors = CheckboxDefaults.colors(checkedColor = accentColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Restore offline playlists & history",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Uncheck to keep your current offline playlists & play history",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        onClick = {
                            val chosen = pending
                            val includeDb = restoreOfflineDb
                            pendingLocalRestore = null
                            applyLocalRestore(chosen, mergeWithCurrent = true, restoreOfflineDb = includeDb)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Merge with Current Data (Recommended)", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val chosen = pending
                            val includeDb = restoreOfflineDb
                            pendingLocalRestore = null
                            applyLocalRestore(chosen, mergeWithCurrent = false, restoreOfflineDb = includeDb)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (isUserLoggedIn) "Replace Everything (Also Cloud)" else "Replace Everything",
                            color = Color(0xFFE53935),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(
                        onClick = { pendingLocalRestore = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cancel")
                    }
                }
            },
            confirmButton = {},
            dismissButton = null
        )
    }

    // Global conflict dialog is hosted by CloudSyncConflictOverlayDialog() in MainActivity.kt

    // ===== PREMIUM UI DIALOG =====
    if (showEmailDialog) {
        Dialog(onDismissRequest = { if (!isEmailLoading) { showEmailDialog = false; showVerifyScreen = false } }) {
            Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                if (showVerifyScreen) {
                    // ===== VERIFICATION SENT SCREEN - PREMIUM STYLE =====
                    Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(80.dp).background(accentColor.copy(alpha=0.15f), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(TablerIcons.Mail, contentDescription = null, tint = accentColor, modifier = Modifier.size(44.dp))
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text("Check your email", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "We've sent a confirmation link to",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha=0.6f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = verifyEmailSentTo,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.background(MaterialTheme.colorScheme.onSurface.copy(alpha=0.06f), RoundedCornerShape(8.dp)).padding(horizontal=12.dp, vertical=6.dp)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3CD)), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                                Icon(TablerIcons.AlertTriangle, contentDescription = null, tint = Color(0xFF856404), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Didn't get the email?", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF856404))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Please check your Spam / Promotions folder. Gmail sometimes moves our mail there.", fontSize = 12.sp, color = Color(0xFF856404), lineHeight = 16.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            "After confirming, come back and Sign in again with Email.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha=0.6f),
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { openEmailApp() },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            shape = CircleShape
                        ) {
                            Icon(TablerIcons.ExternalLink, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Gmail", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                viewModel.resendVerificationEmail(verifyEmailSentTo, passwordField,
                                    onSuccess = { msg -> dialogError = msg },
                                    onError = { err -> dialogError = err }
                                )
                            },
                            enabled = resendCooldown == 0L && !isEmailLoading,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(1.dp, accentColor)
                        ) {
                            if (isEmailLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = accentColor, strokeWidth = 2.dp)
                            } else {
                                Text(if (resendCooldown > 0) "Resend in ${resendCooldown}s" else "Resend Email", color = accentColor, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (dialogError != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(dialogError!!, color = if (dialogError!!.contains("resent", true) || dialogError!!.contains("sent", true)) Color(0xFF2E7D32) else Color(0xFFFF5252), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.background((if (dialogError!!.contains("resent", true)) Color(0xFF2E7D32) else Color(0xFFFF5252)).copy(alpha=0.1f), RoundedCornerShape(8.dp)).padding(10.dp).fillMaxWidth())
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(
                            onClick = {
                                showVerifyScreen = false
                                emailTab = 0
                                dialogError = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Back to Sign In", color = accentColor, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // ===== NORMAL SIGN IN / REGISTER FORM =====
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Sign in with Email", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("One account = One login method", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Bold, modifier = Modifier.background(accentColor.copy(alpha=0.12f), RoundedCornerShape(6.dp)).padding(horizontal=8.dp, vertical=2.dp))
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.onSurface.copy(alpha=0.08f), RoundedCornerShape(12.dp)).padding(4.dp)) {
                            Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (emailTab == 0) accentColor else Color.Transparent).clickable { emailTab = 0; dialogError = null }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text("Sign In", color = if (emailTab == 0) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha=0.7f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if (emailTab == 1) accentColor else Color.Transparent).clickable { emailTab = 1; dialogError = null }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text("Register", color = if (emailTab == 1) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha=0.7f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (emailTab == 1) {
                            OutlinedTextField(value = nameField, onValueChange = { nameField = it; dialogError = null }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(), leadingIcon = { Icon(TablerIcons.User, contentDescription = null, modifier=Modifier.size(18.dp)) })
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        OutlinedTextField(value = emailField, onValueChange = { emailField = it; dialogError = null }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), leadingIcon = { Icon(TablerIcons.Mail, contentDescription = null, modifier=Modifier.size(18.dp)) })
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(value = passwordField, onValueChange = { passwordField = it; dialogError = null }, label = { Text("Password (min 6)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(), trailingIcon = { IconButton(onClick = { passwordVisible = !passwordVisible }) { Icon(if (passwordVisible) TablerIcons.EyeOff else TablerIcons.Eye, contentDescription = null, modifier=Modifier.size(18.dp)) } }, leadingIcon = { Icon(TablerIcons.Lock, contentDescription = null, modifier=Modifier.size(18.dp)) })

                        if (emailTab == 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "Forgot Password?",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentColor,
                                    modifier = Modifier
                                        .clickable(enabled = !isEmailLoading) {
                                            if (emailField.isBlank()) {
                                                dialogError = "Please enter your email above first."
                                            } else {
                                                dialogError = null
                                                viewModel.sendPasswordResetEmail(
                                                    email = emailField,
                                                    onSuccess = { msg -> dialogError = msg },
                                                    onError = { err -> dialogError = err }
                                                )
                                            }
                                        }
                                        .padding(vertical = 4.dp, horizontal = 2.dp)
                                )
                            }
                        }

                        if (dialogError != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val isSuccess = dialogError!!.contains("sent", true) || dialogError!!.contains("resent", true)
                            Text(dialogError!!, color = if (isSuccess) Color(0xFF2E7D32) else Color(0xFFFF5252), fontSize = 12.sp, lineHeight = 14.sp, modifier = Modifier.background((if (isSuccess) Color(0xFF2E7D32) else Color(0xFFFF5252)).copy(alpha=0.12f), RoundedCornerShape(8.dp)).padding(10.dp).fillMaxWidth())
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                dialogError = null
                                if (emailTab == 0) {
                                    viewModel.signInWithEmail(emailField, passwordField,
                                        onSuccess = {
                                            showEmailDialog = false
                                            showVerifyScreen = false
                                            Toast.makeText(context, "Welcome back!", Toast.LENGTH_SHORT).show()
                                            BackupSyncState.lastSyncTime = 0L
                                            performSilentSync(context, interactiveLogin = true)
                                        },
                                        onError = { err ->
                                            if (err.contains("not verified", true)) {
                                                verifyEmailSentTo = emailField.trim()
                                                showVerifyScreen = true
                                                dialogError = null
                                            } else {
                                                dialogError = err
                                            }
                                        }
                                    )
                                } else {
                                    viewModel.registerWithEmail(nameField, emailField, passwordField,
                                        onSuccess = { _ ->
                                            verifyEmailSentTo = emailField.trim()
                                            showVerifyScreen = true
                                            dialogError = null
                                        },
                                        onError = { err -> dialogError = err }
                                    )
                                }
                            },
                            enabled = !isEmailLoading,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            shape = CircleShape
                        ) {
                            if (isEmailLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            else Text(if (emailTab == 0) "Sign in with Email" else "Create Account", color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        // If not verified, show verify screen link
                        if (dialogError != null && dialogError!!.contains("not verified", true)) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Your email was in Spam? Check there.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha=0.5f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { if (!isEmailLoading) { showEmailDialog = false; showVerifyScreen = false } }, modifier = Modifier.fillMaxWidth()) { Text("Cancel", color = MaterialTheme.colorScheme.onSurface.copy(alpha=0.6f)) }
                    }
                }
            }
        }
    }
}

internal fun shouldExcludeRawEntryFromBackup(rawJson: String): Boolean {
    if (rawJson.isBlank()) return false
    return runCatching {
        val obj = JSONObject(rawJson)
        obj.optBoolean("isYtmSync", false) && !obj.optBoolean("wasSavedLocally", false)
    }.getOrDefault(false)
}

internal fun normalizeBackupRawEntry(rawJson: String): String {
    if (rawJson.isBlank()) return rawJson
    return runCatching {
        val obj = JSONObject(rawJson)
        if (!obj.has("isYtmSync") && !obj.has("wasSavedLocally")) {
            rawJson
        } else {
            obj.remove("isYtmSync")
            obj.remove("wasSavedLocally")
            obj.toString()
        }
    }.getOrDefault(rawJson)
}

internal fun isRemoteOnlyCollectionSource(source: String?): Boolean {
    val value = source?.trim().orEmpty()
    if (value.isEmpty()) return false
    return value.equals("Spotify", ignoreCase = true) ||
        value.contains("YouTube Sync", ignoreCase = true)
}

suspend fun generateBackupData(context: Context, includeRoom: Boolean = true): JSONObject {
    return withContext(Dispatchers.IO) {
        val backupObj = JSONObject()
        val prefs = context.dataStore.data.first()
        val dataStoreObj = JSONObject()
        val excludedEntitlementKeys = setOf(
            "is_premium",
            "is_premium_plus",
            "subscription_expiry",
            "ad_free_expiry",
            "is_code_applied",
            "has_applied_code",
        )
        prefs.asMap().forEach { (key, value) ->
            if (key.name !in excludedEntitlementKeys) {
                dataStoreObj.put(key.name, value.toString())
            }
        }
        backupObj.put("datastore_prefs", dataStoreObj)

        runCatching {
            backupObj.put("theme_datastore_prefs", com.musicplayer.lytrix.db.ThemePreferencesManager(context).exportToJson())
        }
        runCatching {
            backupObj.put("seasonal_event_prefs", com.musicplayer.lytrix.ui.theme.SeasonalEventManager.exportToJson(context))
        }
        runCatching {
            val widgetPrefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
            val widgetObj = JSONObject()
            widgetPrefs.getString("selected_theme", null)?.let { widgetObj.put("selected_theme", it) }
            if (widgetObj.length() > 0) backupObj.put("widget_prefs", widgetObj)
        }

        val playtimePrefs = context.getSharedPreferences("detailed_playtime", Context.MODE_PRIVATE)
        val playtimeObj = JSONObject()
        playtimePrefs.all.forEach { (k, v) -> playtimeObj.put(k, v.toString()) }
        backupObj.put("detailed_playtime", playtimeObj)

        // Liked Songs - FULL RAW (exclude Spotify & remote-only YTM sync tracks; preserve pre-login local saves)
        val likedSongsPrefs = context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
        val rawLikedIds = likedSongsPrefs.getStringSet("liked_ids", emptySet()) ?: emptySet()
        val exportableLikedIds = rawLikedIds.filterNot { id ->
            if (id.startsWith("spotify_")) return@filterNot true
            val raw = likedSongsPrefs.getString("song_data_$id", "") ?: ""
            shouldExcludeRawEntryFromBackup(raw)
        }
        val likedSongsObj = JSONObject()
        likedSongsObj.put("liked_ids", JSONArray(exportableLikedIds))
        exportableLikedIds.forEach { id ->
            val raw = likedSongsPrefs.getString("song_data_$id", "") ?: ""
            if (raw.isNotEmpty()) likedSongsObj.put("song_data_$id", normalizeBackupRawEntry(raw))
        }
        backupObj.put("online_liked_songs", likedSongsObj)

        // Liked Podcasts, Audiobooks, Downloaded - full raw
        val likedPodcastsPrefs = context.getSharedPreferences("online_liked_podcasts", Context.MODE_PRIVATE)
        val likedPodcastsObj = JSONObject()
        val podIds = likedPodcastsPrefs.getStringSet("liked_ids", emptySet()) ?: emptySet()
        likedPodcastsObj.put("liked_ids", JSONArray(podIds.toList()))
        podIds.forEach { id ->
            val raw = likedPodcastsPrefs.getString("podcast_data_$id", "")
                .takeUnless { it.isNullOrBlank() }
                ?: likedPodcastsPrefs.getString("song_data_$id", "")
                ?: ""
            if (raw.isNotEmpty()) likedPodcastsObj.put("podcast_data_$id", raw)
        }
        backupObj.put("online_liked_podcasts", likedPodcastsObj)

        val likedAudiobooksPrefs = context.getSharedPreferences("online_liked_audiobooks", Context.MODE_PRIVATE)
        val likedAudiobooksObj = JSONObject()
        val abIds = likedAudiobooksPrefs.getStringSet("liked_ids", emptySet()) ?: emptySet()
        likedAudiobooksObj.put("liked_ids", JSONArray(abIds.toList()))
        abIds.forEach { id ->
            val raw = likedAudiobooksPrefs.getString("audiobook_data_$id", "")
                .takeUnless { it.isNullOrBlank() }
                ?: likedAudiobooksPrefs.getString("song_data_$id", "")
                ?: ""
            if (raw.isNotEmpty()) likedAudiobooksObj.put("audiobook_data_$id", raw)
        }
        backupObj.put("online_liked_audiobooks", likedAudiobooksObj)

        val dlMeta = context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE)
        val dlObj = JSONObject()
        dlMeta.all.forEach { (k, v) -> dlObj.put(k, v.toString()) }
        backupObj.put("downloaded_meta", dlObj)

        val dlAbMeta = context.getSharedPreferences("downloaded_audiobooks_meta", Context.MODE_PRIVATE)
        val dlAbObj = JSONObject()
        dlAbMeta.all.forEach { (k, v) -> dlAbObj.put(k, v.toString()) }
        backupObj.put("downloaded_audiobooks_meta", dlAbObj)

        val sourcePrefs = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        listOf("playlist_covers", "playlist_ids", "playlist_time", "playlist_source").forEach { name ->
            val sp = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val obj = JSONObject()
            sp.all.forEach { (k, v) ->
                // Skip Spotify & remote-only YouTube Sync collections (sync live from remote servers)
                if (!isRemoteOnlyCollectionSource(sourcePrefs.getString(k, ""))) {
                    if (v is Long) obj.put(k, v) else obj.put(k, v.toString())
                }
            }
            backupObj.put(name, obj)
        }

        // Playlists - FULL RAW (skip Spotify & remote-only YouTube Sync collections; keep pre-login & Custom)
        val plMetaPrefs = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
        val allPlNames = plMetaPrefs.getStringSet("names", emptySet()) ?: emptySet()
        val plNames = allPlNames.filterNot { name ->
            isRemoteOnlyCollectionSource(sourcePrefs.getString(name, ""))
        }
        backupObj.put("online_playlists_meta", JSONObject().apply { put("names", JSONArray(plNames)) })
        val plDataObj = JSONObject()
        plNames.forEach { name ->
            val sp = context.getSharedPreferences("online_pl_$name", Context.MODE_PRIVATE)
            val o = JSONObject()
            sp.all.forEach { (k, v) -> o.put(k, v.toString()) }
            plDataObj.put(name, o)
        }
        backupObj.put("online_playlists_data", plDataObj)

        // Albums (skip Spotify & remote-only YouTube Sync albums; keep pre-login local saves)
        val alMetaPrefs = context.getSharedPreferences("online_albums_meta", Context.MODE_PRIVATE)
        val allAlNames = alMetaPrefs.getStringSet("names", emptySet()) ?: emptySet()
        val alNames = allAlNames.filterNot { name ->
            isRemoteOnlyCollectionSource(sourcePrefs.getString(name, ""))
        }
        backupObj.put("online_albums_meta", JSONObject().apply { put("names", JSONArray(alNames)) })
        val alDataObj = JSONObject()
        alNames.forEach { name ->
            val sp = context.getSharedPreferences("online_album_$name", Context.MODE_PRIVATE)
            val o = JSONObject()
            sp.all.forEach { (k, v) -> o.put(k, v.toString()) }
            alDataObj.put(name, o)
        }
        backupObj.put("online_albums_data", alDataObj)

        // 🔥 YT Podcasts ব্যাকআপ (New episodes, Continue Listening, এবং remote-only YouTube Sync বাদ দিয়ে আসল শোজ ও Episodes for later)
        val pcMetaPrefs = context.getSharedPreferences("online_podcasts_meta", Context.MODE_PRIVATE)
        val pcNames = (pcMetaPrefs.getStringSet("names", emptySet()) ?: emptySet())
            .filter { name ->
                name.trim().lowercase() !in setOf("new episodes", "continue listening") &&
                    !isRemoteOnlyCollectionSource(sourcePrefs.getString(name, ""))
            }
        val pcMetaObj = JSONObject().apply { 
            put("names", JSONArray(pcNames.toList()))
            val countsObj = JSONObject()
            pcNames.forEach { name ->
                val count = pcMetaPrefs.getInt("count_$name", 0)
                if (count > 0) countsObj.put(name, count)
            }
            if (countsObj.length() > 0) put("counts", countsObj)
            val laterEpisodes = pcMetaPrefs.getStringSet("episodes_for_later_ids", emptySet()) ?: emptySet()
            if (laterEpisodes.isNotEmpty()) put("episodes_for_later_ids", JSONArray(laterEpisodes.toList()))
        }
        backupObj.put("online_podcasts_meta", pcMetaObj)
        val pcDataObj = JSONObject()
        pcNames.forEach { name ->
            val sp = context.getSharedPreferences("online_podcast_$name", Context.MODE_PRIVATE)
            val o = JSONObject()
            sp.all.forEach { (k, v) -> o.put(k, v.toString()) }
            pcDataObj.put(name, o)
        }
        // Always include Episodes for later if present
        val epLaterSp = context.getSharedPreferences("online_podcast_Episodes for later", Context.MODE_PRIVATE)
        if (epLaterSp.all.isNotEmpty()) {
            val o = JSONObject()
            epLaterSp.all.forEach { (k, v) -> o.put(k, v.toString()) }
            pcDataObj.put("Episodes for later", o)
        }
        backupObj.put("online_podcasts_data", pcDataObj)

        val podChanPrefs = context.getSharedPreferences("subscribed_podcast_channels_prefs", Context.MODE_PRIVATE)
        val podChanObj = JSONObject()
        val podChanIds = (podChanPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()).filterNot { id ->
            val raw = podChanPrefs.getString("channel_data_$id", "") ?: ""
            shouldExcludeRawEntryFromBackup(raw)
        }
        podChanObj.put("subscribed_ids", JSONArray(podChanIds))
        podChanIds.forEach { id ->
            val raw = podChanPrefs.getString("channel_data_$id", "") ?: ""
            if (raw.isNotEmpty()) podChanObj.put("channel_data_$id", normalizeBackupRawEntry(raw))
        }
        backupObj.put("subscribed_podcast_channels_prefs", podChanObj)

        // 🔥 Audiobooks ব্যাকআপ (Continue Listening বাদ দিয়ে আসল অডিওবুকস ও Books for later)
        val abMetaPrefs = context.getSharedPreferences("online_audiobooks_meta", Context.MODE_PRIVATE)
        val abNames = (abMetaPrefs.getStringSet("names", emptySet()) ?: emptySet())
            .filter { it.trim().lowercase() != "continue listening" }
        val abMetaObj = JSONObject().apply { 
            put("names", JSONArray(abNames.toList()))
            val laterBooks = abMetaPrefs.getStringSet("books_for_later_ids", emptySet()) ?: emptySet()
            if (laterBooks.isNotEmpty()) put("books_for_later_ids", JSONArray(laterBooks.toList()))
        }
        backupObj.put("online_audiobooks_meta", abMetaObj)
        val abDataObj = JSONObject()
        abNames.forEach { name ->
            val sp = context.getSharedPreferences("online_ab_$name", Context.MODE_PRIVATE)
            val o = JSONObject()
            sp.all.forEach { (k, v) -> o.put(k, v.toString()) }
            abDataObj.put(name, o)
        }
        val bkLaterSp = context.getSharedPreferences("online_ab_Books for later", Context.MODE_PRIVATE)
        if (bkLaterSp.all.isNotEmpty()) {
            val o = JSONObject()
            bkLaterSp.all.forEach { (k, v) -> o.put(k, v.toString()) }
            abDataObj.put("Books for later", o)
        }
        backupObj.put("online_audiobooks_data", abDataObj)

        // 🔥 Custom Shows Playlists ব্যাকআপ
        val showPlMetaPrefs = context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE)
        val showPlNames = showPlMetaPrefs.getStringSet("names", emptySet()) ?: emptySet()
        backupObj.put("online_shows_playlists_meta", JSONObject().apply { put("names", JSONArray(showPlNames.toList())) })
        val showPlDataObj = JSONObject()
        showPlNames.forEach { name ->
            val sp = context.getSharedPreferences("online_show_pl_$name", Context.MODE_PRIVATE)
            val o = JSONObject()
            sp.all.forEach { (k, v) -> o.put(k, v.toString()) }
            showPlDataObj.put(name, o)
        }
        backupObj.put("online_shows_playlists_data", showPlDataObj)

        val artistPrefs = context.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)
        val artistObj = JSONObject()
        val artistIds = (artistPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()).filterNot { id ->
            val raw = artistPrefs.getString("artist_data_$id", "") ?: ""
            shouldExcludeRawEntryFromBackup(raw)
        }
        artistObj.put("subscribed_ids", JSONArray(artistIds))
        artistIds.forEach { id ->
            val raw = artistPrefs.getString("artist_data_$id", "") ?: ""
            if (raw.isNotEmpty()) artistObj.put("artist_data_$id", normalizeBackupRawEntry(raw))
        }
        backupObj.put("subscribed_artists_prefs", artistObj)

        val abAuthorPrefs = context.getSharedPreferences("subscribed_audiobook_authors_prefs", Context.MODE_PRIVATE)
        val abAuthorObj = JSONObject()
        val abAuthorIds = abAuthorPrefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()
        abAuthorObj.put("subscribed_ids", JSONArray(abAuthorIds.toList()))
        abAuthorIds.forEach { id ->
            val raw = abAuthorPrefs.getString("author_data_$id", "") ?: ""
            if (raw.isNotEmpty()) abAuthorObj.put("author_data_$id", raw)
        }
        backupObj.put("subscribed_audiobook_authors_prefs", abAuthorObj)

        val alarmRaw = context.getSharedPreferences("music_alarm_prefs", Context.MODE_PRIVATE).getString("alarms_json_v1", null)
        if (!alarmRaw.isNullOrBlank()) backupObj.put("music_alarm_prefs_json", alarmRaw)
        val sepRaw = context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE).getString("artist_separators_json", null)
        if (!sepRaw.isNullOrBlank()) backupObj.put("artist_separators_json", sepRaw)

        // Room DB - শুধু Local Export এ
        if (includeRoom) {
            try {
                com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
                    .openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
            } catch (_: Exception) {}

            val dbDir = File(context.applicationInfo.dataDir, "databases")
            val dbList = dbDir.listFiles()
            if (dbList != null) {
                val dbFilesObj = JSONObject()
                dbList.forEach { f ->
                    try {
                        val n = f.name
                        if (!f.isFile) return@forEach
                        if (n.endsWith("-wal") || n.endsWith("-shm")) return@forEach
                        if (n.contains("firebase", true) || n.contains("google", true)) return@forEach
                        if (f.length() <= 0L) return@forEach
                        if (!(n.contains("app_database") || f.length() > 10000)) return@forEach
                        val baos = java.io.ByteArrayOutputStream()
                        java.util.zip.GZIPOutputStream(baos).use { gz -> f.inputStream().use { it.copyTo(gz) } }
                        dbFilesObj.put(n + ".gz", android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP))
                    } catch (_: Exception) {}
                }
                if (dbFilesObj.length() > 0) backupObj.put("room_databases", dbFilesObj)
            }
        }
        backupObj
    }
}

suspend fun restoreBackupData(context: Context, backupData: JSONObject, restoreRoom: Boolean = true) {
    withContext(Dispatchers.IO) {
        try {
            com.musicplayer.lytrix.db.AppDatabase.getDatabase(context)
                .openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        } catch (_: Exception) {}
        BackupSyncState.isRestoring = true
        try {
            if (backupData.has("datastore_prefs")) {
                val obj = backupData.getJSONObject("datastore_prefs")
                val preservedKeys = setOf(
                    "current_song_id", "current_position", "last_song_id", "last_song_position",
                    "subscription_expiry", "ad_free_expiry", "is_premium", "is_premium_plus",
                    "is_code_applied", "has_applied_code"
                )
                context.dataStore.edit { prefs ->
                    val keysToRemove = prefs.asMap().keys.filter { it.name !in preservedKeys }
                    keysToRemove.forEach { prefs.remove(it) }
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next(); val v = obj.getString(k)
                        if (k in preservedKeys) continue
                        if (k.startsWith("claimed_task_")) { prefs[booleanPreferencesKey(k)] = v.toBoolean(); continue }
                        when(k) {
                            "daily_task_audio_ms","daily_task_video_ms","audio_ms","video_ms","weekly_ms" -> prefs[longPreferencesKey(k)] = v.toLongOrNull() ?: 0L
                            "daily_task_song_download_count","daily_task_podcast_download_count","daily_task_ad_count","repeat_mode" -> prefs[intPreferencesKey(k)] = v.toIntOrNull() ?: 0
                            "playback_speed","crossfade_duration" -> prefs[floatPreferencesKey(k)] = v.toFloatOrNull() ?: 1f
                            "keep_screen_on","lock_screen_playing","shuffle_mode","use_new_player_design","next_song_transition_animation","player_gestures_enabled","surface_effect_on_search","surface_effect_on_miniplayer","surface_effect_on_tabs","surface_effect_on_now_playing","interactive_snowfall_enabled","interactive_snowfall_on_ledges" -> prefs[booleanPreferencesKey(k)] = v.toBoolean()
                            "last_ad_date","task_tracked_date","app_theme_mode","accent_color","language_code","sort_option","player_style","seekbar_style","seasonal_theme" -> prefs[stringPreferencesKey(k)] = v
                        }
                    }
                }
            }

            if (backupData.has("theme_datastore_prefs")) {
                runCatching {
                    com.musicplayer.lytrix.db.ThemePreferencesManager(context)
                        .restoreFromJson(backupData.getJSONObject("theme_datastore_prefs"))
                }
            }
            if (backupData.has("seasonal_event_prefs")) {
                runCatching {
                    com.musicplayer.lytrix.ui.theme.SeasonalEventManager
                        .restoreFromJson(context, backupData.getJSONObject("seasonal_event_prefs"))
                }
            }
            if (backupData.has("widget_prefs")) {
                runCatching {
                    val wObj = backupData.getJSONObject("widget_prefs")
                    val selected = wObj.optString("selected_theme", "")
                    if (selected.isNotBlank()) {
                        context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
                            .edit()
                            .putString("selected_theme", selected)
                            .apply()
                    }
                }
            }

            val isYtmLoggedIn = com.musicplayer.lytrix.innertube.YouTube.hasLoginCookie()
            val liveSourcePrefsSnapshot = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
            val liveYtmCollectionNames = if (isYtmLoggedIn) {
                liveSourcePrefsSnapshot.all
                    .filterValues { (it as? String)?.contains("YouTube Sync", ignoreCase = true) == true }
                    .keys
                    .toSet()
            } else {
                emptySet()
            }
            val preserveLiveMap = { prefName: String ->
                if (liveYtmCollectionNames.isEmpty()) emptyMap()
                else {
                    val sp = context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                    liveYtmCollectionNames.mapNotNull { k -> sp.all[k]?.let { k to it } }.toMap()
                }
            }
            val preservedCovers = preserveLiveMap("playlist_covers")
            val preservedIds = preserveLiveMap("playlist_ids")
            val preservedTimes = preserveLiveMap("playlist_time")
            val preservedSources = preserveLiveMap("playlist_source")

            if (backupData.has("playlist_covers")) { val o = backupData.getJSONObject("playlist_covers"); val ed = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE).edit(); ed.clear(); o.keys().forEach { k -> ed.putString(k, o.optString(k)) }; preservedCovers.forEach { (k, v) -> if (v is String) ed.putString(k, v) }; ed.commit() }
            if (backupData.has("playlist_ids")) { val o = backupData.getJSONObject("playlist_ids"); val ed = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE).edit(); ed.clear(); o.keys().forEach { k -> ed.putString(k, o.optString(k)) }; preservedIds.forEach { (k, v) -> if (v is String) ed.putString(k, v) }; ed.commit() }
            if (backupData.has("playlist_time")) { val o = backupData.getJSONObject("playlist_time"); val ed = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE).edit(); ed.clear(); o.keys().forEach { k -> ed.putLong(k, o.optLong(k)) }; preservedTimes.forEach { (k, v) -> if (v is Long) ed.putLong(k, v) }; ed.commit() }
            if (backupData.has("playlist_source")) { val o = backupData.getJSONObject("playlist_source"); val ed = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE).edit(); ed.clear(); o.keys().forEach { k -> if (!isRemoteOnlyCollectionSource(o.optString(k))) ed.putString(k, o.optString(k)) }; preservedSources.forEach { (k, v) -> if (v is String) ed.putString(k, v) }; ed.commit() }

            if (backupData.has("detailed_playtime")) { val o = backupData.getJSONObject("detailed_playtime"); val ed = context.getSharedPreferences("detailed_playtime", Context.MODE_PRIVATE).edit(); ed.clear(); o.keys().forEach { k -> try{ ed.putLong(k, o.getString(k).toLong()) }catch(_:Exception){} }; ed.commit() }

            if (backupData.has("online_liked_songs")) {
                val o = backupData.getJSONObject("online_liked_songs")
                val prefs = context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
                val preservedSpotifyIds = if (com.musicplayer.lytrix.spotify.SpotifyPreferencesManager.isLoggedIn(context)) {
                    (prefs.getStringSet("liked_ids", emptySet()) ?: emptySet()).filter { it.startsWith("spotify_") }
                } else emptyList()
                val preservedYtmSyncIds = if (isYtmLoggedIn) {
                    (prefs.getStringSet("liked_ids", emptySet()) ?: emptySet()).filter { id ->
                        val raw = prefs.getString("song_data_$id", "") ?: ""
                        shouldExcludeRawEntryFromBackup(raw)
                    }
                } else emptyList()
                val preservedLiveIds = (preservedSpotifyIds + preservedYtmSyncIds).distinct()
                val preservedLiveData = preservedLiveIds.associateWith { id -> prefs.getString("song_data_$id", "") ?: "" }
                val ed = prefs.edit()
                ed.clear()
                val set = mutableSetOf<String>()
                if (o.has("liked_ids")) {
                    val arr = o.getJSONArray("liked_ids")
                    for (i in 0 until arr.length()) {
                        val id = arr.getString(i)
                        val raw = o.optString("song_data_$id", "")
                        if (!id.startsWith("spotify_") && !shouldExcludeRawEntryFromBackup(raw)) set.add(id)
                    }
                    set.forEach { id -> if (o.has("song_data_$id")) ed.putString("song_data_$id", normalizeBackupRawEntry(o.getString("song_data_$id"))) }
                }
                preservedLiveIds.forEach { id ->
                    set.add(id)
                    val raw = preservedLiveData[id].orEmpty()
                    if (raw.isNotEmpty()) ed.putString("song_data_$id", raw)
                }
                ed.putStringSet("liked_ids", set)
                ed.commit()
            }
            if (backupData.has("online_liked_podcasts")) { val o = backupData.getJSONObject("online_liked_podcasts"); val ed = context.getSharedPreferences("online_liked_podcasts", Context.MODE_PRIVATE).edit(); ed.clear(); if (o.has("liked_ids")) { val arr = o.getJSONArray("liked_ids"); val set = mutableSetOf<String>(); for (i in 0 until arr.length()) set.add(arr.getString(i)); ed.putStringSet("liked_ids", set); set.forEach { id -> val v = o.optString("podcast_data_$id").ifBlank { o.optString("song_data_$id") }; if (v.isNotBlank()) ed.putString("podcast_data_$id", v) } }; ed.commit() }
            if (backupData.has("online_liked_audiobooks")) { val o = backupData.getJSONObject("online_liked_audiobooks"); val ed = context.getSharedPreferences("online_liked_audiobooks", Context.MODE_PRIVATE).edit(); ed.clear(); if (o.has("liked_ids")) { val arr = o.getJSONArray("liked_ids"); val set = mutableSetOf<String>(); for (i in 0 until arr.length()) set.add(arr.getString(i)); ed.putStringSet("liked_ids", set); set.forEach { id -> val v = o.optString("audiobook_data_$id").ifBlank { o.optString("song_data_$id") }; if (v.isNotBlank()) ed.putString("audiobook_data_$id", v) } }; ed.commit() }

            if (backupData.has("downloaded_meta")) { val o = backupData.getJSONObject("downloaded_meta"); val ed = context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE).edit(); ed.clear(); o.keys().forEach { k -> ed.putString(k, o.getString(k)) }; ed.commit() }
            if (backupData.has("downloaded_audiobooks_meta")) { val o = backupData.getJSONObject("downloaded_audiobooks_meta"); val ed = context.getSharedPreferences("downloaded_audiobooks_meta", Context.MODE_PRIVATE).edit(); ed.clear(); o.keys().forEach { k -> ed.putString(k, o.getString(k)) }; ed.commit() }

            val restoreCollectionFamily = { metaPrefName: String, metaJsonKey: String, dataJsonKey: String, songPrefPrefix: String ->
                if (backupData.has(metaJsonKey)) {
                    val meta = backupData.getJSONObject(metaJsonKey)
                    val srcObj = if (backupData.has("playlist_source")) backupData.getJSONObject("playlist_source") else null
                    val existingMetaPrefs = context.getSharedPreferences(metaPrefName, Context.MODE_PRIVATE)
                    val liveNames = if (liveYtmCollectionNames.isEmpty()) emptyList() else {
                        (existingMetaPrefs.getStringSet("names", emptySet()) ?: emptySet()).filter { it in liveYtmCollectionNames }
                    }
                    val liveCounts = liveNames.associateWith { existingMetaPrefs.getInt("count_$it", 0) }
                    val liveEditable = if (metaPrefName == "online_playlists_meta") {
                        liveNames.associateWith { existingMetaPrefs.getBoolean("editable_$it", false) }
                    } else emptyMap()

                    val edMeta = existingMetaPrefs.edit()
                    edMeta.clear()
                    val set = mutableSetOf<String>()
                    if (meta.has("names")) {
                        val arr = meta.getJSONArray("names")
                        for (i in 0 until arr.length()) {
                            val itemName = arr.getString(i)
                            if (!isRemoteOnlyCollectionSource(srcObj?.optString(itemName, ""))) {
                                set.add(itemName)
                            }
                        }
                        if (backupData.has(dataJsonKey)) {
                            val dataObj = backupData.getJSONObject(dataJsonKey)
                            set.forEach { name ->
                                if (dataObj.has(name)) {
                                    val colObj = dataObj.getJSONObject(name)
                                    val ed = context.getSharedPreferences("$songPrefPrefix$name", Context.MODE_PRIVATE).edit()
                                    ed.clear()
                                    colObj.keys().forEach { kk -> ed.putString(kk, colObj.getString(kk)) }
                                    ed.commit()
                                }
                            }
                        }
                    }
                    liveNames.forEach { name ->
                        set.add(name)
                        val count = liveCounts[name] ?: 0
                        if (count > 0) edMeta.putInt("count_$name", count)
                        if (metaPrefName == "online_playlists_meta") {
                            edMeta.putBoolean("editable_$name", liveEditable[name] ?: false)
                        }
                    }
                    edMeta.putStringSet("names", set)
                    edMeta.commit()
                }
            }
            restoreCollectionFamily("online_playlists_meta", "online_playlists_meta", "online_playlists_data", "online_pl_")
            restoreCollectionFamily("online_albums_meta", "online_albums_meta", "online_albums_data", "online_album_")

            // 🔥 Custom Shows Playlists রিস্টোর
            if (backupData.has("online_shows_playlists_meta")) {
                val meta = backupData.getJSONObject("online_shows_playlists_meta")
                val edMeta = context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE).edit()
                edMeta.clear()
                if (meta.has("names")) {
                    val arr = meta.getJSONArray("names"); val set = mutableSetOf<String>(); for (i in 0 until arr.length()) set.add(arr.getString(i))
                    edMeta.putStringSet("names", set)
                    if (backupData.has("online_shows_playlists_data")) {
                        val dataObj = backupData.getJSONObject("online_shows_playlists_data")
                        set.forEach { name ->
                            if (dataObj.has(name)) {
                                val plObj = dataObj.getJSONObject(name)
                                val ed = context.getSharedPreferences("online_show_pl_$name", Context.MODE_PRIVATE).edit()
                                ed.clear()
                                plObj.keys().forEach { kk -> ed.putString(kk, plObj.getString(kk)) }
                                ed.commit()
                            }
                        }
                    }
                }
                edMeta.commit()
            }
            // 🔥 YT Podcasts রিস্টোর
            if (backupData.has("online_podcasts_meta")) {
                val meta = backupData.getJSONObject("online_podcasts_meta")
                val srcObj = if (backupData.has("playlist_source")) backupData.getJSONObject("playlist_source") else null
                val existingMetaPrefs = context.getSharedPreferences("online_podcasts_meta", Context.MODE_PRIVATE)
                val livePodcastNames = if (liveYtmCollectionNames.isEmpty()) emptyList() else {
                    (existingMetaPrefs.getStringSet("names", emptySet()) ?: emptySet()).filter { it in liveYtmCollectionNames }
                }
                val livePodcastCounts = livePodcastNames.associateWith { existingMetaPrefs.getInt("count_$it", 0) }
                val edMeta = existingMetaPrefs.edit()
                edMeta.clear()
                val laterEd = context.getSharedPreferences("online_podcast_Episodes for later", Context.MODE_PRIVATE).edit()
                laterEd.clear()
                val set = mutableSetOf<String>()
                if (meta.has("names")) {
                    val arr = meta.getJSONArray("names")
                    for (i in 0 until arr.length()) {
                        val pcName = arr.getString(i)
                        if (!isRemoteOnlyCollectionSource(srcObj?.optString(pcName, ""))) {
                            set.add(pcName)
                        }
                    }
                    if (backupData.has("online_podcasts_data")) {
                        val dataObj = backupData.getJSONObject("online_podcasts_data")
                        set.forEach { name -> if (dataObj.has(name)) { val pcObj = dataObj.getJSONObject(name); val ed = context.getSharedPreferences("online_podcast_$name", Context.MODE_PRIVATE).edit(); ed.clear(); pcObj.keys().forEach { kk -> ed.putString(kk, pcObj.getString(kk)) }; ed.commit() } }
                        if (dataObj.has("Episodes for later")) { val pcObj = dataObj.getJSONObject("Episodes for later"); pcObj.keys().forEach { kk -> laterEd.putString(kk, pcObj.getString(kk)) } }
                    }
                    val countsObj = meta.optJSONObject("counts")
                    if (countsObj != null) {
                        set.forEach { name ->
                            val count = countsObj.optInt(name, 0)
                            if (count > 0) edMeta.putInt("count_$name", count)
                        }
                    }
                }
                livePodcastNames.forEach { name ->
                    set.add(name)
                    val count = livePodcastCounts[name] ?: 0
                    if (count > 0) edMeta.putInt("count_$name", count)
                }
                edMeta.putStringSet("names", set)
                laterEd.commit()
                if (meta.has("episodes_for_later_ids")) {
                    val arr = meta.getJSONArray("episodes_for_later_ids"); val laterSet = mutableSetOf<String>(); for (i in 0 until arr.length()) laterSet.add(arr.getString(i))
                    edMeta.putStringSet("episodes_for_later_ids", laterSet)
                }
                edMeta.commit()
            }
            if (backupData.has("subscribed_podcast_channels_prefs")) {
                val o = backupData.getJSONObject("subscribed_podcast_channels_prefs")
                val prefs = context.getSharedPreferences("subscribed_podcast_channels_prefs", Context.MODE_PRIVATE)
                val preservedYtmPodChans = if (isYtmLoggedIn) {
                    (prefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()).filter { id ->
                        val raw = prefs.getString("channel_data_$id", "") ?: ""
                        shouldExcludeRawEntryFromBackup(raw)
                    }
                } else emptyList()
                val preservedYtmPodChanData = preservedYtmPodChans.associateWith { id -> prefs.getString("channel_data_$id", "") ?: "" }
                val ed = prefs.edit()
                ed.clear()
                val set = mutableSetOf<String>()
                if (o.has("subscribed_ids")) {
                    val arr = o.getJSONArray("subscribed_ids")
                    for (i in 0 until arr.length()) {
                        val id = arr.getString(i)
                        val raw = o.optString("channel_data_$id", "")
                        if (!shouldExcludeRawEntryFromBackup(raw)) set.add(id)
                    }
                    set.forEach { id ->
                        if (o.has("channel_data_$id")) {
                            ed.putString("channel_data_$id", normalizeBackupRawEntry(o.getString("channel_data_$id")))
                        }
                    }
                }
                preservedYtmPodChans.forEach { id ->
                    set.add(id)
                    val raw = preservedYtmPodChanData[id].orEmpty()
                    if (raw.isNotEmpty()) ed.putString("channel_data_$id", raw)
                }
                ed.putStringSet("subscribed_ids", set)
                ed.commit()
            }

            // 🔥 Audiobooks রিস্টোর
            if (backupData.has("online_audiobooks_meta")) {
                val meta = backupData.getJSONObject("online_audiobooks_meta")
                val edMeta = context.getSharedPreferences("online_audiobooks_meta", Context.MODE_PRIVATE).edit()
                edMeta.clear()
                val laterAbEd = context.getSharedPreferences("online_ab_Books for later", Context.MODE_PRIVATE).edit()
                laterAbEd.clear()
                if (meta.has("names")) {
                    val arr = meta.getJSONArray("names"); val set = mutableSetOf<String>(); for (i in 0 until arr.length()) set.add(arr.getString(i))
                    edMeta.putStringSet("names", set)
                    if (backupData.has("online_audiobooks_data")) {
                        val dataObj = backupData.getJSONObject("online_audiobooks_data")
                        set.forEach { name -> if (dataObj.has(name)) { val abObj = dataObj.getJSONObject(name); val ed = context.getSharedPreferences("online_ab_$name", Context.MODE_PRIVATE).edit(); ed.clear(); abObj.keys().forEach { kk -> ed.putString(kk, abObj.getString(kk)) }; ed.commit() } }
                        if (dataObj.has("Books for later")) { val abObj = dataObj.getJSONObject("Books for later"); abObj.keys().forEach { kk -> laterAbEd.putString(kk, abObj.getString(kk)) } }
                    }
                }
                laterAbEd.commit()
                if (meta.has("books_for_later_ids")) {
                    val arr = meta.getJSONArray("books_for_later_ids"); val set = mutableSetOf<String>(); for (i in 0 until arr.length()) set.add(arr.getString(i))
                    edMeta.putStringSet("books_for_later_ids", set)
                }
                edMeta.commit()
            }
            if (backupData.has("subscribed_audiobook_authors_prefs")) {
                val o = backupData.getJSONObject("subscribed_audiobook_authors_prefs"); val ed = context.getSharedPreferences("subscribed_audiobook_authors_prefs", Context.MODE_PRIVATE).edit()
                ed.clear()
                if (o.has("subscribed_ids")) { val arr = o.getJSONArray("subscribed_ids"); val set = mutableSetOf<String>(); for (i in 0 until arr.length()) set.add(arr.getString(i)); ed.putStringSet("subscribed_ids", set); set.forEach { id -> if (o.has("author_data_$id")) ed.putString("author_data_$id", o.getString("author_data_$id")) } }; ed.commit()
            }
            if (backupData.has("downloaded_audiobooks_meta")) {
                val o = backupData.getJSONObject("downloaded_audiobooks_meta"); val ed = context.getSharedPreferences("downloaded_audiobooks_meta", Context.MODE_PRIVATE).edit(); ed.clear(); o.keys().forEach { k -> ed.putString(k, o.getString(k)) }; ed.commit()
            }
            if (backupData.has("music_alarm_prefs_json")) {
                val rawAlarm = backupData.getString("music_alarm_prefs_json")
                if (runCatching { JSONArray(rawAlarm) }.isSuccess) {
                    context.getSharedPreferences("music_alarm_prefs", Context.MODE_PRIVATE).edit().putString("alarms_json_v1", rawAlarm).commit()
                    runCatching { com.musicplayer.lytrix.alarm.MusicAlarmScheduler.rescheduleAll(context) }
                }
            } else if (backupData.has("datastore_prefs")) {
                context.getSharedPreferences("music_alarm_prefs", Context.MODE_PRIVATE).edit().clear().commit()
                runCatching { com.musicplayer.lytrix.alarm.MusicAlarmScheduler.rescheduleAll(context) }
            }
            if (backupData.has("artist_separators_json")) {
                context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE).edit().putString("artist_separators_json", backupData.getString("artist_separators_json")).commit()
            } else if (backupData.has("datastore_prefs")) {
                context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE).edit().remove("artist_separators_json").commit()
            }
            if (backupData.has("subscribed_artists_prefs")) {
                val o = backupData.getJSONObject("subscribed_artists_prefs")
                val prefs = context.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)
                val preservedYtmArtistIds = if (isYtmLoggedIn) {
                    (prefs.getStringSet("subscribed_ids", emptySet()) ?: emptySet()).filter { id ->
                        val raw = prefs.getString("artist_data_$id", "") ?: ""
                        shouldExcludeRawEntryFromBackup(raw)
                    }
                } else emptyList()
                val preservedYtmArtistData = preservedYtmArtistIds.associateWith { id -> prefs.getString("artist_data_$id", "") ?: "" }
                val ed = prefs.edit()
                ed.clear()
                val set = mutableSetOf<String>()
                if (o.has("subscribed_ids")) {
                    val arr = o.getJSONArray("subscribed_ids")
                    for (i in 0 until arr.length()) {
                        val id = arr.getString(i)
                        val raw = o.optString("artist_data_$id", "")
                        if (!shouldExcludeRawEntryFromBackup(raw)) set.add(id)
                    }
                    set.forEach { id ->
                        if (o.has("artist_data_$id")) {
                            ed.putString("artist_data_$id", normalizeBackupRawEntry(o.getString("artist_data_$id")))
                        }
                    }
                }
                preservedYtmArtistIds.forEach { id ->
                    set.add(id)
                    val raw = preservedYtmArtistData[id].orEmpty()
                    if (raw.isNotEmpty()) ed.putString("artist_data_$id", raw)
                }
                ed.putStringSet("subscribed_ids", set)
                ed.commit()
            }
            if (restoreRoom && backupData.has("room_databases")) {
                try { com.musicplayer.lytrix.db.AppDatabase.closeDatabase() } catch (_: Exception) {}
                val dbFilesObj = backupData.getJSONObject("room_databases")
                val dbDir = File(context.applicationInfo.dataDir, "databases"); if (!dbDir.exists()) dbDir.mkdirs()
                dbFilesObj.keys().forEach { fileName ->
                    try {
                        val isGz = fileName.endsWith(".gz")
                        val realName = if (isGz) fileName.removeSuffix(".gz") else fileName
                        File(dbDir, "$realName-wal").delete()
                        File(dbDir, "$realName-shm").delete()
                        val raw = android.util.Base64.decode(dbFilesObj.getString(fileName), android.util.Base64.DEFAULT)
                        val bytes = if (isGz) {
                            java.util.zip.GZIPInputStream(java.io.ByteArrayInputStream(raw)).use { it.readBytes() }
                        } else raw
                        File(dbDir, realName).writeBytes(bytes)
                    } catch (_: Exception) {}
                }
            }
        } finally {
            BackupSyncState.isRestoring = false
        }
    }
}
private fun Color.blendWith(other: Color, ratio: Float): Color {
    val r = this.red * (1 - ratio) + other.red * ratio
    val g = this.green * (1 - ratio) + other.green * ratio
    val b = this.blue * (1 - ratio) + other.blue * ratio
    return Color(r, g, b, this.alpha)
}

@Composable
fun AppThemePreview(
    appThemeMode: String,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    val darkTheme = when (appThemeMode) {
        "Dark" -> true
        "Light" -> false
        else -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        darkTheme -> darkColorScheme(
            primary = accentColor,
            secondary = accentColor,
            background = Color(0xFF101010).blendWith(accentColor, 0.05f),
            surface = Color(0xFF1E1E1E).blendWith(accentColor, 0.10f),
            surfaceVariant = Color(0xFF2C2C2C).blendWith(accentColor, 0.15f),
            surfaceContainer = Color(0xFF1E1E1E).blendWith(accentColor, 0.10f),
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color(0xFFAAAAAA)
        )
        else -> lightColorScheme(
            primary = accentColor,
            secondary = accentColor,
            background = Color(0xFFFDFDFD).blendWith(accentColor, 0.05f),
            surface = Color(0xFFFFFFFF).blendWith(accentColor, 0.10f),
            surfaceVariant = Color(0xFFF0F0F0).blendWith(accentColor, 0.15f),
            surfaceContainer = Color(0xFFFFFFFF).blendWith(accentColor, 0.10f),
            onBackground = Color(0xFF1A1A1A),
            onSurface = Color(0xFF1A1A1A),
            onSurfaceVariant = Color(0xFF666666)
        )
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(
    viewModel: SettingsViewModel,
    playerViewModel: PlayerViewModel,
    onNavigateBack: () -> Unit
) {
    val appThemeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()
    val accentColorHex by viewModel.accentColor.collectAsStateWithLifecycle()
    val gridViewSize by viewModel.gridViewSize.collectAsStateWithLifecycle()
    val currentPremiumTheme by playerViewModel.playerTheme.collectAsStateWithLifecycle()

    val accentColor = try { Color(android.graphics.Color.parseColor(accentColorHex.replace("0xFF", "#"))) } catch (e: Exception) { Color(0xFF3182CE) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themeDataStore = remember(context) { DataStoreManager(context) }
    val playerStyle by themeDataStore.playerStyleFlow.collectAsState(initial = DataStoreManager.PLAYER_STYLE_MATERIAL3)
    val nowPlayingStyles = remember {
        listOf(
            Triple(DataStoreManager.PLAYER_STYLE_MATERIAL3, "Material 3", "Clean classic layout"),
            Triple(DataStoreManager.PLAYER_STYLE_M3_EXPRESSIVE, "M3 Expressive", "Wavy & morphing"),
            Triple(DataStoreManager.PLAYER_STYLE_APPLE_MUSIC, "Apple Music", "Blurred glass lyrics"),
            Triple(DataStoreManager.PLAYER_STYLE_CINEMA, "Cinema", "Full-bleed immersive"),
        )
    }
    val widgetPrefs = remember(context) { context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE) }
    var selectedFloatingTheme by remember {
        mutableStateOf(widgetPrefs.getString("selected_theme", "Cartoon") ?: "Cartoon")
    }
    val floatingPlayerThemes = remember {
        listOf(
            "None (Classic)" to "Clean dark pill",
            "Cartoon" to "Animated character",
            "Ocean Wave" to "Deep cyan waves",
            "Neon Gradient" to "Violet pink glow",
        )
    }
    var showAppIconDialog by remember { mutableStateOf(false) }
    var currentAppIcon by remember { mutableStateOf(com.musicplayer.lytrix.appicon.AppIconManager.getCurrentIcon(context)) }

    val premiumThemes = listOf(
        "Solid Default" to Color.Gray,
        "Cyber City" to Color(0xFF9D4EDD),
        "Campside Rain" to Color(0xFF10B981),
        "Cat Rain" to Color(0xFF3B82F6),
        "Cartoon Walk" to Color(0xFFF59E0B),
        "Summer Home" to Color(0xFFEC4899),
        "Summer Village" to Color(0xFFFF4500),
        "Snowy Home" to Color(0xFF00BFFF)
    )
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                val flag = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flag)
            } catch (e: Exception) {}
            viewModel.setCustomBackgroundUri(uri.toString())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(getString("theme"), color = MaterialTheme.colorScheme.onBackground) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(TablerIcons.ArrowLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground) } },
                actions = {
                    Row(modifier = Modifier.padding(end = 16.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f))) {
                        IconButton(onClick = { viewModel.setGridViewSize(1) }) { Icon(painterResource(R.drawable.ic_list_view), contentDescription = "List View", tint = if(gridViewSize == 1) accentColor else Color.Gray) }
                        IconButton(onClick = { viewModel.setGridViewSize(2) }) { Icon(painterResource(R.drawable.ic_grid_view), contentDescription = "2-Column Grid", tint = if(gridViewSize == 2) accentColor else Color.Gray) }
                        IconButton(onClick = { viewModel.setGridViewSize(3) }) { Icon(painterResource(R.drawable.ic_grid_3x3), contentDescription = "3-Column Grid", tint = if(gridViewSize == 3) accentColor else Color.Gray) }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            com.musicplayer.lytrix.ui.component.AmbientThemeGlow(
                tint = accentColor,
                intensity = 0.22f
            )
            Column(modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())) {
            val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { 4 })

            Box(modifier = Modifier.height(380.dp)) {
                AppThemePreview(appThemeMode = appThemeMode, accentColor = accentColor) {
                    val layoutMode = when (gridViewSize) { 1 -> LayoutMode.LIST; 2 -> LayoutMode.GRID_2; else -> LayoutMode.GRID_3 }
                    androidx.compose.foundation.pager.HorizontalPager(
                        state = pagerState, modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(vertical = 16.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp), pageSpacing = 16.dp
                    ) { page ->
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            ElevatedCard(
                                modifier = Modifier.fillMaxHeight().aspectRatio(9f / 19f, matchHeightConstraintsFirst = true),
                                shape = RoundedCornerShape(24.dp), elevation = CardDefaults.elevatedCardElevation(defaultElevation = 12.dp),
                                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.background)
                            ) {
                                BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    val scale = minOf(maxWidth / 360.dp, maxHeight / 760.dp)
                                    Box(modifier = Modifier.requiredSize(360.dp, 760.dp).graphicsLayer(scaleX = scale, scaleY = scale, transformOrigin = TransformOrigin(0.5f, 0.5f))) {
                                        MockAppLayout(accentColor = accentColor, currentTab = page) {
                                            when (page) { 0 -> MockSongsTab(layoutMode, accentColor); 1 -> MockPlaylistsTab(layoutMode, accentColor); 2 -> MockArtistsTab(layoutMode, accentColor); 3 -> MockAlbumsTab(layoutMode, accentColor) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Premium Themes", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
                        Box(modifier = Modifier.background(accentColor.copy(alpha = 0.2f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("LIVE", color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 24.dp)) {
                        items(premiumThemes) { (themeName, dotColor) ->
                            val isSelected = currentPremiumTheme == themeName
                            val isFreeTheme = themeName == "Solid Default"
                            var isPremiumUser by remember { mutableStateOf(false) }

                            LaunchedEffect(Unit) {
                                isPremiumUser = com.musicplayer.lytrix.ui.AdManager.hasPremiumFeatures(context)
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (isFreeTheme || isPremiumUser) {
                                            playerViewModel.setPlayerTheme(themeName)
                                            AnalyticsManager.logThemeChanged(themeName)
                                        } else {
                                            Toast.makeText(context, "Please activate Premium to unlock this theme!", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .background(if (isSelected) accentColor.copy(alpha = 0.15f) else Color.Transparent)
                                    .padding(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp).clip(CircleShape).background(if (isSelected) accentColor else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(dotColor))
                                    if (!isFreeTheme && !isPremiumUser) {
                                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha=0.4f)))
                                        Icon(TablerIcons.Lock, contentDescription = "Locked", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = themeName.replace(" ", "\n"), fontSize = 10.sp,
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center, lineHeight = 12.sp
                                )
                            }
                        }
                    }

                    Text(getString("app_theme_mode"), color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(bottom = 8.dp), fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Color.Black.copy(alpha = 0.5f)), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("Dark" to getString("dark"), "Light" to getString("light"), "System" to getString("system")).forEach { (modeStr, displayName) ->
                            val isSelected = appThemeMode == modeStr
                            Box(
                                modifier = Modifier.weight(1f).clickable { viewModel.setAppThemeMode(modeStr) }.background(if (isSelected) accentColor else Color.Transparent).padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(text = displayName, color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface) }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(getString("accent_color"), color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(bottom = 12.dp), fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                        item {
                            Box(
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f)).clickable { pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                contentAlignment = Alignment.Center
                            ) { Icon(TablerIcons.Photo, contentDescription = "Gallery", tint = MaterialTheme.colorScheme.onBackground) }
                        }
                        val colors = listOf("0xFF3182CE", "0xFFE53E3E", "0xFFD69E2E", "0xFF38A169", "0xFF4FD1C5", "0xFF805AD5", "0xFFD53F8C")
                        items(colors) { hex ->
                            val parsedColor = try { Color(android.graphics.Color.parseColor(hex.replace("0xFF", "#"))) } catch(e:Exception) { MaterialTheme.colorScheme.onBackground }
                            Box(
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(parsedColor).clickable { viewModel.setAccentColor(hex); viewModel.setCustomBackgroundUri("") },
                                contentAlignment = Alignment.Center
                            ) { if (accentColorHex == hex) Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onBackground)) }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val currentNowPlayingStyle = nowPlayingStyles.firstOrNull { it.first == playerStyle } ?: nowPlayingStyles.first()
                    var showNowPlayingDesignSheet by remember { mutableStateOf(false) }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Now Playing Design", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Choose the full-screen player screen layout", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                        Box(modifier = Modifier.background(accentColor.copy(alpha = 0.16f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("PLAYER", color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showNowPlayingDesignSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accentColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = TablerIcons.PlayerPlay,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentNowPlayingStyle.second,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${currentNowPlayingStyle.third} • Tap to change",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = TablerIcons.ChevronRight,
                                contentDescription = "Select Now Playing design",
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (showNowPlayingDesignSheet) {
                        ModalBottomSheet(
                            onDismissRequest = { showNowPlayingDesignSheet = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .padding(bottom = 28.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Now Playing Design",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Choose how the full-screen audio player looks",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                                nowPlayingStyles.forEach { (styleKey, styleTitle, styleSub) ->
                                    val isSelected = playerStyle == styleKey
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (isSelected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable {
                                                scope.launch { themeDataStore.setPlayerStyle(styleKey) }
                                                showNowPlayingDesignSheet = false
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (isSelected) accentColor.copy(alpha = 0.2f)
                                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = TablerIcons.PlayerPlay,
                                                    contentDescription = null,
                                                    tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = styleTitle,
                                                    fontSize = 15.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = styleSub,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = {
                                                    scope.launch { themeDataStore.setPlayerStyle(styleKey) }
                                                    showNowPlayingDesignSheet = false
                                                },
                                                colors = RadioButtonDefaults.colors(selectedColor = accentColor)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Floating Player Themes", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Applies to the overlay floating mini-player pill", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                        Box(modifier = Modifier.background(accentColor.copy(alpha = 0.16f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("FLOATING", color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                        items(floatingPlayerThemes) { (themeName, subtitle) ->
                            val isSelected = selectedFloatingTheme == themeName
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, accentColor) else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
                                modifier = Modifier
                                    .width(156.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        selectedFloatingTheme = themeName
                                        widgetPrefs.edit().putString("selected_theme", themeName).apply()
                                    }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF141418)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        FloatingWidgetMockup(themeName = themeName, accentColor = accentColor)
                                        if (isSelected) {
                                            Icon(
                                                imageVector = TablerIcons.Check,
                                                contentDescription = "Selected",
                                                tint = accentColor,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = themeName,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subtitle,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showAppIconDialog = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(currentAppIcon.previewBg),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Image(
                                    painter = painterResource(currentAppIcon.previewDrawableRes),
                                    contentDescription = currentAppIcon.title,
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "App Icon Style",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${currentAppIcon.title} • Tap to switch launcher & widget icon",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = TablerIcons.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    if (showAppIconDialog) {
        com.musicplayer.lytrix.ui.component.AppIconPickerDialog(
            accentColor = accentColor,
            onDismiss = { showAppIconDialog = false },
            onIconChanged = { currentAppIcon = it }
        )
    }
}
}

@Composable
fun PlaytimeScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    com.musicplayer.lytrix.ui.stats.StatisticsScreen(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    onNavigateToUpdates: (() -> Unit)? = null
) {
    com.musicplayer.lytrix.ui.screens.settings.AboutScreen(
        title = getString("about_lytrix_player"),
        onNavigateBack = onNavigateBack,
        onNavigateToUpdates = onNavigateToUpdates,
    )
}

@Composable
fun MockAlbumArt(size: androidx.compose.ui.unit.Dp = 50.dp, icon: ImageVector = TablerIcons.PlayerPlay, cornerRadius: androidx.compose.ui.unit.Dp = 12.dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(cornerRadius)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.5f)) }
}

@Composable
fun MockSongRow(title: String, artist: String, showLyrics: Boolean = false, isSelected: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        MockAlbumArt(56.dp, cornerRadius = 12.dp)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showLyrics) {
                    Box(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)) {
                        Text("LYRICS", color = MaterialTheme.colorScheme.primary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(artist, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1)
            }
        }
        Icon(TablerIcons.DotsVertical, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun MockArtistRow(title: String, subtitle1: String, subtitle2: String?, tracks: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        MockAlbumArt(72.dp, icon = TablerIcons.User, cornerRadius = 16.dp)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(TablerIcons.Music, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(subtitle1, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1)
            }
            if (subtitle2 != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(TablerIcons.Music, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(subtitle2, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1)
                }
            }
        }
        Text(tracks, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

@Composable
fun MockAlbumRow(title: String, subtitle: String, tracks: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        MockAlbumArt(72.dp, icon = TablerIcons.Disc, cornerRadius = 16.dp)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(TablerIcons.Music, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        }
        Text(tracks, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

@Composable
fun MockGridCard(title: String, subtitle: String, extra: String? = null, icon: ImageVector = TablerIcons.Disc) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().aspectRatio(0.9f),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(
                    modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha=0.5f)) }
                if (extra != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(extra, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (title != "Playlists") {
                    Icon(TablerIcons.Music, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(10.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}

@Composable
fun MockAppLayout(accentColor: Color, currentTab: Int, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text("LIBRARY", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = accentColor, letterSpacing = 1.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Lytrix Player", fontWeight = FontWeight.Medium, fontSize = 24.sp, color = MaterialTheme.colorScheme.onBackground)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(TablerIcons.Dots, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Icon(TablerIcons.Settings, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f).height(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.CenterStart) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(TablerIcons.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Search...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Icon(TablerIcons.ArrowsSort, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
            }
        }

        val tabs = listOf(getString("songs"), getString("playlists"), getString("artists"), getString("albums"))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            tabs.forEachIndexed { index, title ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = title, fontWeight = if (currentTab == index) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 14.sp, color = if (currentTab == index) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    if (currentTab == index) Box(modifier = Modifier.fillMaxWidth(0.6f).height(2.dp).background(accentColor))
                    else Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(Color.Transparent))
                }
            }
        }
        Box(modifier = Modifier.weight(1f)) { content() }
        Box(modifier = Modifier.padding(bottom = 16.dp, start = 16.dp, end = 16.dp)) {
            Card(modifier = Modifier.fillMaxWidth(), shape = CircleShape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    MockAlbumArt(40.dp, cornerRadius = 20.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("JONY - Lali ...", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                        Text("MUSIC KING", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1)
                    }
                    Icon(TablerIcons.PlayerSkipBack, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(TablerIcons.PlayerPlay, contentDescription = null, tint = accentColor, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(TablerIcons.PlayerSkipForward, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

@Composable
fun MockSongsTab(layoutMode: LayoutMode, accentColor: Color) {
    when (layoutMode) {
        LayoutMode.LIST -> {
            androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 16.dp), userScrollEnabled = false) {
                items(1) { MockSongRow("Midnight City", "Generic Band", showLyrics = true) }
                items(1) { MockSongRow("Neon Dreams", "The Melodies", showLyrics = false) }
                items(1) { MockSongRow("Ocean Waves", "Chill Sounds", showLyrics = false) }
                items(1) { MockSongRow("Lo-Fi Chill", "Unknown Artist", showLyrics = false) }
                items(1) { MockSongRow("Acoustic Sunset", "The Melodies", showLyrics = true) }
            }
        }
        LayoutMode.GRID_2 -> {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2), modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), userScrollEnabled = false
            ) {
                items(1) { MockGridCard(title = "Midnight City", subtitle = "Generic Band", icon = TablerIcons.Music) }
                items(1) { MockGridCard(title = "Neon Dreams", subtitle = "The Melodies", icon = TablerIcons.Music) }
                items(1) { MockGridCard(title = "Ocean Waves", subtitle = "Chill Sounds", icon = TablerIcons.Music) }
                items(1) { MockGridCard(title = "Lo-Fi Chill", subtitle = "Unknown Artist", icon = TablerIcons.Music) }
            }
        }
        LayoutMode.GRID_3 -> {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3), modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), userScrollEnabled = false
            ) {
                items(1) { MockGridCard(title = "Midnight City", subtitle = "Generic Band", icon = TablerIcons.Music) }
                items(1) { MockGridCard(title = "Neon Dreams", subtitle = "The Melodies", icon = TablerIcons.Music) }
                items(1) { MockGridCard(title = "Ocean Waves", subtitle = "Chill Sounds", icon = TablerIcons.Music) }
                items(1) { MockGridCard(title = "Lo-Fi Chill", subtitle = "Unknown Artist", icon = TablerIcons.Music) }
                items(1) { MockGridCard(title = "Acoustic Sunset", subtitle = "The Melodies", icon = TablerIcons.Music) }
                items(1) { MockGridCard(title = "Electric Night", subtitle = "Generic Band", icon = TablerIcons.Music) }
            }
        }
    }
}

@Composable
fun MockPlaylistListCard(title: String, tracks: String, icon: ImageVector, color1: Color, color2: Color) {
    Box(
        modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(color1, color2))).padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column { Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp); Spacer(modifier = Modifier.height(4.dp)); Text(tracks, color = Color.White.copy(alpha=0.8f), fontSize = 12.sp) }
        }
    }
}

@Composable
fun MockPlaylistColorCard(title: String, tracks: String, icon: ImageVector, color1: Color, color2: Color) {
    Box(
        modifier = Modifier.fillMaxWidth().aspectRatio(0.9f).clip(RoundedCornerShape(16.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(color1, color2))).padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 2)
            Spacer(modifier = Modifier.height(4.dp))
            Text(tracks, color = Color.White.copy(alpha=0.8f), fontSize = 12.sp)
        }
    }
}

@Composable
fun MockPlaylistsTab(layoutMode: LayoutMode, accentColor: Color) {
    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(48.dp).clip(CircleShape).background(accentColor), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(TablerIcons.Plus, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary); Spacer(modifier = Modifier.width(8.dp)); Text("Add new", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Medium) }
        }
        Spacer(modifier = Modifier.height(16.dp))
        when (layoutMode) {
            LayoutMode.LIST -> {
                androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), userScrollEnabled = false) {
                    item { MockPlaylistListCard(getString("liked_songs"), "20 ${getString("tracks")}", TablerIcons.Heart, Color(0xFFF94B73), Color(0xFFCE0A42)) }
                    item { MockPlaylistListCard(getString("recently_played"), "45 ${getString("tracks")}", TablerIcons.History, Color(0xFF56A8F4), Color(0xFF2C6ED5)) }
                    item { MockPlaylistListCard(getString("most_played"), "15 ${getString("tracks")}", TablerIcons.ChartBar, Color(0xFF45C088), Color(0xFF168153)) }
                    item {
                        ElevatedCard(modifier = Modifier.fillMaxWidth().height(80.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)) {
                            Row(modifier = Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(TablerIcons.Playlist, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(16.dp))
                                Column { Text(getString("songs"), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp); Spacer(modifier = Modifier.height(4.dp)); Text("50 ${getString("tracks")}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp) }
                            }
                        }
                    }
                }
            }
            LayoutMode.GRID_2, LayoutMode.GRID_3 -> {
                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(columns = if (layoutMode == LayoutMode.GRID_3) androidx.compose.foundation.lazy.grid.GridCells.Fixed(3) else androidx.compose.foundation.lazy.grid.GridCells.Fixed(2), modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), userScrollEnabled = false) {
                    item { MockPlaylistColorCard(getString("liked_songs"), "20 ${getString("tracks")}", TablerIcons.Heart, Color(0xFFF94B73), Color(0xFFCE0A42)) }
                    item { MockPlaylistColorCard(getString("recently_played"), "45 ${getString("tracks")}", TablerIcons.History, Color(0xFF56A8F4), Color(0xFF2C6ED5)) }
                    item { MockPlaylistColorCard(getString("most_played"), "15 ${getString("tracks")}", TablerIcons.ChartBar, Color(0xFF45C088), Color(0xFF168153)) }
                    item {
                        ElevatedCard(modifier = Modifier.fillMaxWidth().aspectRatio(0.9f), shape = RoundedCornerShape(16.dp), colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)) {
                            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                                Icon(TablerIcons.Playlist, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(getString("songs"), color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 2)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("50 ${getString("tracks")}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MockArtistsTab(layoutMode: LayoutMode, accentColor: Color) {
    when (layoutMode) {
        LayoutMode.LIST -> {
            androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 16.dp), userScrollEnabled = false) {
                items(1) { MockArtistRow("Unknown Artist", "Midnight City", "Neon Dreams...", "12 tracks") }
                items(1) { MockArtistRow("Generic Band", "Electric Night...", null, "1 tracks") }
                items(1) { MockArtistRow("The Melodies", "Acoustic Sunset...", null, "1 tracks") }
                items(1) { MockArtistRow("Chill Sounds", "Ocean Waves...", null, "1 tracks") }
            }
        }
        LayoutMode.GRID_2 -> {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2), modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), userScrollEnabled = false) {
                items(1) { MockGridCard(title = "Unknown Artist", subtitle = "12 tracks", icon = TablerIcons.User) }
                items(1) { MockGridCard(title = "Generic Band", subtitle = "1 tracks", icon = TablerIcons.User) }
                items(1) { MockGridCard(title = "The Melodies", subtitle = "1 tracks", icon = TablerIcons.User) }
                items(1) { MockGridCard(title = "Chill Sounds", subtitle = "1 tracks", icon = TablerIcons.User) }
            }
        }
        LayoutMode.GRID_3 -> {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3), modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), userScrollEnabled = false) {
                items(1) { MockGridCard(title = "Unknown Artist", subtitle = "12 tracks", icon = TablerIcons.User) }
                items(1) { MockGridCard(title = "Generic Band", subtitle = "1 tracks", icon = TablerIcons.User) }
                items(1) { MockGridCard(title = "The Melodies", subtitle = "1 tracks", icon = TablerIcons.User) }
                items(1) { MockGridCard(title = "Chill Sounds", subtitle = "1 tracks", icon = TablerIcons.User) }
                items(1) { MockGridCard(title = "Local Heroes", subtitle = "3 tracks", icon = TablerIcons.User) }
                items(1) { MockGridCard(title = "Sound Garden", subtitle = "5 tracks", icon = TablerIcons.User) }
            }
        }
    }
}

@Composable
fun MockAlbumsTab(layoutMode: LayoutMode, accentColor: Color) {
    when (layoutMode) {
        LayoutMode.LIST -> {
            androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 16.dp), userScrollEnabled = false) {
                items(1) { MockAlbumRow("First Encounter", "Unknown Artist", "1 tracks") }
                items(1) { MockAlbumRow("Deep House", "Generic Band", "1 tracks") }
                items(1) { MockAlbumRow("Acoustic Sessions", "The Melodies", "1 tracks") }
                items(1) { MockAlbumRow("Future Bass", "Chill Sounds", "1 tracks") }
            }
        }
        LayoutMode.GRID_2 -> {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2), modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), userScrollEnabled = false) {
                items(1) { MockGridCard(title = "First Encounter", subtitle = "Unknown Artist", extra = "1 tracks") }
                items(1) { MockGridCard(title = "Deep House", subtitle = "Generic Band", extra = "1 tracks") }
                items(1) { MockGridCard(title = "Acoustic Sessions", subtitle = "The Melodies", extra = "1 tracks") }
                items(1) { MockGridCard(title = "Future Bass", subtitle = "Chill Sounds", extra = "1 tracks") }
            }
        }
        LayoutMode.GRID_3 -> {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3), modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), userScrollEnabled = false) {
                items(1) { MockGridCard(title = "First Encounter", subtitle = "Unknown Artist", extra = "1 tracks") }
                items(1) { MockGridCard(title = "Deep House", subtitle = "Generic Band", extra = "1 tracks") }
                items(1) { MockGridCard(title = "Acoustic Sessions", subtitle = "The Melodies", extra = "1 tracks") }
                items(1) { MockGridCard(title = "Future Bass", subtitle = "Chill Sounds", extra = "1 tracks") }
                items(1) { MockGridCard(title = "Local Heroes", subtitle = "Generic Band", extra = "2 tracks") }
                items(1) { MockGridCard(title = "Sound Garden", subtitle = "The Melodies", extra = "5 tracks") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val languageCode by viewModel.languageCode.collectAsStateWithLifecycle()
    val languages = listOf("en" to "English", "bn" to "বাংলা (Bengali)", "hi" to "हिंदी (Hindi)")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(getString("language"), color = MaterialTheme.colorScheme.onBackground) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(TablerIcons.ArrowLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            languages.forEach { (code, name) ->
                val isSelected = languageCode == code
                val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { viewModel.setLanguageCode(code) }.padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = name, fontSize = 18.sp, color = if (isSelected) accentColor else MaterialTheme.colorScheme.onBackground, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                    if (isSelected) { Icon(imageVector = TablerIcons.CircleCheck, contentDescription = "Selected", tint = accentColor) }
                }
            }
        }
    }
}

fun gzipCompress(input: String): String {
    val baos = java.io.ByteArrayOutputStream()
    java.util.zip.GZIPOutputStream(baos).use { it.write(input.toByteArray(Charsets.UTF_8)) }
    return android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
}

fun gzipDecompress(base64: String): String {
    val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
    return java.util.zip.GZIPInputStream(java.io.ByteArrayInputStream(bytes))
        .bufferedReader(Charsets.UTF_8)
        .use { it.readText() }
}
fun restartApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
    context.startActivity(Intent.makeRestartActivityTask(intent?.component))
    Runtime.getRuntime().exit(0)
}

private data class PendingLocalRestore(
    val sourceLabel: String,
    val backupJson: JSONObject,
    val songCount: Int,
    val playlistCount: Int,
    val hasRoomDb: Boolean
)

fun buildMergedLocalRestorePayload(
    currentLocalWithoutRoom: JSONObject,
    fileBackupJson: JSONObject,
    restoreOfflineDb: Boolean
): JSONObject {
    val merged = mergeBackupData(currentLocalWithoutRoom, fileBackupJson)
    if (restoreOfflineDb && fileBackupJson.has("room_databases")) {
        merged.put("room_databases", fileBackupJson.getJSONObject("room_databases"))
    } else {
        merged.remove("room_databases")
    }
    return merged
}

internal fun isValidLytrixBackup(obj: JSONObject): Boolean =
    obj.has("datastore_prefs") ||
        obj.has("online_liked_songs") ||
        obj.has("online_playlists_meta") ||
        obj.has("room_databases") ||
        obj.has("music_alarm_prefs_json") ||
        obj.has("theme_datastore_prefs") ||
        obj.has("seasonal_event_prefs")

internal fun hasLocalCloudSyncData(context: Context): Boolean {
    val eventOwned = context.getSharedPreferences("winter_frost_event_prefs", Context.MODE_PRIVATE)
        .getStringSet("owned_cosmetics_permanent", emptySet()) ?: emptySet()
    val eventTokens = context.getSharedPreferences("winter_frost_event_prefs", Context.MODE_PRIVATE)
        .getInt("tokens", 0)
    val plNames = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
        .getStringSet("names", emptySet()) ?: emptySet()
    val showPlNames = context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE)
        .getStringSet("names", emptySet()) ?: emptySet()
    val pcNames = (context.getSharedPreferences("online_podcasts_meta", Context.MODE_PRIVATE)
        .getStringSet("names", emptySet()) ?: emptySet())
        .filter { it.trim().lowercase() !in setOf("new episodes", "continue listening") }
    val abNames = (context.getSharedPreferences("online_audiobooks_meta", Context.MODE_PRIVATE)
        .getStringSet("names", emptySet()) ?: emptySet())
        .filter { it.trim().lowercase() != "continue listening" }
    val likedIds = context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
        .getStringSet("liked_ids", emptySet()) ?: emptySet()
    val podLikedIds = context.getSharedPreferences("online_liked_podcasts", Context.MODE_PRIVATE)
        .getStringSet("liked_ids", emptySet()) ?: emptySet()
    val abLikedIds = context.getSharedPreferences("online_liked_audiobooks", Context.MODE_PRIVATE)
        .getStringSet("liked_ids", emptySet()) ?: emptySet()
    val subArtists = context.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)
        .getStringSet("subscribed_ids", emptySet()) ?: emptySet()
    val subPods = context.getSharedPreferences("subscribed_podcast_channels_prefs", Context.MODE_PRIVATE)
        .getStringSet("subscribed_ids", emptySet()) ?: emptySet()
    val downloadedExists = context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE).all.isNotEmpty() ||
        context.getSharedPreferences("downloaded_audiobooks_meta", Context.MODE_PRIVATE).all.isNotEmpty()
    val laterEpisodes = context.getSharedPreferences("online_podcasts_meta", Context.MODE_PRIVATE)
        .getStringSet("episodes_for_later_ids", emptySet()) ?: emptySet()
    val laterBooks = context.getSharedPreferences("online_audiobooks_meta", Context.MODE_PRIVATE)
        .getStringSet("books_for_later_ids", emptySet()) ?: emptySet()
    val hasLaterItems = laterEpisodes.isNotEmpty() || laterBooks.isNotEmpty() ||
        context.getSharedPreferences("online_podcast_Episodes for later", Context.MODE_PRIVATE).all.isNotEmpty() ||
        context.getSharedPreferences("online_ab_Books for later", Context.MODE_PRIVATE).all.isNotEmpty()

    return plNames.isNotEmpty() || showPlNames.isNotEmpty() || pcNames.isNotEmpty() || abNames.isNotEmpty() ||
        likedIds.isNotEmpty() || podLikedIds.isNotEmpty() || abLikedIds.isNotEmpty() ||
        subArtists.isNotEmpty() || subPods.isNotEmpty() || downloadedExists || hasLaterItems ||
        eventOwned.isNotEmpty() || eventTokens > 0
}

internal fun countBackupSongsAndPlaylists(obj: JSONObject): Pair<Int, Int> {
    val likedCount = obj.optJSONObject("online_liked_songs")?.optJSONArray("liked_ids")?.length() ?: 0
    val plCount = (obj.optJSONObject("online_playlists_meta")?.optJSONArray("names")?.length() ?: 0) +
        (obj.optJSONObject("online_shows_playlists_meta")?.optJSONArray("names")?.length() ?: 0)
    return likedCount to plCount
}

private fun mergeStringObject(primary: JSONObject?, secondary: JSONObject?): JSONObject {
    val result = JSONObject()
    secondary?.keys()?.forEach { k -> result.put(k, secondary.optString(k, "")) }
    primary?.keys()?.forEach { k ->
        val value = primary.optString(k, "")
        if (value.isNotEmpty() || !result.has(k)) {
            result.put(k, value)
        }
    }
    return result
}

private fun mergeMaxLongObject(primary: JSONObject?, secondary: JSONObject?): JSONObject {
    val result = JSONObject()
    secondary?.keys()?.forEach { k ->
        val num = secondary.optLong(k, secondary.optString(k, "").toLongOrNull() ?: 0L)
        result.put(k, num)
    }
    primary?.keys()?.forEach { k ->
        val pNum = primary.optLong(k, primary.optString(k, "").toLongOrNull() ?: 0L)
        val existing = result.optLong(k, 0L)
        result.put(k, maxOf(pNum, existing))
    }
    return result
}

private fun mergeStringArraysUnion(first: JSONArray?, second: JSONArray?): JSONArray {
    val set = linkedSetOf<String>()
    if (first != null) {
        for (i in 0 until first.length()) {
            val item = first.optString(i, "")
            if (item.isNotBlank()) set.add(item)
        }
    }
    if (second != null) {
        for (i in 0 until second.length()) {
            val item = second.optString(i, "")
            if (item.isNotBlank()) set.add(item)
        }
    }
    return JSONArray(set.toList())
}

private fun mergeIdCollection(
    localJson: JSONObject,
    cloudJson: JSONObject,
    sectionKey: String,
    listKey: String,
    dataPrefix: String,
    out: JSONObject,
    skipSpotifyPrefixedIds: Boolean = false,
    skipRemoteOnlyYtm: Boolean = false,
) {
    val localSec = localJson.optJSONObject(sectionKey)
    val cloudSec = cloudJson.optJSONObject(sectionKey)
    if (localSec == null && cloudSec == null) return

    val rawUnion = mergeStringArraysUnion(localSec?.optJSONArray(listKey), cloudSec?.optJSONArray(listKey))
    val filteredIds = mutableListOf<String>()
    val chosenEntries = mutableMapOf<String, String>()
    for (i in 0 until rawUnion.length()) {
        val id = rawUnion.getString(i)
        if (skipSpotifyPrefixedIds && id.startsWith("spotify_")) continue
        val dataKey = "$dataPrefix$id"
        val localVal = localSec?.optString(dataKey, "").orEmpty()
        val cloudVal = cloudSec?.optString(dataKey, "").orEmpty()
        val localExcluded = skipRemoteOnlyYtm && shouldExcludeRawEntryFromBackup(localVal)
        val cloudExcluded = skipRemoteOnlyYtm && shouldExcludeRawEntryFromBackup(cloudVal)
        val chosen = when {
            localVal.isNotBlank() && !localExcluded -> normalizeBackupRawEntry(localVal)
            cloudVal.isNotBlank() && !cloudExcluded -> normalizeBackupRawEntry(cloudVal)
            else -> ""
        }
        if (skipRemoteOnlyYtm && (localExcluded || cloudExcluded) && chosen.isBlank()) {
            continue
        }
        filteredIds.add(id)
        if (chosen.isNotBlank()) chosenEntries[id] = chosen
    }
    val mergedIds = JSONArray(filteredIds)
    val secOut = JSONObject()
    secOut.put(listKey, mergedIds)
    filteredIds.forEach { id ->
        val chosen = chosenEntries[id]
        if (!chosen.isNullOrBlank()) secOut.put("$dataPrefix$id", chosen)
    }
    out.put(sectionKey, secOut)
}

private fun mergePlaylistFamily(
    localJson: JSONObject,
    cloudJson: JSONObject,
    metaKey: String,
    dataKey: String,
    out: JSONObject,
    extraListKey: String? = null,
    extraSpecialName: String? = null,
    skipLegacySpotify: Boolean = false
) {
    val localMeta = localJson.optJSONObject(metaKey)
    val cloudMeta = cloudJson.optJSONObject(metaKey)
    if (localMeta == null && cloudMeta == null) return

    val localSrc = localJson.optJSONObject("playlist_source")
    val cloudSrc = cloudJson.optJSONObject("playlist_source")
    val rawUnionNames = mergeStringArraysUnion(localMeta?.optJSONArray("names"), cloudMeta?.optJSONArray("names"))
    val filteredNames = mutableListOf<String>()
    for (i in 0 until rawUnionNames.length()) {
        val name = rawUnionNames.getString(i)
        val isRemoteOnly = skipLegacySpotify && (
            isRemoteOnlyCollectionSource(localSrc?.optString(name, "")) ||
                isRemoteOnlyCollectionSource(cloudSrc?.optString(name, ""))
            )
        if (!isRemoteOnly) filteredNames.add(name)
    }

    val metaOut = JSONObject().apply {
        put("names", JSONArray(filteredNames))
        val localCounts = localMeta?.optJSONObject("counts")
        val cloudCounts = cloudMeta?.optJSONObject("counts")
        if (localCounts != null || cloudCounts != null) {
            val countsOut = JSONObject()
            filteredNames.forEach { name ->
                val maxCount = maxOf(localCounts?.optInt(name, 0) ?: 0, cloudCounts?.optInt(name, 0) ?: 0)
                if (maxCount > 0) countsOut.put(name, maxCount)
            }
            if (countsOut.length() > 0) put("counts", countsOut)
        }
        if (extraListKey != null) {
            val extraUnion = mergeStringArraysUnion(localMeta?.optJSONArray(extraListKey), cloudMeta?.optJSONArray(extraListKey))
            if (extraUnion.length() > 0) put(extraListKey, extraUnion)
        }
    }
    out.put(metaKey, metaOut)

    val localData = localJson.optJSONObject(dataKey)
    val cloudData = cloudJson.optJSONObject(dataKey)
    val dataOut = JSONObject()
    filteredNames.forEach { name ->
        val mergedPl = mergeStringObject(localData?.optJSONObject(name), cloudData?.optJSONObject(name))
        dataOut.put(name, mergedPl)
    }
    if (extraSpecialName != null && (localData?.has(extraSpecialName) == true || cloudData?.has(extraSpecialName) == true)) {
        dataOut.put(extraSpecialName, mergeStringObject(localData?.optJSONObject(extraSpecialName), cloudData?.optJSONObject(extraSpecialName)))
    }
    out.put(dataKey, dataOut)
}

private fun mergeAlarmArraysJson(localRaw: String?, cloudRaw: String?): String? {
    if (localRaw.isNullOrBlank() && cloudRaw.isNullOrBlank()) return null
    val byId = linkedMapOf<String, JSONObject>()
    fun absorb(raw: String?, overwriteExisting: Boolean) {
        if (raw.isNullOrBlank()) return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").ifBlank {
                    "${obj.optInt("hour")}:${obj.optInt("minute")}:${obj.optString("sourceType")}:${obj.optString("label")}"
                }
                if (overwriteExisting || !byId.containsKey(id)) {
                    byId[id] = obj
                }
            }
        }
    }
    absorb(cloudRaw, overwriteExisting = false)
    absorb(localRaw, overwriteExisting = true)
    return if (byId.isEmpty()) localRaw ?: cloudRaw else JSONArray(byId.values.toList()).toString()
}

/**
 * Combines local device backup and cloud backup using a deterministic union merge without leaking
 * subscription entitlements or clobbering existing collections.
 */
fun mergeBackupData(localJson: JSONObject, cloudJson: JSONObject): JSONObject {
    val out = JSONObject()
    val excludedEntitlementKeys = setOf(
        "is_premium",
        "is_premium_plus",
        "subscription_expiry",
        "ad_free_expiry",
        "is_code_applied",
        "has_applied_code"
    )
    val skippedPlaybackStateKeys = setOf(
        "current_song_id",
        "current_position",
        "last_song_id",
        "last_song_position"
    )
    val maxLongDataStoreKeys = setOf(
        "daily_task_audio_ms",
        "daily_task_video_ms",
        "audio_ms",
        "video_ms",
        "weekly_ms"
    )
    val maxIntDataStoreKeys = setOf(
        "daily_task_song_download_count",
        "daily_task_podcast_download_count",
        "daily_task_ad_count"
    )

    // 1. datastore_prefs (local wins for UI/prefs, OR for claimed tasks, MAX for usage counters)
    val localDs = localJson.optJSONObject("datastore_prefs")
    val cloudDs = cloudJson.optJSONObject("datastore_prefs")
    if (localDs != null || cloudDs != null) {
        val dsOut = JSONObject()
        fun applyDs(src: JSONObject?, isLocal: Boolean) {
            src?.keys()?.forEach { k ->
                if (k in excludedEntitlementKeys || k in skippedPlaybackStateKeys) return@forEach
                val raw = src.optString(k, "")
                when {
                    k.startsWith("claimed_task_") -> {
                        val mergedBool = raw.toBoolean() || dsOut.optString(k, "false").toBoolean()
                        dsOut.put(k, mergedBool.toString())
                    }
                    k in maxLongDataStoreKeys -> {
                        val curr = dsOut.optString(k, "0").toLongOrNull() ?: 0L
                        val incoming = raw.toLongOrNull() ?: 0L
                        dsOut.put(k, maxOf(curr, incoming).toString())
                    }
                    k in maxIntDataStoreKeys -> {
                        val curr = dsOut.optString(k, "0").toIntOrNull() ?: 0
                        val incoming = raw.toIntOrNull() ?: 0
                        dsOut.put(k, maxOf(curr, incoming).toString())
                    }
                    isLocal || !dsOut.has(k) -> dsOut.put(k, raw)
                }
            }
        }
        applyDs(cloudDs, isLocal = false)
        applyDs(localDs, isLocal = true)
        out.put("datastore_prefs", dsOut)
    }

    // 2. Theme preferences & Seasonal Event inventory (union owned cosmetics + max tokens)
    if (localJson.has("theme_datastore_prefs") || cloudJson.has("theme_datastore_prefs")) {
        out.put(
            "theme_datastore_prefs",
            mergeStringObject(localJson.optJSONObject("theme_datastore_prefs"), cloudJson.optJSONObject("theme_datastore_prefs"))
        )
    }
    if (localJson.has("seasonal_event_prefs") || cloudJson.has("seasonal_event_prefs")) {
        out.put(
            "seasonal_event_prefs",
            com.musicplayer.lytrix.ui.theme.SeasonalEventManager.mergeJson(
                localJson.optJSONObject("seasonal_event_prefs"),
                cloudJson.optJSONObject("seasonal_event_prefs"),
            )
        )
    }

    // 3. Detailed playtime (keep max per track/day key, stringified like generateBackupData)
    val localPt = localJson.optJSONObject("detailed_playtime")
    val cloudPt = cloudJson.optJSONObject("detailed_playtime")
    if (localPt != null || cloudPt != null) {
        val maxPt = mergeMaxLongObject(localPt, cloudPt)
        val ptOut = JSONObject()
        maxPt.keys().forEach { k -> ptOut.put(k, maxPt.getLong(k).toString()) }
        out.put("detailed_playtime", ptOut)
    }

    // 4. Likes & Subscriptions (Union; strip remote-only YTM & Spotify items from Cloud Backup)
    mergeIdCollection(localJson, cloudJson, "online_liked_songs", "liked_ids", "song_data_", out, skipSpotifyPrefixedIds = true, skipRemoteOnlyYtm = true)
    mergeIdCollection(localJson, cloudJson, "online_liked_podcasts", "liked_ids", "podcast_data_", out)
    mergeIdCollection(localJson, cloudJson, "online_liked_audiobooks", "liked_ids", "audiobook_data_", out)
    mergeIdCollection(localJson, cloudJson, "subscribed_artists_prefs", "subscribed_ids", "artist_data_", out, skipRemoteOnlyYtm = true)
    mergeIdCollection(localJson, cloudJson, "subscribed_podcast_channels_prefs", "subscribed_ids", "channel_data_", out, skipRemoteOnlyYtm = true)
    mergeIdCollection(localJson, cloudJson, "subscribed_audiobook_authors_prefs", "subscribed_ids", "author_data_", out)

    // 5. Playlist metadata maps & Downloaded metadata
    out.put("downloaded_meta", mergeStringObject(localJson.optJSONObject("downloaded_meta"), cloudJson.optJSONObject("downloaded_meta")))
    out.put("downloaded_audiobooks_meta", mergeStringObject(localJson.optJSONObject("downloaded_audiobooks_meta"), cloudJson.optJSONObject("downloaded_audiobooks_meta")))
    val mergedSources = mergeStringObject(localJson.optJSONObject("playlist_source"), cloudJson.optJSONObject("playlist_source"))
    val remoteOnlyCollectionKeys = mutableSetOf<String>()
    mergedSources.keys().forEach { key ->
        if (isRemoteOnlyCollectionSource(mergedSources.optString(key, ""))) {
            remoteOnlyCollectionKeys += key
        }
    }
    remoteOnlyCollectionKeys.forEach { mergedSources.remove(it) }
    val filterOutRemoteMap = { obj: JSONObject ->
        remoteOnlyCollectionKeys.forEach { obj.remove(it) }
        obj
    }
    out.put("playlist_covers", filterOutRemoteMap(mergeStringObject(localJson.optJSONObject("playlist_covers"), cloudJson.optJSONObject("playlist_covers"))))
    out.put("playlist_ids", filterOutRemoteMap(mergeStringObject(localJson.optJSONObject("playlist_ids"), cloudJson.optJSONObject("playlist_ids"))))
    out.put("playlist_source", mergedSources)
    out.put("playlist_time", filterOutRemoteMap(mergeMaxLongObject(localJson.optJSONObject("playlist_time"), cloudJson.optJSONObject("playlist_time"))))

    // 6. Playlists, Albums, Podcasts, Audiobooks, Custom Shows Playlists (Union)
    mergePlaylistFamily(localJson, cloudJson, "online_playlists_meta", "online_playlists_data", out, skipLegacySpotify = true)
    mergePlaylistFamily(localJson, cloudJson, "online_albums_meta", "online_albums_data", out, skipLegacySpotify = true)
    mergePlaylistFamily(localJson, cloudJson, "online_shows_playlists_meta", "online_shows_playlists_data", out)
    mergePlaylistFamily(
        localJson,
        cloudJson,
        "online_podcasts_meta",
        "online_podcasts_data",
        out,
        extraListKey = "episodes_for_later_ids",
        extraSpecialName = "Episodes for later",
        skipLegacySpotify = true,
    )
    mergePlaylistFamily(
        localJson,
        cloudJson,
        "online_audiobooks_meta",
        "online_audiobooks_data",
        out,
        extraListKey = "books_for_later_ids",
        extraSpecialName = "Books for later"
    )

    // 7. Music alarms (Union by alarm id) & Artist separators & local Room DB
    val mergedAlarms = mergeAlarmArraysJson(
        localJson.optString("music_alarm_prefs_json", ""),
        cloudJson.optString("music_alarm_prefs_json", "")
    )
    if (!mergedAlarms.isNullOrBlank()) out.put("music_alarm_prefs_json", mergedAlarms)

    val sepRaw = localJson.optString("artist_separators_json", "").ifBlank {
        cloudJson.optString("artist_separators_json", "")
    }
    if (sepRaw.isNotBlank()) out.put("artist_separators_json", sepRaw)

    if (localJson.has("room_databases")) {
        out.put("room_databases", localJson.getJSONObject("room_databases"))
    }
    return out
}

internal suspend fun uploadBackupJsonToCloud(
    appContext: Context,
    userRef: com.google.firebase.database.DatabaseReference,
    backupObj: JSONObject,
    forceUpload: Boolean = false
): Boolean {
    val rawJson = backupObj.toString()
    if (rawJson.length > 9_000_000) {
        Log.w("Backup", "Backup payload too large, skip")
        return false
    }
    val backupPrefs = appContext.getSharedPreferences("backup_prefs", Context.MODE_PRIVATE)
    val newHash = rawJson.hashCode().toString()
    if (!forceUpload && newHash == backupPrefs.getString("last_backup_hash", "")) {
        Log.d("Backup", "Same data, skip")
        return true
    }

    val oldRaw = userRef.child("backup_data").get().await().value as? String
    if (!oldRaw.isNullOrEmpty() && oldRaw.length > 100) {
        if (!forceUpload) {
            val oldJson = runCatching { gzipDecompress(oldRaw) }.getOrDefault(oldRaw)
            val oldLiked = runCatching {
                JSONObject(oldJson).optJSONObject("online_liked_songs")?.optJSONArray("liked_ids")?.length() ?: 0
            }.getOrDefault(0)
            if (oldLiked > 0 && !hasLocalCloudSyncData(appContext)) {
                Log.w("Backup", "Local looks wiped, upload blocked")
                return false
            }
        }
        userRef.child("backup_data_prev").setValue(oldRaw).await()
    }

    val jsonStringToUpload = try {
        gzipCompress(rawJson)
    } catch (_: Exception) {
        rawJson
    }
    userRef.child("backup_data").setValue(jsonStringToUpload).await()
    backupPrefs.edit().putString("last_backup_hash", newHash).commit()
    BackupSyncState.lastSyncTime = System.currentTimeMillis()
    Log.d("Backup", "Auto backup success (compressed: ${jsonStringToUpload.length} bytes)")
    return true
}

internal fun clearAccountBackupDataOnLogout(context: Context) {
    val appCtx = context.applicationContext
    val clearDynamic: (String, String) -> Unit = { metaPref, itemPrefix ->
        val meta = appCtx.getSharedPreferences(metaPref, Context.MODE_PRIVATE)
        val names = meta.getStringSet("names", emptySet())?.toList().orEmpty()
        names.forEach { name ->
            appCtx.getSharedPreferences("$itemPrefix$name", Context.MODE_PRIVATE).edit().clear().commit()
        }
        meta.edit().clear().commit()
    }
    clearDynamic("online_playlists_meta", "online_pl_")
    clearDynamic("online_albums_meta", "online_album_")
    clearDynamic("online_podcasts_meta", "online_podcast_")
    clearDynamic("online_audiobooks_meta", "online_ab_")
    clearDynamic("online_shows_playlists_meta", "online_show_pl_")
    listOf(
        "online_podcast_Episodes for later",
        "online_ab_Books for later",
        "online_liked_songs",
        "online_liked_podcasts",
        "online_liked_audiobooks",
        "subscribed_artists_prefs",
        "subscribed_podcast_channels_prefs",
        "subscribed_audiobook_authors_prefs",
        "playlist_covers",
        "playlist_ids",
        "playlist_time",
        "playlist_source",
        "detailed_playtime",
        "premium_prefs",
        "rewards_prefs",
    ).forEach { prefName ->
        appCtx.getSharedPreferences(prefName, Context.MODE_PRIVATE).edit().clear().commit()
    }
    appCtx.getSharedPreferences("backup_prefs", Context.MODE_PRIVATE)
        .edit().putString("last_synced_uid", "").putString("last_backup_hash", "").commit()
}

@Composable
fun CloudSyncConflictOverlayDialog() {
    val conflict = BackupSyncState.pendingCloudConflict.collectAsStateWithLifecycle().value ?: return
    val context = LocalContext.current
    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    val coroutineScope = rememberCoroutineScope()
    var isWorking by remember { mutableStateOf(false) }

    BackHandler(enabled = isWorking) {}

    AlertDialog(
        onDismissRequest = { /* Require explicit choice so neither device nor cloud data is overwritten */ },
        title = { Text("Cloud & Device Data Found", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "You already have saved data on this device (${conflict.localSongCount} liked songs, ${conflict.localPlaylistCount} playlists) AND in your Cloud Backup (${conflict.cloudSongCount} liked songs, ${conflict.cloudPlaylistCount} playlists).",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Text(
                    "Choose how to sync without losing anything:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        if (isWorking) return@Button
                        isWorking = true
                        coroutineScope.launch {
                            val appCtx = context.applicationContext
                            val ok = withContext(Dispatchers.IO) {
                                runCatching {
                                    var waited = 0
                                    while (BackupSyncState.isSyncing && waited < 6000) { delay(200); waited += 200 }
                                    val localObj = generateBackupData(appCtx, includeRoom = false)
                                    val merged = mergeBackupData(localObj, conflict.cloudJson)
                                    restoreBackupData(appCtx, merged, restoreRoom = false)
                                    appCtx.getSharedPreferences("backup_prefs", Context.MODE_PRIVATE)
                                        .edit()
                                        .putString("last_synced_uid", conflict.uid)
                                        .putString("last_backup_hash", "")
                                        .commit()
                                    val userRef = com.google.firebase.database.FirebaseDatabase.getInstance()
                                        .reference.child("users").child(conflict.uid)
                                    uploadBackupJsonToCloud(appCtx, userRef, merged, forceUpload = true)
                                }.isSuccess
                            }
                            isWorking = false
                            BackupSyncState.pendingCloudConflict.value = null
                            if (ok) {
                                Toast.makeText(context, "Merged Cloud & Device data! Restarting...", Toast.LENGTH_LONG).show()
                                delay(1200)
                                restartApp(appCtx)
                            } else {
                                Toast.makeText(context, "Merge sync failed. Please try Sync Now.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isWorking,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Merge Both (Recommended)", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (isWorking) return@OutlinedButton
                        isWorking = true
                        coroutineScope.launch {
                            val appCtx = context.applicationContext
                            withContext(Dispatchers.IO) {
                                var waited = 0
                                while (BackupSyncState.isSyncing && waited < 6000) { delay(200); waited += 200 }
                                restoreBackupData(appCtx, conflict.cloudJson, restoreRoom = false)
                                appCtx.getSharedPreferences("backup_prefs", Context.MODE_PRIVATE).edit()
                                    .putString("last_synced_uid", conflict.uid)
                                    .putString("last_backup_hash", conflict.cloudJson.toString().hashCode().toString())
                                    .commit()
                                BackupSyncState.lastSyncTime = System.currentTimeMillis()
                            }
                            isWorking = false
                            BackupSyncState.pendingCloudConflict.value = null
                            Toast.makeText(context, "Cloud backup restored! Restarting...", Toast.LENGTH_LONG).show()
                            delay(1200)
                            restartApp(appCtx)
                        }
                    },
                    enabled = !isWorking,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Use Cloud Backup", fontWeight = FontWeight.SemiBold)
                }
                TextButton(
                    onClick = {
                        if (isWorking) return@TextButton
                        isWorking = true
                        coroutineScope.launch {
                            val appCtx = context.applicationContext
                            val uploaded = withContext(Dispatchers.IO) {
                                runCatching {
                                    var waited = 0
                                    while (BackupSyncState.isSyncing && waited < 6000) { delay(200); waited += 200 }
                                    appCtx.getSharedPreferences("backup_prefs", Context.MODE_PRIVATE).edit()
                                        .putString("last_synced_uid", conflict.uid)
                                        .putString("last_backup_hash", "")
                                        .commit()
                                    val localObj = generateBackupData(appCtx, includeRoom = false)
                                    val userRef = com.google.firebase.database.FirebaseDatabase.getInstance()
                                        .reference.child("users").child(conflict.uid)
                                    uploadBackupJsonToCloud(appCtx, userRef, localObj, forceUpload = true)
                                }.getOrDefault(false)
                            }
                            isWorking = false
                            BackupSyncState.pendingCloudConflict.value = null
                            Toast.makeText(
                                context,
                                if (uploaded) "Device data kept & synced to Cloud!" else "Device data kept (will retry Cloud sync shortly)",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    enabled = !isWorking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Keep Device Data Only")
                }
            }
        },
        confirmButton = {},
        dismissButton = null
    )
}

fun performSilentSync(context: Context, interactiveLogin: Boolean = false) {
    if (!interactiveLogin && BackupSyncState.pendingCloudConflict.value != null) return
    if (!interactiveLogin && System.currentTimeMillis() - BackupSyncState.lastSyncTime < 60000) return

    val user = FirebaseAuth.getInstance().currentUser ?: return
    synchronized(BackupSyncState) {
        if (BackupSyncState.isSyncing || BackupSyncState.isRestoring) return
        BackupSyncState.isSyncing = true
    }
    val appContext = context.applicationContext
    val prefs = appContext.getSharedPreferences("premium_prefs", Context.MODE_PRIVATE)
    val backupPrefs = appContext.getSharedPreferences("backup_prefs", Context.MODE_PRIVATE)
    val userRef = FirebaseDatabase.getInstance().reference.child("users").child(user.uid)

    // Premium sync (আগের মতোই)
    listOf("is_premium", "is_permanent").forEach { name ->
        userRef.child(name).get().addOnSuccessListener { snap ->
            snap.getValue(Boolean::class.java)?.let { value ->
                prefs.edit().putBoolean(name, value).apply()
                CoroutineScope(Dispatchers.IO).launch {
                    appContext.dataStore.edit { it[booleanPreferencesKey(name)] = value }
                }
            }
        }
    }

    CoroutineScope(Dispatchers.IO).launch {
        var needRestart = false
        try {
            val hasLocal = hasLocalCloudSyncData(appContext)
            val lastUid = backupPrefs.getString("last_synced_uid", null)
            // Keep upgrade guard only for silent startup when last_synced_uid was never initialized on an existing install.
            val skipCloudCheck = lastUid == null && hasLocal && !interactiveLogin

            if (lastUid != user.uid && !skipCloudCheck) {
                val cloudRaw = userRef.child("backup_data").get().await().value as? String
                val cloudJsonStr = try {
                    if (!cloudRaw.isNullOrEmpty()) gzipDecompress(cloudRaw) else null
                } catch (_: Exception) {
                    cloudRaw
                }
                val cloudObj = if (!cloudJsonStr.isNullOrEmpty() && cloudJsonStr.length > 100) {
                    runCatching { JSONObject(cloudJsonStr) }.getOrNull()
                } else null
                val hasCloud = cloudObj != null && isValidLytrixBackup(cloudObj)
                Log.d("Backup", "Account check (interactive=$interactiveLogin). Cloud found=$hasCloud, localPresent=$hasLocal")

                if (!hasCloud) {
                    backupPrefs.edit().putString("last_synced_uid", user.uid).commit()
                } else if (!hasLocal) {
                    backupPrefs.edit().putString("last_synced_uid", user.uid).commit()
                    restoreBackupData(appContext, cloudObj!!, restoreRoom = false)
                    backupPrefs.edit().putString("last_backup_hash", cloudJsonStr!!.hashCode().toString()).commit()
                    BackupSyncState.lastSyncTime = System.currentTimeMillis()
                    needRestart = true
                    return@launch
                } else {
                    val localObj = generateBackupData(appContext, includeRoom = false)
                    val (localSongs, localPlaylists) = countBackupSongsAndPlaylists(localObj)
                    val (cloudSongs, cloudPlaylists) = countBackupSongsAndPlaylists(cloudObj!!)
                    BackupSyncState.pendingCloudConflict.value = CloudMergeConflict(
                        uid = user.uid,
                        cloudJson = cloudObj,
                        localSongCount = localSongs,
                        cloudSongCount = cloudSongs,
                        localPlaylistCount = localPlaylists,
                        cloudPlaylistCount = cloudPlaylists
                    )
                    return@launch
                }
            } else if (lastUid == null) {
                backupPrefs.edit().putString("last_synced_uid", user.uid).commit()
            }

            if (!hasLocal) {
                Log.d("Backup", "Local empty, nothing to upload")
                return@launch
            }

            val backupObj = generateBackupData(appContext, includeRoom = false)
            uploadBackupJsonToCloud(appContext, userRef, backupObj)
        } catch (e: Exception) {
            Log.e("Backup", "Sync failed", e)
        } finally {
            BackupSyncState.isSyncing = false
            if (needRestart) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(appContext, "Data restored! Restarting...", Toast.LENGTH_LONG).show()
                }
                delay(1500)
                restartApp(appContext)
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun FeedbackScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToFaq: () -> Unit,
    onNavigateToHistory: () -> Unit
) {
    val context = LocalContext.current
    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    val isLightMode = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val iconTint = if (isLightMode) Color.Black.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.8f)

    // UI States
    var selectedCategory by remember { mutableStateOf("") }
    var selectedAdIssue by remember { mutableStateOf("") }
    var feedbackText by remember { mutableStateOf("") }
    var isConsentChecked by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val categories = listOf("Lyric", "ADs", "File not found", "File can't play", "Music stops", "App Slow", "Others")
    val adIssues = listOf("Full screen ads show too long", "Too big", "Too many", "Full screen ads unskippable", "Inappropriate contents", "Non-full screen ads can't be closed")

    val isFormValid = selectedCategory.isNotEmpty() && isConsentChecked &&
            (if (selectedCategory == "ADs") selectedAdIssue.isNotEmpty() else feedbackText.isNotBlank())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tell us the problem", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(TablerIcons.ArrowLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground) }
                },
                actions = {
                    IconButton(onClick = onNavigateToHistory) { Icon(TablerIcons.Mail, contentDescription = "History", tint = iconTint) }
                    IconButton(onClick = onNavigateToFaq) { Icon(imageVector = TablerIcons.InfoCircle, contentDescription = "FAQ", tint = iconTint) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // 🔥 ফিক্স: ম্যানুয়াল গ্রুপিং, কোনো টেক্সট আর ভাঙবে না
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // আমরা ম্যানুয়ালি সারিগুলো (Rows) সাজিয়ে দিচ্ছি যাতে টেক্সট জায়গা পায়
                val rows = listOf(
                    listOf("Lyric", "ADs", "Others"),
                    listOf("File not found", "App Slow"),
                    listOf("File can't play", "Music stops")
                )

                rows.forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { category ->
                            val isSelected = selectedCategory == category
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isSelected) accentColor else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                                    .clickable { selectedCategory = category; selectedAdIssue = "" }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = category,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))

            androidx.compose.animation.AnimatedVisibility(visible = selectedCategory == "ADs") {
                Column {
                    Text("Select what Ad issues you met:", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    adIssues.forEach { issue ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { selectedAdIssue = issue }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedAdIssue == issue, onClick = { selectedAdIssue = issue }, colors = RadioButtonDefaults.colors(selectedColor = accentColor))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = issue, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            Text("Details *", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = feedbackText,
                onValueChange = { if (it.length <= 500) feedbackText = it },
                modifier = Modifier.fillMaxWidth().height(150.dp),
                placeholder = { Text("Explain what happened, or suggestions.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)) },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.03f), focusedContainerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f), unfocusedBorderColor = Color.Transparent, focusedBorderColor = accentColor)
            )
            Text(text = "${feedbackText.length}/500", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), fontSize = 12.sp, modifier = Modifier.align(Alignment.End).padding(top = 8.dp))

            Spacer(modifier = Modifier.height(32.dp))

            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                Checkbox(checked = isConsentChecked, onCheckedChange = { isConsentChecked = it }, colors = CheckboxDefaults.colors(checkedColor = accentColor))
                Text("To continue, Lytrix Player will share your personal data with our customer service provider for providing and improving customer problem solving solutions.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f), fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 10.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    isSubmitting = true
                    viewModel.submitFeedback(
                        category = selectedCategory, adIssue = selectedAdIssue, details = feedbackText,
                        onSuccess = {
                            isSubmitting = false
                            Toast.makeText(context, "Feedback sent successfully! Thank you.", Toast.LENGTH_SHORT).show()
                            onNavigateBack()
                        },
                        onError = { errorMsg ->
                            isSubmitting = false
                            Toast.makeText(context, "Error: $errorMsg", Toast.LENGTH_LONG).show()
                        }
                    )
                },
                enabled = isFormValid && !isSubmitting,
                modifier = Modifier.fillMaxWidth().height(55.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, disabledContainerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(24.dp)
            ) {
                if (isSubmitting) {
                    LytrixExpressiveSpinner(color = Color.White, size = 24.dp, strokeWidth = 2.5.dp)
                } else {
                    Text(text = "Submit", color = if (isFormValid) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaqScreen(onNavigateBack: () -> Unit) {
    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    val isLightMode = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val iconTint = if (isLightMode) Color.Black else Color.White

    // FAQ ডাটা লিস্ট (প্রশ্ন এবং উত্তর)
    val faqList = listOf(
        Pair("I cannot play my songs/files", "Please check if the file format is supported. Sometimes corrupted files or files with DRM protection cannot be played. Try playing another file to confirm."),
        Pair("My songs/files stops by itself during playing", "This usually happens due to background battery optimization. Please go to Settings > Preferences and enable 'Ensure continuous background play'."),
        Pair("My songs/files play without sounds", "Make sure your device media volume is turned up and no other app is hijacking the audio focus. Try restarting the app."),
        Pair("How do 'Gapless', 'Crossfade' and 'Play together with other apps' work?", "Gapless removes silence between tracks. Crossfade blends the end of one song into the next. 'Play together' allows Lytrix to play audio even if another app is playing sound."),
        Pair("How to hidden/unhidden songs/files? What's that for?", "You can hide short audio clips (like voice notes) from appearing in your library. Go to Settings > Hidden files to manage these rules."),
        Pair("My songs don't have lyrics, I want lyrics", "Currently, Lytrix Player supports embedded lyrics. If a song file has lyrics inside its metadata, it will be shown automatically."),
        Pair("I cannot find my songs/files, they disappeared", "Try pulling down on the Songs list to refresh and rescan your device storage. Also, ensure the app has the necessary storage permissions."),
        Pair("I deleted my songs/files, I want them back", "Check the 'Recently deleted' section in Settings. If it was deleted from there as well, it cannot be recovered by the app."),
        Pair("How to change playing mode, such as random playback?", "Tap on the playing song to open the full player screen. Use the Shuffle icon (crossed arrows) to turn on random playback."),
        Pair("Where Can I get new songs or download songs?", "You can explore the 'Online' section to find trending music. Currently, direct downloads may depend on the source availability.")
    )

    var expandedIndex by remember { mutableIntStateOf(-1) }
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val filteredFaq = remember(searchQuery, faqList) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) faqList else faqList.filter { (question, answer) ->
            question.lowercase().contains(q) || answer.lowercase().contains(q)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (searchActive) {
                        androidx.compose.material3.OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it; expandedIndex = -1 },
                            placeholder = { Text("Search FAQ...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text("FAQ", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (searchActive) {
                            searchActive = false
                            searchQuery = ""
                        } else {
                            onNavigateBack()
                        }
                    }) { Icon(TablerIcons.ArrowLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground) }
                },
                actions = {
                    IconButton(onClick = {
                        if (searchActive) {
                            searchQuery = ""
                            searchActive = false
                        } else {
                            searchActive = true
                        }
                    }) {
                        Icon(
                            if (searchActive) TablerIcons.X else TablerIcons.Search,
                            contentDescription = if (searchActive) "Close search" else "Search",
                            tint = iconTint
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            items(filteredFaq.size) { index ->
                val faq = filteredFaq[index]
                val isExpanded = expandedIndex == index

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedIndex = if (isExpanded) -1 else index }
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = TablerIcons.Help,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = faq.first,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 15.sp,
                            fontWeight = if (isExpanded) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(visible = isExpanded) {
                        Text(
                            text = faq.second,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(top = 12.dp, start = 40.dp)
                        )
                    }
                }

                if (index < faqList.size - 1) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 20.dp))
                }
            }
            item { Spacer(modifier = Modifier.height(40.dp)) }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackHistoryScreen(viewModel: SettingsViewModel, onNavigateBack: () -> Unit) {
    val historyList by viewModel.feedbackHistory.collectAsStateWithLifecycle()
    val accentColor = com.musicplayer.lytrix.ui.theme.LocalAccentColor.current
    val isLightMode = MaterialTheme.colorScheme.background.luminance() > 0.5f

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Feedback History", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(TablerIcons.ArrowLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (historyList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(TablerIcons.Inbox, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f), modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("No feedback submitted yet", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                }
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(historyList) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Pending স্ট্যাটাস ব্যাজ এখান থেকে রিমুভ করা হয়েছে
                            Text(
                                text = item.category,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.details,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            val sdf = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
                            Text(
                                text = sdf.format(java.util.Date(item.timestamp)),
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
// 🔥 রিয়েল-টাইম প্রিমিয়াম সিঙ্ক (performSilentSync যেমন আছে তেমনই থাকবে)
fun attachPremiumListener(context: Context): () -> Unit {
    val user = FirebaseAuth.getInstance().currentUser ?: return {}
    val appContext = context.applicationContext
    val prefs = appContext.getSharedPreferences("premium_prefs", Context.MODE_PRIVATE)
    val userRef = FirebaseDatabase.getInstance().reference.child("users").child(user.uid)
    val attached = mutableListOf<Pair<DatabaseReference, ValueEventListener>>()

    listOf("is_premium", "is_permanent").forEach { name ->
        val ref = userRef.child(name)
        val listener = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val v = s.getValue(Boolean::class.java) ?: false
                prefs.edit().putBoolean(name, v).apply()
                CoroutineScope(Dispatchers.IO).launch {
                    appContext.dataStore.edit { it[booleanPreferencesKey(name)] = v }
                }
                AdManager.refreshAdFreeState(appContext)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        attached += ref to listener
    }

    listOf("subscription_expiry", "ad_free_expiry").forEach { name ->
        val ref = userRef.child(name)
        val l = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val v = (s.value as? Number)?.toLong() ?: return
                prefs.edit().putLong(name, v).apply()
                CoroutineScope(Dispatchers.IO).launch {
                    appContext.dataStore.edit { it[longPreferencesKey(name)] = v }
                }
                AdManager.refreshAdFreeState(appContext)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(l)
        attached += ref to l
    }

    return { attached.forEach { (ref, l) -> ref.removeEventListener(l) } }
}

object PremiumSyncManager {
    private var detachCurrent: (() -> Unit)? = null

    fun start(context: Context) {
        detachCurrent?.invoke()
        detachCurrent = attachPremiumListener(context)
    }

    fun stop() {
        detachCurrent?.invoke()
        detachCurrent = null
    }
}
object BackupTrigger {
    private var job: kotlinx.coroutines.Job? = null
    private var started = false
    private var appCtx: Context? = null

    private val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        appCtx?.let { request(it) }
    }

    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        appCtx = app
        listOf(
            "online_liked_songs", "online_liked_podcasts", "online_liked_audiobooks",
            "subscribed_artists_prefs", "online_playlists_meta", "online_albums_meta",
            "online_podcasts_meta", "online_audiobooks_meta", "online_shows_playlists_meta", "playlist_covers"
        ).forEach { app.getSharedPreferences(it, Context.MODE_PRIVATE).registerOnSharedPreferenceChangeListener(listener) }
    }

    // ৩ সেকেন্ড অপেক্ষা (পরপর লাইক এক সিঙ্কে যাবে), চলমান সিঙ্ক শেষ হলে throttle বাইপাস করে সিঙ্ক
    fun request(context: Context) {
        if (BackupSyncState.isRestoring) return
        val app = context.applicationContext
        job?.cancel()
        job = CoroutineScope(Dispatchers.IO).launch {
            delay(3000)
            var waited = 0
            while (BackupSyncState.isSyncing && waited < 30000) { delay(500); waited += 500 }
            if (BackupSyncState.isRestoring) return@launch
            BackupSyncState.lastSyncTime = 0L
            performSilentSync(app)
        }
    }
}

@Composable
fun ContentRegionSettingsScreen(
    onNavigateBack: () -> Unit,
    playerViewModel: PlayerViewModel? = null,
) {
    val context = LocalContext.current
    val cfg by com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.observe(context).collectAsState()
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showCountryDialog by remember { mutableStateOf(false) }

    if (showLanguageDialog) {
        SearchableLocalePickerDialog(
            title = "Content language",
            choices = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.contentLanguageChoices,
            selectedCode = cfg.contentLanguage,
            onSelect = { code ->
                com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setContentLanguage(context, code)
                playerViewModel?.loadArchiveToonData()
                playerViewModel?.loadExploreMoods()
                showLanguageDialog = false
                Toast.makeText(context, "Content language updated — refreshing YouTube Music", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showCountryDialog) {
        SearchableLocalePickerDialog(
            title = "Content country",
            choices = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.contentCountryChoices,
            selectedCode = cfg.contentCountry,
            onSelect = { code ->
                com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setContentCountry(context, code)
                playerViewModel?.loadArchiveToonData()
                playerViewModel?.loadExploreMoods()
                showCountryDialog = false
                Toast.makeText(context, "Content country updated — refreshing YouTube Music", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showCountryDialog = false },
        )
    }

    SettingsSubScreen(
        title = "Content language & country",
        onNavigateBack = onNavigateBack,
    ) {
        SettingsSubScreenGroup(
            title = "Localization",
            items = listOf(
                SettingsSubScreenItem(
                    title = "Content language",
                    description = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.languageLabel(cfg.contentLanguage),
                    icon = TablerIcons.Language,
                    onClick = { showLanguageDialog = true },
                ),
                SettingsSubScreenItem(
                    title = "Content country",
                    description = com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.countryLabel(cfg.contentCountry),
                    icon = TablerIcons.Home,
                    onClick = { showCountryDialog = true },
                ),
            ),
        )
        SettingsSubScreenGroup(
            title = "Content filtering",
            items = listOf(
                SettingsSubScreenItem(
                    title = "Hide explicit",
                    description = "Hide explicit tracks from YouTube Music shelves & search",
                    icon = TablerIcons.EyeOff,
                    checked = cfg.hideExplicit,
                    trailingContent = {
                        ExpressiveSwitch(
                            checked = cfg.hideExplicit,
                            onCheckedChange = null,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    },
                    onClick = {
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setBoolean(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.KEY_HIDE_EXPLICIT,
                            !cfg.hideExplicit,
                        )
                    },
                ),
                SettingsSubScreenItem(
                    title = "Hide short songs",
                    description = "Filter out short clips & intros below minimum duration",
                    icon = TablerIcons.PlayerSkipForward,
                    checked = cfg.hideShortSongs,
                    trailingContent = {
                        ExpressiveSwitch(
                            checked = cfg.hideShortSongs,
                            onCheckedChange = null,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    },
                    onClick = {
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setBoolean(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.KEY_HIDE_SHORT_SONGS,
                            !cfg.hideShortSongs,
                        )
                    },
                ),
                SettingsSubScreenItem(
                    title = "Minimum song duration",
                    description = if (cfg.hideShortSongs) {
                        "Hide songs shorter than ${cfg.minSongDurationSeconds}s"
                    } else {
                        "Requires Hide short songs enabled"
                    },
                    icon = TablerIcons.Clock,
                    trailingContent = {
                        Text(
                            text = "${cfg.minSongDurationSeconds}s",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    bottomContent = {
                        Slider(
                            value = cfg.minSongDurationSeconds.toFloat(),
                            onValueChange = { raw ->
                                com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences
                                    .setMinSongDurationSeconds(context, raw.toInt())
                            },
                            valueRange = 15f..180f,
                            steps = 10,
                            enabled = cfg.hideShortSongs,
                        )
                    },
                    onClick = {
                        com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.setMinSongDurationSeconds(
                            context,
                            com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences.DEFAULT_MIN_SONG_DURATION_SECONDS,
                        )
                    },
                ),
            ),
        )
    }
}