@file:OptIn(ExperimentalMaterial3Api::class)

package com.musicplayer.lytrix.ui.components

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.musicplayer.lytrix.alarm.AlarmSourceType
import com.musicplayer.lytrix.alarm.MusicAlarmEntry
import com.musicplayer.lytrix.alarm.MusicAlarmScheduler
import com.musicplayer.lytrix.alarm.MusicAlarmService
import com.musicplayer.lytrix.alarm.MusicAlarmStore
import com.musicplayer.lytrix.db.AppDatabase
import com.musicplayer.lytrix.innertube.YouTube
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.innertube.models.VideoItem
import com.musicplayer.lytrix.playback.DownloadFileHelper
import com.musicplayer.lytrix.ui.PlayerViewModel
import compose.icons.TablerIcons
import compose.icons.tablericons.Alarm
import compose.icons.tablericons.Plus
import compose.icons.tablericons.Trash
import compose.icons.tablericons.X
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

/**
 * Modern Material 3 Music Alarm Clock bottom sheet accessible from Preferences.
 * Supports 12h/24h TimePicker, local/online song search, snooze/fade controls,
 * and reliable ForegroundService alarm playback with automatic offline fallback.
 */
@Composable
fun MusicAlarmDialog(
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var alarms by remember { mutableStateOf(MusicAlarmStore.loadAll(context)) }
    var editingAlarm by remember { mutableStateOf<MusicAlarmEntry?>(null) }
    var use24HourFormat by remember { mutableStateOf(DateFormat.is24HourFormat(context)) }

    val listSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val canScheduleExact = remember {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || (am?.canScheduleExactAlarms() == true)
    }

    val isIgnoringBatteryOpt = remember {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = listSheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TablerIcons.Alarm, contentDescription = null, tint = accentColor)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Music Alarm Clock",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Plays selected music directly even while locked",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilterChip(
                    selected = use24HourFormat,
                    onClick = { use24HourFormat = !use24HourFormat },
                    label = { Text(if (use24HourFormat) "24H" else "12H", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentColor.copy(alpha = 0.2f),
                        selectedLabelColor = accentColor
                    )
                )
            }

            if (!canScheduleExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = accentColor.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        }
                ) {
                    Text(
                        text = "Allow Exact Alarms so wake-up playback triggers right on the minute.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!isIgnoringBatteryOpt) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        }
                ) {
                    Text(
                        text = "Battery saver can delay background alarms. Tap to set Battery to Unrestricted.",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (alarms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            TablerIcons.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No music alarms set",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap New Alarm below to pick a song, playlist, or online track",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(alarms, key = { it.id }) { alarm ->
                        AlarmEntryCard(
                            alarm = alarm,
                            use24Hour = use24HourFormat,
                            accentColor = accentColor,
                            onToggle = { checked ->
                                alarms = MusicAlarmStore.setEnabled(context, alarm.id, checked)
                                val updated = alarms.firstOrNull { it.id == alarm.id }
                                if (updated != null) {
                                    if (updated.enabled) {
                                        MusicAlarmScheduler.schedule(context, updated)
                                    } else {
                                        MusicAlarmScheduler.cancel(context, updated.id)
                                    }
                                }
                            },
                            onEdit = { editingAlarm = alarm },
                            onTest = {
                                val target = alarm.copy(
                                    id = "alarm_quick_test_5s",
                                    label = "5s Test • ${alarm.label.ifBlank { alarm.sourceType.displayName }}",
                                    enabled = true
                                )
                                MusicAlarmScheduler.scheduleTestInSeconds(context, target, 5)
                                alarms = MusicAlarmStore.loadAll(context)
                                val summary = if (target.sourceType == AlarmSourceType.SPECIFIC_SONG && target.songTitle.isNotBlank()) {
                                    target.songTitle
                                } else {
                                    target.playlistTitle.ifBlank { target.sourceType.displayName }
                                }
                                Toast.makeText(
                                    context,
                                    "Testing \"$summary\" in 5s!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onDelete = {
                                MusicAlarmScheduler.cancel(context, alarm.id)
                                alarms = MusicAlarmStore.delete(context, alarm.id)
                            }
                        )
                    }
                }
            }

            if (MusicAlarmService.isRinging) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { MusicAlarmService.stop(context) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Stop Ringing Alarm", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val template = alarms.firstOrNull { it.enabled } ?: alarms.firstOrNull()
                        val quickTest = (template ?: MusicAlarmEntry(
                            sourceType = AlarmSourceType.ALL_LOCAL,
                            fadeInSeconds = 5,
                            randomTrack = true
                        )).copy(
                            id = "alarm_quick_test_5s",
                            hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
                            minute = Calendar.getInstance().get(Calendar.MINUTE),
                            label = "5s Test Alarm",
                            enabled = true
                        )
                        MusicAlarmScheduler.scheduleTestInSeconds(context, quickTest, 5)
                        alarms = MusicAlarmStore.loadAll(context)
                        val what = if (quickTest.sourceType == AlarmSourceType.SPECIFIC_SONG && quickTest.songTitle.isNotBlank()) {
                            quickTest.songTitle
                        } else {
                            quickTest.playlistTitle.ifBlank { quickTest.sourceType.displayName }
                        }
                        Toast.makeText(
                            context,
                            "Test alarm ($what) armed — rings in 5 seconds!",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Test in 5s", color = accentColor, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        val now = Calendar.getInstance()
                        editingAlarm = MusicAlarmEntry(
                            hour = now.get(Calendar.HOUR_OF_DAY),
                            minute = (now.get(Calendar.MINUTE) + 1) % 60
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(TablerIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Alarm", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    editingAlarm?.let { target ->
        AlarmEditorSheet(
            initial = target,
            initial24Hour = use24HourFormat,
            accentColor = accentColor,
            onDismiss = { editingAlarm = null },
            onSave = { saved ->
                val enabledSaved = saved.copy(enabled = true)
                alarms = MusicAlarmStore.upsert(context, enabledSaved)
                MusicAlarmScheduler.schedule(context, enabledSaved)
                editingAlarm = null
                val timeDisplay = formatAlarmTime(enabledSaved.hour, enabledSaved.minute, use24HourFormat)
                Toast.makeText(context, "Alarm set for $timeDisplay", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun AlarmEntryCard(
    alarm: MusicAlarmEntry,
    use24Hour: Boolean,
    accentColor: Color,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEdit),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatAlarmTime(alarm.hour, alarm.minute, use24Hour),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (alarm.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                val sourceSummary = if (alarm.sourceType == AlarmSourceType.SPECIFIC_SONG && alarm.songTitle.isNotBlank()) {
                    val badge = if (alarm.songIsOnline) "Online" else "Local"
                    "${alarm.songTitle} ($badge)"
                } else {
                    alarm.playlistTitle.ifBlank { alarm.sourceType.displayName }
                }
                Text(
                    text = "${alarm.label.ifBlank { "Alarm" }} • $sourceSummary",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatRepeatSummary(alarm),
                    fontSize = 11.5.sp,
                    color = accentColor,
                    fontWeight = FontWeight.Medium
                )
            }
            TextButton(onClick = onTest) {
                Text("5s", color = accentColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onDelete) {
                Icon(
                    TablerIcons.Trash,
                    contentDescription = "Delete alarm",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Switch(
                checked = alarm.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedTrackColor = accentColor)
            )
        }
    }
}

@Composable
private fun AlarmEditorSheet(
    initial: MusicAlarmEntry,
    initial24Hour: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (MusicAlarmEntry) -> Unit
) {
    val context = LocalContext.current
    var is24Hour by remember { mutableStateOf(initial24Hour) }
    var useKeyboardInput by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = is24Hour
    )
    LaunchedEffect(is24Hour) {
        timePickerState.is24hour = is24Hour
    }

    var label by remember(initial) { mutableStateOf(initial.label) }
    var repeatDays by remember(initial) { mutableStateOf(initial.repeatDays) }
    var sourceType by remember(initial) { mutableStateOf(initial.sourceType) }
    var playlistId by remember(initial) { mutableStateOf(initial.playlistId) }
    var playlistTitle by remember(initial) { mutableStateOf(initial.playlistTitle) }
    var songId by remember(initial) { mutableStateOf(initial.songId) }
    var songTitle by remember(initial) { mutableStateOf(initial.songTitle) }
    var songArtist by remember(initial) { mutableStateOf(initial.songArtist) }
    var songUri by remember(initial) { mutableStateOf(initial.songUri) }
    var songArtUrl by remember(initial) { mutableStateOf(initial.songArtUrl) }
    var songIsOnline by remember(initial) { mutableStateOf(initial.songIsOnline) }
    var randomTrack by remember(initial) { mutableStateOf(initial.randomTrack) }
    var fadeInSeconds by remember(initial) { mutableIntStateOf(initial.fadeInSeconds) }
    var snoozeMinutes by remember(initial) { mutableIntStateOf(initial.snoozeMinutes) }
    var showSongPicker by remember { mutableStateOf(false) }

    var localPlaylists by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var onlinePlaylists by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        runCatching {
            val dbPlaylists = AppDatabase.getDatabase(context).playlistDao().getAllPlaylists().first()
            localPlaylists = dbPlaylists.map { it.id.toString() to it.name }
        }
        val names = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
            .getStringSet("names", emptySet())
            ?.sorted()
            .orEmpty()
        onlinePlaylists = names
    }

    val editorSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = editorSheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Configure Alarm", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = is24Hour,
                        onClick = { is24Hour = !is24Hour },
                        label = { Text(if (is24Hour) "24H" else "12H AM/PM", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                    )
                    IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "Toggle Dial / Keyboard",
                            tint = if (useKeyboardInput) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (useKeyboardInput) {
                        TimeInput(state = timePickerState)
                    } else {
                        TimePicker(state = timePickerState)
                    }
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Alarm Label") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Repeat presets & day circles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Repeat", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val weekdays = setOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY)
                    val allDays = setOf(Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY)
                    FilterChip(
                        selected = repeatDays.isEmpty(),
                        onClick = { repeatDays = emptySet() },
                        label = { Text("Once", fontSize = 10.sp) }
                    )
                    FilterChip(
                        selected = repeatDays == weekdays,
                        onClick = { repeatDays = weekdays },
                        label = { Text("Weekdays", fontSize = 10.sp) }
                    )
                    FilterChip(
                        selected = repeatDays == allDays,
                        onClick = { repeatDays = allDays },
                        label = { Text("Daily", fontSize = 10.sp) }
                    )
                }
            }

            val days = listOf(
                Calendar.SUNDAY to "S",
                Calendar.MONDAY to "M",
                Calendar.TUESDAY to "T",
                Calendar.WEDNESDAY to "W",
                Calendar.THURSDAY to "T",
                Calendar.FRIDAY to "F",
                Calendar.SATURDAY to "S"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEach { (dayConst, short) ->
                    val selected = dayConst in repeatDays
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) accentColor else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                1.dp,
                                if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                CircleShape
                            )
                            .clickable {
                                repeatDays = if (selected) repeatDays - dayConst else repeatDays + dayConst
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = short,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Text("Wake-Up Music Source", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AlarmSourceType.entries.forEach { option ->
                    FilterChip(
                        selected = sourceType == option,
                        onClick = {
                            sourceType = option
                            when (option) {
                                AlarmSourceType.SPECIFIC_SONG -> {
                                    playlistId = ""
                                    playlistTitle = songTitle.ifBlank { "Pick a Song" }
                                    showSongPicker = true
                                }
                                AlarmSourceType.LOCAL_PLAYLIST -> {
                                    val first = localPlaylists.firstOrNull()
                                    playlistId = first?.first.orEmpty()
                                    playlistTitle = first?.second.orEmpty()
                                }
                                AlarmSourceType.ONLINE_PLAYLIST -> {
                                    val first = onlinePlaylists.firstOrNull().orEmpty()
                                    playlistId = first
                                    playlistTitle = first
                                }
                                else -> {
                                    playlistId = ""
                                    playlistTitle = option.displayName
                                }
                            }
                        },
                        label = { Text(option.displayName, fontSize = 11.5.sp) }
                    )
                }
            }

            if (sourceType == AlarmSourceType.SPECIFIC_SONG) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showSongPicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (songArtUrl.isNotBlank()) {
                            AsyncImage(
                                model = songArtUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (songTitle.isNotBlank()) songTitle else "Select Wake-Up Song",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (songArtist.isNotBlank()) {
                                    "$songArtist • ${if (songIsOnline) "Online (with offline fallback)" else "On Device"} • Tap to change"
                                } else {
                                    "Tap to pick local song or search online YouTube tracks"
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else if (sourceType == AlarmSourceType.LOCAL_PLAYLIST && localPlaylists.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    localPlaylists.forEach { (id, name) ->
                        FilterChip(
                            selected = playlistId == id,
                            onClick = {
                                playlistId = id
                                playlistTitle = name
                            },
                            label = { Text(name, fontSize = 11.sp) }
                        )
                    }
                }
            } else if (sourceType == AlarmSourceType.ONLINE_PLAYLIST && onlinePlaylists.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    onlinePlaylists.forEach { name ->
                        FilterChip(
                            selected = playlistId == name,
                            onClick = {
                                playlistId = name
                                playlistTitle = name
                            },
                            label = { Text(name, fontSize = 11.sp) }
                        )
                    }
                }
                Text(
                    text = "If offline when alarm rings, downloaded songs or default alarm tone will play automatically.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (sourceType != AlarmSourceType.SPECIFIC_SONG) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Shuffle Track", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Switch(checked = randomTrack, onCheckedChange = { randomTrack = it })
                }
            }

            Text("Gentle Volume Fade-In: ${fadeInSeconds}s", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0, 10, 20, 30, 60).forEach { sec ->
                    FilterChip(
                        selected = fadeInSeconds == sec,
                        onClick = { fadeInSeconds = sec },
                        label = { Text(if (sec == 0) "Instant" else "${sec}s", fontSize = 11.sp) }
                    )
                }
            }

            Text("Snooze Duration: ${snoozeMinutes} min", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(5, 10, 15, 20).forEach { min ->
                    FilterChip(
                        selected = snoozeMinutes == min,
                        onClick = { snoozeMinutes = min },
                        label = { Text("${min}m", fontSize = 11.sp) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val effectiveSource = if (sourceType == AlarmSourceType.SPECIFIC_SONG && songId.isBlank() && songUri.isBlank()) {
                            AlarmSourceType.ALL_LOCAL
                        } else {
                            sourceType
                        }
                        val testEntry = initial.copy(
                            id = "alarm_quick_test_5s",
                            hour = timePickerState.hour,
                            minute = timePickerState.minute,
                            enabled = true,
                            label = "5s Test • ${label.trim().ifBlank { "Alarm" }}",
                            repeatDays = repeatDays,
                            sourceType = effectiveSource,
                            playlistId = playlistId,
                            playlistTitle = if (effectiveSource == AlarmSourceType.SPECIFIC_SONG) songTitle else playlistTitle,
                            songId = songId,
                            songTitle = songTitle,
                            songArtist = songArtist,
                            songUri = songUri,
                            songArtUrl = songArtUrl,
                            songIsOnline = songIsOnline,
                            randomTrack = randomTrack,
                            fadeInSeconds = fadeInSeconds,
                            snoozeMinutes = snoozeMinutes
                        )
                        MusicAlarmScheduler.scheduleTestInSeconds(context, testEntry, 5)
                        Toast.makeText(context, "Testing this alarm in 5s!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Test 5s", color = accentColor, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.9f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val effectiveSource = if (sourceType == AlarmSourceType.SPECIFIC_SONG && songId.isBlank() && songUri.isBlank()) {
                            AlarmSourceType.ALL_LOCAL
                        } else {
                            sourceType
                        }
                        onSave(
                            initial.copy(
                                hour = timePickerState.hour,
                                minute = timePickerState.minute,
                                label = label.trim().ifBlank { "Morning Music" },
                                repeatDays = repeatDays,
                                sourceType = effectiveSource,
                                playlistId = playlistId,
                                playlistTitle = if (effectiveSource == AlarmSourceType.SPECIFIC_SONG) songTitle else playlistTitle,
                                songId = songId,
                                songTitle = songTitle,
                                songArtist = songArtist,
                                songUri = songUri,
                                songArtUrl = songArtUrl,
                                songIsOnline = songIsOnline,
                                randomTrack = randomTrack,
                                fadeInSeconds = fadeInSeconds,
                                snoozeMinutes = snoozeMinutes
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save Alarm", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showSongPicker) {
        AlarmSongPickerSheet(
            selectedSongId = songId,
            accentColor = accentColor,
            onDismiss = { showSongPicker = false },
            onSelectSong = { picked ->
                songId = picked.songId
                songTitle = picked.title
                songArtist = picked.artist
                songUri = picked.uri
                songArtUrl = picked.artUrl
                songIsOnline = picked.isOnline
                playlistTitle = picked.title
                showSongPicker = false
            }
        )
    }
}

private data class AlarmPickableTrack(
    val songId: String,
    val title: String,
    val artist: String,
    val uri: String,
    val artUrl: String,
    val isOnline: Boolean
)

@Composable
private fun AlarmSongPickerSheet(
    selectedSongId: String,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSelectSong: (AlarmPickableTrack) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Local & History, 1 = Online YouTube Search
    var query by remember { mutableStateOf("") }
    var onlineQuery by remember { mutableStateOf("") }
    var tracks by remember { mutableStateOf<List<AlarmPickableTrack>>(emptyList()) }
    var onlineSavedTracks by remember { mutableStateOf<List<AlarmPickableTrack>>(emptyList()) }
    var onlineResults by remember { mutableStateOf<List<AlarmPickableTrack>>(emptyList()) }
    var onlineSearchError by remember { mutableStateOf<String?>(null) }
    var isSearchingOnline by remember { mutableStateOf(false) }

    fun triggerOnlineSearch(searchTerm: String = onlineQuery) {
        val q = searchTerm.trim()
        if (q.isBlank()) {
            onlineResults = emptyList()
            onlineSearchError = null
            isSearchingOnline = false
            return
        }
        isSearchingOnline = true
        onlineSearchError = null
        scope.launch(Dispatchers.IO) {
            var lastErr: Throwable? = null
            val seenIds = LinkedHashSet<String>()
            val collected = mutableListOf<AlarmPickableTrack>()

            fun addYtItem(item: com.musicplayer.lytrix.innertube.models.YTItem) {
                when (item) {
                    is SongItem -> if (seenIds.add(item.id)) {
                        collected += AlarmPickableTrack(
                            songId = item.id,
                            title = item.title,
                            artist = item.artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" },
                            uri = "https://www.youtube.com/watch?v=${item.id}",
                            artUrl = item.thumbnail,
                            isOnline = true
                        )
                    }
                    is VideoItem -> if (seenIds.add(item.id)) {
                        collected += AlarmPickableTrack(
                            songId = item.id,
                            title = item.title,
                            artist = item.authors?.joinToString(", ") { it.name }.orEmpty().ifBlank { "YouTube" },
                            uri = "https://www.youtube.com/watch?v=${item.id}",
                            artUrl = item.thumbnail,
                            isOnline = true
                        )
                    }
                    else -> Unit
                }
            }

            YouTube.search(q, YouTube.SearchFilter.FILTER_SONG, useAccountContext = false)
                .onSuccess { res -> res.items.forEach(::addYtItem) }
                .onFailure { lastErr = it }

            if (collected.isEmpty()) {
                YouTube.searchSummary(q, useAccountContext = false)
                    .onSuccess { page -> page.summaries.flatMap { it.items }.forEach(::addYtItem) }
                    .onFailure { if (lastErr == null) lastErr = it }
            }

            if (collected.isEmpty()) {
                collected += onlineSavedTracks.filter {
                    it.title.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
                }
            }

            withContext(Dispatchers.Main) {
                if (onlineQuery.trim() == q) {
                    onlineResults = collected
                    onlineSearchError = if (collected.isEmpty() && lastErr != null) {
                        "Search unavailable (${lastErr?.message?.take(60) ?: "network error"})"
                    } else null
                    isSearchingOnline = false
                }
            }
        }
    }

    LaunchedEffect(onlineQuery) {
        val q = onlineQuery.trim()
        if (q.isBlank()) {
            onlineResults = emptyList()
            onlineSearchError = null
            isSearchingOnline = false
        } else if (q.length >= 2) {
            delay(450)
            triggerOnlineSearch(q)
        }
    }

    LaunchedEffect(Unit) {
        val collected = LinkedHashMap<String, AlarmPickableTrack>()
        val onlineSaved = LinkedHashMap<String, AlarmPickableTrack>()
        PlayerViewModel.activeInstance?.songsList?.value?.forEach { local ->
            val key = "L_${local.id}"
            collected[key] = AlarmPickableTrack(
                songId = local.id.toString(),
                title = local.title,
                artist = local.artist,
                uri = local.uriString,
                artUrl = local.albumArtUriString.orEmpty(),
                isOnline = false
            )
        }
        runCatching {
            val likedPrefs = context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
            (likedPrefs.getStringSet("liked_ids", emptySet()) ?: emptySet()).forEach { id ->
                runCatching {
                    val raw = likedPrefs.getString("song_data_$id", null) ?: return@runCatching
                    val obj = org.json.JSONObject(raw)
                    val sId = obj.optString("id", id)
                    val sTitle = obj.optString("name", obj.optString("title", "Unknown"))
                    val track = AlarmPickableTrack(
                        songId = sId,
                        title = sTitle,
                        artist = obj.optString("artist", "YouTube Music"),
                        uri = obj.optString("downloadUrl", "").ifBlank { "https://www.youtube.com/watch?v=$sId" },
                        artUrl = obj.optString("imageUrl", ""),
                        isOnline = !DownloadFileHelper.isSongDownloaded(context, sId, sTitle)
                    )
                    onlineSaved[sId] = track
                    collected.putIfAbsent("O_$sId", track)
                }
            }
        }
        runCatching {
            AppDatabase.getDatabase(context).onlineHistoryDao().getAllOnlineHistory().first().forEach { hist ->
                val isOfflineCached = DownloadFileHelper.isSongDownloaded(context, hist.songId, hist.title)
                val key = "O_${hist.songId}"
                val track = AlarmPickableTrack(
                    songId = hist.songId,
                    title = hist.title,
                    artist = hist.artist,
                    uri = hist.uriString.ifBlank { "https://www.youtube.com/watch?v=${hist.songId}" },
                    artUrl = hist.imageUrl,
                    isOnline = !isOfflineCached
                )
                onlineSaved.putIfAbsent(hist.songId, track)
                if (!collected.containsKey(key)) {
                    collected[key] = track
                }
            }
        }
        tracks = collected.values.toList()
        onlineSavedTracks = onlineSaved.values.toList()
    }

    val filteredLocal = remember(tracks, query) {
        val q = query.trim()
        if (q.isEmpty()) tracks.take(80)
        else tracks.filter {
            it.title.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
        }.take(80)
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Choose Wake-Up Song", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(TablerIcons.X, contentDescription = "Close")
                }
            }

            TabRow(selectedTabIndex = activeTab, containerColor = Color.Transparent) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Device & History", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Search Online", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                )
            }

            if (activeTab == 0) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter local & recent songs...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                AlarmTrackList(
                    items = filteredLocal,
                    selectedSongId = selectedSongId,
                    accentColor = accentColor,
                    emptyMessage = if (tracks.isEmpty()) "No songs available on device/history yet" else "No matching songs",
                    onSelectSong = onSelectSong
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = onlineQuery,
                        onValueChange = { onlineQuery = it },
                        placeholder = { Text("Search any song on YouTube...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { triggerOnlineSearch() }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { triggerOnlineSearch() },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Find")
                    }
                }
                if (isSearchingOnline) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = accentColor)
                    }
                } else {
                    val displayedOnline = if (onlineQuery.isBlank()) onlineSavedTracks else onlineResults
                    AlarmTrackList(
                        items = displayedOnline,
                        selectedSongId = selectedSongId,
                        accentColor = accentColor,
                        emptyMessage = onlineSearchError
                            ?: if (onlineQuery.isBlank()) "Type a song name to search YouTube" else "No online tracks found",
                        onSelectSong = onSelectSong
                    )
                }
            }
        }
    }
}

@Composable
private fun AlarmTrackList(
    items: List<AlarmPickableTrack>,
    selectedSongId: String,
    accentColor: Color,
    emptyMessage: String,
    onSelectSong: (AlarmPickableTrack) -> Unit
) {
    val context = LocalContext.current
    if (items.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxWidth().height(240.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp, max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(items, key = { "${it.isOnline}_${it.songId}_${it.uri}" }) { item ->
                val isSelected = item.songId == selectedSongId && selectedSongId.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectSong(item) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.artUrl.isNotBlank()) {
                            AsyncImage(
                                model = coil.request.ImageRequest.Builder(context)
                                    .data(item.artUrl)
                                    .size(120)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.artist} • ${if (item.isOnline) "Online" else "Local"}",
                                fontSize = 11.sp,
                                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatAlarmTime(hour: Int, minute: Int, use24Hour: Boolean): String {
    if (use24Hour) {
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }
    val amPm = if (hour < 12) "AM" else "PM"
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
}

private fun formatRepeatSummary(alarm: MusicAlarmEntry): String {
    val fadePart = if (alarm.fadeInSeconds > 0) "Fade ${alarm.fadeInSeconds}s" else "Instant"
    val snoozePart = "Snooze ${alarm.snoozeMinutes}m"
    val dayPart = when {
        alarm.repeatDays.isEmpty() -> "Once"
        alarm.repeatDays.size == 7 -> "Every day"
        else -> {
            val names = mapOf(
                Calendar.SUNDAY to "Sun",
                Calendar.MONDAY to "Mon",
                Calendar.TUESDAY to "Tue",
                Calendar.WEDNESDAY to "Wed",
                Calendar.THURSDAY to "Thu",
                Calendar.FRIDAY to "Fri",
                Calendar.SATURDAY to "Sat"
            )
            alarm.repeatDays.sorted().mapNotNull { names[it] }.joinToString(", ")
        }
    }
    return "$dayPart • $fadePart • $snoozePart"
}
