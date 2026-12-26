@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.musicplayer.lytrix.ui.theme.SeasonalEventManager
import com.musicplayer.lytrix.ui.theme.WinterFrostEventRules
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.appicon.AppIconManager
import com.musicplayer.lytrix.ui.AdManager
import com.musicplayer.lytrix.utils.AnalyticsManager
import com.musicplayer.lytrix.data.preferences.DataStoreManager
import com.musicplayer.lytrix.ui.FloatingWidgetMockup
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.SettingsViewModel
import com.musicplayer.lytrix.ui.component.AmbientThemeGlow
import com.musicplayer.lytrix.ui.component.AppIconPickerDialog
import com.musicplayer.lytrix.utils.getString
import com.musicplayer.lytrix.ui.player.LYTRIX_SEEKBAR_STYLE_OPTIONS
import com.musicplayer.lytrix.ui.player.LytrixSeekBarLivePreview
import com.musicplayer.lytrix.ui.player.LytrixSeekBarMath
import compose.icons.TablerIcons
import compose.icons.tablericons.ArrowLeft
import compose.icons.tablericons.ChevronRight
import compose.icons.tablericons.Photo
import compose.icons.tablericons.PlayerPlay
import kotlinx.coroutines.launch

private data class VideoScenePreset(
    val name: String,
    val subtitle: String,
    val topColor: Color,
    val bottomColor: Color,
    val accentDot: Color,
)

private val VIDEO_SCENE_PRESETS = listOf(
    VideoScenePreset("Solid Default", "Clean adaptive backdrop", Color(0xFF23252C), Color(0xFF14151A), Color(0xFF9E9E9E)),
    VideoScenePreset("Cyber City", "Neon skyline backdrop", Color(0xFF4A148C), Color(0xFF12002B), Color(0xFFD500F9)),
    VideoScenePreset("Campside Rain", "Cozy campfire drizzle", Color(0xFF064E3B), Color(0xFF0A1F1C), Color(0xFF10B981)),
    VideoScenePreset("Cat Rain", "Window rain ambience", Color(0xFF1E3A8A), Color(0xFF0B132B), Color(0xFF60A5FA)),
    VideoScenePreset("Cartoon Walk", "Warm sunset stroll", Color(0xFF92400E), Color(0xFF1F130B), Color(0xFFF59E0B)),
    VideoScenePreset("Summer Home", "Pastel evening glow", Color(0xFF9D174D), Color(0xFF1F0C18), Color(0xFFEC4899)),
    VideoScenePreset("Summer Village", "Golden coast twilight", Color(0xFF9A3412), Color(0xFF1F110A), Color(0xFFFF6D00)),
    VideoScenePreset("Snowy Home", "Soft winter snowfall", Color(0xFF0369A1), Color(0xFF082032), Color(0xFF38BDF8)),
)

private val FLOATING_PLAYER_PRESETS = listOf(
    "None (Classic)" to "Clean dark pill",
    "Cartoon" to "Animated character",
    "Ocean Wave" to "Deep cyan waves",
    "Neon Gradient" to "Violet pink glow",
)

/**
 * Discord-style clean Appearance & Themes hub.
 * Keeps Quick Palette & Mode compact at top, routes quick pickers to clean BottomSheets,
 * and delegates larger visual catalogs to dedicated subpages so nothing ever crowds one page.
 */
@Composable
fun ThemeStudioScreen(
    viewModel: SettingsViewModel,
    playerViewModel: PlayerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToScenesAndFloating: () -> Unit,
    onNavigateToSurfaceEffects: () -> Unit = {},
    onNavigateToWinterEvent: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val appThemeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()
    val accentColorHex by viewModel.accentColor.collectAsStateWithLifecycle()
    val gridViewSize by viewModel.gridViewSize.collectAsStateWithLifecycle()
    val currentPremiumTheme by playerViewModel.playerTheme.collectAsStateWithLifecycle()

    val accentColor = remember(accentColorHex) {
        runCatching { Color(android.graphics.Color.parseColor(accentColorHex.replace("0xFF", "#"))) }
            .getOrDefault(Color(0xFF3182CE))
    }

    val themeDataStore = remember(context) { DataStoreManager(context) }
    val playerStyle by themeDataStore.playerStyleFlow.collectAsState(initial = DataStoreManager.PLAYER_STYLE_MATERIAL3)
    val seekbarStyle by themeDataStore.seekbarStyleFlow.collectAsState(initial = DataStoreManager.SEEKBAR_STYLE_DEFAULT)
    val seasonalTheme by themeDataStore.seasonalThemeFlow.collectAsState(initial = DataStoreManager.SEASONAL_THEME_NONE)
    val surfaceOnSearch by themeDataStore.surfaceEffectOnSearchFlow.collectAsState(initial = true)
    val surfaceOnMiniPlayer by themeDataStore.surfaceEffectOnMiniPlayerFlow.collectAsState(initial = true)
    val surfaceOnTabs by themeDataStore.surfaceEffectOnTabsFlow.collectAsState(initial = true)
    val eventState by SeasonalEventManager.state.collectAsState()
    LaunchedEffect(context) {
        SeasonalEventManager.ensureLoaded(context)
    }

    val widgetPrefs = remember(context) { context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE) }
    var selectedFloatingTheme by remember {
        mutableStateOf(widgetPrefs.getString("selected_theme", "Cartoon") ?: "Cartoon")
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                selectedFloatingTheme = widgetPrefs.getString("selected_theme", "Cartoon") ?: "Cartoon"
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val nowPlayingStyles = remember {
        listOf(
            Triple(DataStoreManager.PLAYER_STYLE_MATERIAL3, "Material 3", "Clean classic layout"),
            Triple(DataStoreManager.PLAYER_STYLE_M3_EXPRESSIVE, "M3 Expressive", "Wavy & morphing"),
            Triple(DataStoreManager.PLAYER_STYLE_APPLE_MUSIC, "Apple Music", "Blurred glass lyrics"),
            Triple(DataStoreManager.PLAYER_STYLE_CINEMA, "Cinema", "Full-bleed immersive"),
        )
    }
    val currentNowPlayingStyle = nowPlayingStyles.firstOrNull { it.first == playerStyle } ?: nowPlayingStyles.first()
    val effectiveSeekbarStyle = when {
        seekbarStyle == DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS &&
            !eventState.isItemUsable(WinterFrostEventRules.ITEM_SNOW_EXPRESS_SEEKBAR) -> DataStoreManager.SEEKBAR_STYLE_DEFAULT
        seekbarStyle == DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN &&
            !eventState.isItemUsable(WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR) -> DataStoreManager.SEEKBAR_STYLE_DEFAULT
        else -> seekbarStyle
    }
    val currentSeekbarOption = LYTRIX_SEEKBAR_STYLE_OPTIONS.firstOrNull { it.key == effectiveSeekbarStyle }
        ?: LYTRIX_SEEKBAR_STYLE_OPTIONS.first()

    var showNowPlayingDesignSheet by remember { mutableStateOf(false) }
    var showSeekbarStyleSheet by remember { mutableStateOf(false) }
    var showSnowExpressUnlockDialog by remember { mutableStateOf(false) }
    var showMetroTrainUnlockDialog by remember { mutableStateOf(false) }
    var showAppIconDialog by remember { mutableStateOf(false) }
    var currentAppIcon by remember { mutableStateOf(AppIconManager.getCurrentIcon(context)) }

    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            viewModel.setCustomBackgroundUri(uri.toString())
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = getString("theme"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = TablerIcons.ArrowLeft,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
                actions = {
                    Row(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.09f)),
                    ) {
                        IconButton(onClick = { viewModel.setGridViewSize(1) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_list_view),
                                contentDescription = "List View",
                                tint = if (gridViewSize == 1) accentColor else Color.Gray,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { viewModel.setGridViewSize(2) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_grid_view),
                                contentDescription = "2-Column Grid",
                                tint = if (gridViewSize == 2) accentColor else Color.Gray,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { viewModel.setGridViewSize(3) }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                painter = painterResource(R.drawable.ic_grid_3x3),
                                contentDescription = "3-Column Grid",
                                tint = if (gridViewSize == 3) accentColor else Color.Gray,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientThemeGlow(tint = accentColor, intensity = 0.20f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Compact Discord-style "Theme & Palette" Card (Borderless M3 tonal surface)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Theme & Palette",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "$appThemeMode mode • ${
                                        when (gridViewSize) {
                                            1 -> "List"
                                            2 -> "2-Col Grid"
                                            else -> "3-Col Grid"
                                        }
                                    }",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            // Subtle miniature library swatch reflecting live theme mode & grid
                            MiniPalettePreviewChip(
                                accentColor = accentColor,
                                appThemeMode = appThemeMode,
                                gridViewSize = gridViewSize,
                            )
                        }

                        // Segmented Dark | Light | System pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                "Dark" to getString("dark"),
                                "Light" to getString("light"),
                                "System" to getString("system"),
                            ).forEach { (modeStr, displayName) ->
                                val isSelected = appThemeMode == modeStr
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) accentColor else Color.Transparent)
                                        .clickable { viewModel.setAppThemeMode(modeStr) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = displayName,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }

                        // Accent Circles + Gallery Wallpaper Picker
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val colors = listOf(
                                "0xFF3182CE",
                                "0xFF805AD5",
                                "0xFFE53E3E",
                                "0xFF38A169",
                                "0xFFD69E2E",
                                "0xFFD53F8C",
                            )
                            colors.forEach { hex ->
                                val parsedColor = runCatching {
                                    Color(android.graphics.Color.parseColor(hex.replace("0xFF", "#")))
                                }.getOrDefault(accentColor)
                                val selected = accentColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(parsedColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 0.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            viewModel.setAccentColor(hex)
                                            viewModel.setCustomBackgroundUri("")
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .clickable {
                                        pickMedia.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = TablerIcons.Photo,
                                    contentDescription = "Custom Wallpaper",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // 2. Discord-style Clean Navigation Rows (No Clutter!)
                AppearanceMenuRow(
                    icon = Icons.Rounded.PlayCircleOutline,
                    title = "Now Playing Design",
                    subtitle = currentNowPlayingStyle.second,
                    accentColor = accentColor,
                    onClick = { showNowPlayingDesignSheet = true },
                )

                AppearanceMenuRow(
                    icon = Icons.Rounded.LinearScale,
                    title = "Seekbar Style",
                    subtitle = currentSeekbarOption.title,
                    accentColor = accentColor,
                    badge = currentSeekbarOption.badge,
                    onClick = { showSeekbarStyleSheet = true },
                )

                val frostUsable = eventState.isItemUsable(WinterFrostEventRules.ITEM_FROSTED_ICE_PILL)
                val frostActive = seasonalTheme == DataStoreManager.SEASONAL_THEME_WINTER_FROST && frostUsable
                val frostSummary = if (frostActive) {
                    val activeTargets = buildList {
                        if (surfaceOnSearch) add("Search")
                        if (surfaceOnMiniPlayer) add("MiniPlayer")
                        if (surfaceOnTabs) add("Tabs")
                    }
                    if (activeTargets.isEmpty()) "Frosted Ice (No targets selected)"
                    else "Frosted Ice • ${activeTargets.joinToString(", ")}"
                } else {
                    "Off • Search, MiniPlayer & Tabs"
                }

                AppearanceMenuRow(
                    icon = Icons.Rounded.AcUnit,
                    title = "Surface Effects",
                    subtitle = frostSummary,
                    accentColor = if (frostActive) Color(0xFF38BDF8) else accentColor,
                    badge = if (frostActive) "FROST" else null,
                    onClick = onNavigateToSurfaceEffects,
                )

                AppearanceMenuRow(
                    icon = Icons.Rounded.Layers,
                    title = "Scenes & Floating Player",
                    subtitle = "$currentPremiumTheme • Floating: $selectedFloatingTheme",
                    accentColor = accentColor,
                    onClick = onNavigateToScenesAndFloating,
                )

                // App Icon Row with live thumbnail preview
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showAppIconDialog = true },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(currentAppIcon.previewDrawableRes),
                                contentDescription = currentAppIcon.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App Icon Style",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = currentAppIcon.title,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = TablerIcons.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // 3. Slim Seasonal Events Banner Card (opens Winter Frost Event Hub)
                val eventEnded = eventState.isEnded()
                val daysLeft = eventState.daysLeft()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0EA5E9).copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onNavigateToWinterEvent),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF38BDF8).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = eventState.eventTitle,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF38BDF8).copy(alpha = 0.20f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (eventEnded) "ENDED" else "${daysLeft}D LEFT",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF7DD3FC),
                                    )
                                }
                            }
                            Text(
                                text = if (eventEnded) {
                                    "Event Ended • ${eventState.tokens} ❄️ Snowflakes"
                                } else {
                                    "Missions, Lucky Spin & Shop • ${eventState.tokens} ❄️ Snowflakes"
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = TablerIcons.ChevronRight,
                            contentDescription = null,
                            tint = Color(0xFF7DD3FC),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Clean Original Now Playing Design BottomSheet (restored verbatim in style!)
    if (showNowPlayingDesignSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNowPlayingDesignSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Now Playing Design",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Choose how the full-screen audio player looks",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                nowPlayingStyles.forEach { (styleKey, styleTitle, styleSub) ->
                    val isSelected = playerStyle == styleKey
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) accentColor.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (isSelected) BorderStroke(1.5.dp, accentColor) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                scope.launch { themeDataStore.setPlayerStyle(styleKey) }
                                showNowPlayingDesignSheet = false
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) accentColor.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = TablerIcons.PlayerPlay,
                                    contentDescription = null,
                                    tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = styleTitle,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = styleSub,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    scope.launch { themeDataStore.setPlayerStyle(styleKey) }
                                    showNowPlayingDesignSheet = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = accentColor),
                            )
                        }
                    }
                }
            }
        }
    }

    // Seekbar Style Modal BottomSheet with Live Train/Wavy Previews
    if (showSeekbarStyleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSeekbarStyleSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Seekbar Style",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Applies across all Now Playing screens",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )

                val nativeForPreview = if (playerStyle == DataStoreManager.PLAYER_STYLE_M3_EXPRESSIVE) {
                    DataStoreManager.SEEKBAR_STYLE_WAVY
                } else {
                    DataStoreManager.SEEKBAR_STYLE_CLASSIC
                }

                val snowExpressAccess = eventState.accessFor(WinterFrostEventRules.ITEM_SNOW_EXPRESS_SEEKBAR)
                val snowExpressUsable = WinterFrostEventRules.isItemUsable(snowExpressAccess)
                val metroTrainAccess = eventState.accessFor(WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR)
                val metroTrainUsable = WinterFrostEventRules.isItemUsable(metroTrainAccess)
                LYTRIX_SEEKBAR_STYLE_OPTIONS.forEach { option ->
                    val lockedInVault = (option.key == DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS && !snowExpressUsable) ||
                        (option.key == DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN && !metroTrainUsable)
                    val isSelected = effectiveSeekbarStyle == option.key && !lockedInVault
                    val effectivePreviewStyle = LytrixSeekBarMath.resolveEffectiveStyle(
                        configuredStyle = option.key,
                        nativeStyle = nativeForPreview,
                    )
                    val rentalBadge = if (option.key == DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS &&
                        snowExpressAccess is WinterFrostEventRules.ItemAccess.Rented
                    ) {
                        WinterFrostEventRules.formatRemainingDuration(snowExpressAccess.remainingMs)
                    } else null
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) accentColor.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (isSelected) BorderStroke(1.5.dp, accentColor) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                when {
                                    option.key == DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS && !snowExpressUsable ->
                                        showSnowExpressUnlockDialog = true
                                    option.key == DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN && !metroTrainUsable ->
                                        showMetroTrainUnlockDialog = true
                                    else -> {
                                        scope.launch { themeDataStore.setSeekbarStyle(option.key) }
                                        showSeekbarStyleSheet = false
                                    }
                                }
                            },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = option.title,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                )
                                val chipLabel = when {
                                    lockedInVault -> "EVENT"
                                    rentalBadge != null -> "24H • ${rentalBadge.uppercase()}"
                                    option.key == DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS &&
                                        snowExpressAccess is WinterFrostEventRules.ItemAccess.Owned -> "EVENT • OWNED"
                                    option.key == DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN &&
                                        metroTrainAccess is WinterFrostEventRules.ItemAccess.Owned -> "EVENT • OWNED"
                                    else -> option.badge
                                }
                                if (chipLabel != null) {
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                (if (lockedInVault) Color(0xFF0EA5E9) else accentColor).copy(alpha = 0.20f)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (lockedInVault) Color(0xFF7DD3FC) else accentColor,
                                        )
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                if (lockedInVault) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Watch Ad to unlock 24h",
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = {
                                            scope.launch { themeDataStore.setSeekbarStyle(option.key) }
                                            showSeekbarStyleSheet = false
                                        },
                                        colors = RadioButtonDefaults.colors(selectedColor = accentColor),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            if (option.key != DataStoreManager.SEEKBAR_STYLE_DEFAULT) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF101319))
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    LytrixSeekBarLivePreview(
                                        style = effectivePreviewStyle,
                                        activeColor = accentColor,
                                        height = 30.dp,
                                    )
                                }
                            } else {
                                Text(
                                    text = option.subtitle,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSnowExpressUnlockDialog) {
        val eventEnded = eventState.isEnded()
        val snowItem = WinterFrostEventRules.catalog.firstOrNull { it.id == WinterFrostEventRules.ITEM_SNOW_EXPRESS_SEEKBAR }
        val snowCost = snowItem?.let { eventState.costFor(it) } ?: 950
        AlertDialog(
            onDismissRequest = { showSnowExpressUnlockDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AcUnit,
                    contentDescription = null,
                    tint = Color(0xFF7DD3FC),
                )
            },
            title = {
                Text(
                    text = "Event Exclusive — Snow Express",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = if (!eventEnded) {
                        "Unlock permanently in the ${eventState.eventTitle} ($snowCost Snowflakes), or watch a short ad to preview the Snow Express seekbar for 24 hours."
                    } else {
                        "The ${eventState.eventTitle} has ended. Watch a short ad to preview the Snow Express train seekbar for 24 hours."
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!AdManager.isNetworkAvailable(context)) {
                            Toast.makeText(
                                context,
                                "Internet required to watch ad for 24h preview",
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            val act = context.findHostActivity()
                            if (act != null) {
                                showSnowExpressUnlockDialog = false
                                AdManager.showAdNow(act) {
                                    SeasonalEventManager.grant24hAdRental(
                                        context,
                                        WinterFrostEventRules.ITEM_SNOW_EXPRESS_SEEKBAR,
                                    )
                                    scope.launch {
                                        themeDataStore.setSeekbarStyle(DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS)
                                    }
                                    Toast.makeText(
                                        context,
                                        "Snow Express unlocked for 24 hours!",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    showSeekbarStyleSheet = false
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF38BDF8),
                        contentColor = Color(0xFF061624),
                    ),
                ) {
                    Text("Watch Ad • 24h", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!eventEnded) {
                        TextButton(
                            onClick = {
                                showSnowExpressUnlockDialog = false
                                showSeekbarStyleSheet = false
                                onNavigateToWinterEvent()
                            },
                        ) {
                            Text("Open Event")
                        }
                    }
                    TextButton(onClick = { showSnowExpressUnlockDialog = false }) {
                        Text("Cancel")
                    }
                }
            },
        )
    }

    if (showMetroTrainUnlockDialog) {
        val eventEnded = eventState.isEnded()
        AlertDialog(
            onDismissRequest = { showMetroTrainUnlockDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AcUnit,
                    contentDescription = null,
                    tint = accentColor,
                )
            },
            title = {
                Text(
                    text = "Event Gift — Metro Train",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "Watch 1 Rewarded Ad to unlock Metro Train Seekbar permanently on your account (saved across future events and backups).",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!AdManager.isNetworkAvailable(context)) {
                            Toast.makeText(
                                context,
                                "Internet required to watch ad",
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            val act = context.findHostActivity()
                            if (act != null) {
                                showMetroTrainUnlockDialog = false
                                AdManager.showAdNow(act) {
                                    SeasonalEventManager.unlockItemWithSingleAd(
                                        context,
                                        WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR,
                                    )
                                    scope.launch {
                                        themeDataStore.setSeekbarStyle(DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN)
                                    }
                                    Toast.makeText(
                                        context,
                                        "Metro Train unlocked forever!",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    showSeekbarStyleSheet = false
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Watch 1 Ad • Keep", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!eventEnded) {
                        TextButton(
                            onClick = {
                                showMetroTrainUnlockDialog = false
                                showSeekbarStyleSheet = false
                                onNavigateToWinterEvent()
                            },
                        ) {
                            Text("Open Event")
                        }
                    }
                    TextButton(onClick = { showMetroTrainUnlockDialog = false }) {
                        Text("Cancel")
                    }
                }
            },
        )
    }

    if (showAppIconDialog) {
        AppIconPickerDialog(
            accentColor = accentColor,
            onDismiss = { showAppIconDialog = false },
            onIconChanged = { currentAppIcon = it },
        )
    }
}

/**
 * Dedicated full subpage for Video Scenes, Floating Player Pill, and upcoming Event Visual Effects.
 */
@Composable
fun ScenesAndFloatingScreen(
    viewModel: SettingsViewModel,
    playerViewModel: PlayerViewModel,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val accentColorHex by viewModel.accentColor.collectAsStateWithLifecycle()
    val currentPremiumTheme by playerViewModel.playerTheme.collectAsStateWithLifecycle()
    val accentColor = remember(accentColorHex) {
        runCatching { Color(android.graphics.Color.parseColor(accentColorHex.replace("0xFF", "#"))) }
            .getOrDefault(Color(0xFF3182CE))
    }

    val widgetPrefs = remember(context) { context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE) }
    var selectedFloatingTheme by remember {
        mutableStateOf(widgetPrefs.getString("selected_theme", "Cartoon") ?: "Cartoon")
    }
    var isPremiumUser by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isPremiumUser = AdManager.hasPremiumFeatures(context)
    }

    SettingsSubScreen(
        title = "Scenes & Floating Player",
        onNavigateBack = onNavigateBack,
    ) {
        // Section 1: Animated Video Themes
        Text(
            text = "Animated Video Themes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Ambient moving backdrops across the player and library.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VIDEO_SCENE_PRESETS.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { preset ->
                        val isSelected = currentPremiumTheme == preset.name
                        val isLocked = preset.name != "Solid Default" && !isPremiumUser
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) accentColor.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = if (isSelected) BorderStroke(1.5.dp, accentColor) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    if (!isLocked) {
                                        playerViewModel.setPlayerTheme(preset.name)
                                        AnalyticsManager.logThemeChanged(preset.name)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Please activate Premium to unlock this theme!",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.verticalGradient(listOf(preset.topColor, preset.bottomColor))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawCircle(
                                            color = preset.accentDot.copy(alpha = 0.36f),
                                            radius = size.minDimension * 0.4f,
                                            center = Offset(size.width * 0.78f, size.height * 0.3f),
                                        )
                                    }
                                    if (isLocked) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.35f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Locked",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    } else if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(accentColor),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = preset.name,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = preset.subtitle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Section 2: Floating Player Themes
        Text(
            text = "Floating Player Themes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Applies to the overlay floating mini-player pill.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FLOATING_PLAYER_PRESETS.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { (themeName, subtitle) ->
                        val isSelected = selectedFloatingTheme == themeName
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) accentColor.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = if (isSelected) BorderStroke(1.5.dp, accentColor) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    selectedFloatingTheme = themeName
                                    widgetPrefs.edit().putString("selected_theme", themeName).apply()
                                },
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF141418)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    FloatingWidgetMockup(themeName = themeName, accentColor = accentColor)
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = accentColor,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(16.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = themeName,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = subtitle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
private fun AppearanceMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accentColor.copy(alpha = 0.18f))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = badge,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor,
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = TablerIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun MiniPalettePreviewChip(
    accentColor: Color,
    appThemeMode: String,
    gridViewSize: Int,
) {
    val surfaceColor = if (appThemeMode == "Light") Color(0xFFF3F5FA) else Color(0xFF141822)
    val barColor = if (appThemeMode == "Light") Color(0xFF232732) else Color(0xFFE6EAF5)
    Box(
        modifier = Modifier
            .width(68.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(surfaceColor)
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(6.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = gridViewSize.coerceIn(1, 3)
            if (cols == 1) {
                for (r in 0..2) {
                    val y = r * (size.height / 3f) + 2f
                    drawCircle(accentColor, radius = 3.5f, center = Offset(5f, y + 3f))
                    drawRoundRect(
                        color = barColor.copy(alpha = 0.45f),
                        topLeft = Offset(14f, y),
                        size = Size((size.width - 16f).coerceAtLeast(8f), 4f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }
            } else {
                val cellW = (size.width - (cols - 1) * 4f) / cols
                val cellH = (size.height - 4f) * 0.46f
                for (r in 0..1) {
                    for (c in 0 until cols) {
                        drawRoundRect(
                            color = if (r == 0 && c == 0) accentColor else barColor.copy(alpha = 0.35f),
                            topLeft = Offset(c * (cellW + 4f), r * (cellH + 4f)),
                            size = Size(cellW, cellH),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }
                }
            }
        }
    }
}
