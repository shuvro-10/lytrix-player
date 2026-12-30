package com.musicplayer.lytrix.spotify.sync

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

/**
 * Synchronizes Spotify GraphQL hashes from Meld's remote GitHub Pages registry.
 * Guards against stale cached/remote registries older than bundled defaults and
 * validates 64-char hex hashes (ported from Meld v1.1.0 SpotifyHashRegistry).
 */
object SpotifyHashSync {
    private const val REMOTE_URL = "https://francescograzioso.github.io/Meld/spotify-gql-hashes-v2.json"
    private const val PREFS_NAME = "spotify_gql_hashes_v2"
    private const val CACHED_JSON_KEY = "cached_json"
    private const val REFRESH_INTERVAL_MS = 10 * 60_000L

    private val HASH_REGEX = Regex("[0-9a-f]{64}")
    private val BUNDLED_UPDATED_MS: Long = parseIsoMillis(SpotifyHashProvider.BUNDLED_LAST_UPDATED_ISO) ?: 0L
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Volatile
    private var cachedLoaded: Boolean = false

    @Volatile
    private var activeUpdatedMs: Long = BUNDLED_UPDATED_MS

    @Volatile
    private var lastRemoteAttemptMs: Long = 0L

    fun ensureCachedLoaded(context: Context) {
        if (cachedLoaded) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cachedJson = prefs.getString(CACHED_JSON_KEY, null)
        if (!cachedJson.isNullOrBlank()) {
            parseAndApply(cachedJson, SpotifyHashProvider.HashSource.CACHED)
        }
        cachedLoaded = true
    }

    suspend fun sync(context: Context, force: Boolean = false) = withContext(Dispatchers.IO) {
        try {
            ensureCachedLoaded(context)
            val now = System.currentTimeMillis()
            if (!force && now - lastRemoteAttemptMs < REFRESH_INTERVAL_MS) return@withContext
            lastRemoteAttemptMs = now

            val connection = URL(REMOTE_URL).openConnection() as HttpURLConnection
            connection.connectTimeout = 6_000
            connection.readTimeout = 6_000
            connection.requestMethod = "GET"
            if (connection.responseCode in 200..299) {
                val remoteJson = connection.inputStream.bufferedReader().use { it.readText() }
                if (remoteJson.isNotBlank() && parseAndApply(remoteJson, SpotifyHashProvider.HashSource.REMOTE)) {
                    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    prefs.edit().putString(CACHED_JSON_KEY, remoteJson).apply()
                    cachedLoaded = true
                    Timber.d("SpotifyHashSync: successfully updated remote hashes")
                }
            }
            connection.disconnect()
        } catch (e: Exception) {
            Timber.w(e, "SpotifyHashSync: sync failed, using hardcoded/cached hashes: ${e.message}")
        }
    }

    internal fun parseAndApply(jsonString: String, source: SpotifyHashProvider.HashSource): Boolean {
        return try {
            val root = json.parseToJsonElement(jsonString).jsonObject
            val updatedIso = root["last_updated"]?.jsonPrimitive?.content
            val updatedMs = parseIsoMillis(updatedIso) ?: 0L
            // Reject stale cached/remote registries older than what is already active or bundled
            if (updatedMs < activeUpdatedMs || updatedMs < BUNDLED_UPDATED_MS) {
                Timber.d("SpotifyHashSync: ignoring stale $source registry ($updatedIso)")
                return false
            }
            val ops = root["operations"]?.jsonObject ?: return false
            val parsed = mutableMapOf<String, SpotifyHashProvider.GqlHashEntry>()
            ops.forEach { (opName, elem) ->
                val opObj = elem as? JsonObject ?: return@forEach
                val status = opObj["status"]?.jsonPrimitive?.content
                if (status == "not_in_bundle") return@forEach
                val hash = opObj["hash"]?.jsonPrimitive?.content?.takeIf { HASH_REGEX.matches(it) } ?: return@forEach
                val prev = opObj["previous_hash"]?.jsonPrimitive?.content?.takeIf { HASH_REGEX.matches(it) }
                parsed[opName] = SpotifyHashProvider.GqlHashEntry(
                    hash = hash,
                    previousHash = prev,
                    source = source,
                )
            }
            if (parsed.isNotEmpty()) {
                SpotifyHashProvider.updateHashes(parsed, source)
                activeUpdatedMs = updatedMs
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Timber.w(e, "SpotifyHashSync: parse error")
            false
        }
    }

    internal fun parseIsoMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        return runCatching { Instant.parse(iso.trim()).toEpochMilli() }.getOrNull()
    }
}
