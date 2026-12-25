package com.example.model

enum class WallpaperStyle {
    OBSIDIAN,
    DUSK,
    MINIMAL
}

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String
) {
    val componentKey: String
        get() = "$packageName/$activityName"
}

data class LauncherPage(
    val id: Long,
    val position: Int
)

sealed interface HomeItem {
    val id: Long
    val isDock: Boolean
    val pageId: Long?
    val cellIndex: Int

    data class App(
        override val id: Long,
        override val isDock: Boolean,
        override val pageId: Long?,
        override val cellIndex: Int,
        val app: AppInfo
    ) : HomeItem

    data class Folder(
        override val id: Long,
        override val isDock: Boolean,
        override val pageId: Long?,
        override val cellIndex: Int,
        val title: String,
        val apps: List<AppInfo>
    ) : HomeItem

    data class Widget(
        override val id: Long,
        override val isDock: Boolean = false,
        override val pageId: Long?,
        override val cellIndex: Int,
        val appWidgetId: Int,
        val spanX: Int,
        val spanY: Int,
        val providerPackage: String = "",
        val providerLabel: String = ""
    ) : HomeItem
}

data class LauncherSettings(
    val columns: Int = 4,
    val rows: Int = 5,
    val dockSize: Int = 5,
    val showLabels: Boolean = true,
    val iconScale: Float = 1.0f,
    val darkMode: Boolean = true,
    val is24HourClock: Boolean = false,
    val wallpaper: WallpaperStyle = WallpaperStyle.OBSIDIAN
) {
    val cellsPerPage: Int
        get() = columns * rows
}

data class WidgetSpan(
    val spanX: Int,
    val spanY: Int
)

data class WidgetPlacement(
    val pageId: Long,
    val cellIndex: Int,
    val spanX: Int,
    val spanY: Int
)

data class PendingWidgetSelection(
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val spanX: Int,
    val spanY: Int,
    val preferredPageId: Long?,
    val preferredCellIndex: Int?
)

data class WidgetItemInfo(
    val providerPackage: String,
    val providerClass: String,
    val appLabel: String,
    val widgetLabel: String,
    val description: String,
    val spanX: Int,
    val spanY: Int,
    val minSpanX: Int,
    val minSpanY: Int,
    val canResizeHorizontally: Boolean,
    val canResizeVertically: Boolean
) {
    val key: String
        get() = "$providerPackage/$providerClass"
}

data class WidgetAppGroup(
    val packageName: String,
    val appLabel: String,
    val widgets: List<WidgetItemInfo>
)

sealed interface DragSource {
    val itemId: Long?
    val previewApp: AppInfo?
    val previewFolder: HomeItem.Folder?
    val previewWidget: HomeItem.Widget?

    data class HomeGridItem(
        val item: HomeItem
    ) : DragSource {
        override val itemId: Long = item.id
        override val previewApp: AppInfo? = (item as? HomeItem.App)?.app
        override val previewFolder: HomeItem.Folder? = item as? HomeItem.Folder
        override val previewWidget: HomeItem.Widget? = item as? HomeItem.Widget
    }

    data class FolderMember(
        val folderId: Long,
        val app: AppInfo
    ) : DragSource {
        override val itemId: Long? = null
        override val previewApp: AppInfo = app
        override val previewFolder: HomeItem.Folder? = null
        override val previewWidget: HomeItem.Widget? = null
    }
}

sealed interface DropTarget {
    data class GridCell(val pageId: Long, val cellIndex: Int) : DropTarget
    data class DockSlot(val slotIndex: Int) : DropTarget
}

data class EmptySpaceMenuState(
    val pageId: Long,
    val cellIndex: Int
)

data class LauncherUiState(
    val isLoading: Boolean = true,
    val pages: List<LauncherPage> = emptyList(),
    val pageItems: Map<Long, List<HomeItem>> = emptyMap(),
    val dockItems: List<HomeItem> = emptyList(),
    val installedApps: List<AppInfo> = emptyList(),
    val settings: LauncherSettings = LauncherSettings(),
    val searchQuery: String = "",
    val searchResults: List<AppInfo> = emptyList(),
    val openFolderId: Long? = null,
    val isAppDrawerOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isPageManagerOpen: Boolean = false,
    val isWidgetPickerOpen: Boolean = false,
    val widgetPickerTarget: EmptySpaceMenuState? = null,
    val emptySpaceMenu: EmptySpaceMenuState? = null,
    val activeWidgetId: Long? = null,
    val currentPageIndex: Int = 0
) {
    val openFolder: HomeItem.Folder?
        get() {
            val targetId = openFolderId ?: return null
            pageItems.values.forEach { items ->
                items.filterIsInstance<HomeItem.Folder>()
                    .firstOrNull { it.id == targetId }
                    ?.let { return it }
            }
            return dockItems.filterIsInstance<HomeItem.Folder>()
                .firstOrNull { it.id == targetId }
        }
}
