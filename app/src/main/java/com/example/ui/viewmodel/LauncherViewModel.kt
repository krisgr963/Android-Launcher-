package com.example.ui.viewmodel

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.apps.AppRepository
import com.example.data.repository.LauncherRepository
import com.example.model.AppInfo
import com.example.model.DragSource
import com.example.model.DropTarget
import com.example.model.EmptySpaceMenuState
import com.example.model.HomeItem
import com.example.model.LauncherUiState
import com.example.model.WallpaperStyle
import com.example.model.WidgetPlacement
import com.example.util.LauncherIntents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(
    private val repository: LauncherRepository,
    private val appRepository: AppRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val openFolderId = MutableStateFlow<Long?>(null)
    private val isAppDrawerOpen = MutableStateFlow(false)
    private val isSettingsOpen = MutableStateFlow(false)
    private val isPageManagerOpen = MutableStateFlow(false)
    private val isWidgetPickerOpen = MutableStateFlow(false)
    private val widgetPickerTarget = MutableStateFlow<EmptySpaceMenuState?>(null)
    private val emptySpaceMenu = MutableStateFlow<EmptySpaceMenuState?>(null)
    private val activeWidgetId = MutableStateFlow<Long?>(null)
    private val currentPageIndex = MutableStateFlow(0)
    private val isInitializing = MutableStateFlow(true)

    val icons: StateFlow<Map<String, ImageBitmap>> = appRepository.icons

    private val sheetState = combine(
        searchQuery,
        openFolderId,
        isAppDrawerOpen,
        isSettingsOpen,
        isPageManagerOpen
    ) { query, folderId, drawer, settings, pageMgr ->
        BasicOverlaySnapshot(query, folderId, drawer, settings, pageMgr)
    }

    private val widgetOverlayState = combine(
        isWidgetPickerOpen,
        widgetPickerTarget,
        emptySpaceMenu,
        activeWidgetId
    ) { pickerOpen, pickerTarget, menu, activeWidget ->
        WidgetOverlaySnapshot(pickerOpen, pickerTarget, menu, activeWidget)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        repository.layout,
        repository.settings,
        appRepository.installedApps,
        combine(sheetState, widgetOverlayState) { basic, widget -> basic to widget },
        combine(isInitializing, currentPageIndex) { loading, pageIdx -> loading to pageIdx }
    ) { layout, settings, apps, overlays, loadingAndPage ->
        val (basic, widget) = overlays
        val (loading, pageIdx) = loadingAndPage
        val trimmed = basic.query.trim()
        val matches = if (trimmed.isEmpty()) {
            emptyList()
        } else {
            apps.filter { app ->
                app.label.contains(trimmed, ignoreCase = true) ||
                    app.packageName.contains(trimmed, ignoreCase = true)
            }.sortedBy { app ->
                if (app.label.startsWith(trimmed, ignoreCase = true)) 0 else 1
            }
        }
        val safePageIdx = if (layout.pages.isEmpty()) 0 else pageIdx.coerceIn(0, layout.pages.lastIndex)
        // Clear active widget if it was deleted
        val validActiveWidgetId = widget.activeWidgetId?.takeIf { id ->
            layout.pageItems.values.any { list -> list.any { it is HomeItem.Widget && it.id == id } }
        }
        LauncherUiState(
            isLoading = loading,
            pages = layout.pages,
            pageItems = layout.pageItems,
            dockItems = layout.dockItems,
            installedApps = apps,
            settings = settings,
            searchQuery = basic.query,
            searchResults = matches,
            openFolderId = basic.folderId,
            isAppDrawerOpen = basic.isDrawerOpen,
            isSettingsOpen = basic.isSettingsOpen,
            isPageManagerOpen = basic.isPageManagerOpen,
            isWidgetPickerOpen = widget.isWidgetPickerOpen,
            widgetPickerTarget = widget.widgetPickerTarget,
            emptySpaceMenu = widget.emptySpaceMenu,
            activeWidgetId = validActiveWidgetId,
            currentPageIndex = safePageIdx
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LauncherUiState()
    )

    init {
        appRepository.registerPackageReceiver()
        viewModelScope.launch {
            repository.initializeAndSeedIfNeeded()
            isInitializing.value = false
        }
        viewModelScope.launch {
            appRepository.removedPackages.collect { removedPkg ->
                repository.handlePackageRemoved(removedPkg)
            }
        }
    }

    override fun onCleared() {
        appRepository.unregisterPackageReceiver()
        super.onCleared()
    }

    fun onHomePressed() {
        searchQuery.value = ""
        openFolderId.value = null
        isAppDrawerOpen.value = false
        isSettingsOpen.value = false
        isPageManagerOpen.value = false
        isWidgetPickerOpen.value = false
        widgetPickerTarget.value = null
        emptySpaceMenu.value = null
        activeWidgetId.value = null
        currentPageIndex.value = 0
    }

    fun setCurrentPageIndex(index: Int) {
        currentPageIndex.value = index
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun clearSearch() {
        searchQuery.value = ""
    }

    fun launchTopSearchMatch(context: Context): Boolean {
        val top = uiState.value.searchResults.firstOrNull() ?: return false
        val launched = LauncherIntents.launchApp(context, top)
        if (launched) {
            searchQuery.value = ""
        }
        return launched
    }

    fun launchApp(context: Context, app: AppInfo) {
        LauncherIntents.launchApp(context, app)
        if (searchQuery.value.isNotEmpty()) {
            searchQuery.value = ""
        }
    }

    fun openFolder(folderId: Long) {
        activeWidgetId.value = null
        openFolderId.value = folderId
    }

    fun closeFolder() {
        openFolderId.value = null
    }

    fun setAppDrawerOpen(open: Boolean) {
        if (open) activeWidgetId.value = null
        isAppDrawerOpen.value = open
    }

    fun setSettingsOpen(open: Boolean) {
        if (open) activeWidgetId.value = null
        isSettingsOpen.value = open
    }

    fun setPageManagerOpen(open: Boolean) {
        if (open) activeWidgetId.value = null
        isPageManagerOpen.value = open
    }

    fun openEmptySpaceMenu(pageId: Long, cellIndex: Int) {
        activeWidgetId.value = null
        emptySpaceMenu.value = EmptySpaceMenuState(pageId = pageId, cellIndex = cellIndex)
    }

    fun dismissEmptySpaceMenu() {
        emptySpaceMenu.value = null
    }

    fun openWidgetPicker(target: EmptySpaceMenuState? = null) {
        val fallbackPageId = uiState.value.pages.getOrNull(uiState.value.currentPageIndex)?.id
        widgetPickerTarget.value = target ?: fallbackPageId?.let { EmptySpaceMenuState(it, 0) }
        emptySpaceMenu.value = null
        activeWidgetId.value = null
        isWidgetPickerOpen.value = true
    }

    fun dismissWidgetPicker() {
        isWidgetPickerOpen.value = false
    }

    fun setActiveWidget(widgetId: Long?) {
        activeWidgetId.value = widgetId
    }

    suspend fun findWidgetPlacement(
        spanX: Int,
        spanY: Int,
        preferredPageId: Long?,
        preferredCellIndex: Int?
    ): WidgetPlacement {
        return repository.findWidgetPlacement(spanX, spanY, preferredPageId, preferredCellIndex)
    }

    fun insertBoundWidget(appWidgetId: Int, placement: WidgetPlacement) {
        viewModelScope.launch {
            repository.insertWidget(appWidgetId, placement)
            // Switch smoothly to the page where the widget was placed
            val targetIdx = uiState.value.pages.indexOfFirst { it.id == placement.pageId }
            if (targetIdx >= 0) {
                currentPageIndex.value = targetIdx
            }
        }
    }

    fun resizeWidget(
        widget: HomeItem.Widget,
        newCellIndex: Int,
        newSpanX: Int,
        newSpanY: Int,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val updated = repository.resizeWidget(widget, newCellIndex, newSpanX, newSpanY)
            onComplete?.invoke(updated)
        }
    }

    fun addPage() {
        viewModelScope.launch {
            val beforeCount = uiState.value.pages.size
            repository.addPage()
            currentPageIndex.value = beforeCount
        }
    }

    fun removePage(pageId: Long) {
        viewModelScope.launch {
            val pages = uiState.value.pages
            if (pages.size <= 1) return@launch
            val removedIdx = pages.indexOfFirst { it.id == pageId }
            activeWidgetId.value = null
            repository.removePage(pageId)
            val newLast = (pages.size - 2).coerceAtLeast(0)
            if (currentPageIndex.value > newLast || removedIdx == currentPageIndex.value) {
                currentPageIndex.value = currentPageIndex.value.coerceAtMost(newLast)
            }
        }
    }

    fun addAppToHome(app: AppInfo) {
        viewModelScope.launch {
            val currentPageId = uiState.value.pages.getOrNull(uiState.value.currentPageIndex)?.id
            repository.addAppToHome(app, currentPageId)
        }
    }

    fun removeHomeItem(item: HomeItem) {
        viewModelScope.launch {
            if (item is HomeItem.Folder && openFolderId.value == item.id) {
                openFolderId.value = null
            }
            if (item is HomeItem.Widget && activeWidgetId.value == item.id) {
                activeWidgetId.value = null
            }
            repository.removeHomeItem(item)
        }
    }

    fun renameFolder(folderId: Long, title: String) {
        viewModelScope.launch {
            repository.renameFolder(folderId, title)
        }
    }

    fun dissolveFolder(folderId: Long) {
        viewModelScope.launch {
            openFolderId.value = null
            repository.dissolveFolder(folderId)
        }
    }

    fun moveAppOutOfFolderToHome(folderId: Long, app: AppInfo) {
        viewModelScope.launch {
            val folderSize = uiState.value.openFolder?.apps?.size ?: 0
            if (folderSize <= 2) {
                openFolderId.value = null
            }
            repository.moveAppFromFolderToFirstFreeHomeCell(folderId, app)
        }
    }

    fun handleDrop(
        source: DragSource,
        target: DropTarget,
        defaultFolderTitle: String
    ) {
        viewModelScope.launch {
            val state = uiState.value
            val targetIsDock = target is DropTarget.DockSlot
            val targetPageId = (target as? DropTarget.GridCell)?.pageId
            val targetCellIndex = when (target) {
                is DropTarget.GridCell -> target.cellIndex
                is DropTarget.DockSlot -> target.slotIndex
            }

            if (source is DragSource.HomeGridItem && source.item is HomeItem.Widget) {
                if (!targetIsDock && targetPageId != null) {
                    repository.moveWidget(source.item, targetPageId, targetCellIndex)
                }
                return@launch
            }

            val existingTarget: HomeItem? = if (targetIsDock) {
                state.dockItems.firstOrNull { it.cellIndex == targetCellIndex }
            } else {
                state.pageItems[targetPageId]?.firstOrNull {
                    it !is HomeItem.Widget && it.cellIndex == targetCellIndex
                }
            }

            when (source) {
                is DragSource.HomeGridItem -> {
                    val srcItem = source.item
                    if (existingTarget != null &&
                        existingTarget::class == srcItem::class &&
                        existingTarget.id == srcItem.id
                    ) {
                        return@launch
                    }

                    if (existingTarget == null) {
                        repository.moveItem(
                            source = srcItem,
                            targetIsDock = targetIsDock,
                            targetPageId = targetPageId,
                            targetCellIndex = targetCellIndex
                        )
                    } else if (srcItem is HomeItem.App && existingTarget is HomeItem.App) {
                        val createdId = repository.dropItemOnItem(
                            source = srcItem,
                            target = existingTarget,
                            defaultFolderTitle = defaultFolderTitle
                        )
                        if (createdId != null) {
                            openFolderId.value = createdId
                        }
                    } else if (srcItem is HomeItem.App && existingTarget is HomeItem.Folder) {
                        repository.dropItemOnItem(
                            source = srcItem,
                            target = existingTarget,
                            defaultFolderTitle = defaultFolderTitle
                        )
                    } else {
                        repository.moveItem(
                            source = srcItem,
                            targetIsDock = targetIsDock,
                            targetPageId = targetPageId,
                            targetCellIndex = targetCellIndex
                        )
                    }
                }
                is DragSource.FolderMember -> {
                    repository.moveAppOutOfFolder(
                        folderId = source.folderId,
                        app = source.app,
                        targetIsDock = targetIsDock,
                        targetPageId = targetPageId,
                        targetCellIndex = targetCellIndex
                    )
                    openFolderId.value = null
                }
            }
        }
    }

    // Settings controls
    fun toggleDarkMode() {
        viewModelScope.launch {
            repository.setDarkMode(!uiState.value.settings.darkMode)
        }
    }

    fun setDarkMode(dark: Boolean) {
        viewModelScope.launch { repository.setDarkMode(dark) }
    }

    fun setColumns(columns: Int) {
        viewModelScope.launch { repository.setColumns(columns) }
    }

    fun setRows(rows: Int) {
        viewModelScope.launch { repository.setRows(rows) }
    }

    fun setDockSize(size: Int) {
        viewModelScope.launch { repository.setDockSize(size) }
    }

    fun setShowLabels(show: Boolean) {
        viewModelScope.launch { repository.setShowLabels(show) }
    }

    fun setIconScale(scale: Float) {
        viewModelScope.launch { repository.setIconScale(scale) }
    }

    fun setClock24h(is24h: Boolean) {
        viewModelScope.launch { repository.setClock24h(is24h) }
    }

    fun setWallpaper(style: WallpaperStyle) {
        viewModelScope.launch { repository.setWallpaper(style) }
    }

    fun resetLayout() {
        viewModelScope.launch {
            openFolderId.value = null
            activeWidgetId.value = null
            currentPageIndex.value = 0
            repository.resetLayout()
        }
    }

    private data class BasicOverlaySnapshot(
        val query: String,
        val folderId: Long?,
        val isDrawerOpen: Boolean,
        val isSettingsOpen: Boolean,
        val isPageManagerOpen: Boolean
    )

    private data class WidgetOverlaySnapshot(
        val isWidgetPickerOpen: Boolean,
        val widgetPickerTarget: EmptySpaceMenuState?,
        val emptySpaceMenu: EmptySpaceMenuState?,
        val activeWidgetId: Long?
    )

    class Factory(
        private val repository: LauncherRepository,
        private val appRepository: AppRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(repository, appRepository) as T
        }
    }
}
