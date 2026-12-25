package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.db.AppMetaEntity
import com.example.data.db.DrawerTabAppEntity
import com.example.data.db.DrawerTabEntity
import com.example.data.db.FolderEntity
import com.example.data.db.FolderItemEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.LauncherDao
import com.example.data.db.LauncherPageEntity
import com.example.data.prefs.LauncherSettingsDataStore
import com.example.model.AccentStyle
import com.example.model.BadgeStyle
import com.example.model.DrawerSortOrder
import com.example.model.FolderStyle
import com.example.model.FolderTint
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.LauncherSettings
import com.example.model.PageTransitionStyle
import com.example.model.QuickChecklistItem
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import com.example.model.WallpaperStyle
import com.example.model.WebSearchEngine
import com.example.util.WidgetHostManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Exports and imports the entire Slate Launcher layout, folders, custom tabs, hidden apps,
 * custom labels/icons, and settings as a versioned local JSON file via Android SAF.
 */
class LauncherBackupManager(
    private val context: Context,
    private val dao: LauncherDao,
    private val settingsStore: LauncherSettingsDataStore,
    private val widgetHostManager: WidgetHostManager
) {
    suspend fun exportToUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val json = buildBackupJson()
            val out = context.contentResolver.openOutputStream(uri) ?: return@runCatching false
            out.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(json.toString(2))
            }
            true
        }.getOrDefault(false)
    }

    suspend fun importFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(uri) ?: return@runCatching false
            val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (text.isBlank()) return@runCatching false
            restoreFromJson(JSONObject(text))
        }.getOrDefault(false)
    }

    private suspend fun buildBackupJson(): JSONObject {
        val settings = settingsStore.settings.first()
        val pages = dao.getPagesOnce()
        val folders = dao.getAllFoldersOnce()
        val folderItems = dao.getAllFolderItemsOnce()
        // Exclude native widgets because AppWidgetIds are device- and bind-specific
        val homeItems = dao.getHomeItemsOnce().filter { it.itemType != HomeItemEntity.TYPE_WIDGET }
        val drawerTabs = dao.getDrawerTabsOnce()
        val drawerTabApps = dao.getAllDrawerTabAppsOnce()
        val appMeta = dao.getAppMetaOnce()
        val dashboard = settingsStore.dashboardData.first()

        return JSONObject().apply {
            put("app", "slate_launcher")
            put("version", BACKUP_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("settings", JSONObject().apply {
                put("columns", settings.columns)
                put("rows", settings.rows)
                put("drawerColumns", settings.drawerColumns)
                put("dockSize", settings.dockSize)
                put("dockPages", settings.dockPages)
                put("showLabels", settings.showLabels)
                put("iconScale", settings.iconScale.toDouble())
                put("iconShape", settings.iconShape.name)
                put("fontScale", settings.fontScale.toDouble())
                put("themeMode", settings.themeMode.name)
                put("accentStyle", settings.accentStyle.name)
                put("blurEnabled", settings.blurEnabled)
                put("glassOpacity", settings.glassOpacity.toDouble())
                put("desktopLocked", settings.desktopLocked)
                put("is24HourClock", settings.is24HourClock)
                put("wallpaper", settings.wallpaper.name)
                put("iconPackPackage", settings.iconPackPackage ?: JSONObject.NULL)
                put("badgeStyle", settings.badgeStyle.name)
                put("autoFocusDrawerSearch", settings.autoFocusDrawerSearch)
                put("hiddenAppsBiometricLock", settings.hiddenAppsBiometricLock)
                put("dashboardEnabled", settings.dashboardEnabled)
                put("swipeUpAction", settings.swipeUpAction.name)
                put("swipeDownAction", settings.swipeDownAction.name)
                put("doubleTapAction", settings.doubleTapAction.name)
                put("searchBarPosition", settings.searchBarPosition.name)
                put("webSearchEngine", settings.webSearchEngine.name)
                put("pageTransitionStyle", settings.pageTransitionStyle.name)
                put("drawerSortOrder", settings.drawerSortOrder.name)
                put("showDrawerRecents", settings.showDrawerRecents)
                put("compactMode", settings.compactMode)
            })

            put("pages", JSONArray().apply {
                pages.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("position", p.position)
                    })
                }
            })

            put("folders", JSONArray().apply {
                folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("title", f.title)
                        put("style", f.style)
                        put("tint", f.tint)
                        put("isCoverMode", f.isCoverMode)
                        put("isPinnedInSearch", f.isPinnedInSearch)
                    })
                }
            })

            put("folderItems", JSONArray().apply {
                folderItems.forEach { fi ->
                    put(JSONObject().apply {
                        put("folderId", fi.folderId)
                        put("componentKey", fi.componentKey)
                        put("sortOrder", fi.sortOrder)
                    })
                }
            })

            put("homeItems", JSONArray().apply {
                homeItems.forEach { item ->
                    put(JSONObject().apply {
                        put("isDock", item.isDock)
                        put("pageId", item.pageId ?: JSONObject.NULL)
                        put("cellIndex", item.cellIndex)
                        put("itemType", item.itemType)
                        put("componentKey", item.componentKey ?: JSONObject.NULL)
                        put("folderId", item.folderId ?: JSONObject.NULL)
                    })
                }
            })

            put("drawerTabs", JSONArray().apply {
                drawerTabs.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("sortOrder", t.sortOrder)
                    })
                }
            })

            put("drawerTabApps", JSONArray().apply {
                drawerTabApps.forEach { entry ->
                    put(JSONObject().apply {
                        put("tabId", entry.tabId)
                        put("componentKey", entry.componentKey)
                    })
                }
            })

            put("appMeta", JSONArray().apply {
                appMeta.forEach { m ->
                    put(JSONObject().apply {
                        put("componentKey", m.componentKey)
                        put("customLabel", m.customLabel ?: JSONObject.NULL)
                        put("isFavorite", m.isFavorite)
                        put("isHidden", m.isHidden)
                        put("customIconPackPkg", m.customIconPackPkg ?: JSONObject.NULL)
                        put("customIconName", m.customIconName ?: JSONObject.NULL)
                        put("swipeUpComponentKey", m.swipeUpComponentKey ?: JSONObject.NULL)
                    })
                }
            })

            put("dashboard", JSONObject().apply {
                put("noteText", dashboard.noteText)
                put("checklist", JSONArray().apply {
                    dashboard.checklist.forEach { item ->
                        put(JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("checked", item.checked)
                        })
                    }
                })
            })
        }
    }

    private suspend fun restoreFromJson(root: JSONObject): Boolean {
        if (root.optString("app") != "slate_launcher") return false

        val settingsObj = root.optJSONObject("settings")
        if (settingsObj != null) {
            val restoredSettings = LauncherSettings(
                columns = settingsObj.optInt("columns", 4).coerceIn(4, 5),
                rows = settingsObj.optInt("rows", 5).coerceIn(4, 6),
                drawerColumns = settingsObj.optInt("drawerColumns", 4).coerceIn(3, 5),
                dockSize = settingsObj.optInt("dockSize", 5).coerceIn(4, 5),
                dockPages = settingsObj.optInt("dockPages", 1).coerceIn(1, 3),
                showLabels = settingsObj.optBoolean("showLabels", true),
                iconScale = settingsObj.optDouble("iconScale", 1.0).toFloat().coerceIn(0.8f, 1.25f),
                iconShape = parseEnum(settingsObj.optString("iconShape"), IconShapeStyle.ROUNDED_SQUARE),
                fontScale = settingsObj.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.25f),
                themeMode = parseEnum(settingsObj.optString("themeMode"), ThemeMode.DARK_GRAY),
                accentStyle = parseEnum(settingsObj.optString("accentStyle"), AccentStyle.CYAN),
                blurEnabled = settingsObj.optBoolean("blurEnabled", true),
                glassOpacity = settingsObj.optDouble("glassOpacity", 0.72).toFloat().coerceIn(0.35f, 0.95f),
                desktopLocked = settingsObj.optBoolean("desktopLocked", false),
                is24HourClock = settingsObj.optBoolean("is24HourClock", false),
                wallpaper = parseEnum(settingsObj.optString("wallpaper"), WallpaperStyle.OBSIDIAN),
                iconPackPackage = settingsObj.optStringOrNull("iconPackPackage"),
                badgeStyle = parseEnum(settingsObj.optString("badgeStyle"), BadgeStyle.COUNT),
                autoFocusDrawerSearch = settingsObj.optBoolean("autoFocusDrawerSearch", false),
                hiddenAppsBiometricLock = settingsObj.optBoolean("hiddenAppsBiometricLock", false),
                dashboardEnabled = settingsObj.optBoolean("dashboardEnabled", true),
                swipeUpAction = parseEnum(settingsObj.optString("swipeUpAction"), GestureAction.APP_DRAWER),
                swipeDownAction = parseEnum(settingsObj.optString("swipeDownAction"), GestureAction.NOTIFICATION_SHADE),
                doubleTapAction = parseEnum(settingsObj.optString("doubleTapAction"), GestureAction.SEARCH),
                searchBarPosition = parseEnum(settingsObj.optString("searchBarPosition"), SearchBarPosition.BOTH),
                webSearchEngine = parseEnum(settingsObj.optString("webSearchEngine"), WebSearchEngine.GOOGLE),
                pageTransitionStyle = parseEnum(settingsObj.optString("pageTransitionStyle"), PageTransitionStyle.SLIDE),
                drawerSortOrder = parseEnum(settingsObj.optString("drawerSortOrder"), DrawerSortOrder.ALPHABETICAL),
                showDrawerRecents = settingsObj.optBoolean("showDrawerRecents", true),
                compactMode = settingsObj.optBoolean("compactMode", true)
            )
            settingsStore.replaceAll(restoredSettings)
        }

        val pages = buildList {
            val arr = root.optJSONArray("pages") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(LauncherPageEntity(id = o.optLong("id", (i + 1).toLong()), position = o.optInt("position", i)))
            }
        }.ifEmpty {
            listOf(LauncherPageEntity(id = 1L, position = 0))
        }
        val validPageIds = pages.map { it.id }.toSet()

        val folders = buildList {
            val arr = root.optJSONArray("folders") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    FolderEntity(
                        id = o.optLong("id", (i + 1).toLong()),
                        title = o.optString("title", "Folder"),
                        style = parseEnum(o.optString("style"), FolderStyle.GRID).name,
                        tint = parseEnum(o.optString("tint"), FolderTint.DEFAULT).name,
                        isCoverMode = o.optBoolean("isCoverMode", false),
                        isPinnedInSearch = o.optBoolean("isPinnedInSearch", false)
                    )
                )
            }
        }
        val validFolderIds = folders.map { it.id }.toSet()

        val folderItems = buildList {
            val arr = root.optJSONArray("folderItems") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val fid = o.optLong("folderId", -1L)
                val key = o.optString("componentKey")
                if (fid in validFolderIds && key.isNotBlank()) {
                    add(FolderItemEntity(folderId = fid, componentKey = key, sortOrder = o.optInt("sortOrder", i)))
                }
            }
        }

        val homeItems = buildList {
            val arr = root.optJSONArray("homeItems") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val type = o.optString("itemType")
                if (type != HomeItemEntity.TYPE_APP && type != HomeItemEntity.TYPE_FOLDER) continue
                val isDock = o.optBoolean("isDock", false)
                val pageId = if (isDock || o.isNull("pageId")) null else o.optLong("pageId")
                if (!isDock && (pageId == null || pageId !in validPageIds)) continue
                val folderId = if (o.isNull("folderId")) null else o.optLong("folderId")
                if (type == HomeItemEntity.TYPE_FOLDER && (folderId == null || folderId !in validFolderIds)) continue
                val compKey = o.optStringOrNull("componentKey")
                if (type == HomeItemEntity.TYPE_APP && compKey.isNullOrBlank()) continue
                add(
                    HomeItemEntity(
                        isDock = isDock,
                        pageId = pageId,
                        cellIndex = o.optInt("cellIndex", 0).coerceAtLeast(0),
                        itemType = type,
                        componentKey = compKey,
                        folderId = folderId
                    )
                )
            }
        }

        val drawerTabs = buildList {
            val arr = root.optJSONArray("drawerTabs") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    DrawerTabEntity(
                        id = o.optLong("id", (i + 1).toLong()),
                        title = o.optString("title", "Tab"),
                        sortOrder = o.optInt("sortOrder", i)
                    )
                )
            }
        }
        val validTabIds = drawerTabs.map { it.id }.toSet()

        val drawerTabApps = buildList {
            val arr = root.optJSONArray("drawerTabApps") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val tid = o.optLong("tabId", -1L)
                val key = o.optString("componentKey")
                if (tid in validTabIds && key.isNotBlank()) {
                    add(DrawerTabAppEntity(tabId = tid, componentKey = key))
                }
            }
        }

        val appMeta = buildList {
            val arr = root.optJSONArray("appMeta") ?: return@buildList
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("componentKey")
                if (key.isBlank()) continue
                add(
                    AppMetaEntity(
                        componentKey = key,
                        customLabel = o.optStringOrNull("customLabel"),
                        isFavorite = o.optBoolean("isFavorite", false),
                        isHidden = o.optBoolean("isHidden", false),
                        customIconPackPkg = o.optStringOrNull("customIconPackPkg"),
                        customIconName = o.optStringOrNull("customIconName"),
                        swipeUpComponentKey = o.optStringOrNull("swipeUpComponentKey")
                    )
                )
            }
        }

        val dashboardObj = root.optJSONObject("dashboard")
        if (dashboardObj != null) {
            settingsStore.updateDashboardNote(dashboardObj.optString("noteText", ""))
            val restoredChecklist = buildList {
                val arr = dashboardObj.optJSONArray("checklist") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: "item_$i"
                    val text = o.optString("text")
                    if (text.isNotBlank()) {
                        add(
                            QuickChecklistItem(
                                id = id,
                                text = text,
                                checked = o.optBoolean("checked", false)
                            )
                        )
                    }
                }
            }
            settingsStore.updateDashboardChecklist(restoredChecklist)
        }

        val removedWidgetIds = dao.restoreBackup(
            pages = pages,
            folders = folders,
            folderItems = folderItems,
            homeItems = homeItems,
            drawerTabs = drawerTabs,
            drawerTabApps = drawerTabApps,
            appMeta = appMeta
        )
        widgetHostManager.deleteAppWidgetIds(removedWidgetIds)
        return true
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() }
    }

    private inline fun <reified T : Enum<T>> parseEnum(value: String?, fallback: T): T {
        if (value.isNullOrBlank()) return fallback
        return enumValues<T>().firstOrNull { it.name == value } ?: fallback
    }

    companion object {
        private const val BACKUP_VERSION = 2
    }
}
