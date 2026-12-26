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

internal fun atmosphereCacheKey(mood: AtmosphereMood, info: MoodDisplayInfo): String =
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
