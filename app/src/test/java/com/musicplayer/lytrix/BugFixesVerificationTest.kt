package com.musicplayer.lytrix

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.musicplayer.lytrix.alarm.MusicAlarmReceiver
import com.musicplayer.lytrix.alarm.MusicAlarmService
import com.musicplayer.lytrix.backup.ScheduledBackupManager
import com.musicplayer.lytrix.backup.ScheduledBackupReceiver
import com.musicplayer.lytrix.db.AppDatabase
import com.musicplayer.lytrix.db.SongMetadataEntity
import com.musicplayer.lytrix.db.ThemePreferencesManager
import com.musicplayer.lytrix.innertube.models.Thumbnail
import com.musicplayer.lytrix.innertube.models.ThumbnailRenderer
import com.musicplayer.lytrix.innertube.models.Thumbnails
import com.musicplayer.lytrix.innertube.models.response.BrowseResponse
import com.musicplayer.lytrix.innertube.models.response.PlayerResponse
import com.musicplayer.lytrix.listentogether.metro.CreateRoomPayload
import com.musicplayer.lytrix.listentogether.metro.MessageTypes
import com.musicplayer.lytrix.listentogether.metro.MetroCodec
import com.musicplayer.lytrix.lyrics.ai.OpenRouterService
import com.musicplayer.lytrix.playback.DownloadFileHelper
import com.musicplayer.lytrix.receiver.BootCompletedReceiver
import com.musicplayer.lytrix.stats.ListeningInsightsRepository
import com.musicplayer.lytrix.sync.NewReleaseReceiver
import com.musicplayer.lytrix.data.preferences.PrivacyPreferencesManager
import com.musicplayer.lytrix.data.preferences.YoutubePreferencesManager
import com.musicplayer.lytrix.ui.crash.CrashLogsActivity
import com.musicplayer.lytrix.data.preferences.dataStore
import com.musicplayer.lytrix.ui.buildMergedLocalRestorePayload
import com.musicplayer.lytrix.ui.generateBackupData
import com.musicplayer.lytrix.ui.isValidLytrixBackup
import com.musicplayer.lytrix.ui.mergeBackupData
import com.musicplayer.lytrix.ui.restoreBackupData
import org.json.JSONArray
import org.json.JSONObject
import com.musicplayer.lytrix.utils.ArtworkSizingInterceptor
import com.musicplayer.lytrix.utils.TrashManager
import com.musicplayer.lytrix.utils.TrashedItem
import com.musicplayer.lytrix.utils.VideoArtworkFallbackInterceptor
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.ServerSocket
import java.util.Locale
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BugFixesVerificationTest {

    @Test
    fun appDatabase_getDatabase_reopensAfterClose() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db1 = AppDatabase.getDatabase(context)
        assertSame("Repeated getDatabase before open must return the same singleton", db1, AppDatabase.getDatabase(context))
        db1.openHelper.writableDatabase
        assertTrue(db1.isOpen)
        db1.close()
        assertFalse(db1.isOpen)

        val db2 = AppDatabase.getDatabase(context)
        assertNotSame("getDatabase must create a fresh instance after close()", db1, db2)
        db2.openHelper.writableDatabase
        assertTrue("getDatabase must return an open instance after close()", db2.isOpen)
        AppDatabase.closeDatabase()
        assertFalse(db2.isOpen)
    }

    @Test
    fun themePreferences_roundTripInBackupAndRestore() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val themeMgr = ThemePreferencesManager(context)
        themeMgr.saveAppThemeMode("Light")
        themeMgr.saveAccentColor("0xFFE53E3E")
        themeMgr.saveGridViewSize(3)
        themeMgr.saveLanguageCode("bn")
        themeMgr.savePureBlack(true)
        themeMgr.saveDynamicTheme(true)

        val backup = generateBackupData(context, includeRoom = false)
        assertTrue("Backup JSON must include theme_datastore_prefs", backup.has("theme_datastore_prefs"))

        // Overwrite with defaults
        themeMgr.saveAppThemeMode("Dark")
        themeMgr.saveAccentColor("0xFF3182CE")
        themeMgr.saveGridViewSize(1)
        themeMgr.saveLanguageCode("en")
        themeMgr.savePureBlack(false)
        themeMgr.saveDynamicTheme(false)

        restoreBackupData(context, backup, restoreRoom = false)

        assertEquals("Light", themeMgr.appThemeMode.first())
        assertEquals("0xFFE53E3E", themeMgr.accentColor.first())
        assertEquals(3, themeMgr.gridViewSize.first())
        assertEquals("bn", themeMgr.languageCode.first())
        assertTrue(themeMgr.isPureBlack.first())
        assertTrue(themeMgr.isDynamicTheme.first())
    }

    @Test
    fun listeningInsights_countsLocalFavoritesFromSongMetadataDao() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        db.songMetadataDao().insertOrUpdate(SongMetadataEntity(songId = 101L, isFavorite = true))
        db.songMetadataDao().insertOrUpdate(SongMetadataEntity(songId = 102L, isFavorite = true))

        val summaries = ListeningInsightsRepository.loadPlaylistsOnly(context)
        val liked = summaries.firstOrNull { it.type == "liked" }
        assertNotNull(liked)
        assertTrue("Liked count should include songMetadataDao favorites (>= 2)", (liked?.trackCount ?: 0) >= 2)
    }

    @Test
    fun browseResponse_musicThumbnailRenderer_deserializesWithoutRecursion() {
        val json = Json { ignoreUnknownKeys = true }
        val payload = """{"thumbnails":[{"url":"https://example.com/art.jpg"}]}"""
        val decoded = json.decodeFromString<BrowseResponse.Header.MusicThumbnailRenderer>(payload)
        assertEquals(1, decoded.thumbnails?.size)
        assertEquals("https://example.com/art.jpg", decoded.thumbnails?.first()?.normalizedUrl)
    }

    @Test
    fun trashManager_fileRestoreAndContentUriGuard() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val orig = File(context.cacheDir, "trash_test_orig.mp3")
        val trashed = File(context.cacheDir, "trash_test_trashed.mp3")
        orig.delete()
        trashed.writeText("dummy audio")

        assertTrue(
            TrashManager.restoreItem(
                context,
                TrashedItem(
                    originalPath = orig.absolutePath,
                    trashedPath = trashed.absolutePath,
                    timestamp = System.currentTimeMillis(),
                    isVideo = false,
                ),
            )
        )
        assertTrue(orig.exists())
        orig.delete()

        // Non-existent content:// URI returns false cleanly instead of treating URI as File path
        assertFalse(
            TrashManager.restoreItem(
                context,
                TrashedItem(
                    originalPath = "content://media/external/audio/media/9999999",
                    trashedPath = "content://media/external/audio/media/9999999",
                    timestamp = System.currentTimeMillis(),
                    isVideo = false,
                ),
            )
        )
    }

    @Test
    fun listenTogetherCodec_compressedRoundTripClosesCleanly() {
        val codec = MetroCodec(compressionEnabled = true)
        val longUsername = "LytrixListener_".repeat(12)
        val payload = CreateRoomPayload(username = longUsername)
        val encoded = codec.encode(MessageTypes.CREATE_ROOM, payload)
        val (type, bytes) = codec.decode(encoded)
        assertEquals(MessageTypes.CREATE_ROOM, type)
        val decoded = codec.decodePayload(type, bytes) as? CreateRoomPayload
        assertEquals(longUsername, decoded?.username)
    }

    @Test
    fun privacyCrashReporting_persistsSynchronously() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mgr = PrivacyPreferencesManager(context)
        mgr.setCrashReportingEnabled(false)
        assertFalse(PrivacyPreferencesManager.isCrashReportingEnabled(context))
        mgr.setCrashReportingEnabled(true)
        assertTrue(PrivacyPreferencesManager.isCrashReportingEnabled(context))
    }

    @Test
    fun manifestComponents_andNotificationVectorDrawable_areValid() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager

        val bootInfo = pm.getReceiverInfo(ComponentName(context, BootCompletedReceiver::class.java), 0)
        assertTrue("BootCompletedReceiver must be exported", bootInfo.exported)

        val alarmInfo = pm.getReceiverInfo(ComponentName(context, MusicAlarmReceiver::class.java), 0)
        assertFalse("MusicAlarmReceiver must not be exported", alarmInfo.exported)

        val backupInfo = pm.getReceiverInfo(ComponentName(context, ScheduledBackupReceiver::class.java), 0)
        assertFalse("ScheduledBackupReceiver must not be exported", backupInfo.exported)

        val releaseInfo = pm.getReceiverInfo(ComponentName(context, NewReleaseReceiver::class.java), 0)
        assertFalse("NewReleaseReceiver must not be exported", releaseInfo.exported)

        val crashLogsInfo = pm.getActivityInfo(ComponentName(context, CrashLogsActivity::class.java), 0)
        assertTrue("CrashLogsActivity must be exported for launcher shortcut", crashLogsInfo.exported)

        val drawable = ContextCompat.getDrawable(context, R.drawable.ic_notification_lytrix)
        assertNotNull("Notification icon drawable must load", drawable)
    }

    @Test
    fun scheduledBackupManager_rollingBackupRoundTrip() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val savedDest = ScheduledBackupManager.runAutoBackupNow(context)
        assertTrue(savedDest.isNotBlank())
        val loaded = ScheduledBackupManager.loadLatestAutoBackupJson(context)
        assertNotNull(loaded)
        assertTrue(loaded!!.second.has("datastore_prefs"))
    }

    @Test
    fun openRouterService_usesAnthropicHeadersAndSchemaForClaude() = runBlocking {
        var capturedHeaders = ""
        var capturedBody = ""
        val server = ServerSocket(0)
        val serverThread = thread(start = true) {
            server.accept().use { socket ->
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                val headerLines = mutableListOf<String>()
                var contentLength = 0
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    headerLines.add(line)
                    if (line.lowercase(Locale.US).startsWith("content-length:")) {
                        contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                    }
                }
                val buf = CharArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val n = reader.read(buf, read, contentLength - read)
                    if (n < 0) break
                    read += n
                }
                capturedHeaders = headerLines.joinToString("\n")
                capturedBody = String(buf, 0, read)

                val bodyJson = """{"content":[{"text":"{\"lines\":[\"হ্যালো\"]}"}]}"""
                val httpResp = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${bodyJson.toByteArray(Charsets.UTF_8).size}\r\nConnection: close\r\n\r\n$bodyJson"
                socket.getOutputStream().write(httpResp.toByteArray(Charsets.UTF_8))
                socket.getOutputStream().flush()
            }
            server.close()
        }

        // Endpoint contains api.anthropic.com as host hint via local path /api.anthropic.com/v1/messages
        val result = OpenRouterService.translate(
            text = "Hello",
            targetLanguage = "Bengali",
            apiKey = "sk-ant-test",
            baseUrl = "http://127.0.0.1:${server.localPort}/api.anthropic.com/v1/messages",
            model = "claude-sonnet-4-20250514",
            mode = "Translated",
            maxRetries = 0,
        )
        serverThread.join(3000)

        assertTrue("Translation should succeed: ${result.exceptionOrNull()}", result.isSuccess)
        assertEquals(listOf("হ্যালো"), result.getOrNull())
        assertTrue(capturedHeaders.contains("x-api-key: sk-ant-test", ignoreCase = true))
        assertTrue(capturedHeaders.contains("anthropic-version: 2023-06-01", ignoreCase = true))
        assertFalse(capturedHeaders.contains("Authorization: Bearer", ignoreCase = true))
        assertTrue(capturedBody.contains("\"max_tokens\":4096"))
        assertTrue(capturedBody.contains("\"system\":"))
    }

    @Test
    fun downloadFileHelper_nonAsciiTitlesDoNotCollide_andPreserveLegacyLookup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bnTitle1 = "আমার সোনার বাংলা"
        val bnTitle2 = "তুমি রবে নীরবে"
        val id1 = "yt_bn_001"
        val id2 = "yt_bn_002"

        val canonical1 = DownloadFileHelper.canonicalAudioFile(context, id1, bnTitle1)!!
        val canonical2 = DownloadFileHelper.canonicalAudioFile(context, id2, bnTitle2)!!
        canonical1.parentFile?.mkdirs()
        assertFalse("Non-ASCII tracks with distinct IDs must not share filenames", canonical1.name == canonical2.name)

        try {
            canonical1.writeBytes(byteArrayOf(1, 2, 3, 4))
            assertTrue(DownloadFileHelper.isSongDownloaded(context, id1, bnTitle1))
            assertFalse(DownloadFileHelper.isSongDownloaded(context, id2, bnTitle2))

            // Verify legacy fallback works for owned non-ASCII download without leaking to unowned tracks
            val legacyTitleA = "বাংলা গান এক"
            val legacyTitleB = "বাংলা গান দুই"
            val legacyFileA = DownloadFileHelper.legacyAudioFile(context, legacyTitleA)!!
            legacyFileA.writeBytes(byteArrayOf(5, 6, 7, 8))
            context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE)
                .edit()
                .putString("song_legacy_bn_1", """{"id":"legacy_bn_1","name":"$legacyTitleA"}""")
                .commit()

            assertTrue(DownloadFileHelper.isSongDownloaded(context, "legacy_bn_1", legacyTitleA))
            assertFalse(
                "Unowned non-ASCII track must not falsely match legacy underscores file",
                DownloadFileHelper.isSongDownloaded(context, "legacy_bn_2", legacyTitleB)
            )

            // Export public filename keeps Bengali characters cleanly
            val publicExport = DownloadFileHelper.publicExportBaseName(id1, bnTitle1)
            assertTrue(publicExport.contains("আমার"))
            assertFalse(publicExport == "____")

            assertTrue(DownloadFileHelper.deleteSongFiles(context, id1, bnTitle1))
            assertFalse(canonical1.exists())
        } finally {
            canonical1.delete()
            canonical2.delete()
            DownloadFileHelper.legacyAudioFile(context, "বাংলা গান এক")?.delete()
            context.getSharedPreferences("downloaded_meta", Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun thumbnailRenderer_upgradesGoogleUrl_andPreservesSignedSqpUrl() {
        val unsigned = ThumbnailRenderer(
            musicThumbnailRenderer = ThumbnailRenderer.MusicThumbnailRenderer(
                thumbnail = Thumbnails(
                    listOf(
                        Thumbnail("https://lh3.googleusercontent.com/abc123=w120-h120-l90-rj", 120, 120),
                    )
                )
            )
        )
        assertEquals(
            "https://lh3.googleusercontent.com/abc123=w1080-h1080-l90-rj",
            unsigned.getThumbnailUrl()
        )

        val signedUrl = "https://yt3.googleusercontent.com/xyz=w226-h226-p-k-no-nu?sqp=-oaymwEWC"
        val signed = ThumbnailRenderer(
            musicThumbnailRenderer = ThumbnailRenderer.MusicThumbnailRenderer(
                thumbnail = Thumbnails(listOf(Thumbnail(signedUrl, 226, 226)))
            )
        )
        assertEquals(signedUrl, signed.getThumbnailUrl())

        val ytImgSqp = ThumbnailRenderer(
            musicThumbnailRenderer = ThumbnailRenderer.MusicThumbnailRenderer(
                thumbnail = Thumbnails(
                    listOf(
                        Thumbnail("https://i.ytimg.com/vi/abc123XYZ/hqdefault.jpg?sqp=-oaymwEWCKgB", 480, 360),
                    )
                )
            )
        )
        assertEquals(
            "https://i.ytimg.com/vi/abc123XYZ/hq720.jpg",
            ytImgSqp.getThumbnailUrl()
        )
    }

    @Test
    fun playerResponse_deserializesWithoutAdaptiveFormats() {
        val jsonStr = """
            {
              "playabilityStatus": { "status": "OK" },
              "streamingData": {
                "expiresInSeconds": 21600
              }
            }
        """.trimIndent()
        val parsed = Json { ignoreUnknownKeys = true }.decodeFromString<PlayerResponse>(jsonStr)
        assertEquals("OK", parsed.playabilityStatus.status)
        assertTrue(parsed.streamingData?.adaptiveFormats?.isEmpty() == true)
        assertEquals(21600, parsed.streamingData?.expiresInSeconds)
    }

    @Test
    fun artworkSizing_bucketsUrlsAndProtectsSquareCrop() {
        val interceptor = ArtworkSizingInterceptor()
        assertEquals(
            "https://lh3.googleusercontent.com/abc=s256",
            interceptor.bucketedArtworkUrl("https://lh3.googleusercontent.com/abc=w1080-h1080", 156),
        )
        assertEquals(
            "https://lh3.googleusercontent.com/abc=s544",
            interceptor.bucketedArtworkUrl("https://lh3.googleusercontent.com/abc=w1080-h1080", 405),
        )
        assertEquals(
            "https://lh3.googleusercontent.com/abc=w544-h544-s",
            interceptor.bucketedArtworkUrl("https://lh3.googleusercontent.com/abc=w120-h120-s?sqp=sig", 405),
        )
        assertEquals(
            "https://i.ytimg.com/vi/abc123/mqdefault.jpg",
            interceptor.bucketedArtworkUrl("https://i.ytimg.com/vi/abc123/maxresdefault.jpg", 156),
        )
        assertEquals(
            "https://i.ytimg.com/vi/abc123/hq720.jpg",
            interceptor.bucketedArtworkUrl("https://i.ytimg.com/vi/abc123/maxresdefault.jpg", 405),
        )
    }

    @Test
    fun videoArtworkFallback_stepsDownFromMaxresAndHq720() {
        val fallback = VideoArtworkFallbackInterceptor()
        assertEquals(
            "https://i.ytimg.com/vi/vid1/hq720.jpg",
            fallback.getFallbackUrl("https://i.ytimg.com/vi/vid1/maxresdefault.jpg"),
        )
        assertEquals(
            "https://i.ytimg.com/vi/vid1/hqdefault.jpg",
            fallback.getFallbackUrl("https://i.ytimg.com/vi/vid1/hq720.jpg"),
        )
        assertEquals(
            "https://i.ytimg.com/vi/vid1/mqdefault.jpg",
            fallback.getSecondaryFallbackUrl("https://i.ytimg.com/vi/vid1/hq720.jpg"),
        )
    }

    @Test
    fun backup_excludesAndIgnoresPremiumEntitlementKeys() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val isPremKey = androidx.datastore.preferences.core.booleanPreferencesKey("is_premium")
        val expiryKey = androidx.datastore.preferences.core.longPreferencesKey("subscription_expiry")
        context.dataStore.edit { prefs ->
            prefs[isPremKey] = true
            prefs[expiryKey] = System.currentTimeMillis() + 30L * 86_400_000L
        }
        val exported = generateBackupData(context, includeRoom = false)
        val dsObj = exported.getJSONObject("datastore_prefs")
        assertFalse(dsObj.has("is_premium"))
        assertFalse(dsObj.has("subscription_expiry"))

        // Clear local datastore and verify restoreBackupData ignores injected premium keys in JSON
        context.dataStore.edit { prefs -> prefs.clear() }
        val injectedJson = org.json.JSONObject().apply {
            put("datastore_prefs", org.json.JSONObject().apply {
                put("is_premium", "true")
                put("subscription_expiry", (System.currentTimeMillis() + 90L * 86_400_000L).toString())
            })
        }
        restoreBackupData(context, injectedJson, restoreRoom = false)
        val restored = context.dataStore.data.first()
        assertFalse(restored[isPremKey] ?: false)
        assertEquals(0L, restored[expiryKey] ?: 0L)
    }

    @Test
    fun appIconManager_hasSingleDefaultAliasWithoutDuplicates() {
        val opts = com.musicplayer.lytrix.appicon.AppIconManager.options
        assertEquals(3, opts.size)
        val defaults = opts.filter { it.isDefault }
        assertEquals(1, defaults.size)
        assertEquals("winter", defaults.first().id)
        assertEquals("com.musicplayer.lytrix.launcher.DefaultIconAlias", defaults.first().aliasClassName)
        assertEquals(opts.size, opts.map { it.aliasClassName }.distinct().size)
    }

    @Test
    fun manifestComponents_includesMusicAlarmService() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val svcInfo = context.packageManager.getServiceInfo(
            ComponentName(context, MusicAlarmService::class.java),
            0
        )
        assertFalse("MusicAlarmService must not be exported", svcInfo.exported)
    }

    @Test
    fun youtubePrefs_savesAndClearsAvatarUrl() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = YoutubePreferencesManager(context)
        val expectedUrl = "https://yt3.ggpht.com/test-avatar=s1080"
        prefs.saveAuthData(
            cookie = "SAPISID=test",
            visitorData = "v1",
            dataSyncId = "d1",
            authUser = "0",
            accountName = "Shuvro",
            accountEmail = "shuvro@example.com",
            accountChannelHandle = "@shuvro",
            accountAvatarUrl = expectedUrl,
        )
        assertEquals(expectedUrl, prefs.accountAvatarUrl.first())
        prefs.clearAuthData()
        assertEquals("", prefs.accountAvatarUrl.first())
    }

    @Test
    fun lrcLib_parsesOneTwoAndThreeDigitMillis() {
        val raw = """
            [00:01.5]One digit
            [00:10.25]Two digits
            [01:23.456]Three digits
            [02:00]No fraction
        """.trimIndent()
        val parsed = com.musicplayer.lytrix.lyrics.lrclib.LrcLib.Lyrics(raw).sentences
        assertNotNull(parsed)
        assertEquals("One digit", parsed!![1500L])
        assertEquals("Two digits", parsed[10250L])
        assertEquals("Three digits", parsed[83456L])
        assertEquals("No fraction", parsed[120000L])
    }

    @Test
    fun customEq_retainsLpqAndHpqWithZeroGain() {
        val processor = com.musicplayer.lytrix.eq.audio.CustomEqualizerAudioProcessor()
        processor.configure(
            androidx.media3.common.audio.AudioProcessor.AudioFormat(
                48000,
                2,
                androidx.media3.common.C.ENCODING_PCM_16BIT
            )
        )
        processor.flush()
        processor.applyProfile(
            com.musicplayer.lytrix.eq.data.ParametricEQ(
                preamp = -2.0,
                bands = listOf(
                    com.musicplayer.lytrix.eq.data.ParametricEQBand(
                        frequency = 80.0,
                        gain = 0.0,
                        q = 0.71,
                        filterType = com.musicplayer.lytrix.eq.data.FilterType.HPQ
                    ),
                    com.musicplayer.lytrix.eq.data.ParametricEQBand(
                        frequency = 12000.0,
                        gain = 0.0,
                        q = 0.71,
                        filterType = com.musicplayer.lytrix.eq.data.FilterType.LPQ
                    ),
                )
            )
        )
        assertTrue(processor.isEnabled())
        processor.disable()
    }

    @Test
    fun lyricsFetcher_includesFreeMetrolistProviders() {
        val names = com.musicplayer.lytrix.utils.LyricsFetcher.PROVIDER_NAMES
        assertTrue(names.contains("lrc.red"))
        assertTrue(names.contains("Unison"))
        assertTrue(names.contains("Paxsenix"))
    }

    @Test
    fun appIconManager_ensureValidLauncherAlias_runsWithoutError() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.musicplayer.lytrix.appicon.AppIconManager.ensureValidLauncherAlias(context)
        val current = com.musicplayer.lytrix.appicon.AppIconManager.getCurrentIcon(context)
        assertEquals("winter", current.id)
    }

    @Test
    fun wrappedHomeCardPrefs_resetsPriorDismissalOnV2UpgradeAndRespectsNewDismissal() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val today = java.time.LocalDate.of(2026, 12, 12)
        context.getSharedPreferences("wrapped_home_card_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("wrapped_songs_tab_reset_v1", true)
            .putInt("wrapped_card_dismissed_year", 2026)
            .remove("wrapped_songs_tab_reset_v2")
            .apply()

        assertTrue(com.musicplayer.lytrix.ui.stats.WrappedHomeCardPrefs.isDue(context, today))
        com.musicplayer.lytrix.ui.stats.WrappedHomeCardPrefs.dismissForYear(context, 2026)
        assertFalse(com.musicplayer.lytrix.ui.stats.WrappedHomeCardPrefs.isDue(context, today))
    }

    @Test
    fun playbackService_tracksVideoMetadataAndStickyVideoPreference() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appPrefs = context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
        assertTrue(appPrefs.getBoolean("sticky_video_mode", true))
        appPrefs.edit().putBoolean("sticky_video_mode", false).apply()
        assertFalse(appPrefs.getBoolean("sticky_video_mode", true))

        com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(true, 4242L)
        assertTrue(com.musicplayer.lytrix.service.PlaybackService.serviceVideoModeActive)
        assertEquals(4242L, com.musicplayer.lytrix.service.PlaybackService.activeVideoSongId)
        com.musicplayer.lytrix.service.PlaybackService.updateServiceVideoMetadata(false, null)
        assertFalse(com.musicplayer.lytrix.service.PlaybackService.serviceVideoModeActive)
        assertEquals(null, com.musicplayer.lytrix.service.PlaybackService.activeVideoSongId)
    }

    @Test
    fun podcastPage_parsesEpisodesFromMpedBrowseAndQueueTargetFallback() {
        val mpedRenderer = com.musicplayer.lytrix.innertube.models.MusicMultiRowListItemRenderer(
            title = com.musicplayer.lytrix.innertube.models.Runs(
                listOf(
                    com.musicplayer.lytrix.innertube.models.Run(
                        text = "Cristiano Episode 1",
                        navigationEndpoint = com.musicplayer.lytrix.innertube.models.NavigationEndpoint(
                            browseEndpoint = com.musicplayer.lytrix.innertube.models.BrowseEndpoint(browseId = "MPEDabc12345678")
                        )
                    )
                )
            ),
            subtitle = null,
            secondSubtitle = com.musicplayer.lytrix.innertube.models.Runs(
                listOf(
                    com.musicplayer.lytrix.innertube.models.Run("Dec 12, 2026", null),
                    com.musicplayer.lytrix.innertube.models.Run(" • ", null),
                    com.musicplayer.lytrix.innertube.models.Run("25 min", null),
                )
            ),
            thumbnail = ThumbnailRenderer(
                musicThumbnailRenderer = ThumbnailRenderer.MusicThumbnailRenderer(
                    thumbnail = Thumbnails(listOf(Thumbnail("https://example.com/ep1.jpg", 544, 544)))
                ),
                croppedSquareThumbnailRenderer = null
            ),
            onTap = null,
        )

        val ep1 = com.musicplayer.lytrix.innertube.pages.PodcastPage.fromMusicMultiRowListItemRenderer(mpedRenderer)
        assertNotNull(ep1)
        assertEquals("abc12345678", ep1?.id)
        assertEquals("Cristiano Episode 1", ep1?.title)

        val queueMenuRenderer = mpedRenderer.copy(
            title = com.musicplayer.lytrix.innertube.models.Runs(
                listOf(com.musicplayer.lytrix.innertube.models.Run("Episode 2", null))
            ),
            menu = com.musicplayer.lytrix.innertube.models.Menu(
                menuRenderer = com.musicplayer.lytrix.innertube.models.Menu.MenuRenderer(
                    items = listOf(
                        com.musicplayer.lytrix.innertube.models.Menu.MenuRenderer.Item(
                            menuNavigationItemRenderer = null,
                            menuServiceItemRenderer = com.musicplayer.lytrix.innertube.models.Menu.MenuRenderer.Item.MenuServiceItemRenderer(
                                text = com.musicplayer.lytrix.innertube.models.Runs(emptyList()),
                                icon = com.musicplayer.lytrix.innertube.models.Icon("ADD_TO_QUEUE"),
                                serviceEndpoint = com.musicplayer.lytrix.innertube.models.NavigationEndpoint(
                                    queueAddEndpoint = com.musicplayer.lytrix.innertube.models.QueueAddEndpoint(
                                        queueInsertPosition = "INSERT_AFTER_CURRENT_VIDEO",
                                        queueTarget = com.musicplayer.lytrix.innertube.models.QueueAddEndpoint.QueueTarget(
                                            videoId = "xyz98765432",
                                            playlistId = null
                                        )
                                    )
                                )
                            ),
                            toggleMenuServiceItemRenderer = null
                        )
                    ),
                    topLevelButtons = null
                )
            )
        )

        val ep2 = com.musicplayer.lytrix.innertube.pages.PodcastPage.fromMusicMultiRowListItemRenderer(queueMenuRenderer)
        assertNotNull(ep2)
        assertEquals("xyz98765432", ep2?.id)
    }

    @Test
    fun mpspAndUcChannelJson_decodesBrowseResponseAndExtractsPodcastEpisodes() {
        @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
        val ytJson = kotlinx.serialization.json.Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }
        val channelBrowseJson = """
            {
              "responseContext": {},
              "header": {
                "musicVisualHeaderRenderer": {
                  "title": {"runs": [{"text": "UR · Cristiano"}]},
                  "foregroundThumbnail": {"musicThumbnailRenderer": {"thumbnail": {"thumbnails": [{"url": "https://example.com/a.jpg", "width": 544, "height": 544}]}}},
                  "thumbnail": {"musicThumbnailRenderer": {"thumbnail": {"thumbnails": [{"url": "https://example.com/b.jpg", "width": 544, "height": 544}]}}}
                }
              },
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [{
                    "tabRenderer": {
                      "content": {
                        "sectionListRenderer": {
                          "contents": [{
                            "musicCarouselShelfRenderer": {
                              "header": {
                                "musicCarouselShelfBasicHeaderRenderer": {
                                  "title": {"runs": [{"text": "Latest episodes"}]}
                                }
                              },
                              "itemSize": "MUSIC_CAROUSEL_ITEM_SIZE_MULTI_ROW",
                              "contents": [{
                                "musicMultiRowListItemRenderer": {
                                  "title": {
                                    "runs": [{
                                      "text": "I Meet MrBeast To Break The Internet!!",
                                      "navigationEndpoint": {"browseEndpoint": {"browseId": "MPEDaDF_ESN80r8"}}
                                    }]
                                  },
                                  "subtitle": {"runs": [{"text": "71M views"}, {"text": " • "}, {"text": "Nov 21, 2024"}]},
                                  "playbackProgress": {"musicPlaybackProgressRenderer": {"playbackProgressPercentage": 0}},
                                  "thumbnail": {"musicThumbnailRenderer": {"thumbnail": {"thumbnails": [{"url": "https://i.ytimg.com/vi/aDF_ESN80r8/hq720.jpg", "width": 800, "height": 450}]}}}
                                }
                              }]
                            }
                          }]
                        }
                      }
                    }
                  }]
                }
              }
            }
        """.trimIndent()
        val response = ytJson.decodeFromString<BrowseResponse>(channelBrowseJson)
        val contents = response.contents
            ?.singleColumnBrowseResultsRenderer
            ?.tabs
            ?.firstOrNull()
            ?.tabRenderer
            ?.content
            ?.sectionListRenderer
            ?.contents
            .orEmpty()
        val multiRows = contents.flatMap { it.musicCarouselShelfRenderer?.contents.orEmpty() }
            .mapNotNull { it.musicMultiRowListItemRenderer }
        val episodes = multiRows.mapNotNull {
            com.musicplayer.lytrix.innertube.pages.PodcastPage.fromMusicMultiRowListItemRenderer(it)
        }
        assertEquals(1, episodes.size)
        assertEquals("aDF_ESN80r8", episodes.first().id)
        assertEquals("I Meet MrBeast To Break The Internet!!", episodes.first().title)
    }

    @Test
    fun mergeBackupData_unionsLikesPlaylistsAlarmsAndStripsEntitlements() {
        val localJson = JSONObject().apply {
            put(
                "datastore_prefs",
                JSONObject().apply {
                    put("app_theme_mode", "dark")
                    put("audio_ms", "12000")
                    put("claimed_task_daily_listen", "true")
                    put("is_premium", "true")
                }
            )
            put(
                "online_liked_songs",
                JSONObject().apply {
                    put("liked_ids", JSONArray(listOf("song_a")))
                    put("song_data_song_a", "{\"id\":\"song_a\",\"title\":\"Local Song\"}")
                }
            )
            put(
                "subscribed_artists_prefs",
                JSONObject().apply {
                    put("subscribed_ids", JSONArray(listOf("art_1")))
                    put("artist_data_art_1", "{\"name\":\"Artist 1\"}")
                }
            )
            put("online_playlists_meta", JSONObject().apply { put("names", JSONArray(listOf("Favorites", "Workout"))) })
            put(
                "online_playlists_data",
                JSONObject().apply {
                    put("Favorites", JSONObject().apply { put("s1", "{\"id\":\"s1\"}") })
                    put("Workout", JSONObject().apply { put("s2", "{\"id\":\"s2\"}") })
                }
            )
            put("playlist_time", JSONObject().apply { put("Favorites", 100L) })
            put(
                "music_alarm_prefs_json",
                JSONArray().apply {
                    put(JSONObject().apply { put("id", "alarm_1"); put("hour", 7); put("minute", 30); put("label", "Morning") })
                }.toString()
            )
        }

        val cloudJson = JSONObject().apply {
            put(
                "datastore_prefs",
                JSONObject().apply {
                    put("app_theme_mode", "light")
                    put("audio_ms", "45000")
                    put("claimed_task_daily_listen", "false")
                    put("claimed_task_ad_watch", "true")
                    put("is_premium_plus", "true")
                    put("subscription_expiry", "999999999")
                }
            )
            put(
                "online_liked_songs",
                JSONObject().apply {
                    put("liked_ids", JSONArray(listOf("song_b")))
                    put("song_data_song_b", "{\"id\":\"song_b\",\"title\":\"Cloud Song\"}")
                }
            )
            put(
                "subscribed_artists_prefs",
                JSONObject().apply {
                    put("subscribed_ids", JSONArray(listOf("art_2")))
                    put("artist_data_art_2", "{\"name\":\"Artist 2\"}")
                }
            )
            put("online_playlists_meta", JSONObject().apply { put("names", JSONArray(listOf("Favorites", "Chill"))) })
            put(
                "online_playlists_data",
                JSONObject().apply {
                    put("Favorites", JSONObject().apply { put("s3", "{\"id\":\"s3\"}") })
                    put("Chill", JSONObject().apply { put("s4", "{\"id\":\"s4\"}") })
                }
            )
            put("playlist_time", JSONObject().apply { put("Favorites", 500L); put("Chill", 250L) })
            put(
                "music_alarm_prefs_json",
                JSONArray().apply {
                    put(JSONObject().apply { put("id", "alarm_1"); put("hour", 6); put("minute", 0); put("label", "Old Cloud") })
                    put(JSONObject().apply { put("id", "alarm_2"); put("hour", 22); put("minute", 15); put("label", "Sleep") })
                }.toString()
            )
        }

        val merged = mergeBackupData(localJson, cloudJson)

        val mergedDs = merged.getJSONObject("datastore_prefs")
        assertEquals("dark", mergedDs.getString("app_theme_mode"))
        assertEquals("45000", mergedDs.getString("audio_ms"))
        assertEquals("true", mergedDs.getString("claimed_task_daily_listen"))
        assertEquals("true", mergedDs.getString("claimed_task_ad_watch"))
        assertFalse(mergedDs.has("is_premium"))
        assertFalse(mergedDs.has("is_premium_plus"))
        assertFalse(mergedDs.has("subscription_expiry"))

        val mergedLikes = merged.getJSONObject("online_liked_songs")
        val likedArr = mergedLikes.getJSONArray("liked_ids")
        assertEquals(listOf("song_a", "song_b"), (0 until likedArr.length()).map { likedArr.getString(it) })
        assertTrue(mergedLikes.has("song_data_song_a"))
        assertTrue(mergedLikes.has("song_data_song_b"))

        val mergedArtists = merged.getJSONObject("subscribed_artists_prefs").getJSONArray("subscribed_ids")
        assertEquals(listOf("art_1", "art_2"), (0 until mergedArtists.length()).map { mergedArtists.getString(it) })

        val plNames = merged.getJSONObject("online_playlists_meta").getJSONArray("names")
        assertEquals(listOf("Favorites", "Workout", "Chill"), (0 until plNames.length()).map { plNames.getString(it) })
        val favTracks = merged.getJSONObject("online_playlists_data").getJSONObject("Favorites")
        assertTrue(favTracks.has("s1"))
        assertTrue(favTracks.has("s3"))
        assertEquals(500L, merged.getJSONObject("playlist_time").getLong("Favorites"))

        val alarms = JSONArray(merged.getString("music_alarm_prefs_json"))
        assertEquals(2, alarms.length())
        assertEquals("Morning", alarms.getJSONObject(0).getString("label"))
        assertEquals("Sleep", alarms.getJSONObject(1).getString("label"))
    }

    @Test
    fun restoreBackupData_clearsStalePlaylistsAndSubscribedArtists() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE)
            .edit().putStringSet("names", setOf("StaleOldPlaylist")).commit()
        context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE)
            .edit().putStringSet("names", setOf("StaleShowPl")).commit()
        context.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)
            .edit().putStringSet("subscribed_ids", setOf("stale_artist")).putString("artist_data_stale_artist", "{}").commit()

        val incomingBackup = JSONObject().apply {
            put("online_playlists_meta", JSONObject().apply { put("names", JSONArray(listOf("FreshPlaylist"))) })
            put("online_playlists_data", JSONObject().apply { put("FreshPlaylist", JSONObject().apply { put("x1", "{\"id\":\"x1\"}") }) })
            put("online_shows_playlists_meta", JSONObject().apply { put("names", JSONArray()) })
            put("subscribed_artists_prefs", JSONObject().apply {
                put("subscribed_ids", JSONArray(listOf("fresh_artist")))
                put("artist_data_fresh_artist", "{\"name\":\"Fresh\"}")
            })
        }

        restoreBackupData(context, incomingBackup, restoreRoom = false)

        val plNames = context.getSharedPreferences("online_playlists_meta", Context.MODE_PRIVATE).getStringSet("names", emptySet())
        val showNames = context.getSharedPreferences("online_shows_playlists_meta", Context.MODE_PRIVATE).getStringSet("names", emptySet())
        val artistPrefs = context.getSharedPreferences("subscribed_artists_prefs", Context.MODE_PRIVATE)

        assertEquals(setOf("FreshPlaylist"), plNames)
        assertEquals(emptySet<String>(), showNames)
        assertEquals(setOf("fresh_artist"), artistPrefs.getStringSet("subscribed_ids", emptySet()))
        assertFalse(artistPrefs.contains("artist_data_stale_artist"))
    }

    @Test
    fun isValidLytrixBackup_rejectsArbitraryJsonObjects() {
        assertFalse(isValidLytrixBackup(JSONObject("{\"hello\":\"world\"}")))
        assertTrue(isValidLytrixBackup(JSONObject("{\"online_liked_songs\":{\"liked_ids\":[]}}")))
        assertTrue(isValidLytrixBackup(JSONObject("{\"room_databases\":{}}")))
    }

    @Test
    fun buildMergedLocalRestorePayload_preservesOnlineMergeAndControlsOfflineRoomDb() {
        val currentLocal = JSONObject().apply {
            put(
                "online_liked_songs",
                JSONObject().apply {
                    put("liked_ids", JSONArray(listOf("current_song")))
                    put("song_data_current_song", "{\"id\":\"current_song\"}")
                }
            )
            put("room_databases", JSONObject().apply { put("current.db.gz", "CURRENT") })
        }
        val fileBackup = JSONObject().apply {
            put(
                "online_liked_songs",
                JSONObject().apply {
                    put("liked_ids", JSONArray(listOf("file_song")))
                    put("song_data_file_song", "{\"id\":\"file_song\"}")
                }
            )
            put("room_databases", JSONObject().apply { put("app_database.gz", "FILE_DB_BYTES") })
        }

        val withRoom = buildMergedLocalRestorePayload(currentLocal, fileBackup, restoreOfflineDb = true)
        assertTrue(withRoom.has("room_databases"))
        assertEquals("FILE_DB_BYTES", withRoom.getJSONObject("room_databases").getString("app_database.gz"))
        val likesWithRoom = withRoom.getJSONObject("online_liked_songs").getJSONArray("liked_ids")
        assertEquals(listOf("current_song", "file_song"), (0 until likesWithRoom.length()).map { likesWithRoom.getString(it) })

        val withoutRoom = buildMergedLocalRestorePayload(currentLocal, fileBackup, restoreOfflineDb = false)
        assertFalse(withoutRoom.has("room_databases"))
        val likesWithoutRoom = withoutRoom.getJSONObject("online_liked_songs").getJSONArray("liked_ids")
        assertEquals(listOf("current_song", "file_song"), (0 until likesWithoutRoom.length()).map { likesWithoutRoom.getString(it) })
    }

    @Test
    fun generateBackupData_recoversLegacySongDataKeyForLikedPodcastsAndAudiobooks() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("online_liked_podcasts", Context.MODE_PRIVATE).edit()
            .clear()
            .putStringSet("liked_ids", setOf("pod_1"))
            .putString("song_data_pod_1", "{\"id\":\"pod_1\",\"title\":\"Pod Show\"}")
            .commit()
        context.getSharedPreferences("online_liked_audiobooks", Context.MODE_PRIVATE).edit()
            .clear()
            .putStringSet("liked_ids", setOf("ab_1"))
            .putString("song_data_ab_1", "{\"id\":\"ab_1\",\"title\":\"Book\"}")
            .commit()

        val backup = generateBackupData(context, includeRoom = false)
        val pods = backup.getJSONObject("online_liked_podcasts")
        val abs = backup.getJSONObject("online_liked_audiobooks")

        assertTrue(pods.optString("podcast_data_pod_1").contains("Pod Show"))
        assertTrue(abs.optString("audiobook_data_ab_1").contains("Book"))
    }

    @Test
    fun restoreBackupData_clearsStaleThemeLaterItemsAndAlarmsOnFullBackup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val themeMgr = ThemePreferencesManager(context)
        themeMgr.saveCustomBackgroundUri("content://stale/bg.jpg")
        context.getSharedPreferences("online_podcast_Episodes for later", Context.MODE_PRIVATE).edit()
            .putString("stale_ep", "{\"id\":\"stale_ep\"}")
            .commit()
        context.getSharedPreferences("music_alarm_prefs", Context.MODE_PRIVATE).edit()
            .putString("alarms_json_v1", "[{\"id\":\"stale_alarm\"}]")
            .commit()

        val cleanFullBackup = JSONObject().apply {
            put("datastore_prefs", JSONObject().apply { put("app_theme_mode", "light") })
            put("theme_datastore_prefs", JSONObject().apply { put("app_theme_mode", "Light") })
            put("online_podcasts_meta", JSONObject().apply { put("names", JSONArray()) })
            put("online_podcasts_data", JSONObject())
        }

        restoreBackupData(context, cleanFullBackup, restoreRoom = false)

        val restoredTheme = themeMgr.exportToJson()
        assertFalse(restoredTheme.has("custom_bg_uri"))
        assertEquals("Light", restoredTheme.optString("app_theme_mode"))
        assertTrue(
            context.getSharedPreferences("online_podcast_Episodes for later", Context.MODE_PRIVATE).all.isEmpty()
        )
        assertTrue(
            context.getSharedPreferences("music_alarm_prefs", Context.MODE_PRIVATE).all.isEmpty()
        )
    }

    @Test
    fun onboardingPreferences_tracksCompletionAndResolvesSdkPermissions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.musicplayer.lytrix.onboarding.OnboardingPreferences.reset(context)
        assertFalse(com.musicplayer.lytrix.onboarding.OnboardingPreferences.isCompleted(context))

        com.musicplayer.lytrix.onboarding.OnboardingPreferences.markCompleted(context)
        assertTrue(com.musicplayer.lytrix.onboarding.OnboardingPreferences.isCompleted(context))

        val permsApi33 = com.musicplayer.lytrix.onboarding.OnboardingPreferences.mediaPermissionsForSdk(33).toSet()
        assertTrue(android.Manifest.permission.READ_MEDIA_AUDIO in permsApi33)
        assertTrue(android.Manifest.permission.READ_MEDIA_VIDEO in permsApi33)
        assertTrue(android.Manifest.permission.READ_MEDIA_IMAGES in permsApi33)

        val permsApi31 = com.musicplayer.lytrix.onboarding.OnboardingPreferences.mediaPermissionsForSdk(31).toSet()
        assertTrue(android.Manifest.permission.READ_EXTERNAL_STORAGE in permsApi31)
        assertTrue(android.Manifest.permission.WRITE_EXTERNAL_STORAGE in permsApi31)

        val startupApi33 = com.musicplayer.lytrix.onboarding.OnboardingPreferences.startupPermissionsForSdk(33).toSet()
        assertTrue(android.Manifest.permission.POST_NOTIFICATIONS in startupApi33)
    }

    @Test
    fun nextRepeatMode_cyclesOffAllOneOff() {
        assertEquals(
            androidx.media3.common.Player.REPEAT_MODE_ALL,
            com.musicplayer.lytrix.ui.PlayerViewModel.nextRepeatMode(androidx.media3.common.Player.REPEAT_MODE_OFF)
        )
        assertEquals(
            androidx.media3.common.Player.REPEAT_MODE_ONE,
            com.musicplayer.lytrix.ui.PlayerViewModel.nextRepeatMode(androidx.media3.common.Player.REPEAT_MODE_ALL)
        )
        assertEquals(
            androidx.media3.common.Player.REPEAT_MODE_OFF,
            com.musicplayer.lytrix.ui.PlayerViewModel.nextRepeatMode(androidx.media3.common.Player.REPEAT_MODE_ONE)
        )
    }

    @Test
    fun shouldTriggerCrossfade_isBlockedUnderRepeatModeOne() {
        assertFalse(
            com.musicplayer.lytrix.service.PlaybackService.shouldTriggerCrossfade(
                crossfadeEnabled = true,
                isPlaying = true,
                isCrossfading = false,
                repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE,
                hasNextMediaItem = true,
                pauseAtEndOfMediaItems = false,
            )
        )
        assertTrue(
            com.musicplayer.lytrix.service.PlaybackService.shouldTriggerCrossfade(
                crossfadeEnabled = true,
                isPlaying = true,
                isCrossfading = false,
                repeatMode = androidx.media3.common.Player.REPEAT_MODE_ALL,
                hasNextMediaItem = true,
                pauseAtEndOfMediaItems = false,
            )
        )
    }

    @Test
    fun shouldAllowNaturalTrackTransition_respectsRepeatModeOne() {
        assertFalse(
            com.musicplayer.lytrix.ui.component.shouldAllowNaturalTrackTransition(
                isTransitionEnabled = true,
                repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE,
            )
        )
        assertTrue(
            com.musicplayer.lytrix.ui.component.shouldAllowNaturalTrackTransition(
                isTransitionEnabled = true,
                repeatMode = androidx.media3.common.Player.REPEAT_MODE_ALL,
            )
        )
        assertTrue(
            com.musicplayer.lytrix.ui.component.shouldAllowNaturalTrackTransition(
                isTransitionEnabled = true,
                repeatMode = androidx.media3.common.Player.REPEAT_MODE_OFF,
            )
        )
        assertFalse(
            com.musicplayer.lytrix.ui.component.shouldAllowNaturalTrackTransition(
                isTransitionEnabled = false,
                repeatMode = androidx.media3.common.Player.REPEAT_MODE_ALL,
            )
        )
    }

    @Test
    fun shouldKeepPlaybackAliveOnTaskRemoved_guardsAllActiveModes() {
        assertFalse(
            com.musicplayer.lytrix.service.PlaybackService.shouldKeepPlaybackAliveOnTaskRemoved(
                stopMusicOnClear = true,
                playWhenReady = true,
                isPlaying = true,
                isCrossfading = true,
                isVideoAudioActive = true,
            )
        )
        assertTrue(
            com.musicplayer.lytrix.service.PlaybackService.shouldKeepPlaybackAliveOnTaskRemoved(
                stopMusicOnClear = false,
                playWhenReady = true,
                isPlaying = false,
                isCrossfading = false,
                isVideoAudioActive = false,
            )
        )
        assertTrue(
            com.musicplayer.lytrix.service.PlaybackService.shouldKeepPlaybackAliveOnTaskRemoved(
                stopMusicOnClear = false,
                playWhenReady = false,
                isPlaying = false,
                isCrossfading = true,
                isVideoAudioActive = false,
            )
        )
        assertTrue(
            com.musicplayer.lytrix.service.PlaybackService.shouldKeepPlaybackAliveOnTaskRemoved(
                stopMusicOnClear = false,
                playWhenReady = false,
                isPlaying = false,
                isCrossfading = false,
                isVideoAudioActive = true,
            )
        )
        assertFalse(
            com.musicplayer.lytrix.service.PlaybackService.shouldKeepPlaybackAliveOnTaskRemoved(
                stopMusicOnClear = false,
                playWhenReady = false,
                isPlaying = false,
                isCrossfading = false,
                isVideoAudioActive = false,
            )
        )
    }
}
