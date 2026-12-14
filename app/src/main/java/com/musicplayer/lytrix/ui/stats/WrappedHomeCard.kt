@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.stats

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musicplayer.lytrix.stats.ListeningInsightsRepository
import com.musicplayer.lytrix.stats.StatsPeriod
import com.musicplayer.lytrix.stats.WrappedSourceFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate

internal object WrappedHomeCardPrefs {
    private const val PREFS_NAME = "wrapped_home_card_prefs"
    private const val KEY_DISMISSED_YEAR = "wrapped_card_dismissed_year"
    private const val KEY_SONGS_TAB_RESET_DONE = "wrapped_songs_tab_reset_v2"

    private val _dismissedYearFlow = MutableStateFlow<Int?>(null)
    val dismissedYearFlow: StateFlow<Int?> = _dismissedYearFlow.asStateFlow()

    private val _hasEligibleHistoryFlow = MutableStateFlow<Boolean?>(null)
    val hasEligibleHistoryFlow: StateFlow<Boolean?> = _hasEligibleHistoryFlow.asStateFlow()

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    suspend fun ensureHistoryLoaded(context: Context): Boolean {
        _hasEligibleHistoryFlow.value?.let { return it }
        val eligible = withContext(Dispatchers.IO) {
            runCatching {
                val stats = ListeningInsightsRepository.load(
                    context = context,
                    period = StatsPeriod.ALL_TIME,
                    sourceFilter = WrappedSourceFilter.ALL,
                )
                hasEligibleHistory(stats.totalPlaysCount)
            }.getOrDefault(false)
        }
        _hasEligibleHistoryFlow.value = eligible
        return eligible
    }

    /**
     * One-time reset (mirroring Metrolist's WrappedCardV141ResetKey) when moving Wrapped card
     * into the offline Songs tab so existing updaters see it once without reinstalling.
     */
    fun ensureSyncInitialized(context: Context): Int {
        val p = prefs(context)
        if (!p.getBoolean(KEY_SONGS_TAB_RESET_DONE, false)) {
            p.edit()
                .remove(KEY_DISMISSED_YEAR)
                .putBoolean(KEY_SONGS_TAB_RESET_DONE, true)
                .apply()
            _dismissedYearFlow.value = 0
        }
        val year = p.getInt(KEY_DISMISSED_YEAR, 0)
        if (_dismissedYearFlow.value == null) {
            _dismissedYearFlow.value = year
        }
        return year
    }

    fun getDismissedYear(context: Context): Int = ensureSyncInitialized(context)

    fun dismissForYear(context: Context, year: Int) {
        val p = prefs(context)
        p.edit()
            .putBoolean(KEY_SONGS_TAB_RESET_DONE, true)
            .putInt(KEY_DISMISSED_YEAR, year)
            .apply()
        _dismissedYearFlow.value = year
    }

    fun isPending(context: Context, today: LocalDate = LocalDate.now()): Boolean =
        today.monthValue == 12 && getDismissedYear(context) != today.year

    fun isDue(today: LocalDate, dismissedYear: Int): Boolean =
        today.monthValue == 12 && today.dayOfMonth >= 3 && dismissedYear != today.year

    fun isDue(context: Context, today: LocalDate = LocalDate.now()): Boolean =
        isDue(today, getDismissedYear(context))

    fun hasEligibleHistory(totalPlaysCount: Int): Boolean = totalPlaysCount > 1
}

/**
 * Metrolist-style December Home card announcing this year's Lytrix Wrapped.
 * Runs from December 3 until swiped away or until Wrapped reaches its last chapter,
 * synced across both offline Songs and Discover tabs, and requires > 1 recorded play.
 */
@Composable
fun WrappedHomeCard(
    onClick: () -> Unit,
    onDismissed: (message: String) -> Unit,
    modifier: Modifier = Modifier,
    requireListeningHistory: Boolean = true,
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val initialDismissed = remember { WrappedHomeCardPrefs.ensureSyncInitialized(context) }
    val reactiveDismissedYear by WrappedHomeCardPrefs.dismissedYearFlow.collectAsState()
    val effectiveDismissedYear = reactiveDismissedYear ?: initialDismissed

    val cachedHistory by WrappedHomeCardPrefs.hasEligibleHistoryFlow.collectAsState()
    var hasHistory by remember(requireListeningHistory) {
        mutableStateOf(if (!requireListeningHistory) true else cachedHistory ?: false)
    }
    LaunchedEffect(requireListeningHistory, effectiveDismissedYear) {
        if (requireListeningHistory && WrappedHomeCardPrefs.isDue(today, effectiveDismissedYear)) {
            hasHistory = WrappedHomeCardPrefs.ensureHistoryLoaded(context)
        }
    }

    if (!WrappedHomeCardPrefs.isDue(today, effectiveDismissedYear) || !hasHistory) return

    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { totalDistance -> totalDistance * 0.4f },
    )
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            WrappedHomeCardPrefs.dismissForYear(context, today.year)
            onDismissed("Lytrix Wrapped ${today.year} stays in Statistics")
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {},
    ) {
        WrappedHomeCardContent(
            year = today.year.toString(),
            onClick = onClick,
        )
    }
}

@Composable
internal fun WrappedHomeCardContent(
    year: String,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val dark = c.surface.luminance() < 0.5f
    val container = if (dark) c.primaryContainer else c.primaryFixed
    val content = if (dark) c.onPrimaryContainer else c.onPrimaryFixed
    val badge = if (dark) c.tertiary else c.tertiaryFixedDim
    val onBadge = if (dark) c.onTertiary else c.onTertiaryFixed

    val turn: State<Float>? = if (wrappedMotionEnabled()) {
        rememberInfiniteTransition(label = "wrapped_home_burst").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 24_000, easing = LinearEasing)),
            label = "wrapped_home_burst_angle",
        )
    } else {
        null
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(28.dp),
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { rotationZ = turn?.value ?: 0f }
                        .background(badge, MaterialShapes.SoftBurst.toPolygonShape()),
                )
                Text(
                    text = year.takeLast(2),
                    color = onBadge,
                    style = wrappedLabelStyle(),
                    fontWeight = FontWeight.Black,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Lytrix Wrapped $year",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "See your listening highlights and top moments",
                    style = MaterialTheme.typography.bodyMedium,
                    color = content.copy(alpha = 0.85f),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open Wrapped",
            )
        }
    }
}
