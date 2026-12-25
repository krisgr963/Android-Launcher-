package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {

    @Query("SELECT * FROM launcher_pages ORDER BY position ASC")
    fun observePages(): Flow<List<LauncherPageEntity>>

    @Query("SELECT * FROM home_items ORDER BY isDock ASC, pageId ASC, cellIndex ASC")
    fun observeHomeItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM folders")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folder_items ORDER BY folderId ASC, sortOrder ASC")
    fun observeFolderItems(): Flow<List<FolderItemEntity>>

    @Query("SELECT * FROM drawer_tabs ORDER BY sortOrder ASC")
    fun observeDrawerTabs(): Flow<List<DrawerTabEntity>>

    @Query("SELECT * FROM drawer_tab_apps")
    fun observeDrawerTabApps(): Flow<List<DrawerTabAppEntity>>

    @Query("SELECT * FROM app_meta")
    fun observeAppMeta(): Flow<List<AppMetaEntity>>

    @Query("SELECT * FROM app_meta WHERE componentKey = :componentKey LIMIT 1")
    suspend fun getAppMeta(componentKey: String): AppMetaEntity?

    @Query("SELECT * FROM app_meta")
    suspend fun getAppMetaOnce(): List<AppMetaEntity>

    @Query("SELECT * FROM folders")
    suspend fun getAllFoldersOnce(): List<FolderEntity>

    @Query("SELECT * FROM folder_items ORDER BY folderId ASC, sortOrder ASC")
    suspend fun getAllFolderItemsOnce(): List<FolderItemEntity>

    @Query("SELECT * FROM drawer_tab_apps")
    suspend fun getAllDrawerTabAppsOnce(): List<DrawerTabAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppMeta(meta: AppMetaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllAppMeta(items: List<AppMetaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrawerTab(tab: DrawerTabEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrawerTabs(tabs: List<DrawerTabEntity>)

    @Query("UPDATE drawer_tabs SET title = :title WHERE id = :tabId")
    suspend fun renameDrawerTab(tabId: Long, title: String)

    @Query("DELETE FROM drawer_tabs WHERE id = :tabId")
    suspend fun deleteDrawerTab(tabId: Long)

    @Query("DELETE FROM drawer_tabs")
    suspend fun clearAllDrawerTabs()

    @Query("DELETE FROM drawer_tab_apps")
    suspend fun clearAllDrawerTabApps()

    @Query("DELETE FROM app_meta")
    suspend fun clearAllAppMeta()

    @Query("SELECT * FROM drawer_tabs ORDER BY sortOrder ASC")
    suspend fun getDrawerTabsOnce(): List<DrawerTabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrawerTabApp(entry: DrawerTabAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrawerTabApps(entries: List<DrawerTabAppEntity>)

    @Query("DELETE FROM drawer_tab_apps WHERE tabId = :tabId AND componentKey = :componentKey")
    suspend fun deleteDrawerTabApp(tabId: Long, componentKey: String)

    @Query("SELECT * FROM drawer_tab_apps WHERE tabId = :tabId")
    suspend fun getDrawerTabAppsOnce(tabId: Long): List<DrawerTabAppEntity>

    @Query("SELECT * FROM launcher_pages ORDER BY position ASC")
    suspend fun getPagesOnce(): List<LauncherPageEntity>

    @Query("SELECT * FROM home_items")
    suspend fun getHomeItemsOnce(): List<HomeItemEntity>

    @Query("SELECT * FROM home_items WHERE id = :id LIMIT 1")
    suspend fun getHomeItemById(id: Long): HomeItemEntity?

    @Query("SELECT * FROM home_items WHERE isDock = :isDock AND (:isDock = 1 OR pageId = :pageId) AND cellIndex = :cellIndex LIMIT 1")
    suspend fun getItemAtLocation(isDock: Boolean, pageId: Long?, cellIndex: Int): HomeItemEntity?

    @Query("SELECT appWidgetId FROM home_items WHERE itemType = 'WIDGET' AND appWidgetId IS NOT NULL")
    suspend fun getAllWidgetIds(): List<Int>

    @Query("SELECT appWidgetId FROM home_items WHERE itemType = 'WIDGET' AND pageId = :pageId AND appWidgetId IS NOT NULL")
    suspend fun getWidgetIdsOnPage(pageId: Long): List<Int>

    @Query("SELECT * FROM folder_items WHERE folderId = :folderId ORDER BY sortOrder ASC")
    suspend fun getFolderItemsOnce(folderId: Long): List<FolderItemEntity>

    @Query("SELECT * FROM folders WHERE id = :folderId LIMIT 1")
    suspend fun getFolderById(folderId: Long): FolderEntity?

    @Query("SELECT COUNT(*) FROM launcher_pages")
    suspend fun getPageCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPage(page: LauncherPageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPages(pages: List<LauncherPageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItem(item: HomeItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItems(items: List<HomeItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolders(folders: List<FolderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderItem(item: FolderItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderItems(items: List<FolderItemEntity>)

    @Update
    suspend fun updateHomeItem(item: HomeItemEntity)

    @Update
    suspend fun updatePage(page: LauncherPageEntity)

    @Query("UPDATE folders SET title = :title WHERE id = :folderId")
    suspend fun renameFolder(folderId: Long, title: String)

    @Query("UPDATE folders SET style = :style, tint = :tint, isCoverMode = :isCoverMode, isPinnedInSearch = :isPinnedInSearch WHERE id = :folderId")
    suspend fun updateFolderAppearance(
        folderId: Long,
        style: String,
        tint: String,
        isCoverMode: Boolean,
        isPinnedInSearch: Boolean
    )

    @Query("UPDATE home_items SET pageId = :pageId, cellIndex = :cellIndex, spanX = :spanX, spanY = :spanY WHERE id = :id AND itemType = 'WIDGET'")
    suspend fun updateWidgetPlacement(id: Long, pageId: Long, cellIndex: Int, spanX: Int, spanY: Int)

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteHomeItemById(id: Long)

    @Query("DELETE FROM home_items WHERE pageId = :pageId")
    suspend fun deleteItemsOnPage(pageId: Long)

    @Query("DELETE FROM launcher_pages WHERE id = :pageId")
    suspend fun deletePageById(pageId: Long)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: Long)

    @Query("DELETE FROM folder_items WHERE folderId = :folderId AND componentKey = :componentKey")
    suspend fun removeFolderItem(folderId: Long, componentKey: String)

    @Query("DELETE FROM home_items")
    suspend fun clearAllHomeItems()

    @Query("DELETE FROM folder_items")
    suspend fun clearAllFolderItems()

    @Query("DELETE FROM folders")
    suspend fun clearAllFolders()

    @Query("DELETE FROM launcher_pages")
    suspend fun clearAllPages()

    @Query("DELETE FROM home_items WHERE componentKey LIKE :packagePattern")
    suspend fun deleteHomeItemsByPackagePattern(packagePattern: String)

    @Query("DELETE FROM folder_items WHERE componentKey LIKE :packagePattern")
    suspend fun deleteFolderItemsByPackagePattern(packagePattern: String)

    @Query("DELETE FROM drawer_tab_apps WHERE componentKey LIKE :packagePattern")
    suspend fun deleteDrawerTabAppsByPackagePattern(packagePattern: String)

    @Transaction
    suspend fun setCustomLabel(componentKey: String, customLabel: String?) {
        val existing = getAppMeta(componentKey) ?: AppMetaEntity(componentKey = componentKey)
        val normalized = customLabel?.trim()?.takeIf { it.isNotEmpty() }
        upsertAppMeta(existing.copy(customLabel = normalized))
    }

    @Transaction
    suspend fun setFavorite(componentKey: String, isFavorite: Boolean) {
        val existing = getAppMeta(componentKey) ?: AppMetaEntity(componentKey = componentKey)
        upsertAppMeta(existing.copy(isFavorite = isFavorite))
    }

    @Transaction
    suspend fun setHidden(componentKey: String, isHidden: Boolean) {
        val existing = getAppMeta(componentKey) ?: AppMetaEntity(componentKey = componentKey)
        upsertAppMeta(existing.copy(isHidden = isHidden))
    }

    @Transaction
    suspend fun setCustomIcon(componentKey: String, packPkg: String?, drawableName: String?) {
        val existing = getAppMeta(componentKey) ?: AppMetaEntity(componentKey = componentKey)
        upsertAppMeta(
            existing.copy(
                customIconPackPkg = packPkg?.takeIf { it.isNotBlank() },
                customIconName = drawableName?.takeIf { it.isNotBlank() }
            )
        )
    }

    @Transaction
    suspend fun setSwipeUpTarget(componentKey: String, targetComponentKey: String?) {
        val existing = getAppMeta(componentKey) ?: AppMetaEntity(componentKey = componentKey)
        upsertAppMeta(
            existing.copy(swipeUpComponentKey = targetComponentKey?.takeIf { it.isNotBlank() })
        )
    }

    @Transaction
    suspend fun recordAppLaunch(componentKey: String, timestamp: Long) {
        val existing = getAppMeta(componentKey) ?: AppMetaEntity(componentKey = componentKey)
        upsertAppMeta(
            existing.copy(
                launchCount = existing.launchCount + 1,
                lastLaunchedAt = timestamp
            )
        )
    }

    @Transaction
    suspend fun toggleAppInDrawerTab(tabId: Long, componentKey: String) {
        val exists = getDrawerTabAppsOnce(tabId).any { it.componentKey == componentKey }
        if (exists) {
            deleteDrawerTabApp(tabId, componentKey)
        } else {
            insertDrawerTabApp(DrawerTabAppEntity(tabId = tabId, componentKey = componentKey))
        }
    }

    @Transaction
    suspend fun bulkInsertAppsToTab(tabId: Long, componentKeys: List<String>) {
        if (componentKeys.isEmpty()) return
        insertDrawerTabApps(componentKeys.distinct().map { key ->
            DrawerTabAppEntity(tabId = tabId, componentKey = key)
        })
    }

    @Transaction
    suspend fun bulkSetHidden(componentKeys: List<String>, isHidden: Boolean) {
        componentKeys.distinct().forEach { key ->
            val existing = getAppMeta(key) ?: AppMetaEntity(componentKey = key)
            upsertAppMeta(existing.copy(isHidden = isHidden))
        }
    }

    @Transaction
    suspend fun reorderFolderItems(folderId: Long, orderedComponentKeys: List<String>) {
        val existing = getFolderItemsOnce(folderId)
        val existingKeys = existing.map { it.componentKey }.toSet()
        val ordered = orderedComponentKeys.filter { it in existingKeys }.distinct()
        val remainder = existing.map { it.componentKey }.filter { it !in ordered }
        val finalOrder = ordered + remainder
        finalOrder.forEachIndexed { index, key ->
            insertFolderItem(
                FolderItemEntity(
                    folderId = folderId,
                    componentKey = key,
                    sortOrder = index
                )
            )
        }
    }

    @Transaction
    suspend fun restoreBackup(
        pages: List<LauncherPageEntity>,
        folders: List<FolderEntity>,
        folderItems: List<FolderItemEntity>,
        homeItems: List<HomeItemEntity>,
        drawerTabs: List<DrawerTabEntity>,
        drawerTabApps: List<DrawerTabAppEntity>,
        appMeta: List<AppMetaEntity>
    ): List<Int> {
        val removedWidgetIds = getAllWidgetIds()
        clearAllHomeItems()
        clearAllFolderItems()
        clearAllFolders()
        clearAllPages()
        clearAllDrawerTabApps()
        clearAllDrawerTabs()
        clearAllAppMeta()

        if (pages.isNotEmpty()) insertPages(pages)
        if (folders.isNotEmpty()) insertFolders(folders)
        if (folderItems.isNotEmpty()) insertFolderItems(folderItems)
        if (homeItems.isNotEmpty()) insertHomeItems(homeItems)
        if (drawerTabs.isNotEmpty()) insertDrawerTabs(drawerTabs)
        if (drawerTabApps.isNotEmpty()) insertDrawerTabApps(drawerTabApps)
        if (appMeta.isNotEmpty()) upsertAllAppMeta(appMeta)
        return removedWidgetIds
    }

    @Transaction
    suspend fun replaceAllLayout(
        pageCount: Int,
        dockComponents: List<String>,
        pageComponents: Map<Int, List<String>>
    ): List<Int> {
        val removedWidgetIds = getAllWidgetIds()
        clearAllHomeItems()
        clearAllFolderItems()
        clearAllFolders()
        clearAllPages()

        val pageIdMap = mutableMapOf<Int, Long>()
        for (index in 0 until pageCount) {
            val id = insertPage(LauncherPageEntity(position = index))
            pageIdMap[index] = id
        }

        val itemsToInsert = mutableListOf<HomeItemEntity>()
        dockComponents.forEachIndexed { slot, componentKey ->
            itemsToInsert.add(
                HomeItemEntity(
                    isDock = true,
                    pageId = null,
                    cellIndex = slot,
                    itemType = HomeItemEntity.TYPE_APP,
                    componentKey = componentKey
                )
            )
        }

        pageComponents.forEach { (pagePos, components) ->
            val pageId = pageIdMap[pagePos] ?: return@forEach
            components.forEachIndexed { cellIndex, componentKey ->
                itemsToInsert.add(
                    HomeItemEntity(
                        isDock = false,
                        pageId = pageId,
                        cellIndex = cellIndex,
                        itemType = HomeItemEntity.TYPE_APP,
                        componentKey = componentKey
                    )
                )
            }
        }
        insertHomeItems(itemsToInsert)
        return removedWidgetIds
    }

    @Transaction
    suspend fun moveItemToEmptyCell(
        itemId: Long,
        targetIsDock: Boolean,
        targetPageId: Long?,
        targetCellIndex: Int
    ) {
        val moving = getHomeItemById(itemId) ?: return
        val existing = getItemAtLocation(targetIsDock, targetPageId, targetCellIndex)
        if (existing != null && existing.id != moving.id) {
            if (existing.itemType == HomeItemEntity.TYPE_WIDGET) {
                return
            }
            updateHomeItem(
                existing.copy(
                    isDock = moving.isDock,
                    pageId = moving.pageId,
                    cellIndex = moving.cellIndex
                )
            )
        }
        updateHomeItem(
            moving.copy(
                isDock = targetIsDock,
                pageId = if (targetIsDock) null else targetPageId,
                cellIndex = targetCellIndex
            )
        )
    }

    @Transaction
    suspend fun createFolderFromTwoApps(
        sourceItemId: Long,
        targetItemId: Long,
        defaultTitle: String
    ): Long? {
        val source = getHomeItemById(sourceItemId) ?: return null
        val target = getHomeItemById(targetItemId) ?: return null
        if (source.id == target.id) return null
        if (source.itemType != HomeItemEntity.TYPE_APP || target.itemType != HomeItemEntity.TYPE_APP) {
            return null
        }
        val sourceKey = source.componentKey ?: return null
        val targetKey = target.componentKey ?: return null

        val folderId = insertFolder(FolderEntity(title = defaultTitle))
        insertFolderItems(
            listOf(
                FolderItemEntity(folderId = folderId, componentKey = targetKey, sortOrder = 0),
                FolderItemEntity(folderId = folderId, componentKey = sourceKey, sortOrder = 1)
            )
        )
        updateHomeItem(
            target.copy(
                itemType = HomeItemEntity.TYPE_FOLDER,
                componentKey = null,
                folderId = folderId
            )
        )
        deleteHomeItemById(source.id)
        return folderId
    }

    @Transaction
    suspend fun addAppItemToFolder(
        sourceItemId: Long,
        targetFolderItemId: Long
    ): Boolean {
        val source = getHomeItemById(sourceItemId) ?: return false
        val target = getHomeItemById(targetFolderItemId) ?: return false
        if (source.itemType != HomeItemEntity.TYPE_APP || target.itemType != HomeItemEntity.TYPE_FOLDER) {
            return false
        }
        val componentKey = source.componentKey ?: return false
        val folderId = target.folderId ?: return false
        val current = getFolderItemsOnce(folderId)
        val alreadyExists = current.any { it.componentKey == componentKey }
        if (!alreadyExists) {
            val nextOrder = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1
            insertFolderItem(
                FolderItemEntity(folderId = folderId, componentKey = componentKey, sortOrder = nextOrder)
            )
        }
        deleteHomeItemById(source.id)
        return true
    }

    @Transaction
    suspend fun moveAppOutOfFolder(
        folderId: Long,
        componentKey: String,
        targetIsDock: Boolean,
        targetPageId: Long?,
        targetCellIndex: Int
    ) {
        removeFolderItem(folderId, componentKey)
        val remaining = getFolderItemsOnce(folderId)
        val existingTarget = getItemAtLocation(targetIsDock, targetPageId, targetCellIndex)

        if (existingTarget == null) {
            insertHomeItem(
                HomeItemEntity(
                    isDock = targetIsDock,
                    pageId = if (targetIsDock) null else targetPageId,
                    cellIndex = targetCellIndex,
                    itemType = HomeItemEntity.TYPE_APP,
                    componentKey = componentKey
                )
            )
        } else if (existingTarget.itemType == HomeItemEntity.TYPE_FOLDER && existingTarget.folderId != null && existingTarget.folderId != folderId) {
            val otherItems = getFolderItemsOnce(existingTarget.folderId)
            val nextOrder = (otherItems.maxOfOrNull { it.sortOrder } ?: -1) + 1
            insertFolderItem(
                FolderItemEntity(
                    folderId = existingTarget.folderId,
                    componentKey = componentKey,
                    sortOrder = nextOrder
                )
            )
        } else {
            val nextOrder = (remaining.maxOfOrNull { it.sortOrder } ?: -1) + 1
            insertFolderItem(
                FolderItemEntity(
                    folderId = folderId,
                    componentKey = componentKey,
                    sortOrder = nextOrder
                )
            )
            return
        }

        val folderHomeItem = getHomeItemsOnce().firstOrNull { it.folderId == folderId }
        if (folderHomeItem != null) {
            when (remaining.size) {
                0 -> {
                    deleteHomeItemById(folderHomeItem.id)
                    deleteFolderById(folderId)
                }
                1 -> {
                    updateHomeItem(
                        folderHomeItem.copy(
                            itemType = HomeItemEntity.TYPE_APP,
                            componentKey = remaining.first().componentKey,
                            folderId = null
                        )
                    )
                    deleteFolderById(folderId)
                }
            }
        }
    }

    @Transaction
    suspend fun dissolveFolder(folderId: Long, columns: Int, rows: Int) {
        val allItems = getHomeItemsOnce()
        val folderHomeItem = allItems.firstOrNull { it.folderId == folderId } ?: return
        val members = getFolderItemsOnce(folderId)
        if (members.isEmpty()) {
            deleteHomeItemById(folderHomeItem.id)
            deleteFolderById(folderId)
            return
        }

        val first = members.first()
        updateHomeItem(
            folderHomeItem.copy(
                itemType = HomeItemEntity.TYPE_APP,
                componentKey = first.componentKey,
                folderId = null
            )
        )

        val pages = getPagesOnce().toMutableList()
        if (pages.isEmpty()) {
            val newId = insertPage(LauncherPageEntity(position = 0))
            pages.add(LauncherPageEntity(id = newId, position = 0))
        }

        val occupied = mutableMapOf<Long, MutableSet<Int>>()
        allItems.filter { !it.isDock && it.pageId != null }.forEach { entity ->
            val used = occupied.getOrPut(entity.pageId!!) { mutableSetOf() }
            if (entity.itemType == HomeItemEntity.TYPE_WIDGET) {
                val startCol = entity.cellIndex % columns
                val startRow = entity.cellIndex / columns
                for (r in startRow until (startRow + entity.spanY).coerceAtMost(rows)) {
                    for (c in startCol until (startCol + entity.spanX).coerceAtMost(columns)) {
                        used.add(r * columns + c)
                    }
                }
            } else {
                used.add(entity.cellIndex)
            }
        }

        val cellsPerPage = columns * rows
        members.drop(1).forEach { member ->
            var placed = false
            val orderedPages = pages.sortedBy { if (it.id == folderHomeItem.pageId) -1 else it.position }
            for (page in orderedPages) {
                val used = occupied.getOrPut(page.id) { mutableSetOf() }
                val freeIndex = (0 until cellsPerPage).firstOrNull { it !in used }
                if (freeIndex != null) {
                    insertHomeItem(
                        HomeItemEntity(
                            isDock = false,
                            pageId = page.id,
                            cellIndex = freeIndex,
                            itemType = HomeItemEntity.TYPE_APP,
                            componentKey = member.componentKey
                        )
                    )
                    used.add(freeIndex)
                    placed = true
                    break
                }
            }
            if (!placed) {
                val nextPos = (pages.maxOfOrNull { it.position } ?: -1) + 1
                val newPageId = insertPage(LauncherPageEntity(position = nextPos))
                pages.add(LauncherPageEntity(id = newPageId, position = nextPos))
                occupied[newPageId] = mutableSetOf(0)
                insertHomeItem(
                    HomeItemEntity(
                        isDock = false,
                        pageId = newPageId,
                        cellIndex = 0,
                        itemType = HomeItemEntity.TYPE_APP,
                        componentKey = member.componentKey
                    )
                )
            }
        }
        deleteFolderById(folderId)
    }

    @Transaction
    suspend fun removePageAndReindex(pageId: Long): List<Int> {
        val pages = getPagesOnce()
        if (pages.size <= 1) return emptyList()
        val removedWidgetIds = getWidgetIdsOnPage(pageId)
        val itemsOnPage = getHomeItemsOnce().filter { !it.isDock && it.pageId == pageId }
        itemsOnPage.forEach { item ->
            item.folderId?.let { deleteFolderById(it) }
        }
        deleteItemsOnPage(pageId)
        deletePageById(pageId)
        val remaining = getPagesOnce().sortedBy { it.position }
        remaining.forEachIndexed { index, page ->
            if (page.position != index) {
                updatePage(page.copy(position = index))
            }
        }
        return removedWidgetIds
    }

    @Transaction
    suspend fun pruneRemovedPackage(packageName: String) {
        val personalPattern = "$packageName/%"
        val profilePattern = "%:$packageName/%"
        deleteHomeItemsByPackagePattern(personalPattern)
        deleteFolderItemsByPackagePattern(personalPattern)
        deleteDrawerTabAppsByPackagePattern(personalPattern)
        deleteHomeItemsByPackagePattern(profilePattern)
        deleteFolderItemsByPackagePattern(profilePattern)
        deleteDrawerTabAppsByPackagePattern(profilePattern)
        val items = getHomeItemsOnce().filter { it.itemType == HomeItemEntity.TYPE_FOLDER && it.folderId != null }
        items.forEach { folderItem ->
            val fid = folderItem.folderId ?: return@forEach
            val remaining = getFolderItemsOnce(fid)
            when (remaining.size) {
                0 -> {
                    deleteHomeItemById(folderItem.id)
                    deleteFolderById(fid)
                }
                1 -> {
                    updateHomeItem(
                        folderItem.copy(
                            itemType = HomeItemEntity.TYPE_APP,
                            componentKey = remaining.first().componentKey,
                            folderId = null
                        )
                    )
                    deleteFolderById(fid)
                }
            }
        }
    }
}
