package com.musicplayer.lytrix.ui.screens.search

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class SearchLinkPlatform(val label: String) {
    YOUTUBE("YouTube Music"),
    SPOTIFY("Spotify"),
    APPLE_MUSIC("Apple Music"),
}

enum class SearchLinkType(val label: String) {
    TRACK("Track"),
    ALBUM("Album"),
    PLAYLIST("Playlist"),
    ARTIST("Artist"),
}

data class ParsedSearchLink(
    val platform: SearchLinkPlatform,
    val type: SearchLinkType,
    val id: String,
    val rawUrl: String,
    val displayTitle: String,
    val fallbackQuery: String? = null,
)

/**
 * Parses pasted YouTube / YouTube Music, Spotify, and Apple Music URLs (or Spotify URIs)
 * directly from the Search bar so users can open tracks, albums, playlists, and artists in one tap.
 */
object SearchLinkParser {
    private val httpUrlRegex = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
    private val spotifyUriRegex = Regex("""^spotify:(track|album|playlist|artist):([A-Za-z0-9]+)$""", RegexOption.IGNORE_CASE)
    private val spotifyPathRegex = Regex("""^(?:intl-[a-z]{2}/)?(track|album|playlist|artist)/([A-Za-z0-9]+)""", RegexOption.IGNORE_CASE)
    private val appleAlbumOrSongRegex = Regex("""^(?:[a-z]{2}/)?album/(?:([^/]+)/)?(\d+)""", RegexOption.IGNORE_CASE)
    private val applePlaylistRegex = Regex("""^(?:[a-z]{2}/)?playlist/(?:([^/]+)/)?(pl\.[A-Za-z0-9._-]+)""", RegexOption.IGNORE_CASE)
    private val appleArtistRegex = Regex("""^(?:[a-z]{2}/)?artist/(?:([^/]+)/)?(\d+)""", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String): ParsedSearchLink? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        // Handle spotify:track:<id> URI format
        spotifyUriRegex.matchEntire(trimmed)?.let { m ->
            val type = mapType(m.groupValues[1]) ?: return null
            val id = m.groupValues[2]
            return ParsedSearchLink(
                platform = SearchLinkPlatform.SPOTIFY,
                type = type,
                id = id,
                rawUrl = "https://open.spotify.com/${m.groupValues[1].lowercase()}/$id",
                displayTitle = "Spotify ${type.label}",
            )
        }

        val urlCandidate = httpUrlRegex.find(trimmed)?.value?.trimEnd('.', ',', ')', ']') ?: return null
        val uri = runCatching { URI(urlCandidate) }.getOrNull() ?: return null
        val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: return null
        val path = uri.rawPath.orEmpty().trim('/')
        val queryParams = parseQueryParams(uri.rawQuery)

        return when {
            host == "youtu.be" -> {
                val id = path.substringBefore('/').takeIf { it.isNotBlank() } ?: return null
                ParsedSearchLink(
                    platform = SearchLinkPlatform.YOUTUBE,
                    type = SearchLinkType.TRACK,
                    id = id,
                    rawUrl = urlCandidate,
                    displayTitle = "YouTube Track",
                )
            }
            host == "youtube.com" || host == "music.youtube.com" -> parseYouTube(path, queryParams, urlCandidate)
            host == "open.spotify.com" -> parseSpotify(path, urlCandidate)
            host == "music.apple.com" -> parseAppleMusic(path, queryParams, urlCandidate)
            else -> null
        }
    }

    private fun parseYouTube(
        path: String,
        params: Map<String, String>,
        rawUrl: String,
    ): ParsedSearchLink? {
        val videoId = params["v"]?.takeIf { it.isNotBlank() }
        val listId = params["list"]?.takeIf { it.isNotBlank() }
        return when {
            videoId != null -> ParsedSearchLink(
                platform = SearchLinkPlatform.YOUTUBE,
                type = SearchLinkType.TRACK,
                id = videoId,
                rawUrl = rawUrl,
                displayTitle = "YouTube Track",
            )
            path.startsWith("shorts/") -> {
                val id = path.removePrefix("shorts/").substringBefore('/').takeIf { it.isNotBlank() } ?: return null
                ParsedSearchLink(SearchLinkPlatform.YOUTUBE, SearchLinkType.TRACK, id, rawUrl, "YouTube Track")
            }
            path.startsWith("live/") -> {
                val id = path.removePrefix("live/").substringBefore('/').takeIf { it.isNotBlank() } ?: return null
                ParsedSearchLink(SearchLinkPlatform.YOUTUBE, SearchLinkType.TRACK, id, rawUrl, "YouTube Track")
            }
            listId != null -> {
                val isAlbum = listId.startsWith("OLAK5uy_") || listId.startsWith("MPREb_")
                ParsedSearchLink(
                    platform = SearchLinkPlatform.YOUTUBE,
                    type = if (isAlbum) SearchLinkType.ALBUM else SearchLinkType.PLAYLIST,
                    id = listId,
                    rawUrl = rawUrl,
                    displayTitle = if (isAlbum) "YouTube Album" else "YouTube Playlist",
                )
            }
            path.startsWith("browse/") -> {
                val id = path.removePrefix("browse/").substringBefore('/').takeIf { it.isNotBlank() } ?: return null
                val type = when {
                    id.startsWith("MPREb_") || id.startsWith("OLAK5uy_") -> SearchLinkType.ALBUM
                    id.startsWith("UC") -> SearchLinkType.ARTIST
                    else -> SearchLinkType.PLAYLIST
                }
                ParsedSearchLink(SearchLinkPlatform.YOUTUBE, type, id, rawUrl, "YouTube ${type.label}")
            }
            path.startsWith("channel/") -> {
                val id = path.removePrefix("channel/").substringBefore('/').takeIf { it.isNotBlank() } ?: return null
                ParsedSearchLink(SearchLinkPlatform.YOUTUBE, SearchLinkType.ARTIST, id, rawUrl, "YouTube Artist")
            }
            else -> null
        }
    }

    private fun parseSpotify(path: String, rawUrl: String): ParsedSearchLink? {
        val m = spotifyPathRegex.find(path) ?: return null
        val type = mapType(m.groupValues[1]) ?: return null
        val id = m.groupValues[2]
        return ParsedSearchLink(
            platform = SearchLinkPlatform.SPOTIFY,
            type = type,
            id = id,
            rawUrl = rawUrl,
            displayTitle = "Spotify ${type.label}",
        )
    }

    private fun parseAppleMusic(
        path: String,
        params: Map<String, String>,
        rawUrl: String,
    ): ParsedSearchLink? {
        appleAlbumOrSongRegex.find(path)?.let { m ->
            val slug = cleanSlug(m.groupValues[1])
            val albumId = m.groupValues[2]
            val trackId = params["i"]?.takeIf { it.all(Char::isDigit) && it.isNotBlank() }
            return if (trackId != null) {
                ParsedSearchLink(
                    platform = SearchLinkPlatform.APPLE_MUSIC,
                    type = SearchLinkType.TRACK,
                    id = trackId,
                    rawUrl = rawUrl,
                    displayTitle = slug ?: "Apple Music Track",
                    fallbackQuery = slug,
                )
            } else {
                ParsedSearchLink(
                    platform = SearchLinkPlatform.APPLE_MUSIC,
                    type = SearchLinkType.ALBUM,
                    id = albumId,
                    rawUrl = rawUrl,
                    displayTitle = slug ?: "Apple Music Album",
                    fallbackQuery = slug,
                )
            }
        }
        applePlaylistRegex.find(path)?.let { m ->
            val slug = cleanSlug(m.groupValues[1])
            val id = m.groupValues[2]
            return ParsedSearchLink(
                platform = SearchLinkPlatform.APPLE_MUSIC,
                type = SearchLinkType.PLAYLIST,
                id = id,
                rawUrl = rawUrl,
                displayTitle = slug ?: "Apple Music Playlist",
                fallbackQuery = slug,
            )
        }
        appleArtistRegex.find(path)?.let { m ->
            val slug = cleanSlug(m.groupValues[1])
            val id = m.groupValues[2]
            return ParsedSearchLink(
                platform = SearchLinkPlatform.APPLE_MUSIC,
                type = SearchLinkType.ARTIST,
                id = id,
                rawUrl = rawUrl,
                displayTitle = slug ?: "Apple Music Artist",
                fallbackQuery = slug,
            )
        }
        return null
    }

    private fun mapType(raw: String): SearchLinkType? = when (raw.lowercase()) {
        "track", "song" -> SearchLinkType.TRACK
        "album" -> SearchLinkType.ALBUM
        "playlist" -> SearchLinkType.PLAYLIST
        "artist" -> SearchLinkType.ARTIST
        else -> null
    }

    private fun cleanSlug(raw: String): String? {
        if (raw.isBlank()) return null
        val decoded = runCatching { URLDecoder.decode(raw, StandardCharsets.UTF_8.name()) }.getOrDefault(raw)
        return decoded.replace('-', ' ').trim().takeIf { it.isNotBlank() }
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (pair in rawQuery.split('&')) {
            val idx = pair.indexOf('=')
            if (idx <= 0) continue
            val k = pair.substring(0, idx).lowercase()
            val v = runCatching {
                URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8.name())
            }.getOrDefault(pair.substring(idx + 1))
            if (v.isNotBlank()) out[k] = v
        }
        return out
    }
}

data class ResolvedLinkMeta(
    val title: String,
    val artist: String = "",
    val imageUrl: String = "",
)

/**
 * Resolves metadata for pasted Spotify (public oEmbed — works even signed-out!) and
 * Apple Music (public iTunes Lookup API — no key required) links.
 */
object SearchLinkResolver {
    suspend fun resolveMetadata(link: ParsedSearchLink): ResolvedLinkMeta? = withContext(Dispatchers.IO) {
        when (link.platform) {
            SearchLinkPlatform.SPOTIFY -> resolveSpotifyOEmbed(link.rawUrl)
            SearchLinkPlatform.APPLE_MUSIC -> resolveAppleMusicLookup(link)
            SearchLinkPlatform.YOUTUBE -> null
        }
    }

    private fun resolveSpotifyOEmbed(url: String): ResolvedLinkMeta? = runCatching {
        val encoded = URLEncoder.encode(url, StandardCharsets.UTF_8.name())
        val conn = (URL("https://open.spotify.com/oembed?url=$encoded").openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val title = json.optString("title").trim()
            if (title.isBlank()) return@runCatching null
            ResolvedLinkMeta(
                title = title,
                imageUrl = json.optString("thumbnail_url").trim(),
            )
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun resolveAppleMusicLookup(link: ParsedSearchLink): ResolvedLinkMeta? {
        if (link.id.all(Char::isDigit)) {
            val lookedUp = runCatching {
                val conn = (URL("https://itunes.apple.com/lookup?id=${link.id}").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val results = JSONObject(body).optJSONArray("results") ?: return@runCatching null
                    if (results.length() == 0) return@runCatching null
                    val first = results.getJSONObject(0)
                    val title = when (link.type) {
                        SearchLinkType.TRACK -> first.optString("trackName")
                        SearchLinkType.ALBUM -> first.optString("collectionName")
                        SearchLinkType.ARTIST -> first.optString("artistName")
                        SearchLinkType.PLAYLIST -> ""
                    }.trim()
                    val artist = if (link.type == SearchLinkType.ARTIST) "" else first.optString("artistName").trim()
                    val art = first.optString("artworkUrl100").replace("100x100", "512x512").trim()
                    if (title.isBlank()) null else ResolvedLinkMeta(title = title, artist = artist, imageUrl = art)
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (lookedUp != null) return lookedUp
        }
        return link.fallbackQuery?.let { ResolvedLinkMeta(title = it) }
    }
}
