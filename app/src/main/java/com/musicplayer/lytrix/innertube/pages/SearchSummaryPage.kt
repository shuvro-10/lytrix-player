/*
 * Lytrix Player (2026)
 * Licensed under GNU General Public License v3.0 (GPL-3.0)
 */

package com.musicplayer.lytrix.innertube.pages

import com.musicplayer.lytrix.innertube.models.Album
import com.musicplayer.lytrix.innertube.models.AlbumItem
import com.musicplayer.lytrix.innertube.models.AlbumReleaseType
import com.musicplayer.lytrix.innertube.models.Artist
import com.musicplayer.lytrix.innertube.models.ArtistItem
import com.musicplayer.lytrix.innertube.models.EpisodeItem
import com.musicplayer.lytrix.innertube.models.MusicCardShelfRenderer
import com.musicplayer.lytrix.innertube.models.MusicResponsiveListItemRenderer
import com.musicplayer.lytrix.innertube.models.PlaylistItem
import com.musicplayer.lytrix.innertube.models.PodcastItem
import com.musicplayer.lytrix.innertube.models.SongItem
import com.musicplayer.lytrix.innertube.models.VideoItem
import com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_OMV
import com.musicplayer.lytrix.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_UGC
import com.musicplayer.lytrix.innertube.models.YTItem
import com.musicplayer.lytrix.innertube.models.filterExplicit
import com.musicplayer.lytrix.innertube.models.filterVideo
import com.musicplayer.lytrix.innertube.models.oddElements
import com.musicplayer.lytrix.innertube.models.splitBySeparator
import com.musicplayer.lytrix.innertube.models.toArtists
import com.musicplayer.lytrix.innertube.utils.parseTime

data class SearchSummary(
    val title: String,
    val items: List<YTItem>,
    val isTopResult: Boolean = false,
)

data class SearchSummaryPage(
    val summaries: List<SearchSummary>,
) {
    fun filterExplicit(enabled: Boolean) =
        if (enabled) {
            SearchSummaryPage(
                summaries.mapNotNull { s ->
                    SearchSummary(
                        title = s.title,
                        items =
                            s.items.filterExplicit().ifEmpty {
                                return@mapNotNull null
                            },
                    )
                },
            )
        } else {
            this
        }

    fun filterVideo(enabled: Boolean) =
        if (enabled) {
            SearchSummaryPage(
                summaries.mapNotNull { s ->
                    SearchSummary(
                        title = s.title,
                        items = s.items.filterVideo().ifEmpty { return@mapNotNull null },
                    )
                },
            )
        } else {
            this
        }

    companion object {
        fun fromMusicCardShelfRenderer(renderer: MusicCardShelfRenderer): YTItem? {
            val subtitle = renderer.subtitle.runs?.splitBySeparator().orEmpty()
            val thumbnail = renderer.thumbnail.musicThumbnailRenderer?.getBestThumbnail()
            return when {
                renderer.onTap.watchEndpoint != null -> {
                    val itemThumbnail = thumbnail ?: return null
                    val viewCountText =
                        subtitle.firstNotNullOfOrNull { group ->
                            val text = group.joinToString(separator = "") { it.text }.trim()
                            val lower = text.lowercase()
                            text.takeIf {
                                (lower.contains("view") || lower.contains("play") || Regex("""^[\d.,]+\s*[KMB]$""", RegexOption.IGNORE_CASE).matches(text)) &&
                                    Regex("""[\d.,]+\s*[KMBkmb]?""").containsMatchIn(text)
                            }
                        }
                    SongItem(
                        id = renderer.onTap.watchEndpoint.videoId ?: return null,
                        title =
                            renderer.title.runs
                                ?.firstOrNull()
                                ?.text ?: return null,
                        artists =
                            subtitle
                                .asSequence()
                                .map { it.toArtists() }
                                .firstOrNull { it.isNotEmpty() }
                                .orEmpty(),
                        album =
                            subtitle.getOrNull(2)?.firstOrNull()?.takeIf { it.navigationEndpoint?.browseEndpoint != null }?.let {
                                Album(
                                    name = it.text,
                                    id = it.navigationEndpoint?.browseEndpoint?.browseId!!,
                                )
                            },
                        duration =
                            subtitle.asReversed().firstNotNullOfOrNull { group ->
                                group.asReversed().firstNotNullOfOrNull { it.text.parseTime() }
                            },
                        viewCountText = viewCountText,
                        thumbnail = itemThumbnail.normalizedUrl,
                        thumbnailWidth = itemThumbnail.width,
                        thumbnailHeight = itemThumbnail.height,
                        explicit =
                            renderer.subtitleBadges?.find {
                                it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                            } != null,
                        endpoint = renderer.onTap.watchEndpoint,
                    )
                }

                renderer.onTap.browseEndpoint?.isArtistEndpoint == true -> {
                    val itemThumbnail = thumbnail ?: return null
                    ArtistItem(
                        id = renderer.onTap.browseEndpoint.browseId,
                        title =
                            renderer.title.runs
                                ?.firstOrNull()
                                ?.text ?: return null,
                        thumbnail = itemThumbnail.normalizedUrl,
                        thumbnailWidth = itemThumbnail.width,
                        thumbnailHeight = itemThumbnail.height,
                        shuffleEndpoint =
                            renderer.buttons
                                .find { it.buttonRenderer.icon?.iconType == "MUSIC_SHUFFLE" }
                                ?.buttonRenderer
                                ?.command
                                ?.watchPlaylistEndpoint,
                        radioEndpoint =
                            renderer.buttons
                                .find { it.buttonRenderer.icon?.iconType == "MIX" }
                                ?.buttonRenderer
                                ?.command
                                ?.watchPlaylistEndpoint,
                    )
                }

                renderer.onTap.browseEndpoint?.isAlbumEndpoint == true -> {
                    val itemThumbnail = thumbnail ?: return null
                    val releaseLabel = subtitle.firstOrNull()?.firstOrNull()?.text
                    AlbumItem(
                        browseId = renderer.onTap.browseEndpoint.browseId,
                        playlistId =
                            renderer.buttons
                                .firstOrNull()
                                ?.buttonRenderer
                                ?.command
                                ?.anyWatchEndpoint
                                ?.playlistId ?: return null,
                        title =
                            renderer.title.runs
                                ?.firstOrNull()
                                ?.text ?: return null,
                        artists =
                            subtitle?.getOrNull(1)?.oddElements()?.map {
                                Artist(
                                    name = it.text,
                                    id = it.navigationEndpoint?.browseEndpoint?.browseId,
                                )
                            } ?: return null,
                        year =
                            subtitle.asReversed().firstNotNullOfOrNull { group ->
                                group.asReversed().firstNotNullOfOrNull { run ->
                                    run.text.trim().takeIf { it.length == 4 }?.toIntOrNull()
                                }
                            },
                        thumbnail = itemThumbnail.normalizedUrl,
                        thumbnailWidth = itemThumbnail.width,
                        thumbnailHeight = itemThumbnail.height,
                        explicit =
                            renderer.subtitleBadges?.find {
                                it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                            } != null,
                        releaseType = AlbumReleaseType.fromLabel(releaseLabel),
                    )
                }

                renderer.onTap.browseEndpoint?.isPlaylistEndpoint == true -> {
                    val itemThumbnail = thumbnail ?: return null
                    PlaylistItem(
                        id =
                            renderer.onTap.browseEndpoint.browseId
                                .removePrefix("VL"),
                        title =
                            renderer.header
                                ?.musicCardShelfHeaderBasicRenderer
                                ?.title
                                ?.runs
                                ?.joinToString(separator = "") { it.text }
                                ?: return null,
                        author =
                            Artist(
                                id = null,
                                name = renderer.subtitle.runs?.joinToString { it.text } ?: return null,
                            ),
                        songCountText = null,
                        thumbnail = itemThumbnail.normalizedUrl,
                        thumbnailWidth = itemThumbnail.width,
                        thumbnailHeight = itemThumbnail.height,
                        playEndpoint =
                            renderer.buttons
                                .find { it.buttonRenderer.icon?.iconType == "PLAY_ARROW" }
                                ?.buttonRenderer
                                ?.command
                                ?.watchPlaylistEndpoint
                                ?: return null,
                        shuffleEndpoint =
                            renderer.buttons
                                .find { it.buttonRenderer.icon?.iconType == "MUSIC_SHUFFLE" }
                                ?.buttonRenderer
                                ?.command
                                ?.watchPlaylistEndpoint
                                ?: return null,
                        radioEndpoint = null,
                    )
                }

                else -> {
                    null
                }
            }
        }

        fun fromMusicResponsiveListItemRenderer(renderer: MusicResponsiveListItemRenderer): YTItem? = SearchPage.toYTItem(renderer)

        /**
         * Exact port of Metrolist `YouTubeSearchOperations.getSearchSummary` ordering & shelf merging:
         * - Keeps only `musicCardShelfRenderer` (+ related) in "Top results"
         * - Skips "Profile" items and "Profiles" shelves on the `All` tab
         * - Classifies flat `itemSectionRenderer` rows by `typeLabel` or YTItem type
         * - Merges duplicate section titles without duplicate IDs in Metrolist order
         */
        internal fun buildOrderedSummaries(
            allItems: List<Pair<YTItem, String?>>,
            shelfSummaries: List<SearchSummary>,
        ): List<SearchSummary> {
            val summaries = LinkedHashMap<String, MutableList<YTItem>>()

            fun mergeSummary(title: String, items: List<YTItem>) {
                if (items.isEmpty()) return
                val bucket = summaries.getOrPut(title) { mutableListOf() }
                val seen = HashSet<String>(bucket.size + items.size).apply { addAll(bucket.map { it.id }) }
                for (item in items) {
                    if (seen.add(item.id)) bucket.add(item)
                }
            }

            val topItems = mutableListOf<YTItem>()
            val unlabeledItems = mutableListOf<YTItem>()
            val categoryItems = mutableMapOf<String, MutableList<YTItem>>()

            for ((item, rawLabel) in allItems) {
                val label = rawLabel?.trim()
                if (label.equals("Profile", ignoreCase = true)) continue
                when {
                    label == "Top result" || label == "Top result related" -> topItems.add(item)
                    label.equals("Single", ignoreCase = true) || label.equals("EP", ignoreCase = true) || label.equals("Album", ignoreCase = true) ->
                        categoryItems.getOrPut("Album") { mutableListOf() }.add(item)
                    label.equals("Song", ignoreCase = true) ->
                        categoryItems.getOrPut("Song") { mutableListOf() }.add(item)
                    label.equals("Video", ignoreCase = true) ->
                        categoryItems.getOrPut("Video") { mutableListOf() }.add(item)
                    label.equals("Artist", ignoreCase = true) ->
                        categoryItems.getOrPut("Artist") { mutableListOf() }.add(item)
                    label.equals("Playlist", ignoreCase = true) ->
                        categoryItems.getOrPut("Playlist") { mutableListOf() }.add(item)
                    label.equals("Podcast", ignoreCase = true) ->
                        categoryItems.getOrPut("Podcast") { mutableListOf() }.add(item)
                    label.equals("Episode", ignoreCase = true) ->
                        categoryItems.getOrPut("Episode") { mutableListOf() }.add(item)
                    label.isNullOrBlank() -> unlabeledItems.add(item)
                    else -> unlabeledItems.add(item)
                }
            }

            if (topItems.isNotEmpty()) {
                mergeSummary("Top results", topItems)
            }

            // Merge labeled flat items into canonical buckets
            val apiShelvesByKey = LinkedHashMap<String, MutableList<YTItem>>()
            shelfSummaries.forEach { shelf ->
                if (!shelf.title.equals("Profiles", ignoreCase = true) && shelf.items.isNotEmpty()) {
                    apiShelvesByKey.getOrPut(shelf.title) { mutableListOf() }.addAll(shelf.items)
                }
            }

            // Inferred unlabeled items
            val inferredBySection = LinkedHashMap<String, MutableList<YTItem>>()
            for (item in unlabeledItems) {
                val sectionTitle = inferSectionTitle(item)
                inferredBySection.getOrPut(sectionTitle) { mutableListOf() }.add(item)
            }

            // Category map (from typeLabel) -> canonical section titles
            val labelToTitle = mapOf(
                "Song" to "Songs",
                "Video" to "Videos",
                "Album" to "Albums",
                "Artist" to "Artists",
                "Playlist" to "Playlists",
                "Podcast" to "Podcasts",
                "Episode" to "Episodes",
            )
            for ((label, items) in categoryItems) {
                val sectionTitle = labelToTitle[label] ?: label
                inferredBySection.getOrPut(sectionTitle) { mutableListOf() }.addAll(items)
            }

            // Merge API shelves into canonical section titles when they match
            val canonicalAliases = mapOf(
                "tracks" to "Songs",
                "songs" to "Songs",
                "videos" to "Videos",
                "albums" to "Albums",
                "artists" to "Artists",
                "playlists" to "Playlists",
                "community playlists" to "Playlists",
                "featured playlists" to "Playlists",
                "podcasts" to "Podcasts",
                "episodes" to "Episodes",
            )
            val extraApiShelves = LinkedHashMap<String, MutableList<YTItem>>()
            apiShelvesByKey.forEach { (title, items) ->
                val canonical = canonicalAliases[title.trim().lowercase()]
                if (canonical != null) {
                    inferredBySection.getOrPut(canonical) { mutableListOf() }.addAll(items)
                } else {
                    extraApiShelves.getOrPut(title) { mutableListOf() }.addAll(items)
                }
            }

            // Emit in exact Metrolist order
            val sectionOrder = listOf(
                "Songs",
                "Videos",
                "Albums",
                "Artists",
                "Playlists",
                "Podcasts",
                "Episodes",
            )
            for (sectionName in sectionOrder) {
                inferredBySection.remove(sectionName)?.let { mergeSummary(sectionName, it) }
            }
            inferredBySection.forEach { (title, items) -> mergeSummary(title, items) }
            extraApiShelves.forEach { (title, items) -> mergeSummary(title, items) }

            return summaries.map { (title, items) ->
                SearchSummary(
                    title = title,
                    items = items.toList(),
                    isTopResult = title == "Top results" && topItems.isNotEmpty(),
                )
            }
        }

        private fun inferSectionTitle(item: YTItem): String =
            when (item) {
                is EpisodeItem -> "Episodes"
                is PodcastItem -> "Podcasts"
                is AlbumItem -> "Albums"
                is ArtistItem -> "Artists"
                is PlaylistItem -> "Playlists"
                is VideoItem -> "Videos"
                is SongItem -> {
                    val mvType =
                        item.endpoint
                            ?.watchEndpointMusicSupportedConfigs
                            ?.watchEndpointMusicConfig
                            ?.musicVideoType
                    if (mvType == MUSIC_VIDEO_TYPE_OMV || mvType == MUSIC_VIDEO_TYPE_UGC) "Videos" else "Songs"
                }
                else -> "Other"
            }
    }
}
