package com.example.model

enum class WallpaperStyle {
    OBSIDIAN,
    DUSK,
    MINIMAL,
    CUSTOM
}

enum class SearchBarPosition {
    TOP,
    BOTTOM,
    BOTH
}

enum class DrawerSortOrder {
    ALPHABETICAL,
    MOST_USED,
    RECENT
}

enum class ThemeMode {
    DARK_GRAY,
    AMOLED,
    LIGHT,
    FOLLOW_SYSTEM
}

enum class AccentStyle {
    DYNAMIC,
    CYAN,
    INDIGO,
    EMERALD,
    AMBER,
    ROSE
}

enum class IconShapeStyle {
    CIRCLE,
    SQUIRCLE,
    ROUNDED_SQUARE,
    TEARDROP
}

enum class BadgeStyle {
    OFF,
    DOT,
    COUNT
}

enum class UserProfileType {
    PERSONAL,
    WORK,
    PRIVATE
}

enum class GestureAction {
    APP_DRAWER,
    SEARCH,
    NOTIFICATION_SHADE,
    LOCK_SCREEN,
    NONE
}

enum class FolderStyle {
    GRID,
    STACK,
    FAN,
    CIRCLE
}

enum class FolderTint {
    DEFAULT,
    PRIMARY,
    SLATE,
    EMERALD,
    AMBER,
    ROSE,
    INDIGO
}

enum class PageTransitionStyle {
    SLIDE,
    FADE,
    DEPTH,
    ZOOM
}

enum class WebSearchEngine {
    GOOGLE,
    DUCKDUCKGO,
    BRAVE,
    BING,
    STARTPAGE
}

data class IconPackInfo(
    val packageName: String,
    val label: String
)

data class IconPackEntry(
    val drawableName: String,
    val label: String
)

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val customLabel: String? = null,
    val userSerialNumber: Long = 0L,
    val profileType: UserProfileType = UserProfileType.PERSONAL,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val customIconPackPkg: String? = null,
    val customIconName: String? = null,
    val swipeUpComponentKey: String? = null,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L
) {
    /**
     * Keeps personal profile keys identical to Phase 1/2 ("pkg/activity") for backward
     * compatibility with persisted Room records, while disambiguating Work & Private profiles.
     */
    val componentKey: String
        get() = if (userSerialNumber == 0L) {
            "$packageName/$activityName"
        } else {
            "$userSerialNumber:$packageName/$activityName"
        }

    val displayLabel: String
        get() = customLabel?.takeIf { it.isNotBlank() } ?: label
}

data class AppShortcutInfo(
    val id: String,
    val packageName: String,
    val label: String,
    val userSerialNumber: Long
)

data class DrawerTab(
    val id: Long,
    val title: String,
    val sortOrder: Int,
    val appKeys: Set<String>
)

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
        val apps: List<AppInfo>,
        val style: FolderStyle = FolderStyle.GRID,
        val tint: FolderTint = FolderTint.DEFAULT,
        val isCoverMode: Boolean = false,
        val isPinnedInSearch: Boolean = false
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
    val drawerColumns: Int = 4,
    val dockSize: Int = 5,
    val dockPages: Int = 1,
    val showLabels: Boolean = true,
    val iconScale: Float = 1.0f,
    val iconShape: IconShapeStyle = IconShapeStyle.ROUNDED_SQUARE,
    val fontScale: Float = 1.0f,
    val themeMode: ThemeMode = ThemeMode.DARK_GRAY,
    val accentStyle: AccentStyle = AccentStyle.CYAN,
    val blurEnabled: Boolean = true,
    val glassOpacity: Float = 0.72f,
    val desktopLocked: Boolean = false,
    val is24HourClock: Boolean = false,
    val wallpaper: WallpaperStyle = WallpaperStyle.OBSIDIAN,
    val customWallpaperPath: String? = null,
    val customWallpaperVersion: Long = 0L,
    val searchBarPosition: SearchBarPosition = SearchBarPosition.BOTH,
    val webSearchEngine: WebSearchEngine = WebSearchEngine.GOOGLE,
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.SLIDE,
    val drawerSortOrder: DrawerSortOrder = DrawerSortOrder.ALPHABETICAL,
    val showDrawerRecents: Boolean = true,
    val compactMode: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val iconPackPackage: String? = null,
    val badgeStyle: BadgeStyle = BadgeStyle.COUNT,
    val autoFocusDrawerSearch: Boolean = false,
    val hiddenAppsBiometricLock: Boolean = false,
    val dashboardEnabled: Boolean = true,
    val swipeUpAction: GestureAction = GestureAction.APP_DRAWER,
    val swipeDownAction: GestureAction = GestureAction.NOTIFICATION_SHADE,
    val doubleTapAction: GestureAction = GestureAction.SEARCH
) {
    val cellsPerPage: Int
        get() = columns * rows

    val darkMode: Boolean
        get() = themeMode != ThemeMode.LIGHT
}

enum class SystemCommandType {
    WIFI,
    BLUETOOTH,
    FLASHLIGHT,
    SETTINGS,
    BATTERY,
    ALARM
}

data class SystemCommandMatch(
    val type: SystemCommandType,
    val isActive: Boolean = false
)

data class MathEvalResult(
    val expression: String,
    val formattedResult: String
)

data class AppShortcutMatch(
    val shortcut: AppShortcutInfo,
    val parentApp: AppInfo
)

data class ContactMatch(
    val id: String,
    val displayName: String,
    val phoneNumber: String
)

enum class AiProviderType {
    OFFLINE_ONLY,
    GEMINI_BYOK,
    OPENAI_COMPATIBLE
}

enum class AiErrorKind {
    DISABLED,
    MISSING_KEY,
    MISSING_URL,
    INSECURE_URL,
    INVALID_URL,
    OFFLINE,
    TIMEOUT,
    HTTP_ERROR,
    PARSE_ERROR,
    EMPTY_NOTES,
    GENERIC
}

data class AiConfig(
    val provider: AiProviderType = AiProviderType.OFFLINE_ONLY,
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val openAiBaseUrl: String = "",
    val openAiModel: String = DEFAULT_OPENAI_MODEL,
    val hasGeminiKey: Boolean = false,
    val hasOpenAiKey: Boolean = false
) {
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
        const val DEFAULT_OPENAI_MODEL = "llama3.2"
    }
}

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data class Loading(val query: String) : AiResponseState
    data class Success(
        val query: String,
        val answer: String,
        val isOfflineIntent: Boolean = false
    ) : AiResponseState
    data class Error(
        val query: String,
        val errorKind: AiErrorKind,
        val httpCode: Int? = null
    ) : AiResponseState
}

sealed interface AiNotesResult {
    data object Idle : AiNotesResult
    data class Success(val addedCount: Int) : AiNotesResult
    data class Error(val errorKind: AiErrorKind, val httpCode: Int? = null) : AiNotesResult
}

enum class OfflineIntentType {
    FLASHLIGHT_ON,
    FLASHLIGHT_OFF,
    FLASHLIGHT_TOGGLE,
    OPEN_CAMERA,
    OPEN_SETTINGS,
    OPEN_WIFI,
    OPEN_BLUETOOTH,
    OPEN_BATTERY,
    OPEN_ALARM,
    OPEN_APP
}

data class OfflineIntentMatch(
    val type: OfflineIntentType,
    val targetApp: AppInfo? = null
)

data class UniversalSearchState(
    val query: String = "",
    val mathResult: MathEvalResult? = null,
    val offlineIntent: OfflineIntentMatch? = null,
    val commands: List<SystemCommandMatch> = emptyList(),
    val pinnedFolders: List<HomeItem.Folder> = emptyList(),
    val pinnedApps: List<AppInfo> = emptyList(),
    val apps: List<AppInfo> = emptyList(),
    val shortcuts: List<AppShortcutMatch> = emptyList(),
    val folders: List<HomeItem.Folder> = emptyList(),
    val contacts: List<ContactMatch> = emptyList(),
    val isAiPrefixQuery: Boolean = false,
    val strippedAiPrompt: String = ""
)

data class QuickChecklistItem(
    val id: String,
    val text: String,
    val checked: Boolean = false
)

data class DashboardData(
    val noteText: String = "",
    val checklist: List<QuickChecklistItem> = emptyList()
)

data class DeviceStatus(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val isWifiConnected: Boolean = false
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

enum class AppContextOrigin {
    HOME,
    DOCK,
    DRAWER,
    FOLDER
}

data class AppContextMenuState(
    val app: AppInfo,
    val origin: AppContextOrigin,
    val homeItem: HomeItem? = null,
    val folderId: Long? = null
)

data class ProfileStatus(
    val hasWorkProfile: Boolean = false,
    val isWorkPaused: Boolean = false,
    val hasPrivateSpace: Boolean = false,
    val isPrivateLocked: Boolean = false
)

data class LauncherUiState(
    val isLoading: Boolean = true,
    val pages: List<LauncherPage> = emptyList(),
    val pageItems: Map<Long, List<HomeItem>> = emptyMap(),
    val dockItems: List<HomeItem> = emptyList(),
    val installedApps: List<AppInfo> = emptyList(),
    val iconPacks: List<IconPackInfo> = emptyList(),
    val notificationCounts: Map<String, Int> = emptyMap(),
    val isNotificationAccessGranted: Boolean = false,
    val drawerTabs: List<DrawerTab> = emptyList(),
    val profileStatus: ProfileStatus = ProfileStatus(),
    val settings: LauncherSettings = LauncherSettings(),
    val searchQuery: String = "",
    val searchResults: List<AppInfo> = emptyList(),
    val universalSearch: UniversalSearchState = UniversalSearchState(),
    val isContactsPermissionGranted: Boolean = false,
    val isFlashlightOn: Boolean = false,
    val dashboardData: DashboardData = DashboardData(),
    val deviceStatus: DeviceStatus = DeviceStatus(),
    val aiConfig: AiConfig = AiConfig(),
    val aiResponseState: AiResponseState = AiResponseState.Idle,
    val isOrganizingNotes: Boolean = false,
    val notesAiResult: AiNotesResult = AiNotesResult.Idle,
    val searchFocusSignal: Int = 0,
    val openFolderId: Long? = null,
    val isAppDrawerOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isPageManagerOpen: Boolean = false,
    val isWidgetPickerOpen: Boolean = false,
    val isHiddenAppsOpen: Boolean = false,
    val isHiddenAppsUnlocked: Boolean = false,
    val showUnlockDesktopPrompt: Boolean = false,
    val widgetPickerTarget: EmptySpaceMenuState? = null,
    val emptySpaceMenu: EmptySpaceMenuState? = null,
    val appContextMenu: AppContextMenuState? = null,
    val renameTarget: AppInfo? = null,
    val iconPickerTarget: AppInfo? = null,
    val swipeUpPickerTarget: AppInfo? = null,
    val isSetupFlowOpen: Boolean = false,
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
