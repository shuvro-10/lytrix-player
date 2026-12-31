@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicplayer.lytrix.ui.AdManager
import com.musicplayer.lytrix.data.preferences.DataStoreManager
import com.musicplayer.lytrix.ui.PlayerViewModel
import com.musicplayer.lytrix.ui.component.FrostedIceSkatersOverlay
import com.musicplayer.lytrix.ui.isPremiumVideoThemeActive
import com.musicplayer.lytrix.ui.theme.SeasonalEventManager
import com.musicplayer.lytrix.ui.theme.WinterFrostEventRules
import compose.icons.TablerIcons
import compose.icons.tablericons.ArrowLeft
import kotlinx.coroutines.launch

private tailrec fun Context.findActivityForAd(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityForAd()
    else -> null
}

private val SurfaceFrostBlue = Color(0xFF7DD3FC)
private val SurfaceIceAccent = Color(0xFF38BDF8)

/**
 * Dedicated borderless Material 3 Expressive Surface Effects gallery page:
 * 1. Live Preview card (Search bar + MiniPlayer + Tabs & Nav bar)
 * 2. "Apply Effect On" 2x2 selector grid (Search Bar, MiniPlayer, Tabs & Nav Bar, Now Playing)
 * 3. "All Seasonal & Event Themes" 2-column showcase grid (supports future events cleanly)
 */
@Composable
fun SurfaceEffectsScreen(
    playerViewModel: PlayerViewModel? = null,
    onNavigateBack: () -> Unit,
    onNavigateToWinterEvent: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dataStore = remember(context) { DataStoreManager(context) }

    val seasonalTheme by dataStore.seasonalThemeFlow.collectAsState(initial = DataStoreManager.SEASONAL_THEME_NONE)
    val onSearch by dataStore.surfaceEffectOnSearchFlow.collectAsState(initial = true)
    val onMiniPlayer by dataStore.surfaceEffectOnMiniPlayerFlow.collectAsState(initial = true)
    val onTabs by dataStore.surfaceEffectOnTabsFlow.collectAsState(initial = true)
    val interactiveSnowEnabled by dataStore.interactiveSnowfallEnabledFlow.collectAsState(initial = false)
    val interactiveSnowOnLedges by dataStore.interactiveSnowfallOnLedgesFlow.collectAsState(initial = true)
    val currentPremiumTheme = playerViewModel?.playerTheme?.collectAsStateWithLifecycle()?.value ?: "Solid Default"
    val hasConflictingVideoScene = isPremiumVideoThemeActive(currentPremiumTheme)

    val eventState by SeasonalEventManager.state.collectAsState()
    LaunchedEffect(Unit) {
        SeasonalEventManager.ensureLoaded(context)
    }

    val frostAccess = eventState.accessFor(WinterFrostEventRules.ITEM_FROSTED_ICE_PILL)
    val isFrostUsable = WinterFrostEventRules.isItemUsable(frostAccess)
    val isFrostSelected = seasonalTheme == DataStoreManager.SEASONAL_THEME_WINTER_FROST && isFrostUsable

    val snowAccess = eventState.accessFor(WinterFrostEventRules.ITEM_INTERACTIVE_SNOWFALL)
    val isSnowUsable = WinterFrostEventRules.isItemUsable(snowAccess)
    val isSnowActive = interactiveSnowEnabled && isSnowUsable

    var showFrostUnlockDialog by remember { mutableStateOf(false) }
    var showSnowUnlockDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Surface Effects",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = TablerIcons.ArrowLeft,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = CircleShape,
                        color = if (isFrostSelected) Color(0xFF173652) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.padding(end = 14.dp),
                    ) {
                        Text(
                            text = if (isFrostSelected) "Frosted Ice" else "Standard",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFrostSelected) Color(0xFFE0F7FF) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // ─────────────────────────────────────────────
            // 1. LIVE PREVIEW CARD (Borderless Tonal)
            // ─────────────────────────────────────────────
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Live Preview",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    // Miniature Search Capsule
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFrostSelected && onSearch) Color(0xFF0A141E)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        FrostedIceSkatersOverlay(
                            cornerRadius = 22.dp,
                            isLightSurface = false,
                            compact = true,
                            skaterCount = 2,
                            enabled = isFrostSelected && onSearch,
                        )
                        val searchFrosted = isFrostSelected && onSearch
                        val searchFg = if (searchFrosted) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = searchFg,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Search songs...",
                                fontSize = 13.sp,
                                color = searchFg,
                            )
                        }
                    }

                    // Miniature MiniPlayer Capsule
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (isFrostSelected && onMiniPlayer) Color(0xFF0B1622)
                                else MaterialTheme.colorScheme.surfaceContainer
                            ),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        FrostedIceSkatersOverlay(
                            cornerRadius = 18.dp,
                            isLightSurface = false,
                            compact = true,
                            skaterCount = 3,
                            enabled = isFrostSelected && onMiniPlayer,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF284B6E)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = SurfaceFrostBlue,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            val miniFrosted = isFrostSelected && onMiniPlayer
                            val miniFg = if (miniFrosted) Color.White else MaterialTheme.colorScheme.onSurface
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Winter Waltz • Frost Ensemble",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = miniFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = null,
                                tint = miniFg,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // Miniature Bottom Navigation / Tabs Bar Capsule
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFrostSelected && onTabs) Color(0xFF0A141E)
                                else MaterialTheme.colorScheme.surfaceContainer
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        FrostedIceSkatersOverlay(
                            cornerRadius = 22.dp,
                            isLightSurface = false,
                            compact = true,
                            skaterCount = 1,
                            enabled = isFrostSelected && onTabs,
                        )
                        val tabsFrosted = isFrostSelected && onTabs
                        val tabsActiveFg = if (tabsFrosted) Color.White else MaterialTheme.colorScheme.onSurface
                        val tabsInactiveFg = if (tabsFrosted) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = tabsActiveFg.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Home, null, tint = tabsActiveFg, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Home", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = tabsActiveFg)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Search, null, tint = tabsInactiveFg, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Search", fontSize = 11.sp, color = tabsInactiveFg)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LibraryMusic, null, tint = tabsInactiveFg, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Library", fontSize = 11.sp, color = tabsInactiveFg)
                            }
                        }
                    }
                }
            }

            // Video Scene Conflict Guard Banner
            if (isFrostSelected && hasConflictingVideoScene && playerViewModel != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0EA5E9).copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Video Scene \"$currentPremiumTheme\" active",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Switch to Solid Default so MiniPlayer & Tabs don't overlap.",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Button(
                            onClick = {
                                playerViewModel.setPlayerTheme("Solid Default")
                                Toast.makeText(context, "Switched Scene to Solid Default", Toast.LENGTH_SHORT).show()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SurfaceFrostBlue,
                                contentColor = Color(0xFF061624),
                            ),
                        ) {
                            Text("Use Solid", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ─────────────────────────────────────────────
            // 2. APPLY EFFECT ON (3 Active Surfaces, Borderless M3)
            // ─────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Apply Effect On",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SurfaceTargetChip(
                                label = "Search Bar",
                                selected = onSearch,
                                onClick = { scope.launch { dataStore.setSurfaceEffectOnSearch(!onSearch) } },
                                modifier = Modifier.weight(1f),
                            )
                            SurfaceTargetChip(
                                label = "MiniPlayer",
                                selected = onMiniPlayer,
                                onClick = { scope.launch { dataStore.setSurfaceEffectOnMiniPlayer(!onMiniPlayer) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        SurfaceTargetChip(
                            label = "Tabs & Nav Bar",
                            selected = onTabs,
                            onClick = { scope.launch { dataStore.setSurfaceEffectOnTabs(!onTabs) } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // ─────────────────────────────────────────────
            // 3. ALL SEASONAL & EVENT THEMES (2-Col Scalable Grid)
            // ─────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "All Seasonal & Event Themes",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )

                // Row 1: Standard Clean + Frosted Ice Bundle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Standard Clean Card (Borderless M3E)
                    val isStandardSelected = !isFrostSelected
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isStandardSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { scope.launch { dataStore.setSeasonalTheme(DataStoreManager.SEASONAL_THEME_NONE) } },
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF141820))
                                    .padding(10.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(18.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF232936)),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF232936)),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.50f)
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF232936)),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Standard Clean",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Default UI",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Frosted Ice Bundle Card (Borderless M3E)
                    val frostBadgeText = when (frostAccess) {
                        is WinterFrostEventRules.ItemAccess.Owned -> "EVENT • OWNED"
                        is WinterFrostEventRules.ItemAccess.Rented ->
                            "24H • ${WinterFrostEventRules.formatRemainingDuration(frostAccess.remainingMs)}"
                        is WinterFrostEventRules.ItemAccess.Locked -> "EVENT"
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isFrostSelected) SurfaceIceAccent.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                if (!isFrostUsable) {
                                    showFrostUnlockDialog = true
                                } else {
                                    scope.launch {
                                        dataStore.setSeasonalTheme(DataStoreManager.SEASONAL_THEME_WINTER_FROST)
                                    }
                                }
                            },
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0A141E)),
                            ) {
                                FrostedIceSkatersOverlay(
                                    cornerRadius = 12.dp,
                                    isLightSurface = false,
                                    compact = true,
                                    skaterCount = 2,
                                    enabled = true,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.56f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (!isFrostUsable) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = Color(0xFFFBBF24),
                                                modifier = Modifier
                                                    .padding(end = 3.dp)
                                                    .size(10.dp),
                                            )
                                        }
                                        Text(
                                            text = frostBadgeText,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                            Column {
                                Text(
                                    text = "Frosted Ice Bundle",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFrostSelected) SurfaceFrostBlue else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (!isFrostUsable) "Event Exclusive • Watch Ad 24h" else "AI Skaters • 3 Surfaces",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // ─────────────────────────────────────────────
            // 4. INTERACTIVE SNOWFALL (Mornye Physics — Event Item)
            // ─────────────────────────────────────────────
            val snowBadgeText = when (snowAccess) {
                is WinterFrostEventRules.ItemAccess.Owned -> "EVENT • OWNED"
                is WinterFrostEventRules.ItemAccess.Rented ->
                    "24H • ${WinterFrostEventRules.formatRemainingDuration(snowAccess.remainingMs)}"
                is WinterFrostEventRules.ItemAccess.Locked -> "EVENT"
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Interactive Snowfall",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isSnowActive) SurfaceIceAccent.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        com.musicplayer.lytrix.ui.component.InteractiveSnowfallPreviewBox(
                            compact = false,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (!isSnowUsable) {
                                        showSnowUnlockDialog = true
                                    } else {
                                        scope.launch {
                                            dataStore.setInteractiveSnowfallEnabled(!interactiveSnowEnabled)
                                        }
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Interactive Snowfall",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSnowActive) SurfaceFrostBlue else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(SurfaceIceAccent.copy(alpha = 0.20f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = snowBadgeText,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SurfaceFrostBlue,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (!isSnowUsable) {
                                        "Unlock in Winter Frost Event or preview 24h via Ad"
                                    } else {
                                        "Falling snow + brushable snowbanks • Can combine with Frosted Ice"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            if (!isSnowUsable) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                androidx.compose.material3.Switch(
                                    checked = interactiveSnowEnabled,
                                    onCheckedChange = { enabled ->
                                        scope.launch { dataStore.setInteractiveSnowfallEnabled(enabled) }
                                    },
                                )
                            }
                        }

                        if (isSnowActive) {
                            SurfaceTargetChip(
                                label = "Snowbanks on MiniPlayer, Nav Bar, Tab & Search",
                                selected = interactiveSnowOnLedges,
                                onClick = {
                                    scope.launch {
                                        dataStore.setInteractiveSnowfallOnLedges(!interactiveSnowOnLedges)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showSnowUnlockDialog) {
        val eventEnded = eventState.isEnded()
        val snowItem = WinterFrostEventRules.catalog.firstOrNull {
            it.id == WinterFrostEventRules.ITEM_INTERACTIVE_SNOWFALL
        }
        val snowCost = snowItem?.let { eventState.costFor(it) } ?: 750
        AlertDialog(
            onDismissRequest = { showSnowUnlockDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AcUnit,
                    contentDescription = null,
                    tint = SurfaceFrostBlue,
                )
            },
            title = {
                Text(
                    text = "Event Exclusive — Interactive Snowfall",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = if (!eventEnded) {
                        "Unlock permanently in the ${eventState.eventTitle} ($snowCost Snowflakes), or watch a short ad to preview Interactive Snowfall for 24 hours."
                    } else {
                        "The ${eventState.eventTitle} has ended. Watch a short ad to preview Interactive Snowfall for 24 hours."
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
                            val act = context.findActivityForAd()
                            if (act != null) {
                                showSnowUnlockDialog = false
                                AdManager.showAdNow(act) {
                                    SeasonalEventManager.grant24hAdRental(
                                        context,
                                        WinterFrostEventRules.ITEM_INTERACTIVE_SNOWFALL,
                                    )
                                    scope.launch {
                                        dataStore.setInteractiveSnowfallEnabled(true)
                                        dataStore.setInteractiveSnowfallOnLedges(true)
                                    }
                                    Toast.makeText(
                                        context,
                                        "Interactive Snowfall unlocked for 24 hours!",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceIceAccent,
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
                                showSnowUnlockDialog = false
                                onNavigateToWinterEvent()
                            },
                        ) {
                            Text("Open Event")
                        }
                    }
                    TextButton(onClick = { showSnowUnlockDialog = false }) {
                        Text("Cancel")
                    }
                }
            },
        )
    }

    if (showFrostUnlockDialog) {
        val eventEnded = eventState.isEnded()
        val frostItem = WinterFrostEventRules.catalog.firstOrNull { it.id == WinterFrostEventRules.ITEM_FROSTED_ICE_PILL }
        val frostCost = frostItem?.let { eventState.costFor(it) } ?: 800
        AlertDialog(
            onDismissRequest = { showFrostUnlockDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AcUnit,
                    contentDescription = null,
                    tint = SurfaceFrostBlue,
                )
            },
            title = {
                Text(
                    text = "Event Exclusive — Frosted Ice",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = if (!eventEnded) {
                        "Unlock permanently in the ${eventState.eventTitle} ($frostCost Snowflakes), or watch a short ad to preview Frosted Ice Bundle for 24 hours."
                    } else {
                        "The ${eventState.eventTitle} has ended. Watch a short ad to preview Frosted Ice Bundle across your selected surfaces for 24 hours."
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
                            val act = context.findActivityForAd()
                            if (act != null) {
                                showFrostUnlockDialog = false
                                AdManager.showAdNow(act) {
                                    SeasonalEventManager.grant24hAdRental(
                                        context,
                                        WinterFrostEventRules.ITEM_FROSTED_ICE_PILL,
                                    )
                                    scope.launch {
                                        dataStore.setSeasonalTheme(DataStoreManager.SEASONAL_THEME_WINTER_FROST)
                                    }
                                    Toast.makeText(
                                        context,
                                        "Frosted Ice Bundle unlocked for 24 hours!",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceIceAccent,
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
                                showFrostUnlockDialog = false
                                onNavigateToWinterEvent()
                            },
                        ) {
                            Text("Open Event")
                        }
                    }
                    TextButton(onClick = { showFrostUnlockDialog = false }) {
                        Text("Cancel")
                    }
                }
            },
        )
    }
}

@Composable
private fun SurfaceTargetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SurfaceFrostBlue else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF061624),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color(0xFF061624) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UpcomingEventThemeCard(
    title: String,
    badge: String,
    gradient: Brush,
    isCyberGrid: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(gradient),
            ) {
                if (isCyberGrid) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stepX = size.width / 6f
                        val stepY = size.height / 4f
                        for (i in 1..5) {
                            drawLine(
                                color = Color(0xFF22D3EE).copy(alpha = 0.35f),
                                start = Offset(i * stepX, 0f),
                                end = Offset(i * stepX, size.height),
                                strokeWidth = 1f,
                            )
                        }
                        for (j in 1..3) {
                            drawLine(
                                color = Color(0xFFE879F9).copy(alpha = 0.35f),
                                start = Offset(0f, j * stepY),
                                end = Offset(size.width, j * stepY),
                                strokeWidth = 1f,
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                ) {
                    Text(
                        text = badge,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
