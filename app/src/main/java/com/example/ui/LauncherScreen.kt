package com.example.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.DropTarget
import com.example.model.LauncherUiState
import com.example.model.PendingWidgetSelection
import com.example.model.WallpaperStyle
import com.example.ui.components.AppDrawerSheet
import com.example.ui.components.DockBar
import com.example.ui.components.DragController
import com.example.ui.components.DragFloatingOverlay
import com.example.ui.components.EmptySpaceMenuDialog
import com.example.ui.components.FolderOverlay
import com.example.ui.components.HomePageGrid
import com.example.ui.components.PageControlsBar
import com.example.ui.components.PageManagerDialog
import com.example.ui.components.SettingsSheet
import com.example.ui.components.TopHeaderAndSearch
import com.example.ui.components.WidgetPickerSheet
import com.example.ui.viewmodel.LauncherViewModel
import com.example.util.LauncherIntents
import com.example.util.WidgetHostManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    uiState: LauncherUiState,
    icons: Map<String, ImageBitmap>,
    widgetHostManager: WidgetHostManager,
    onRequestPlaceWidget: (PendingWidgetSelection) -> Unit,
    viewModel: LauncherViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dragController = remember { DragController() }
    val defaultFolderTitle = stringResource(R.string.folder_default_name)

    val pageCount = uiState.pages.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(
        initialPage = uiState.currentPageIndex.coerceIn(0, pageCount - 1),
        pageCount = { pageCount }
    )

    // Keep ViewModel synced with user pager swipes
    LaunchedEffect(pagerState.currentPage) {
        viewModel.setCurrentPageIndex(pagerState.currentPage)
    }

    // Programmatic page jumps (e.g., Home key, add/remove page, widget placed on new page)
    LaunchedEffect(uiState.currentPageIndex, pageCount) {
        val target = uiState.currentPageIndex.coerceIn(0, pageCount - 1)
        if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(target)
        }
    }

    // Auto-switch pages while dragging near screen edges
    var rootWidthPx by remember { mutableFloatStateOf(1080f) }
    val isDragging = dragController.activeSource != null && dragController.hasMovedPastSlop
    val edgeZone = rootWidthPx * 0.12f
    val nearLeftEdge = isDragging && dragController.pointerInRoot.x < edgeZone && pagerState.currentPage > 0
    val nearRightEdge = isDragging && dragController.pointerInRoot.x > (rootWidthPx - edgeZone) && pagerState.currentPage < pageCount - 1

    LaunchedEffect(nearLeftEdge, nearRightEdge, pagerState.currentPage) {
        if (nearLeftEdge) {
            delay(520L)
            val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
            pagerState.animateScrollToPage(prev)
        } else if (nearRightEdge) {
            delay(520L)
            val next = (pagerState.currentPage + 1).coerceAtMost(pageCount - 1)
            pagerState.animateScrollToPage(next)
        }
    }

    val hoveredExistingItem = remember(dragController.hoveredTarget, uiState.pageItems, uiState.dockItems) {
        when (val t = dragController.hoveredTarget) {
            is DropTarget.DockSlot -> uiState.dockItems.firstOrNull { it.cellIndex == t.slotIndex }
            is DropTarget.GridCell -> uiState.pageItems[t.pageId]?.firstOrNull { it.cellIndex == t.cellIndex }
            null -> null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootWidthPx = it.width.toFloat().coerceAtLeast(1f) }
    ) {
        LauncherWallpaperBackdrop(
            style = uiState.settings.wallpaper,
            darkMode = uiState.settings.darkMode
        )

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                TopHeaderAndSearch(
                    searchQuery = uiState.searchQuery,
                    searchResults = uiState.searchResults,
                    icons = icons,
                    isDarkMode = uiState.settings.darkMode,
                    is24HourClock = uiState.settings.is24HourClock,
                    onSearchQueryChange = viewModel::onSearchQueryChange,
                    onClearSearch = viewModel::clearSearch,
                    onLaunchTopMatch = { viewModel.launchTopSearchMatch(context) },
                    onAppClick = { app -> viewModel.launchApp(context, app) },
                    onToggleTheme = viewModel::toggleDarkMode,
                    onOpenSettings = { viewModel.setSettingsOpen(true) },
                    onClockClick = { LauncherIntents.openClockApp(context) },
                    onDateClick = { LauncherIntents.openCalendarApp(context) }
                )

                Spacer(modifier = Modifier.height(6.dp))

                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = dragController.activeSource == null &&
                        uiState.searchQuery.isEmpty() &&
                        uiState.activeWidgetId == null,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { pageIndex ->
                    val page = uiState.pages.getOrNull(pageIndex)
                    if (page != null) {
                        HomePageGrid(
                            pageId = page.id,
                            isCurrentPage = pageIndex == pagerState.currentPage,
                            columns = uiState.settings.columns,
                            rows = uiState.settings.rows,
                            showLabels = uiState.settings.showLabels,
                            iconScale = uiState.settings.iconScale,
                            items = uiState.pageItems[page.id].orEmpty(),
                            icons = icons,
                            widgetHostManager = widgetHostManager,
                            activeWidgetId = uiState.activeWidgetId,
                            dragController = dragController,
                            onAppClick = { app -> viewModel.launchApp(context, app) },
                            onFolderClick = viewModel::openFolder,
                            onEmptySpaceLongPress = viewModel::openEmptySpaceMenu,
                            onSetActiveWidget = viewModel::setActiveWidget,
                            onResizeWidget = { widget, newCell, newSpanX, newSpanY ->
                                viewModel.resizeWidget(widget, newCell, newSpanX, newSpanY)
                            },
                            onDropComplete = { src, target ->
                                viewModel.handleDrop(src, target, defaultFolderTitle)
                            },
                            onRemoveItem = viewModel::removeHomeItem,
                            onDissolveFolder = viewModel::dissolveFolder,
                            onAppInfo = { app -> LauncherIntents.openAppInfo(context, app.packageName) },
                            onUninstallApp = { app -> LauncherIntents.uninstallApp(context, app.packageName) }
                        )
                    }
                }

                PageControlsBar(
                    pageCount = pageCount,
                    currentPage = pagerState.currentPage,
                    onSelectPage = { idx ->
                        scope.launch { pagerState.animateScrollToPage(idx) }
                    },
                    onOpenPageManager = { viewModel.setPageManagerOpen(true) },
                    onOpenAppDrawer = { viewModel.setAppDrawerOpen(true) }
                )

                DockBar(
                    dockSize = uiState.settings.dockSize,
                    dockItems = uiState.dockItems,
                    icons = icons,
                    iconScale = uiState.settings.iconScale,
                    dragController = dragController,
                    onAppClick = { app -> viewModel.launchApp(context, app) },
                    onFolderClick = viewModel::openFolder,
                    onDropComplete = { src, target ->
                        viewModel.handleDrop(src, target, defaultFolderTitle)
                    },
                    onRemoveItem = viewModel::removeHomeItem,
                    onAppInfo = { app -> LauncherIntents.openAppInfo(context, app.packageName) },
                    onUninstallApp = { app -> LauncherIntents.uninstallApp(context, app.packageName) }
                )
            }
        }

        DragFloatingOverlay(
            controller = dragController,
            icons = icons,
            hoveredExistingItem = hoveredExistingItem
        )

        FolderOverlay(
            folder = uiState.openFolder,
            icons = icons,
            onDismiss = viewModel::closeFolder,
            onRename = viewModel::renameFolder,
            onDissolve = viewModel::dissolveFolder,
            onAppClick = { app -> viewModel.launchApp(context, app) },
            onMoveAppOut = viewModel::moveAppOutOfFolderToHome,
            onAppInfo = { app -> LauncherIntents.openAppInfo(context, app.packageName) }
        )

        if (uiState.emptySpaceMenu != null) {
            EmptySpaceMenuDialog(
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
                currentPageIndex = pagerState.currentPage,
                onDismiss = { viewModel.setPageManagerOpen(false) },
                onSelectPage = { idx ->
                    scope.launch { pagerState.animateScrollToPage(idx) }
                },
                onAddPage = viewModel::addPage,
                onRemovePage = viewModel::removePage
            )
        }

        if (uiState.isAppDrawerOpen) {
            AppDrawerSheet(
                apps = uiState.installedApps,
                icons = icons,
                columns = uiState.settings.columns,
                onDismiss = { viewModel.setAppDrawerOpen(false) },
                onAppClick = { app -> viewModel.launchApp(context, app) },
                onAddToHome = viewModel::addAppToHome,
                onAppInfo = { app -> LauncherIntents.openAppInfo(context, app.packageName) },
                onUninstallApp = { app -> LauncherIntents.uninstallApp(context, app.packageName) }
            )
        }

        if (uiState.isSettingsOpen) {
            SettingsSheet(
                settings = uiState.settings,
                pageCount = uiState.pages.size,
                onDismiss = { viewModel.setSettingsOpen(false) },
                onDarkModeChange = viewModel::setDarkMode,
                onWallpaperChange = viewModel::setWallpaper,
                onColumnsChange = viewModel::setColumns,
                onRowsChange = viewModel::setRows,
                onDockSizeChange = viewModel::setDockSize,
                onShowLabelsChange = viewModel::setShowLabels,
                onIconScaleChange = viewModel::setIconScale,
                onClock24hChange = viewModel::setClock24h,
                onOpenPageManager = { viewModel.setPageManagerOpen(true) },
                onSetDefaultLauncher = { LauncherIntents.openHomeSettings(context) },
                onResetLayout = viewModel::resetLayout
            )
        }
    }
}

@Composable
private fun LauncherWallpaperBackdrop(
    style: WallpaperStyle,
    darkMode: Boolean
) {
    val isPreview = LocalInspectionMode.current

    when (style) {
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
                            if (darkMode) Color.Black.copy(alpha = 0.20f)
                            else Color(0xFFEAF0F7).copy(alpha = 0.56f)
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
                            if (darkMode) Color(0xFF060A14).copy(alpha = 0.42f)
                            else Color.White.copy(alpha = 0.14f)
                        )
                )
            }
        }
        WallpaperStyle.MINIMAL -> {
            val brush = if (darkMode) {
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF070A10), Color(0xFF0F172A), Color(0xFF090D16))
                )
            } else {
                Brush.verticalGradient(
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
