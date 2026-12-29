package com.musicplayer.lytrix.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicplayer.lytrix.data.preferences.LyricsPreferences
import com.musicplayer.lytrix.data.preferences.LyricsSpacingOption
import com.musicplayer.lytrix.data.preferences.LyricsTextAlignOption
import com.musicplayer.lytrix.lyrics.ai.AiConstants
import com.musicplayer.lytrix.ui.LytrixPremiumLyricsEngine
import com.musicplayer.lytrix.ui.PlayerViewModel
import kotlinx.coroutines.delay

private const val DEMO_SYNCED_LRC = """[lyrics]
[00:00.00|v1]<00:00.00>When <00:00.40>the <00:00.70>night <00:01.15>turns <00:01.70>quiet
[00:03.20|v2]<00:03.20>And <00:03.55>the <00:03.90>city <00:04.40>lights <00:04.95>fade <00:05.45>slow
[00:06.40|v1]<00:06.40>Every <00:07.00>melody <00:07.75>stays <00:08.35>with <00:08.85>you
[00:09.60|v2]<00:09.60>Every <00:10.15>word <00:10.65>begins <00:11.35>to <00:11.80>glow
[00:12.80|v1]<00:12.80>Hold <00:13.25>on <00:13.60>to <00:13.95>the <00:14.30>rhythm <00:14.95>tonight
[00:16.00|v2]<00:16.00>Let <00:16.40>the <00:16.75>music <00:17.30>carry <00:17.90>you <00:18.30>home"""

/**
 * 1:1 port of Metrolist `LyricsSettingsRegistration.kt` structure (Alignment, Behavior, Display,
 * Source preference, AI/Free Translation, Romanization) with a LIVE animated lyrics preview card
 * rendered directly inside `SettingsSubScreen` (which already owns verticalScroll — NO nested LazyColumn!).
 */
@Composable
fun LyricsSettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAiSettings: () -> Unit,
    playerViewModel: PlayerViewModel? = null,
) {
    val context = LocalContext.current
    val cfg by LyricsPreferences.observe(context).collectAsState()
    val aiPrefs = remember { AiConstants.getPrefs(context) }

    var aiProvider by remember { mutableStateOf(AiConstants.getProvider(context)) }
    var targetLangCode by remember { mutableStateOf(AiConstants.getTranslateLanguage(context)) }

    var showAlignDialog by remember { mutableStateOf(false) }
    var showSpacingDialog by remember { mutableStateOf(false) }
    var showAnimationDialog by remember { mutableStateOf(false) }
    var showRomanizeScriptsDialog by remember { mutableStateOf(false) }
    var showProvidersDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    if (showAlignDialog) {
        AlertDialog(
            onDismissRequest = { showAlignDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Lyrics alignment", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LyricsTextAlignOption.entries.forEach { opt ->
                        val selected = cfg.textAlign == opt
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    LyricsPreferences.setTextAlign(context, opt)
                                    showAlignDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(opt.label, modifier = Modifier.weight(1f), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAlignDialog = false }) { Text("Close") } },
        )
    }

    if (showAnimationDialog) {
        val styleChoices = listOf("Apple", "Braccato", "Expressive", "Simple", "None")
        AlertDialog(
            onDismissRequest = { showAnimationDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Animation style", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    styleChoices.forEach { opt ->
                        val selected = cfg.animationStyle.equals(opt, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    LyricsPreferences.setAnimationStyle(context, opt)
                                    showAnimationDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(opt, modifier = Modifier.weight(1f), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAnimationDialog = false }) { Text("Close") } },
        )
    }

    if (showSpacingDialog) {
        AlertDialog(
            onDismissRequest = { showSpacingDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Line spacing", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LyricsSpacingOption.entries.forEach { opt ->
                        val selected = cfg.lineSpacing == opt
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    LyricsPreferences.setLineSpacing(context, opt)
                                    showSpacingDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(opt.label, modifier = Modifier.weight(1f), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpacingDialog = false }) { Text("Close") } },
        )
    }

    if (showRomanizeScriptsDialog) {
        val scriptRows = listOf(
            Triple(LyricsPreferences.KEY_ROM_KOREAN, "Korean (Hangul)", cfg.romanizeKorean),
            Triple(LyricsPreferences.KEY_ROM_JAPANESE, "Japanese (Kana / Romaji)", cfg.romanizeJapanese),
            Triple(LyricsPreferences.KEY_ROM_CHINESE, "Chinese (Han / Pinyin)", cfg.romanizeChinese),
            Triple(LyricsPreferences.KEY_ROM_HINDI, "Hindi (Devanagari)", cfg.romanizeHindi),
            Triple(LyricsPreferences.KEY_ROM_BENGALI, "Bengali (Bangla)", cfg.romanizeBengali),
            Triple(LyricsPreferences.KEY_ROM_PUNJABI, "Punjabi (Gurmukhi)", cfg.romanizePunjabi),
            Triple(LyricsPreferences.KEY_ROM_CYRILLIC, "Russian / Cyrillic", cfg.romanizeCyrillic),
            Triple(LyricsPreferences.KEY_ROM_ARABIC, "Arabic", cfg.romanizeArabic),
        )
        AlertDialog(
            onDismissRequest = { showRomanizeScriptsDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Romanize languages", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(scriptRows, key = { it.first }) { (key, label, checked) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { LyricsPreferences.setBoolean(context, key, !checked) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { LyricsPreferences.setBoolean(context, key, it) },
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(label, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRomanizeScriptsDialog = false }) { Text("Done", fontWeight = FontWeight.Bold) }
            },
        )
    }

    if (showLanguageDialog) {
        var query by remember { mutableStateOf("") }
        val entries = remember(query) {
            val all = AiConstants.LanguageCodeToName.entries.toList()
            val q = query.trim().lowercase()
            if (q.isEmpty()) all else all.filter { it.value.lowercase().contains(q) || it.key.lowercase().contains(q) }
        }
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Target language", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search language...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                        items(entries, key = { it.key }) { (code, name) ->
                            val selected = targetLangCode == code
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        targetLangCode = code
                                        aiPrefs.edit().putString(AiConstants.KEY_TRANSLATE_LANGUAGE, code).apply()
                                        showLanguageDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "$name (${code.uppercase()})",
                                    modifier = Modifier.weight(1f),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLanguageDialog = false }) { Text("Close") } },
        )
    }

    if (showProvidersDialog) {
        AlertDialog(
            onDismissRequest = { showProvidersDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Lyrics source preference", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(cfg.providerOrder, key = { _, name -> name }) { idx, name ->
                        val enabled = name !in cfg.disabledProviders
                        val activeCount = cfg.providerOrder.count { it !in cfg.disabledProviders }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Switch(
                                checked = enabled,
                                onCheckedChange = { wantEnable ->
                                    if (!wantEnable && activeCount <= 1) {
                                        Toast.makeText(context, "Keep at least 1 lyrics provider enabled", Toast.LENGTH_SHORT).show()
                                    } else {
                                        LyricsPreferences.setProviderEnabled(context, name, wantEnable)
                                    }
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = name,
                                modifier = Modifier.weight(1f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(
                                enabled = idx > 0,
                                onClick = { LyricsPreferences.moveProvider(context, name, -1) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up")
                            }
                            IconButton(
                                enabled = idx < cfg.providerOrder.lastIndex,
                                onClick = { LyricsPreferences.moveProvider(context, name, +1) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProvidersDialog = false }) { Text("Done", fontWeight = FontWeight.Bold) }
            },
        )
    }

    val activeProvidersCount = cfg.providerOrder.count { it !in cfg.disabledProviders }
    val enabledScriptsCount = listOf(
        cfg.romanizeKorean, cfg.romanizeJapanese, cfg.romanizeChinese, cfg.romanizeHindi,
        cfg.romanizeBengali, cfg.romanizePunjabi, cfg.romanizeCyrillic, cfg.romanizeArabic,
    ).count { it }
    val previewAlign = when (cfg.textAlign) {
        LyricsTextAlignOption.LEFT -> TextAlign.Start
        LyricsTextAlignOption.CENTER -> TextAlign.Center
        LyricsTextAlignOption.RIGHT -> TextAlign.End
    }
    val previewLineHeight = (cfg.fontSizeSp + cfg.lineSpacing.extraSp).sp
    val langName = AiConstants.LanguageCodeToName[targetLangCode] ?: targetLangCode.uppercase()

    val previewRawLyricsState = playerViewModel?.currentLyrics?.collectAsState()
    val previewProviderState = playerViewModel?.currentLyricsProviderName?.collectAsState()
    val previewPosState = playerViewModel?.currentPosition?.collectAsState()
    val previewIsPlayingState = playerViewModel?.isPlaying?.collectAsState()
    val liveSongLyrics = previewRawLyricsState?.value
        ?.takeIf { it.isNotBlank() && it != "LOADING_LYRICS_STATE" }
    val useLiveSong = liveSongLyrics != null && previewIsPlayingState?.value == true
    val previewLrc = if (useLiveSong) liveSongLyrics else DEMO_SYNCED_LRC
    val previewProvider = if (useLiveSong) previewProviderState?.value else "Preview"

    var demoPositionMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(useLiveSong) {
        if (!useLiveSong) {
            while (true) {
                delay(50L)
                demoPositionMs = (demoPositionMs + 50L) % 19_000L
            }
        }
    }
    val effectivePreviewPos = if (useLiveSong) (previewPosState?.value ?: 0L) else demoPositionMs

    // NOTE: SettingsSubScreen already wraps content inside a vertically scrollable Column.
    // Do NOT nest an unbounded LazyColumn inside SettingsSubScreen!
    SettingsSubScreen(
        title = "Lyrics & Translation",
        onNavigateBack = onNavigateBack,
    ) {
        // Metrolist-style LIVE animated Lyrics Preview Card — uses EXACT same font size,
        // animations, spacing, and duet L/R positioning as Now Playing (no artificial shrinking!).
        Surface(
            shape = MaterialTheme.shapes.large,
            color = Color(0xFF121216),
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (useLiveSong) "Live Preview • Now Playing" else "Live Preview",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LytrixPremiumLyricsEngine(
                        rawLrcData = previewLrc,
                        currentPositionMs = effectivePreviewPos,
                        isPlaying = if (useLiveSong) (previewIsPlayingState?.value == true) else true,
                        onSeekTo = { targetMs ->
                            if (!useLiveSong) {
                                demoPositionMs = targetMs.coerceIn(0L, 18_500L)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        providerName = previewProvider,
                        accentColor = MaterialTheme.colorScheme.primary,
                        lyricsConfig = cfg,
                        isCompactPreview = true,
                    )
                }
            }
        }

        // Alignment group
        SettingsSubScreenGroup(
            title = "Alignment",
            items = listOf(
                SettingsSubScreenItem(
                    title = "Lyrics alignment",
                    description = cfg.textAlign.label,
                    onClick = { showAlignDialog = true },
                ),
                switchSettingsItem(
                    title = "Respect singer positioning",
                    description = "Place duet singers on left and right sides",
                    checked = cfg.respectAgentPositioning,
                    onCheckedChange = { LyricsPreferences.setBoolean(context, LyricsPreferences.KEY_RESPECT_AGENT_POSITIONING, it) },
                ),
            ),
        )

        // Behavior group
        SettingsSubScreenGroup(
            title = "Behavior",
            items = listOf(
                switchSettingsItem(
                    title = "Click line to seek",
                    description = "Tap any synced lyric line to jump to that timestamp",
                    checked = cfg.clickToSeek,
                    onCheckedChange = { LyricsPreferences.setBoolean(context, LyricsPreferences.KEY_CLICK_TO_SEEK, it) },
                ),
                switchSettingsItem(
                    title = "Auto-scroll lyrics",
                    description = "Automatically follow the currently playing lyric line",
                    checked = cfg.autoScroll,
                    onCheckedChange = { LyricsPreferences.setBoolean(context, LyricsPreferences.KEY_AUTO_SCROLL, it) },
                ),
                switchSettingsItem(
                    title = "Show provider badge",
                    description = "Display lyric source (BetterLyrics, Spotify, LrcLib, etc.)",
                    checked = cfg.showProviderBadge,
                    onCheckedChange = { LyricsPreferences.setBoolean(context, LyricsPreferences.KEY_SHOW_PROVIDER_BADGE, it) },
                ),
            ),
        )

        // Display group
        SettingsSubScreenGroup(
            title = "Display",
            items = listOf(
                SettingsSubScreenItem(
                    title = "Animation style",
                    description = cfg.animationStyle,
                    onClick = { showAnimationDialog = true },
                ),
                SettingsSubScreenItem(
                    title = "Line spacing",
                    description = cfg.lineSpacing.label,
                    onClick = { showSpacingDialog = true },
                ),
                switchSettingsItem(
                    title = "Blur inactive lines",
                    description = "Progressive blur keeps focus on active lines",
                    checked = cfg.useBlurEffect,
                    onCheckedChange = { LyricsPreferences.setBoolean(context, LyricsPreferences.KEY_USE_BLUR, it) },
                ),
            ),
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Global lyrics offset", fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                    Text(
                        text = if (cfg.globalOffsetMs > 0) "+${cfg.globalOffsetMs} ms" else "${cfg.globalOffsetMs} ms",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
                Slider(
                    value = cfg.globalOffsetMs.toFloat(),
                    onValueChange = { LyricsPreferences.setGlobalOffsetMs(context, (it.toInt() / 50) * 50) },
                    valueRange = -2000f..2000f,
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Lyrics text size", fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                    Text("${cfg.fontSizeSp} sp", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Slider(
                    value = cfg.fontSizeSp.toFloat(),
                    onValueChange = { LyricsPreferences.setFontSizeSp(context, it.toInt()) },
                    valueRange = 20f..34f,
                    steps = 13,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(22 to "Small", 26 to "Default", 30 to "Large").forEach { (sz, lbl) ->
                        FilterChip(
                            selected = cfg.fontSizeSp == sz,
                            onClick = { LyricsPreferences.setFontSizeSp(context, sz) },
                            label = { Text(lbl, fontSize = 12.sp) },
                        )
                    }
                }
            }
        }

        // Advanced group (Metrolist `lyricsAdvanced`: Sources, Translation, Romanization)
        SettingsSubScreenGroup(
            title = "Lyrics settings",
            items = listOf(
                SettingsSubScreenItem(
                    title = "Lyrics source preference",
                    description = "$activeProvidersCount of ${cfg.providerOrder.size} active — tap to reorder or toggle",
                    onClick = { showProvidersDialog = true },
                ),
                SettingsSubScreenItem(
                    title = "Translation target language",
                    description = "$langName (${targetLangCode.uppercase()}) — tap to pick manually",
                    onClick = { showLanguageDialog = true },
                ),
                SettingsSubScreenItem(
                    title = "AI & Free lyrics translation",
                    description = "Provider: $aiProvider (API keys, model & mode)",
                    onClick = {
                        aiProvider = AiConstants.getProvider(context)
                        onNavigateToAiSettings()
                    },
                ),
                switchSettingsItem(
                    title = "Auto-romanize lyrics",
                    description = "Show phonetic Latin script under non-Latin lyrics",
                    checked = cfg.autoRomanize,
                    onCheckedChange = { LyricsPreferences.setBoolean(context, LyricsPreferences.KEY_AUTO_ROMANIZE, it) },
                ),
                SettingsSubScreenItem(
                    title = "Romanize languages",
                    description = "$enabledScriptsCount of 8 scripts enabled",
                    onClick = { showRomanizeScriptsDialog = true },
                ),
            ),
        )

        SettingsSubScreenGroup(
            title = "Reset",
            items = listOf(
                SettingsSubScreenItem(
                    title = "Reset display & provider defaults",
                    description = "Restore default alignment, text size, blur & provider order",
                    onClick = {
                        LyricsPreferences.resetDisplayAndProviders(context)
                        Toast.makeText(context, "Lyrics display & provider defaults restored", Toast.LENGTH_SHORT).show()
                    },
                ),
            ),
        )
    }
}
