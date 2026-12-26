package com.musicplayer.lytrix

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamicColorScheme
import com.materialkolor.rememberDynamicColorScheme
import androidx.compose.material3.MaterialTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import androidx.media3.common.PlaybackException
import androidx.test.core.app.ApplicationProvider
import com.musicplayer.lytrix.crash.CrashReport
import com.musicplayer.lytrix.crash.FileCrashStore
import com.musicplayer.lytrix.crash.redactCrashReport
import com.musicplayer.lytrix.db.AppDatabase
import com.musicplayer.lytrix.db.AudioHistoryEntity
import com.musicplayer.lytrix.db.OnlineHistoryEntity
import com.musicplayer.lytrix.db.PlaytimeEntity
import com.musicplayer.lytrix.stats.ListeningInsightsRepository
import com.musicplayer.lytrix.stats.StatsPeriod
import com.musicplayer.lytrix.stats.WrappedSourceFilter
import com.musicplayer.lytrix.ui.player.PlaybackErrorEvent
import com.musicplayer.lytrix.ui.player.PlaybackErrorSheet
import com.musicplayer.lytrix.ui.player.PlaybackFailureKind
import com.musicplayer.lytrix.ui.stats.WrappedChapter
import com.musicplayer.lytrix.ui.stats.WrappedHomeCard
import com.musicplayer.lytrix.ui.stats.WrappedHomeCardPrefs
import com.musicplayer.lytrix.ui.stats.WrappedStoryDialog
import com.musicplayer.lytrix.ui.stats.rememberWrappedShareColors
import com.musicplayer.lytrix.ui.stats.wrappedPalette
import com.musicplayer.lytrix.ui.screens.settings.OnlineSettingsScreen
import com.musicplayer.lytrix.ui.screens.settings.AboutScreen
import com.musicplayer.lytrix.ui.stats.StatisticsScreenContent
import com.musicplayer.lytrix.ui.theme.MyApplicationTheme
import com.musicplayer.lytrix.utils.ArtistSeparatorManager
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28, 33, 34])
class WrappedCrashTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test
    fun wrappedScheme_spec2025_populatesAllFixedColorTokens() {
        val scheme = dynamicColorScheme(
            seedColor = Color(0xFF8E2DE2),
            isDark = true,
            isAmoled = false,
            style = PaletteStyle.Vibrant,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
        )
        listOf(
            scheme.primaryFixed,
            scheme.primaryFixedDim,
            scheme.onPrimaryFixed,
            scheme.onPrimaryFixedVariant,
            scheme.secondaryFixed,
            scheme.secondaryFixedDim,
            scheme.onSecondaryFixed,
            scheme.onSecondaryFixedVariant,
            scheme.tertiaryFixed,
            scheme.tertiaryFixedDim,
            scheme.onTertiaryFixed,
            scheme.onTertiaryFixedVariant,
        ).forEach { token ->
            assertNotEquals(Color.Unspecified, token)
            assertNotEquals(0f, token.alpha)
        }
    }

    @Test
    fun wrappedDialog_withVibrantScheme_andAllChapters_doesNotCrash() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            val db = AppDatabase.getDatabase(ctx)
            val now = System.currentTimeMillis()
            repeat(6) { idx ->
                db.playtimeDao().insertPlaytime(PlaytimeEntity(timestampMs = now - idx * 86_400_000L, durationPlayedMs = 400_000L))
                db.onlineHistoryDao().insertOnlineHistory(
                    OnlineHistoryEntity(
                        songId = "yt_$idx",
                        title = "Track $idx",
                        artist = "Artist $idx",
                        imageUrl = "",
                        source = "YOUTUBE",
                        timestamp = now - idx * 86_400_000L,
                        duration = 210_000L,
                    )
                )
            }
        }

        composeRule.setContent {
            MyApplicationTheme {
                WrappedStoryDialog(
                    onDismiss = {},
                    onOpenReceipt = {},
                )
            }
        }

        // Wait for Dispatchers.IO DB load on real thread
        val deadline = System.currentTimeMillis() + 5000
        while (System.currentTimeMillis() < deadline) {
            composeRule.waitForIdle()
            if (composeRule.onAllNodesWithText("LYTRIX WRAPPED").fetchSemanticsNodes().isNotEmpty()) break
            Thread.sleep(50)
        }
        composeRule.onNode(isDialog()).assertExists()
        repeat(8) {
            composeRule.mainClock.advanceTimeBy(1200)
            composeRule.waitForIdle()
            composeRule.onNode(isDialog()).performTouchInput { swipeLeft() }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun wrappedSourceFilters_separateOnlineJioSaavnAndOfflineWithArtwork() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            val db = AppDatabase.getDatabase(ctx)
            val now = System.currentTimeMillis()
            db.onlineHistoryDao().insertOnlineHistory(
                OnlineHistoryEntity(
                    songId = "jio_1",
                    title = "JioSaavn Hit",
                    artist = "Arijit Singh",
                    imageUrl = "https://c.saavncdn.com/test.jpg",
                    source = "JIOSAAVN",
                    timestamp = now - 10_000L,
                    duration = 240_000L,
                )
            )
            db.audioHistoryDao().insertAudioHistory(
                AudioHistoryEntity(
                    songId = 9001L,
                    title = "Local Gem",
                    artist = "Local Artist",
                    timestamp = now - 5_000L,
                    durationMs = 195_000L,
                )
            )
            ctx.getSharedPreferences("custom_album_arts", Context.MODE_PRIVATE)
                .edit()
                .putString("9001", "content://media/external/audio/albumart/99")
                .commit()

            val onlineData = ListeningInsightsRepository.load(ctx, StatsPeriod.ALL_TIME, WrappedSourceFilter.ONLINE)
            assertTrue(onlineData.topTracks.any { it.title == "JioSaavn Hit" && it.source == "JIOSAAVN" })
            assertTrue(onlineData.topTracks.none { it.source == "LOCAL" })

            val offlineData = ListeningInsightsRepository.load(ctx, StatsPeriod.ALL_TIME, WrappedSourceFilter.OFFLINE)
            val localTrack = offlineData.topTracks.first { it.title == "Local Gem" }
            assertEquals("LOCAL", localTrack.source)
            assertEquals("content://media/external/audio/albumart/99", localTrack.artworkUrl)
        }
    }

    @Test
    fun wrappedPalettes_andShareColors_followThemeWithHighContrast() {
        val palettes = mutableMapOf<WrappedChapter, Triple<Float, Float, Float>>()
        var shareMinContrast = Float.MAX_VALUE
        composeRule.setContent {
            val darkBlueScheme = rememberDynamicColorScheme(
                seedColor = Color(0xFF3182CE),
                isDark = true,
                isAmoled = false,
                style = PaletteStyle.TonalSpot,
            )
            MaterialTheme(colorScheme = darkBlueScheme) {
                WrappedChapter.entries.forEach { chapter ->
                    val p = wrappedPalette(chapter)
                    palettes[chapter] = Triple(
                        abs(p.background.luminance() - p.ink.luminance()),
                        abs(p.background.luminance() - p.fill.luminance()),
                        abs(p.sticker.luminance() - p.onSticker.luminance()),
                    )
                }
                val share = rememberWrappedShareColors()
                val checks = listOf(
                    abs(share.background.luminance() - share.content.luminance()),
                    abs(share.heroContainer.luminance() - share.heroContent.luminance()),
                ) + share.sections.map { abs(it.container.luminance() - it.content.luminance()) }
                shareMinContrast = checks.minOrNull() ?: 0f
            }
        }
        composeRule.waitForIdle()
        assertEquals(WrappedChapter.entries.size, palettes.size)
        palettes.forEach { (chapter, contrasts) ->
            assertTrue("Low background/ink contrast on $chapter: ${contrasts.first}", contrasts.first > 0.30f)
            assertTrue("Low background/fill contrast on $chapter: ${contrasts.second}", contrasts.second > 0.25f)
            assertTrue("Low sticker contrast on $chapter: ${contrasts.third}", contrasts.third > 0.30f)
        }
        assertTrue("Low share card contrast: $shareMinContrast", shareMinContrast > 0.30f)
    }

    @Test
    fun aboutScreen_rendersDeveloperAndCredits() {
        composeRule.setContent {
            MyApplicationTheme {
                AboutScreen(onNavigateBack = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Lytrix Player").assertExists()
        composeRule.onNodeWithText("Shuvro").assertExists()
        composeRule.onNodeWithText("Metrolist").assertExists()
        composeRule.onNodeWithText("Telegram Support").assertExists()
        composeRule.onNodeWithText("Crash & Playback Logs").assertExists()
        composeRule.onNodeWithText("Terms and Conditions").assertExists()
    }

    @Test
    fun crashReporter_redactsSensitiveTokens_andStoresReports() {
        val raw = "Authorization: Bearer secret_abc_123\ncookie: sp_dc=very_secret_cookie\nhttps://example.com/stream?sig=xyz999&mime=audio"
        val redacted = redactCrashReport(raw)
        assertTrue(!redacted.contains("secret_abc_123"))
        assertTrue(!redacted.contains("very_secret_cookie"))
        assertTrue(!redacted.contains("xyz999"))
        assertTrue(redacted.contains("<redacted>"))

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val tempDir = File(ctx.cacheDir, "test_crashes_${System.nanoTime()}").apply { mkdirs() }
        try {
            val store = FileCrashStore(tempDir)
            val fatal = CrashReport.createCrash("1.0.3 (4)", "Android", IllegalStateException("Bearer topsecret"))
            store.save(fatal, markPending = true)
            assertEquals(fatal.id, store.pendingReportId())
            val playback = CrashReport.createPlaybackError(
                version = "1.0.3 (4)",
                platform = "Android",
                stage = "exo_audio_error",
                title = "Sample",
                trackId = "vid1",
                source = "INNERTUBEX",
                detail = "403 Forbidden",
                error = null,
            )
            store.save(playback, markPending = false)
            assertEquals(2, store.list().size)
            assertTrue(store.list().first().formattedText.contains("PLAYBACK_ERROR"))
            store.acknowledge(fatal.id)
            assertEquals(null, store.pendingReportId())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun multiArtistStats_respectsPrimaryOnlyVsSplitCollaborators() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            val db = AppDatabase.getDatabase(ctx)
            val now = System.currentTimeMillis()
            db.onlineHistoryDao().insertOnlineHistory(
                OnlineHistoryEntity(
                    songId = "collab_1",
                    title = "Ta Thaiyya",
                    artist = "Mad Trip, Total Gaming, Sagar.WAV",
                    imageUrl = "https://example.com/ta.jpg",
                    source = "YOUTUBE",
                    timestamp = now,
                    duration = 180_000L,
                )
            )
            ArtistSeparatorManager.setSplitCollaboratorsInStats(ctx, false)
            val primaryOnly = ListeningInsightsRepository.load(ctx, StatsPeriod.ALL_TIME, WrappedSourceFilter.ONLINE)
            assertTrue(primaryOnly.topArtists.any { it.artist == "Mad Trip" })
            assertTrue(primaryOnly.topArtists.none { it.artist == "Total Gaming" })

            ArtistSeparatorManager.setSplitCollaboratorsInStats(ctx, true)
            val splitStats = ListeningInsightsRepository.load(ctx, StatsPeriod.ALL_TIME, WrappedSourceFilter.ONLINE)
            assertTrue(splitStats.topArtists.any { it.artist == "Mad Trip" })
            assertTrue(splitStats.topArtists.any { it.artist == "Total Gaming" })
        }
    }

    @Test
    fun onlineSettingsScreen_rendersSearchAndCategories() {
        composeRule.setContent {
            MyApplicationTheme {
                OnlineSettingsScreen(
                    onNavigateBack = {},
                    onNavigateToLogin = {},
                    onNavigateToMainSettings = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Online Settings").assertExists()
        composeRule.onNodeWithText("Search settings...").assertExists()
        composeRule.onNodeWithText("Streaming & SponsorBlock").assertExists()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("App & Player Settings"))
        composeRule.onNodeWithText("App & Player Settings").assertExists()
    }

    @Test
    fun statisticsScreen_rendersOverviewAndCharts() {
        composeRule.setContent {
            MyApplicationTheme {
                StatisticsScreenContent(
                    audioPlaytimeMs = 7_200_000L,
                    videoPlaytimeMs = 1_800_000L,
                    weeklyPlaytimeMs = 3_600_000L,
                    onNavigateBack = {},
                )
            }
        }
        val deadline = System.currentTimeMillis() + 5000
        while (System.currentTimeMillis() < deadline) {
            composeRule.waitForIdle()
            if (composeRule.onAllNodesWithText("Overview").fetchSemanticsNodes().isNotEmpty()) break
            Thread.sleep(50)
        }
        composeRule.onNodeWithText("Statistics").assertExists()
        composeRule.onNodeWithText("Overview").assertExists()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Activity"))
        composeRule.onNodeWithText("Activity").assertExists()
    }

    @Test
    fun wrappedHomeCard_decemberWindow_andDismissal() {
        assertFalse(WrappedHomeCardPrefs.isDue(java.time.LocalDate.of(2026, 12, 2), 0))
        assertTrue(WrappedHomeCardPrefs.isDue(java.time.LocalDate.of(2026, 12, 3), 0))
        assertFalse(WrappedHomeCardPrefs.isDue(java.time.LocalDate.of(2026, 12, 5), 2026))
        assertFalse(WrappedHomeCardPrefs.isDue(java.time.LocalDate.of(2026, 5, 10), 0))
        assertFalse(WrappedHomeCardPrefs.hasEligibleHistory(0))
        assertFalse(WrappedHomeCardPrefs.hasEligibleHistory(1))
        assertTrue(WrappedHomeCardPrefs.hasEligibleHistory(2))

        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val year = java.time.LocalDate.now().year
        WrappedHomeCardPrefs.dismissForYear(ctx, 0)
        composeRule.setContent {
            MyApplicationTheme {
                WrappedHomeCard(onClick = {}, onDismissed = {}, requireListeningHistory = false)
            }
        }
        composeRule.waitForIdle()
        if (java.time.LocalDate.now().monthValue == 12 && java.time.LocalDate.now().dayOfMonth >= 3) {
            composeRule.onNodeWithText("Lytrix Wrapped $year").assertExists()
        }
    }

    @Test
    fun playbackErrorEvent_classifiesErrorsAndRendersSheet() {
        val networkErr = PlaybackException(
            "failed sp_dc=secret_cookie_value",
            java.net.UnknownHostException("music.youtube.com"),
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        )
        val event = PlaybackErrorEvent.fromException(
            title = "Ta Thaiyya",
            artist = "Mad Trip",
            source = "INNERTUBEX",
            error = networkErr,
        )
        assertEquals(PlaybackFailureKind.NoInternet, event.kind)
        assertFalse(event.technicalDetail.contains("secret_cookie_value"))
        assertTrue(event.technicalDetail.contains("<redacted>"))

        composeRule.setContent {
            MyApplicationTheme {
                PlaybackErrorSheet(
                    event = event,
                    accentColor = Color(0xFF3182CE),
                    onDismiss = {},
                    onRetry = {},
                    onSkipNext = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No internet connection").assertExists()
        composeRule.onNodeWithText("Retry").assertExists()
        composeRule.onNodeWithText("Next track").assertExists()
        composeRule.onNodeWithText("Crash logs").assertExists()
    }

    @Test
    fun appShortcuts_manifestAndCrashLogsEntryConfigured() {
        val manifestFile = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml"),
        ).first { it.exists() }
        val manifestText = manifestFile.readText()
        assertTrue(manifestText.contains("com.musicplayer.lytrix.action.SEARCH"))
        assertTrue(manifestText.contains("com.musicplayer.lytrix.action.LIBRARY"))
        assertTrue(manifestText.contains("com.musicplayer.lytrix.action.CRASH_LOGS"))
        assertTrue(manifestText.contains("android:name=\".ui.crash.CrashLogsActivity\""))
        assertTrue(manifestText.contains("android:name=\"android.app.shortcuts\""))

        val shortcutsFile = listOf(
            File("src/main/res/xml/shortcuts.xml"),
            File("app/src/main/res/xml/shortcuts.xml"),
        ).first { it.exists() }
        val shortcutsText = shortcutsFile.readText()
        assertTrue(shortcutsText.contains("android:shortcutId=\"search\""))
        assertTrue(shortcutsText.contains("android:shortcutId=\"library\""))
        assertTrue(shortcutsText.contains("android:shortcutId=\"statistics\""))
        assertTrue(shortcutsText.contains("android:shortcutId=\"crash_logs\""))
    }

    @Test
    fun notificationArtworkAndLikeHelper_decodesAndTogglesCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val maxDim = com.musicplayer.lytrix.service.resolveMaximumArtworkDimensionPx(ctx)
        assertTrue(maxDim in 1..1080)

        val bmp = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        val out = java.io.ByteArrayOutputStream()
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()

        val loader = com.musicplayer.lytrix.service.CoilBitmapLoader(
            ctx,
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default),
        )
        val decoded = loader.decodeBitmap(out.toByteArray()).get()
        assertEquals(64, decoded.width)
        assertEquals(android.graphics.Bitmap.Config.ARGB_8888, decoded.config)
        decoded.recycle()

        assertTrue(
            com.musicplayer.lytrix.service.NotificationLikeHelper.isOnlineSource(
                "ONLINE_LYTRIX",
                "https://www.youtube.com/watch?v=abc",
            )
        )
        assertFalse(
            com.musicplayer.lytrix.service.NotificationLikeHelper.isOnlineSource(
                "/storage/emulated/0/Music/song.mp3",
                "content://media/external/audio/media/123",
            )
        )
    }
}
