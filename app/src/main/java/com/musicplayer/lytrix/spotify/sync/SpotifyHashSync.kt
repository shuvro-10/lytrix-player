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

/**
 * Synchronizes Spotify GraphQL hashes from remote GitHub Pages registry
 * to ensure persistent query hashes remain up-to-date automatically.
 */
object SpotifyHashSync {
    private const val REMOTE_URL = "https://francescograzioso.github.io/Meld/spotify-gql-hashes-v2.json"
    private const val PREFS_NAME = "spotify_gql_hashes_v2"
    private const val CACHED_JSON_KEY = "cached_json"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Volatile
    private var cachedLoaded: Boolean = false

    fun ensureCachedLoaded(context: Context) {
        if (cachedLoaded) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cachedJson = prefs.getString(CACHED_JSON_KEY, null)
        if (!cachedJson.isNullOrBlank()) {
            parseAndApply(cachedJson, SpotifyHashProvider.HashSource.CACHED)
        }
        cachedLoaded = true
    }

    suspend fun sync(context: Context) = withContext(Dispatchers.IO) {
        try {
            ensureCachedLoaded(context)

            // Fetch remote registry without blocking caller startups if cached hashes already work
            val connection = URL(REMOTE_URL).openConnection() as HttpURLConnection
            connection.connectTimeout = 6_000
            connection.readTimeout = 6_000
            connection.requestMethod = "GET"
            if (connection.responseCode in 200..299) {
                val remoteJson = connection.inputStream.bufferedReader().use { it.readText() }
                if (remoteJson.isNotBlank()) {
                    parseAndApply(remoteJson, SpotifyHashProvider.HashSource.REMOTE)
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

    private fun parseAndApply(jsonString: String, source: SpotifyHashProvider.HashSource) {
        try {
            val root = json.parseToJsonElement(jsonString).jsonObject
            val ops = root["operations"]?.jsonObject ?: return
            val parsed = mutableMapOf<String, SpotifyHashProvider.GqlHashEntry>()
            ops.forEach { (opName, elem) ->
                val opObj = elem as? JsonObject ?: return@forEach
                val status = opObj["status"]?.jsonPrimitive?.content
                if (status == "not_in_bundle") return@forEach
                val hash = opObj["hash"]?.jsonPrimitive?.content ?: return@forEach
                val prev = opObj["previous_hash"]?.jsonPrimitive?.content
                parsed[opName] = SpotifyHashProvider.GqlHashEntry(
                    hash = hash,
                    previousHash = prev,
                    source = source
                )
            }
            if (parsed.isNotEmpty()) {
                SpotifyHashProvider.updateHashes(parsed, source)
            }
        } catch (e: Exception) {
            Timber.w(e, "SpotifyHashSync: parse error")
        }
    }
}
