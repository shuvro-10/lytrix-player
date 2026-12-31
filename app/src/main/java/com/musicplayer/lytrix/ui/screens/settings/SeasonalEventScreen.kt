@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.musicplayer.lytrix.ui.AdManager
import com.musicplayer.lytrix.data.preferences.DataStoreManager
import com.musicplayer.lytrix.ui.player.LytrixSeekBarLivePreview
import com.musicplayer.lytrix.ui.component.FrostedIceSkatersOverlay
import com.musicplayer.lytrix.ui.theme.SeasonalEventManager
import com.musicplayer.lytrix.ui.theme.WinterFrostEventRules
import compose.icons.TablerIcons
import compose.icons.tablericons.ArrowLeft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private tailrec fun Context.findComponentActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

private val IceBlue = Color(0xFF38BDF8)
private val FrostCyan = Color(0xFF7DD3FC)
private val SkyPill = Color(0xFF8CD3FF)
private val SkyPillInk = Color(0xFF041A2C)
private val EventDarkBg = Color(0xFF06090F)
private val EventDarkCard = Color(0xFF0F1726)
private val EventDarkCardElevated = Color(0xFF172235)
private val EventLightBg = Color(0xFFF1F6FD)
private val EventLightCard = Color(0xFFFFFFFF)
private val EventLightCardElevated = Color(0xFFE3EEF9)

/**
 * Shared animated Seasonal Event action button for Home & Discover top app bars.
 */
@Composable
fun AnimatedSeasonalEventButton(
    isActive: Boolean,
    inactiveTint: Color,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "seasonalEventIcon")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eventPulse",
    )
    val sway by transition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eventSway",
    )
    val glowAlpha by transition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eventGlow",
    )

    IconButton(
        onClick = onClick,
        modifier = modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .scale(pulse)
                        .clip(CircleShape)
                        .background(IceBlue.copy(alpha = glowAlpha)),
                )
            }
            Icon(
                imageVector = Icons.Rounded.AcUnit,
                contentDescription = contentDescription,
                tint = if (isActive) FrostCyan else inactiveTint,
                modifier = Modifier
                    .size(21.dp)
                    .then(
                        if (isActive) Modifier.scale(pulse).rotate(sway) else Modifier
                    ),
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(IceBlue),
                )
            }
        }
    }
}

/**
 * Dedicated Winter Frost Event Hub:
 * - Tab 1: Daily Missions (Check-in, Watch Rewarded Ad, Lucky Ad Spin, Listen 3m/15m)
 * - Tab 2: Exchange Shop (Permanent Unlocks + Post-Event 24h Ad Rental Vault)
 */
@Composable
fun SeasonalEventScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findComponentActivity() }
    val scope = rememberCoroutineScope()
    val dataStore = remember(context) { DataStoreManager(context) }

    val eventState by SeasonalEventManager.state.collectAsState()
    val dailyAudioMinutes by dataStore.dailyAudioMinutesFlow.collectAsState(initial = 0)
    val activeSeasonalTheme by dataStore.seasonalThemeFlow.collectAsState(initial = DataStoreManager.SEASONAL_THEME_NONE)
    val activeSeekbarStyle by dataStore.seekbarStyleFlow.collectAsState(initial = DataStoreManager.SEEKBAR_STYLE_DEFAULT)
    val activeInteractiveSnowfall by dataStore.interactiveSnowfallEnabledFlow.collectAsState(initial = false)

    LaunchedEffect(Unit) {
        SeasonalEventManager.ensureLoaded(context)
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = Missions, 1 = Exchange Shop
    var secretTapCount by remember { mutableIntStateOf(0) }
    var spinDialogPrize by remember { mutableIntStateOf(0) }
    var spinDialogMultiplier by remember { mutableIntStateOf(1) }
    var showSpinWheelDialog by remember { mutableStateOf(false) }
    var mysteryBoxDay by remember { mutableIntStateOf(0) }
    var mysteryBoxBonus by remember { mutableIntStateOf(0) }
    var showMysteryBoxDialog by remember { mutableStateOf(false) }

    val isEventEnded = eventState.isEnded()
    val daysLeft = eventState.daysLeft()
    val ownedCount = WinterFrostEventRules.catalog.count { it.id in eventState.ownedItems }
    val totalCount = WinterFrostEventRules.catalog.size

    fun launchRewardedAdAction(onRewardEarned: () -> Unit) {
        if (!AdManager.isNetworkAvailable(context)) {
            Toast.makeText(context, "Internet connection required for ad rewards", Toast.LENGTH_SHORT).show()
            return
        }
        val hostActivity = activity
        if (hostActivity != null) {
            AdManager.showAdNow(hostActivity) {
                onRewardEarned()
            }
        } else {
            onRewardEarned()
        }
    }

    val isDark = com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme.current
    val pageBg = if (isDark) EventDarkBg else EventLightBg
    val cardBg = if (isDark) EventDarkCard else EventLightCard
    val cardElevatedBg = if (isDark) EventDarkCardElevated else EventLightCardElevated

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg),
    ) {
        // Full-bleed starry Aurora Borealis sky at the top (matching Concept 2 palette)
        WinterAuroraBackdrop(
            isDark = isDark,
            pageBg = pageBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.TopCenter),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Transparent floating top bar over aurora sky
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = TablerIcons.ArrowLeft,
                        contentDescription = "Back",
                        tint = if (isDark) Color.White else Color(0xFF0A1D33),
                    )
                }

                // Translucent Frosted Snowflake Pill
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color.White.copy(alpha = 0.14f) else SkyPill.copy(alpha = 0.42f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AcUnit,
                            contentDescription = "Snowflakes",
                            tint = if (isDark) FrostCyan else Color(0xFF074672),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${eventState.tokens}",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) Color.White else Color(0xFF072B47),
                        )
                    }
                }
            }

            // Open Editorial Hero Typography directly on Aurora Sky (no boxed container!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        secretTapCount += 1
                        if (secretTapCount >= 5) {
                            secretTapCount = 0
                            val nextEnded = !eventState.simulateEventEnded
                            SeasonalEventManager.setSimulateEventEnded(context, nextEnded)
                            Toast.makeText(
                                context,
                                if (nextEnded) "Ended Event Preview On" else "Live Event Mode",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = eventState.eventTitle,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    color = if (isDark) Color.White else Color(0xFF091B30),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isEventEnded) {
                        "Event ended • Keep Forever ($ownedCount/$totalCount)"
                    } else {
                        "$daysLeft days left • Keep Forever ($ownedCount/$totalCount)"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDark) Color(0xFFB3D9F7) else Color(0xFF28557A),
                )
            }

            // Interactive 4-Reward Milestone Track (Concept 3 visual progress rail, tappable -> Shop!)
            KeepForeverMilestoneTrack(
                eventState = eventState,
                isDark = isDark,
                cardBg = cardBg,
                cardElevatedBg = cardElevatedBg,
                onOpenShop = { selectedTabIndex = 1 },
            )

            // 2. Borderless Compact Segmented Tab Switcher (Missions | Exchange Shop)
            Surface(
                shape = CircleShape,
                color = cardBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("Missions", "Exchange Shop").forEachIndexed { idx, label ->
                        val active = selectedTabIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) SkyPill else Color.Transparent)
                                .clickable { selectedTabIndex = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) SkyPillInk else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 3. Tab Body
            if (selectedTabIndex == 0) {
                if (isEventEnded) {
                    EventEndedNoticeCard()
                } else {
                    MissionsTabContent(
                        eventState = eventState,
                        dailyAudioMinutes = dailyAudioMinutes,
                        onDailyCheckIn = {
                            val res = SeasonalEventManager.claimDailyCheckInWithStreak(context)
                            if (res.totalEarned > 0) {
                                if (res.mysteryBonus > 0) {
                                    mysteryBoxDay = res.streakDay
                                    mysteryBoxBonus = res.mysteryBonus
                                    showMysteryBoxDialog = true
                                } else {
                                    Toast.makeText(
                                        context,
                                        "+${res.totalEarned} Snowflakes! (Streak Day ${res.streakDay}/7)",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                        onRecoverStreak = {
                            launchRewardedAdAction {
                                val res = SeasonalEventManager.recoverMissedStreakWithAd(context)
                                if (res.totalEarned > 0) {
                                    if (res.mysteryBonus > 0) {
                                        mysteryBoxDay = res.streakDay
                                        mysteryBoxBonus = res.mysteryBonus
                                        showMysteryBoxDialog = true
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Streak saved! Day ${res.streakDay}/7 (+${res.totalEarned} ❄️)",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            }
                        },
                        onOpenGrandBox = {
                            launchRewardedAdAction {
                                val bonus = SeasonalEventManager.claimDay7GrandMysteryBoxWithAd(context)
                                if (bonus > 0) {
                                    mysteryBoxDay = WinterFrostEventRules.STREAK_CYCLE_DAYS
                                    mysteryBoxBonus = bonus
                                    showMysteryBoxDialog = true
                                }
                            }
                        },
                        onActivate2xBoost = {
                            launchRewardedAdAction {
                                val boostedId = SeasonalEventManager.activateDailyRandom2xBoostWithAd(context)
                                if (boostedId != null) {
                                    val name = WinterFrostEventRules.missionDisplayName(boostedId)
                                    Toast.makeText(context, "2X Booster active on $name!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "No unclaimed missions left today", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onWatchAd = {
                            launchRewardedAdAction {
                                val earned = SeasonalEventManager.recordRewardedAdWatch(context)
                                if (earned > 0) {
                                    Toast.makeText(context, "Earned +$earned Snowflakes!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onSpinAd = {
                            launchRewardedAdAction {
                                val liveSpinMult = SeasonalEventManager.state.value
                                    .multiplierFor(WinterFrostEventRules.MISSION_LUCKY_SPIN)
                                val prize = SeasonalEventManager.recordLuckyAdSpin(context)
                                if (prize > 0) {
                                    spinDialogPrize = prize
                                    spinDialogMultiplier = liveSpinMult
                                    showSpinWheelDialog = true
                                }
                            }
                        },
                        onClaim3m = {
                            val earned = SeasonalEventManager.claimListen3m(context, dailyAudioMinutes)
                            if (earned > 0) {
                                Toast.makeText(context, "+$earned Snowflakes earned!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onClaim15m = {
                            val earned = SeasonalEventManager.claimListen15m(context, dailyAudioMinutes)
                            if (earned > 0) {
                                Toast.makeText(context, "+$earned Snowflakes earned!", Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                }
            } else {
                ExchangeShopTabContent(
                    eventState = eventState,
                    activeSeasonalTheme = activeSeasonalTheme,
                    activeSeekbarStyle = activeSeekbarStyle,
                    activeInteractiveSnowfall = activeInteractiveSnowfall,
                    onUnlockPermanent = { item ->
                        if (SeasonalEventManager.unlockItemPermanently(context, item.id)) {
                            Toast.makeText(context, "${item.title} unlocked forever!", Toast.LENGTH_SHORT).show()
                        } else {
                            val needed = (eventState.costFor(item) - eventState.tokens).coerceAtLeast(1)
                            Toast.makeText(context, "Need $needed more Snowflakes — complete Missions!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onAdUnlockPermanent = { item ->
                        launchRewardedAdAction {
                            if (SeasonalEventManager.unlockItemWithSingleAd(context, item.id)) {
                                Toast.makeText(context, "${item.title} unlocked forever!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onEquipItem = { item ->
                        scope.launch {
                            when (item.id) {
                                WinterFrostEventRules.ITEM_FROSTED_ICE_PILL -> {
                                    dataStore.setSeasonalTheme(DataStoreManager.SEASONAL_THEME_WINTER_FROST)
                                    dataStore.setSurfaceEffectOnSearch(true)
                                    dataStore.setSurfaceEffectOnMiniPlayer(true)
                                    dataStore.setSurfaceEffectOnTabs(true)
                                }
                                WinterFrostEventRules.ITEM_INTERACTIVE_SNOWFALL -> {
                                    dataStore.setInteractiveSnowfallEnabled(true)
                                    dataStore.setInteractiveSnowfallOnLedges(true)
                                }
                                WinterFrostEventRules.ITEM_SNOW_EXPRESS_SEEKBAR -> {
                                    dataStore.setSeekbarStyle(DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS)
                                }
                                WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR -> {
                                    dataStore.setSeekbarStyle(DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN)
                                }
                            }
                        }
                        Toast.makeText(context, "Equipped ${item.title}", Toast.LENGTH_SHORT).show()
                    },
                )
            }

            Spacer(Modifier.height(48.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }

    if (showSpinWheelDialog) {
        LuckyFrostSpinDialog(
            prize = spinDialogPrize,
            multiplier = spinDialogMultiplier,
            remotePrizes = eventState.remoteSpinPrizes,
            onDismiss = { showSpinWheelDialog = false },
        )
    }

    if (showMysteryBoxDialog) {
        MysteryBoxDialog(
            day = mysteryBoxDay,
            bonus = mysteryBoxBonus,
            onDismiss = { showMysteryBoxDialog = false },
        )
    }
}

@Composable
private fun WinterAuroraBackdrop(
    isDark: Boolean,
    pageBg: Color,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "winter_aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aurora_drift",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Deep glacial top sky fading smoothly into pageBg
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to if (isDark) Color(0xFF0A1C33) else Color(0xFFCDE5FA),
                0.55f to if (isDark) Color(0xFF091525) else Color(0xFFE3F0FC),
                1.0f to pageBg,
            ),
        )

        val waveOffset = sin(drift * 2f * PI.toFloat()) * w * 0.08f
        // Aurora ribbon 1 — emerald-teal glacial shimmer
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDark) Color(0xFF14B8A6) else Color(0xFF38BDF8)).copy(alpha = if (isDark) 0.24f else 0.18f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.68f + waveOffset, h * 0.22f),
                radius = w * 0.68f,
            ),
        )
        // Aurora ribbon 2 — icy cyan-indigo northern glow
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isDark) Color(0xFF38BDF8) else Color(0xFF60A5FA)).copy(alpha = if (isDark) 0.22f else 0.16f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.24f - waveOffset * 0.7f, h * 0.16f),
                radius = w * 0.58f,
            ),
        )

        // Soft drifting snowy stars in upper aurora sky
        val starColor = if (isDark) Color.White else Color(0xFF1D6FA5)
        for (i in 0 until 26) {
            val seedX = ((i * 73 + 19) % 100) / 100f
            val seedY = ((i * 41 + 7) % 100) / 100f
            val x = ((seedX + sin((drift + seedY) * 2f * PI.toFloat()) * 0.025f) * w).coerceIn(0f, w)
            val y = (((seedY + drift * (0.25f + (i % 3) * 0.12f)) % 1f) * h * 0.85f)
            val fadeBottom = (1f - (y / (h * 0.85f))).coerceIn(0f, 1f)
            val r = (1.1f + (i % 3) * 0.75f).dp.toPx()
            drawCircle(
                color = starColor.copy(alpha = (0.18f + (i % 4) * 0.10f) * fadeBottom),
                radius = r,
                center = Offset(x, y),
            )
        }
    }
}

@Composable
private fun KeepForeverMilestoneTrack(
    eventState: com.musicplayer.lytrix.ui.theme.WinterFrostEventState,
    isDark: Boolean,
    cardBg: Color,
    cardElevatedBg: Color,
    onOpenShop: () -> Unit,
) {
    val items = WinterFrostEventRules.catalog
    val unlockedCount = items.count { it.id in eventState.ownedItems }
    val progressFrac = (unlockedCount.toFloat() / items.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenShop() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Keep Forever Rewards",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Open Shop →",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) SkyPill else Color(0xFF0369A1),
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                // Background rail connecting the 4 milestone nodes through their vertical center
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 20.dp)
                        .fillMaxWidth(0.76f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(cardElevatedBg),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    items.forEach { item ->
                        val owned = item.id in eventState.ownedItems
                        val icon = when (item.id) {
                            WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR -> Icons.Rounded.Train
                            WinterFrostEventRules.ITEM_FROSTED_ICE_PILL -> Icons.Rounded.AutoAwesome
                            WinterFrostEventRules.ITEM_INTERACTIVE_SNOWFALL -> Icons.Rounded.AcUnit
                            else -> Icons.Rounded.WbTwilight
                        }
                        val shortLabel = when (item.id) {
                            WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR -> "Metro"
                            WinterFrostEventRules.ITEM_FROSTED_ICE_PILL -> "Frost Ice"
                            WinterFrostEventRules.ITEM_INTERACTIVE_SNOWFALL -> "Snowfall"
                            else -> "Express"
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (owned) SkyPill.copy(alpha = if (isDark) 0.24f else 0.35f)
                                            else cardElevatedBg
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = shortLabel,
                                        tint = if (owned) {
                                            if (isDark) SkyPill else Color(0xFF0369A1)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                if (owned) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF22C55E)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Owned",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = shortLabel,
                                fontSize = 11.sp,
                                fontWeight = if (owned) FontWeight.Bold else FontWeight.Medium,
                                color = if (owned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progressFrac },
                color = SkyPill,
                trackColor = cardElevatedBg,
                drawStopIndicator = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun EventEndedNoticeCard() {
    val isDark = com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) EventDarkCard else EventLightCard,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AcUnit,
                contentDescription = null,
                tint = Color(0xFFFBBF24),
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = "Winter Frost Event Ended",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "This 30-day seasonal event is now closed and the next event is coming soon. Unowned items can still be previewed for 24 hours with an Ad inside Settings → Theme.",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun MissionsTabContent(
    eventState: com.musicplayer.lytrix.ui.theme.WinterFrostEventState,
    dailyAudioMinutes: Int,
    onDailyCheckIn: () -> Unit,
    onRecoverStreak: () -> Unit,
    onOpenGrandBox: () -> Unit,
    onActivate2xBoost: () -> Unit,
    onWatchAd: () -> Unit,
    onSpinAd: () -> Unit,
    onClaim3m: () -> Unit,
    onClaim15m: () -> Unit,
) {
    val checkInMult = eventState.multiplierFor(WinterFrostEventRules.MISSION_CHECKIN)
    val adMult = eventState.multiplierFor(WinterFrostEventRules.MISSION_WATCH_AD)
    val spinMult = eventState.multiplierFor(WinterFrostEventRules.MISSION_LUCKY_SPIN)
    val listen5mMult = eventState.multiplierFor(WinterFrostEventRules.MISSION_LISTEN_5M)
    val listen20mMult = eventState.multiplierFor(WinterFrostEventRules.MISSION_LISTEN_20M)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. 2-Column Bento Quick Actions (2X Booster + Lucky Ad Spin — zero truncation!)
        BentoQuickActionsRow(
            eventState = eventState,
            spinMult = spinMult,
            onActivate2xBoost = onActivate2xBoost,
            onSpinAd = onSpinAd,
        )

        // 2. Daily Check-in + 7-Day Streak Card (borderless M3E)
        StreakCheckInCard(
            eventState = eventState,
            multiplier = checkInMult,
            onDailyCheckIn = onDailyCheckIn,
            onRecoverStreak = onRecoverStreak,
            onOpenGrandBox = onOpenGrandBox,
        )

        // 3. Grouped M3E Mission List (22dp outer / 4dp inner / 2.5dp gap, inline rewards -> zero truncation!)
        Text(
            text = "Daily Missions",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp),
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
            // Watch Rewarded Ad
            val adsDone = eventState.dailyAdsWatched >= eventState.remoteAdMax
            EventMissionCard(
                icon = Icons.Rounded.PlayCircleOutline,
                title = "Watch Rewarded Ad",
                subtitle = "${eventState.dailyAdsWatched}/${eventState.remoteAdMax} today",
                rewardText = "+${eventState.remoteAdReward * adMult}",
                multiplierBadge = if (adMult > 1) "${adMult}X" else null,
                actionLabel = if (adsDone) "Maxed" else "Watch",
                actionEnabled = !adsDone,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                onAction = onWatchAd,
            )

            // Warm-up Listen (5 min)
            val progress5m = (dailyAudioMinutes.toFloat() / 5f).coerceIn(0f, 1f)
            val ready5m = dailyAudioMinutes >= 5 && !eventState.dailyListen3mClaimed
            EventMissionCard(
                icon = Icons.Rounded.MusicNote,
                title = "Warm-up Listen (5 min)",
                subtitle = if (eventState.dailyListen3mClaimed) "Completed" else "${dailyAudioMinutes.coerceAtMost(5)}/5 min played",
                rewardText = "+${eventState.remoteListen5mReward * listen5mMult}",
                multiplierBadge = if (listen5mMult > 1) "${listen5mMult}X" else null,
                progress = progress5m,
                actionLabel = when {
                    eventState.dailyListen3mClaimed -> "Claimed"
                    ready5m -> "Claim"
                    else -> "Listening"
                },
                actionEnabled = ready5m,
                shape = RoundedCornerShape(4.dp),
                onAction = onClaim3m,
            )

            // Listen 20 Minutes
            val progress20m = (dailyAudioMinutes.toFloat() / 20f).coerceIn(0f, 1f)
            val ready20m = dailyAudioMinutes >= 20 && !eventState.dailyListen15mClaimed
            EventMissionCard(
                icon = Icons.Rounded.Schedule,
                title = "Listen 20 Minutes",
                subtitle = if (eventState.dailyListen15mClaimed) "Completed" else "${dailyAudioMinutes.coerceAtMost(20)}/20 min played",
                rewardText = "+${eventState.remoteListen20mReward * listen20mMult}",
                multiplierBadge = if (listen20mMult > 1) "${listen20mMult}X" else null,
                progress = progress20m,
                actionLabel = when {
                    eventState.dailyListen15mClaimed -> "Claimed"
                    ready20m -> "Claim"
                    else -> "Listening"
                },
                actionEnabled = ready20m,
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
                onAction = onClaim15m,
            )
        }
    }
}

@Composable
private fun BentoQuickActionsRow(
    eventState: com.musicplayer.lytrix.ui.theme.WinterFrostEventState,
    spinMult: Int,
    onActivate2xBoost: () -> Unit,
    onSpinAd: () -> Unit,
) {
    val isDark = com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme.current
    val boostActive = eventState.dailyAdBoostUsed && eventState.boostedMissionId != null
    val canActivateBoost = !eventState.dailyAdBoostUsed && eventState.hasUnclaimedMissionForBoost()
    val boostColor = Color(0xFFFBBF24)
    val boostCardBg = if (isDark) {
        if (boostActive) Color(0xFF281F0B) else Color(0xFF1B150A)
    } else {
        Color(0xFFFFF6DF)
    }
    val spinCardBg = if (isDark) Color(0xFF0E1B2D) else Color(0xFFE7F3FE)

    val minSpin = (eventState.remoteSpinPrizes.minOrNull() ?: 10) * spinMult
    val maxSpin = (eventState.remoteSpinPrizes.maxOrNull() ?: 35) * spinMult
    val spinsLeft = (WinterFrostEventRules.DAILY_SPIN_MAX - eventState.dailySpinsUsed).coerceAtLeast(0)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Left Bento Card — Daily 2X Booster
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = boostCardBg,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(boostColor.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = boostColor,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Text(
                        text = "2X Booster",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
                Text(
                    text = when {
                        boostActive -> "${WinterFrostEventRules.missionDisplayName(eventState.boostedMissionId)} • 2X"
                        canActivateBoost -> "Double 1 mission today"
                        else -> "All done today"
                    },
                    fontSize = 11.5.sp,
                    color = if (boostActive) boostColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (canActivateBoost) {
                    Button(
                        onClick = onActivate2xBoost,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = boostColor,
                            contentColor = Color(0xFF1F1600),
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                    ) {
                        Text(
                            text = "Boost (1 Ad)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = if (boostActive) boostColor.copy(alpha = 0.22f) else if (isDark) EventDarkCardElevated else EventLightCardElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (boostActive) "2X Active" else "Done",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (boostActive) boostColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Right Bento Card — Lucky Ad Spin
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = spinCardBg,
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(IceBlue.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Casino,
                            contentDescription = null,
                            tint = FrostCyan,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Text(
                        text = "Lucky Spin",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (spinMult > 1) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = boostColor.copy(alpha = 0.22f),
                            modifier = Modifier.padding(end = 5.dp),
                        ) {
                            Text(
                                text = "${spinMult}X",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = boostColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = "Win $minSpin–$maxSpin",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) FrostCyan else Color(0xFF0369A1),
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = if (isDark) FrostCyan else Color(0xFF0369A1),
                        modifier = Modifier
                            .padding(start = 3.dp)
                            .size(12.dp),
                    )
                }
                if (spinsLeft > 0) {
                    Button(
                        onClick = onSpinAd,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SkyPill,
                            contentColor = SkyPillInk,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                    ) {
                        Text(
                            text = "Spin (1 Ad)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) EventDarkCardElevated else EventLightCardElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Used Up",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakCheckInCard(
    eventState: com.musicplayer.lytrix.ui.theme.WinterFrostEventState,
    multiplier: Int,
    onDailyCheckIn: () -> Unit,
    onRecoverStreak: () -> Unit,
    onOpenGrandBox: () -> Unit,
) {
    val isDark = com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme.current
    val goldColor = Color(0xFFFBBF24)
    val nextTargetDay = when {
        eventState.dailyCheckInClaimed -> eventState.streakDays
        eventState.streakDays >= WinterFrostEventRules.STREAK_CYCLE_DAYS -> 1
        else -> eventState.streakDays + 1
    }
    val canOpenGrandBox = eventState.streakDays == WinterFrostEventRules.STREAK_CYCLE_DAYS &&
        eventState.dailyCheckInClaimed && !eventState.grandBoxClaimedToday

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isDark) EventDarkCard else EventLightCard,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(IceBlue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = FrostCyan,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Daily Check-in",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.width(6.dp))
                        if (multiplier > 1) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = goldColor.copy(alpha = 0.22f),
                                modifier = Modifier.padding(end = 4.dp),
                            ) {
                                Text(
                                    text = "${multiplier}X",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = goldColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(
                            text = "+${eventState.remoteCheckInReward * multiplier}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostCyan,
                        )
                        Icon(
                            imageVector = Icons.Rounded.AcUnit,
                            contentDescription = null,
                            tint = FrostCyan,
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .size(12.dp),
                        )
                    }
                    Text(
                        text = when {
                            eventState.canRecoverStreak -> "Missed yesterday! Save Day ${eventState.streakDays}"
                            eventState.dailyCheckInClaimed -> "Day ${eventState.streakDays}/7 completed"
                            eventState.streakDays > 0 -> "Day $nextTargetDay/7 • Gifts on D3, D5, D7"
                            else -> "7-day streak • Gifts on D3, D5, D7"
                        },
                        fontSize = 11.5.sp,
                        color = if (eventState.canRecoverStreak) goldColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(10.dp))
                if (!eventState.dailyCheckInClaimed) {
                    Button(
                        onClick = onDailyCheckIn,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SkyPill,
                            contentColor = SkyPillInk,
                        ),
                        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp),
                    ) {
                        Text(
                            text = if (eventState.canRecoverStreak) "Claim D1" else "Claim",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) EventDarkCardElevated else EventLightCardElevated,
                    ) {
                        Text(
                            text = "Claimed",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            if (eventState.canRecoverStreak) {
                Button(
                    onClick = onRecoverStreak,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldColor,
                        contentColor = Color(0xFF1F1600),
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Save Day ${eventState.streakDays} Streak & Claim (1 Ad)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Borderless 7-day Streak Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (day in 1..WinterFrostEventRules.STREAK_CYCLE_DAYS) {
                    val isDone = day <= eventState.streakDays
                    val isNextToday = !eventState.dailyCheckInClaimed && day == nextTargetDay
                    val isMysteryMilestone = day == 3 || day == 5 || day == 7
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isNextToday -> SkyPill
                            isDone -> SkyPill.copy(alpha = 0.22f)
                            isMysteryMilestone -> goldColor.copy(alpha = 0.14f)
                            else -> if (isDark) EventDarkCardElevated else EventLightCardElevated
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (isMysteryMilestone) "🎁$day" else "D$day",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isNextToday -> SkyPillInk
                                    isDone -> if (isDark) SkyPill else Color(0xFF0369A1)
                                    isMysteryMilestone -> goldColor
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }

            if (canOpenGrandBox) {
                Button(
                    onClick = onOpenGrandBox,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldColor,
                        contentColor = Color(0xFF1F1600),
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Open Day 7 Grand Mystery Box (1 Ad) • 80–150 ❄️",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun EventMissionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    rewardText: String,
    actionLabel: String,
    actionEnabled: Boolean,
    multiplierBadge: String? = null,
    progress: Float? = null,
    shape: RoundedCornerShape = RoundedCornerShape(18.dp),
    onAction: () -> Unit,
) {
    val isDark = com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme.current
    val goldColor = Color(0xFFFBBF24)
    Surface(
        shape = shape,
        color = if (isDark) EventDarkCard else EventLightCard,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(IceBlue.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FrostCyan,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$subtitle • ",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (multiplierBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = goldColor.copy(alpha = 0.22f),
                            modifier = Modifier.padding(end = 4.dp),
                        ) {
                            Text(
                                text = multiplierBadge,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = goldColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = rewardText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = FrostCyan,
                    )
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = FrostCyan,
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(12.dp),
                    )
                }
                if (progress != null) {
                    Spacer(Modifier.height(7.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = IceBlue,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        drawStopIndicator = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            if (actionEnabled) {
                Button(
                    onClick = onAction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyPill,
                        contentColor = SkyPillInk,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) EventDarkCardElevated else EventLightCardElevated,
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExchangeShopTabContent(
    eventState: com.musicplayer.lytrix.ui.theme.WinterFrostEventState,
    activeSeasonalTheme: String,
    activeSeekbarStyle: String,
    activeInteractiveSnowfall: Boolean,
    onUnlockPermanent: (WinterFrostEventRules.CatalogItem) -> Unit,
    onAdUnlockPermanent: (WinterFrostEventRules.CatalogItem) -> Unit,
    onEquipItem: (WinterFrostEventRules.CatalogItem) -> Unit,
) {
    val isEnded = eventState.isEnded()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WinterFrostEventRules.catalog.forEach { item ->
            val access = eventState.accessFor(item.id)
            val isEquipped = when (item.id) {
                WinterFrostEventRules.ITEM_FROSTED_ICE_PILL ->
                    activeSeasonalTheme == DataStoreManager.SEASONAL_THEME_WINTER_FROST
                WinterFrostEventRules.ITEM_INTERACTIVE_SNOWFALL ->
                    activeInteractiveSnowfall
                WinterFrostEventRules.ITEM_SNOW_EXPRESS_SEEKBAR ->
                    activeSeekbarStyle == DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS
                WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR ->
                    activeSeekbarStyle == DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN
                else -> false
            }
            val itemCost = eventState.costFor(item)

            val isDark = com.musicplayer.lytrix.ui.theme.LocalIsDarkTheme.current
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (isEquipped) {
                    if (isDark) Color(0xFF12263D) else Color(0xFFDDF0FE)
                } else {
                    if (isDark) EventDarkCard else EventLightCard
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Mini live preview box for each reward item
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0A141E)),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (item.id) {
                                WinterFrostEventRules.ITEM_FROSTED_ICE_PILL -> {
                                    FrostedIceSkatersOverlay(
                                        cornerRadius = 14.dp,
                                        isLightSurface = false,
                                        compact = true,
                                        skaterCount = 2,
                                        enabled = true,
                                    )
                                }
                                WinterFrostEventRules.ITEM_INTERACTIVE_SNOWFALL -> {
                                    com.musicplayer.lytrix.ui.component.InteractiveSnowfallPreviewBox(
                                        compact = true,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                WinterFrostEventRules.ITEM_SNOW_EXPRESS_SEEKBAR -> {
                                    Box(modifier = Modifier.padding(horizontal = 6.dp)) {
                                        LytrixSeekBarLivePreview(
                                            style = DataStoreManager.SEEKBAR_STYLE_SNOW_EXPRESS,
                                            activeColor = FrostCyan,
                                            height = 28.dp,
                                        )
                                    }
                                }
                                WinterFrostEventRules.ITEM_METRO_TRAIN_SEEKBAR -> {
                                    Box(modifier = Modifier.padding(horizontal = 6.dp)) {
                                        LytrixSeekBarLivePreview(
                                            style = DataStoreManager.SEEKBAR_STYLE_METRO_TRAIN,
                                            activeColor = IceBlue,
                                            height = 28.dp,
                                        )
                                    }
                                }
                                else -> {
                                    FrostedIceSkatersOverlay(
                                        cornerRadius = 14.dp,
                                        isLightSurface = false,
                                        borderOnly = true,
                                        enabled = true,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.AcUnit,
                                        contentDescription = null,
                                        tint = FrostCyan,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = item.subtitle,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when (access) {
                            is WinterFrostEventRules.ItemAccess.Owned -> {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF10B981).copy(alpha = 0.16f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF34D399),
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Owned Forever",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF34D399),
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onEquipItem(item) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isEquipped) MaterialTheme.colorScheme.surfaceContainerHigh else IceBlue,
                                        contentColor = if (isEquipped) MaterialTheme.colorScheme.onSurface else Color(0xFF061624),
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp),
                                ) {
                                    Text(
                                        text = if (isEquipped) "Equipped ✓" else "Use Now",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            is WinterFrostEventRules.ItemAccess.Rented -> {
                                Text(
                                    text = "24h Ad Pass • ${WinterFrostEventRules.formatRemainingDuration(access.remainingMs)}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FrostCyan,
                                )
                                Button(
                                    onClick = { onEquipItem(item) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = IceBlue, contentColor = Color(0xFF061624)),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp),
                                ) {
                                    Text(if (isEquipped) "Equipped ✓" else "Equip", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            is WinterFrostEventRules.ItemAccess.Locked -> {
                                if (isEnded) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = Color(0xFFFBBF24),
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Event Ended • Locked",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else if (item.isAdUnlockOnly) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayCircleOutline,
                                            contentDescription = null,
                                            tint = FrostCyan,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "1 Ad Special Gift",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FrostCyan,
                                        )
                                    }
                                    Button(
                                        onClick = { onAdUnlockPermanent(item) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = IceBlue,
                                            contentColor = Color(0xFF061624),
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.height(34.dp),
                                    ) {
                                        Text(
                                            text = "Watch 1 Ad • Keep",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                } else {
                                    val canAfford = eventState.tokens >= itemCost
                                    val missing = (itemCost - eventState.tokens).coerceAtLeast(0)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = if (canAfford) FrostCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (canAfford) "Ready to unlock" else "Need $missing more ❄️",
                                            fontSize = 11.5.sp,
                                            fontWeight = if (canAfford) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (canAfford) FrostCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Button(
                                        onClick = { onUnlockPermanent(item) },
                                        enabled = canAfford,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = IceBlue,
                                            contentColor = Color(0xFF061624),
                                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.height(34.dp),
                                    ) {
                                        Text(
                                            text = "Unlock • $itemCost ❄️",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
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
private fun LuckyFrostSpinDialog(
    prize: Int,
    multiplier: Int = 1,
    remotePrizes: List<Int> = listOf(10, 15, 20, 25, 35),
    onDismiss: () -> Unit,
) {
    val wheelRotation = remember { Animatable(0f) }
    var settled by remember { mutableStateOf(false) }
    val prizes = remember(remotePrizes) {
        val base = if (remotePrizes.size >= 5) remotePrizes.take(5) else listOf(10, 15, 20, 25, 35)
        base + base[1]
    }

    LaunchedEffect(prize, multiplier) {
        val basePrize = if (multiplier > 1) prize / multiplier else prize
        val idx = prizes.indexOf(basePrize).takeIf { it >= 0 } ?: 0
        val sectorAngle = 360f / prizes.size
        val target = 360f * 4f + (360f - idx * sectorAngle)
        wheelRotation.animateTo(
            targetValue = target,
            animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
        )
        settled = true
    }

    Dialog(onDismissRequest = { if (settled) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, FrostCyan.copy(alpha = 0.4f)),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Lucky Frost Spin",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val colors = listOf(
                            Color(0xFF0EA5E9),
                            Color(0xFF1D4ED8),
                            Color(0xFF0284C7),
                            Color(0xFF6366F1),
                            Color(0xFF38BDF8),
                            Color(0xFF1E40AF),
                        )
                        val sweep = 360f / colors.size
                        rotate(wheelRotation.value) {
                            colors.forEachIndexed { index, sliceColor ->
                                drawArc(
                                    color = sliceColor,
                                    startAngle = index * sweep - 90f - sweep / 2f,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                )
                            }
                        }
                        // Pointer triangle notch at top
                        drawCircle(
                            color = Color.White,
                            radius = 12.dp.toPx(),
                            center = center,
                        )
                        drawCircle(
                            color = IceBlue,
                            radius = 6.dp.toPx(),
                            center = center,
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Text(
                    text = if (settled) {
                        if (multiplier > 1) "You won +$prize Snowflakes! (${multiplier}X)"
                        else "You won +$prize Snowflakes!"
                    } else {
                        "Spinning..."
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (settled) FrostCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (settled) {
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = IceBlue, contentColor = Color(0xFF061624)),
                    ) {
                        Text("Collect +$prize ❄️", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MysteryBoxDialog(
    day: Int,
    bonus: Int,
    onDismiss: () -> Unit,
) {
    val popScale = remember { Animatable(0.65f) }
    val goldColor = Color(0xFFFBBF24)

    LaunchedEffect(day, bonus) {
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, goldColor.copy(alpha = 0.5f)),
            modifier = Modifier.scale(popScale.value),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(goldColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = goldColor,
                        modifier = Modifier.size(38.dp),
                    )
                }
                Text(
                    text = if (day >= WinterFrostEventRules.STREAK_CYCLE_DAYS) {
                        "Day 7 Grand Mystery Box!"
                    } else {
                        "Day $day Streak Mystery Box!"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "+$bonus Bonus Snowflakes",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = FrostCyan,
                )
                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldColor,
                        contentColor = Color(0xFF1F1600),
                    ),
                ) {
                    Text("Collect +$bonus ❄️", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
