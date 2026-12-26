package com.musicplayer.lytrix.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.musicplayer.lytrix.innertube.YouTube
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber

enum class YtmOutboxOpType {
    LIKE_SONG,
    UNLIKE_SONG,
    SAVE_COLLECTION,
    UNSAVE_COLLECTION,
    SUBSCRIBE_ARTIST,
    UNSUBSCRIBE_ARTIST,
    ADD_TO_PLAYLIST,
    REMOVE_FROM_PLAYLIST,
    RENAME_PLAYLIST,
    DELETE_PLAYLIST,
}

data class YtmOutboxEntry(
    val id: String,
    val accountKey: String,
    val type: YtmOutboxOpType,
    val targetId: String,
    val secondaryId: String = "",
    val extraText: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val attempts: Int = 0,
)

/**
 * Persistent account-scoped offline outbox for YouTube Music mutations.
 * Modeled on Meld's PendingPlaylistAdds + SongLikeState pending votes.
 */
object YtmOutbox {
    private const val PREFS_NAME = "ytm_outbox_prefs"
    private const val KEY_QUEUE_JSON = "pending_ops_json"
    private const val MAX_ATTEMPTS = 5
    private const val MIN_OP_DELAY_MS = 250L

    private val queueLock = Any()
    private val flushMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var networkCallbackRegistered = false

    fun enqueue(
        context: Context,
        accountKey: String,
        type: YtmOutboxOpType,
        targetId: String,
        secondaryId: String = "",
        extraText: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ) {
        if (accountKey.isBlank() || accountKey.startsWith("signed-out|") || targetId.isBlank()) return
        val appCtx = context.applicationContext
        synchronized(queueLock) {
            val entries = readLocked(appCtx).filterNot { it.isSupersededBy(accountKey, type, targetId, secondaryId) }.toMutableList()
            entries += YtmOutboxEntry(
                id = "$accountKey:${type.name}:$targetId:$secondaryId:$nowMs",
                accountKey = accountKey,
                type = type,
                targetId = targetId,
                secondaryId = secondaryId,
                extraText = extraText,
                createdAtMs = nowMs,
            )
            writeLocked(appCtx, entries)
        }
        ensureNetworkRecoveryCallback(appCtx)
    }

    fun pendingCount(context: Context, accountKey: String? = null): Int {
        synchronized(queueLock) {
            val entries = readLocked(context.applicationContext)
            return if (accountKey == null) entries.size else entries.count { it.accountKey == accountKey }
        }
    }

    fun pendingEntries(context: Context, accountKey: String? = null): List<YtmOutboxEntry> {
        synchronized(queueLock) {
            val entries = readLocked(context.applicationContext)
            return if (accountKey == null) entries else entries.filter { it.accountKey == accountKey }
        }
    }

    fun clearForAccount(context: Context, accountKey: String? = null) {
        synchronized(queueLock) {
            val appCtx = context.applicationContext
            if (accountKey == null) {
                writeLocked(appCtx, emptyList())
            } else {
                writeLocked(appCtx, readLocked(appCtx).filterNot { it.accountKey == accountKey })
            }
        }
    }

    suspend fun flush(
        context: Context,
        expectedAccountKey: String,
        isOnline: () -> Boolean = { isDeviceOnline(context) },
        hasSession: () -> Boolean = { YouTube.hasLoginCookie() },
        executor: suspend (YtmOutboxEntry) -> Result<Unit> = ::executeDefault,
    ): Int {
        if (expectedAccountKey.isBlank() || expectedAccountKey.startsWith("signed-out|")) return 0
        if (!hasSession() || !isOnline()) return 0

        val appCtx = context.applicationContext
        return flushMutex.withLock {
            var completed = 0
            while (hasSession() && isOnline()) {
                val nextEntry = synchronized(queueLock) {
                    readLocked(appCtx).firstOrNull { it.accountKey == expectedAccountKey }
                } ?: break

                val result = executor(nextEntry)
                if (result.isSuccess) {
                    synchronized(queueLock) {
                        writeLocked(appCtx, readLocked(appCtx).filterNot { it.id == nextEntry.id })
                    }
                    completed++
                    delay(MIN_OP_DELAY_MS)
                } else {
                    val error = result.exceptionOrNull()
                    if (error != null && YtmSyncState.isSessionExpiredError(error, hasSession())) {
                        YtmSyncState.notifySessionExpired()
                        break
                    }
                    if (error != null && YtmSyncState.isTransportError(error)) {
                        Timber.w(error, "YtmOutbox: transient failure on ${nextEntry.type}, pausing flush")
                        ensureNetworkRecoveryCallback(appCtx)
                        break
                    }
                    val nextAttempt = nextEntry.attempts + 1
                    val dropPermanent = error != null && YtmSyncState.isPermanentClientError(error) || nextAttempt >= MAX_ATTEMPTS
                    synchronized(queueLock) {
                        val updated = if (dropPermanent) {
                            Timber.w(error, "YtmOutbox: dropping ${nextEntry.type} (${nextEntry.targetId}) after $nextAttempt attempts")
                            readLocked(appCtx).filterNot { it.id == nextEntry.id }
                        } else {
                            readLocked(appCtx).map {
                                if (it.id == nextEntry.id) it.copy(attempts = nextAttempt) else it
                            }
                        }
                        writeLocked(appCtx, updated)
                    }
                    if (!dropPermanent) break
                }
            }
            completed
        }
    }

    private suspend fun executeDefault(entry: YtmOutboxEntry): Result<Unit> =
        when (entry.type) {
            YtmOutboxOpType.LIKE_SONG -> YouTube.likeVideo(entry.targetId, like = true)
            YtmOutboxOpType.UNLIKE_SONG -> YouTube.likeVideo(entry.targetId, like = false)
            YtmOutboxOpType.SAVE_COLLECTION -> YouTube.likePlaylist(entry.targetId, like = true)
            YtmOutboxOpType.UNSAVE_COLLECTION -> YouTube.likePlaylist(entry.targetId, like = false)
            YtmOutboxOpType.SUBSCRIBE_ARTIST -> YouTube.subscribeChannel(entry.targetId, subscribe = true)
            YtmOutboxOpType.UNSUBSCRIBE_ARTIST -> YouTube.subscribeChannel(entry.targetId, subscribe = false)
            YtmOutboxOpType.ADD_TO_PLAYLIST -> YouTube.addToPlaylist(entry.targetId, entry.secondaryId).map { Unit }
            YtmOutboxOpType.REMOVE_FROM_PLAYLIST -> YouTube.removeFromPlaylist(entry.targetId, entry.secondaryId, entry.extraText).map { Unit }
            YtmOutboxOpType.RENAME_PLAYLIST -> YouTube.renamePlaylist(entry.targetId, entry.extraText).map { Unit }
            YtmOutboxOpType.DELETE_PLAYLIST -> YouTube.deletePlaylist(entry.targetId).map { Unit }
        }

    private fun YtmOutboxEntry.isSupersededBy(
        newAccountKey: String,
        newType: YtmOutboxOpType,
        newTargetId: String,
        newSecondaryId: String,
    ): Boolean {
        if (accountKey != newAccountKey || targetId != newTargetId) return false
        return when (newType) {
            YtmOutboxOpType.LIKE_SONG, YtmOutboxOpType.UNLIKE_SONG ->
                type == YtmOutboxOpType.LIKE_SONG || type == YtmOutboxOpType.UNLIKE_SONG
            YtmOutboxOpType.SAVE_COLLECTION, YtmOutboxOpType.UNSAVE_COLLECTION ->
                type == YtmOutboxOpType.SAVE_COLLECTION || type == YtmOutboxOpType.UNSAVE_COLLECTION
            YtmOutboxOpType.SUBSCRIBE_ARTIST, YtmOutboxOpType.UNSUBSCRIBE_ARTIST ->
                type == YtmOutboxOpType.SUBSCRIBE_ARTIST || type == YtmOutboxOpType.UNSUBSCRIBE_ARTIST
            YtmOutboxOpType.ADD_TO_PLAYLIST, YtmOutboxOpType.REMOVE_FROM_PLAYLIST ->
                (type == YtmOutboxOpType.ADD_TO_PLAYLIST || type == YtmOutboxOpType.REMOVE_FROM_PLAYLIST) &&
                    secondaryId == newSecondaryId
            YtmOutboxOpType.RENAME_PLAYLIST ->
                type == YtmOutboxOpType.RENAME_PLAYLIST
            YtmOutboxOpType.DELETE_PLAYLIST ->
                type in setOf(
                    YtmOutboxOpType.DELETE_PLAYLIST,
                    YtmOutboxOpType.RENAME_PLAYLIST,
                    YtmOutboxOpType.ADD_TO_PLAYLIST,
                    YtmOutboxOpType.REMOVE_FROM_PLAYLIST,
                    YtmOutboxOpType.SAVE_COLLECTION,
                    YtmOutboxOpType.UNSAVE_COLLECTION,
                )
        }
    }

    private fun readLocked(context: Context): List<YtmOutboxEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_QUEUE_JSON, null)
            .orEmpty()
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val opType = runCatching { YtmOutboxOpType.valueOf(obj.optString("type")) }.getOrNull() ?: continue
                    val targetId = obj.optString("targetId")
                    val accountKey = obj.optString("accountKey")
                    if (targetId.isBlank() || accountKey.isBlank()) continue
                    add(
                        YtmOutboxEntry(
                            id = obj.optString("id"),
                            accountKey = accountKey,
                            type = opType,
                            targetId = targetId,
                            secondaryId = obj.optString("secondaryId"),
                            extraText = obj.optString("extraText"),
                            createdAtMs = obj.optLong("createdAtMs", 0L),
                            attempts = obj.optInt("attempts", 0),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeLocked(context: Context, entries: List<YtmOutboxEntry>) {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("accountKey", entry.accountKey)
                    put("type", entry.type.name)
                    put("targetId", entry.targetId)
                    put("secondaryId", entry.secondaryId)
                    put("extraText", entry.extraText)
                    put("createdAtMs", entry.createdAtMs)
                    put("attempts", entry.attempts)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUEUE_JSON, arr.toString())
            .commit()
    }

    private fun ensureNetworkRecoveryCallback(context: Context) {
        if (networkCallbackRegistered) return
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            cm.registerNetworkCallback(
                request,
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        scope.launch {
                            val pref = com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager(context)
                            val ytmEnabled = runCatching { pref.ytmSync.first() }.getOrDefault(false)
                            if (!ytmEnabled) return@launch
                            val accountKey = pref.currentAccountKey()
                            flush(context, accountKey)
                        }
                    }
                },
            )
            networkCallbackRegistered = true
        }
    }

    private fun isDeviceOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
