package com.musicplayer.lytrix.spotify

import android.content.Context
import android.util.Log
import java.net.URLEncoder
import com.musicplayer.lytrix.model.JioSaavnSong
import com.musicplayer.lytrix.spotify.sync.SpotifyHashProvider
import com.musicplayer.lytrix.spotify.sync.SpotifyHashSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timber.log.Timber
import java.net.HttpURLConnection
import java.net.URL
import java.util.TimeZone

data class SpotifyPlaylistItem(
    val id: String,
    val name: String,
    val coverUrl: String,
    val songCount: Int,
    val source: String = "Spotify"
)

enum class SpotifyCardType { TRACK, ALBUM, ARTIST, PLAYLIST }

data class SpotifyCatalogCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String,
    val type: SpotifyCardType,
    val song: JioSaavnSong? = null,
)

data class SpotifyHomeShelf(
    val id: String,
    val title: String,
    val isCompactGrid: Boolean = false,
    val items: List<SpotifyCatalogCard>,
)

data class SpotifySearchCatalog(
    val tracks: List<JioSaavnSong> = emptyList(),
    val albums: List<SpotifyCatalogCard> = emptyList(),
    val artists: List<SpotifyCatalogCard> = emptyList(),
    val playlists: List<SpotifyCatalogCard> = emptyList(),
) {
    val isEmpty: Boolean
        get() = tracks.isEmpty() && albums.isEmpty() && artists.isEmpty() && playlists.isEmpty()
}

data class SpotifyArtistOverview(
    val id: String,
    val name: String,
    val imageUrl: String = "",
    val headerImageUrl: String = "",
    val topTracks: List<JioSaavnSong> = emptyList(),
    val albums: List<SpotifyCatalogCard> = emptyList(),
    val singles: List<SpotifyCatalogCard> = emptyList(),
    val compilations: List<SpotifyCatalogCard> = emptyList(),
    val appearsOn: List<SpotifyCatalogCard> = emptyList(),
    val playlists: List<SpotifyCatalogCard> = emptyList(),
    val featuredOn: List<SpotifyCatalogCard> = emptyList(),
    val relatedArtists: List<SpotifyCatalogCard> = emptyList(),
    val biography: String = "",
    val monthlyListeners: Long = 0L,
    val errorMessage: String? = null,
)

data class SpotifyCollectionDetailsResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String,
    val description: String = "",
    val isAlbum: Boolean = false,
    val canEditItems: Boolean = false,
    val canEditDetails: Boolean = false,
    val canDelete: Boolean = false,
    val totalCount: Int = 0,
    val tracks: List<JioSaavnSong> = emptyList(),
    val trackUids: Map<String, String> = emptyMap(),
    val unplayableTrackIds: Set<String> = emptySet(),
    val errorMessage: String? = null,
)

object SpotifyRepository {
    private const val GQL_URL = "https://api-partner.spotify.com/pathfinder/v2/query"
    private const val LIKED_PREFS_NAME = "spotify_liked_songs_cache"
    private const val TRACK_ALBUM_PREFS_NAME = "spotify_track_album_cache"
    private const val HOME_CACHE_TTL_MS = 15 * 60 * 1000L
    private const val MAX_COOLDOWN_MS = 60_000L

    @Volatile
    private var cachedHomeShelves: List<SpotifyHomeShelf> = emptyList()

    @Volatile
    private var cachedHomeAtMs: Long = 0L

    @Volatile
    private var cachedHomeAccountId: String = ""

    @Volatile
    private var gqlCooldownUntilMs: Long = 0L

    private val trackAlbumCache = java.util.concurrent.ConcurrentHashMap<String, Pair<String, String>>()
    private val trackArtistsCache = java.util.concurrent.ConcurrentHashMap<String, List<Pair<String, String>>>()

    fun getCachedTrackArtists(spotifyTrackId: String): List<Pair<String, String>> {
        val clean = spotifyTrackId.removePrefix("spotify_").removePrefix("spotify:track:").trim()
        if (clean.isBlank()) return emptyList()
        return trackArtistsCache[clean].orEmpty()
    }

    fun findCachedSpotifyArtistId(spotifyTrackId: String, artistName: String? = null): String? {
        val list = getCachedTrackArtists(spotifyTrackId)
        if (list.isEmpty()) return null
        if (!artistName.isNullOrBlank()) {
            list.firstOrNull { it.second.equals(artistName.trim(), ignoreCase = true) }?.let { return it.first }
        }
        return list.firstOrNull()?.first
    }

    /** Pure helper to filter hidden shelves and order them by saved preference IDs/titles. */
    fun applyExploreRowOrderAndVisibility(
        shelves: List<SpotifyHomeShelf>,
        savedOrder: List<String>,
        hiddenRows: Set<String>,
    ): List<SpotifyHomeShelf> {
        val visible = shelves.filterNot { shelf ->
            shelf.id in hiddenRows || shelf.title in hiddenRows
        }
        if (savedOrder.isEmpty()) return visible
        val orderIndex = savedOrder.withIndex().associate { (idx, key) -> key to idx }
        return visible.sortedWith(
            compareBy<SpotifyHomeShelf> { orderIndex[it.id] ?: orderIndex[it.title] ?: Int.MAX_VALUE },
        )
    }

    fun getKnownExploreRowNames(context: Context): List<Pair<String, String>> {
        if (cachedHomeShelves.isNotEmpty()) {
            return cachedHomeShelves.map { it.id to it.title }
        }
        val raw = context.getSharedPreferences("spotify_row_meta", Context.MODE_PRIVATE)
            .getString("rows_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                obj.optString("id") to obj.optString("title")
            }.filter { it.first.isNotBlank() && it.second.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getCachedTrackAlbum(spotifyTrackId: String, context: Context? = null): Pair<String, String>? {
        val clean = spotifyTrackId.removePrefix("spotify_").removePrefix("spotify:track:").trim()
        if (clean.isBlank()) return null
        trackAlbumCache["spotify_$clean"]?.let { return it }
        trackAlbumCache[clean]?.let { return it }
        val appCtx = context?.applicationContext ?: return null
        val prefs = appCtx.getSharedPreferences(TRACK_ALBUM_PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(clean, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val albId = obj.optString("id", "").trim()
            val albName = obj.optString("name", "").trim()
            if (albId.isNotBlank() && albName.isNotBlank()) {
                val pair = albId to albName
                trackAlbumCache["spotify_$clean"] = pair
                pair
            } else null
        }.getOrNull()
    }

    fun cacheTrackAlbum(context: Context?, spotifyTrackId: String, albumId: String, albumName: String) {
        val clean = spotifyTrackId.removePrefix("spotify_").removePrefix("spotify:track:").trim()
        val normAlbumId = if (albumId.startsWith("spotify_album_")) albumId
        else "spotify_album_${albumId.removePrefix("spotify:album:").trim()}"
        if (clean.isBlank() || albumName.isBlank() || normAlbumId == "spotify_album_") return
        trackAlbumCache["spotify_$clean"] = normAlbumId to albumName
        context?.applicationContext?.getSharedPreferences(TRACK_ALBUM_PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(clean, JSONObject().apply {
                put("id", normAlbumId)
                put("name", albumName)
            }.toString())
            ?.apply()
    }

    val syncedPlaylistsInSession = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    fun isPlaylistSyncedInSession(playlistName: String): Boolean {
        return syncedPlaylistsInSession.contains(playlistName)
    }

    fun markPlaylistSyncedInSession(playlistName: String) {
        syncedPlaylistsInSession.add(playlistName)
    }

    /**
     * Synchronizes cached hashes, profile, liked songs, playlists, saved albums, and followed artists.
     * Loads cached hashes synchronously so startup sync never stalls when GitHub is slow (Meld v1.0.3).
     */
    suspend fun syncAll(context: Context) = withContext(Dispatchers.IO) {
        if (!SpotifyPreferencesManager.isActive(context)) return@withContext

        // 1. Load cached GQL hashes immediately; refresh remote only asynchronously/non-blocking
        SpotifyHashSync.ensureCachedLoaded(context)

        // 1b. Refresh Spotify profile name/avatar if available
        try {
            fetchAndSaveUserProfile(context)
        } catch (e: Exception) {
            Timber.w(e, "SpotifyRepository: sync profile failed: ${e.message}")
        }

        // 2. Fetch Liked Songs via GQL
        try {
            fetchLikedSongs(context)
        } catch (e: Exception) {
            Timber.w(e, "SpotifyRepository: sync liked songs failed: ${e.message}")
        }

        // 3. Fetch Playlists, Saved Albums, and Followed Artists via GQL
        try {
            fetchPlaylists(context)
        } catch (e: Exception) {
            Timber.w(e, "SpotifyRepository: sync playlists failed: ${e.message}")
        }

        try {
            fetchSavedAlbums(context)
        } catch (e: Exception) {
            Timber.w(e, "SpotifyRepository: sync albums failed: ${e.message}")
        }

        try {
            fetchFollowedArtists(context)
        } catch (e: Exception) {
            Timber.w(e, "SpotifyRepository: sync artists failed: ${e.message}")
        }

        // Refresh GQL hashes in background after data requests
        runCatching { SpotifyHashSync.sync(context) }
    }

    /**
     * Fetches user's Spotify playlists via GQL operation 'libraryV3' with full pagination (up to 250).
     */
    suspend fun fetchPlaylists(context: Context): List<SpotifyPlaylistItem> = withContext(Dispatchers.IO) {
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext emptyList()
        val results = mutableListOf<SpotifyPlaylistItem>()
        val plPrefs = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
        val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
        val sourcePrefs = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        val timePrefs = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
        val playedPrefs = context.getSharedPreferences("playlist_last_played", Context.MODE_PRIVATE)
        val idPrefs = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
        val existingNames = plPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
        // Remove legacy duplicate "Liked Songs" entry from online_playlists_meta so it only lives in Spotify Liked
        if (existingNames.remove("Liked Songs")) {
            plPrefs.edit().putStringSet("names", existingNames).apply()
        }

        var offset = 0
        val pageSize = 50
        val maxItems = 250

        try {
            while (offset < maxItems) {
                val vars = JSONObject().apply {
                    put("filters", org.json.JSONArray().apply { put("Playlists") })
                    put("order", JSONObject.NULL)
                    put("textFilter", "")
                    put("features", org.json.JSONArray().apply {
                        put("LIKED_SONGS")
                        put("YOUR_EPISODES_V2")
                        put("PRERELEASES")
                        put("EVENTS")
                    })
                    put("limit", pageSize)
                    put("offset", offset)
                    put("flatten", true)
                    put("expandedFolders", org.json.JSONArray())
                    put("folderUri", JSONObject.NULL)
                    put("includeFoldersWhenFlattening", false)
                }

                val json = executeGql(token, "libraryV3", vars, context)
                if (json == null) break

                val libraryData = json.optJSONObject("data")?.optJSONObject("me")?.optJSONObject("libraryV3")
                val totalCount = libraryData?.optInt("totalCount", 0) ?: 0
                val items = libraryData?.optJSONArray("items") ?: break
                if (items.length() == 0) break

                for (i in 0 until items.length()) {
                    val itemElem = items.optJSONObject(i) ?: continue
                    val wrapper = itemElem.optJSONObject("item") ?: continue
                    val typeName = wrapper.optString("__typename")
                    if (!typeName.contains("Playlist", ignoreCase = true)) continue

                    val data = wrapper.optJSONObject("data") ?: continue
                    val playlistUri = wrapper.optString("_uri").ifBlank { wrapper.optString("uri") }
                    val id = playlistUri.substringAfterLast(":")
                    if (id.isBlank()) continue

                    val name = data.optString("name", "Spotify Playlist").replace('/', '_')
                    if (name.equals("Liked Songs", ignoreCase = true) || id == "collection") continue

                    val imagesItems = data.optJSONObject("images")?.optJSONArray("items")
                    val cover = pickBestSourceUrl(imagesItems?.optJSONObject(0)?.optJSONArray("sources"))

                    val existingCount = plPrefs.getInt("count_$name", -1)
                    val count = if (existingCount > 0) existingCount else -1

                    results.add(SpotifyPlaylistItem(id, name, cover, count, "Spotify"))

                    existingNames.add(name)
                    sourcePrefs.edit().putString(name, "Spotify").apply()
                    idPrefs.edit().putString(name, id).apply()
                    if (cover.isNotBlank()) {
                        coverPrefs.edit().putString(name, cover).apply()
                    }
                    if (count > 0) {
                        plPrefs.edit().putInt("count_$name", count).apply()
                    }
                    val addedMs = parseLibraryDateMs(itemElem, "addedAt")
                    val playedMs = parseLibraryDateMs(itemElem, "playedAt")
                    if (addedMs != null && addedMs > 0L) {
                        timePrefs.edit().putLong(name, addedMs).apply()
                    } else if (!timePrefs.contains(name)) {
                        timePrefs.edit().putLong(name, System.currentTimeMillis()).apply()
                    }
                    if (playedMs != null && playedMs > playedPrefs.getLong(name, 0L)) {
                        playedPrefs.edit().putLong(name, playedMs).apply()
                    }
                }
                offset += items.length()
                if (items.length() < pageSize || (totalCount > 0 && offset >= totalCount)) break
            }
            plPrefs.edit().putStringSet("names", existingNames).apply()
            Timber.d("SpotifyRepository: fetched ${results.size} playlists via GQL libraryV3")
        } catch (e: Exception) {
            Timber.e(e, "SpotifyRepository: failed to parse GQL playlists: ${e.message}")
        }
        results
    }

    /**
     * Fetches user's saved Spotify albums via GQL 'libraryV3' (filters: ["Albums"]) and stores them in online_albums_meta.
     */
    suspend fun fetchSavedAlbums(context: Context): List<SpotifyPlaylistItem> = withContext(Dispatchers.IO) {
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext emptyList()
        val results = mutableListOf<SpotifyPlaylistItem>()
        val albumPrefs = context.getSharedPreferences("online_albums_meta", Context.MODE_PRIVATE)
        val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
        val sourcePrefs = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        val timePrefs = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
        val playedPrefs = context.getSharedPreferences("playlist_last_played", Context.MODE_PRIVATE)
        val idPrefs = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
        val existingNames = albumPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()

        var offset = 0
        val pageSize = 50
        val maxItems = 200

        try {
            while (offset < maxItems) {
                val vars = JSONObject().apply {
                    put("filters", org.json.JSONArray().apply { put("Albums") })
                    put("order", JSONObject.NULL)
                    put("textFilter", "")
                    put("features", org.json.JSONArray().apply {
                        put("LIKED_SONGS"); put("YOUR_EPISODES_V2"); put("PRERELEASES"); put("EVENTS")
                    })
                    put("limit", pageSize)
                    put("offset", offset)
                    put("flatten", true)
                    put("expandedFolders", org.json.JSONArray())
                    put("folderUri", JSONObject.NULL)
                    put("includeFoldersWhenFlattening", false)
                }

                val json = executeGql(token, "libraryV3", vars, context)
                if (json == null) break

                val libraryData = json.optJSONObject("data")?.optJSONObject("me")?.optJSONObject("libraryV3")
                val totalCount = libraryData?.optInt("totalCount", 0) ?: 0
                val items = libraryData?.optJSONArray("items") ?: break
                if (items.length() == 0) break

                for (i in 0 until items.length()) {
                    val itemElem = items.optJSONObject(i) ?: continue
                    val wrapper = itemElem.optJSONObject("item") ?: continue
                    val data = wrapper.optJSONObject("data") ?: continue
                    val albumUri = wrapper.optString("_uri").ifBlank { wrapper.optString("uri") }
                    val id = albumUri.substringAfterLast(":")
                    if (id.isBlank()) continue

                    val name = data.optString("name", "Spotify Album").replace('/', '_')
                    val cover = pickBestSourceUrl(data.optJSONObject("coverArt")?.optJSONArray("sources"))
                    val existingCount = albumPrefs.getInt("count_$name", -1)
                    results.add(SpotifyPlaylistItem(id, name, cover, existingCount, "Spotify"))

                    existingNames.add(name)
                    sourcePrefs.edit().putString(name, "Spotify").apply()
                    idPrefs.edit().putString(name, "spotify_album_$id").apply()
                    if (cover.isNotBlank()) coverPrefs.edit().putString(name, cover).apply()
                    val addedMs = parseLibraryDateMs(itemElem, "addedAt")
                    val playedMs = parseLibraryDateMs(itemElem, "playedAt")
                    if (addedMs != null && addedMs > 0L) {
                        timePrefs.edit().putLong(name, addedMs).apply()
                    } else if (!timePrefs.contains(name)) {
                        timePrefs.edit().putLong(name, System.currentTimeMillis()).apply()
                    }
                    if (playedMs != null && playedMs > playedPrefs.getLong(name, 0L)) {
                        playedPrefs.edit().putLong(name, playedMs).apply()
                    }
                }
                offset += items.length()
                if (items.length() < pageSize || (totalCount > 0 && offset >= totalCount)) break
            }
            albumPrefs.edit().putStringSet("names", existingNames).apply()
            Timber.d("SpotifyRepository: fetched ${results.size} saved albums via GQL libraryV3")
        } catch (e: Exception) {
            Timber.e(e, "SpotifyRepository: failed to parse GQL saved albums: ${e.message}")
        }
        results
    }

    /**
     * Fetches tracks for a Spotify Album via GQL 'getAlbum' and persists them in online_album_$name with order_index.
     */
    suspend fun fetchAlbumTracks(
        context: Context,
        rawAlbumId: String,
        albumName: String,
    ): List<JioSaavnSong> = withContext(Dispatchers.IO) {
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext emptyList()
        val cleanId = rawAlbumId.removePrefix("spotify_album_").removePrefix("spotify:album:").trim()
        val songs = mutableListOf<JioSaavnSong>()
        var offset = 0
        val pageSize = 50
        var albumCover = ""

        try {
            while (offset < 300) {
                val vars = JSONObject().apply {
                    put("uri", "spotify:album:$cleanId")
                    put("locale", "")
                    put("offset", offset)
                    put("limit", pageSize)
                }
                val json = executeGql(token, "getAlbum", vars, context)
                if (json == null) break

                val albumUnion = json.optJSONObject("data")?.optJSONObject("albumUnion") ?: break
                if (albumCover.isBlank()) {
                    albumCover = pickBestSourceUrl(albumUnion.optJSONObject("coverArt")?.optJSONArray("sources"))
                }
                val tracksObj = albumUnion.optJSONObject("tracksV2") ?: albumUnion.optJSONObject("tracks") ?: break
                val totalCount = tracksObj.optInt("totalCount", 0)
                val items = tracksObj.optJSONArray("items") ?: break
                if (items.length() == 0) break

                for (i in 0 until items.length()) {
                    val trackObj = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                    val song = parseGqlTrack(
                        trackData = trackObj,
                        fallbackAlbumId = "spotify_album_$cleanId",
                        fallbackAlbumName = albumUnion.optString("name").ifBlank { albumName },
                        fallbackCover = albumCover,
                        context = context,
                    ) ?: continue
                    songs.add(song)
                }
                offset += items.length()
                if (items.length() < pageSize || (totalCount > 0 && offset >= totalCount)) break
            }
            if (songs.isNotEmpty()) {
                val safeName = albumName.replace('/', '_')
                val albPrefs = context.getSharedPreferences("online_album_$safeName", Context.MODE_PRIVATE)
                val editor = albPrefs.edit().clear()
                songs.forEachIndexed { idx, song ->
                    val songJson = JSONObject().apply {
                        put("id", song.id)
                        put("name", song.name)
                        put("artist", song.artist)
                        put("imageUrl", song.imageUrl)
                        put("downloadUrl", "")
                        put("order_index", idx)
                    }
                    editor.putString(song.id, songJson.toString())
                }
                editor.apply()
                context.getSharedPreferences("online_albums_meta", Context.MODE_PRIVATE)
                    .edit().putInt("count_$safeName", songs.size).apply()
                markPlaylistSyncedInSession("album:$safeName")
            }
        } catch (e: Exception) {
            Timber.e(e, "SpotifyRepository: failed to fetch GQL album tracks: ${e.message}")
        }
        songs
    }

    /**
     * Fetches user's followed Spotify artists via GQL 'libraryV3' (filters: ["Artists"]).
     */
    suspend fun fetchFollowedArtists(context: Context): List<SpotifyPlaylistItem> = withContext(Dispatchers.IO) {
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext emptyList()
        val results = mutableListOf<SpotifyPlaylistItem>()
        var offset = 0
        val pageSize = 50

        try {
            while (offset < 200) {
                val vars = JSONObject().apply {
                    put("filters", org.json.JSONArray().apply { put("Artists") })
                    put("order", JSONObject.NULL)
                    put("textFilter", "")
                    put("features", org.json.JSONArray().apply {
                        put("LIKED_SONGS"); put("YOUR_EPISODES_V2"); put("PRERELEASES"); put("EVENTS")
                    })
                    put("limit", pageSize)
                    put("offset", offset)
                    put("flatten", true)
                    put("expandedFolders", org.json.JSONArray())
                    put("folderUri", JSONObject.NULL)
                    put("includeFoldersWhenFlattening", false)
                }
                val json = executeGql(token, "libraryV3", vars, context)
                if (json == null) break

                val libraryData = json.optJSONObject("data")?.optJSONObject("me")?.optJSONObject("libraryV3")
                val totalCount = libraryData?.optInt("totalCount", 0) ?: 0
                val items = libraryData?.optJSONArray("items") ?: break
                if (items.length() == 0) break

                for (i in 0 until items.length()) {
                    val itemElem = items.optJSONObject(i) ?: continue
                    val wrapper = itemElem.optJSONObject("item") ?: continue
                    val data = wrapper.optJSONObject("data") ?: continue
                    val uri = wrapper.optString("_uri").ifBlank { wrapper.optString("uri") }
                    val id = uri.substringAfterLast(":")
                    if (id.isBlank()) continue
                    val name = data.optJSONObject("profile")?.optString("name")?.takeIf { it.isNotBlank() }
                        ?: data.optString("name", "Spotify Artist")
                    val cover = pickBestSourceUrl(
                        data.optJSONObject("visuals")?.optJSONObject("avatarImage")?.optJSONArray("sources"),
                    )
                    results.add(SpotifyPlaylistItem(id, name, cover, -1, "Spotify"))
                }
                offset += items.length()
                if (items.length() < pageSize || (totalCount > 0 && offset >= totalCount)) break
            }
            if (results.isNotEmpty()) {
                val artPrefs = context.getSharedPreferences("spotify_followed_artists_cache", Context.MODE_PRIVATE)
                val arr = org.json.JSONArray()
                results.forEach { art ->
                    arr.put(JSONObject().apply {
                        put("id", art.id)
                        put("name", art.name)
                        put("cover", art.coverUrl)
                    })
                }
                artPrefs.edit().putString("artists_json", arr.toString()).apply()
            }
            Timber.d("SpotifyRepository: fetched ${results.size} followed artists via GQL libraryV3")
        } catch (e: Exception) {
            Timber.e(e, "SpotifyRepository: failed to parse GQL artists: ${e.message}")
        }
        results
    }

    fun getCachedFollowedArtists(context: Context): List<SpotifyPlaylistItem> {
        val raw = context.getSharedPreferences("spotify_followed_artists_cache", Context.MODE_PRIVATE)
            .getString("artists_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val name = o.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                SpotifyPlaylistItem(
                    id = o.optString("id", name),
                    name = name,
                    coverUrl = o.optString("cover", ""),
                    songCount = -1,
                    source = "Spotify",
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Meld v1.0.3 diagnostic helper: Copies a sanitized Liked Songs order report (counts & positions only; zero PII).
     */
    fun buildLikedOrderDiagnosticReport(context: Context, appVersion: String): String {
        val liked = getCachedLikedSongs(context)
        val cachePrefs = context.getSharedPreferences(LIKED_PREFS_NAME, Context.MODE_PRIVATE)
        val hasOrderedIds = !cachePrefs.getString("ordered_ids", null).isNullOrBlank()
        val plCount = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
            .getStringSet("names", emptySet())?.size ?: 0
        val albCount = context.getSharedPreferences("online_albums_meta", Context.MODE_PRIVATE)
            .getStringSet("names", emptySet())?.size ?: 0
        return buildString {
            appendLine("Lytrix Spotify Order Report ($appVersion)")
            appendLine("LikedSongsCount=${liked.size}")
            appendLine("OrderedIdsPresent=$hasOrderedIds")
            appendLine("PlaylistsMetaCount=$plCount")
            appendLine("AlbumsMetaCount=$albCount")
            appendLine("First5OrderIndices=${liked.take(5).indices.joinToString(",")}")
            appendLine("GeneratedAtMs=${System.currentTimeMillis()}")
        }.trim()
    }

    /**
     * Fetches tracks for a given Spotify playlist ID via GQL operation 'fetchPlaylist' (matching Meld v1.0.3).
     * Paginates up to 500 tracks and preserves exact Spotify track order via 'order_index'.
     */
    suspend fun fetchPlaylistTracks(
        context: Context,
        playlistId: String,
        playlistName: String
    ): List<JioSaavnSong> = withContext(Dispatchers.IO) {
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext emptyList()
        val cleanPlaylistId = playlistId.removePrefix("spotify:playlist:").trim()
        val songs = mutableListOf<JioSaavnSong>()
        var totalCount = 0
        var offset = 0
        val pageSize = 100
        val maxTracks = 500

        try {
            while (offset < maxTracks) {
                val vars = JSONObject().apply {
                    put("uri", "spotify:playlist:$cleanPlaylistId")
                    put("offset", offset)
                    put("limit", pageSize)
                    put("enableWatchFeedEntrypoint", false)
                }

                val json = executeGql(token, "fetchPlaylist", vars, context)
                if (json == null) break

                val content = json.optJSONObject("data")?.optJSONObject("playlistV2")?.optJSONObject("content")
                if (offset == 0) {
                    totalCount = content?.optInt("totalCount", 0) ?: 0
                }
                val items = content?.optJSONArray("items") ?: break
                if (items.length() == 0) break

                for (i in 0 until items.length()) {
                    val elem = items.optJSONObject(i) ?: continue
                    val itemWrapper = elem.optJSONObject("itemV2") ?: continue
                    val itemData = itemWrapper.optJSONObject("data") ?: continue
                    val wrapperUri = itemWrapper.optString("_uri").ifBlank { itemWrapper.optString("uri") }

                    val song = parseGqlTrack(itemData, wrapperUri, context = context) ?: continue
                    songs.add(song)
                }

                offset += items.length()
                if (items.length() < pageSize || (totalCount > 0 && offset >= totalCount)) break
            }

            if (songs.isNotEmpty()) {
                val safePlaylistName = playlistName.replace('/', '_')
                val songPrefs = context.getSharedPreferences("online_pl_$safePlaylistName", Context.MODE_PRIVATE)
                val editor = songPrefs.edit()
                editor.clear()
                songs.forEachIndexed { idx, song ->
                    val songJson = JSONObject().apply {
                        put("id", song.id)
                        put("name", song.name)
                        put("artist", song.artist)
                        put("imageUrl", song.imageUrl)
                        put("downloadUrl", "")
                        put("order_index", idx)
                    }
                    editor.putString(song.id, songJson.toString())
                }
                editor.apply()
                val finalTrackCount = if (totalCount > 0) totalCount else songs.size
                if (finalTrackCount > 0) {
                    val plMeta = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
                    plMeta.edit().putInt("count_$safePlaylistName", finalTrackCount).apply()
                }
                markPlaylistSyncedInSession(safePlaylistName)
                Timber.d("SpotifyRepository: fetched ${songs.size} tracks for playlist $playlistName (total: $totalCount)")
            }
        } catch (e: Exception) {
            Timber.e(e, "SpotifyRepository: failed to parse GQL playlist tracks: ${e.message}")
        }
        songs
    }

    /**
     * Fetches user's Spotify Liked Songs via GQL operation 'fetchLibraryTracks' (matching Meld v1.0.3).
     * Paginates up to 500 tracks and preserves exact Spotify order via 'ordered_ids' JSONArray.
     */
    suspend fun fetchLikedSongs(context: Context): List<JioSaavnSong> = withContext(Dispatchers.IO) {
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext emptyList()
        val songs = mutableListOf<JioSaavnSong>()
        var totalCount = 0
        var offset = 0
        val pageSize = 50
        val maxTracks = 500

        try {
            while (offset < maxTracks) {
                val vars = JSONObject().apply {
                    put("offset", offset)
                    put("limit", pageSize)
                }

                val json = executeGql(token, "fetchLibraryTracks", vars, context)
                if (json == null) break

                val tracksObj = json.optJSONObject("data")?.optJSONObject("me")?.optJSONObject("library")?.optJSONObject("tracks")
                if (offset == 0) {
                    totalCount = tracksObj?.optInt("totalCount", 0) ?: 0
                }
                val items = tracksObj?.optJSONArray("items") ?: break
                if (items.length() == 0) break

                for (i in 0 until items.length()) {
                    val elem = items.optJSONObject(i) ?: continue
                    val trackWrapper = elem.optJSONObject("track") ?: continue
                    val trackData = trackWrapper.optJSONObject("data") ?: continue
                    val wrapperUri = trackWrapper.optString("_uri").ifBlank { trackWrapper.optString("uri") }

                    val song = parseGqlTrack(trackData, wrapperUri, context = context) ?: continue
                    songs.add(song)
                }

                offset += items.length()
                if (items.length() < pageSize || (totalCount > 0 && offset >= totalCount)) break
            }

            if (songs.isNotEmpty()) {
                val cachePrefs = context.getSharedPreferences(LIKED_PREFS_NAME, Context.MODE_PRIVATE)
                val editor = cachePrefs.edit()
                editor.clear()
                val idsSet = mutableSetOf<String>()
                val orderedIds = org.json.JSONArray()

                songs.forEachIndexed { idx, song ->
                    idsSet.add(song.id)
                    orderedIds.put(song.id)
                    val songJson = JSONObject().apply {
                        put("id", song.id)
                        put("name", song.name)
                        put("artist", song.artist)
                        put("imageUrl", song.imageUrl)
                        put("downloadUrl", "")
                        put("order_index", idx)
                    }
                    editor.putString(song.id, songJson.toString())
                }
                editor.putStringSet("song_ids", idsSet)
                editor.putString("ordered_ids", orderedIds.toString())
                editor.apply()

                // Pre-populate online_pl_Liked Songs in exact Spotify order
                try {
                    val likedPlPrefs = context.getSharedPreferences("online_pl_Liked Songs", Context.MODE_PRIVATE)
                    val likedPlEditor = likedPlPrefs.edit().clear()
                    songs.forEachIndexed { idx, s ->
                        val sJson = JSONObject().apply {
                            put("id", s.id)
                            put("name", s.name)
                            put("artist", s.artist)
                            put("imageUrl", s.imageUrl)
                            put("downloadUrl", "")
                            put("order_index", idx)
                        }
                        likedPlEditor.putString(s.id, sJson.toString())
                    }
                    likedPlEditor.apply()
                    val plMeta = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
                    plMeta.edit().putInt("count_Liked Songs", songs.size).apply()
                } catch (ignored: Exception) {}

                markPlaylistSyncedInSession("Liked Songs")
                Timber.d("SpotifyRepository: fetched ${songs.size} Liked Songs via GQL fetchLibraryTracks")
            }
        } catch (e: Exception) {
            Timber.e(e, "SpotifyRepository: failed to fetch GQL liked songs: ${e.message}")
        }
        songs
    }

    /**
     * Meld v1.0.3 feature: Copies a list of tracks (e.g. from a Spotify playlist, album, or Liked Songs)
     * into one of the user's own custom playlists.
     */
    fun copySongsToCustomPlaylist(
        context: Context,
        targetPlaylistName: String,
        songs: List<JioSaavnSong>,
    ): Int {
        val cleanName = targetPlaylistName.trim().replace('/', '_')
        if (cleanName.isBlank() || songs.isEmpty()) return 0

        val plPrefs = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
        val sourcePrefs = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        val timePrefs = context.getSharedPreferences("playlist_time", Context.MODE_PRIVATE)
        val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)

        val names = plPrefs.getStringSet("names", emptySet())?.toMutableSet() ?: mutableSetOf()
        val isNew = names.add(cleanName)
        if (isNew) {
            plPrefs.edit().putStringSet("names", names).apply()
            sourcePrefs.edit().putString(cleanName, "Custom").apply()
            timePrefs.edit().putLong(cleanName, System.currentTimeMillis()).apply()
        }

        val targetSongsPrefs = context.getSharedPreferences("online_pl_$cleanName", Context.MODE_PRIVATE)
        val existingCount = targetSongsPrefs.all.size
        val editor = targetSongsPrefs.edit()
        var added = 0
        songs.forEachIndexed { idx, song ->
            if (!targetSongsPrefs.contains(song.id)) {
                val obj = JSONObject().apply {
                    put("id", song.id)
                    put("name", song.name)
                    put("artist", song.artist)
                    put("imageUrl", song.imageUrl)
                    put("downloadUrl", song.downloadUrl)
                    put("order_index", existingCount + idx)
                }
                editor.putString(song.id, obj.toString())
                added++
            }
        }
        editor.apply()

        val totalAfter = existingCount + added
        plPrefs.edit().putInt("count_$cleanName", totalAfter).apply()
        if (coverPrefs.getString(cleanName, null).isNullOrBlank()) {
            val firstCover = songs.firstOrNull { it.imageUrl.isNotBlank() }?.imageUrl
            if (!firstCover.isNullOrBlank()) {
                coverPrefs.edit().putString(cleanName, firstCover).apply()
            }
        }
        return added
    }

    /**
     * Searches a Spotify track ID using SimpMusic's Pathfinder v1 GET + Spotify Web API fallback.
     */
    suspend fun searchTrackGql(token: String, query: String): String? = withContext(Dispatchers.IO) {
        val clientToken = try {
            com.musicplayer.lytrix.spotify.canvas.SpotifyCanvas.getClientToken()
        } catch (e: Exception) {
            null
        }

        // 1. SimpMusic exact Pathfinder v1 searchTracks GET
        try {
            val vars = JSONObject().apply {
                put("searchTerm", query)
                put("offset", 0)
                put("limit", 3)
                put("numberOfTopResults", 3)
                put("includeAudiobooks", true)
                put("includePreReleases", false)
            }
            val sha = "bc1ca2fcd0ba1013a0fc88e6cc4f190af501851e3dafd3e1ef85840297694428"
            val ext = JSONObject().apply {
                put("persistedQuery", JSONObject().apply {
                    put("version", 1)
                    put("sha256Hash", sha)
                })
            }
            val pathfinderUrl = "https://api-partner.spotify.com/pathfinder/v1/query?operationName=searchTracks" +
                    "&variables=" + URLEncoder.encode(vars.toString(), "UTF-8") +
                    "&extensions=" + URLEncoder.encode(ext.toString(), "UTF-8")

            val conn = URL(pathfinderUrl).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            if (!clientToken.isNullOrBlank()) {
                conn.setRequestProperty("Client-Token", clientToken)
            }
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
            conn.setRequestProperty("Accept", "application/json")

            if (conn.responseCode in 200..299) {
                val respText = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(respText)
                val tracks = json.optJSONObject("data")?.optJSONObject("searchV2")?.optJSONObject("tracksV2")?.optJSONArray("items")
                if (tracks != null && tracks.length() > 0) {
                    val item = tracks.getJSONObject(0).optJSONObject("item")
                    val id = item?.optJSONObject("data")?.optString("id")?.takeIf { it.isNotBlank() }
                        ?: item?.optString("id")?.takeIf { it.isNotBlank() }
                        ?: item?.optString("_uri")?.substringAfterLast(":")?.takeIf { it.isNotBlank() }
                        ?: item?.optString("uri")?.substringAfterLast(":")?.takeIf { it.isNotBlank() }
                    if (!id.isNullOrBlank()) {
                        Timber.d("SpotifyRepository: Pathfinder searchTracks resolved '$query' -> ID: $id")
                        Log.i("SpotifyCanvas", "Pathfinder searchTracks resolved '$query' -> ID: $id")
                        return@withContext id
                    }
                }
            } else {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }
                Log.w("SpotifyCanvas", "Pathfinder searchTracks HTTP ${conn.responseCode}: $err")
            }
        } catch (e: Exception) {
            Log.w("SpotifyCanvas", "Pathfinder searchTracks error for '$query': ${e.message}")
        }

        // 2. Official Spotify Web API search fallback
        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val webUrl = "https://api.spotify.com/v1/search?q=$encodedQuery&type=track&limit=3"
            val conn = URL(webUrl).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            conn.setRequestProperty("Accept", "application/json")

            if (conn.responseCode in 200..299) {
                val respText = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(respText)
                val items = json.optJSONObject("tracks")?.optJSONArray("items")
                if (items != null && items.length() > 0) {
                    val id = items.getJSONObject(0).optString("id")
                    if (id.isNotBlank()) {
                        Timber.d("SpotifyRepository: Web API search resolved '$query' -> ID: $id")
                        Log.i("SpotifyCanvas", "Web API search resolved '$query' -> ID: $id")
                        return@withContext id
                    }
                }
            } else {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }
                Log.w("SpotifyCanvas", "Web API search HTTP ${conn.responseCode}: $err")
            }
        } catch (e: Exception) {
            Log.e("SpotifyCanvas", "Web API search error for '$query': ${e.message}")
        }

        Log.w("SpotifyCanvas", "Could not resolve track ID for '$query'")
        null
    }

    internal fun isGqlTrackPlayable(trackData: JSONObject): Boolean {
        val playability = trackData.optJSONObject("playability") ?: return true
        return if (playability.has("playable")) playability.optBoolean("playable", true) else true
    }

    /**
     * Parses a GQL track object into Lytrix's JioSaavnSong format, preserving album metadata and persisting track->album cache.
     */
    fun parseGqlTrack(
        trackData: JSONObject,
        uriOverride: String? = null,
        fallbackAlbumId: String? = null,
        fallbackAlbumName: String? = null,
        fallbackCover: String = "",
        context: Context? = null,
    ): JioSaavnSong? {
        val uri = uriOverride?.takeIf { it.isNotBlank() }
            ?: trackData.optString("uri").ifBlank { trackData.optString("_uri") }
        if (uri.contains(":") && !uri.startsWith("spotify:track:")) return null
        val id = uri.substringAfterLast(":")
        if (id.isBlank()) return null

        val title = trackData.optString("name", "Unknown Title")
        val artistsArr = trackData.optJSONObject("artists")?.optJSONArray("items")
        val artistsList = mutableListOf<String>()
        val artistPairs = mutableListOf<Pair<String, String>>()
        if (artistsArr != null) {
            for (a in 0 until artistsArr.length()) {
                val aObj = artistsArr.getJSONObject(a)
                val aName = aObj.optJSONObject("profile")?.optString("name")?.trim()
                    ?: aObj.optString("name").trim()
                val aUri = aObj.optString("uri").ifBlank { aObj.optString("_uri") }
                val aId = if (aUri.startsWith("spotify:artist:")) aUri.substringAfterLast(':') else ""
                if (aName.isNotBlank()) {
                    artistsList.add(aName)
                    if (aId.isNotBlank()) artistPairs.add(aId to aName)
                }
            }
        }
        if (artistPairs.isNotEmpty()) {
            trackArtistsCache[id] = artistPairs
        }
        val primarySpotifyArtistId = artistPairs.firstOrNull()?.first?.let { "spotify_artist_$it" }
        val artist = artistsList.joinToString(", ").ifBlank { "Unknown Artist" }

        val albumData = trackData.optJSONObject("albumOfTrack")
        val albumUri = albumData?.optString("uri").orEmpty()
        val rawAlbumId = albumUri.substringAfterLast(":").takeIf { it.isNotBlank() }
        val fullAlbumId = rawAlbumId?.let { "spotify_album_$it" } ?: fallbackAlbumId
        val albumName = albumData?.optString("name")?.takeIf { it.isNotBlank() } ?: fallbackAlbumName
        val cover = pickBestSourceUrl(albumData?.optJSONObject("coverArt")?.optJSONArray("sources"))
            .ifBlank { fallbackCover }

        if (fullAlbumId != null && !albumName.isNullOrBlank()) {
            cacheTrackAlbum(context, id, fullAlbumId, albumName)
        }
        val durationMs = trackData.optJSONObject("trackDuration")?.optLong("totalMilliseconds", 0L)
            ?.takeIf { it > 0L }
            ?: trackData.optJSONObject("duration")?.optLong("totalMilliseconds", 0L)?.takeIf { it > 0L }
        val explicitFlag = trackData.optJSONObject("contentRating")?.optString("label")
            ?.takeIf { it.isNotBlank() }
            ?.equals("EXPLICIT", ignoreCase = true)
        SpotifyTrackResolver.cacheTrackMetadata(
            spotifyTrackId = id,
            albumName = albumName,
            durationMs = durationMs,
            explicit = explicitFlag,
        )

        return JioSaavnSong(
            id = "spotify_$id",
            name = title,
            artist = artist,
            imageUrl = cover,
            downloadUrl = "",
            albumId = fullAlbumId,
            albumName = albumName,
            artistId = primarySpotifyArtistId,
        )
    }

    /**
     * Resolves a Spotify track's parent Album ID and Name via persistent cache or Spotify Web API /v1/tracks/{id}.
     */
    suspend fun fetchTrackAlbumInfo(context: Context, spotifyTrackId: String): Pair<String, String>? = withContext(Dispatchers.IO) {
        val cleanId = spotifyTrackId.removePrefix("spotify_").removePrefix("spotify:track:").trim()
        if (cleanId.isBlank()) return@withContext null
        getCachedTrackAlbum(cleanId, context)?.let { return@withContext it }

        if (System.currentTimeMillis() < gqlCooldownUntilMs) return@withContext null
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext null
        try {
            val conn = URL("https://api.spotify.com/v1/tracks/$cleanId").openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Origin", "https://open.spotify.com")
            conn.setRequestProperty("Referer", "https://open.spotify.com/")
            conn.setRequestProperty("app-platform", "WebPlayer")
            if (conn.responseCode == 429) {
                val retryAfterSec = conn.getHeaderField("Retry-After")?.toLongOrNull() ?: 5L
                gqlCooldownUntilMs = System.currentTimeMillis() + (retryAfterSec * 1000L).coerceAtMost(MAX_COOLDOWN_MS)
                return@withContext null
            }
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val albObj = JSONObject(body).optJSONObject("album") ?: return@withContext null
                val albId = albObj.optString("id", "").trim()
                val albName = albObj.optString("name", "").trim()
                if (albId.isNotBlank() && albName.isNotBlank()) {
                    cacheTrackAlbum(context, cleanId, albId, albName)
                    return@withContext "spotify_album_$albId" to albName
                }
            }
        } catch (e: Exception) {
            Timber.w(e, "SpotifyRepository: fetchTrackAlbumInfo failed for $cleanId")
        }
        null
    }

    /**
     * Reads cached Spotify liked songs from local storage in exact Spotify order.
     */
    fun getCachedLikedSongs(context: Context): List<JioSaavnSong> {
        val cachePrefs = context.getSharedPreferences(LIKED_PREFS_NAME, Context.MODE_PRIVATE)
        val orderedIdsRaw = cachePrefs.getString("ordered_ids", null)
        val orderedIds: List<String> = if (!orderedIdsRaw.isNullOrBlank()) {
            try {
                val arr = org.json.JSONArray(orderedIdsRaw)
                List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            (cachePrefs.getStringSet("song_ids", emptySet()) ?: emptySet()).toList()
        }
        if (orderedIds.isEmpty()) return emptyList()

        return orderedIds.mapNotNull { id ->
            val json = cachePrefs.getString(id, null) ?: return@mapNotNull null
            try {
                val obj = JSONObject(json)
                JioSaavnSong(
                    id = obj.optString("id", id),
                    name = obj.optString("name", "Unknown Title"),
                    artist = obj.optString("artist", "Unknown Artist"),
                    imageUrl = obj.optString("imageUrl", ""),
                    downloadUrl = ""
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    private suspend fun executeGql(
        initialToken: String,
        operationName: String,
        variables: JSONObject,
        context: Context? = null,
        isMutation: Boolean = false,
    ): JSONObject? {
        if (System.currentTimeMillis() < gqlCooldownUntilMs) {
            Timber.w("SpotifyRepository: skipping GQL $operationName due to active 429 cooldown")
            return null
        }
        context?.let { SpotifyHashSync.ensureCachedLoaded(it) }

        val clientToken = com.musicplayer.lytrix.spotify.canvas.SpotifyCanvas.getClientTokenSync()
            ?: runCatching { com.musicplayer.lytrix.spotify.canvas.SpotifyCanvas.getClientToken() }.getOrNull()
        if (clientToken.isNullOrBlank()) {
            Timber.w("SpotifyRepository: Client-Token unavailable for $operationName")
        }

        var activeToken = initialToken
        var refreshedTokenOnce = false
        var refreshedHashesOnce = false

        while (true) {
            val primaryHash = SpotifyHashProvider.getHash(operationName)
            val hashCandidates = listOfNotNull(
                primaryHash,
                SpotifyHashProvider.getPreviousHash(operationName),
            ).distinct()

            var retryWithNewToken = false
            var exhaustedHashes = true

            for (sha256Hash in hashCandidates) {
                try {
                    val payload = JSONObject().apply {
                        put("variables", variables)
                        put("operationName", operationName)
                        put("extensions", JSONObject().apply {
                            put("persistedQuery", JSONObject().apply {
                                put("version", 1)
                                put("sha256Hash", sha256Hash)
                            })
                        })
                    }

                    val connection = URL(GQL_URL).openConnection() as HttpURLConnection
                    connection.requestMethod = "POST"
                    connection.connectTimeout = 15_000
                    connection.readTimeout = 15_000
                    connection.doOutput = true
                    connection.setRequestProperty("Authorization", "Bearer $activeToken")
                    if (!clientToken.isNullOrBlank()) {
                        connection.setRequestProperty("Client-Token", clientToken)
                    }
                    connection.setRequestProperty("Origin", "https://open.spotify.com")
                    connection.setRequestProperty("Referer", "https://open.spotify.com/")
                    connection.setRequestProperty("app-platform", "WebPlayer")
                    connection.setRequestProperty("spotify-app-version", "1.2.96.390.gd46a85db")
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.setRequestProperty("Accept", "application/json")
                    connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36")

                    connection.outputStream.use { os ->
                        os.write(payload.toString().toByteArray(Charsets.UTF_8))
                    }

                    val responseCode = connection.responseCode
                    if (responseCode == 401 && context != null && !refreshedTokenOnce) {
                        refreshedTokenOnce = true
                        val refreshed = SpotifyAuth.ensureValidToken(context, forceRefresh = true)
                        if (!refreshed.isNullOrBlank()) {
                            activeToken = refreshed
                            retryWithNewToken = true
                            exhaustedHashes = false
                            break
                        }
                        return null
                    } else if (responseCode == 429) {
                        val retrySec = connection.getHeaderField("Retry-After")?.toLongOrNull() ?: 5L
                        gqlCooldownUntilMs = System.currentTimeMillis() + (retrySec * 1000L).coerceAtMost(MAX_COOLDOWN_MS)
                        Timber.w("SpotifyRepository: HTTP 429 on $operationName, cooling down for ${retrySec}s")
                        return null
                    } else if (responseCode in 200..299) {
                        val respText = connection.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(respText)
                        val errors = json.optJSONArray("errors")
                        if (errors != null && errors.length() > 0) {
                            val firstMsg = errors.optJSONObject(0)?.optString("message", "").orEmpty()
                            if (firstMsg.contains("PersistedQueryNotFound", ignoreCase = true)) {
                                Timber.w("SpotifyRepository: PersistedQueryNotFound for $operationName with $sha256Hash")
                                continue
                            }
                            if (isMutation || json.optJSONObject("data") == null) {
                                Timber.w("SpotifyRepository: GQL error on $operationName: $firstMsg")
                                return null
                            }
                        }
                        return json
                    } else if (responseCode == 412) {
                        continue
                    } else {
                        val err = connection.errorStream?.bufferedReader()?.use { it.readText() }
                        Timber.w("SpotifyRepository: GQL $operationName HTTP $responseCode: $err")
                        exhaustedHashes = false
                        break
                    }
                } catch (e: Exception) {
                    Timber.e(e, "SpotifyRepository: GQL exception for $operationName: ${e.message}")
                    exhaustedHashes = false
                    break
                }
            }

            if (retryWithNewToken) continue
            if (exhaustedHashes && context != null && !refreshedHashesOnce) {
                refreshedHashesOnce = true
                SpotifyHashSync.sync(context)
                continue
            }
            break
        }
        return null
    }

    /**
     * Fetches Spotify profile (name + avatar) via Pathfinder GQL 'profileAttributes' first,
     * falling back to /v1/me if needed, and updates SpotifyPreferencesManager.
     */
    suspend fun fetchAndSaveUserProfile(context: Context): Boolean = withContext(Dispatchers.IO) {
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext false
        var name = ""
        var avatar = ""
        var id = ""
        var product = ""

        val gql = executeGql(token, "profileAttributes", JSONObject(), context)
        val profile = gql?.optJSONObject("data")?.optJSONObject("me")?.optJSONObject("profile")
        if (profile != null) {
            name = profile.optString("name", "").trim()
            id = profile.optString("username", "").trim()
            val sources = profile.optJSONObject("avatar")?.optJSONArray("sources")
            if (sources != null && sources.length() > 0) {
                var bestUrl = ""
                var bestArea = -1L
                for (i in 0 until sources.length()) {
                    val src = sources.optJSONObject(i) ?: continue
                    val u = src.optString("url", "")
                    val area = src.optLong("width", 0L) * src.optLong("height", 0L)
                    if (u.isNotBlank() && area >= bestArea) {
                        bestArea = area
                        bestUrl = u
                    }
                }
                avatar = bestUrl
            }
        }

        if (name.isBlank() || avatar.isBlank()) {
            SpotifyAuth.fetchUserProfile(token).onSuccess { user ->
                if (name.isBlank()) name = (user.displayName ?: user.id).trim()
                if (id.isBlank()) id = user.id.trim()
                if (avatar.isBlank()) {
                    avatar = user.images.maxByOrNull { (it.width ?: 0) * (it.height ?: 0) }?.url
                        ?: user.images.firstOrNull()?.url.orEmpty()
                }
                if (product.isBlank()) product = user.product.orEmpty()
            }
        }

        if (name.isNotBlank() || avatar.isNotBlank() || id.isNotBlank()) {
            SpotifyPreferencesManager.getInstance(context).updateProfile(
                name = name,
                avatar = avatar,
                id = id,
                product = product,
            )
            return@withContext true
        }
        false
    }

    /**
     * Fetches Spotify's Home personalized shelves via Pathfinder GQL `home` (with 15m memory cache).
     */
    suspend fun fetchHomeFeed(
        context: Context,
        forceRefresh: Boolean = false,
        sectionItemsLimit: Int = 10,
    ): List<SpotifyHomeShelf> = withContext(Dispatchers.IO) {
        val spDc = SpotifyPreferencesManager.currentSpDc.orEmpty()
        val now = System.currentTimeMillis()
        if (!forceRefresh &&
            cachedHomeShelves.isNotEmpty() &&
            cachedHomeAccountId == spDc &&
            now - cachedHomeAtMs < HOME_CACHE_TTL_MS
        ) {
            return@withContext cachedHomeShelves
        }

        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext cachedHomeShelves
        val vars = JSONObject().apply {
            put("homeEndUserIntegration", "INTEGRATION_WEB_PLAYER")
            put("timeZone", TimeZone.getDefault().id)
            put("sp_t", "")
            put("facet", "")
            put("sectionItemsLimit", sectionItemsLimit)
            put("includeEpisodeContentRatingsV2", false)
        }
        val json = executeGql(token, "home", vars, context)
        val shelves = if (json != null) parseHomeFeedJson(json) else emptyList()
        if (shelves.isNotEmpty()) {
            cachedHomeShelves = shelves
            cachedHomeAtMs = now
            cachedHomeAccountId = spDc
            try {
                val arr = org.json.JSONArray()
                shelves.forEach { s ->
                    arr.put(JSONObject().apply {
                        put("id", s.id)
                        put("title", s.title)
                    })
                }
                context.getSharedPreferences("spotify_row_meta", Context.MODE_PRIVATE)
                    .edit().putString("rows_json", arr.toString()).apply()
            } catch (_: Exception) {}
        }
        shelves.ifEmpty { cachedHomeShelves }
    }

    /**
     * Searches Spotify catalog (Songs, Albums, Artists, Playlists) via Pathfinder GQL `searchDesktop`.
     */
    suspend fun searchCatalog(
        context: Context,
        query: String,
        offset: Int = 0,
        limit: Int = 20,
    ): SpotifySearchCatalog = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().take(250)
        if (cleanQuery.isBlank()) return@withContext SpotifySearchCatalog()
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext SpotifySearchCatalog()

        val vars = JSONObject().apply {
            put("searchTerm", cleanQuery)
            put("offset", offset)
            put("limit", limit)
            put("numberOfTopResults", 5)
            put("includeAudiobooks", false)
            put("includeArtistHasConcertsField", false)
            put("includePreReleases", false)
            put("includeLocalConcertsField", false)
            put("includeAuthors", false)
            put("includeAlbumPreReleases", false)
            put("includeEpisodeContentRatingsV2", false)
            put("isPrefix", JSONObject.NULL)
            put("sectionFilters", org.json.JSONArray().apply { put("GENERIC") })
        }
        val json = executeGql(token, "searchDesktop", vars, context)
        if (json != null) parseSearchDesktopJson(json) else SpotifySearchCatalog()
    }

    suspend fun fetchRemotePlaylistDetails(
        context: Context,
        playlistId: String,
        titleHint: String = "Playlist",
        imageHint: String = "",
    ): SpotifyCollectionDetailsResult = withContext(Dispatchers.IO) {
        val cleanId = playlistId.removePrefix("spotify_playlist_").removePrefix("spotify:playlist:").trim()
        if (cleanId.isBlank()) {
            return@withContext SpotifyCollectionDetailsResult(
                id = playlistId,
                title = titleHint,
                subtitle = "Spotify",
                imageUrl = imageHint,
                errorMessage = "Invalid Spotify playlist ID",
            )
        }
        val token = SpotifyAuth.ensureValidToken(context)
        if (token == null) {
            return@withContext SpotifyCollectionDetailsResult(
                id = cleanId,
                title = titleHint,
                subtitle = "Spotify",
                imageUrl = imageHint,
                errorMessage = if (SpotifyAuth.isSessionExpired) "Spotify session expired — reconnect in Settings" else "Not signed in to Spotify",
            )
        }

        val myUsername = runCatching {
            val cachedUser = context.getSharedPreferences("spotify_prefs_cache", Context.MODE_PRIVATE)
                .getString("username", null)
            cachedUser?.takeIf { it.isNotBlank() } ?: executeGql(token, "profileAttributes", JSONObject(), context)
                ?.optJSONObject("data")?.optJSONObject("me")?.optJSONObject("profile")?.optString("username", "")?.also { u ->
                    if (u.isNotBlank()) {
                        context.getSharedPreferences("spotify_prefs_cache", Context.MODE_PRIVATE)
                            .edit().putString("username", u).apply()
                    }
                }
        }.getOrNull().orEmpty()

        val songs = mutableListOf<JioSaavnSong>()
        val trackUids = mutableMapOf<String, String>()
        val unplayableIds = linkedSetOf<String>()
        var resolvedTitle = titleHint
        var resolvedOwner = "Spotify"
        var resolvedImage = imageHint
        var resolvedDesc = ""
        var canEdit = false
        var totalCount = 0
        var offset = 0
        val pageSize = 100
        val maxTracks = 500
        var failed = false

        while (offset < maxTracks) {
            val vars = JSONObject().apply {
                put("uri", "spotify:playlist:$cleanId")
                put("offset", offset)
                put("limit", pageSize)
                put("enableWatchFeedEntrypoint", false)
            }
            val json = executeGql(token, "fetchPlaylist", vars, context)
            if (json == null) {
                if (offset == 0) failed = true
                break
            }
            val plRoot = json.optJSONObject("data")?.optJSONObject("playlistV2")
            if (plRoot == null) {
                if (offset == 0) failed = true
                break
            }
            if (offset == 0) {
                resolvedTitle = plRoot.optString("name", "").trim().ifBlank { titleHint }
                resolvedDesc = spotifyPlainText(plRoot.optString("description", ""))
                val ownerData = plRoot.optJSONObject("ownerV2")?.optJSONObject("data")
                val ownerName = ownerData?.optString("name", "")?.trim().orEmpty()
                val ownerUsername = ownerData?.optString("username", "")?.trim().orEmpty()
                if (ownerName.isNotBlank()) resolvedOwner = ownerName
                val imagesArr = plRoot.optJSONObject("images")?.optJSONArray("items")
                val fetchedCover = pickBestSourceUrl(imagesArr?.optJSONObject(0)?.optJSONArray("sources"))
                if (fetchedCover.isNotBlank()) resolvedImage = fetchedCover
                val capNode = plRoot.optJSONObject("baseCapabilities")
                val collab = plRoot.optBoolean("collaborative", false)
                canEdit = if (capNode != null && capNode.has("canEditItems")) {
                    capNode.optBoolean("canEditItems", false) && !collab
                } else {
                    !collab && myUsername.isNotBlank() && ownerUsername.equals(myUsername, ignoreCase = true)
                }
            }
            val content = plRoot.optJSONObject("content")
            if (offset == 0) totalCount = content?.optInt("totalCount", 0) ?: 0
            val items = content?.optJSONArray("items") ?: break
            if (items.length() == 0) break

            for (i in 0 until items.length()) {
                val elem = items.optJSONObject(i) ?: continue
                val wrapper = elem.optJSONObject("itemV2") ?: continue
                val data = wrapper.optJSONObject("data") ?: continue
                val uri = wrapper.optString("_uri").ifBlank { wrapper.optString("uri") }
                val song = parseGqlTrack(data, uri, fallbackCover = resolvedImage, context = context) ?: continue
                if (!isGqlTrackPlayable(data)) {
                    unplayableIds.add(song.id)
                }
                val uid = elem.optString("uid").takeIf { it.isNotBlank() } ?: wrapper.optString("uid").takeIf { it.isNotBlank() }
                if (!uid.isNullOrBlank()) trackUids[song.id] = uid
                songs.add(song)
            }
            offset += items.length()
            if (items.length() < pageSize || (totalCount > 0 && offset >= totalCount)) break
        }

        val errorMsg = when {
            failed && System.currentTimeMillis() < gqlCooldownUntilMs -> "Spotify rate limit reached — please wait a few seconds and retry"
            failed -> "Could not load Spotify playlist right now"
            else -> null
        }

        SpotifyCollectionDetailsResult(
            id = cleanId,
            title = resolvedTitle,
            subtitle = resolvedOwner,
            imageUrl = resolvedImage,
            description = resolvedDesc,
            isAlbum = false,
            canEditItems = canEdit,
            canEditDetails = canEdit,
            canDelete = canEdit,
            totalCount = if (totalCount > 0) totalCount else songs.size,
            tracks = songs,
            trackUids = trackUids,
            unplayableTrackIds = unplayableIds,
            errorMessage = errorMsg,
        )
    }

    /**
     * Fetches tracks of any public/remote Spotify playlist without overwriting Saved Library prefs.
     */
    suspend fun fetchRemotePlaylistTracks(
        context: Context,
        playlistId: String,
        limit: Int = 100,
    ): List<JioSaavnSong> = fetchRemotePlaylistDetails(context, playlistId).tracks

    /**
     * Fetches full Spotify Album details & tracks (paginated, Meld getAlbum parity).
     */
    suspend fun fetchRemoteAlbumDetails(
        context: Context,
        albumId: String,
        titleHint: String = "Album",
        imageHint: String = "",
    ): SpotifyCollectionDetailsResult = withContext(Dispatchers.IO) {
        val cleanId = albumId.removePrefix("spotify_album_").removePrefix("spotify:album:").trim()
        if (cleanId.isBlank()) {
            return@withContext SpotifyCollectionDetailsResult(
                id = albumId,
                title = titleHint,
                subtitle = "Spotify",
                imageUrl = imageHint,
                isAlbum = true,
                errorMessage = "Invalid Spotify album ID",
            )
        }
        val token = SpotifyAuth.ensureValidToken(context)
        if (token == null) {
            return@withContext SpotifyCollectionDetailsResult(
                id = cleanId,
                title = titleHint,
                subtitle = "Spotify",
                imageUrl = imageHint,
                isAlbum = true,
                errorMessage = if (SpotifyAuth.isSessionExpired) "Spotify session expired — reconnect in Settings" else "Not signed in to Spotify",
            )
        }

        val songs = mutableListOf<JioSaavnSong>()
        val unplayableIds = linkedSetOf<String>()
        var resolvedTitle = titleHint
        var resolvedArtists = "Spotify"
        var resolvedCover = imageHint
        var totalCount = 0
        var offset = 0
        val pageSize = 50
        val maxTracks = 300
        var failed = false

        while (offset < maxTracks) {
            val vars = JSONObject().apply {
                put("uri", "spotify:album:$cleanId")
                put("locale", "")
                put("offset", offset)
                put("limit", pageSize)
            }
            val json = executeGql(token, "getAlbum", vars, context)
            if (json == null) {
                if (offset == 0) failed = true
                break
            }
            val albumUnion = json.optJSONObject("data")?.optJSONObject("albumUnion")
            if (albumUnion == null) {
                if (offset == 0) failed = true
                break
            }
            if (offset == 0) {
                resolvedTitle = albumUnion.optString("name", "").trim().ifBlank { titleHint }
                val fetchedCover = pickBestSourceUrl(albumUnion.optJSONObject("coverArt")?.optJSONArray("sources"))
                if (fetchedCover.isNotBlank()) resolvedCover = fetchedCover
                val artArr = albumUnion.optJSONObject("artists")?.optJSONArray("items")
                val artNames = mutableListOf<String>()
                if (artArr != null) {
                    for (a in 0 until artArr.length()) {
                        val aObj = artArr.optJSONObject(a) ?: continue
                        val aName = aObj.optJSONObject("profile")?.optString("name") ?: aObj.optString("name")
                        if (aName.isNotBlank()) artNames.add(aName)
                    }
                }
                if (artNames.isNotEmpty()) resolvedArtists = artNames.joinToString(", ")
            }
            val tracksObj = albumUnion.optJSONObject("tracksV2") ?: albumUnion.optJSONObject("tracks") ?: break
            if (offset == 0) totalCount = tracksObj.optInt("totalCount", 0)
            val items = tracksObj.optJSONArray("items") ?: break
            if (items.length() == 0) break

            for (i in 0 until items.length()) {
                val trackObj = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                val song = parseGqlTrack(
                    trackData = trackObj,
                    fallbackAlbumId = "spotify_album_$cleanId",
                    fallbackAlbumName = resolvedTitle,
                    fallbackCover = resolvedCover,
                    context = context,
                ) ?: continue
                if (!isGqlTrackPlayable(trackObj)) {
                    unplayableIds.add(song.id)
                }
                songs.add(song)
            }
            offset += items.length()
            if (items.length() < pageSize || (totalCount > 0 && offset >= totalCount)) break
        }

        val distinctSongs = songs.distinctBy { it.id }
        val errorMsg = when {
            failed && System.currentTimeMillis() < gqlCooldownUntilMs -> "Spotify rate limit reached — please wait a few seconds and retry"
            failed -> "Could not load Spotify album right now"
            else -> null
        }

        SpotifyCollectionDetailsResult(
            id = cleanId,
            title = resolvedTitle,
            subtitle = resolvedArtists,
            imageUrl = resolvedCover,
            isAlbum = true,
            totalCount = if (totalCount > 0) totalCount else distinctSongs.size,
            tracks = distinctSongs,
            unplayableTrackIds = unplayableIds,
            errorMessage = errorMsg,
        )
    }

    /**
     * Fetches tracks of any public/remote Spotify album without overwriting Saved Library prefs.
     */
    suspend fun fetchRemoteAlbumTracks(
        context: Context,
        albumId: String,
        limit: Int = 50,
    ): List<JioSaavnSong> = fetchRemoteAlbumDetails(context, albumId).tracks

    internal fun parseHomeFeedJson(root: JSONObject): List<SpotifyHomeShelf> {
        val sections = root.optJSONObject("data")
            ?.optJSONObject("home")
            ?.optJSONObject("sectionContainer")
            ?.optJSONObject("sections")
            ?.optJSONArray("items")
            ?: return emptyList()

        val result = mutableListOf<SpotifyHomeShelf>()
        for (i in 0 until sections.length()) {
            val section = sections.optJSONObject(i) ?: continue
            val sectionData = section.optJSONObject("data") ?: continue
            val typeName = sectionData.optString("__typename", "")
            val titleObj = sectionData.optJSONObject("title")
            val rawTitle = titleObj?.optString("transformedLabel")
                ?.ifBlank { titleObj.optString("text") }
                .orEmpty()
                .trim()
            val isCompact = typeName.contains("Shorts", ignoreCase = true)
            val title = rawTitle.ifBlank { if (isCompact) "Jump back in" else continue }
            val sectionId = section.optString("uri").ifBlank { "home_sec_$i" }

            val itemsArr = section.optJSONObject("sectionItems")?.optJSONArray("items") ?: continue
            val cards = mutableListOf<SpotifyCatalogCard>()
            for (j in 0 until itemsArr.length()) {
                val elem = itemsArr.optJSONObject(j) ?: continue
                val content = elem.optJSONObject("content") ?: elem
                val dataNode = content.optJSONObject("data") ?: content
                val uri = content.optString("uri")
                    .ifBlank { elem.optString("uri") }
                    .ifBlank { dataNode.optString("uri") }
                    .ifBlank { dataNode.optString("_uri") }
                parseCatalogCard(dataNode, uri)?.let(cards::add)
            }
            if (cards.isNotEmpty()) {
                result.add(
                    SpotifyHomeShelf(
                        id = sectionId,
                        title = title,
                        isCompactGrid = isCompact,
                        items = cards,
                    ),
                )
            }
        }
        return result
    }

    internal fun parseSearchDesktopJson(root: JSONObject): SpotifySearchCatalog {
        val searchV2 = root.optJSONObject("data")?.optJSONObject("searchV2") ?: return SpotifySearchCatalog()

        val tracks = mutableListOf<JioSaavnSong>()
        val tracksArr = searchV2.optJSONObject("tracksV2")?.optJSONArray("items")
        if (tracksArr != null) {
            for (i in 0 until tracksArr.length()) {
                val wrapper = tracksArr.optJSONObject(i)?.optJSONObject("item") ?: continue
                val data = wrapper.optJSONObject("data") ?: continue
                val uri = wrapper.optString("_uri").ifBlank { wrapper.optString("uri") }
                parseGqlTrack(data, uri)?.let(tracks::add)
            }
        }

        val albums = mutableListOf<SpotifyCatalogCard>()
        val albumsArr = searchV2.optJSONObject("albumsV2")?.optJSONArray("items")
        if (albumsArr != null) {
            for (i in 0 until albumsArr.length()) {
                val elem = albumsArr.optJSONObject(i) ?: continue
                val data = elem.optJSONObject("data") ?: continue
                val uri = elem.optString("uri").ifBlank { data.optString("uri") }
                parseCatalogCard(data, uri, forcedType = SpotifyCardType.ALBUM)?.let(albums::add)
            }
        }

        val artists = mutableListOf<SpotifyCatalogCard>()
        val artistsArr = searchV2.optJSONObject("artists")?.optJSONArray("items")
        if (artistsArr != null) {
            for (i in 0 until artistsArr.length()) {
                val elem = artistsArr.optJSONObject(i) ?: continue
                val data = elem.optJSONObject("data") ?: continue
                val uri = elem.optString("uri").ifBlank { data.optString("uri") }
                parseCatalogCard(data, uri, forcedType = SpotifyCardType.ARTIST)?.let(artists::add)
            }
        }

        val playlists = mutableListOf<SpotifyCatalogCard>()
        val playlistsArr = searchV2.optJSONObject("playlists")?.optJSONArray("items")
        if (playlistsArr != null) {
            for (i in 0 until playlistsArr.length()) {
                val elem = playlistsArr.optJSONObject(i) ?: continue
                val data = elem.optJSONObject("data") ?: continue
                val uri = elem.optString("uri").ifBlank { data.optString("uri") }
                parseCatalogCard(data, uri, forcedType = SpotifyCardType.PLAYLIST)?.let(playlists::add)
            }
        }

        return SpotifySearchCatalog(
            tracks = tracks,
            albums = albums,
            artists = artists,
            playlists = playlists,
        )
    }

    private fun parseCatalogCard(
        data: JSONObject,
        uri: String,
        forcedType: SpotifyCardType? = null,
    ): SpotifyCatalogCard? {
        val typeName = data.optString("__typename", "")
        val resolvedType = forcedType ?: when {
            uri.contains(":track:") || typeName.equals("Track", ignoreCase = true) -> SpotifyCardType.TRACK
            uri.contains(":album:") || typeName.equals("Album", ignoreCase = true) -> SpotifyCardType.ALBUM
            uri.contains(":artist:") || typeName.equals("Artist", ignoreCase = true) -> SpotifyCardType.ARTIST
            uri.contains(":playlist:") || uri.contains(":collection") || typeName.equals("Playlist", ignoreCase = true) -> SpotifyCardType.PLAYLIST
            else -> return null
        }

        return when (resolvedType) {
            SpotifyCardType.TRACK -> {
                val song = parseGqlTrack(data, uri) ?: return null
                SpotifyCatalogCard(
                    id = song.id,
                    title = song.name,
                    subtitle = song.artist,
                    imageUrl = song.imageUrl,
                    type = SpotifyCardType.TRACK,
                    song = song,
                )
            }

            SpotifyCardType.ALBUM -> {
                val id = uri.substringAfterLast(":").ifBlank { data.optString("uri").substringAfterLast(":") }
                val title = data.optString("name", "").trim()
                if (id.isBlank() || title.isBlank()) return null
                val artistsArr = data.optJSONObject("artists")?.optJSONArray("items")
                val artistNames = mutableListOf<String>()
                if (artistsArr != null) {
                    for (a in 0 until artistsArr.length()) {
                        val aObj = artistsArr.optJSONObject(a) ?: continue
                        val aName = aObj.optJSONObject("profile")?.optString("name") ?: aObj.optString("name")
                        if (aName.isNotBlank()) artistNames.add(aName)
                    }
                }
                val cover = pickBestSourceUrl(data.optJSONObject("coverArt")?.optJSONArray("sources"))
                SpotifyCatalogCard(
                    id = id,
                    title = title,
                    subtitle = artistNames.joinToString(", ").ifBlank { "Album" },
                    imageUrl = cover,
                    type = SpotifyCardType.ALBUM,
                )
            }

            SpotifyCardType.ARTIST -> {
                val id = uri.substringAfterLast(":").ifBlank { data.optString("uri").substringAfterLast(":") }
                val name = data.optJSONObject("profile")?.optString("name")?.ifBlank { data.optString("name") }
                    ?.trim().orEmpty()
                if (id.isBlank() || name.isBlank()) return null
                val avatar = pickBestSourceUrl(
                    data.optJSONObject("visuals")?.optJSONObject("avatarImage")?.optJSONArray("sources"),
                )
                SpotifyCatalogCard(
                    id = id,
                    title = name,
                    subtitle = "Artist",
                    imageUrl = avatar,
                    type = SpotifyCardType.ARTIST,
                )
            }

            SpotifyCardType.PLAYLIST -> {
                val isLikedShortcut = uri.contains(":collection") || data.optString("__typename").contains("PseudoPlaylist", ignoreCase = true)
                val id = if (isLikedShortcut) "liked_songs" else uri.substringAfterLast(":").ifBlank { data.optString("uri").substringAfterLast(":") }
                val name = data.optString("name", "").trim().ifBlank { if (isLikedShortcut) "Liked Songs" else "" }
                if (id.isBlank() || name.isBlank()) return null
                val owner = data.optJSONObject("ownerV2")?.optJSONObject("data")?.optString("name").orEmpty()
                val imagesArr = data.optJSONObject("images")?.optJSONArray("items")
                val cover = pickBestSourceUrl(imagesArr?.optJSONObject(0)?.optJSONArray("sources"))
                SpotifyCatalogCard(
                    id = id,
                    title = name,
                    subtitle = owner.ifBlank { if (isLikedShortcut) "Spotify" else "Playlist" },
                    imageUrl = cover,
                    type = SpotifyCardType.PLAYLIST,
                )
            }
        }
    }

    private fun pickBestSourceUrl(sources: org.json.JSONArray?): String {
        if (sources == null || sources.length() == 0) return ""
        var bestUrl = ""
        var bestArea = -1L
        for (i in 0 until sources.length()) {
            val src = sources.optJSONObject(i) ?: continue
            val u = src.optString("url", "")
            val area = src.optLong("width", 0L) * src.optLong("height", 0L)
            if (u.isNotBlank() && area >= bestArea) {
                bestArea = area
                bestUrl = u
            }
        }
        return bestUrl
    }

    /**
     * Adds or removes a Spotify track from the user's Spotify Liked Songs via GQL `addToLibrary` / `removeFromLibrary`.
     */
    suspend fun setTrackLikedOnSpotify(
        context: Context,
        spotifyTrackId: String,
        liked: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        SpotifyHashSync.ensureCachedLoaded(context)
        val cleanId = spotifyTrackId.removePrefix("spotify_").removePrefix("spotify:track:").trim()
        if (cleanId.isBlank() || System.currentTimeMillis() < gqlCooldownUntilMs) return@withContext false
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext false

        val opName = if (liked) "addToLibrary" else "removeFromLibrary"
        val vars = JSONObject().apply {
            put("libraryItemUris", org.json.JSONArray().apply { put("spotify:track:$cleanId") })
        }
        val json = executeGql(token, opName, vars, context = context, isMutation = true)
        json != null
    }

    /**
     * Brings in Spotify Liked Songs to Lytrix Favorites, flushes pending outbox votes first, and pushes to YouTube Music when signed in.
     */
    suspend fun syncLikesTwoWay(context: Context): Int = withContext(Dispatchers.IO) {
        com.musicplayer.lytrix.spotify.likes.SpotifyLikeOutbox.flush(context)
        val prefs = SpotifyPreferencesManager.getInstance(context)
        val pullLikes = SpotifyPreferencesManager.isLikesPullEnabled(context)
        val pushToYt = SpotifyPreferencesManager.isLikesToYtEnabled(context)
        val spotifyLiked = if (pullLikes || pushToYt) fetchLikedSongs(context) else emptyList()
        var importedCount = 0

        if (pullLikes && spotifyLiked.isNotEmpty()) {
            val likedPrefs = context.getSharedPreferences("online_liked_songs", Context.MODE_PRIVATE)
            val currentSet = likedPrefs.getStringSet("liked_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
            val editor = likedPrefs.edit()
            spotifyLiked.forEach { song ->
                if (currentSet.add(song.id)) {
                    importedCount++
                    val obj = JSONObject().apply {
                        put("id", song.id)
                        put("title", song.name)
                        put("name", song.name)
                        put("subtitle", song.artist)
                        put("artist", song.artist)
                        put("image", song.imageUrl)
                        put("imageUrl", song.imageUrl)
                        put("image_url", song.imageUrl)
                        put("url", "")
                        put("downloadUrl", "")
                        put("stream_url", "")
                    }
                    editor.putString("song_data_${song.id}", obj.toString())
                }
            }
            editor.putStringSet("liked_ids", currentSet).apply()
        }

        if (pushToYt && spotifyLiked.isNotEmpty() && com.musicplayer.lytrix.innertube.YouTube.cookie != null) {
            val ytSyncPrefs = context.getSharedPreferences("spotify_yt_liked_synced", Context.MODE_PRIVATE)
            val alreadySynced = ytSyncPrefs.getStringSet("synced_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
            var pushedCount = 0
            for (song in spotifyLiked) {
                if (song.id in alreadySynced) continue
                val cachedYt = SpotifyTrackResolver.getCurrentMatchId(context, song.id)
                val ytId = if (!cachedYt.isNullOrBlank() && !cachedYt.startsWith("spotify_")) {
                    cachedYt
                } else {
                    if (pushedCount >= 25) break
                    SpotifyTrackResolver.resolveToYouTubeId(context, song.name, song.artist, song.id)
                }
                if (ytId.isNotBlank() && !ytId.startsWith("spotify_")) {
                    val res = com.musicplayer.lytrix.innertube.YouTube.likeVideo(ytId, true)
                    if (res.isSuccess) {
                        alreadySynced.add(song.id)
                        pushedCount++
                    }
                }
            }
            ytSyncPrefs.edit().putStringSet("synced_ids", alreadySynced).apply()
        }

        prefs.setLastLikesSyncAt(System.currentTimeMillis())
        importedCount
    }

    /**
     * Mirrors a single in-app like/unlike of a Spotify track to YouTube Music when signed in.
     * Matching Meld: liking on YouTube requires `Send likes to YouTube Music` ON; unliking removes if previously matched.
     */
    suspend fun syncSingleLikeToYouTube(
        context: Context,
        spotifyTrackId: String,
        title: String,
        artist: String,
        liked: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!spotifyTrackId.startsWith("spotify_")) return@withContext false
        if (com.musicplayer.lytrix.innertube.YouTube.cookie == null) return@withContext false
        val pushToYt = SpotifyPreferencesManager.isLikesToYtEnabled(context)
        if (liked && !pushToYt) return@withContext false

        val cachedYt = SpotifyTrackResolver.getCurrentMatchId(context, spotifyTrackId)
        val ytId = if (!cachedYt.isNullOrBlank() && !cachedYt.startsWith("spotify_")) {
            cachedYt
        } else if (liked && title.isNotBlank()) {
            SpotifyTrackResolver.resolveToYouTubeId(context, title, artist, spotifyTrackId)
        } else {
            ""
        }
        if (ytId.isBlank() || ytId.startsWith("spotify_")) return@withContext false
        val ok = com.musicplayer.lytrix.innertube.YouTube.likeVideo(ytId, liked).isSuccess
        if (ok) {
            val ytSyncPrefs = context.getSharedPreferences("spotify_yt_liked_synced", Context.MODE_PRIVATE)
            val set = ytSyncPrefs.getStringSet("synced_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
            if (liked) set.add(spotifyTrackId) else set.remove(spotifyTrackId)
            ytSyncPrefs.edit().putStringSet("synced_ids", set).apply()
        }
        ok
    }

    /**
     * Returns editable Spotify playlists in the user's account (uses Meld's GQL `editablePlaylists` first, falling back to `libraryV3`).
     */
    suspend fun getEditableSpotifyPlaylists(context: Context): List<SpotifyPlaylistItem> = withContext(Dispatchers.IO) {
        val token = SpotifyAuth.ensureValidToken(context)
        if (!token.isNullOrBlank()) {
            val vars = JSONObject().apply {
                put("filters", org.json.JSONArray().apply { put("Playlists") })
                put("order", JSONObject.NULL)
                put("textFilter", "")
                put("features", org.json.JSONArray().apply {
                    put("LIKED_SONGS"); put("YOUR_EPISODES_V2"); put("PRERELEASES"); put("EVENTS")
                })
                put("limit", 50)
                put("offset", 0)
                put("flatten", true)
                put("expandedFolders", org.json.JSONArray())
                put("folderUri", JSONObject.NULL)
                put("includeFoldersWhenFlattening", false)
            }
            val gql = executeGql(token, "editablePlaylists", vars, context)
            val editableItems = gql?.optJSONObject("data")?.optJSONObject("me")
                ?.optJSONObject("editablePlaylists")?.optJSONArray("items")
            if (editableItems != null && editableItems.length() > 0) {
                val editable = mutableListOf<SpotifyPlaylistItem>()
                for (i in 0 until editableItems.length()) {
                    val elem = editableItems.optJSONObject(i) ?: continue
                    val wrapper = elem.optJSONObject("item") ?: continue
                    if (!wrapper.optString("__typename").contains("Playlist", ignoreCase = true)) continue
                    val data = wrapper.optJSONObject("data") ?: continue
                    val uri = wrapper.optString("_uri").ifBlank { wrapper.optString("uri") }
                    val id = uri.substringAfterLast(":")
                    if (id.isBlank() || id == "collection") continue
                    val name = data.optString("name", "Playlist").trim()
                    val cover = pickBestSourceUrl(data.optJSONObject("images")?.optJSONArray("items")?.optJSONObject(0)?.optJSONArray("sources"))
                    editable.add(SpotifyPlaylistItem(id = id, name = name, coverUrl = cover, songCount = -1, source = "Spotify"))
                }
                if (editable.isNotEmpty()) return@withContext editable
            }
        }
        val fetched = fetchPlaylists(context)
        if (fetched.isNotEmpty()) return@withContext fetched
        val plMeta = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
        val srcPrefs = context.getSharedPreferences("playlist_source", Context.MODE_PRIVATE)
        val idPrefs = context.getSharedPreferences("playlist_ids", Context.MODE_PRIVATE)
        val coverPrefs = context.getSharedPreferences("playlist_covers", Context.MODE_PRIVATE)
        plMeta.getStringSet("names", emptySet()).orEmpty()
            .filter { srcPrefs.getString(it, "")?.equals("Spotify", ignoreCase = true) == true }
            .mapNotNull { name ->
                val id = idPrefs.getString(name, null)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                SpotifyPlaylistItem(
                    id = id,
                    name = name,
                    coverUrl = coverPrefs.getString(name, "") ?: "",
                    songCount = plMeta.getInt("count_$name", -1),
                    source = "Spotify",
                )
            }
    }

    /**
     * Adds a Spotify track to an existing Spotify playlist via GQL `addToPlaylist`.
     */
    suspend fun addTrackToSpotifyPlaylist(
        context: Context,
        playlistId: String,
        spotifyTrackId: String,
    ): Boolean = withContext(Dispatchers.IO) {
        SpotifyHashSync.ensureCachedLoaded(context)
        val cleanPl = playlistId.removePrefix("spotify_playlist_").removePrefix("spotify:playlist:").trim()
        val cleanTrack = spotifyTrackId.removePrefix("spotify_").removePrefix("spotify:track:").trim()
        if (cleanPl.isBlank() || cleanTrack.isBlank() || System.currentTimeMillis() < gqlCooldownUntilMs) {
            return@withContext false
        }
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext false
        val vars = JSONObject().apply {
            put("playlistUri", "spotify:playlist:$cleanPl")
            put("playlistItemUris", org.json.JSONArray().apply { put("spotify:track:$cleanTrack") })
            put("newPosition", JSONObject().apply {
                put("moveType", "BOTTOM_OF_PLAYLIST")
                put("fromUid", JSONObject.NULL)
            })
        }
        executeGql(token, "addToPlaylist", vars, context = context, isMutation = true) != null
    }

    suspend fun removeTrackFromSpotifyPlaylist(
        context: Context,
        playlistId: String,
        trackUid: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanPl = playlistId.removePrefix("spotify_playlist_").removePrefix("spotify:playlist:").trim()
        if (cleanPl.isBlank() || trackUid.isBlank() || System.currentTimeMillis() < gqlCooldownUntilMs) {
            return@withContext false
        }
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext false
        val vars = JSONObject().apply {
            put("playlistUri", "spotify:playlist:$cleanPl")
            put("uids", org.json.JSONArray().apply { put(trackUid) })
        }
        executeGql(token, "removeFromPlaylist", vars, context = context, isMutation = true) != null
    }

    suspend fun moveTrackInSpotifyPlaylist(
        context: Context,
        playlistId: String,
        fromUid: String,
        beforeUid: String?,
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanPl = playlistId.removePrefix("spotify_playlist_").removePrefix("spotify:playlist:").trim()
        if (cleanPl.isBlank() || fromUid.isBlank() || System.currentTimeMillis() < gqlCooldownUntilMs) {
            return@withContext false
        }
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext false
        val vars = JSONObject().apply {
            put("playlistUri", "spotify:playlist:$cleanPl")
            put("uids", org.json.JSONArray().apply { put(fromUid) })
            put("newPosition", JSONObject().apply {
                put("moveType", if (beforeUid != null) "BEFORE_UID" else "BOTTOM_OF_PLAYLIST")
                put("fromUid", beforeUid ?: JSONObject.NULL)
            })
        }
        executeGql(token, "moveItemsInPlaylist", vars, context = context, isMutation = true) != null
    }

    suspend fun editSpotifyPlaylistDetails(
        context: Context,
        playlistId: String,
        name: String? = null,
        description: String? = null,
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanPl = playlistId.removePrefix("spotify_playlist_").removePrefix("spotify:playlist:").trim()
        if (cleanPl.isBlank() || (name == null && description == null)) return@withContext false
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext false
        val clientToken = com.musicplayer.lytrix.spotify.canvas.SpotifyCanvas.getClientTokenSync()
            ?: runCatching { com.musicplayer.lytrix.spotify.canvas.SpotifyCanvas.getClientToken() }.getOrNull()
        val op = JSONObject().apply {
            put("kind", "UPDATE_LIST_ATTRIBUTES")
            put("updateListAttributes", JSONObject().apply {
                put("newAttributes", JSONObject().apply {
                    put("values", JSONObject().apply {
                        if (name != null) put("name", name)
                        if (!description.isNullOrEmpty()) put("description", description)
                    })
                    if (description?.isEmpty() == true) {
                        put("noValue", org.json.JSONArray().apply { put("LIST_DESCRIPTION") })
                    }
                })
            })
        }
        val body = JSONObject().apply {
            put("deltas", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("ops", org.json.JSONArray().apply { put(op) })
                    put("info", JSONObject().apply {
                        put("source", JSONObject().apply { put("client", "WEBPLAYER") })
                    })
                })
            })
        }
        try {
            val conn = URL("https://spclient.wg.spotify.com/playlist/v2/playlist/$cleanPl/changes")
                .openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 12_000
            conn.readTimeout = 12_000
            conn.doOutput = true
            conn.setRequestProperty("Authorization", "Bearer $token")
            if (!clientToken.isNullOrBlank()) conn.setRequestProperty("Client-Token", clientToken)
            conn.setRequestProperty("Origin", "https://open.spotify.com")
            conn.setRequestProperty("Referer", "https://open.spotify.com/")
            conn.setRequestProperty("app-platform", "WebPlayer")
            conn.setRequestProperty("spotify-app-version", "1.2.62.476.g2ad6e7f3")
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.outputStream.use { os -> os.write(body.toString().toByteArray(Charsets.UTF_8)) }
            conn.responseCode in 200..299
        } catch (e: Exception) {
            Timber.w(e, "SpotifyRepository: editSpotifyPlaylistDetails failed for $cleanPl")
            false
        }
    }

    /**
     * Saves or removes a Spotify album or playlist in the user's Spotify account too.
     */
    suspend fun setSpotifyCollectionInAccount(
        context: Context,
        collectionId: String,
        isAlbum: Boolean,
        save: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        SpotifyHashSync.ensureCachedLoaded(context)
        val cleanId = collectionId
            .removePrefix("spotify_album_")
            .removePrefix("spotify_playlist_")
            .removePrefix("spotify:album:")
            .removePrefix("spotify:playlist:")
            .trim()
        if (cleanId.isBlank() || cleanId == "liked_songs" || System.currentTimeMillis() < gqlCooldownUntilMs) {
            return@withContext false
        }
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext false
        if (isAlbum) {
            val opName = if (save) "addToLibrary" else "removeFromLibrary"
            val vars = JSONObject().apply {
                put("libraryItemUris", org.json.JSONArray().apply { put("spotify:album:$cleanId") })
            }
            return@withContext executeGql(token, opName, vars, context = context, isMutation = true) != null
        }

        val clientToken = com.musicplayer.lytrix.spotify.canvas.SpotifyCanvas.getClientTokenSync()
            ?: runCatching { com.musicplayer.lytrix.spotify.canvas.SpotifyCanvas.getClientToken() }.getOrNull()

        // Playlist follow / unfollow / delete via Meld's playlistV2 rootlist endpoint
        val cachedUsername = context.getSharedPreferences("spotify_prefs_cache", Context.MODE_PRIVATE)
            .getString("username", null)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val accountId = cachedUsername ?: executeGql(token, "profileAttributes", JSONObject(), context)
            ?.optJSONObject("data")?.optJSONObject("me")?.optJSONObject("profile")?.optString("username", "")
            .orEmpty().trim().also { resolved ->
                if (resolved.isNotBlank()) {
                    context.getSharedPreferences("spotify_prefs_cache", Context.MODE_PRIVATE)
                        .edit().putString("username", resolved).apply()
                }
            }
        if (accountId.isBlank()) return@withContext false

        val encodedUser = URLEncoder.encode(accountId, "UTF-8").replace("+", "%20")
        val opPayload = JSONObject().apply {
            if (save) {
                put("kind", "ADD")
                put("add", JSONObject().apply {
                    put("items", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("uri", "spotify:playlist:$cleanId")
                            put("attributes", JSONObject().apply { put("timestamp", System.currentTimeMillis().toString()) })
                        })
                    })
                    put("addFirst", true)
                })
            } else {
                put("kind", "REM")
                put("rem", JSONObject().apply {
                    put("items", org.json.JSONArray().apply {
                        put(JSONObject().apply { put("uri", "spotify:playlist:$cleanId") })
                    })
                    put("itemsAsKey", true)
                })
            }
        }
        val body = JSONObject().apply {
            put("deltas", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("ops", org.json.JSONArray().apply { put(opPayload) })
                    put("info", JSONObject().apply {
                        put("source", JSONObject().apply { put("client", "WEBPLAYER") })
                    })
                })
            })
        }
        try {
            val conn = URL("https://spclient.wg.spotify.com/playlist/v2/user/$encodedUser/rootlist/changes")
                .openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 12_000
            conn.readTimeout = 12_000
            conn.doOutput = true
            conn.setRequestProperty("Authorization", "Bearer $token")
            if (!clientToken.isNullOrBlank()) {
                conn.setRequestProperty("Client-Token", clientToken)
            }
            conn.setRequestProperty("Origin", "https://open.spotify.com")
            conn.setRequestProperty("Referer", "https://open.spotify.com/")
            conn.setRequestProperty("app-platform", "WebPlayer")
            conn.setRequestProperty("spotify-app-version", "1.2.96.390.gd46a85db")
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.outputStream.use { os -> os.write(body.toString().toByteArray(Charsets.UTF_8)) }
            conn.responseCode in 200..299
        } catch (e: Exception) {
            Timber.w(e, "SpotifyRepository: setSpotifyCollectionInAccount failed for $cleanId")
            false
        }
    }

    /**
     * Meld v1.1.0: tracks marked unplayable on Spotify still resolve & play from YouTube Music,
     * so only tracks with no YouTube match are counted as missing.
     */
    fun collectMissingOnYouTubeIds(
        context: Context,
        tracks: List<JioSaavnSong>,
        @Suppress("UNUSED_PARAMETER") unplayableIds: Set<String> = emptySet(),
    ): Set<String> {
        val spotifyIds = tracks.mapNotNull { it.id.takeIf { id -> id.startsWith("spotify_") } }
        return SpotifyTrackResolver.collectMissingOnYouTubeIds(context, spotifyIds)
    }

    fun countMissingOnYouTube(
        context: Context,
        tracks: List<JioSaavnSong>,
        unplayableIds: Set<String> = emptySet(),
    ): Int = collectMissingOnYouTubeIds(context, tracks, unplayableIds).size

    /**
     * Records a local playback timestamp for a collection so "Recently played" library sort
     * floats played playlists/albums (both Spotify & YouTube/Custom) to the top (Meld v1.1.0).
     */
    fun isSpotifyArtistFollowed(context: Context, rawArtistId: String): Boolean {
        val cleanId = rawArtistId.removePrefix("spotify_artist_").removePrefix("spotify:artist:").trim()
        if (cleanId.isBlank()) return false
        return getCachedFollowedArtists(context).any { it.id == cleanId }
    }

    suspend fun setSpotifyArtistFollowed(
        context: Context,
        rawArtistId: String,
        follow: Boolean,
        artistName: String = "",
        coverUrl: String = "",
    ): Boolean = withContext(Dispatchers.IO) {
        SpotifyHashSync.ensureCachedLoaded(context)
        val cleanId = rawArtistId.removePrefix("spotify_artist_").removePrefix("spotify:artist:").trim()
        if (cleanId.isBlank() || System.currentTimeMillis() < gqlCooldownUntilMs) return@withContext false
        val token = SpotifyAuth.ensureValidToken(context) ?: return@withContext false
        val opName = if (follow) "addToLibrary" else "removeFromLibrary"
        val vars = JSONObject().apply {
            put("libraryItemUris", org.json.JSONArray().apply { put("spotify:artist:$cleanId") })
        }
        val ok = executeGql(token, opName, vars, context = context, isMutation = true) != null
        if (ok) {
            runCatching {
                val prefs = context.getSharedPreferences("spotify_followed_artists_cache", Context.MODE_PRIVATE)
                val current = getCachedFollowedArtists(context).toMutableList()
                current.removeAll { it.id == cleanId }
                if (follow && artistName.isNotBlank()) {
                    current.add(0, SpotifyPlaylistItem(id = cleanId, name = artistName, coverUrl = coverUrl, songCount = -1, source = "Spotify"))
                }
                val arr = org.json.JSONArray()
                current.forEach { a ->
                    arr.put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("cover", a.coverUrl)
                    })
                }
                prefs.edit().putString("artists_json", arr.toString()).apply()
            }
        }
        ok
    }

    fun recordCollectionPlayed(context: Context, collectionName: String) {
        val clean = collectionName.trim()
        if (clean.isBlank()) return
        context.getSharedPreferences("playlist_last_played", Context.MODE_PRIVATE)
            .edit()
            .putLong(clean, System.currentTimeMillis())
            .apply()
    }

    /**
     * Meld v1.1.0 Fuller Spotify Artist Page via GQL `queryArtistOverview`:
     * Top Tracks, Albums, Singles & EPs, Compilations, Artist's Playlists, Featured On,
     * Appears On, Related Artists, plain-text Biography, and Monthly Listeners.
     */
    suspend fun fetchArtistOverview(
        context: Context,
        rawArtistId: String,
        nameHint: String = "",
        imageHint: String = "",
    ): SpotifyArtistOverview = withContext(Dispatchers.IO) {
        val cleanId = rawArtistId
            .removePrefix("spotify_artist_")
            .removePrefix("spotify:artist:")
            .trim()
        if (cleanId.isBlank()) {
            return@withContext SpotifyArtistOverview(
                id = rawArtistId,
                name = nameHint.ifBlank { "Artist" },
                imageUrl = imageHint,
                errorMessage = "Invalid Spotify artist ID",
            )
        }
        val token = SpotifyAuth.ensureValidToken(context)
        if (token == null) {
            return@withContext SpotifyArtistOverview(
                id = cleanId,
                name = nameHint.ifBlank { "Artist" },
                imageUrl = imageHint,
                errorMessage = if (SpotifyAuth.isSessionExpired) "Spotify session expired — reconnect in Settings" else "Spotify is paused or not signed in",
            )
        }

        val vars = JSONObject().apply {
            put("uri", "spotify:artist:$cleanId")
            put("locale", "")
            put("includePrerelease", true)
        }
        val json = executeGql(token, "queryArtistOverview", vars, context)
        val root = json?.optJSONObject("data")?.optJSONObject("artistUnion")
        if (root == null) {
            val err = if (System.currentTimeMillis() < gqlCooldownUntilMs) {
                "Spotify rate limit reached — please wait a few seconds and retry"
            } else {
                "Could not load Spotify artist page right now"
            }
            return@withContext SpotifyArtistOverview(
                id = cleanId,
                name = nameHint.ifBlank { "Artist" },
                imageUrl = imageHint,
                errorMessage = err,
            )
        }

        val profile = root.optJSONObject("profile")
        val visuals = root.optJSONObject("visuals")
        val discography = root.optJSONObject("discography")
        val related = root.optJSONObject("relatedContent")

        val resolvedName = profile?.optString("name", "")?.trim()?.ifBlank { null }
            ?: nameHint.ifBlank { "Artist" }
        val avatarUrl = pickBestSourceUrl(visuals?.optJSONObject("avatarImage")?.optJSONArray("sources"))
            .ifBlank { imageHint }
        val headerUrl = pickBestSourceUrl(visuals?.optJSONObject("headerImage")?.optJSONArray("sources"))
            .ifBlank { avatarUrl }
        val bio = spotifyPlainText(profile?.optJSONObject("biography")?.optString("text", "").orEmpty())
        val listeners = root.optJSONObject("stats")?.optLong("monthlyListeners", 0L)?.coerceAtLeast(0L) ?: 0L

        val topTracks = mutableListOf<JioSaavnSong>()
        val topItems = discography?.optJSONObject("topTracks")?.optJSONArray("items")
        if (topItems != null) {
            for (i in 0 until topItems.length()) {
                val trackObj = topItems.optJSONObject(i)?.optJSONObject("track") ?: continue
                parseGqlTrack(trackObj, fallbackCover = avatarUrl, context = context)?.let { topTracks.add(it) }
            }
        }

        val seenReleaseIds = HashSet<String>()
        fun parseReleaseGroup(groupObj: JSONObject?, includeArtistInSubtitle: Boolean = false): List<SpotifyCatalogCard> {
            val out = mutableListOf<SpotifyCatalogCard>()
            val items = groupObj?.optJSONArray("items") ?: return out
            for (i in 0 until items.length()) {
                val releases = items.optJSONObject(i)?.optJSONObject("releases")?.optJSONArray("items") ?: continue
                for (r in 0 until releases.length()) {
                    val rel = releases.optJSONObject(r) ?: continue
                    val uri = rel.optString("uri")
                    if (!uri.startsWith("spotify:album:")) continue
                    val relId = uri.substringAfterLast(':')
                    if (relId.isBlank() || !seenReleaseIds.add(relId)) continue
                    val relTitle = rel.optString("name", "").trim()
                    if (relTitle.isBlank()) continue
                    val relCover = pickBestSourceUrl(rel.optJSONObject("coverArt")?.optJSONArray("sources"))
                    val year = rel.optJSONObject("date")?.optInt("year", 0)?.takeIf { it > 0 }?.toString()
                        ?: rel.optJSONObject("date")?.optString("isoString", "")?.take(4)?.takeIf { it.length == 4 }
                    val relType = rel.optString("type", "").lowercase().replaceFirstChar { it.uppercase() }
                    val subtitle = if (includeArtistInSubtitle) {
                        val artItems = rel.optJSONObject("artists")?.optJSONArray("items")
                        val firstArt = artItems?.optJSONObject(0)?.optJSONObject("profile")?.optString("name")
                            ?: artItems?.optJSONObject(0)?.optString("name")
                        listOfNotNull(firstArt?.takeIf { it.isNotBlank() }, year).joinToString(" • ").ifBlank { "Album" }
                    } else {
                        listOfNotNull(year, relType.takeIf { it.isNotBlank() }).joinToString(" • ").ifBlank { "Album" }
                    }
                    out.add(
                        SpotifyCatalogCard(
                            id = relId,
                            title = relTitle,
                            subtitle = subtitle,
                            imageUrl = relCover,
                            type = SpotifyCardType.ALBUM,
                        ),
                    )
                }
            }
            return out
        }

        fun parseArtistPlaylists(node: JSONObject?): List<SpotifyCatalogCard> {
            val out = mutableListOf<SpotifyCatalogCard>()
            val items = node?.optJSONArray("items") ?: return out
            val seen = HashSet<String>()
            for (i in 0 until items.length()) {
                val rawItem = items.optJSONObject(i) ?: continue
                val data = rawItem.optJSONObject("data") ?: rawItem
                val typename = data.optString("__typename")
                if (typename.equals("NotFound", ignoreCase = true)) continue
                val uri = data.optString("uri").ifBlank { rawItem.optString("_uri") }
                if (!uri.startsWith("spotify:playlist:")) continue
                val plId = uri.substringAfterLast(':')
                if (plId.isBlank() || !seen.add(plId)) continue
                val plName = data.optString("name", "").trim()
                if (plName.isBlank()) continue
                val plCover = pickBestSourceUrl(
                    data.optJSONObject("images")?.optJSONArray("items")?.optJSONObject(0)?.optJSONArray("sources"),
                )
                val owner = data.optJSONObject("ownerV2")?.optJSONObject("data")?.optString("name", "")?.trim().orEmpty()
                out.add(
                    SpotifyCatalogCard(
                        id = plId,
                        title = plName,
                        subtitle = owner.ifBlank { "Spotify Playlist" },
                        imageUrl = plCover,
                        type = SpotifyCardType.PLAYLIST,
                    ),
                )
            }
            return out
        }

        val albums = parseReleaseGroup(discography?.optJSONObject("albums"))
        val singles = parseReleaseGroup(discography?.optJSONObject("singles"))
        val compilations = parseReleaseGroup(discography?.optJSONObject("compilations"))
        val appearsOn = parseReleaseGroup(related?.optJSONObject("appearsOn"), includeArtistInSubtitle = true)
        val ownPlaylists = parseArtistPlaylists(profile?.optJSONObject("playlistsV2"))
        val featuredOn = (
            parseArtistPlaylists(related?.optJSONObject("featuringV2")) +
                parseArtistPlaylists(related?.optJSONObject("discoveredOnV2"))
            ).distinctBy { it.id }

        val relatedArtists = mutableListOf<SpotifyCatalogCard>()
        val relArtArr = related?.optJSONObject("relatedArtists")?.optJSONArray("items")
        if (relArtArr != null) {
            for (i in 0 until relArtArr.length()) {
                val aObj = relArtArr.optJSONObject(i) ?: continue
                val aUri = aObj.optString("uri")
                if (!aUri.startsWith("spotify:artist:")) continue
                val aId = aUri.substringAfterLast(':')
                val aName = aObj.optJSONObject("profile")?.optString("name", "")?.trim()
                    ?: aObj.optString("name", "").trim()
                if (aId.isBlank() || aName.isBlank()) continue
                val aCover = pickBestSourceUrl(aObj.optJSONObject("visuals")?.optJSONObject("avatarImage")?.optJSONArray("sources"))
                relatedArtists.add(
                    SpotifyCatalogCard(
                        id = aId,
                        title = aName,
                        subtitle = "Artist",
                        imageUrl = aCover,
                        type = SpotifyCardType.ARTIST,
                    ),
                )
            }
        }

        SpotifyArtistOverview(
            id = cleanId,
            name = resolvedName,
            imageUrl = avatarUrl,
            headerImageUrl = headerUrl,
            topTracks = topTracks,
            albums = albums,
            singles = singles,
            compilations = compilations,
            appearsOn = appearsOn,
            playlists = ownPlaylists,
            featuredOn = featuredOn,
            relatedArtists = relatedArtists,
            biography = bio,
            monthlyListeners = listeners,
        )
    }

    private fun parseLibraryDateMs(entry: JSONObject, key: String): Long? {
        val iso = entry.optJSONObject(key)?.optString("isoString")?.takeIf { it.isNotBlank() } ?: return null
        return SpotifyHashSync.parseIsoMillis(iso)
    }

    private val SPOTIFY_HTML_MARKUP = Regex("</?(?:a|b|i|u|em|strong|p|span)(?:\\s[^<>]*)?>", RegexOption.IGNORE_CASE)
    private val SPOTIFY_LINE_BREAK = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val SPOTIFY_HTML_ENTITY = Regex("&(#[0-9]{1,7}|#[xX][0-9a-fA-F]{1,6}|amp|lt|gt|quot|apos|nbsp);")

    /**
     * Ported 1:1 from Meld v1.1.0 `SpotifyParsers.kt`: strips Spotify HTML tags & entities
     * while preserving user-typed `<3` hearts.
     */
    internal fun spotifyPlainText(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(SPOTIFY_LINE_BREAK, "\n")
            .replace(SPOTIFY_HTML_MARKUP, "")
            .replace(SPOTIFY_HTML_ENTITY) { match ->
                val name = match.groupValues[1]
                val decoded = when {
                    name.startsWith("#x", ignoreCase = true) ->
                        name.drop(2).toIntOrNull(16)?.let { codePointToText(it) }
                    name.startsWith("#") ->
                        name.drop(1).toIntOrNull()?.let { codePointToText(it) }
                    name == "amp" -> "&"
                    name == "lt" -> "<"
                    name == "gt" -> ">"
                    name == "quot" -> "\""
                    name == "apos" -> "'"
                    name == "nbsp" -> " "
                    else -> null
                }
                decoded ?: match.value
            }
            .trim()
    }

    private fun codePointToText(code: Int): String? = try {
        if (Character.isValidCodePoint(code) && (code >= 0x20 || code == 0x0A)) {
            String(Character.toChars(code))
        } else null
    } catch (_: Exception) {
        null
    }
}
