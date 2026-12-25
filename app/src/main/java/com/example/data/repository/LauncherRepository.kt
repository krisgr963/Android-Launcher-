package com.example.data.repository

import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import com.example.data.ai.AiAssistantClient
import com.example.data.ai.AiCallResult
import com.example.data.ai.AiCredentialStore
import com.example.data.apps.AppRepository
import com.example.data.backup.LauncherBackupManager
import com.example.data.db.HomeItemEntity
import com.example.data.db.LauncherDao
import com.example.data.db.LauncherPageEntity
import com.example.data.db.DrawerTabEntity
import com.example.data.icons.IconPackManager
import com.example.data.prefs.LauncherSettingsDataStore
import com.example.model.AccentStyle
import com.example.model.AiConfig
import com.example.model.AiProviderType
import com.example.model.AppInfo
import com.example.model.AppShortcutInfo
import com.example.model.AppShortcutMatch
import com.example.model.BadgeStyle
import com.example.model.DashboardData
import com.example.model.DrawerSortOrder
import com.example.model.DrawerTab
import com.example.model.FolderStyle
import com.example.model.FolderTint
import com.example.model.GestureAction
import com.example.model.GridGeometry
import com.example.model.HomeItem
import com.example.model.IconPackEntry
import com.example.model.IconPackInfo
import com.example.model.IconShapeStyle
import com.example.model.LauncherPage
import com.example.model.LauncherSettings
import com.example.model.PageTransitionStyle
import com.example.model.ProfileStatus
import com.example.model.QuickChecklistItem
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import com.example.model.WallpaperStyle
import com.example.model.WebSearchEngine
import com.example.model.WidgetPlacement
import com.example.util.IconCache
import com.example.util.NotificationBadgeStore
import com.example.util.WidgetHostManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

data class LauncherLayoutSnapshot(
    val pages: List<LauncherPage>,
    val pageItems: Map<Long, List<HomeItem>>,
    val dockItems: List<HomeItem>
)

class LauncherRepository(
    private val dao: LauncherDao,
    private val settingsStore: LauncherSettingsDataStore,
    private val appRepository: AppRepository,
    private val widgetHostManager: WidgetHostManager,
    private val iconPackManager: IconPackManager,
    private val iconCache: IconCache,
    private val backupManager: LauncherBackupManager,
    private val aiCredentialStore: AiCredentialStore,
    private val aiAssistantClient: AiAssistantClient
) {
    val settings: Flow<LauncherSettings> = settingsStore.settings
    val dashboardData: Flow<DashboardData> = settingsStore.dashboardData
    val aiConfig: Flow<AiConfig> = combine(
        settingsStore.aiSettings,
        aiCredentialStore.hasGeminiKey,
        aiCredentialStore.hasOpenAiKey
    ) { prefs, hasGemini, hasOpenAi ->
        prefs.copy(
            hasGeminiKey = hasGemini,
            hasOpenAiKey = hasOpenAi
        )
    }
    val icons = appRepository.icons
    val profileStatus: Flow<ProfileStatus> = appRepository.profileStatus
    val notificationCounts: Flow<Map<String, Int>> = NotificationBadgeStore.counts

    val enrichedApps: Flow<List<AppInfo>> = combine(
        appRepository.installedApps,
        dao.observeAppMeta()
    ) { apps, metaList ->
        val metaByKey = metaList.associateBy { it.componentKey }
        apps.map { app ->
            val meta = metaByKey[app.componentKey]
            if (meta != null) {
                app.copy(
                    customLabel = meta.customLabel,
                    isFavorite = meta.isFavorite,
                    isHidden = meta.isHidden,
                    customIconPackPkg = meta.customIconPackPkg,
                    customIconName = meta.customIconName,
                    swipeUpComponentKey = meta.swipeUpComponentKey,
                    launchCount = meta.launchCount,
                    lastLaunchedAt = meta.lastLaunchedAt
                )
            } else app
        }.sortedBy { it.displayLabel.lowercase() }
    }

    val drawerTabs: Flow<List<DrawerTab>> = combine(
        dao.observeDrawerTabs(),
        dao.observeDrawerTabApps()
    ) { tabs, entries ->
        val keysByTab = entries.groupBy { it.tabId }.mapValues { (_, list) ->
            list.map { it.componentKey }.toSet()
        }
        tabs.sortedBy { it.sortOrder }.map { tab ->
            DrawerTab(
                id = tab.id,
                title = tab.title,
                sortOrder = tab.sortOrder,
                appKeys = keysByTab[tab.id].orEmpty()
            )
        }
    }

    val layout: Flow<LauncherLayoutSnapshot> = combine(
        dao.observePages(),
        dao.observeHomeItems(),
        dao.observeFolders(),
        dao.observeFolderItems(),
        enrichedApps
    ) { pageEntities, homeEntities, folderEntities, folderItemEntities, apps ->
        val appByKey = apps.associateBy { it.componentKey }
        val folderById = folderEntities.associateBy { it.id }
        val folderMembersById = folderItemEntities
            .groupBy { it.folderId }
            .mapValues { (_, list) ->
                list.sortedBy { it.sortOrder }
                    .mapNotNull { appByKey[it.componentKey] }
            }

        val pages = pageEntities.sortedBy { it.position }.map {
            LauncherPage(id = it.id, position = it.position)
        }

        val resolvedItems = homeEntities.mapNotNull { entity ->
            when (entity.itemType) {
                HomeItemEntity.TYPE_APP -> {
                    val key = entity.componentKey ?: return@mapNotNull null
                    val app = appByKey[key] ?: return@mapNotNull null
                    HomeItem.App(
                        id = entity.id,
                        isDock = entity.isDock,
                        pageId = entity.pageId,
                        cellIndex = entity.cellIndex,
                        app = app
                    )
                }
                HomeItemEntity.TYPE_FOLDER -> {
                    val folderId = entity.folderId ?: return@mapNotNull null
                    val folder = folderById[folderId] ?: return@mapNotNull null
                    val members = folderMembersById[folderId].orEmpty()
                    if (members.isEmpty()) return@mapNotNull null
                    val parsedStyle = FolderStyle.entries.firstOrNull { it.name == folder.style } ?: FolderStyle.GRID
                    val parsedTint = FolderTint.entries.firstOrNull { it.name == folder.tint } ?: FolderTint.DEFAULT
                    HomeItem.Folder(
                        id = folder.id,
                        isDock = entity.isDock,
                        pageId = entity.pageId,
                        cellIndex = entity.cellIndex,
                        title = folder.title,
                        apps = members,
                        style = parsedStyle,
                        tint = parsedTint,
                        isCoverMode = folder.isCoverMode,
                        isPinnedInSearch = folder.isPinnedInSearch
                    )
                }
                HomeItemEntity.TYPE_WIDGET -> {
                    val widgetId = entity.appWidgetId ?: return@mapNotNull null
                    val info = widgetHostManager.getAppWidgetInfo(widgetId)
                    val pkg = info?.provider?.packageName.orEmpty()
                    val label = info?.let { widgetInfo ->
                        runCatching { widgetInfo.loadLabel(appRepository.packageManager) }.getOrNull()
                    }.orEmpty()
                    HomeItem.Widget(
                        id = entity.id,
                        isDock = false,
                        pageId = entity.pageId,
                        cellIndex = entity.cellIndex,
                        appWidgetId = widgetId,
                        spanX = entity.spanX.coerceAtLeast(1),
                        spanY = entity.spanY.coerceAtLeast(1),
                        providerPackage = pkg,
                        providerLabel = label
                    )
                }
                else -> null
            }
        }

        val pageItems = pages.associate { page ->
            page.id to resolvedItems
                .filter { !it.isDock && it.pageId == page.id }
                .sortedBy { it.cellIndex }
        }
        val dockItems = resolvedItems
            .filter { it.isDock }
            .sortedBy { it.cellIndex }

        LauncherLayoutSnapshot(
            pages = pages,
            pageItems = pageItems,
            dockItems = dockItems
        )
    }

    suspend fun initializeAndSeedIfNeeded() {
        val currentSettings = settingsStore.settings.first()
        iconCache.setGlobalIconPack(currentSettings.iconPackPackage)
        val apps = appRepository.refreshApps()
        val existingCount = dao.getPageCount()
        if (existingCount == 0) {
            seedDefaultLayout(apps, currentSettings)
        }
        reloadEnrichedIcons()
    }

    suspend fun getInstalledIconPacks(): List<IconPackInfo> = iconPackManager.getInstalledIconPacks()

    suspend fun getIconPackEntries(packPkg: String): List<IconPackEntry> =
        iconPackManager.getPackEntries(packPkg)

    suspend fun loadIconPackPreview(packPkg: String, drawableName: String): ImageBitmap? =
        iconCache.loadPackPreviewBitmap(packPkg, drawableName)

    suspend fun setCustomIcon(componentKey: String, packPkg: String?, drawableName: String?) {
        dao.setCustomIcon(componentKey, packPkg, drawableName)
        iconCache.invalidateApp(componentKey)
        reloadEnrichedIcons()
    }

    suspend fun applyGlobalIconPack(packageName: String?) {
        settingsStore.updateIconPackPackage(packageName)
        iconCache.setGlobalIconPack(packageName)
        reloadEnrichedIcons()
    }

    suspend fun reloadEnrichedIcons() {
        val currentEnriched = enrichedApps.first()
        if (currentEnriched.isNotEmpty()) {
            appRepository.reloadIcons(currentEnriched)
        }
    }

    suspend fun exportBackup(uri: Uri): Boolean = backupManager.exportToUri(uri)

    suspend fun importBackup(uri: Uri): Boolean {
        val ok = backupManager.importFromUri(uri)
        if (ok) {
            val restored = settingsStore.settings.first()
            iconCache.setGlobalIconPack(restored.iconPackPackage)
            reloadEnrichedIcons()
        }
        return ok
    }

    suspend fun handlePackageRemoved(packageName: String) {
        dao.pruneRemovedPackage(packageName)
        val allEntities = dao.getHomeItemsOnce().filter { it.itemType == HomeItemEntity.TYPE_WIDGET }
        allEntities.forEach { entity ->
            val widgetId = entity.appWidgetId ?: return@forEach
            val info = widgetHostManager.getAppWidgetInfo(widgetId)
            if (info == null || info.provider.packageName == packageName) {
                dao.deleteHomeItemById(entity.id)
                widgetHostManager.deleteAppWidgetId(widgetId)
            }
        }
    }

    fun launchApp(app: AppInfo): Boolean = appRepository.launchApp(app)
    fun openAppDetails(app: AppInfo) = appRepository.openAppDetails(app)
    suspend fun getShortcuts(app: AppInfo): List<AppShortcutInfo> = appRepository.getShortcuts(app)
    suspend fun searchShortcuts(apps: List<AppInfo>, query: String): List<AppShortcutMatch> =
        appRepository.searchShortcuts(apps, query)
    fun startShortcut(shortcut: AppShortcutInfo): Boolean = appRepository.startShortcut(shortcut)
    fun setWorkProfilePaused(paused: Boolean): Boolean = appRepository.setWorkProfilePaused(paused)
    fun setPrivateSpaceLocked(locked: Boolean): Boolean = appRepository.setPrivateSpaceLocked(locked)

    suspend fun setCustomLabel(componentKey: String, customLabel: String?) {
        dao.setCustomLabel(componentKey, customLabel)
    }

    suspend fun setFavorite(componentKey: String, isFavorite: Boolean) {
        dao.setFavorite(componentKey, isFavorite)
    }

    suspend fun setHidden(componentKey: String, isHidden: Boolean) {
        dao.setHidden(componentKey, isHidden)
    }

    suspend fun setSwipeUpTarget(componentKey: String, targetComponentKey: String?) {
        dao.setSwipeUpTarget(componentKey, targetComponentKey)
    }

    suspend fun recordAppLaunch(componentKey: String, timestamp: Long = System.currentTimeMillis()) {
        dao.recordAppLaunch(componentKey, timestamp)
    }

    suspend fun createDrawerTab(title: String): Long {
        val trimmed = title.trim().ifEmpty { "Tab" }
        val existing = dao.getDrawerTabsOnce()
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        return dao.insertDrawerTab(DrawerTabEntity(title = trimmed, sortOrder = nextOrder))
    }

    suspend fun renameDrawerTab(tabId: Long, title: String) {
        val trimmed = title.trim().ifEmpty { "Tab" }
        dao.renameDrawerTab(tabId, trimmed)
    }

    suspend fun deleteDrawerTab(tabId: Long) {
        dao.deleteDrawerTab(tabId)
    }

    suspend fun toggleAppInDrawerTab(tabId: Long, componentKey: String) {
        dao.toggleAppInDrawerTab(tabId, componentKey)
    }

    suspend fun bulkAddAppsToTab(tabId: Long, componentKeys: List<String>) {
        dao.bulkInsertAppsToTab(tabId, componentKeys)
    }

    suspend fun bulkHideApps(componentKeys: List<String>, isHidden: Boolean = true) {
        dao.bulkSetHidden(componentKeys, isHidden)
    }

    suspend fun bulkAddAppsToHome(apps: List<AppInfo>, preferredPageId: Long?) {
        for (app in apps) {
            addAppToHome(app, preferredPageId)
        }
    }

    suspend fun resetLayout() {
        val apps = appRepository.installedApps.value.ifEmpty { appRepository.refreshApps() }
        val currentSettings = settingsStore.settings.first()
        val removedWidgetIds = seedDefaultLayout(apps, currentSettings)
        widgetHostManager.deleteAppWidgetIds(removedWidgetIds)
    }

    private suspend fun seedDefaultLayout(apps: List<AppInfo>, settings: LauncherSettings): List<Int> {
        val personalApps = apps.filter { it.userSerialNumber == 0L }.ifEmpty { apps }
        if (personalApps.isEmpty()) {
            return dao.replaceAllLayout(
                pageCount = 2,
                dockComponents = emptyList(),
                pageComponents = emptyMap()
            )
        }

        val dockPriorityKeywords = listOf(
            "phone", "dialer", "messages", "messaging", "sms",
            "chrome", "browser", "camera", "settings", "gallery", "photos"
        )

        val pickedDock = mutableListOf<AppInfo>()
        for (keyword in dockPriorityKeywords) {
            if (pickedDock.size >= settings.dockSize) break
            val match = personalApps.firstOrNull { app ->
                app !in pickedDock &&
                    (app.label.lowercase().contains(keyword) ||
                        app.packageName.lowercase().contains(keyword))
            }
            if (match != null) pickedDock.add(match)
        }
        for (app in personalApps) {
            if (pickedDock.size >= settings.dockSize) break
            if (app !in pickedDock) pickedDock.add(app)
        }

        val remaining = personalApps.filter { it !in pickedDock }
        val firstPageCount = minOf(remaining.size, settings.columns * 2 + 2)
        val page0 = remaining.take(firstPageCount).map { it.componentKey }
        val page1 = remaining.drop(firstPageCount)
            .take(settings.cellsPerPage)
            .map { it.componentKey }

        return dao.replaceAllLayout(
            pageCount = 2,
            dockComponents = pickedDock.map { it.componentKey },
            pageComponents = mapOf(
                0 to page0,
                1 to page1
            )
        )
    }

    suspend fun addPage(): Long {
        val current = dao.getPagesOnce()
        val nextPosition = (current.maxOfOrNull { it.position } ?: -1) + 1
        return dao.insertPage(LauncherPageEntity(position = nextPosition))
    }

    suspend fun removePage(pageId: Long) {
        val removedWidgetIds = dao.removePageAndReindex(pageId)
        widgetHostManager.deleteAppWidgetIds(removedWidgetIds)
    }

    suspend fun findWidgetPlacement(
        spanX: Int,
        spanY: Int,
        preferredPageId: Long?,
        preferredCellIndex: Int?
    ): WidgetPlacement {
        val settings = settingsStore.settings.first()
        val clampedSpanX = spanX.coerceIn(1, settings.columns)
        val clampedSpanY = spanY.coerceIn(1, settings.rows)
        val pages = dao.getPagesOnce().sortedBy { it.position }
        val homeEntities = dao.getHomeItemsOnce().filter { !it.isDock && it.pageId != null }
        val itemsByPage = buildOccupiedMap(homeEntities, settings.columns, settings.rows)

        val orderedPages = pages.sortedBy { if (it.id == preferredPageId) -1 else it.position }
        for (page in orderedPages) {
            val occupied = itemsByPage[page.id].orEmpty()
            val prefCell = if (page.id == preferredPageId) preferredCellIndex else null
            val foundCell = GridGeometry.findBestCellForSpan(
                spanX = clampedSpanX,
                spanY = clampedSpanY,
                columns = settings.columns,
                rows = settings.rows,
                occupied = occupied,
                preferredCellIndex = prefCell
            )
            if (foundCell != null) {
                return WidgetPlacement(
                    pageId = page.id,
                    cellIndex = foundCell,
                    spanX = clampedSpanX,
                    spanY = clampedSpanY
                )
            }
        }

        val newPageId = addPage()
        return WidgetPlacement(
            pageId = newPageId,
            cellIndex = 0,
            spanX = clampedSpanX,
            spanY = clampedSpanY
        )
    }

    suspend fun insertWidget(appWidgetId: Int, placement: WidgetPlacement): Long {
        return dao.insertHomeItem(
            HomeItemEntity(
                isDock = false,
                pageId = placement.pageId,
                cellIndex = placement.cellIndex,
                itemType = HomeItemEntity.TYPE_WIDGET,
                appWidgetId = appWidgetId,
                spanX = placement.spanX,
                spanY = placement.spanY
            )
        )
    }

    suspend fun moveWidget(widget: HomeItem.Widget, targetPageId: Long, targetCellIndex: Int): Boolean {
        val settings = settingsStore.settings.first()
        val (rawCol, rawRow) = GridGeometry.cellToColRow(targetCellIndex, settings.columns)
        val clampedCol = rawCol.coerceIn(0, (settings.columns - widget.spanX).coerceAtLeast(0))
        val clampedRow = rawRow.coerceIn(0, (settings.rows - widget.spanY).coerceAtLeast(0))

        val homeEntities = dao.getHomeItemsOnce().filter {
            !it.isDock && it.pageId == targetPageId && it.id != widget.id
        }
        val occupied = buildOccupiedMap(homeEntities, settings.columns, settings.rows)[targetPageId].orEmpty()
        if (!GridGeometry.fitsAt(clampedCol, clampedRow, widget.spanX, widget.spanY, settings.columns, settings.rows, occupied)) {
            return false
        }
        val newCell = GridGeometry.colRowToCell(clampedCol, clampedRow, settings.columns)
        dao.updateWidgetPlacement(widget.id, targetPageId, newCell, widget.spanX, widget.spanY)
        return true
    }

    suspend fun resizeWidget(widget: HomeItem.Widget, newCellIndex: Int, newSpanX: Int, newSpanY: Int): Boolean {
        val pageId = widget.pageId ?: return false
        val settings = settingsStore.settings.first()
        val clampedX = newSpanX.coerceIn(1, settings.columns)
        val clampedY = newSpanY.coerceIn(1, settings.rows)
        val (col, row) = GridGeometry.cellToColRow(newCellIndex, settings.columns)
        if (col < 0 || row < 0 || col + clampedX > settings.columns || row + clampedY > settings.rows) {
            return false
        }
        val homeEntities = dao.getHomeItemsOnce().filter {
            !it.isDock && it.pageId == pageId && it.id != widget.id
        }
        val occupied = buildOccupiedMap(homeEntities, settings.columns, settings.rows)[pageId].orEmpty()
        if (!GridGeometry.fitsAt(col, row, clampedX, clampedY, settings.columns, settings.rows, occupied)) {
            return false
        }
        dao.updateWidgetPlacement(widget.id, pageId, newCellIndex, clampedX, clampedY)
        return true
    }

    suspend fun addAppToHome(app: AppInfo, preferredPageId: Long?) {
        val settings = settingsStore.settings.first()
        val pages = dao.getPagesOnce().sortedBy { it.position }
        if (pages.isEmpty()) {
            val newId = addPage()
            dao.insertHomeItem(
                HomeItemEntity(
                    isDock = false,
                    pageId = newId,
                    cellIndex = 0,
                    itemType = HomeItemEntity.TYPE_APP,
                    componentKey = app.componentKey
                )
            )
            return
        }
        val homeEntities = dao.getHomeItemsOnce().filter { !it.isDock && it.pageId != null }
        val occupiedByPage = buildOccupiedMap(homeEntities, settings.columns, settings.rows)
        val orderedPages = pages.sortedBy { if (it.id == preferredPageId) -1 else it.position }
        for (page in orderedPages) {
            val used = occupiedByPage[page.id].orEmpty()
            val freeCell = (0 until settings.cellsPerPage).firstOrNull { it !in used }
            if (freeCell != null) {
                dao.insertHomeItem(
                    HomeItemEntity(
                        isDock = false,
                        pageId = page.id,
                        cellIndex = freeCell,
                        itemType = HomeItemEntity.TYPE_APP,
                        componentKey = app.componentKey
                    )
                )
                return
            }
        }
        val newPageId = addPage()
        dao.insertHomeItem(
            HomeItemEntity(
                isDock = false,
                pageId = newPageId,
                cellIndex = 0,
                itemType = HomeItemEntity.TYPE_APP,
                componentKey = app.componentKey
            )
        )
    }

    suspend fun removeHomeItem(item: HomeItem) {
        when (item) {
            is HomeItem.Folder -> {
                val entity = findEntityForItem(item) ?: return
                dao.deleteHomeItemById(entity.id)
                dao.deleteFolderById(item.id)
            }
            is HomeItem.Widget -> {
                dao.deleteHomeItemById(item.id)
                widgetHostManager.deleteAppWidgetId(item.appWidgetId)
            }
            is HomeItem.App -> dao.deleteHomeItemById(item.id)
        }
    }

    suspend fun moveItem(source: HomeItem, targetIsDock: Boolean, targetPageId: Long?, targetCellIndex: Int) {
        if (source is HomeItem.Widget) {
            if (!targetIsDock && targetPageId != null) {
                moveWidget(source, targetPageId, targetCellIndex)
            }
            return
        }
        val entity = findEntityForItem(source) ?: return
        if (!targetIsDock && targetPageId != null) {
            val settings = settingsStore.settings.first()
            val otherEntities = dao.getHomeItemsOnce().filter {
                !it.isDock && it.pageId == targetPageId && it.itemType == HomeItemEntity.TYPE_WIDGET
            }
            val widgetCells = buildOccupiedMap(otherEntities, settings.columns, settings.rows)[targetPageId].orEmpty()
            if (targetCellIndex in widgetCells) return
        }
        dao.moveItemToEmptyCell(entity.id, targetIsDock, targetPageId, targetCellIndex)
    }

    suspend fun dropItemOnItem(source: HomeItem, target: HomeItem, defaultFolderTitle: String): Long? {
        if (source is HomeItem.Widget || target is HomeItem.Widget) return null
        val sourceEntity = findEntityForItem(source) ?: return null
        val targetEntity = findEntityForItem(target) ?: return null
        if (sourceEntity.id == targetEntity.id) return null
        return when {
            source is HomeItem.App && target is HomeItem.App -> {
                dao.createFolderFromTwoApps(sourceEntity.id, targetEntity.id, defaultFolderTitle)
            }
            source is HomeItem.App && target is HomeItem.Folder -> {
                val added = dao.addAppItemToFolder(sourceEntity.id, targetEntity.id)
                if (added) target.id else null
            }
            else -> {
                dao.moveItemToEmptyCell(sourceEntity.id, targetEntity.isDock, targetEntity.pageId, targetEntity.cellIndex)
                null
            }
        }
    }

    suspend fun moveAppOutOfFolder(
        folderId: Long,
        app: AppInfo,
        targetIsDock: Boolean,
        targetPageId: Long?,
        targetCellIndex: Int
    ) {
        dao.moveAppOutOfFolder(folderId, app.componentKey, targetIsDock, targetPageId, targetCellIndex)
    }

    suspend fun moveAppFromFolderToFirstFreeHomeCell(folderId: Long, app: AppInfo) {
        val settings = settingsStore.settings.first()
        val pages = dao.getPagesOnce().sortedBy { it.position }
        val homeEntities = dao.getHomeItemsOnce().filter { !it.isDock && it.pageId != null }
        val occupied = buildOccupiedMap(homeEntities, settings.columns, settings.rows)
        for (page in pages) {
            val used = occupied[page.id].orEmpty()
            val freeCell = (0 until settings.cellsPerPage).firstOrNull { it !in used }
            if (freeCell != null) {
                dao.moveAppOutOfFolder(folderId, app.componentKey, false, page.id, freeCell)
                return
            }
        }
        val newPageId = addPage()
        dao.moveAppOutOfFolder(folderId, app.componentKey, false, newPageId, 0)
    }

    suspend fun renameFolder(folderId: Long, newTitle: String) {
        dao.renameFolder(folderId, newTitle.trim().ifEmpty { "Folder" })
    }

    suspend fun updateFolderAppearance(
        folderId: Long,
        style: FolderStyle,
        tint: FolderTint,
        isCoverMode: Boolean,
        isPinnedInSearch: Boolean
    ) {
        dao.updateFolderAppearance(
            folderId = folderId,
            style = style.name,
            tint = tint.name,
            isCoverMode = isCoverMode,
            isPinnedInSearch = isPinnedInSearch
        )
    }

    suspend fun reorderFolderItems(folderId: Long, orderedComponentKeys: List<String>) {
        dao.reorderFolderItems(folderId, orderedComponentKeys)
    }

    suspend fun dissolveFolder(folderId: Long) {
        val settings = settingsStore.settings.first()
        dao.dissolveFolder(folderId, settings.columns, settings.rows)
    }

    private fun buildOccupiedMap(entities: List<HomeItemEntity>, columns: Int, rows: Int): Map<Long, Set<Int>> {
        val map = mutableMapOf<Long, MutableSet<Int>>()
        for (entity in entities) {
            val pageId = entity.pageId ?: continue
            val set = map.getOrPut(pageId) { mutableSetOf() }
            if (entity.itemType == HomeItemEntity.TYPE_WIDGET) {
                val (col, row) = GridGeometry.cellToColRow(entity.cellIndex, columns)
                for (r in row until (row + entity.spanY).coerceAtMost(rows)) {
                    for (c in col until (col + entity.spanX).coerceAtMost(columns)) {
                        set.add(GridGeometry.colRowToCell(c, r, columns))
                    }
                }
            } else {
                set.add(entity.cellIndex)
            }
        }
        return map
    }

    private suspend fun findEntityForItem(item: HomeItem): HomeItemEntity? {
        return when (item) {
            is HomeItem.App -> dao.getHomeItemById(item.id)
            is HomeItem.Widget -> dao.getHomeItemById(item.id)
            is HomeItem.Folder -> dao.getHomeItemsOnce().firstOrNull {
                it.itemType == HomeItemEntity.TYPE_FOLDER && it.folderId == item.id
            }
        }
    }

    // Settings updates
    suspend fun setColumns(columns: Int) = settingsStore.updateColumns(columns)
    suspend fun setRows(rows: Int) = settingsStore.updateRows(rows)
    suspend fun setDrawerColumns(columns: Int) = settingsStore.updateDrawerColumns(columns)
    suspend fun setDockSize(size: Int) = settingsStore.updateDockSize(size)
    suspend fun setDockPages(pages: Int) = settingsStore.updateDockPages(pages)
    suspend fun setShowLabels(show: Boolean) = settingsStore.updateShowLabels(show)
    suspend fun setIconScale(scale: Float) = settingsStore.updateIconScale(scale)
    suspend fun setIconShape(shape: IconShapeStyle) = settingsStore.updateIconShape(shape)
    suspend fun setFontScale(scale: Float) = settingsStore.updateFontScale(scale)
    suspend fun setDarkMode(dark: Boolean) = settingsStore.updateDarkMode(dark)
    suspend fun setThemeMode(mode: ThemeMode) = settingsStore.updateThemeMode(mode)
    suspend fun setAccentStyle(accent: AccentStyle) = settingsStore.updateAccentStyle(accent)
    suspend fun setBlurEnabled(enabled: Boolean) = settingsStore.updateBlurEnabled(enabled)
    suspend fun setGlassOpacity(opacity: Float) = settingsStore.updateGlassOpacity(opacity)
    suspend fun setDesktopLocked(locked: Boolean) = settingsStore.updateDesktopLocked(locked)
    suspend fun setClock24h(is24h: Boolean) = settingsStore.updateClock24h(is24h)
    suspend fun setWallpaper(style: WallpaperStyle) = settingsStore.updateWallpaper(style)
    suspend fun setCustomWallpaper(path: String?, version: Long) =
        settingsStore.updateCustomWallpaper(path, version)
    suspend fun setSearchBarPosition(position: SearchBarPosition) =
        settingsStore.updateSearchBarPosition(position)
    suspend fun setWebSearchEngine(engine: WebSearchEngine) =
        settingsStore.updateWebSearchEngine(engine)
    suspend fun setPageTransitionStyle(style: PageTransitionStyle) =
        settingsStore.updatePageTransitionStyle(style)
    suspend fun setDrawerSortOrder(order: DrawerSortOrder) =
        settingsStore.updateDrawerSortOrder(order)
    suspend fun setShowDrawerRecents(show: Boolean) =
        settingsStore.updateShowDrawerRecents(show)
    suspend fun setCompactMode(enabled: Boolean) = settingsStore.updateCompactMode(enabled)
    suspend fun setOnboardingCompleted(completed: Boolean) =
        settingsStore.updateOnboardingCompleted(completed)
    suspend fun setBadgeStyle(style: BadgeStyle) = settingsStore.updateBadgeStyle(style)
    suspend fun setAutoFocusDrawerSearch(enabled: Boolean) = settingsStore.updateAutoFocusDrawerSearch(enabled)
    suspend fun setHiddenAppsBiometricLock(enabled: Boolean) = settingsStore.updateHiddenAppsBiometricLock(enabled)
    suspend fun setDashboardEnabled(enabled: Boolean) = settingsStore.updateDashboardEnabled(enabled)
    suspend fun saveDashboardNote(note: String) = settingsStore.updateDashboardNote(note)
    suspend fun saveDashboardChecklist(items: List<QuickChecklistItem>) = settingsStore.updateDashboardChecklist(items)
    suspend fun setSwipeUpAction(action: GestureAction) = settingsStore.updateSwipeUpAction(action)
    suspend fun setSwipeDownAction(action: GestureAction) = settingsStore.updateSwipeDownAction(action)
    suspend fun setDoubleTapAction(action: GestureAction) = settingsStore.updateDoubleTapAction(action)

    // Phase 6: Optional AI Assistant (BYOK / self-hosted, disabled by default)
    suspend fun setAiProvider(provider: AiProviderType) = settingsStore.updateAiProvider(provider)
    suspend fun setAiGeminiModel(model: String) = settingsStore.updateAiGeminiModel(model)
    suspend fun setAiOpenAiConfig(baseUrl: String, model: String) =
        settingsStore.updateAiOpenAiConfig(baseUrl, model)
    fun saveGeminiKey(key: String) = aiCredentialStore.saveGeminiKey(key)
    fun clearGeminiKey() = aiCredentialStore.clearGeminiKey()
    fun saveOpenAiKey(key: String) = aiCredentialStore.saveOpenAiKey(key)
    fun clearOpenAiKey() = aiCredentialStore.clearOpenAiKey()

    suspend fun askAi(prompt: String): AiCallResult<String> {
        val currentConfig = aiConfig.first()
        return aiAssistantClient.askQuestion(currentConfig, prompt)
    }

    suspend fun organizeNotesIntoChecklist(rawNotes: String): AiCallResult<List<String>> {
        val currentConfig = aiConfig.first()
        return aiAssistantClient.organizeNotesIntoChecklist(currentConfig, rawNotes)
    }
}
