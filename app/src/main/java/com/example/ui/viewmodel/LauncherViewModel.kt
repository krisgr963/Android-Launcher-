package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiCallResult
import com.example.data.apps.AppRepository
import com.example.data.repository.LauncherLayoutSnapshot
import com.example.data.repository.LauncherRepository
import com.example.model.AccentStyle
import com.example.model.AiConfig
import com.example.model.AiErrorKind
import com.example.model.AiNotesResult
import com.example.model.AiProviderType
import com.example.model.AiResponseState
import com.example.model.AppContextMenuState
import com.example.model.AppContextOrigin
import com.example.model.AppInfo
import com.example.model.AppShortcutInfo
import com.example.model.AppShortcutMatch
import com.example.model.BadgeStyle
import com.example.model.ContactMatch
import com.example.model.DashboardData
import com.example.model.DeviceStatus
import com.example.model.DragSource
import com.example.model.DrawerSortOrder
import com.example.model.DrawerTab
import com.example.model.DropTarget
import com.example.model.EmptySpaceMenuState
import com.example.model.FolderStyle
import com.example.model.FolderTint
import com.example.model.GestureAction
import com.example.model.HomeItem
import com.example.model.IconPackEntry
import com.example.model.IconPackInfo
import com.example.model.IconShapeStyle
import com.example.model.LauncherSettings
import com.example.model.LauncherUiState
import com.example.model.PageTransitionStyle
import com.example.model.ProfileStatus
import com.example.model.QuickChecklistItem
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import com.example.model.UniversalSearchState
import com.example.model.WallpaperStyle
import com.example.model.WebSearchEngine
import com.example.model.WidgetPlacement
import com.example.util.MathExpressionEvaluator
import com.example.util.OfflineIntentParser
import com.example.util.SystemCommandHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class LauncherViewModel(
    private val repository: LauncherRepository,
    private val appRepository: AppRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val searchFocusSignal = MutableStateFlow(0)
    private val openFolderId = MutableStateFlow<Long?>(null)
    private val isAppDrawerOpen = MutableStateFlow(false)
    private val isSettingsOpen = MutableStateFlow(false)
    private val isPageManagerOpen = MutableStateFlow(false)
    private val isWidgetPickerOpen = MutableStateFlow(false)
    private val isHiddenAppsOpen = MutableStateFlow(false)
    private val isHiddenAppsUnlocked = MutableStateFlow(false)
    private val showUnlockDesktopPrompt = MutableStateFlow(false)
    private val widgetPickerTarget = MutableStateFlow<EmptySpaceMenuState?>(null)
    private val emptySpaceMenu = MutableStateFlow<EmptySpaceMenuState?>(null)
    private val appContextMenu = MutableStateFlow<AppContextMenuState?>(null)
    private val renameTarget = MutableStateFlow<AppInfo?>(null)
    private val iconPickerTarget = MutableStateFlow<AppInfo?>(null)
    private val swipeUpPickerTarget = MutableStateFlow<AppInfo?>(null)
    private val isSetupFlowOpen = MutableStateFlow(false)
    private var hasAutoOpenedSetup = false
    private val activeWidgetId = MutableStateFlow<Long?>(null)
    private val currentPageIndex = MutableStateFlow(0)
    private val isInitializing = MutableStateFlow(true)
    private val iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    private val isNotificationAccessGranted = MutableStateFlow(false)
    private val isContactsPermissionGranted = MutableStateFlow(false)
    private val isFlashlightOn = MutableStateFlow(false)
    private val deviceStatus = MutableStateFlow(DeviceStatus())
    private val shortcutMatches = MutableStateFlow<List<AppShortcutMatch>>(emptyList())
    private val contactMatches = MutableStateFlow<List<ContactMatch>>(emptyList())
    private val aiResponseState = MutableStateFlow<AiResponseState>(AiResponseState.Idle)
    private val isOrganizingNotes = MutableStateFlow(false)
    private val notesAiResult = MutableStateFlow<AiNotesResult>(AiNotesResult.Idle)
    private var shortcutSearchJob: Job? = null
    private var noteSaveJob: Job? = null
    private var aiJob: Job? = null
    private var organizeNotesJob: Job? = null

    val icons: StateFlow<Map<String, ImageBitmap>> = appRepository.icons

    private val overlayGroupA = combine(
        searchQuery,
        searchFocusSignal,
        openFolderId,
        isAppDrawerOpen,
        isSettingsOpen
    ) { q, focus, folder, drawer, settings ->
        GroupA(q, focus, folder, drawer, settings)
    }

    private val overlayGroupB = combine(
        isPageManagerOpen,
        isWidgetPickerOpen,
        widgetPickerTarget,
        emptySpaceMenu,
        activeWidgetId
    ) { pageMgr, widgetPicker, widgetTarget, emptyMenu, activeWidget ->
        GroupB(pageMgr, widgetPicker, widgetTarget, emptyMenu, activeWidget)
    }

    private val overlayGroupC = combine(
        isHiddenAppsOpen,
        isHiddenAppsUnlocked,
        appContextMenu,
        combine(renameTarget, iconPickerTarget, swipeUpPickerTarget) { r, i, s -> Triple(r, i, s) },
        combine(
            combine(isInitializing, currentPageIndex) { l, p -> l to p },
            combine(showUnlockDesktopPrompt, isSetupFlowOpen) { lockPrompt, setupOpen -> lockPrompt to setupOpen }
        ) { lp, flags -> GroupCFlags(lp.first, lp.second, flags.first, flags.second) }
    ) { hiddenOpen, hiddenUnlocked, ctxMenu, ris, flags ->
        GroupC(
            isHiddenAppsOpen = hiddenOpen,
            isHiddenAppsUnlocked = hiddenUnlocked,
            appContextMenu = ctxMenu,
            renameTarget = ris.first,
            iconPickerTarget = ris.second,
            swipeUpPickerTarget = ris.third,
            isLoading = flags.isLoading,
            pageIdx = flags.pageIdx,
            showUnlockDesktopPrompt = flags.showUnlockDesktopPrompt,
            isSetupFlowOpen = flags.isSetupFlowOpen
        )
    }

    private val phase4Bundle = combine(
        iconPacks,
        repository.notificationCounts,
        isNotificationAccessGranted
    ) { packs, counts, granted ->
        Phase4Bundle(packs, counts, granted)
    }

    private val phase5Bundle = combine(
        isContactsPermissionGranted,
        isFlashlightOn,
        repository.dashboardData,
        deviceStatus,
        combine(shortcutMatches, contactMatches) { s, c -> s to c }
    ) { contactsGranted, flashOn, dashboard, status, sc ->
        Phase5Bundle(contactsGranted, flashOn, dashboard, status, sc.first, sc.second)
    }

    private val phase6Bundle = combine(
        repository.aiConfig,
        aiResponseState,
        isOrganizingNotes,
        notesAiResult
    ) { aiCfg, aiResp, organizing, notesRes ->
        Phase6Bundle(aiCfg, aiResp, organizing, notesRes)
    }

    private val dataBundle = combine(
        repository.layout,
        repository.settings,
        repository.enrichedApps,
        repository.drawerTabs,
        repository.profileStatus
    ) { layout, settings, apps, tabs, profile ->
        DataBundle(layout, settings, apps, tabs, profile)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        dataBundle,
        combine(phase4Bundle, phase5Bundle, phase6Bundle) { p4, p5, p6 -> Triple(p4, p5, p6) },
        overlayGroupA,
        overlayGroupB,
        overlayGroupC
    ) { data, p456, a, b, c ->
        val p4 = p456.first
        val p5 = p456.second
        val p6 = p456.third
        val trimmed = a.query.trim()
        val aiPrefixPrompt = OfflineIntentParser.extractAiPrefixPrompt(a.query)
        val isAiPrefix = aiPrefixPrompt != null
        val effectivePrompt = aiPrefixPrompt ?: trimmed
        val offlineIntent = if (effectivePrompt.isEmpty()) {
            null
        } else {
            OfflineIntentParser.parse(effectivePrompt, data.apps)
        }
        val appMatches = if (trimmed.isEmpty() || isAiPrefix) {
            emptyList()
        } else {
            data.apps
                .filter { !it.isHidden }
                .filter { app ->
                    app.displayLabel.contains(trimmed, ignoreCase = true) ||
                        app.label.contains(trimmed, ignoreCase = true) ||
                        app.packageName.contains(trimmed, ignoreCase = true)
                }.sortedBy { app ->
                    if (app.displayLabel.startsWith(trimmed, ignoreCase = true)) 0 else 1
                }
        }
        val allFolders = buildList {
            data.layout.pageItems.values.forEach { items ->
                addAll(items.filterIsInstance<HomeItem.Folder>())
            }
            addAll(data.layout.dockItems.filterIsInstance<HomeItem.Folder>())
        }.distinctBy { it.id }

        val pinnedFolders = if (isAiPrefix) {
            emptyList()
        } else {
            allFolders.filter { it.isPinnedInSearch }
        }
        val pinnedApps = if (isAiPrefix) {
            emptyList()
        } else {
            data.apps.filter { !it.isHidden && it.isFavorite }.take(6)
        }

        val folderMatches = if (trimmed.isEmpty() || isAiPrefix) {
            emptyList()
        } else {
            allFolders
                .filter { it.title.contains(trimmed, ignoreCase = true) }
                .sortedBy { if (it.title.startsWith(trimmed, ignoreCase = true)) 0 else 1 }
        }
        val mathResult = if (trimmed.isEmpty() || isAiPrefix) null else MathExpressionEvaluator.evaluate(trimmed)
        val commandMatches = if (trimmed.isEmpty() || isAiPrefix) {
            emptyList()
        } else {
            SystemCommandHelper.matchCommands(trimmed, p5.isFlashlightOn)
        }
        val universalSearch = UniversalSearchState(
            query = a.query,
            mathResult = mathResult,
            offlineIntent = offlineIntent,
            commands = commandMatches,
            pinnedFolders = pinnedFolders,
            pinnedApps = pinnedApps,
            apps = appMatches,
            shortcuts = if (!isAiPrefix && trimmed.length >= 2) p5.shortcutMatches else emptyList(),
            folders = folderMatches,
            contacts = if (!isAiPrefix && trimmed.length >= 2 && p5.isContactsPermissionGranted) p5.contactMatches else emptyList(),
            isAiPrefixQuery = isAiPrefix,
            strippedAiPrompt = effectivePrompt
        )
        val safePageIdx = if (data.layout.pages.isEmpty()) 0 else c.pageIdx.coerceIn(0, data.layout.pages.lastIndex)
        val validActiveWidgetId = b.activeWidgetId?.takeIf { id ->
            data.layout.pageItems.values.any { list -> list.any { it is HomeItem.Widget && it.id == id } }
        }
        LauncherUiState(
            isLoading = c.isLoading,
            pages = data.layout.pages,
            pageItems = data.layout.pageItems,
            dockItems = data.layout.dockItems,
            installedApps = data.apps,
            iconPacks = p4.iconPacks,
            notificationCounts = p4.notificationCounts,
            isNotificationAccessGranted = p4.isNotificationAccessGranted,
            drawerTabs = data.tabs,
            profileStatus = data.profile,
            settings = data.settings,
            searchQuery = a.query,
            searchResults = appMatches,
            universalSearch = universalSearch,
            isContactsPermissionGranted = p5.isContactsPermissionGranted,
            isFlashlightOn = p5.isFlashlightOn,
            dashboardData = p5.dashboardData,
            deviceStatus = p5.deviceStatus,
            aiConfig = p6.aiConfig,
            aiResponseState = p6.aiResponseState,
            isOrganizingNotes = p6.isOrganizingNotes,
            notesAiResult = p6.notesAiResult,
            searchFocusSignal = a.focusSignal,
            openFolderId = a.folderId,
            isAppDrawerOpen = a.isDrawerOpen,
            isSettingsOpen = a.isSettingsOpen,
            isPageManagerOpen = b.isPageManagerOpen,
            isWidgetPickerOpen = b.isWidgetPickerOpen,
            isHiddenAppsOpen = c.isHiddenAppsOpen,
            isHiddenAppsUnlocked = c.isHiddenAppsUnlocked,
            showUnlockDesktopPrompt = c.showUnlockDesktopPrompt,
            widgetPickerTarget = b.widgetPickerTarget,
            emptySpaceMenu = b.emptySpaceMenu,
            appContextMenu = c.appContextMenu,
            renameTarget = c.renameTarget,
            iconPickerTarget = c.iconPickerTarget,
            swipeUpPickerTarget = c.swipeUpPickerTarget,
            isSetupFlowOpen = c.isSetupFlowOpen,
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
            try {
                repository.initializeAndSeedIfNeeded()
                iconPacks.value = repository.getInstalledIconPacks()
            } catch (e: Exception) {
                Log.e("LauncherViewModel", "Failed to initialize launcher data", e)
            } finally {
                isInitializing.value = false
            }
        }
        viewModelScope.launch {
            appRepository.removedPackages.collect { removedPkg ->
                repository.handlePackageRemoved(removedPkg)
                iconPacks.value = repository.getInstalledIconPacks()
            }
        }
        viewModelScope.launch {
            combine(isInitializing, repository.settings) { loading, settings ->
                loading to settings.onboardingCompleted
            }.collect { (loading, completed) ->
                if (!loading && !completed && !hasAutoOpenedSetup) {
                    hasAutoOpenedSetup = true
                    isSetupFlowOpen.value = true
                }
            }
        }
    }

    override fun onCleared() {
        appRepository.unregisterPackageReceiver()
        super.onCleared()
    }

    fun updateNotificationAccessStatus(granted: Boolean) {
        isNotificationAccessGranted.value = granted
    }

    fun updateContactsPermissionStatus(granted: Boolean) {
        isContactsPermissionGranted.value = granted
        if (!granted) {
            contactMatches.value = emptyList()
        }
    }

    fun updateFlashlightState(isOn: Boolean) {
        isFlashlightOn.value = isOn
    }

    fun updateDeviceStatus(status: DeviceStatus) {
        deviceStatus.value = status
    }

    fun updateContactSearchResults(query: String, results: List<ContactMatch>) {
        if (searchQuery.value.trim() == query.trim()) {
            contactMatches.value = results
        }
    }

    fun refreshIconPacks() {
        viewModelScope.launch {
            iconPacks.value = repository.getInstalledIconPacks()
        }
    }

    fun onHomePressed() {
        searchQuery.value = ""
        aiJob?.cancel()
        aiResponseState.value = AiResponseState.Idle
        shortcutMatches.value = emptyList()
        contactMatches.value = emptyList()
        openFolderId.value = null
        isAppDrawerOpen.value = false
        isSettingsOpen.value = false
        isPageManagerOpen.value = false
        isWidgetPickerOpen.value = false
        isHiddenAppsOpen.value = false
        isHiddenAppsUnlocked.value = false
        showUnlockDesktopPrompt.value = false
        widgetPickerTarget.value = null
        emptySpaceMenu.value = null
        appContextMenu.value = null
        renameTarget.value = null
        iconPickerTarget.value = null
        swipeUpPickerTarget.value = null
        activeWidgetId.value = null
        currentPageIndex.value = 0
    }

    fun promptUnlockDesktop() {
        showUnlockDesktopPrompt.value = true
    }

    fun dismissUnlockDesktopPrompt() {
        showUnlockDesktopPrompt.value = false
    }

    fun unlockDesktop() {
        showUnlockDesktopPrompt.value = false
        viewModelScope.launch {
            repository.setDesktopLocked(false)
        }
    }

    fun setCurrentPageIndex(index: Int) {
        currentPageIndex.value = index
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
        shortcutSearchJob?.cancel()
        // Cancel stale in-flight AI request if user edits/clears query
        val currentAi = aiResponseState.value
        val prompt = OfflineIntentParser.extractAiPrefixPrompt(query) ?: query.trim()
        if (query.isBlank() || (currentAi is AiResponseState.Loading && currentAi.query != prompt)) {
            aiJob?.cancel()
            aiResponseState.value = AiResponseState.Idle
        }
        val trimmed = query.trim()
        if (trimmed.length < 2 || OfflineIntentParser.extractAiPrefixPrompt(query) != null) {
            shortcutMatches.value = emptyList()
            contactMatches.value = emptyList()
            return
        }
        val appsSnapshot = uiState.value.installedApps
        shortcutSearchJob = viewModelScope.launch {
            delay(120L)
            val found = repository.searchShortcuts(appsSnapshot, trimmed)
            if (searchQuery.value.trim() == trimmed) {
                shortcutMatches.value = found
            }
        }
    }

    fun clearSearch() {
        searchQuery.value = ""
        aiJob?.cancel()
        aiResponseState.value = AiResponseState.Idle
        shortcutSearchJob?.cancel()
        shortcutMatches.value = emptyList()
        contactMatches.value = emptyList()
    }

    fun askAi(rawQuery: String) {
        val prompt = (OfflineIntentParser.extractAiPrefixPrompt(rawQuery) ?: rawQuery).trim()
        if (prompt.isEmpty()) return
        aiJob?.cancel()
        aiResponseState.value = AiResponseState.Loading(prompt)
        aiJob = viewModelScope.launch {
            when (val result = repository.askAi(prompt)) {
                is AiCallResult.Success -> {
                    aiResponseState.value = AiResponseState.Success(
                        query = prompt,
                        answer = result.data,
                        isOfflineIntent = false
                    )
                }
                is AiCallResult.Error -> {
                    aiResponseState.value = AiResponseState.Error(
                        query = prompt,
                        errorKind = result.kind,
                        httpCode = result.httpCode
                    )
                }
            }
        }
    }

    fun dismissAiResponse() {
        aiJob?.cancel()
        aiResponseState.value = AiResponseState.Idle
    }

    fun requestSearchFocus() {
        searchFocusSignal.value += 1
    }

    fun updateDashboardNote(note: String) {
        noteSaveJob?.cancel()
        noteSaveJob = viewModelScope.launch {
            delay(250L)
            repository.saveDashboardNote(note)
        }
    }

    fun addDashboardChecklistItem(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val next = uiState.value.dashboardData.checklist + QuickChecklistItem(
            id = UUID.randomUUID().toString(),
            text = trimmed,
            checked = false
        )
        viewModelScope.launch { repository.saveDashboardChecklist(next) }
    }

    fun toggleDashboardChecklistItem(id: String) {
        val next = uiState.value.dashboardData.checklist.map { item ->
            if (item.id == id) item.copy(checked = !item.checked) else item
        }
        viewModelScope.launch { repository.saveDashboardChecklist(next) }
    }

    fun deleteDashboardChecklistItem(id: String) {
        val next = uiState.value.dashboardData.checklist.filterNot { it.id == id }
        viewModelScope.launch { repository.saveDashboardChecklist(next) }
    }

    fun organizeNotesIntoChecklist(rawNotes: String) {
        if (isOrganizingNotes.value) return
        val trimmed = rawNotes.trim()
        if (trimmed.isEmpty()) {
            notesAiResult.value = AiNotesResult.Error(AiErrorKind.EMPTY_NOTES)
            return
        }
        organizeNotesJob?.cancel()
        isOrganizingNotes.value = true
        notesAiResult.value = AiNotesResult.Idle
        organizeNotesJob = viewModelScope.launch {
            try {
                when (val result = repository.organizeNotesIntoChecklist(trimmed)) {
                    is AiCallResult.Success -> {
                        val existingTexts = uiState.value.dashboardData.checklist
                            .map { it.text.trim().lowercase() }
                            .toSet()
                        val newItems = result.data
                            .filter { it.trim().lowercase() !in existingTexts }
                            .map { text ->
                                QuickChecklistItem(
                                    id = UUID.randomUUID().toString(),
                                    text = text,
                                    checked = false
                                )
                            }
                        if (newItems.isNotEmpty()) {
                            repository.saveDashboardChecklist(uiState.value.dashboardData.checklist + newItems)
                        }
                        notesAiResult.value = AiNotesResult.Success(addedCount = newItems.size)
                    }
                    is AiCallResult.Error -> {
                        notesAiResult.value = AiNotesResult.Error(result.kind, result.httpCode)
                    }
                }
            } finally {
                isOrganizingNotes.value = false
            }
        }
    }

    fun clearNotesAiResult() {
        notesAiResult.value = AiNotesResult.Idle
    }

    fun launchTopSearchMatch(): Boolean {
        val top = uiState.value.searchResults.firstOrNull() ?: return false
        val launched = repository.launchApp(top)
        if (launched) {
            viewModelScope.launch { repository.recordAppLaunch(top.componentKey) }
            searchQuery.value = ""
        }
        return launched
    }

    fun launchApp(app: AppInfo) {
        val launched = repository.launchApp(app)
        if (launched) {
            viewModelScope.launch { repository.recordAppLaunch(app.componentKey) }
        }
        if (searchQuery.value.isNotEmpty()) {
            searchQuery.value = ""
        }
    }

    fun launchSwipeUpShortcut(sourceApp: AppInfo) {
        val targetKey = sourceApp.swipeUpComponentKey ?: return
        val targetApp = uiState.value.installedApps.firstOrNull { it.componentKey == targetKey } ?: return
        launchApp(targetApp)
    }

    fun openSwipeUpPicker(app: AppInfo) {
        appContextMenu.value = null
        swipeUpPickerTarget.value = app
    }

    fun dismissSwipeUpPicker() {
        swipeUpPickerTarget.value = null
    }

    fun saveSwipeUpTarget(app: AppInfo, targetComponentKey: String?) {
        viewModelScope.launch {
            repository.setSwipeUpTarget(app.componentKey, targetComponentKey)
            swipeUpPickerTarget.value = null
        }
    }

    fun openSetupFlow() {
        isSettingsOpen.value = false
        isSetupFlowOpen.value = true
    }

    fun completeSetupFlow() {
        hasAutoOpenedSetup = true
        isSetupFlowOpen.value = false
        viewModelScope.launch {
            repository.setOnboardingCompleted(true)
        }
    }

    fun openAppDetails(app: AppInfo) {
        repository.openAppDetails(app)
    }

    suspend fun getShortcuts(app: AppInfo): List<AppShortcutInfo> = repository.getShortcuts(app)

    fun startShortcut(shortcut: AppShortcutInfo) {
        repository.startShortcut(shortcut)
        appContextMenu.value = null
    }

    fun setWorkProfilePaused(paused: Boolean): Boolean = repository.setWorkProfilePaused(paused)
    fun setPrivateSpaceLocked(locked: Boolean): Boolean = repository.setPrivateSpaceLocked(locked)

    fun openAppContextMenu(
        app: AppInfo,
        origin: AppContextOrigin,
        homeItem: HomeItem? = null,
        folderId: Long? = null
    ) {
        activeWidgetId.value = null
        appContextMenu.value = AppContextMenuState(app, origin, homeItem, folderId)
    }

    fun dismissAppContextMenu() {
        appContextMenu.value = null
    }

    fun openRenameDialog(app: AppInfo) {
        appContextMenu.value = null
        renameTarget.value = app
    }

    fun dismissRenameDialog() {
        renameTarget.value = null
    }

    fun saveCustomLabel(app: AppInfo, newLabel: String?) {
        viewModelScope.launch {
            repository.setCustomLabel(app.componentKey, newLabel)
            renameTarget.value = null
        }
    }

    fun openIconPicker(app: AppInfo) {
        appContextMenu.value = null
        refreshIconPacks()
        iconPickerTarget.value = app
    }

    fun dismissIconPicker() {
        iconPickerTarget.value = null
    }

    suspend fun getIconPackEntries(packPkg: String): List<IconPackEntry> =
        repository.getIconPackEntries(packPkg)

    suspend fun loadIconPackPreview(packPkg: String, drawableName: String): ImageBitmap? =
        repository.loadIconPackPreview(packPkg, drawableName)

    fun saveCustomIcon(app: AppInfo, packPkg: String?, drawableName: String?) {
        viewModelScope.launch {
            repository.setCustomIcon(app.componentKey, packPkg, drawableName)
            iconPickerTarget.value = null
        }
    }

    fun applyGlobalIconPack(packageName: String?) {
        viewModelScope.launch {
            repository.applyGlobalIconPack(packageName)
        }
    }

    fun exportBackup(uri: Uri, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            onComplete(repository.exportBackup(uri))
        }
    }

    fun importBackup(uri: Uri, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.importBackup(uri)
            if (ok) {
                openFolderId.value = null
                activeWidgetId.value = null
                currentPageIndex.value = 0
                iconPacks.value = repository.getInstalledIconPacks()
            }
            onComplete(ok)
        }
    }

    fun toggleFavorite(app: AppInfo) {
        viewModelScope.launch {
            repository.setFavorite(app.componentKey, !app.isFavorite)
            appContextMenu.value = null
        }
    }

    fun setAppHidden(app: AppInfo, hidden: Boolean) {
        viewModelScope.launch {
            repository.setHidden(app.componentKey, hidden)
            appContextMenu.value = null
        }
    }

    fun createDrawerTab(title: String) {
        viewModelScope.launch { repository.createDrawerTab(title) }
    }

    fun renameDrawerTab(tabId: Long, title: String) {
        viewModelScope.launch { repository.renameDrawerTab(tabId, title) }
    }

    fun deleteDrawerTab(tabId: Long) {
        viewModelScope.launch { repository.deleteDrawerTab(tabId) }
    }

    fun toggleAppInDrawerTab(tabId: Long, componentKey: String) {
        viewModelScope.launch { repository.toggleAppInDrawerTab(tabId, componentKey) }
    }

    fun bulkAddAppsToHome(apps: List<AppInfo>) {
        if (apps.isEmpty()) return
        if (uiState.value.settings.desktopLocked) {
            promptUnlockDesktop()
            return
        }
        viewModelScope.launch {
            val currentPageId = uiState.value.pages.getOrNull(uiState.value.currentPageIndex)?.id
            repository.bulkAddAppsToHome(apps, currentPageId)
        }
    }

    fun bulkAddAppsToTab(tabId: Long, apps: List<AppInfo>) {
        if (apps.isEmpty()) return
        viewModelScope.launch {
            repository.bulkAddAppsToTab(tabId, apps.map { it.componentKey })
        }
    }

    fun bulkHideApps(apps: List<AppInfo>) {
        if (apps.isEmpty()) return
        viewModelScope.launch {
            repository.bulkHideApps(apps.map { it.componentKey }, isHidden = true)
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
        if (!open) {
            isHiddenAppsOpen.value = false
            isHiddenAppsUnlocked.value = false
        }
    }

    fun openHiddenApps(unlocked: Boolean) {
        isHiddenAppsUnlocked.value = unlocked
        isHiddenAppsOpen.value = true
    }

    fun markHiddenAppsUnlocked() {
        isHiddenAppsUnlocked.value = true
    }

    fun closeHiddenApps() {
        isHiddenAppsOpen.value = false
        isHiddenAppsUnlocked.value = false
    }

    fun setSettingsOpen(open: Boolean) {
        if (open) {
            activeWidgetId.value = null
            refreshIconPacks()
        }
        isSettingsOpen.value = open
    }

    fun setPageManagerOpen(open: Boolean) {
        if (open) activeWidgetId.value = null
        isPageManagerOpen.value = open
    }

    fun openEmptySpaceMenu(pageId: Long, cellIndex: Int) {
        if (uiState.value.settings.desktopLocked) {
            promptUnlockDesktop()
            return
        }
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
        if (widgetId != null && uiState.value.settings.desktopLocked) {
            promptUnlockDesktop()
            return
        }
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
            val targetIdx = uiState.value.pages.indexOfFirst { it.id == placement.pageId }
            if (targetIdx >= 0) currentPageIndex.value = targetIdx
        }
    }

    fun resizeWidget(
        widget: HomeItem.Widget,
        newCellIndex: Int,
        newSpanX: Int,
        newSpanY: Int,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        if (uiState.value.settings.desktopLocked) {
            promptUnlockDesktop()
            onComplete?.invoke(false)
            return
        }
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
        if (uiState.value.settings.desktopLocked) {
            promptUnlockDesktop()
            return
        }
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
        viewModelScope.launch { repository.renameFolder(folderId, title) }
    }

    fun updateFolderAppearance(
        folderId: Long,
        style: FolderStyle,
        tint: FolderTint,
        isCoverMode: Boolean,
        isPinnedInSearch: Boolean
    ) {
        viewModelScope.launch {
            repository.updateFolderAppearance(
                folderId = folderId,
                style = style,
                tint = tint,
                isCoverMode = isCoverMode,
                isPinnedInSearch = isPinnedInSearch
            )
        }
    }

    fun reorderFolderItems(folderId: Long, orderedComponentKeys: List<String>) {
        viewModelScope.launch {
            repository.reorderFolderItems(folderId, orderedComponentKeys)
        }
    }

    fun dissolveFolder(folderId: Long) {
        if (uiState.value.settings.desktopLocked) {
            promptUnlockDesktop()
            return
        }
        viewModelScope.launch {
            openFolderId.value = null
            repository.dissolveFolder(folderId)
        }
    }

    fun moveAppOutOfFolderToHome(folderId: Long, app: AppInfo) {
        if (uiState.value.settings.desktopLocked) {
            promptUnlockDesktop()
            return
        }
        viewModelScope.launch {
            val folderSize = uiState.value.openFolder?.apps?.size ?: 0
            if (folderSize <= 2) openFolderId.value = null
            repository.moveAppFromFolderToFirstFreeHomeCell(folderId, app)
        }
    }

    fun handleDrop(source: DragSource, target: DropTarget, defaultFolderTitle: String) {
        if (uiState.value.settings.desktopLocked) {
            promptUnlockDesktop()
            return
        }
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
                    ) return@launch

                    if (existingTarget == null) {
                        repository.moveItem(srcItem, targetIsDock, targetPageId, targetCellIndex)
                    } else if (srcItem is HomeItem.App && existingTarget is HomeItem.App) {
                        val createdId = repository.dropItemOnItem(srcItem, existingTarget, defaultFolderTitle)
                        if (createdId != null) openFolderId.value = createdId
                    } else if (srcItem is HomeItem.App && existingTarget is HomeItem.Folder) {
                        repository.dropItemOnItem(srcItem, existingTarget, defaultFolderTitle)
                    } else {
                        repository.moveItem(srcItem, targetIsDock, targetPageId, targetCellIndex)
                    }
                }
                is DragSource.FolderMember -> {
                    repository.moveAppOutOfFolder(source.folderId, source.app, targetIsDock, targetPageId, targetCellIndex)
                    openFolderId.value = null
                }
            }
        }
    }

    // Settings
    fun toggleDarkMode() = viewModelScope.launch {
        val next = when (uiState.value.settings.themeMode) {
            ThemeMode.DARK_GRAY -> ThemeMode.AMOLED
            ThemeMode.AMOLED -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK_GRAY
            ThemeMode.FOLLOW_SYSTEM -> ThemeMode.LIGHT
        }
        repository.setThemeMode(next)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setAccentStyle(accent: AccentStyle) = viewModelScope.launch { repository.setAccentStyle(accent) }
    fun setBlurEnabled(enabled: Boolean) = viewModelScope.launch { repository.setBlurEnabled(enabled) }
    fun setGlassOpacity(opacity: Float) = viewModelScope.launch { repository.setGlassOpacity(opacity) }
    fun setDesktopLocked(locked: Boolean) = viewModelScope.launch {
        if (locked) activeWidgetId.value = null
        repository.setDesktopLocked(locked)
    }
    fun setColumns(columns: Int) = viewModelScope.launch { repository.setColumns(columns) }
    fun setRows(rows: Int) = viewModelScope.launch { repository.setRows(rows) }
    fun setDrawerColumns(columns: Int) = viewModelScope.launch { repository.setDrawerColumns(columns) }
    fun setDockSize(size: Int) = viewModelScope.launch { repository.setDockSize(size) }
    fun setDockPages(pages: Int) = viewModelScope.launch { repository.setDockPages(pages) }
    fun setShowLabels(show: Boolean) = viewModelScope.launch { repository.setShowLabels(show) }
    fun setIconScale(scale: Float) = viewModelScope.launch { repository.setIconScale(scale) }
    fun setIconShape(shape: IconShapeStyle) = viewModelScope.launch { repository.setIconShape(shape) }
    fun setFontScale(scale: Float) = viewModelScope.launch { repository.setFontScale(scale) }
    fun setClock24h(is24h: Boolean) = viewModelScope.launch { repository.setClock24h(is24h) }
    fun setWallpaper(style: WallpaperStyle) = viewModelScope.launch { repository.setWallpaper(style) }
    fun saveCustomWallpaper(path: String) = viewModelScope.launch {
        repository.setCustomWallpaper(path, System.currentTimeMillis())
        repository.setWallpaper(WallpaperStyle.CUSTOM)
    }
    fun clearCustomWallpaper() = viewModelScope.launch {
        repository.setCustomWallpaper(null, System.currentTimeMillis())
        if (uiState.value.settings.wallpaper == WallpaperStyle.CUSTOM) {
            repository.setWallpaper(WallpaperStyle.OBSIDIAN)
        }
    }
    fun setSearchBarPosition(position: SearchBarPosition) =
        viewModelScope.launch { repository.setSearchBarPosition(position) }
    fun setWebSearchEngine(engine: WebSearchEngine) =
        viewModelScope.launch { repository.setWebSearchEngine(engine) }
    fun setPageTransitionStyle(style: PageTransitionStyle) =
        viewModelScope.launch { repository.setPageTransitionStyle(style) }
    fun setDrawerSortOrder(order: DrawerSortOrder) =
        viewModelScope.launch { repository.setDrawerSortOrder(order) }
    fun setShowDrawerRecents(show: Boolean) =
        viewModelScope.launch { repository.setShowDrawerRecents(show) }
    fun setCompactMode(enabled: Boolean) =
        viewModelScope.launch { repository.setCompactMode(enabled) }
    fun setBadgeStyle(style: BadgeStyle) = viewModelScope.launch { repository.setBadgeStyle(style) }
    fun setAutoFocusDrawerSearch(enabled: Boolean) = viewModelScope.launch { repository.setAutoFocusDrawerSearch(enabled) }
    fun setHiddenAppsBiometricLock(enabled: Boolean) = viewModelScope.launch { repository.setHiddenAppsBiometricLock(enabled) }
    fun setDashboardEnabled(enabled: Boolean) = viewModelScope.launch { repository.setDashboardEnabled(enabled) }
    fun setSwipeUpAction(action: GestureAction) = viewModelScope.launch { repository.setSwipeUpAction(action) }
    fun setSwipeDownAction(action: GestureAction) = viewModelScope.launch { repository.setSwipeDownAction(action) }
    fun setDoubleTapAction(action: GestureAction) = viewModelScope.launch { repository.setDoubleTapAction(action) }

    // Phase 6: AI Assistant Configuration
    fun setAiProvider(provider: AiProviderType) = viewModelScope.launch {
        repository.setAiProvider(provider)
        notesAiResult.value = AiNotesResult.Idle
    }
    fun setAiGeminiModel(model: String) = viewModelScope.launch { repository.setAiGeminiModel(model) }
    fun setAiOpenAiConfig(baseUrl: String, model: String) =
        viewModelScope.launch { repository.setAiOpenAiConfig(baseUrl, model) }
    fun saveGeminiKey(key: String) = repository.saveGeminiKey(key)
    fun clearGeminiKey() = repository.clearGeminiKey()
    fun saveOpenAiKey(key: String) = repository.saveOpenAiKey(key)
    fun clearOpenAiKey() = repository.clearOpenAiKey()

    fun resetLayout() {
        viewModelScope.launch {
            openFolderId.value = null
            activeWidgetId.value = null
            currentPageIndex.value = 0
            repository.resetLayout()
        }
    }

    private data class Phase4Bundle(
        val iconPacks: List<IconPackInfo>,
        val notificationCounts: Map<String, Int>,
        val isNotificationAccessGranted: Boolean
    )

    private data class Phase5Bundle(
        val isContactsPermissionGranted: Boolean,
        val isFlashlightOn: Boolean,
        val dashboardData: DashboardData,
        val deviceStatus: DeviceStatus,
        val shortcutMatches: List<AppShortcutMatch>,
        val contactMatches: List<ContactMatch>
    )

    private data class Phase6Bundle(
        val aiConfig: AiConfig,
        val aiResponseState: AiResponseState,
        val isOrganizingNotes: Boolean,
        val notesAiResult: AiNotesResult
    )

    private data class DataBundle(
        val layout: LauncherLayoutSnapshot,
        val settings: LauncherSettings,
        val apps: List<AppInfo>,
        val tabs: List<DrawerTab>,
        val profile: ProfileStatus
    )

    private data class GroupA(
        val query: String,
        val focusSignal: Int,
        val folderId: Long?,
        val isDrawerOpen: Boolean,
        val isSettingsOpen: Boolean
    )

    private data class GroupB(
        val isPageManagerOpen: Boolean,
        val isWidgetPickerOpen: Boolean,
        val widgetPickerTarget: EmptySpaceMenuState?,
        val emptySpaceMenu: EmptySpaceMenuState?,
        val activeWidgetId: Long?
    )

    private data class GroupCFlags(
        val isLoading: Boolean,
        val pageIdx: Int,
        val showUnlockDesktopPrompt: Boolean,
        val isSetupFlowOpen: Boolean
    )

    private data class GroupC(
        val isHiddenAppsOpen: Boolean,
        val isHiddenAppsUnlocked: Boolean,
        val appContextMenu: AppContextMenuState?,
        val renameTarget: AppInfo?,
        val iconPickerTarget: AppInfo?,
        val swipeUpPickerTarget: AppInfo?,
        val isLoading: Boolean,
        val pageIdx: Int,
        val showUnlockDesktopPrompt: Boolean,
        val isSetupFlowOpen: Boolean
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
