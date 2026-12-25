package com.musicplayer.lytrix.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiscoverBackNavigatorTest {

    @Test
    fun `overlays close strictly in z-order before search or tab state`() {
        val stacked = DiscoverBackState(
            hasActiveMetroSection = true,
            hasActiveExploreMood = true,
            hasActiveSaavnCollection = true,
            showDownloadsScreen = true,
            isSearchScreenOpen = true,
            currentBottomTab = "LIBRARY",
            currentLibraryView = "PLAYLIST_DETAIL",
        )
        assertEquals(DiscoverBackAction.CLOSE_METRO_SECTION, DiscoverBackNavigator.resolveOverlayAction(stacked))
        assertEquals(DiscoverBackAction.CLOSE_METRO_SECTION, DiscoverBackNavigator.resolveTabAction(stacked))

        val next = stacked.copy(hasActiveMetroSection = false)
        assertEquals(DiscoverBackAction.CLOSE_EXPLORE_MOOD, DiscoverBackNavigator.resolveOverlayAction(next))

        val saavnCol = next.copy(hasActiveExploreMood = false)
        assertEquals(DiscoverBackAction.CLOSE_SAAVN_COLLECTION, DiscoverBackNavigator.resolveOverlayAction(saavnCol))

        val downloads = saavnCol.copy(hasActiveSaavnCollection = false)
        assertEquals(DiscoverBackAction.CLOSE_DOWNLOADS, DiscoverBackNavigator.resolveOverlayAction(downloads))

        val searchOnly = downloads.copy(showDownloadsScreen = false)
        assertNull(DiscoverBackNavigator.resolveOverlayAction(searchOnly))
        assertEquals(DiscoverBackAction.DEFER_TO_SEARCH_SCREEN, DiscoverBackNavigator.resolveTabAction(searchOnly))
    }

    @Test
    fun `library back steps through subview then search then filter before returning to home`() {
        val detail = DiscoverBackState(
            currentBottomTab = "LIBRARY",
            currentLibraryView = "PLAYLIST_DETAIL",
            isLibrarySearchActive = true,
            hasLibraryFilterOrSpotify = true,
        )
        assertEquals(DiscoverBackAction.EXIT_LIBRARY_SUBVIEW, DiscoverBackNavigator.resolveTabAction(detail))

        val search = detail.copy(currentLibraryView = "MAIN")
        assertEquals(DiscoverBackAction.CLOSE_LIBRARY_SEARCH, DiscoverBackNavigator.resolveTabAction(search))

        val filtered = search.copy(isLibrarySearchActive = false)
        assertEquals(DiscoverBackAction.CLEAR_LIBRARY_FILTER, DiscoverBackNavigator.resolveTabAction(filtered))

        val mainAll = filtered.copy(hasLibraryFilterOrSpotify = false)
        assertEquals(DiscoverBackAction.RETURN_TO_HOME_TAB, DiscoverBackNavigator.resolveTabAction(mainAll))
    }

    @Test
    fun `explore and search and home follow clean incremental back transitions`() {
        val exploreSubChip = DiscoverBackState(currentBottomTab = "EXPLORE", exploreTopChip = "JioSaavn")
        assertEquals(DiscoverBackAction.RESET_EXPLORE_CHIP, DiscoverBackNavigator.resolveTabAction(exploreSubChip))

        val exploreRoot = exploreSubChip.copy(exploreTopChip = "YouTube Music")
        assertEquals(DiscoverBackAction.RETURN_TO_HOME_TAB, DiscoverBackNavigator.resolveTabAction(exploreRoot))

        val searchCategory = DiscoverBackState(currentBottomTab = "SEARCH", hasSelectedExploreCategory = true)
        assertEquals(DiscoverBackAction.CLOSE_SEARCH_CATEGORY, DiscoverBackNavigator.resolveTabAction(searchCategory))

        val homeMood = DiscoverBackState(currentBottomTab = "HOME", hasHomeMoodChip = true)
        assertEquals(DiscoverBackAction.CLEAR_HOME_MOOD_CHIP, DiscoverBackNavigator.resolveTabAction(homeMood))

        val homeRoot = homeMood.copy(hasHomeMoodChip = false)
        assertEquals(DiscoverBackAction.PASS_THROUGH_TO_SYSTEM, DiscoverBackNavigator.resolveTabAction(homeRoot))
    }
}
