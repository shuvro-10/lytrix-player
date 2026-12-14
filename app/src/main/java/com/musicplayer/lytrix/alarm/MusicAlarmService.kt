package com.musicplayer.lytrix.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.musicplayer.lytrix.MainActivity
import com.musicplayer.lytrix.R
import com.musicplayer.lytrix.constants.AudioQuality
import com.musicplayer.lytrix.db.AppDatabase
import com.musicplayer.lytrix.playback.DownloadFileHelper
import com.musicplayer.lytrix.utils.YTPlayerUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

/**
 * Foreground service that directly plays the selected wake-up song or playlist
 * with USAGE_ALARM audio routing and deterministic offline fallback.
 */
class MusicAlarmService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var playbackJob: Job? = null
    private var fadeJob: Job? = null
    private var watchdogJob: Job? = null
    private var alarmPlayer: ExoPlayer? = null
    private var ringtone: Ringtone? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var activeNotificationId: Int = DEFAULT_NOTIFICATION_ID

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ALARM) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        val alarmId = intent?.getStringExtra(MusicAlarmScheduler.EXTRA_ALARM_ID)
        val alarm = alarmId?.let { MusicAlarmStore.getById(this, it) }
        activeNotificationId = if (alarm != null) {
            MusicAlarmReceiver.notificationIdFor(alarm.id)
        } else {
            DEFAULT_NOTIFICATION_ID
        }

        // Always call startForeground immediately when launched via startForegroundService.
        startForeground(activeNotificationId, buildAlarmNotification(alarm))

        if (alarm == null) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        isRinging = true
        activeAlarmId = alarm.id
        acquireAlarmWakeLock()
        startAlarmPlayback(alarm)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        cleanupPlayback()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startAlarmPlayback(alarm: MusicAlarmEntry) {
        playbackJob?.cancel()
        fadeJob?.cancel()
        watchdogJob?.cancel()
        stopRingtone()
        releaseExoPlayer()

        playbackJob = serviceScope.launch {
            val resolvedQueue = withContext(Dispatchers.IO) {
                resolvePlayableQueue(alarm)
            }
            if (!isActive) return@launch

            if (resolvedQueue.isEmpty()) {
                startFallbackRingtone()
                return@launch
            }

            playQueueOnAlarmStream(
                items = resolvedQueue,
                fadeInSeconds = alarm.fadeInSeconds,
                hasRemoteStream = resolvedQueue.any { it.isRemote },
            )
        }
    }

    private data class ResolvedAlarmTrack(
        val uri: Uri,
        val isRemote: Boolean = false,
    )

    private suspend fun resolvePlayableQueue(alarm: MusicAlarmEntry): List<ResolvedAlarmTrack> {
        val onlineAvailable = isNetworkAvailable()

        // 1. Specific Song
        if (alarm.sourceType == AlarmSourceType.SPECIFIC_SONG &&
            (alarm.songId.isNotBlank() || alarm.songUri.isNotBlank())
        ) {
            if (alarm.songIsOnline) {
                val ytId = extractYouTubeId(alarm.songUri) ?: alarm.songId
                val offlineFile = DownloadFileHelper.resolveAudioFile(this, ytId, alarm.songTitle)
                if (offlineFile != null && offlineFile.exists()) {
                    return listOf(ResolvedAlarmTrack(Uri.fromFile(offlineFile), isRemote = false))
                }
                if (!onlineAvailable) {
                    return emptyList()
                }
                val isDirectHttp = alarm.songUri.startsWith("http") &&
                    !alarm.songUri.contains("youtube.com", ignoreCase = true) &&
                    !alarm.songUri.contains("youtu.be", ignoreCase = true)
                if (isDirectHttp) {
                    return listOf(ResolvedAlarmTrack(Uri.parse(alarm.songUri), isRemote = true))
                }
                val ytStream = resolveYouTubeTrack(ytId)
                return if (ytStream != null) listOf(ytStream) else emptyList()
            } else {
                val matchedLocal = findLocalSongUri(alarm.songId, alarm.songUri)
                if (matchedLocal != null) {
                    return listOf(ResolvedAlarmTrack(matchedLocal, isRemote = false))
                }
            }
        }

        // 2. Online Playlist (prefers downloaded offline tracks if offline)
        if (alarm.sourceType == AlarmSourceType.ONLINE_PLAYLIST && alarm.playlistId.isNotBlank()) {
            val sp = getSharedPreferences("online_pl_${alarm.playlistId}", MODE_PRIVATE)
            val entries = sp.all.values.mapNotNull { raw ->
                runCatching {
                    val o = JSONObject(raw.toString())
                    Triple(
                        o.optString("id"),
                        o.optString("name", o.optString("title", "")),
                        o.optString("downloadUrl", ""),
                    )
                }.getOrNull()
            }.let { if (alarm.randomTrack) it.shuffled() else it }

            val offlineTracks = entries.mapNotNull { (id, title, _) ->
                DownloadFileHelper.resolveAudioFile(this, id, title)?.let {
                    ResolvedAlarmTrack(Uri.fromFile(it), isRemote = false)
                }
            }
            if (!onlineAvailable) {
                return offlineTracks
            }
            for ((id, title, directUrl) in entries.take(3)) {
                DownloadFileHelper.resolveAudioFile(this, id, title)?.let {
                    return listOf(ResolvedAlarmTrack(Uri.fromFile(it), isRemote = false))
                }
                if (directUrl.startsWith("http") && !directUrl.contains("youtube", ignoreCase = true)) {
                    return listOf(ResolvedAlarmTrack(Uri.parse(directUrl), isRemote = true))
                }
                val ytStream = resolveYouTubeTrack(id)
                if (ytStream != null) {
                    return listOf(ytStream)
                }
            }
            return offlineTracks
        }

        // 3. Liked & Recently Played (mixes local + downloaded online + online stream if connected)
        if (alarm.sourceType == AlarmSourceType.LIKED || alarm.sourceType == AlarmSourceType.RECENT) {
            val mixed = resolveLikedOrRecentTracks(alarm, onlineAvailable)
            if (mixed.isNotEmpty()) return mixed
        }

        // 4. Local sources (ALL_LOCAL, LOCAL_PLAYLIST, or fallback if liked/recent empty)
        val localUris = resolveLocalCollectionUris(alarm)
        if (localUris.isEmpty()) return emptyList()
        val ordered = if (alarm.randomTrack) localUris.shuffled() else localUris
        return ordered.take(25).map { ResolvedAlarmTrack(it, isRemote = false) }
    }

    private suspend fun resolveLikedOrRecentTracks(
        alarm: MusicAlarmEntry,
        onlineAvailable: Boolean,
    ): List<ResolvedAlarmTrack> {
        val db = AppDatabase.getDatabase(this)
        val results = mutableListOf<ResolvedAlarmTrack>()
        val candidates = mutableListOf<Triple<String, String, String>>() // id, title, directUrl

        if (alarm.sourceType == AlarmSourceType.LIKED) {
            val favIds = runCatching { db.songMetadataDao().getAllFavoriteSongIds().first() }.getOrDefault(emptyList())
            val localOrdered = if (alarm.randomTrack) favIds.shuffled() else favIds
            localOrdered.filter { it > 0 }.take(20).forEach { id ->
                results += ResolvedAlarmTrack(
                    ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                    isRemote = false,
                )
            }
            val likedPrefs = getSharedPreferences("online_liked_songs", MODE_PRIVATE)
            (likedPrefs.getStringSet("liked_ids", emptySet()) ?: emptySet()).forEach { id ->
                runCatching {
                    val raw = likedPrefs.getString("song_data_$id", null) ?: return@runCatching
                    val obj = JSONObject(raw)
                    candidates += Triple(
                        obj.optString("id", id),
                        obj.optString("name", obj.optString("title", "")),
                        obj.optString("downloadUrl", ""),
                    )
                }
            }
        } else {
            val localHist = runCatching { db.audioHistoryDao().getAllAudioHistory() }.getOrDefault(emptyList())
            val orderedLocal = if (alarm.randomTrack) localHist.shuffled() else localHist
            orderedLocal.distinctBy { it.songId }.take(20).forEach { entry ->
                if (entry.songId > 0L) {
                    results += ResolvedAlarmTrack(
                        ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, entry.songId),
                        isRemote = false,
                    )
                }
            }
            val onlineHist = runCatching { db.onlineHistoryDao().getAllOnlineHistory().first() }.getOrDefault(emptyList())
            onlineHist.forEach { entry ->
                candidates += Triple(entry.songId, entry.title, entry.uriString)
            }
        }

        val orderedOnline = if (alarm.randomTrack) candidates.shuffled() else candidates
        orderedOnline.forEach { (id, title, _) ->
            DownloadFileHelper.resolveAudioFile(this, id, title)?.let { file ->
                results += ResolvedAlarmTrack(Uri.fromFile(file), isRemote = false)
            }
        }

        if (onlineAvailable) {
            for ((id, title, directUrl) in orderedOnline.take(4)) {
                if (DownloadFileHelper.resolveAudioFile(this, id, title) != null) continue
                if (directUrl.startsWith("http") && !directUrl.contains("youtube", ignoreCase = true) && !directUrl.contains("youtu.be", ignoreCase = true)) {
                    results += ResolvedAlarmTrack(Uri.parse(directUrl), isRemote = true)
                    break
                }
                val ytStream = resolveYouTubeTrack(id)
                if (ytStream != null) {
                    results += ytStream
                    break
                }
            }
        }

        return if (alarm.randomTrack && results.size > 1) results.shuffled() else results
    }

    private suspend fun resolveYouTubeTrack(videoId: String): ResolvedAlarmTrack? {
        if (videoId.isBlank()) return null
        val connMgr = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
        com.musicplayer.lytrix.utils.InnerTubeXPlayer.initialize(applicationContext)
        com.musicplayer.lytrix.utils.cipher.CipherDeobfuscator.initialize(applicationContext)
        val playbackData = withTimeoutOrNull(8_000L) {
            com.musicplayer.lytrix.utils.InnerTubeXPlayer.playerResponseForPlayback(
                videoId = videoId,
                playlistId = null,
                audioQuality = AudioQuality.AUTO,
                connectivityManager = connMgr,
            ).getOrNull()?.streamUrl ?: YTPlayerUtils.playerResponseForPlayback(
                videoId = videoId,
                playlistId = null,
                audioQuality = AudioQuality.AUTO,
                connectivityManager = connMgr,
            ).getOrNull()?.streamUrl
        } ?: return null

        if (!playbackData.startsWith("http")) return null
        return ResolvedAlarmTrack(Uri.parse(playbackData), isRemote = true)
    }

    private suspend fun resolveLocalCollectionUris(alarm: MusicAlarmEntry): List<Uri> {
        val db = AppDatabase.getDatabase(this)
        val allStoreUris = queryMediaStoreAudioUris()
        if (alarm.sourceType == AlarmSourceType.LOCAL_PLAYLIST) {
            val plId = alarm.playlistId.toLongOrNull()
            if (plId != null) {
                val ids = runCatching {
                    db.playlistDao().getPlaylistCrossRefs(plId).first().map { it.songId }
                }.getOrDefault(emptyList())
                val resolved = ids.map {
                    ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it)
                }
                if (resolved.isNotEmpty()) return resolved
            }
        }
        if (alarm.sourceType == AlarmSourceType.LIKED) {
            val favIds = runCatching {
                db.songMetadataDao().getAllFavoriteSongIds().first()
            }.getOrDefault(emptyList())
            val resolved = favIds.filter { it > 0 }.map {
                ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it)
            }
            if (resolved.isNotEmpty()) return resolved
        }
        return allStoreUris
    }

    private fun findLocalSongUri(songId: String, songUri: String): Uri? {
        if (songUri.isNotBlank()) {
            val parsed = Uri.parse(songUri)
            if (parsed.scheme == "file" || parsed.scheme == "content") {
                return parsed
            }
        }
        val numericId = songId.toLongOrNull()
        if (numericId != null && numericId > 0L) {
            return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, numericId)
        }
        return queryMediaStoreAudioUris().firstOrNull()
    }

    private fun queryMediaStoreAudioUris(): List<Uri> {
        val uris = mutableListOf<Uri>()
        runCatching {
            val projection = arrayOf(MediaStore.Audio.Media._ID)
            contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                while (cursor.moveToNext() && uris.size < 40) {
                    val id = cursor.getLong(idCol)
                    uris += ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                }
            }
        }
        return uris
    }

    @OptIn(UnstableApi::class)
    private fun playQueueOnAlarmStream(
        items: List<ResolvedAlarmTrack>,
        fadeInSeconds: Int,
        hasRemoteStream: Boolean,
    ) {
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_ALARM)
            .setContentType(C.CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(attrs, true)
            .build()

        alarmPlayer = player
        player.repeatMode = Player.REPEAT_MODE_ALL
        player.volume = if (fadeInSeconds > 0) 0.05f else 1.0f

        val mediaItems = items.map { track ->
            MediaItem.Builder()
                .setUri(track.uri)
                .build()
        }

        var reachedReady = false
        var failedItemCount = 0
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    reachedReady = true
                    watchdogJob?.cancel()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                failedItemCount++
                if (failedItemCount < items.size && player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                    return
                }
                watchdogJob?.cancel()
                releaseExoPlayer()
                startFallbackRingtone()
            }
        })

        player.setMediaItems(mediaItems)
        player.prepare()
        player.play()

        startFadeIn(player, fadeInSeconds)

        if (hasRemoteStream) {
            watchdogJob = serviceScope.launch {
                delay(8_000L)
                if (!reachedReady && isActive) {
                    releaseExoPlayer()
                    startFallbackRingtone()
                }
            }
        }
    }

    private fun startFadeIn(player: ExoPlayer, fadeInSeconds: Int) {
        fadeJob?.cancel()
        if (fadeInSeconds <= 0) {
            player.volume = 1.0f
            return
        }
        fadeJob = serviceScope.launch {
            val steps = (fadeInSeconds * 4).coerceAtLeast(1)
            val delayMs = (fadeInSeconds * 1000L) / steps
            for (step in 1..steps) {
                val vol = 0.05f + 0.95f * (step.toFloat() / steps.toFloat())
                runCatching { player.volume = vol.coerceIn(0.05f, 1.0f) }
                delay(delayMs)
            }
            runCatching { player.volume = 1.0f }
        }
    }

    private fun startFallbackRingtone() {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val rt = RingtoneManager.getRingtone(applicationContext, uri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && rt != null) {
                rt.audioAttributes = PlatformAudioAttributes.Builder()
                    .setUsage(PlatformAudioAttributes.USAGE_ALARM)
                    .setContentType(PlatformAudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                rt.isLooping = true
            }
            ringtone?.stop()
            ringtone = rt
            rt?.play()
        }
    }

    private fun stopRingtone() {
        runCatching {
            ringtone?.stop()
            ringtone = null
        }
    }

    private fun releaseExoPlayer() {
        runCatching {
            alarmPlayer?.stop()
            alarmPlayer?.release()
            alarmPlayer = null
        }
    }

    private fun stopAlarmAndSelf() {
        cleanupPlayback()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun cleanupPlayback() {
        isRinging = false
        activeAlarmId = null
        playbackJob?.cancel()
        fadeJob?.cancel()
        watchdogJob?.cancel()
        stopRingtone()
        releaseExoPlayer()
        releaseWakeLock()
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun extractYouTubeId(uri: String): String? {
        if (uri.isBlank()) return null
        val parsed = runCatching { Uri.parse(uri) }.getOrNull() ?: return null
        return when {
            parsed.host?.contains("youtu.be") == true -> parsed.lastPathSegment?.takeIf { it.isNotBlank() }
            parsed.host?.contains("youtube.com") == true -> parsed.getQueryParameter("v")?.takeIf { it.isNotBlank() }
            else -> null
        }
    }

    private fun acquireAlarmWakeLock() {
        runCatching {
            val pm = getSystemService(POWER_SERVICE) as? PowerManager ?: return
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lytrix:MusicAlarmServiceWakeLock")
                    .apply { setReferenceCounted(false) }
            }
            if (wakeLock?.isHeld != true) {
                wakeLock?.acquire(10 * 60_000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
            wakeLock = null
        }
    }

    private fun buildAlarmNotification(alarm: MusicAlarmEntry?): Notification {
        val id = alarm?.id ?: "default"
        val openIntent = Intent(this, MainActivity::class.java).apply {
            action = MusicAlarmScheduler.ACTION_OPEN_ALARM_PLAY
            putExtra(MusicAlarmScheduler.EXTRA_ALARM_ID, id)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val openPi = PendingIntent.getActivity(
            this,
            MusicAlarmScheduler.requestCodeFor(id) + 11,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(this, MusicAlarmReceiver::class.java).apply {
            action = MusicAlarmScheduler.ACTION_ALARM_SNOOZE
            putExtra(MusicAlarmScheduler.EXTRA_ALARM_ID, id)
        }
        val snoozePi = PendingIntent.getBroadcast(
            this,
            MusicAlarmScheduler.requestCodeFor(id) + 12,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(this, MusicAlarmReceiver::class.java).apply {
            action = MusicAlarmScheduler.ACTION_ALARM_DISMISS
            putExtra(MusicAlarmScheduler.EXTRA_ALARM_ID, id)
        }
        val dismissPi = PendingIntent.getBroadcast(
            this,
            MusicAlarmScheduler.requestCodeFor(id) + 13,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val timeText = alarm?.let { String.format("%02d:%02d", it.hour, it.minute) } ?: "Now"
        val sourceText = if (alarm?.sourceType == AlarmSourceType.SPECIFIC_SONG && alarm.songTitle.isNotBlank()) {
            alarm.songTitle
        } else {
            alarm?.playlistTitle?.ifBlank { alarm.sourceType.displayName } ?: "Music Alarm"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_lytrix)
            .setContentTitle("${alarm?.label?.ifBlank { "Music Alarm" } ?: "Music Alarm"} • $timeText")
            .setContentText("Playing $sourceText")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openPi)
            .setFullScreenIntent(openPi, true)
            .addAction(0, "Snooze ${alarm?.snoozeMinutes ?: 10}m", snoozePi)
            .addAction(0, "Dismiss", dismissPi)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Music Alarm Clock",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Plays your chosen wake-up song or playlist at alarm time"
                setSound(null, null)
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        const val ACTION_START_ALARM = "com.musicplayer.lytrix.alarm.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.musicplayer.lytrix.alarm.ACTION_STOP_ALARM"
        private const val CHANNEL_ID = "lytrix_music_alarm_channel"
        private const val DEFAULT_NOTIFICATION_ID = 42_001

        @Volatile
        var isRinging: Boolean = false
            private set

        @Volatile
        var activeAlarmId: String? = null
            private set

        fun stop(context: Context) {
            isRinging = false
            activeAlarmId = null
            runCatching {
                context.stopService(Intent(context, MusicAlarmService::class.java))
            }
        }
    }
}
