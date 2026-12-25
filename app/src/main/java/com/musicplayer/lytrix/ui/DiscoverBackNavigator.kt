package com.musicplayer.lytrix.ui

/**
 * Deterministic Back actions for the Discover UI stack (overlays -> search -> subviews -> filters -> home tab).
 */
enum class DiscoverBackAction {
    CLOSE_METRO_SECTION,
    CLOSE_MEDIA_HUB_COLLECTION,
    CLOSE_EXPLORE_MOOD,
    CLOSE_SAAVN_SECTION,
    CLOSE_MEDIA_HUB_SECTION,
    CLOSE_SAAVN_COLLECTION,
    CLOSE_DOWNLOADS,
    CLOSE_HISTORY,
    DEFER_TO_SEARCH_SCREEN,
    EXIT_LIBRARY_SUBVIEW,
    CLOSE_LIBRARY_SEARCH,
    CLEAR_LIBRARY_FILTER,
    CLOSE_SEARCH_CATEGORY,
    RESET_EXPLORE_CHIP,
    CLEAR_HOME_MOOD_CHIP,
    RETURN_TO_HOME_TAB,
    PASS_THROUGH_TO_SYSTEM,
}

data class DiscoverBackState(
    val hasActiveMetroSection: Boolean = false,
    val hasActiveMediaHubCollection: Boolean = false,
    val hasActiveExploreMood: Boolean = false,
    val hasActiveSaavnSection: Boolean = false,
    val hasActiveMediaHubSection: Boolean = false,
    val hasActiveSaavnCollection: Boolean = false,
    val showDownloadsScreen: Boolean = false,
    val showHistoryScreen: Boolean = false,
    val isSearchScreenOpen: Boolean = false,
    val isYtPlaylistDetailOpen: Boolean = false,
    val isShazamActive: Boolean = false,
    val currentBottomTab: String = "HOME",
    val hasHomeMoodChip: Boolean = false,
    val exploreTopChip: String = "YouTube Music",
    val hasSelectedExploreCategory: Boolean = false,
    val currentLibraryView: String = "MAIN",
    val isLibrarySearchActive: Boolean = false,
    val hasLibraryFilterOrSpotify: Boolean = false,
)

object DiscoverBackNavigator {

    /**
     * Resolves overlay-only back actions (rendered above tab content and above SearchScreen).
     */
    fun resolveOverlayAction(state: DiscoverBackState): DiscoverBackAction? = when {
        state.isShazamActive || state.isYtPlaylistDetailOpen -> null
        state.hasActiveMetroSection -> DiscoverBackAction.CLOSE_METRO_SECTION
        state.hasActiveMediaHubCollection -> DiscoverBackAction.CLOSE_MEDIA_HUB_COLLECTION
        state.hasActiveExploreMood -> DiscoverBackAction.CLOSE_EXPLORE_MOOD
        state.hasActiveSaavnSection -> DiscoverBackAction.CLOSE_SAAVN_SECTION
        state.hasActiveMediaHubSection -> DiscoverBackAction.CLOSE_MEDIA_HUB_SECTION
        state.hasActiveSaavnCollection -> DiscoverBackAction.CLOSE_SAAVN_COLLECTION
        state.showDownloadsScreen -> DiscoverBackAction.CLOSE_DOWNLOADS
        state.showHistoryScreen -> DiscoverBackAction.CLOSE_HISTORY
        else -> null
    }

    /**
     * Resolves tab/subview back actions when no higher overlay is active.
     */
    fun resolveTabAction(state: DiscoverBackState): DiscoverBackAction {
        if (state.isShazamActive || state.isYtPlaylistDetailOpen) {
            return DiscoverBackAction.PASS_THROUGH_TO_SYSTEM
        }
        if (resolveOverlayAction(state) != null) {
            return resolveOverlayAction(state)!!
        }
        if (state.isSearchScreenOpen) {
            return DiscoverBackAction.DEFER_TO_SEARCH_SCREEN
        }

        return when (state.currentBottomTab) {
            "LIBRARY" -> when {
                state.currentLibraryView != "MAIN" -> DiscoverBackAction.EXIT_LIBRARY_SUBVIEW
                state.isLibrarySearchActive -> DiscoverBackAction.CLOSE_LIBRARY_SEARCH
                state.hasLibraryFilterOrSpotify -> DiscoverBackAction.CLEAR_LIBRARY_FILTER
                else -> DiscoverBackAction.RETURN_TO_HOME_TAB
            }
            "SEARCH" -> if (state.hasSelectedExploreCategory) {
                DiscoverBackAction.CLOSE_SEARCH_CATEGORY
            } else {
                DiscoverBackAction.RETURN_TO_HOME_TAB
            }
            "EXPLORE" -> if (!state.exploreTopChip.equals("YouTube Music", ignoreCase = true)) {
                DiscoverBackAction.RESET_EXPLORE_CHIP
            } else {
                DiscoverBackAction.RETURN_TO_HOME_TAB
            }
            else -> if (state.hasHomeMoodChip) {
                DiscoverBackAction.CLEAR_HOME_MOOD_CHIP
            } else {
                DiscoverBackAction.PASS_THROUGH_TO_SYSTEM
            }
        }
    }
}
