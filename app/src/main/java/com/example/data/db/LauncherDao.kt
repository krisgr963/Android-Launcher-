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
    suspend fun insertHomeItem(item: HomeItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItems(items: List<HomeItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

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

    @Query("DELETE FROM home_items WHERE componentKey LIKE :packagePrefix")
    suspend fun deleteHomeItemsByPackagePrefix(packagePrefix: String)

    @Query("DELETE FROM folder_items WHERE componentKey LIKE :packagePrefix")
    suspend fun deleteFolderItemsByPackagePrefix(packagePrefix: String)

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
            // Swap positions atomically for single-cell apps/folders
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
        val prefix = "$packageName/%"
        deleteHomeItemsByPackagePrefix(prefix)
        deleteFolderItemsByPackagePrefix(prefix)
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
