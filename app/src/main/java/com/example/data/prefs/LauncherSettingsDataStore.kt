package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LauncherSettings
import com.example.model.WallpaperStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "slate_launcher_settings"
)

class LauncherSettingsDataStore(private val context: Context) {

    private object Keys {
        val COLUMNS = intPreferencesKey("grid_columns")
        val ROWS = intPreferencesKey("grid_rows")
        val DOCK_SIZE = intPreferencesKey("dock_size")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val WALLPAPER = stringPreferencesKey("wallpaper_style")
    }

    val settings: Flow<LauncherSettings> = context.launcherSettingsDataStore.data.map { prefs ->
        val wallpaperName = prefs[Keys.WALLPAPER] ?: WallpaperStyle.OBSIDIAN.name
        val wallpaper = WallpaperStyle.entries.firstOrNull { it.name == wallpaperName }
            ?: WallpaperStyle.OBSIDIAN

        LauncherSettings(
            columns = (prefs[Keys.COLUMNS] ?: 4).coerceIn(4, 5),
            rows = (prefs[Keys.ROWS] ?: 5).coerceIn(4, 6),
            dockSize = (prefs[Keys.DOCK_SIZE] ?: 5).coerceIn(4, 5),
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            iconScale = (prefs[Keys.ICON_SCALE] ?: 1.0f).coerceIn(0.8f, 1.25f),
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            is24HourClock = prefs[Keys.CLOCK_24H] ?: false,
            wallpaper = wallpaper
        )
    }

    suspend fun updateColumns(columns: Int) {
        context.launcherSettingsDataStore.edit { it[Keys.COLUMNS] = columns.coerceIn(4, 5) }
    }

    suspend fun updateRows(rows: Int) {
        context.launcherSettingsDataStore.edit { it[Keys.ROWS] = rows.coerceIn(4, 6) }
    }

    suspend fun updateDockSize(size: Int) {
        context.launcherSettingsDataStore.edit { it[Keys.DOCK_SIZE] = size.coerceIn(4, 5) }
    }

    suspend fun updateShowLabels(show: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.SHOW_LABELS] = show }
    }

    suspend fun updateIconScale(scale: Float) {
        context.launcherSettingsDataStore.edit { it[Keys.ICON_SCALE] = scale.coerceIn(0.8f, 1.25f) }
    }

    suspend fun updateDarkMode(dark: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.DARK_MODE] = dark }
    }

    suspend fun updateClock24h(is24h: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.CLOCK_24H] = is24h }
    }

    suspend fun updateWallpaper(style: WallpaperStyle) {
        context.launcherSettingsDataStore.edit { it[Keys.WALLPAPER] = style.name }
    }
}
