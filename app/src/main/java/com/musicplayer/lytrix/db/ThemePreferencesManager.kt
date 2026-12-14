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

        private const val SYNC_PREFS_NAME = "theme_preferences_sync"
        private const val KEY_THEME_MODE = "app_theme_mode"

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
                    "app_theme_mode", "accent_color", "custom_bg_uri", "player_theme", "language_code" -> {
                        prefs[stringPreferencesKey(k)] = v
                    }
                    "grid_view_size" -> {
                        v.toIntOrNull()?.let { prefs[intPreferencesKey(k)] = it }
                    }
                    "pure_black", "dynamic_theme" -> {
                        prefs[booleanPreferencesKey(k)] = v.toBoolean()
                    }
                }
            }
        }
        if (obj.has("app_theme_mode")) {
            setCachedThemeMode(appContext, obj.optString("app_theme_mode", "Dark"))
        }
    }
}
