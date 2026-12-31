package com.musicplayer.lytrix.ui

import android.content.Context
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerThemeBottomSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val sharedPrefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

    var savedMainTheme by remember { mutableStateOf(sharedPrefs.getString("main_player_theme", "Solid Default") ?: "Solid Default") }
    var savedFloatingTheme by remember { mutableStateOf(sharedPrefs.getString("selected_theme", "Cartoon") ?: "Cartoon") }

    var previewMainTheme by remember { mutableStateOf(savedMainTheme) }
    var previewFloatingTheme by remember { mutableStateOf(savedFloatingTheme) }

    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf("Main Player", "Floating Player")
    val accentColor = Color(0xFF00E676)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxSize(), // 🔥 ফুল স্ক্রিন থিম হাব
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                width = 36.dp,
                height = 4.dp
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Personalization",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            )

            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = Color.Transparent,
                contentColor = accentColor,
                divider = {},
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        color = accentColor
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { Text(title, fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }

            val mainThemes = listOf("Solid Default", "Dynamic Blur", "Glassmorphism", "Vinyl Record", "Neon Gradient")
            val floatingThemes = listOf("None (Classic)", "Cartoon", "Ocean Wave", "Neon Gradient")
            val activeList = if (selectedTabIndex == 0) mainThemes else floatingThemes
            val currentPreview = if (selectedTabIndex == 0) previewMainTheme else previewFloatingTheme

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 120.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(activeList) { theme ->
                    ThemeGridItem(
                        themeName = theme,
                        isSelected = currentPreview == theme,
                        isMainPlayer = selectedTabIndex == 0,
                        onClick = {
                            if (selectedTabIndex == 0) previewMainTheme = theme
                            else previewFloatingTheme = theme
                        },
                        accentColor = accentColor
                    )
                }
            }

            // Apply Button (Floating style)
            val isChanged = if (selectedTabIndex == 0) previewMainTheme != savedMainTheme else previewFloatingTheme != savedFloatingTheme
            if (isChanged) {
                Button(
                    onClick = {
                        if (selectedTabIndex == 0) sharedPrefs.edit().putString("main_player_theme", previewMainTheme).apply()
                        else sharedPrefs.edit().putString("selected_theme", previewFloatingTheme).apply()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().padding(24.dp).height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Text("Apply Changes", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun ThemeGridItem(themeName: String, isSelected: Boolean, isMainPlayer: Boolean, onClick: () -> Unit, accentColor: Color) {
    Column(
        modifier = Modifier.padding(10.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(20.dp))
                .border(if (isSelected) 3.dp else 1.dp, if (isSelected) accentColor else Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                .background(Color(0xFF1E1E1E)),
            contentAlignment = Alignment.Center
        ) {
            // 🔥 থিম প্রিভিউ মকআপ জেনারেটর
            if (isMainPlayer) {
                MainPlayerMockup(themeName, accentColor)
            } else {
                FloatingWidgetMockup(themeName, accentColor)
            }

            if (isSelected) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
                Icon(Icons.Default.CheckCircle, null, tint = accentColor, modifier = Modifier.size(40.dp))
            }
        }
        Text(themeName, color = if (isSelected) accentColor else Color.Gray, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
fun MainPlayerMockup(themeName: String, accentColor: Color) {
    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        when (themeName) {
            "Solid Default" -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)).background(Color.DarkGray))
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(modifier = Modifier.width(60.dp).height(6.dp).background(Color.Gray))
                    Spacer(modifier = Modifier.height(20.dp))
                    Icon(Icons.Default.PlayArrow, null, tint = accentColor)
                }
            }
            "Dynamic Blur" -> {
                Box(modifier = Modifier.fillMaxSize().blur(10.dp).background(Brush.radialGradient(listOf(accentColor.copy(alpha=0.4f), Color.Black))))
                Icon(Icons.Default.PlayArrow, null, tint = accentColor, modifier = Modifier.align(Alignment.Center))
            }
            "Glassmorphism" -> {
                Box(modifier = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF6A11CB), Color(0xFF2575FC)))))
                Box(modifier = Modifier.size(100.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha=0.2f)).border(1.dp, Color.White.copy(alpha=0.3f), RoundedCornerShape(16.dp)))
            }
            "Vinyl Record" -> {
                Canvas(modifier = Modifier.size(100.dp)) {
                    drawCircle(Color.Black)
                    drawCircle(Color.White.copy(alpha=0.1f), style = Stroke(2f))
                    drawCircle(accentColor, radius = 15.dp.toPx())
                }
            }
            "Neon Gradient" -> {
                Box(modifier = Modifier.fillMaxSize().background(Brush.sweepGradient(listOf(Color(0xFFFF007F), Color(0xFF00F2FE), Color(0xFFFF007F)))))
                Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
fun FloatingWidgetMockup(themeName: String, accentColor: Color) {
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "floatingMockupAnim")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * kotlin.math.PI).toFloat(),
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(3200, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = "floatingPhase",
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val pillWidth = 178.dp
        val pillHeight = 46.dp
        Box(
            modifier = Modifier
                .width(pillWidth)
                .height(pillHeight)
                .clip(CircleShape)
                .background(
                    when (themeName) {
                        "Neon Gradient" -> Brush.horizontalGradient(
                            listOf(Color(0xFF240046), Color(0xFF7B2CBF), Color(0xFFFF007F))
                        )
                        "Ocean Wave" -> Brush.verticalGradient(
                            listOf(Color(0xFF005B7F), Color(0xFF0083B0), Color(0xFF00B4DB))
                        )
                        "Cartoon" -> Brush.horizontalGradient(
                            listOf(Color(0xFF1F2937), Color(0xFF312E81), Color(0xFF1E3A8A))
                        )
                        else -> Brush.horizontalGradient(
                            listOf(Color(0xFF16181F), Color(0xFF22252F))
                        )
                    }
                ),
        ) {
            // Animated theme-specific live canvas layer
            when (themeName) {
                "Ocean Wave" -> {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(0f, size.height)
                            val steps = 32
                            for (i in 0..steps) {
                                val x = size.width * (i.toFloat() / steps)
                                val y = size.height * 0.56f + kotlin.math.sin((i * 0.45f) + animPhase) * (size.height * 0.16f)
                                lineTo(x, y)
                            }
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(path, Color(0xFF67E8F9).copy(alpha = 0.34f))
                    }
                }
                "Neon Gradient" -> {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val shift = (kotlin.math.sin(animPhase) * 0.35f + 0.5f) * size.width
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFFF4D9D).copy(alpha = 0.55f), Color.Transparent),
                                center = androidx.compose.ui.geometry.Offset(shift, size.height * 0.45f),
                                radius = size.width * 0.45f,
                            ),
                            center = androidx.compose.ui.geometry.Offset(shift, size.height * 0.45f),
                            radius = size.width * 0.45f,
                        )
                    }
                }
                "Cartoon" -> {
                    val composition by com.airbnb.lottie.compose.rememberLottieComposition(
                        com.airbnb.lottie.compose.LottieCompositionSpec.RawRes(com.musicplayer.lytrix.R.raw.theme_cartoon)
                    )
                    com.airbnb.lottie.compose.LottieAnimation(
                        composition = composition,
                        iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.28f))
                    )
                }
            }

            // Realistic mini-pill foreground (cover + title bars + play button)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(accentColor, accentColor.copy(alpha = 0.6f))
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.82f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.88f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.52f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.50f))
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.90f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}