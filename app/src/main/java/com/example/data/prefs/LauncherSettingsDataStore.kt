package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentStyle
import com.example.model.AiConfig
import com.example.model.AiProviderType
import com.example.model.BadgeStyle
import com.example.model.DashboardData
import com.example.model.DrawerSortOrder
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.LauncherSettings
import com.example.model.PageTransitionStyle
import com.example.model.QuickChecklistItem
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import com.example.model.WallpaperStyle
import com.example.model.WebSearchEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.launcherSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "slate_launcher_settings"
)

class LauncherSettingsDataStore(private val context: Context) {

    private object Keys {
        val COLUMNS = intPreferencesKey("grid_columns")
        val ROWS = intPreferencesKey("grid_rows")
        val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
        val DOCK_SIZE = intPreferencesKey("dock_size")
        val DOCK_PAGES = intPreferencesKey("dock_pages")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val ICON_SCALE = floatPreferencesKey("icon_scale")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_STYLE = stringPreferencesKey("accent_style")
        val BLUR_ENABLED = booleanPreferencesKey("blur_enabled")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val DESKTOP_LOCKED = booleanPreferencesKey("desktop_locked")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val WALLPAPER = stringPreferencesKey("wallpaper_style")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val BADGE_STYLE = stringPreferencesKey("badge_style")
        val AUTO_FOCUS_DRAWER_SEARCH = booleanPreferencesKey("auto_focus_drawer_search")
        val HIDDEN_BIOMETRIC_LOCK = booleanPreferencesKey("hidden_biometric_lock")
        val DASHBOARD_ENABLED = booleanPreferencesKey("dashboard_enabled")
        val DASHBOARD_NOTE = stringPreferencesKey("dashboard_note")
        val DASHBOARD_CHECKLIST = stringPreferencesKey("dashboard_checklist")
        val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_GEMINI_MODEL = stringPreferencesKey("ai_gemini_model")
        val AI_OPENAI_BASE_URL = stringPreferencesKey("ai_openai_base_url")
        val AI_OPENAI_MODEL = stringPreferencesKey("ai_openai_model")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val CUSTOM_WALLPAPER_VERSION = longPreferencesKey("custom_wallpaper_version")
        val SEARCH_BAR_POSITION = stringPreferencesKey("search_bar_position")
        val WEB_SEARCH_ENGINE = stringPreferencesKey("web_search_engine")
        val PAGE_TRANSITION_STYLE = stringPreferencesKey("page_transition_style")
        val DRAWER_SORT_ORDER = stringPreferencesKey("drawer_sort_order")
        val SHOW_DRAWER_RECENTS = booleanPreferencesKey("show_drawer_recents")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val aiSettings: Flow<AiConfig> = context.launcherSettingsDataStore.data.map { prefs ->
        AiConfig(
            provider = parseEnum(prefs[Keys.AI_PROVIDER], AiProviderType.OFFLINE_ONLY),
            geminiModel = prefs[Keys.AI_GEMINI_MODEL]?.takeIf { it.isNotBlank() } ?: AiConfig.DEFAULT_GEMINI_MODEL,
            openAiBaseUrl = prefs[Keys.AI_OPENAI_BASE_URL].orEmpty(),
            openAiModel = prefs[Keys.AI_OPENAI_MODEL]?.takeIf { it.isNotBlank() } ?: AiConfig.DEFAULT_OPENAI_MODEL
        )
    }

    val dashboardData: Flow<DashboardData> = context.launcherSettingsDataStore.data.map { prefs ->
        val note = prefs[Keys.DASHBOARD_NOTE].orEmpty()
        val rawList = prefs[Keys.DASHBOARD_CHECKLIST]
        DashboardData(
            noteText = note,
            checklist = parseChecklist(rawList)
        )
    }

    val settings: Flow<LauncherSettings> = context.launcherSettingsDataStore.data.map { prefs ->
        val wallpaper = parseEnum(prefs[Keys.WALLPAPER], WallpaperStyle.OBSIDIAN)
        val fallbackTheme = if (prefs[Keys.DARK_MODE] == false) ThemeMode.LIGHT else ThemeMode.DARK_GRAY
        val themeMode = parseEnum(prefs[Keys.THEME_MODE], fallbackTheme)
        val iconPackPkg = prefs[Keys.ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() }

        LauncherSettings(
            columns = (prefs[Keys.COLUMNS] ?: 4).coerceIn(4, 5),
            rows = (prefs[Keys.ROWS] ?: 5).coerceIn(4, 6),
            drawerColumns = (prefs[Keys.DRAWER_COLUMNS] ?: 4).coerceIn(3, 5),
            dockSize = (prefs[Keys.DOCK_SIZE] ?: 5).coerceIn(4, 5),
            dockPages = (prefs[Keys.DOCK_PAGES] ?: 1).coerceIn(1, 3),
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            iconScale = (prefs[Keys.ICON_SCALE] ?: 1.0f).coerceIn(0.8f, 1.25f),
            iconShape = parseEnum(prefs[Keys.ICON_SHAPE], IconShapeStyle.ROUNDED_SQUARE),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            themeMode = themeMode,
            accentStyle = parseEnum(prefs[Keys.ACCENT_STYLE], AccentStyle.CYAN),
            blurEnabled = prefs[Keys.BLUR_ENABLED] ?: true,
            glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: 0.72f).coerceIn(0.35f, 0.95f),
            desktopLocked = prefs[Keys.DESKTOP_LOCKED] ?: false,
            is24HourClock = prefs[Keys.CLOCK_24H] ?: false,
            wallpaper = wallpaper,
            iconPackPackage = iconPackPkg,
            badgeStyle = parseEnum(prefs[Keys.BADGE_STYLE], BadgeStyle.COUNT),
            autoFocusDrawerSearch = prefs[Keys.AUTO_FOCUS_DRAWER_SEARCH] ?: false,
            hiddenAppsBiometricLock = prefs[Keys.HIDDEN_BIOMETRIC_LOCK] ?: false,
            dashboardEnabled = prefs[Keys.DASHBOARD_ENABLED] ?: true,
            swipeUpAction = parseEnum(prefs[Keys.SWIPE_UP_ACTION], GestureAction.APP_DRAWER),
            swipeDownAction = parseEnum(prefs[Keys.SWIPE_DOWN_ACTION], GestureAction.NOTIFICATION_SHADE),
            doubleTapAction = parseEnum(prefs[Keys.DOUBLE_TAP_ACTION], GestureAction.SEARCH),
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            customWallpaperVersion = prefs[Keys.CUSTOM_WALLPAPER_VERSION] ?: 0L,
            searchBarPosition = parseEnum(prefs[Keys.SEARCH_BAR_POSITION], SearchBarPosition.BOTH),
            webSearchEngine = parseEnum(prefs[Keys.WEB_SEARCH_ENGINE], WebSearchEngine.GOOGLE),
            pageTransitionStyle = parseEnum(prefs[Keys.PAGE_TRANSITION_STYLE], PageTransitionStyle.SLIDE),
            drawerSortOrder = parseEnum(prefs[Keys.DRAWER_SORT_ORDER], DrawerSortOrder.ALPHABETICAL),
            showDrawerRecents = prefs[Keys.SHOW_DRAWER_RECENTS] ?: true,
            compactMode = prefs[Keys.COMPACT_MODE] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    private fun parseChecklist(rawJson: String?): List<QuickChecklistItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val text = obj.optString("text")
                    val checked = obj.optBoolean("checked", false)
                    add(QuickChecklistItem(id = id, text = text, checked = checked))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeChecklist(items: List<QuickChecklistItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("checked", item.checked)
                }
            )
        }
        return arr.toString()
    }

    private inline fun <reified T : Enum<T>> parseEnum(value: String?, fallback: T): T {
        return enumValues<T>().firstOrNull { it.name == value } ?: fallback
    }

    suspend fun updateColumns(columns: Int) {
        context.launcherSettingsDataStore.edit { it[Keys.COLUMNS] = columns.coerceIn(4, 5) }
    }

    suspend fun updateRows(rows: Int) {
        context.launcherSettingsDataStore.edit { it[Keys.ROWS] = rows.coerceIn(4, 6) }
    }

    suspend fun updateDrawerColumns(columns: Int) {
        context.launcherSettingsDataStore.edit { it[Keys.DRAWER_COLUMNS] = columns.coerceIn(3, 5) }
    }

    suspend fun updateDockSize(size: Int) {
        context.launcherSettingsDataStore.edit { it[Keys.DOCK_SIZE] = size.coerceIn(4, 5) }
    }

    suspend fun updateDockPages(pages: Int) {
        context.launcherSettingsDataStore.edit { it[Keys.DOCK_PAGES] = pages.coerceIn(1, 3) }
    }

    suspend fun updateShowLabels(show: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.SHOW_LABELS] = show }
    }

    suspend fun updateIconScale(scale: Float) {
        context.launcherSettingsDataStore.edit { it[Keys.ICON_SCALE] = scale.coerceIn(0.8f, 1.25f) }
    }

    suspend fun updateIconShape(shape: IconShapeStyle) {
        context.launcherSettingsDataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
    }

    suspend fun updateFontScale(scale: Float) {
        context.launcherSettingsDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.25f) }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.launcherSettingsDataStore.edit {
            it[Keys.THEME_MODE] = mode.name
            it[Keys.DARK_MODE] = mode != ThemeMode.LIGHT
        }
    }

    suspend fun updateDarkMode(dark: Boolean) {
        updateThemeMode(if (dark) ThemeMode.DARK_GRAY else ThemeMode.LIGHT)
    }

    suspend fun updateAccentStyle(accent: AccentStyle) {
        context.launcherSettingsDataStore.edit { it[Keys.ACCENT_STYLE] = accent.name }
    }

    suspend fun updateBlurEnabled(enabled: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.BLUR_ENABLED] = enabled }
    }

    suspend fun updateGlassOpacity(opacity: Float) {
        context.launcherSettingsDataStore.edit { it[Keys.GLASS_OPACITY] = opacity.coerceIn(0.35f, 0.95f) }
    }

    suspend fun updateDesktopLocked(locked: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.DESKTOP_LOCKED] = locked }
    }

    suspend fun updateClock24h(is24h: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.CLOCK_24H] = is24h }
    }

    suspend fun updateWallpaper(style: WallpaperStyle) {
        context.launcherSettingsDataStore.edit { it[Keys.WALLPAPER] = style.name }
    }

    suspend fun updateIconPackPackage(packageName: String?) {
        context.launcherSettingsDataStore.edit {
            if (packageName.isNullOrBlank()) {
                it.remove(Keys.ICON_PACK_PACKAGE)
            } else {
                it[Keys.ICON_PACK_PACKAGE] = packageName
            }
        }
    }

    suspend fun updateBadgeStyle(style: BadgeStyle) {
        context.launcherSettingsDataStore.edit { it[Keys.BADGE_STYLE] = style.name }
    }

    suspend fun updateAutoFocusDrawerSearch(enabled: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.AUTO_FOCUS_DRAWER_SEARCH] = enabled }
    }

    suspend fun updateHiddenAppsBiometricLock(enabled: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.HIDDEN_BIOMETRIC_LOCK] = enabled }
    }

    suspend fun updateDashboardEnabled(enabled: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.DASHBOARD_ENABLED] = enabled }
    }

    suspend fun updateDashboardNote(note: String) {
        context.launcherSettingsDataStore.edit { it[Keys.DASHBOARD_NOTE] = note }
    }

    suspend fun updateDashboardChecklist(items: List<QuickChecklistItem>) {
        context.launcherSettingsDataStore.edit { it[Keys.DASHBOARD_CHECKLIST] = encodeChecklist(items) }
    }

    suspend fun updateSwipeUpAction(action: GestureAction) {
        context.launcherSettingsDataStore.edit { it[Keys.SWIPE_UP_ACTION] = action.name }
    }

    suspend fun updateSwipeDownAction(action: GestureAction) {
        context.launcherSettingsDataStore.edit { it[Keys.SWIPE_DOWN_ACTION] = action.name }
    }

    suspend fun updateDoubleTapAction(action: GestureAction) {
        context.launcherSettingsDataStore.edit { it[Keys.DOUBLE_TAP_ACTION] = action.name }
    }

    suspend fun updateCustomWallpaper(path: String?, version: Long) {
        context.launcherSettingsDataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.CUSTOM_WALLPAPER_PATH)
                prefs[Keys.CUSTOM_WALLPAPER_VERSION] = version
            } else {
                prefs[Keys.CUSTOM_WALLPAPER_PATH] = path
                prefs[Keys.CUSTOM_WALLPAPER_VERSION] = version
                prefs[Keys.WALLPAPER] = WallpaperStyle.CUSTOM.name
            }
        }
    }

    suspend fun updateSearchBarPosition(position: SearchBarPosition) {
        context.launcherSettingsDataStore.edit { it[Keys.SEARCH_BAR_POSITION] = position.name }
    }

    suspend fun updateWebSearchEngine(engine: WebSearchEngine) {
        context.launcherSettingsDataStore.edit { it[Keys.WEB_SEARCH_ENGINE] = engine.name }
    }

    suspend fun updatePageTransitionStyle(style: PageTransitionStyle) {
        context.launcherSettingsDataStore.edit { it[Keys.PAGE_TRANSITION_STYLE] = style.name }
    }

    suspend fun updateDrawerSortOrder(order: DrawerSortOrder) {
        context.launcherSettingsDataStore.edit { it[Keys.DRAWER_SORT_ORDER] = order.name }
    }

    suspend fun updateShowDrawerRecents(show: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.SHOW_DRAWER_RECENTS] = show }
    }

    suspend fun updateCompactMode(enabled: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.COMPACT_MODE] = enabled }
    }

    suspend fun updateOnboardingCompleted(completed: Boolean) {
        context.launcherSettingsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun updateAiProvider(provider: AiProviderType) {
        context.launcherSettingsDataStore.edit { it[Keys.AI_PROVIDER] = provider.name }
    }

    suspend fun updateAiGeminiModel(model: String) {
        val cleaned = model.trim().ifEmpty { AiConfig.DEFAULT_GEMINI_MODEL }
        context.launcherSettingsDataStore.edit { it[Keys.AI_GEMINI_MODEL] = cleaned }
    }

    suspend fun updateAiOpenAiConfig(baseUrl: String, model: String) {
        val cleanedUrl = baseUrl.trim()
        val cleanedModel = model.trim().ifEmpty { AiConfig.DEFAULT_OPENAI_MODEL }
        context.launcherSettingsDataStore.edit {
            it[Keys.AI_OPENAI_BASE_URL] = cleanedUrl
            it[Keys.AI_OPENAI_MODEL] = cleanedModel
        }
    }

    suspend fun replaceAll(settings: LauncherSettings) {
        context.launcherSettingsDataStore.edit { prefs ->
            prefs[Keys.COLUMNS] = settings.columns.coerceIn(4, 5)
            prefs[Keys.ROWS] = settings.rows.coerceIn(4, 6)
            prefs[Keys.DRAWER_COLUMNS] = settings.drawerColumns.coerceIn(3, 5)
            prefs[Keys.DOCK_SIZE] = settings.dockSize.coerceIn(4, 5)
            prefs[Keys.DOCK_PAGES] = settings.dockPages.coerceIn(1, 3)
            prefs[Keys.SHOW_LABELS] = settings.showLabels
            prefs[Keys.ICON_SCALE] = settings.iconScale.coerceIn(0.8f, 1.25f)
            prefs[Keys.ICON_SHAPE] = settings.iconShape.name
            prefs[Keys.FONT_SCALE] = settings.fontScale.coerceIn(0.85f, 1.25f)
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.DARK_MODE] = settings.themeMode != ThemeMode.LIGHT
            prefs[Keys.ACCENT_STYLE] = settings.accentStyle.name
            prefs[Keys.BLUR_ENABLED] = settings.blurEnabled
            prefs[Keys.GLASS_OPACITY] = settings.glassOpacity.coerceIn(0.35f, 0.95f)
            prefs[Keys.DESKTOP_LOCKED] = settings.desktopLocked
            prefs[Keys.CLOCK_24H] = settings.is24HourClock
            prefs[Keys.WALLPAPER] = settings.wallpaper.name
            if (settings.iconPackPackage.isNullOrBlank()) {
                prefs.remove(Keys.ICON_PACK_PACKAGE)
            } else {
                prefs[Keys.ICON_PACK_PACKAGE] = settings.iconPackPackage
            }
            prefs[Keys.BADGE_STYLE] = settings.badgeStyle.name
            prefs[Keys.AUTO_FOCUS_DRAWER_SEARCH] = settings.autoFocusDrawerSearch
            prefs[Keys.HIDDEN_BIOMETRIC_LOCK] = settings.hiddenAppsBiometricLock
            prefs[Keys.DASHBOARD_ENABLED] = settings.dashboardEnabled
            prefs[Keys.SWIPE_UP_ACTION] = settings.swipeUpAction.name
            prefs[Keys.SWIPE_DOWN_ACTION] = settings.swipeDownAction.name
            prefs[Keys.DOUBLE_TAP_ACTION] = settings.doubleTapAction.name
            prefs[Keys.SEARCH_BAR_POSITION] = settings.searchBarPosition.name
            prefs[Keys.WEB_SEARCH_ENGINE] = settings.webSearchEngine.name
            prefs[Keys.PAGE_TRANSITION_STYLE] = settings.pageTransitionStyle.name
            prefs[Keys.DRAWER_SORT_ORDER] = settings.drawerSortOrder.name
            prefs[Keys.SHOW_DRAWER_RECENTS] = settings.showDrawerRecents
            prefs[Keys.COMPACT_MODE] = settings.compactMode
        }
    }
}
