package com.musicplayer.lytrix.db

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "theme_preferences")

class ThemePreferencesManager(context: Context) {
    private val appContext = context.applicationContext
    
    companion object {
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val GRID_VIEW_SIZE = intPreferencesKey("grid_view_size")
        val CUSTOM_BG_URI = stringPreferencesKey("custom_bg_uri")
        val PLAYER_THEME = stringPreferencesKey("player_theme")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val PURE_BLACK = booleanPreferencesKey("pure_black")
        val DYNAMIC_THEME = booleanPreferencesKey("dynamic_theme")
        val PALETTE_STYLE = stringPreferencesKey("palette_style")
        val MINI_PLAYER_STYLE = stringPreferencesKey("mini_player_style")
        val MINI_PLAYER_BACKGROUND = stringPreferencesKey("mini_player_background")
        val MINI_PLAYER_BUTTONS = stringPreferencesKey("mini_player_buttons")
        val MINI_PLAYER_COOKIE_ARTWORK = booleanPreferencesKey("mini_player_cookie_artwork")
        val MINI_PLAYER_SHAPE_MOTION = booleanPreferencesKey("mini_player_shape_motion")
        val MINI_PLAYER_SHOW_PROGRESS = booleanPreferencesKey("mini_player_show_progress")
        val MINI_PLAYER_ARTWORK_PLAYBACK = booleanPreferencesKey("mini_player_artwork_playback")
        val MULTILINE_SONG_TITLES = booleanPreferencesKey("multiline_song_titles")
        val SWIPE_TO_CHANGE_TRACK = booleanPreferencesKey("swipe_to_change_track")
        val SWIPE_SENSITIVITY = intPreferencesKey("swipe_sensitivity")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val SLIDER_TRACK_THICKNESS = intPreferencesKey("slider_track_thickness")
        val DEFAULT_START_TAB = stringPreferencesKey("default_start_tab")

        private const val SYNC_PREFS_NAME = "theme_preferences_sync"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_DEFAULT_START_TAB = "default_start_tab"

        fun getCachedThemeMode(context: Context): String {
            val sp = context.applicationContext.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
            return sp.getString(KEY_THEME_MODE, "Dark") ?: "Dark"
        }

        fun setCachedThemeMode(context: Context, mode: String) {
            context.applicationContext.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME_MODE, mode)
                .apply()
        }

        fun getCachedDefaultStartTab(context: Context): com.musicplayer.lytrix.ui.theme.DefaultStartTab {
            val sp = context.applicationContext.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
            return com.musicplayer.lytrix.ui.theme.DefaultStartTab.fromKey(sp.getString(KEY_DEFAULT_START_TAB, null))
        }

        fun setCachedDefaultStartTab(context: Context, tabKey: String) {
            context.applicationContext.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DEFAULT_START_TAB, tabKey)
                .apply()
        }
    }

    val appThemeMode: Flow<String> = appContext.dataStore.data.map { preferences ->
        val mode = preferences[APP_THEME_MODE] ?: "Dark"
        setCachedThemeMode(appContext, mode)
        mode
    }
    
    val playerTheme: Flow<String> = appContext.dataStore.data.map { preferences ->
        preferences[PLAYER_THEME] ?: "Solid Default"
    }

    val languageCode: Flow<String> = appContext.dataStore.data.map { preferences ->
        preferences[LANGUAGE_CODE] ?: "en"
    }

    val accentColor: Flow<String> = appContext.dataStore.data.map { preferences ->
        preferences[ACCENT_COLOR] ?: "0xFF3182CE" // Default Sky Blue
    }

    val gridViewSize: Flow<Int> = appContext.dataStore.data.map { preferences ->
        preferences[GRID_VIEW_SIZE] ?: 1 // 1 for List (Small), 2 for Medium (Grid 2), 3 for Big (Grid 3)
    }

    val customBackgroundUri: Flow<String> = appContext.dataStore.data.map { preferences ->
        preferences[CUSTOM_BG_URI] ?: ""
    }

    val isPureBlack: Flow<Boolean> = appContext.dataStore.data.map { preferences ->
        preferences[PURE_BLACK] ?: false
    }

    val isDynamicTheme: Flow<Boolean> = appContext.dataStore.data.map { preferences ->
        preferences[DYNAMIC_THEME] ?: false
    }

    val appearanceSettings: Flow<com.musicplayer.lytrix.ui.theme.AppearanceSettingsState> =
        appContext.dataStore.data.map { prefs ->
            com.musicplayer.lytrix.ui.theme.AppearanceSettingsState(
                paletteStyle = com.musicplayer.lytrix.ui.theme.ThemePaletteStyle.fromKey(prefs[PALETTE_STYLE]),
                miniPlayerStyle = com.musicplayer.lytrix.ui.theme.MiniPlayerStyle.fromKey(prefs[MINI_PLAYER_STYLE]),
                miniPlayerBackground = com.musicplayer.lytrix.ui.theme.MiniPlayerBackground.fromKey(prefs[MINI_PLAYER_BACKGROUND]),
                miniPlayerButtons = com.musicplayer.lytrix.ui.theme.MiniPlayerButton.parse(prefs[MINI_PLAYER_BUTTONS]),
                miniPlayerCookieArtwork = prefs[MINI_PLAYER_COOKIE_ARTWORK] ?: true,
                miniPlayerShapeMotion = prefs[MINI_PLAYER_SHAPE_MOTION] ?: true,
                miniPlayerShowProgress = prefs[MINI_PLAYER_SHOW_PROGRESS] ?: true,
                miniPlayerArtworkPlayback = prefs[MINI_PLAYER_ARTWORK_PLAYBACK] ?: false,
                multilineSongTitles = prefs[MULTILINE_SONG_TITLES] ?: false,
                swipeToChangeTrack = prefs[SWIPE_TO_CHANGE_TRACK] ?: true,
                swipeSensitivity = (prefs[SWIPE_SENSITIVITY] ?: 50).coerceIn(0, 100),
                hapticsEnabled = prefs[HAPTIC_FEEDBACK_ENABLED] ?: true,
                sliderTrackThicknessDp = com.musicplayer.lytrix.ui.theme.AppearanceMath.clampSliderThicknessDp(
                    prefs[SLIDER_TRACK_THICKNESS] ?: 4
                ),
                defaultStartTab = com.musicplayer.lytrix.ui.theme.DefaultStartTab.fromKey(prefs[DEFAULT_START_TAB]),
            )
        }

    suspend fun saveAppThemeMode(mode: String) {
        setCachedThemeMode(appContext, mode)
        appContext.dataStore.edit { preferences ->
            preferences[APP_THEME_MODE] = mode
        }
    }
    
    suspend fun savePlayerTheme(theme: String) {
        appContext.dataStore.edit { preferences ->
            preferences[PLAYER_THEME] = theme
        }
    }

    suspend fun saveLanguageCode(code: String) {
        appContext.dataStore.edit { preferences ->
            preferences[LANGUAGE_CODE] = code
        }
    }

    suspend fun saveAccentColor(colorHex: String) {
        appContext.dataStore.edit { preferences ->
            preferences[ACCENT_COLOR] = colorHex
        }
    }

    suspend fun saveGridViewSize(size: Int) {
        appContext.dataStore.edit { preferences ->
            preferences[GRID_VIEW_SIZE] = size
        }
    }

    suspend fun saveCustomBackgroundUri(uri: String) {
        appContext.dataStore.edit { preferences ->
            preferences[CUSTOM_BG_URI] = uri
        }
    }

    suspend fun savePureBlack(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[PURE_BLACK] = enabled
        }
    }

    suspend fun saveDynamicTheme(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[DYNAMIC_THEME] = enabled
        }
    }

    suspend fun savePaletteStyle(styleKey: String) {
        appContext.dataStore.edit { preferences ->
            preferences[PALETTE_STYLE] = styleKey
        }
    }

    suspend fun saveMiniPlayerStyle(styleKey: String) {
        appContext.dataStore.edit { preferences ->
            preferences[MINI_PLAYER_STYLE] = styleKey
        }
    }

    suspend fun saveMiniPlayerBackground(bgKey: String) {
        appContext.dataStore.edit { preferences ->
            preferences[MINI_PLAYER_BACKGROUND] = bgKey
        }
    }

    suspend fun saveMiniPlayerButtons(buttons: List<com.musicplayer.lytrix.ui.theme.MiniPlayerButton>) {
        appContext.dataStore.edit { preferences ->
            preferences[MINI_PLAYER_BUTTONS] = com.musicplayer.lytrix.ui.theme.MiniPlayerButton.serialize(buttons)
        }
    }

    suspend fun saveMiniPlayerCookieArtwork(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[MINI_PLAYER_COOKIE_ARTWORK] = enabled
        }
    }

    suspend fun saveMiniPlayerShapeMotion(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[MINI_PLAYER_SHAPE_MOTION] = enabled
        }
    }

    suspend fun saveMiniPlayerShowProgress(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[MINI_PLAYER_SHOW_PROGRESS] = enabled
        }
    }

    suspend fun saveMiniPlayerArtworkPlayback(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[MINI_PLAYER_ARTWORK_PLAYBACK] = enabled
        }
    }

    suspend fun saveMultilineSongTitles(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[MULTILINE_SONG_TITLES] = enabled
        }
    }

    suspend fun saveSwipeToChangeTrack(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[SWIPE_TO_CHANGE_TRACK] = enabled
        }
    }

    suspend fun saveSwipeSensitivity(percent: Int) {
        appContext.dataStore.edit { preferences ->
            preferences[SWIPE_SENSITIVITY] = percent.coerceIn(0, 100)
        }
    }

    suspend fun saveHapticFeedbackEnabled(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[HAPTIC_FEEDBACK_ENABLED] = enabled
        }
    }

    suspend fun saveSliderTrackThickness(dpValue: Int) {
        appContext.dataStore.edit { preferences ->
            preferences[SLIDER_TRACK_THICKNESS] = com.musicplayer.lytrix.ui.theme.AppearanceMath.clampSliderThicknessDp(dpValue)
        }
    }

    suspend fun saveDefaultStartTab(tabKey: String) {
        setCachedDefaultStartTab(appContext, tabKey)
        appContext.dataStore.edit { preferences ->
            preferences[DEFAULT_START_TAB] = tabKey
        }
    }

    suspend fun exportToJson(): org.json.JSONObject {
        val prefs = appContext.dataStore.data.first()
        val obj = org.json.JSONObject()
        prefs.asMap().forEach { (key, value) ->
            obj.put(key.name, value.toString())
        }
        return obj
    }

    suspend fun restoreFromJson(obj: org.json.JSONObject) {
        appContext.dataStore.edit { prefs ->
            prefs.clear()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k)
                when (k) {
                    "app_theme_mode", "accent_color", "custom_bg_uri", "player_theme", "language_code",
                    "palette_style", "mini_player_style", "mini_player_background", "mini_player_buttons",
                    "default_start_tab" -> {
                        prefs[stringPreferencesKey(k)] = v
                    }
                    "grid_view_size", "swipe_sensitivity", "slider_track_thickness" -> {
                        v.toIntOrNull()?.let { prefs[intPreferencesKey(k)] = it }
                    }
                    "pure_black", "dynamic_theme", "mini_player_cookie_artwork", "mini_player_shape_motion",
                    "mini_player_show_progress", "mini_player_artwork_playback", "multiline_song_titles",
                    "swipe_to_change_track", "haptic_feedback_enabled" -> {
                        prefs[booleanPreferencesKey(k)] = v.toBoolean()
                    }
                }
            }
        }
        if (obj.has("app_theme_mode")) {
            setCachedThemeMode(appContext, obj.optString("app_theme_mode", "Dark"))
        }
        if (obj.has("default_start_tab")) {
            setCachedDefaultStartTab(appContext, obj.optString("default_start_tab", "OFFLINE"))
        }
    }
}
