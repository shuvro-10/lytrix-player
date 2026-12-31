@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import coil.compose.AsyncImage
import com.musicplayer.lytrix.data.preferences.AndroidRefreshRateMode
import com.musicplayer.lytrix.data.preferences.DataStoreManager
import com.musicplayer.lytrix.data.preferences.PlaybackAndLocalePreferences
import com.musicplayer.lytrix.ui.AdManager
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.SettingsViewModel
import com.musicplayer.lytrix.ui.display.supportedRefreshRatesLabel
import com.musicplayer.lytrix.ui.player.LYTRIX_SEEKBAR_STYLE_OPTIONS
import com.musicplayer.lytrix.ui.player.LytrixSeekBarLivePreview
import com.musicplayer.lytrix.ui.player.LytrixSeekBarMath
import com.musicplayer.lytrix.ui.theme.SeasonalEventManager
import com.musicplayer.lytrix.ui.theme.ThemePaletteStyle
import com.musicplayer.lytrix.ui.theme.WinterFrostEventRules
import com.musicplayer.lytrix.appicon.AppIconManager
import com.musicplayer.lytrix.ui.component.AppIconPickerDialog
import compose.icons.TablerIcons
import compose.icons.tablericons.ArrowLeft
import compose.icons.tablericons.ChevronRight
import compose.icons.tablericons.DeviceMobile
import compose.icons.tablericons.LayoutGrid
import compose.icons.tablericons.List
import compose.icons.tablericons.Moon
import compose.icons.tablericons.Photo
import compose.icons.tablericons.PlayerPlay
import compose.icons.tablericons.Sun
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val AppearanceAccentColors = listOf(
    "0xFF3182CE" to Color(0xFF3182CE),
    "0xFFE53E3E" to Color(0xFFE53E3E),
    "0xFF38A169" to Color(0xFF38A169),
    "0xFF805AD5" to Color(0xFF805AD5),
    "0xFFD69E2E" to Color(0xFFD69E2E),
    "0xFFDD6B20" to Color(0xFFDD6B20),
    "0xFF00B5D8" to Color(0xFF00B5D8),
    "0xFFEC4899" to Color(0xFFEC4899),
)

internal fun groupedCardShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 4.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

private tailrec fun Context.findActivityForAppearance(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForAppearance()
    else -> null
}

@Composable
fun AppearanceSettingsScreen(
    viewModel: SettingsViewModel,
    playerViewModel: PlayerViewModel? = null,
    onNavigateBack: () -> Unit,
    onNavigateToMiniPlayer: () -> Unit,
    onNavigateToVideoScenes: () -> Unit = {},
    onNavigateToFloatingPlayer: () -> Unit = {},
    onNavigateToSurfaceEffects: () -> Unit = {},
    onNavigateToWinterEvent: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val appThemeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()
    val accentColorHex by viewModel.accentColor.collectAsStateWithLifecycle()
    val customBgUri by viewModel.customBackgroundUri.collectAsStateWithLifecycle()
    val gridViewSize by viewModel.gridViewSize.collectAsStateWithLifecycle()
    val isPureBlack by viewModel.isPureBlack.collectAsStateWithLifecycle()
    val isDynamicTheme by viewModel.isDynamicTheme.collectAsStateWithLifecycle()
    val appearance by viewModel.appearanceSettings.collectAsStateWithLifecycle()
    val currentPremiumTheme = playerViewModel?.playerTheme?.collectAsStateWithLifecycle()?.value ?: "Solid Default"

    val themeDataStore = remember(context) { DataStoreManager(context) }
    val playerStyle by themeDataStore.playerStyleFlow.collectAsState(initial = DataStoreManager.PLAYER_STYLE_MATERIAL3)
    val seekbarStyle by themeDataStore.seekbarStyleFlow.collectAsState(initial = DataStoreManager.SEEKBAR_STYLE_DEFAULT)
    val seasonalTheme by themeDataStore.seasonalThemeFlow.collectAsState(initial = DataStoreManager.SEASONAL_THEME_NONE)
    val interactiveSnowEnabled by themeDataStore.interactiveSnowfallEnabledFlow.collectAsState(initial = false)
    val eventState by SeasonalEventManager.state.collectAsState()
    val playbackLocaleCfg by PlaybackAndLocalePreferences.observe(context).collectAsState()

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

    LaunchedEffect(context) {
        SeasonalEventManager.ensureLoaded(context)
    }

    val accentColor = remember(accentColorHex) {
        runCatching { Color(android.graphics.Color.parseColor(accentColorHex.replace("0xFF", "#"))) }
            .getOrDefault(Color(0xFF3182CE))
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
    val isTrainSeekbarActive = effectiveSeekbarStyle == DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN ||
        effectiveSeekbarStyle == DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS

    var showPaletteSheet by remember { mutableStateOf(false) }
    var showNowPlayingSheet by remember { mutableStateOf(false) }
    var showSeekbarSheet by remember { mutableStateOf(false) }
    var showSnowExpressUnlockDialog by remember { mutableStateOf(false) }
    var showMetroTrainUnlockDialog by remember { mutableStateOf(false) }
    var showAppIconDialog by remember { mutableStateOf(false) }
    var showRefreshRateDialog by remember { mutableStateOf(false) }
    var currentAppIcon by remember { mutableStateOf(AppIconManager.getCurrentIcon(context)) }

    val supportsMaterialYou = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isDarkOrSystem = appThemeMode != "Light"

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Appearance",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // ==========================================================
            // 1. THEME & COLORS
            // ==========================================================
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    AppearanceSectionHeader("Theme & Colors")
                    val themeItemCount = if (supportsMaterialYou) 6 else 5
                    var idx = 0

                    // Theme Mode (System / Light / Dark)
                    Surface(
                        shape = groupedCardShape(idx++, themeItemCount),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Theme mode",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    Triple("System", "System", TablerIcons.DeviceMobile),
                                    Triple("Light", "Light", TablerIcons.Sun),
                                    Triple("Dark", "Dark", TablerIcons.Moon),
                                ).forEach { (modeKey, label, icon) ->
                                    val selected = appThemeMode == modeKey ||
                                        (modeKey == "Dark" && (appThemeMode == "AMOLED" || appThemeMode == "Pure Black"))
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { viewModel.setAppThemeMode(modeKey) },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = label,
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Pure Black (AMOLED)
                    AppearanceSwitchRow(
                        title = "Pure Black (AMOLED)",
                        subtitle = if (isDarkOrSystem) "True #000000 dark background for OLED displays"
                        else "Switch to Dark or System mode to enable",
                        checked = isPureBlack && isDarkOrSystem,
                        enabled = isDarkOrSystem,
                        shape = groupedCardShape(idx++, themeItemCount),
                        onCheckedChange = { viewModel.setPureBlack(it) },
                    )

                    // Material You (Android 12+)
                    if (supportsMaterialYou) {
                        AppearanceSwitchRow(
                            title = "Material You",
                            subtitle = "Adapt app colors automatically from your system wallpaper",
                            checked = isDynamicTheme,
                            enabled = true,
                            shape = groupedCardShape(idx++, themeItemCount),
                            onCheckedChange = { viewModel.setDynamicTheme(it) },
                        )
                    }

                    // Accent Color Swatches
                    val accentEnabled = !(supportsMaterialYou && isDynamicTheme)
                    Surface(
                        shape = groupedCardShape(idx++, themeItemCount),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (accentEnabled) 1f else 0.48f),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Accent color",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!accentEnabled) {
                                    Text(
                                        text = "Controlled by Material You",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppearanceAccentColors.forEach { (hex, color) ->
                                    val selected = accentColorHex.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .clickable(enabled = accentEnabled) {
                                                viewModel.setAccentColor(hex)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected && accentEnabled) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Palette Style
                    AppearanceNavRow(
                        icon = Icons.Rounded.Palette,
                        title = "Color palette style",
                        subtitle = if (accentEnabled) {
                            "${appearance.paletteStyle.label} • ${appearance.paletteStyle.description}"
                        } else {
                            "Disabled while Material You is active"
                        },
                        enabled = accentEnabled,
                        shape = groupedCardShape(idx++, themeItemCount),
                        onClick = { showPaletteSheet = true },
                    )

                    // App Icon Style
                    Surface(
                        shape = groupedCardShape(idx, themeItemCount),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(groupedCardShape(idx, themeItemCount))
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
                                    text = "App icon",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = currentAppIcon.title,
                                    fontSize = 12.5.sp,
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
            }

            // ==========================================================
            // 2. PLAYER & MINIPLAYER
            // ==========================================================
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    AppearanceSectionHeader("Player & MiniPlayer")

                    AppearanceNavRow(
                        icon = Icons.Rounded.PlayCircle,
                        title = "MiniPlayer",
                        subtitle = "${appearance.miniPlayerStyle.label} • ${appearance.miniPlayerBackground.label} • ${appearance.miniPlayerButtons.size} buttons",
                        shape = groupedCardShape(0, 4),
                        onClick = onNavigateToMiniPlayer,
                    )

                    AppearanceNavRow(
                        icon = TablerIcons.PlayerPlay,
                        title = "Now Playing design",
                        subtitle = "${currentNowPlayingStyle.second} • ${currentNowPlayingStyle.third}",
                        shape = groupedCardShape(1, 4),
                        onClick = { showNowPlayingSheet = true },
                    )

                    AppearanceNavRow(
                        icon = Icons.Rounded.Tune,
                        title = "Seekbar style",
                        subtitle = "${currentSeekbarOption.title} • ${currentSeekbarOption.subtitle}",
                        shape = groupedCardShape(2, 4),
                        onClick = { showSeekbarSheet = true },
                    )

                    // Seekbar Track Thickness slider
                    Surface(
                        shape = groupedCardShape(3, 4),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (isTrainSeekbarActive) 0.48f else 1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Seekbar track thickness",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "${appearance.sliderTrackThicknessDp} dp",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (isTrainSeekbarActive) {
                                Text(
                                    text = "Not used by train seekbar styles",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Slider(
                                value = appearance.sliderTrackThicknessDp.toFloat(),
                                onValueChange = { viewModel.setSliderTrackThickness(it.roundToInt()) },
                                valueRange = 2f..10f,
                                steps = 7,
                                enabled = !isTrainSeekbarActive,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ),
                            )
                        }
                    }
                }
            }

            // ==========================================================
            // 3. THEMES & EFFECTS (Unified cleanly inside Appearance)
            // ==========================================================
            item {
                val frostUsable = eventState.isItemUsable(WinterFrostEventRules.ITEM_FROSTED_ICE_PILL)
                val frostActive = seasonalTheme == DataStoreManager.SEASONAL_THEME_WINTER_FROST && frostUsable
                val snowUsable = eventState.isItemUsable(WinterFrostEventRules.ITEM_INTERACTIVE_SNOWFALL)
                val snowActive = interactiveSnowEnabled && snowUsable
                val surfaceSummary = when {
                    frostActive && snowActive -> "Frosted Ice & Interactive Snowfall active"
                    frostActive -> "Frosted Ice active • Configure Snowfall"
                    snowActive -> "Interactive Snowfall active • Brush snow off bars"
                    else -> "Frosted Ice & Touch-Clear Snowfall"
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    AppearanceSectionHeader("Themes & Effects")

                    AppearanceNavRow(
                        icon = Icons.Rounded.Layers,
                        title = "Video scenes",
                        subtitle = "$currentPremiumTheme • 8 animated backdrops",
                        shape = groupedCardShape(0, 4),
                        onClick = onNavigateToVideoScenes,
                    )

                    AppearanceNavRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        title = "Floating player",
                        subtitle = "$selectedFloatingTheme • Overlay mini pill style",
                        shape = groupedCardShape(1, 4),
                        onClick = onNavigateToFloatingPlayer,
                    )

                    // Custom Wallpaper Row with live thumbnail preview + Pick / Clear
                    val hasCustomBg = customBgUri.isNotBlank()
                    val wallpaperShape = groupedCardShape(2, 4)
                    Surface(
                        shape = wallpaperShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(wallpaperShape)
                            .clickable {
                                pickMedia.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (hasCustomBg) {
                                    AsyncImage(
                                        model = customBgUri,
                                        contentDescription = "Wallpaper",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = TablerIcons.Photo,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Custom wallpaper",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (hasCustomBg) "Gallery photo active • Tap to change"
                                    else "Pick a gallery photo as app backdrop",
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (hasCustomBg) {
                                TextButton(onClick = { viewModel.setCustomBackgroundUri("") }) {
                                    Text("Clear", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = {
                                        pickMedia.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp),
                                ) {
                                    Text("Pick", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    AppearanceNavRow(
                        icon = Icons.Rounded.AcUnit,
                        title = "Surface effects",
                        subtitle = surfaceSummary,
                        shape = groupedCardShape(3, 4),
                        onClick = onNavigateToSurfaceEffects,
                    )
                }
            }

            // ==========================================================
            // 4. LIBRARY & DISPLAY
            // ==========================================================
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    AppearanceSectionHeader("Library & Display")

                    // Default Start Page (Offline Library vs Online Music)
                    Surface(
                        shape = groupedCardShape(0, 4),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column {
                                Text(
                                    text = "Default start page",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = appearance.defaultStartTab.subtitle,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                com.musicplayer.lytrix.ui.theme.DefaultStartTab.entries.forEach { tab ->
                                    val selected = appearance.defaultStartTab == tab
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { viewModel.setDefaultStartTab(tab) },
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = tab.label,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Library Grid / List Layout
                    Surface(
                        shape = groupedCardShape(1, 4),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Library layout",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    Triple(1, "List", TablerIcons.List),
                                    Triple(2, "2-Column", TablerIcons.LayoutGrid),
                                    Triple(3, "3-Column", TablerIcons.LayoutGrid),
                                ).forEach { (sizeValue, label, icon) ->
                                    val selected = gridViewSize == sizeValue
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { viewModel.setGridViewSize(sizeValue) },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = label,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Multiline song titles
                    AppearanceSwitchRow(
                        icon = Icons.Rounded.TextFields,
                        title = "Multiline song titles",
                        subtitle = "Show up to 2 lines for long track names in song lists",
                        checked = appearance.multilineSongTitles,
                        shape = groupedCardShape(2, 4),
                        onCheckedChange = { viewModel.setMultilineSongTitles(it) },
                    )

                    // Refresh rate
                    val supportedRates = (context as? Activity)?.supportedRefreshRatesLabel().orEmpty()
                    AppearanceNavRow(
                        icon = Icons.Rounded.Speed,
                        title = "Refresh rate",
                        subtitle = if (supportedRates.isNotBlank()) {
                            "${playbackLocaleCfg.refreshRateMode.label} • Device: $supportedRates"
                        } else {
                            playbackLocaleCfg.refreshRateMode.label
                        },
                        shape = groupedCardShape(3, 4),
                        onClick = { showRefreshRateDialog = true },
                    )
                }
            }

            // ==========================================================
            // 4. GESTURES & HAPTICS
            // ==========================================================
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    AppearanceSectionHeader("Gestures & Haptics")

                    AppearanceSwitchRow(
                        icon = Icons.Rounded.Swipe,
                        title = "Swipe MiniPlayer to change track",
                        subtitle = "Swipe left or right on the MiniPlayer to skip songs",
                        checked = appearance.swipeToChangeTrack,
                        shape = groupedCardShape(0, 3),
                        onCheckedChange = { viewModel.setSwipeToChangeTrack(it) },
                    )

                    Surface(
                        shape = groupedCardShape(1, 3),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (appearance.swipeToChangeTrack) 1f else 0.48f),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Swipe sensitivity",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "${appearance.swipeSensitivity}%",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Higher sensitivity requires a shorter horizontal swipe",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = appearance.swipeSensitivity.toFloat(),
                                onValueChange = { viewModel.setSwipeSensitivity(it.roundToInt()) },
                                valueRange = 0f..100f,
                                enabled = appearance.swipeToChangeTrack,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ),
                            )
                        }
                    }

                    AppearanceSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Haptic feedback",
                        subtitle = "Subtle vibration on controls, seekbar and gestures",
                        checked = appearance.hapticsEnabled,
                        shape = groupedCardShape(2, 3),
                        onCheckedChange = { viewModel.setHapticFeedbackEnabled(it) },
                    )
                }
            }
        }
    }

    // Palette Style BottomSheet (Borderless M3E)
    if (showPaletteSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPaletteSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Color palette style",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Controls how surfaces and tonal accents are generated from your accent color",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                ThemePaletteStyle.entries.forEach { style ->
                    val selected = appearance.paletteStyle == style
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                viewModel.setPaletteStyle(style)
                                showPaletteSheet = false
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.label,
                                    fontSize = 15.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = style.description,
                                    fontSize = 12.5.sp,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    viewModel.setPaletteStyle(style)
                                    showPaletteSheet = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    // Now Playing Design BottomSheet (Borderless M3E)
    if (showNowPlayingSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNowPlayingSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Now Playing design",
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
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                scope.launch { themeDataStore.setPlayerStyle(styleKey) }
                                showNowPlayingSheet = false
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
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.surfaceContainerHighest
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = TablerIcons.PlayerPlay,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = styleTitle,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = styleSub,
                                    fontSize = 12.sp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    scope.launch { themeDataStore.setPlayerStyle(styleKey) }
                                    showNowPlayingSheet = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    // Seekbar Style BottomSheet (Borderless M3E with Live Previews)
    if (showSeekbarSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSeekbarSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Seekbar style",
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
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer,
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
                                        showSeekbarSheet = false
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
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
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
                                                (if (lockedInVault) Color(0xFF0EA5E9) else MaterialTheme.colorScheme.primary)
                                                    .copy(alpha = 0.20f)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (lockedInVault) Color(0xFF7DD3FC) else MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                if (lockedInVault) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Locked",
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = {
                                            scope.launch { themeDataStore.setSeekbarStyle(option.key) }
                                            showSeekbarSheet = false
                                        },
                                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary),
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
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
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
            icon = { Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = Color(0xFF7DD3FC)) },
            title = { Text("Event Exclusive — Snow Express", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (!eventEnded) {
                        "Unlock permanently in the ${eventState.eventTitle} ($snowCost Snowflakes), or watch a short ad to preview the Snow Express seekbar for 24 hours."
                    } else {
                        "The ${eventState.eventTitle} has ended. Watch a short ad to preview the Snow Express train seekbar for 24 hours."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!AdManager.isNetworkAvailable(context)) {
                            Toast.makeText(context, "Internet required to watch ad for 24h preview", Toast.LENGTH_SHORT).show()
                        } else {
                            val act = context.findActivityForAppearance()
                            if (act != null) {
                                showSnowExpressUnlockDialog = false
                                AdManager.showAdNow(act) {
                                    SeasonalEventManager.grant24hAdRental(context, WinterFrostEventRules.ITEM_SNOW_EXPRESS_SEEKBAR)
                                    scope.launch { themeDataStore.setSeekbarStyle(DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS) }
                                    Toast.makeText(context, "Snow Express unlocked for 24 hours!", Toast.LENGTH_SHORT).show()
                                    showSeekbarSheet = false
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF061624)),
                ) {
                    Text("Watch Ad • 24h", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!eventEnded) {
                        TextButton(onClick = {
                            showSnowExpressUnlockDialog = false
                            showSeekbarSheet = false
                            onNavigateToWinterEvent()
                        }) { Text("Open Event") }
                    }
                    TextButton(onClick = { showSnowExpressUnlockDialog = false }) { Text("Cancel") }
                }
            },
        )
    }

    if (showMetroTrainUnlockDialog) {
        val eventEnded = eventState.isEnded()
        AlertDialog(
            onDismissRequest = { showMetroTrainUnlockDialog = false },
            icon = { Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = accentColor) },
            title = { Text("Event Gift — Metro Train", fontWeight = FontWeight.Bold) },
            text = {
                Text("Watch 1 Rewarded Ad to unlock Metro Train Seekbar permanently on your account (saved across future events and backups).")
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!AdManager.isNetworkAvailable(context)) {
                            Toast.makeText(context, "Internet required to watch ad", Toast.LENGTH_SHORT).show()
                        } else {
                            val act = context.findActivityForAppearance()
                            if (act != null) {
                                showMetroTrainUnlockDialog = false
                                AdManager.showAdNow(act) {
                                    SeasonalEventManager.unlockItemWithSingleAd(context, WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR)
                                    scope.launch { themeDataStore.setSeekbarStyle(DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN) }
                                    Toast.makeText(context, "Metro Train unlocked forever!", Toast.LENGTH_SHORT).show()
                                    showSeekbarSheet = false
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                ) {
                    Text("Watch 1 Ad • Keep", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!eventEnded) {
                        TextButton(onClick = {
                            showMetroTrainUnlockDialog = false
                            showSeekbarSheet = false
                            onNavigateToWinterEvent()
                        }) { Text("Open Event") }
                    }
                    TextButton(onClick = { showMetroTrainUnlockDialog = false }) { Text("Cancel") }
                }
            },
        )
    }

    if (showAppIconDialog) {
        AppIconPickerDialog(
            accentColor = MaterialTheme.colorScheme.primary,
            onDismiss = { showAppIconDialog = false },
            onIconChanged = { currentAppIcon = it },
        )
    }

    if (showRefreshRateDialog) {
        val supportedRatesText = (context as? Activity)?.supportedRefreshRatesLabel()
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
                    AndroidRefreshRateMode.entries.forEach { mode ->
                        val selected = playbackLocaleCfg.refreshRateMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    PlaybackAndLocalePreferences.setRefreshRateMode(context, mode)
                                    showRefreshRateDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    PlaybackAndLocalePreferences.setRefreshRateMode(context, mode)
                                    showRefreshRateDialog = false
                                },
                            )
                            Spacer(Modifier.width(8.dp))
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
}

@Composable
internal fun AppearanceSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
    )
}

@Composable
internal fun AppearanceNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    shape: RoundedCornerShape,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.48f)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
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
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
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
internal fun AppearanceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: RoundedCornerShape,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.48f)
            .clip(shape)
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        }
    }
}
