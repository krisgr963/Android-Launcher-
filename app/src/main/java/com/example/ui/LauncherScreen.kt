package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AppContextOrigin
import com.example.model.DropTarget
import com.example.model.GestureAction
import com.example.model.LauncherUiState
import com.example.model.OfflineIntentMatch
import com.example.model.OfflineIntentType
import com.example.model.PageTransitionStyle
import com.example.model.PendingWidgetSelection
import com.example.model.SearchBarPosition
import com.example.model.SystemCommandType
import com.example.model.ThemeMode
import com.example.model.WallpaperStyle
import com.example.ui.components.AppContextMenuDialog
import com.example.ui.components.DashboardPage
import com.example.ui.components.DockBar
import com.example.ui.components.DragController
import com.example.ui.components.DragFloatingOverlay
import com.example.ui.components.EmptySpaceMenuDialog
import com.example.ui.components.FolderOverlay
import com.example.ui.components.FullAppDrawer
import com.example.ui.components.HiddenAppsSheet
import com.example.ui.components.HomePageGrid
import com.example.ui.components.IconPickerDialog
import com.example.ui.components.PageControlsBar
import com.example.ui.components.PageManagerDialog
import com.example.ui.components.QuickSearchBarPill
import com.example.ui.components.RenameAppDialog
import com.example.ui.components.SearchResultsAndAiOverlay
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SetupOnboardingOverlay
import com.example.ui.components.SwipeUpPickerDialog
import com.example.ui.components.TopHeaderAndSearch
import com.example.ui.components.WidgetPickerSheet
import com.example.ui.theme.resolveIsDarkTheme
import com.example.ui.viewmodel.LauncherViewModel
import com.example.util.ContactsSearchHelper
import com.example.util.DeviceStatusHelper
import com.example.util.LauncherIntents
import com.example.util.SystemCommandHelper
import com.example.util.SystemGestures
import com.example.util.WidgetHostManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

private enum class SearchBarAnchor {
    TOP, BOTTOM
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    uiState: LauncherUiState,
    icons: Map<String, ImageBitmap>,
    widgetHostManager: WidgetHostManager,
    onRequestPlaceWidget: (PendingWidgetSelection) -> Unit,
    onRequestBiometricUnlock: ((Boolean) -> Unit) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onClearCustomWallpaper: () -> Unit,
    viewModel: LauncherViewModel
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val dragController = remember { DragController() }
    val defaultFolderTitle = stringResource(R.string.folder_default_name)
    val flashlightUnavailableMsg = stringResource(R.string.cmd_flashlight_unavailable)
    val aiAnswerCopiedMsg = stringResource(R.string.ai_answer_copied)

    val hasDashboard = uiState.settings.dashboardEnabled
    val dashboardOffset = if (hasDashboard) 1 else 0
    val homePageCount = uiState.pages.size.coerceAtLeast(1)
    val totalPagerCount = dashboardOffset + homePageCount
    val pagerState = rememberPagerState(
        initialPage = (dashboardOffset + uiState.currentPageIndex.coerceIn(0, homePageCount - 1))
            .coerceIn(0, totalPagerCount - 1),
        pageCount = { totalPagerCount }
    )
    val isShowingDashboard = hasDashboard && pagerState.currentPage == 0

    // Async contacts search (only when READ_CONTACTS permission is granted)
    LaunchedEffect(uiState.searchQuery, uiState.isContactsPermissionGranted) {
        val trimmed = uiState.searchQuery.trim()
        if (!uiState.isContactsPermissionGranted || trimmed.length < 2) {
            viewModel.updateContactSearchResults(trimmed, emptyList())
            return@LaunchedEffect
        }
        delay(120L)
        val matches = ContactsSearchHelper.searchContacts(context, trimmed)
        viewModel.updateContactSearchResults(trimmed, matches)
    }

    // Refresh real battery, storage, and Wi-Fi telemetry when Dashboard is opened
    LaunchedEffect(isShowingDashboard) {
        if (isShowingDashboard) {
            viewModel.updateDeviceStatus(DeviceStatusHelper.read(context))
        }
    }

    val executeSystemCommand: (SystemCommandType) -> Unit = { type ->
        when (type) {
            SystemCommandType.WIFI -> LauncherIntents.openWifiSettings(context)
            SystemCommandType.BLUETOOTH -> LauncherIntents.openBluetoothSettings(context)
            SystemCommandType.FLASHLIGHT -> {
                val toggled = SystemCommandHelper.toggleFlashlight(context, uiState.isFlashlightOn)
                if (toggled != null) {
                    viewModel.updateFlashlightState(toggled)
                } else {
                    Toast.makeText(
                        context,
                        flashlightUnavailableMsg,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            SystemCommandType.SETTINGS -> LauncherIntents.openDeviceSettings(context)
            SystemCommandType.BATTERY -> LauncherIntents.openBatterySettings(context)
            SystemCommandType.ALARM -> LauncherIntents.openClockApp(context)
        }
    }

    val executeOfflineIntent: (OfflineIntentMatch) -> Unit = { match ->
        when (match.type) {
            OfflineIntentType.FLASHLIGHT_ON -> {
                val next = SystemCommandHelper.toggleFlashlight(context, currentlyOn = false)
                if (next != null) {
                    viewModel.updateFlashlightState(next)
                } else {
                    Toast.makeText(context, flashlightUnavailableMsg, Toast.LENGTH_SHORT).show()
                }
            }
            OfflineIntentType.FLASHLIGHT_OFF -> {
                val next = SystemCommandHelper.toggleFlashlight(context, currentlyOn = true)
                if (next != null) {
                    viewModel.updateFlashlightState(next)
                } else {
                    Toast.makeText(context, flashlightUnavailableMsg, Toast.LENGTH_SHORT).show()
                }
            }
            OfflineIntentType.FLASHLIGHT_TOGGLE -> {
                val next = SystemCommandHelper.toggleFlashlight(context, uiState.isFlashlightOn)
                if (next != null) {
                    viewModel.updateFlashlightState(next)
                } else {
                    Toast.makeText(context, flashlightUnavailableMsg, Toast.LENGTH_SHORT).show()
                }
            }
            OfflineIntentType.OPEN_CAMERA -> LauncherIntents.openCameraApp(context)
            OfflineIntentType.OPEN_SETTINGS -> LauncherIntents.openDeviceSettings(context)
            OfflineIntentType.OPEN_WIFI -> LauncherIntents.openWifiSettings(context)
            OfflineIntentType.OPEN_BLUETOOTH -> LauncherIntents.openBluetoothSettings(context)
            OfflineIntentType.OPEN_BATTERY -> LauncherIntents.openBatterySettings(context)
            OfflineIntentType.OPEN_ALARM -> LauncherIntents.openClockApp(context)
            OfflineIntentType.OPEN_APP -> match.targetApp?.let { viewModel.launchApp(it) }
        }
        viewModel.clearSearch()
    }

    val runGestureAction: (GestureAction) -> Unit = { action ->
        when (action) {
            GestureAction.APP_DRAWER -> viewModel.setAppDrawerOpen(true)
            GestureAction.SEARCH -> viewModel.requestSearchFocus()
            GestureAction.NOTIFICATION_SHADE -> SystemGestures.expandNotificationShade(context)
            GestureAction.LOCK_SCREEN -> SystemGestures.tryLockScreen(context)
            GestureAction.NONE -> Unit
        }
    }

    val openHiddenAppsWithAuth: () -> Unit = {
        if (uiState.settings.hiddenAppsBiometricLock && !uiState.isHiddenAppsUnlocked) {
            viewModel.openHiddenApps(unlocked = false)
            onRequestBiometricUnlock { unlocked ->
                if (unlocked) viewModel.markHiddenAppsUnlocked()
            }
        } else {
            viewModel.openHiddenApps(unlocked = true)
        }
    }

    LaunchedEffect(pagerState.currentPage, dashboardOffset) {
        if (pagerState.currentPage >= dashboardOffset) {
            viewModel.setCurrentPageIndex(pagerState.currentPage - dashboardOffset)
        }
    }

    LaunchedEffect(uiState.currentPageIndex, homePageCount, dashboardOffset) {
        val targetPager = (dashboardOffset + uiState.currentPageIndex.coerceIn(0, homePageCount - 1))
            .coerceIn(0, totalPagerCount - 1)
        if (!isShowingDashboard && pagerState.currentPage != targetPager && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(targetPager)
        }
    }

    var rootWidthPx by remember { mutableFloatStateOf(1080f) }
    val isDragging = dragController.activeSource != null && dragController.hasMovedPastSlop
    val edgeZone = rootWidthPx * 0.12f
    val nearLeftEdge = isDragging && dragController.pointerInRoot.x < edgeZone && pagerState.currentPage > dashboardOffset
    val nearRightEdge = isDragging && dragController.pointerInRoot.x > (rootWidthPx - edgeZone) && pagerState.currentPage < totalPagerCount - 1

    LaunchedEffect(nearLeftEdge, nearRightEdge, pagerState.currentPage, dashboardOffset) {
        if (nearLeftEdge) {
            delay(520L)
            pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(dashboardOffset))
        } else if (nearRightEdge) {
            delay(520L)
            pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(totalPagerCount - 1))
        }
    }

    val hoveredExistingItem = remember(dragController.hoveredTarget, uiState.pageItems, uiState.dockItems) {
        when (val t = dragController.hoveredTarget) {
            is DropTarget.DockSlot -> uiState.dockItems.firstOrNull { it.cellIndex == t.slotIndex }
            is DropTarget.GridCell -> uiState.pageItems[t.pageId]?.firstOrNull { it.cellIndex == t.cellIndex }
            null -> null
        }
    }

    val isDark = resolveIsDarkTheme(uiState.settings.themeMode)
    val isAmoled = uiState.settings.themeMode == ThemeMode.AMOLED

    val gesturesEnabled = dragController.activeSource == null &&
        uiState.activeWidgetId == null &&
        !uiState.isAppDrawerOpen &&
        !uiState.isSettingsOpen &&
        !uiState.isWidgetPickerOpen &&
        !uiState.isHiddenAppsOpen &&
        !uiState.isSetupFlowOpen &&
        uiState.openFolderId == null &&
        uiState.appContextMenu == null &&
        uiState.emptySpaceMenu == null &&
        uiState.iconPickerTarget == null &&
        uiState.swipeUpPickerTarget == null &&
        !uiState.showUnlockDesktopPrompt &&
        uiState.searchQuery.isEmpty()

    val searchPos = uiState.settings.searchBarPosition
    val showTopSearch = searchPos == SearchBarPosition.TOP || searchPos == SearchBarPosition.BOTH
    val showBottomSearch = searchPos == SearchBarPosition.BOTTOM || searchPos == SearchBarPosition.BOTH
    var activeSearchAnchor by remember { mutableStateOf(SearchBarAnchor.TOP) }
    val effectiveAnchor = when (searchPos) {
        SearchBarPosition.TOP -> SearchBarAnchor.TOP
        SearchBarPosition.BOTTOM -> SearchBarAnchor.BOTTOM
        SearchBarPosition.BOTH -> activeSearchAnchor
    }
    val compactMode = uiState.settings.compactMode

    val onLaunchTopSearchMatch: () -> Unit = {
        val uSearch = uiState.universalSearch
        when {
            uSearch.isAiPrefixQuery && uSearch.offlineIntent != null -> {
                executeOfflineIntent(uSearch.offlineIntent)
            }
            uSearch.isAiPrefixQuery && uSearch.strippedAiPrompt.isNotBlank() -> {
                viewModel.askAi(uSearch.strippedAiPrompt)
            }
            uSearch.offlineIntent != null -> {
                executeOfflineIntent(uSearch.offlineIntent)
            }
            else -> {
                val launched = viewModel.launchTopSearchMatch()
                if (!launched && uiState.searchQuery.isNotBlank()) {
                    LauncherIntents.openWebSearch(
                        context,
                        uiState.searchQuery,
                        uiState.settings.webSearchEngine
                    )
                }
            }
        }
    }

    val onCopyAiAnswer: (String) -> Unit = { answer ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("ai_answer", answer))
        Toast.makeText(context, aiAnswerCopiedMsg, Toast.LENGTH_SHORT).show()
    }

    val onCopyMathResult: (String) -> Unit = { value ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("math_result", value))
        Toast.makeText(
            context,
            resources.getString(R.string.search_math_copied, value),
            Toast.LENGTH_SHORT
        ).show()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootWidthPx = it.width.toFloat().coerceAtLeast(1f) }
    ) {
        LauncherWallpaperBackdrop(
            style = uiState.settings.wallpaper,
            customWallpaperPath = uiState.settings.customWallpaperPath,
            customWallpaperVersion = uiState.settings.customWallpaperVersion,
            darkMode = isDark,
            isAmoled = isAmoled
        )

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            var accumulatedDragY by remember { mutableFloatStateOf(0f) }
            var gestureFired by remember { mutableFloatStateOf(0f) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .pointerInput(gesturesEnabled, uiState.settings.swipeUpAction, uiState.settings.swipeDownAction) {
                        if (!gesturesEnabled) return@pointerInput
                        detectVerticalDragGestures(
                            onDragStart = {
                                accumulatedDragY = 0f
                                gestureFired = 0f
                            },
                            onVerticalDrag = { _, dragAmount ->
                                if (gestureFired > 0f) return@detectVerticalDragGestures
                                accumulatedDragY += dragAmount
                                if (accumulatedDragY <= -135f) {
                                    gestureFired = 1f
                                    runGestureAction(uiState.settings.swipeUpAction)
                                } else if (accumulatedDragY >= 135f) {
                                    gestureFired = 1f
                                    runGestureAction(uiState.settings.swipeDownAction)
                                }
                            },
                            onDragEnd = {
                                accumulatedDragY = 0f
                                gestureFired = 0f
                            },
                            onDragCancel = {
                                accumulatedDragY = 0f
                                gestureFired = 0f
                            }
                        )
                    }
            ) {
                TopHeaderAndSearch(
                    searchQuery = uiState.searchQuery,
                    searchFocusSignal = if (effectiveAnchor == SearchBarAnchor.TOP) uiState.searchFocusSignal else 0,
                    compactMode = compactMode,
                    showSearchBar = showTopSearch,
                    showAiAndResults = effectiveAnchor == SearchBarAnchor.TOP,
                    universalSearch = uiState.universalSearch,
                    aiResponseState = uiState.aiResponseState,
                    icons = icons,
                    isContactsPermissionGranted = uiState.isContactsPermissionGranted,
                    isDarkMode = isDark,
                    is24HourClock = uiState.settings.is24HourClock,
                    webSearchEngine = uiState.settings.webSearchEngine,
                    onSearchFocused = { activeSearchAnchor = SearchBarAnchor.TOP },
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onClearSearch = viewModel::clearSearch,
                    onLaunchTopMatch = onLaunchTopSearchMatch,
                    onAskAi = viewModel::askAi,
                    onCopyAiAnswer = onCopyAiAnswer,
                    onDismissAiAnswer = viewModel::dismissAiResponse,
                    onExecuteOfflineIntent = executeOfflineIntent,
                    onCopyMathResult = onCopyMathResult,
                    onExecuteCommand = executeSystemCommand,
                    onAppClick = viewModel::launchApp,
                    onShortcutClick = { sc ->
                        viewModel.startShortcut(sc)
                        viewModel.clearSearch()
                    },
                    onFolderClick = { folderId ->
                        viewModel.clearSearch()
                        viewModel.openFolder(folderId)
                    },
                    onCallContact = { contact ->
                        viewModel.clearSearch()
                        LauncherIntents.dialPhoneNumber(context, contact.phoneNumber)
                    },
                    onSmsContact = { contact ->
                        viewModel.clearSearch()
                        LauncherIntents.sendSmsMessage(context, contact.phoneNumber)
                    },
                    onRequestContactsPermission = onRequestContactsPermission,
                    onWebSearch = { q ->
                        LauncherIntents.openWebSearch(context, q, uiState.settings.webSearchEngine)
                        viewModel.clearSearch()
                    },
                    onToggleTheme = viewModel::toggleDarkMode,
                    onOpenSettings = { viewModel.setSettingsOpen(true) },
                    onClockClick = { LauncherIntents.openClockApp(context) },
                    onDateClick = { LauncherIntents.openCalendarApp(context) }
                )

                Spacer(modifier = Modifier.height(if (compactMode) 2.dp else 6.dp))

                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = dragController.activeSource == null &&
                        uiState.searchQuery.isEmpty() &&
                        uiState.activeWidgetId == null,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { pagerIndex ->
                    val transitionStyle = uiState.settings.pageTransitionStyle
                    val pageModifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = (
                                (pagerState.currentPage - pagerIndex) +
                                    pagerState.currentPageOffsetFraction
                                ).coerceIn(-1f, 1f)
                            val absOffset = abs(pageOffset)
                            when (transitionStyle) {
                                PageTransitionStyle.SLIDE -> {
                                    alpha = 1f
                                    scaleX = 1f
                                    scaleY = 1f
                                    translationX = 0f
                                }
                                PageTransitionStyle.FADE -> {
                                    alpha = (1f - absOffset * 0.7f).coerceIn(0.3f, 1f)
                                }
                                PageTransitionStyle.DEPTH -> {
                                    if (pageOffset < 0f) {
                                        val scale = 0.88f + (1f - absOffset) * 0.12f
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = (1f - absOffset * 0.55f).coerceIn(0.45f, 1f)
                                        translationX = size.width * -pageOffset * 0.15f
                                    } else {
                                        alpha = 1f
                                        scaleX = 1f
                                        scaleY = 1f
                                        translationX = 0f
                                    }
                                }
                                PageTransitionStyle.ZOOM -> {
                                    val scale = 0.86f + (1f - absOffset) * 0.14f
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = (1f - absOffset * 0.45f).coerceIn(0.55f, 1f)
                                }
                            }
                        }
                    Box(modifier = pageModifier) {
                        if (hasDashboard && pagerIndex == 0) {
                            DashboardPage(
                                dashboardData = uiState.dashboardData,
                                deviceStatus = uiState.deviceStatus,
                                compactMode = compactMode,
                                isOrganizingNotes = uiState.isOrganizingNotes,
                                notesAiResult = uiState.notesAiResult,
                                onNoteChange = viewModel::updateDashboardNote,
                                onOrganizeNotes = viewModel::organizeNotesIntoChecklist,
                                onClearNotesAiResult = viewModel::clearNotesAiResult,
                                onAddChecklistItem = viewModel::addDashboardChecklistItem,
                                onToggleChecklistItem = viewModel::toggleDashboardChecklistItem,
                                onDeleteChecklistItem = viewModel::deleteDashboardChecklistItem,
                                onBatteryClick = { LauncherIntents.openBatterySettings(context) },
                                onStorageClick = { LauncherIntents.openDeviceSettings(context) },
                                onWifiClick = { LauncherIntents.openWifiSettings(context) }
                            )
                        } else {
                            val homeIndex = pagerIndex - dashboardOffset
                            val page = uiState.pages.getOrNull(homeIndex)
                            if (page != null) {
                                HomePageGrid(
                                    pageId = page.id,
                                    isCurrentPage = pagerIndex == pagerState.currentPage,
                                    columns = uiState.settings.columns,
                                    rows = uiState.settings.rows,
                                    showLabels = uiState.settings.showLabels,
                                    iconScale = uiState.settings.iconScale,
                                    compactMode = compactMode,
                                    desktopLocked = uiState.settings.desktopLocked,
                                    items = uiState.pageItems[page.id].orEmpty(),
                                    icons = icons,
                                    widgetHostManager = widgetHostManager,
                                    activeWidgetId = uiState.activeWidgetId,
                                    dragController = dragController,
                                    onAppClick = viewModel::launchApp,
                                    onAppLongClick = { app, homeItem ->
                                        viewModel.openAppContextMenu(app, AppContextOrigin.HOME, homeItem = homeItem)
                                    },
                                    onAppSwipeUp = viewModel::launchSwipeUpShortcut,
                                    onFolderClick = viewModel::openFolder,
                                    onEmptySpaceLongPress = viewModel::openEmptySpaceMenu,
                                    onEmptySpaceDoubleTap = { runGestureAction(uiState.settings.doubleTapAction) },
                                    onSetActiveWidget = viewModel::setActiveWidget,
                                    onResizeWidget = { widget, newCell, newSpanX, newSpanY ->
                                        viewModel.resizeWidget(widget, newCell, newSpanX, newSpanY)
                                    },
                                    onDropComplete = { src, target ->
                                        viewModel.handleDrop(src, target, defaultFolderTitle)
                                    },
                                    onRemoveItem = viewModel::removeHomeItem,
                                    onDissolveFolder = viewModel::dissolveFolder,
                                    onLockedEditAttempt = viewModel::promptUnlockDesktop
                                )
                            }
                        }
                    }
                }

                PageControlsBar(
                    pageCount = totalPagerCount,
                    currentPage = pagerState.currentPage,
                    hasDashboardPage = hasDashboard,
                    onSelectPage = { idx ->
                        scope.launch { pagerState.animateScrollToPage(idx) }
                    },
                    onOpenPageManager = { viewModel.setPageManagerOpen(true) },
                    onOpenAppDrawer = { viewModel.setAppDrawerOpen(true) }
                )

                if (showBottomSearch) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (compactMode) 12.dp else 16.dp,
                                vertical = if (compactMode) 2.dp else 4.dp
                            )
                    ) {
                        if (effectiveAnchor == SearchBarAnchor.BOTTOM) {
                            SearchResultsAndAiOverlay(
                                searchQuery = uiState.searchQuery,
                                universalSearch = uiState.universalSearch,
                                aiResponseState = uiState.aiResponseState,
                                icons = icons,
                                isContactsPermissionGranted = uiState.isContactsPermissionGranted,
                                webSearchEngine = uiState.settings.webSearchEngine,
                                expandUpward = true,
                                onAskAi = viewModel::askAi,
                                onCopyAiAnswer = onCopyAiAnswer,
                                onDismissAiAnswer = viewModel::dismissAiResponse,
                                onExecuteOfflineIntent = executeOfflineIntent,
                                onCopyMathResult = onCopyMathResult,
                                onExecuteCommand = executeSystemCommand,
                                onAppClick = viewModel::launchApp,
                                onShortcutClick = { sc ->
                                    viewModel.startShortcut(sc)
                                    viewModel.clearSearch()
                                },
                                onFolderClick = { folderId ->
                                    viewModel.clearSearch()
                                    viewModel.openFolder(folderId)
                                },
                                onCallContact = { contact ->
                                    viewModel.clearSearch()
                                    LauncherIntents.dialPhoneNumber(context, contact.phoneNumber)
                                },
                                onSmsContact = { contact ->
                                    viewModel.clearSearch()
                                    LauncherIntents.sendSmsMessage(context, contact.phoneNumber)
                                },
                                onRequestContactsPermission = onRequestContactsPermission,
                                onWebSearch = { q ->
                                    LauncherIntents.openWebSearch(context, q, uiState.settings.webSearchEngine)
                                    viewModel.clearSearch()
                                }
                            )
                        }
                        QuickSearchBarPill(
                            searchQuery = uiState.searchQuery,
                            searchFocusSignal = if (effectiveAnchor == SearchBarAnchor.BOTTOM) uiState.searchFocusSignal else 0,
                            compactMode = compactMode,
                            inputTestTag = "bottom_search_input",
                            clearTestTag = "bottom_clear_search_button",
                            onFocused = { activeSearchAnchor = SearchBarAnchor.BOTTOM },
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onClearSearch = viewModel::clearSearch,
                            onLaunchTopMatch = onLaunchTopSearchMatch
                        )
                    }
                }

                DockBar(
                    dockSize = uiState.settings.dockSize,
                    dockPages = uiState.settings.dockPages,
                    dockItems = uiState.dockItems,
                    icons = icons,
                    iconScale = uiState.settings.iconScale,
                    compactMode = compactMode,
                    desktopLocked = uiState.settings.desktopLocked,
                    dragController = dragController,
                    onAppClick = viewModel::launchApp,
                    onAppLongClick = { app, homeItem ->
                        viewModel.openAppContextMenu(app, AppContextOrigin.DOCK, homeItem = homeItem)
                    },
                    onAppSwipeUp = viewModel::launchSwipeUpShortcut,
                    onFolderClick = viewModel::openFolder,
                    onDropComplete = { src, target ->
                        viewModel.handleDrop(src, target, defaultFolderTitle)
                    },
                    onRemoveItem = viewModel::removeHomeItem,
                    onLockedEditAttempt = viewModel::promptUnlockDesktop
                )
            }
        }

        DragFloatingOverlay(
            controller = dragController,
            icons = icons,
            hoveredExistingItem = hoveredExistingItem
        )

        // Full-screen App Drawer with A-Z fast scroll, Work/Private tabs, and custom tabs
        FullAppDrawer(
            visible = uiState.isAppDrawerOpen,
            apps = uiState.installedApps,
            icons = icons,
            drawerTabs = uiState.drawerTabs,
            profileStatus = uiState.profileStatus,
            columns = uiState.settings.drawerColumns,
            sortOrder = uiState.settings.drawerSortOrder,
            compactMode = compactMode,
            autoFocusSearch = uiState.settings.autoFocusDrawerSearch,
            showRecents = uiState.settings.showDrawerRecents,
            onDismiss = { viewModel.setAppDrawerOpen(false) },
            onAppClick = viewModel::launchApp,
            onAppLongClick = { app ->
                viewModel.openAppContextMenu(app, AppContextOrigin.DRAWER)
            },
            onSortOrderChange = viewModel::setDrawerSortOrder,
            onOpenHiddenApps = openHiddenAppsWithAuth,
            onCreateTab = viewModel::createDrawerTab,
            onDeleteTab = viewModel::deleteDrawerTab,
            onToggleAppInTab = viewModel::toggleAppInDrawerTab,
            onBulkAddToHome = viewModel::bulkAddAppsToHome,
            onBulkAddToTab = viewModel::bulkAddAppsToTab,
            onBulkHide = viewModel::bulkHideApps,
            onToggleWorkPaused = { paused -> viewModel.setWorkProfilePaused(paused) },
            onTogglePrivateLocked = { locked -> viewModel.setPrivateSpaceLocked(locked) }
        )

        FolderOverlay(
            folder = uiState.openFolder,
            icons = icons,
            onDismiss = viewModel::closeFolder,
            onRename = viewModel::renameFolder,
            onUpdateAppearance = viewModel::updateFolderAppearance,
            onReorderApps = viewModel::reorderFolderItems,
            onDissolve = viewModel::dissolveFolder,
            onAppClick = viewModel::launchApp,
            onAppLongClick = { app, folderId ->
                viewModel.openAppContextMenu(app, AppContextOrigin.FOLDER, folderId = folderId)
            }
        )

        if (uiState.emptySpaceMenu != null) {
            EmptySpaceMenuDialog(
                doubleTapAction = uiState.settings.doubleTapAction,
                onDoubleTapActionChange = viewModel::setDoubleTapAction,
                onDismiss = viewModel::dismissEmptySpaceMenu,
                onAddWidgets = { viewModel.openWidgetPicker(uiState.emptySpaceMenu) },
                onManagePages = {
                    viewModel.dismissEmptySpaceMenu()
                    viewModel.setPageManagerOpen(true)
                },
                onOpenAppDrawer = {
                    viewModel.dismissEmptySpaceMenu()
                    viewModel.setAppDrawerOpen(true)
                },
                onOpenSettings = {
                    viewModel.dismissEmptySpaceMenu()
                    viewModel.setSettingsOpen(true)
                }
            )
        }

        if (uiState.isWidgetPickerOpen) {
            WidgetPickerSheet(
                widgetHostManager = widgetHostManager,
                icons = icons,
                columns = uiState.settings.columns,
                rows = uiState.settings.rows,
                onDismiss = viewModel::dismissWidgetPicker,
                onSelectWidget = { widgetInfo ->
                    val target = uiState.widgetPickerTarget
                    viewModel.dismissWidgetPicker()
                    onRequestPlaceWidget(
                        PendingWidgetSelection(
                            providerPackage = widgetInfo.providerPackage,
                            providerClass = widgetInfo.providerClass,
                            label = widgetInfo.widgetLabel,
                            spanX = widgetInfo.spanX,
                            spanY = widgetInfo.spanY,
                            preferredPageId = target?.pageId,
                            preferredCellIndex = target?.cellIndex
                        )
                    )
                }
            )
        }

        if (uiState.isPageManagerOpen) {
            PageManagerDialog(
                pages = uiState.pages,
                pageItems = uiState.pageItems,
                currentPageIndex = (pagerState.currentPage - dashboardOffset).coerceAtLeast(0),
                onDismiss = { viewModel.setPageManagerOpen(false) },
                onSelectPage = { idx ->
                    scope.launch { pagerState.animateScrollToPage(idx + dashboardOffset) }
                },
                onAddPage = viewModel::addPage,
                onRemovePage = viewModel::removePage
            )
        }

        if (uiState.isHiddenAppsOpen) {
            HiddenAppsSheet(
                hiddenApps = uiState.installedApps.filter { it.isHidden },
                icons = icons,
                isLocked = uiState.settings.hiddenAppsBiometricLock && !uiState.isHiddenAppsUnlocked,
                onRequestUnlock = {
                    onRequestBiometricUnlock { unlocked ->
                        if (unlocked) viewModel.markHiddenAppsUnlocked()
                    }
                },
                onAppClick = viewModel::launchApp,
                onUnhideApp = { app -> viewModel.setAppHidden(app, false) },
                onDismiss = viewModel::closeHiddenApps
            )
        }

        val ctxMenu = uiState.appContextMenu
        if (ctxMenu != null) {
            val assignedSwipeUpLabel = remember(ctxMenu.app.swipeUpComponentKey, uiState.installedApps) {
                val targetKey = ctxMenu.app.swipeUpComponentKey
                if (targetKey.isNullOrBlank()) null
                else uiState.installedApps.firstOrNull { it.componentKey == targetKey }?.displayLabel
            }
            AppContextMenuDialog(
                state = ctxMenu,
                icons = icons,
                drawerTabs = uiState.drawerTabs,
                assignedSwipeUpLabel = assignedSwipeUpLabel,
                loadShortcuts = viewModel::getShortcuts,
                onDismiss = viewModel::dismissAppContextMenu,
                onShortcutClick = viewModel::startShortcut,
                onAddToHome = {
                    viewModel.addAppToHome(ctxMenu.app)
                    viewModel.dismissAppContextMenu()
                    viewModel.setAppDrawerOpen(false)
                },
                onMoveOutOfFolder = {
                    ctxMenu.folderId?.let { fid ->
                        viewModel.moveAppOutOfFolderToHome(fid, ctxMenu.app)
                    }
                    viewModel.dismissAppContextMenu()
                },
                onRemoveFromHome = {
                    ctxMenu.homeItem?.let { item -> viewModel.removeHomeItem(item) }
                    viewModel.dismissAppContextMenu()
                },
                onConfigureSwipeUp = { viewModel.openSwipeUpPicker(ctxMenu.app) },
                onToggleFavorite = { viewModel.toggleFavorite(ctxMenu.app) },
                onToggleTab = { tabId -> viewModel.toggleAppInDrawerTab(tabId, ctxMenu.app.componentKey) },
                onRename = { viewModel.openRenameDialog(ctxMenu.app) },
                onChangeIcon = { viewModel.openIconPicker(ctxMenu.app) },
                onToggleHidden = { viewModel.setAppHidden(ctxMenu.app, !ctxMenu.app.isHidden) },
                onAppInfo = {
                    viewModel.dismissAppContextMenu()
                    viewModel.openAppDetails(ctxMenu.app)
                },
                onUninstall = {
                    viewModel.dismissAppContextMenu()
                    LauncherIntents.uninstallApp(context, ctxMenu.app.packageName)
                }
            )
        }

        val renameApp = uiState.renameTarget
        if (renameApp != null) {
            RenameAppDialog(
                app = renameApp,
                onDismiss = viewModel::dismissRenameDialog,
                onSave = { newLabel -> viewModel.saveCustomLabel(renameApp, newLabel) }
            )
        }

        val iconPickerApp = uiState.iconPickerTarget
        if (iconPickerApp != null) {
            IconPickerDialog(
                app = iconPickerApp,
                iconPacks = uiState.iconPacks,
                loadPackEntries = viewModel::getIconPackEntries,
                loadPreview = viewModel::loadIconPackPreview,
                onSelectIcon = { packPkg, drawableName ->
                    viewModel.saveCustomIcon(iconPickerApp, packPkg, drawableName)
                },
                onResetDefault = {
                    viewModel.saveCustomIcon(iconPickerApp, null, null)
                },
                onDismiss = viewModel::dismissIconPicker
            )
        }

        val swipeUpApp = uiState.swipeUpPickerTarget
        if (swipeUpApp != null) {
            SwipeUpPickerDialog(
                sourceApp = swipeUpApp,
                allApps = uiState.installedApps,
                icons = icons,
                onSelectTarget = { targetKey -> viewModel.saveSwipeUpTarget(swipeUpApp, targetKey) },
                onDismiss = viewModel::dismissSwipeUpPicker
            )
        }

        if (uiState.showUnlockDesktopPrompt) {
            AlertDialog(
                onDismissRequest = viewModel::dismissUnlockDesktopPrompt,
                title = { Text(stringResource(R.string.desktop_locked_title)) },
                text = { Text(stringResource(R.string.desktop_locked_message)) },
                confirmButton = {
                    TextButton(
                        onClick = viewModel::unlockDesktop,
                        modifier = Modifier.testTag("unlock_desktop_confirm_button")
                    ) {
                        Text(stringResource(R.string.action_unlock))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissUnlockDesktopPrompt) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }

        if (uiState.isSettingsOpen) {
            SettingsSheet(
                settings = uiState.settings,
                aiConfig = uiState.aiConfig,
                iconPacks = uiState.iconPacks,
                isNotificationAccessGranted = uiState.isNotificationAccessGranted,
                isContactsPermissionGranted = uiState.isContactsPermissionGranted,
                pageCount = uiState.pages.size,
                hiddenCount = uiState.installedApps.count { it.isHidden },
                onDismiss = { viewModel.setSettingsOpen(false) },
                onThemeModeChange = viewModel::setThemeMode,
                onAccentStyleChange = viewModel::setAccentStyle,
                onBlurEnabledChange = viewModel::setBlurEnabled,
                onGlassOpacityChange = viewModel::setGlassOpacity,
                onDesktopLockedChange = viewModel::setDesktopLocked,
                onWallpaperChange = viewModel::setWallpaper,
                onPickCustomWallpaper = onPickCustomWallpaper,
                onClearCustomWallpaper = onClearCustomWallpaper,
                onCompactModeChange = viewModel::setCompactMode,
                onSearchPositionChange = viewModel::setSearchBarPosition,
                onColumnsChange = viewModel::setColumns,
                onRowsChange = viewModel::setRows,
                onDrawerColumnsChange = viewModel::setDrawerColumns,
                onDockSizeChange = viewModel::setDockSize,
                onDockPagesChange = viewModel::setDockPages,
                onPageTransitionChange = viewModel::setPageTransitionStyle,
                onWebSearchEngineChange = viewModel::setWebSearchEngine,
                onShowDrawerRecentsChange = viewModel::setShowDrawerRecents,
                onShowLabelsChange = viewModel::setShowLabels,
                onIconScaleChange = viewModel::setIconScale,
                onIconShapeChange = viewModel::setIconShape,
                onFontScaleChange = viewModel::setFontScale,
                onClock24hChange = viewModel::setClock24h,
                onIconPackChange = viewModel::applyGlobalIconPack,
                onBadgeStyleChange = viewModel::setBadgeStyle,
                onOpenNotificationSettings = onOpenNotificationSettings,
                onDashboardEnabledChange = viewModel::setDashboardEnabled,
                onRequestContactsPermission = onRequestContactsPermission,
                onAutoFocusSearchChange = viewModel::setAutoFocusDrawerSearch,
                onHiddenBiometricChange = viewModel::setHiddenAppsBiometricLock,
                onSwipeUpActionChange = viewModel::setSwipeUpAction,
                onSwipeDownActionChange = viewModel::setSwipeDownAction,
                onDoubleTapActionChange = viewModel::setDoubleTapAction,
                onOpenHiddenApps = openHiddenAppsWithAuth,
                onOpenPageManager = { viewModel.setPageManagerOpen(true) },
                onOpenSetupFlow = viewModel::openSetupFlow,
                onSetDefaultLauncher = { LauncherIntents.openHomeSettings(context) },
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onAiProviderChange = viewModel::setAiProvider,
                onSaveGeminiKey = viewModel::saveGeminiKey,
                onClearGeminiKey = viewModel::clearGeminiKey,
                onSaveGeminiModel = viewModel::setAiGeminiModel,
                onSaveOpenAiConfig = viewModel::setAiOpenAiConfig,
                onSaveOpenAiKey = viewModel::saveOpenAiKey,
                onClearOpenAiKey = viewModel::clearOpenAiKey,
                onResetLayout = viewModel::resetLayout
            )
        }

        if (uiState.isSetupFlowOpen) {
            SetupOnboardingOverlay(
                settings = uiState.settings,
                isNotificationAccessGranted = uiState.isNotificationAccessGranted,
                onThemeModeChange = viewModel::setThemeMode,
                onCompactModeChange = viewModel::setCompactMode,
                onWallpaperChange = viewModel::setWallpaper,
                onPickCustomWallpaper = onPickCustomWallpaper,
                onColumnsChange = viewModel::setColumns,
                onRowsChange = viewModel::setRows,
                onSearchPositionChange = viewModel::setSearchBarPosition,
                onSetDefaultLauncher = { LauncherIntents.openHomeSettings(context) },
                onOpenNotificationSettings = onOpenNotificationSettings,
                onFinish = viewModel::completeSetupFlow
            )
        }
    }
}

@Composable
private fun LauncherWallpaperBackdrop(
    style: WallpaperStyle,
    customWallpaperPath: String?,
    customWallpaperVersion: Long,
    darkMode: Boolean,
    isAmoled: Boolean
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current

    val effectiveStyle = if (
        style == WallpaperStyle.CUSTOM &&
        (customWallpaperPath.isNullOrBlank() || !File(customWallpaperPath).exists())
    ) {
        WallpaperStyle.OBSIDIAN
    } else {
        style
    }

    when (effectiveStyle) {
        WallpaperStyle.CUSTOM -> {
            val file = remember(customWallpaperPath, customWallpaperVersion) {
                customWallpaperPath?.let { File(it) }
            }
            val request = remember(file, customWallpaperVersion) {
                file?.let {
                    ImageRequest.Builder(context)
                        .data(it)
                        .memoryCacheKey("custom_wp_$customWallpaperVersion")
                        .diskCacheKey("custom_wp_$customWallpaperVersion")
                        .crossfade(true)
                        .build()
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            when {
                                isAmoled -> Color.Black.copy(alpha = 0.56f)
                                darkMode -> Color.Black.copy(alpha = 0.30f)
                                else -> Color.White.copy(alpha = 0.16f)
                            }
                        )
                )
            }
        }
        WallpaperStyle.OBSIDIAN -> {
            val resId = R.drawable.img_wallpaper_obsidian_1798171758582
            val previewPainter = if (isPreview) painterResource(resId) else null
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = resId,
                    contentDescription = null,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            when {
                                isAmoled -> Color.Black.copy(alpha = 0.72f)
                                darkMode -> Color.Black.copy(alpha = 0.24f)
                                else -> Color(0xFFEAF0F7).copy(alpha = 0.56f)
                            }
                        )
                )
            }
        }
        WallpaperStyle.DUSK -> {
            val resId = R.drawable.img_wallpaper_dusk_1798171758777
            val previewPainter = if (isPreview) painterResource(resId) else null
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = resId,
                    contentDescription = null,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            when {
                                isAmoled -> Color.Black.copy(alpha = 0.76f)
                                darkMode -> Color(0xFF060A14).copy(alpha = 0.42f)
                                else -> Color.White.copy(alpha = 0.14f)
                            }
                        )
                )
            }
        }
        WallpaperStyle.MINIMAL -> {
            val brush = when {
                isAmoled -> Brush.verticalGradient(
                    colors = listOf(Color(0xFF000000), Color(0xFF000000), Color(0xFF040406))
                )
                darkMode -> Brush.verticalGradient(
                    colors = listOf(Color(0xFF121212), Color(0xFF18181B), Color(0xFF101013))
                )
                else -> Brush.verticalGradient(
                    colors = listOf(Color(0xFFE2EAF4), Color(0xFFF1F5F9), Color(0xFFDCE5F2))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(brush)
            )
        }
    }
}
