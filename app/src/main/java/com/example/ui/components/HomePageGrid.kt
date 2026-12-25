package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.AppInfo
import com.example.model.DragSource
import com.example.model.DropTarget
import com.example.model.GridGeometry
import com.example.model.HomeItem
import com.example.ui.theme.LocalGlassTokens
import com.example.util.WidgetHostManager
import kotlin.math.roundToInt

@Composable
fun HomePageGrid(
    pageId: Long,
    isCurrentPage: Boolean,
    columns: Int,
    rows: Int,
    showLabels: Boolean,
    iconScale: Float,
    compactMode: Boolean,
    desktopLocked: Boolean,
    items: List<HomeItem>,
    icons: Map<String, ImageBitmap>,
    widgetHostManager: WidgetHostManager,
    activeWidgetId: Long?,
    dragController: DragController,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo, HomeItem) -> Unit,
    onAppSwipeUp: (AppInfo) -> Unit,
    onFolderClick: (Long) -> Unit,
    onEmptySpaceLongPress: (Long, Int) -> Unit,
    onEmptySpaceDoubleTap: () -> Unit,
    onSetActiveWidget: (Long?) -> Unit,
    onResizeWidget: (HomeItem.Widget, Int, Int, Int) -> Unit,
    onDropComplete: (DragSource, DropTarget) -> Unit,
    onRemoveItem: (HomeItem) -> Unit,
    onDissolveFolder: (Long) -> Unit,
    onLockedEditAttempt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val singleCellItemsByCell = remember(items) {
        items.filter { it !is HomeItem.Widget }.associateBy { it.cellIndex }
    }
    val widgets = remember(items) {
        items.filterIsInstance<HomeItem.Widget>()
    }
    val widgetOccupiedCells = remember(widgets, columns, rows) {
        val occupied = mutableSetOf<Int>()
        widgets.forEach { w ->
            val (col, row) = GridGeometry.cellToColRow(w.cellIndex, columns)
            for (r in row until (row + w.spanY).coerceAtMost(rows)) {
                for (c in col until (col + w.spanX).coerceAtMost(columns)) {
                    occupied.add(GridGeometry.colRowToCell(c, r, columns))
                }
            }
        }
        occupied
    }

    // Active widget drag footprint preview on current page
    val draggedWidget = (dragController.activeSource?.previewWidget)
    val widgetDropPreview = remember(
        isCurrentPage,
        draggedWidget,
        dragController.hoveredTarget,
        items,
        columns,
        rows
    ) {
        if (!isCurrentPage || draggedWidget == null) return@remember null
        val target = dragController.hoveredTarget as? DropTarget.GridCell ?: return@remember null
        if (target.pageId != pageId) return@remember null
        val (rawCol, rawRow) = GridGeometry.cellToColRow(target.cellIndex, columns)
        val col = rawCol.coerceIn(0, (columns - draggedWidget.spanX).coerceAtLeast(0))
        val row = rawRow.coerceIn(0, (rows - draggedWidget.spanY).coerceAtLeast(0))
        val occupied = GridGeometry.occupiedCells(
            items = items,
            columns = columns,
            rows = rows,
            excludeItemId = draggedWidget.id,
            excludeWidgetOnly = true
        )
        val valid = GridGeometry.fitsAt(col, row, draggedWidget.spanX, draggedWidget.spanY, columns, rows, occupied)
        Triple(col, row, valid)
    }

    // Ensure off-screen pages don't linger in drag hit-testing
    DisposableEffect(pageId, isCurrentPage) {
        onDispose {
            dragController.unregisterPageBounds(pageId)
        }
    }

    // Back key exits active widget resize/edit mode cleanly
    if (isCurrentPage && activeWidgetId != null) {
        BackHandler { onSetActiveWidget(null) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = if (compactMode) 10.dp else 14.dp,
                vertical = if (compactMode) 2.dp else 6.dp
            )
            .testTag("home_page_grid_$pageId")
    ) {
        val cellWidth = maxWidth / columns
        val cellHeight = maxHeight / rows
        val cellWidthPx = with(density) { cellWidth.toPx() }.coerceAtLeast(1f)
        val cellHeightPx = with(density) { cellHeight.toPx() }.coerceAtLeast(1f)
        val maxIconForCell = minOf(
            cellWidth,
            if (showLabels) cellHeight - (if (compactMode) 18.dp else 24.dp) else cellHeight - 6.dp
        )
        val iconSize = (maxIconForCell * (if (compactMode) 0.72f else 0.68f) * iconScale).coerceIn(38.dp, 64.dp)

        // Tap empty backdrop to exit active widget resize mode
        if (activeWidgetId != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSetActiveWidget(null) }
                    )
            )
        }

        // Layer 1: Cell grid (drop targets, empty-space long-press, single-cell Apps & Folders)
        Column(modifier = Modifier.fillMaxSize()) {
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    for (col in 0 until columns) {
                        val cellIndex = row * columns + col
                        val isCoveredByWidget = cellIndex in widgetOccupiedCells
                        val item = if (isCoveredByWidget) null else singleCellItemsByCell[cellIndex]
                        val target = DropTarget.GridCell(pageId = pageId, cellIndex = cellIndex)
                        val isHovered = isCurrentPage &&
                            draggedWidget == null &&
                            dragController.hoveredTarget == target &&
                            dragController.activeSource != null &&
                            !isCoveredByWidget
                        val isBeingDragged = dragController.activeSource?.itemId != null &&
                            item != null &&
                            dragController.activeSource?.itemId == item.id &&
                            dragController.activeSource?.let { src ->
                                src is DragSource.HomeGridItem && src.item::class == item::class
                            } == true

                        var cellOriginInRoot by remember { mutableStateOf(Offset.Zero) }
                        var menuExpanded by remember { mutableStateOf(false) }

                        val highlightBg by animateColorAsState(
                            targetValue = when {
                                isHovered -> glass.dropHighlight
                                dragController.activeSource != null && item == null && !isCoveredByWidget ->
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                else -> Color.Transparent
                            },
                            label = "grid_cell_bg"
                        )
                        val highlightBorder by animateColorAsState(
                            targetValue = if (isHovered) MaterialTheme.colorScheme.primary else Color.Transparent,
                            label = "grid_cell_border"
                        )
                        val cellCd = when (item) {
                            is HomeItem.App -> stringResource(R.string.home_grid_item_cd, item.app.displayLabel)
                            is HomeItem.Folder -> if (item.isCoverMode && item.apps.isNotEmpty()) {
                                stringResource(R.string.folder_cover_cd, item.title, item.apps.first().displayLabel)
                            } else {
                                stringResource(R.string.folder_item_cd, item.title, item.apps.size)
                            }
                            is HomeItem.Widget -> stringResource(R.string.widget_cd, item.providerLabel)
                            null -> "Empty slot ${cellIndex + 1}"
                        }

                        val hasAppSwipeUp = item is HomeItem.App && !item.app.swipeUpComponentKey.isNullOrBlank()
                        val isCoverFolder = item is HomeItem.Folder && item.isCoverMode && item.apps.isNotEmpty()
                        val hasVerticalSwipeUp = hasAppSwipeUp || isCoverFolder
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .padding(if (compactMode) 1.5.dp else 3.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(highlightBg)
                                .border(1.5.dp, highlightBorder, RoundedCornerShape(18.dp))
                                .onGloballyPositioned { coords ->
                                    cellOriginInRoot = coords.positionInRoot()
                                    if (isCurrentPage) {
                                        dragController.registerBounds(target, coords.boundsInRoot())
                                    }
                                }
                                .semantics { contentDescription = cellCd }
                                .testTag("grid_cell_${pageId}_$cellIndex")
                                .pointerInput(item?.id, item?.let { it::class }, isCoveredByWidget, activeWidgetId, desktopLocked) {
                                    if (isCoveredByWidget) return@pointerInput
                                    detectTapGestures(
                                        onTap = {
                                            if (activeWidgetId != null) {
                                                onSetActiveWidget(null)
                                            } else if (item != null) {
                                                when (item) {
                                                    is HomeItem.App -> onAppClick(item.app)
                                                    is HomeItem.Folder -> {
                                                        if (item.isCoverMode && item.apps.isNotEmpty()) {
                                                            onAppClick(item.apps.first())
                                                        } else {
                                                            onFolderClick(item.id)
                                                        }
                                                    }
                                                    is HomeItem.Widget -> Unit
                                                }
                                            }
                                        },
                                        onDoubleTap = {
                                            if (item == null && activeWidgetId == null) {
                                                onEmptySpaceDoubleTap()
                                            }
                                        },
                                        onLongPress = {
                                            if (item == null) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (desktopLocked) {
                                                    onLockedEditAttempt()
                                                } else {
                                                    onEmptySpaceLongPress(pageId, cellIndex)
                                                }
                                            }
                                        }
                                    )
                                }
                                .pointerInput(item?.id, item?.let { it::class }, desktopLocked) {
                                    if (item != null) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { localOffset ->
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (desktopLocked) {
                                                    if (item is HomeItem.App) {
                                                        onAppLongClick(item.app, item)
                                                    } else {
                                                        onLockedEditAttempt()
                                                    }
                                                } else {
                                                    onSetActiveWidget(null)
                                                    dragController.beginDrag(
                                                        source = DragSource.HomeGridItem(item),
                                                        initialRootOffset = cellOriginInRoot + localOffset
                                                    )
                                                }
                                            },
                                            onDrag = { change, _ ->
                                                if (!desktopLocked) {
                                                    change.consume()
                                                    dragController.updateDrag(cellOriginInRoot + change.position)
                                                }
                                            },
                                            onDragEnd = {
                                                if (desktopLocked) return@detectDragGesturesAfterLongPress
                                                val (src, dropTarget, moved) = dragController.clearDrag()
                                                if (!moved) {
                                                    if (item is HomeItem.App) {
                                                        onAppLongClick(item.app, item)
                                                    } else {
                                                        menuExpanded = true
                                                    }
                                                } else if (src != null && dropTarget != null) {
                                                    onDropComplete(src, dropTarget)
                                                }
                                            },
                                            onDragCancel = {
                                                if (!desktopLocked) dragController.clearDrag()
                                            }
                                        )
                                    }
                                }
                                .pointerInput(item?.id, hasVerticalSwipeUp, activeWidgetId) {
                                    if (hasVerticalSwipeUp && activeWidgetId == null) {
                                        var accY = 0f
                                        var fired = false
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                accY = 0f
                                                fired = false
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                if (fired) return@detectVerticalDragGestures
                                                accY += dragAmount
                                                if (accY < -44f) {
                                                    change.consume()
                                                    fired = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    when (item) {
                                                        is HomeItem.App -> onAppSwipeUp(item.app)
                                                        is HomeItem.Folder -> onFolderClick(item.id)
                                                        else -> Unit
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                accY = 0f
                                                fired = false
                                            },
                                            onDragCancel = {
                                                accY = 0f
                                                fired = false
                                            }
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (item != null) {
                                Column(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            alpha = if (isBeingDragged) 0.25f else 1f
                                        }
                                        .padding(horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    when (item) {
                                        is HomeItem.App -> Box(contentAlignment = Alignment.TopCenter) {
                                            AppIconImage(
                                                app = item.app,
                                                iconBitmap = icons[item.app.componentKey],
                                                size = iconSize
                                            )
                                            if (hasAppSwipeUp) {
                                                Box(
                                                    modifier = Modifier
                                                        .offset(y = (-3).dp)
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                        }
                                        is HomeItem.Folder -> FolderPreviewIcon(
                                            apps = item.apps,
                                            icons = icons,
                                            size = iconSize,
                                            style = item.style,
                                            tint = item.tint,
                                            isCoverMode = item.isCoverMode
                                        )
                                        is HomeItem.Widget -> Unit
                                    }
                                    if (showLabels) {
                                        Spacer(modifier = Modifier.height(if (compactMode) 2.dp else 5.dp))
                                        val labelText = when (item) {
                                            is HomeItem.App -> item.app.displayLabel
                                            is HomeItem.Folder -> item.title
                                            is HomeItem.Widget -> item.providerLabel
                                        }
                                        LauncherIconLabel(text = labelText)
                                    }
                                }

                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    if (item is HomeItem.Folder) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.dissolve_folder)) },
                                            onClick = {
                                                menuExpanded = false
                                                onDissolveFolder(item.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.remove_from_home)) },
                                            onClick = {
                                                menuExpanded = false
                                                onRemoveItem(item)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Widget drag drop footprint preview
        if (widgetDropPreview != null && draggedWidget != null) {
            val (pCol, pRow, valid) = widgetDropPreview
            val color = if (valid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            Box(
                modifier = Modifier
                    .offset(x = cellWidth * pCol, y = cellHeight * pRow)
                    .size(width = cellWidth * draggedWidget.spanX, height = cellHeight * draggedWidget.spanY)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(color.copy(alpha = 0.20f))
                    .border(2.dp, color, RoundedCornerShape(22.dp))
            )
        }

        // Layer 2: Multi-cell App Widgets
        widgets.forEach { widget ->
            val isEditing = isCurrentPage && activeWidgetId == widget.id && !desktopLocked
            val isBeingDragged = dragController.activeSource?.let {
                it is DragSource.HomeGridItem && it.item is HomeItem.Widget && it.item.id == widget.id
            } == true

            val otherOccupied = remember(items, widget.id, columns, rows) {
                GridGeometry.occupiedCells(
                    items = items,
                    columns = columns,
                    rows = rows,
                    excludeItemId = widget.id,
                    excludeWidgetOnly = true
                )
            }

            HostedWidgetTile(
                widget = widget,
                columns = columns,
                rows = rows,
                cellWidth = cellWidth,
                cellHeight = cellHeight,
                cellWidthPx = cellWidthPx,
                cellHeightPx = cellHeightPx,
                occupiedWithoutSelf = otherOccupied,
                isEditing = isEditing,
                isBeingDragged = isBeingDragged,
                widgetHostManager = widgetHostManager,
                dragController = dragController,
                onEnterEditMode = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (desktopLocked) {
                        onLockedEditAttempt()
                    } else {
                        onSetActiveWidget(widget.id)
                    }
                },
                onExitEditMode = { onSetActiveWidget(null) },
                onResizeCommit = { newCell, newSpanX, newSpanY ->
                    onResizeWidget(widget, newCell, newSpanX, newSpanY)
                },
                onDropComplete = onDropComplete,
                onDelete = { onRemoveItem(widget) }
            )
        }

        if (items.isEmpty() && dragController.activeSource == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 36.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(glass.searchBackground.copy(alpha = 0.7f))
                    .border(1.dp, glass.glassBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = stringResource(R.string.empty_page_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.overlayTextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun HostedWidgetTile(
    widget: HomeItem.Widget,
    columns: Int,
    rows: Int,
    cellWidth: Dp,
    cellHeight: Dp,
    cellWidthPx: Float,
    cellHeightPx: Float,
    occupiedWithoutSelf: Set<Int>,
    isEditing: Boolean,
    isBeingDragged: Boolean,
    widgetHostManager: WidgetHostManager,
    dragController: DragController,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onResizeCommit: (Int, Int, Int) -> Unit,
    onDropComplete: (DragSource, DropTarget) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalGlassTokens.current
    val haptic = LocalHapticFeedback.current

    val (baseCol, baseRow) = remember(widget.cellIndex, columns) {
        GridGeometry.cellToColRow(widget.cellIndex, columns)
    }

    var previewCol by remember(widget.id, widget.cellIndex) { mutableIntStateOf(baseCol) }
    var previewRow by remember(widget.id, widget.cellIndex) { mutableIntStateOf(baseRow) }
    var previewSpanX by remember(widget.id, widget.spanX) { mutableIntStateOf(widget.spanX.coerceIn(1, columns)) }
    var previewSpanY by remember(widget.id, widget.spanY) { mutableIntStateOf(widget.spanY.coerceIn(1, rows)) }
    var isResizing by remember { mutableStateOf(false) }

    val providerInfo = remember(widget.appWidgetId) {
        widgetHostManager.getAppWidgetInfo(widget.appWidgetId)
    }
    val (minSpanX, minSpanY) = remember(providerInfo, columns, rows) {
        if (providerInfo != null) {
            widgetHostManager.getMinSpanForWidget(
                providerInfo.provider.packageName,
                providerInfo.provider.className,
                columns,
                rows
            )
        } else 1 to 1
    }

    val tileWidthDp = cellWidth * previewSpanX
    val tileHeightDp = cellHeight * previewSpanY

    // Keep Android AppWidgetHostView informed of actual dp dimensions
    LaunchedEffect(widget.appWidgetId, tileWidthDp, tileHeightDp, isResizing) {
        if (!isResizing) {
            widgetHostManager.updateWidgetSize(
                appWidgetId = widget.appWidgetId,
                widthDp = (tileWidthDp - 12.dp).value.toInt().coerceAtLeast(40),
                heightDp = (tileHeightDp - 12.dp).value.toInt().coerceAtLeast(40)
            )
        }
    }

    var moveHandleOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val widgetCd = stringResource(R.string.widget_cd, widget.providerLabel.ifBlank { "App" })

    Box(
        modifier = Modifier
            .offset(x = cellWidth * previewCol, y = cellHeight * previewRow)
            .size(width = tileWidthDp, height = tileHeightDp)
            .graphicsLayer { alpha = if (isBeingDragged) 0.25f else 1f }
            .semantics { contentDescription = widgetCd }
            .testTag("widget_tile_${widget.id}")
    ) {
        val containerShape = RoundedCornerShape(22.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
                .clip(containerShape)
                .border(
                    width = if (isEditing) 2.dp else 0.dp,
                    color = if (isEditing) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = containerShape
                )
        ) {
            if (providerInfo != null) {
                AndroidView(
                    factory = { ctx ->
                        widgetHostManager.getOrCreateHostView(
                            activityContext = context,
                            appWidgetId = widget.appWidgetId,
                            onLongPress = onEnterEditMode
                        ) ?: android.widget.FrameLayout(ctx)
                    },
                    update = { view ->
                        if (view is com.example.util.LauncherAppWidgetHostView) {
                            view.onLongPressWidget = onEnterEditMode
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Graceful fallback if widget provider was removed
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(glass.folderSurface)
                        .border(1.dp, glass.glassBorder, containerShape)
                        .pointerInput(widget.id) {
                            detectTapGestures(onLongPress = { onEnterEditMode() })
                        }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = glass.overlayTextMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.widget_unavailable),
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.overlayTextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Edit overlay scrim so dragging/resizing never misfires widget clicks
            if (isEditing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        .onGloballyPositioned { moveHandleOriginInRoot = it.positionInRoot() }
                        .pointerInput(widget.id, widget.cellIndex, widget.spanX, widget.spanY) {
                            detectDragGestures(
                                onDragStart = { localOffset ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    dragController.beginDrag(
                                        source = DragSource.HomeGridItem(widget),
                                        initialRootOffset = moveHandleOriginInRoot + localOffset
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    dragController.updateDrag(moveHandleOriginInRoot + change.position)
                                },
                                onDragEnd = {
                                    val (src, dropTarget, moved) = dragController.clearDrag()
                                    if (moved && src != null && dropTarget != null) {
                                        onDropComplete(src, dropTarget)
                                        onExitEditMode()
                                    }
                                },
                                onDragCancel = {
                                    dragController.clearDrag()
                                }
                            )
                        }
                )
            }
        }

        // Visual edit controls & 4 resize handles when widget is selected
        if (isEditing) {
            // Floating action bar (Move hint, dimension badge, Delete, Done)
            val pillShape = RoundedCornerShape(50)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-22).dp)
                    .shadow(10.dp, pillShape)
                    .clip(pillShape)
                    .background(glass.folderSurface)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), pillShape)
                    .padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenWith,
                    contentDescription = stringResource(R.string.widget_drag_hint),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.widget_dimensions, previewSpanX, previewSpanY),
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.overlayText
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("widget_delete_button_${widget.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.widget_remove),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onExitEditMode,
                    modifier = Modifier.testTag("widget_done_button_${widget.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = stringResource(R.string.widget_resize_done),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Right resize handle
            ResizeEdgeHandle(
                contentDescription = stringResource(R.string.widget_resize_handle_right),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 14.dp)
                    .testTag("widget_handle_right_${widget.id}"),
                onDragDelta = { _, accX, _ ->
                    isResizing = true
                    val deltaCols = (accX / cellWidthPx).roundToInt()
                    val desiredSpanX = (baseSpanSafe(widget.spanX, columns) + deltaCols).coerceIn(minSpanX, columns - previewCol)
                    if (GridGeometry.fitsAt(previewCol, previewRow, desiredSpanX, previewSpanY, columns, rows, occupiedWithoutSelf)) {
                        previewSpanX = desiredSpanX
                    }
                },
                onDragEnd = {
                    isResizing = false
                    val newCell = GridGeometry.colRowToCell(previewCol, previewRow, columns)
                    onResizeCommit(newCell, previewSpanX, previewSpanY)
                }
            )

            // Left resize handle
            ResizeEdgeHandle(
                contentDescription = stringResource(R.string.widget_resize_handle_left),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-14).dp)
                    .testTag("widget_handle_left_${widget.id}"),
                onDragDelta = { _, accX, _ ->
                    isResizing = true
                    val rightEdge = baseCol + baseSpanSafe(widget.spanX, columns)
                    val deltaCols = (accX / cellWidthPx).roundToInt()
                    val desiredCol = (baseCol + deltaCols).coerceIn(0, (rightEdge - minSpanX).coerceAtLeast(0))
                    val desiredSpanX = (rightEdge - desiredCol).coerceIn(minSpanX, columns)
                    if (GridGeometry.fitsAt(desiredCol, previewRow, desiredSpanX, previewSpanY, columns, rows, occupiedWithoutSelf)) {
                        previewCol = desiredCol
                        previewSpanX = desiredSpanX
                    }
                },
                onDragEnd = {
                    isResizing = false
                    val newCell = GridGeometry.colRowToCell(previewCol, previewRow, columns)
                    onResizeCommit(newCell, previewSpanX, previewSpanY)
                }
            )

            // Bottom resize handle
            ResizeEdgeHandle(
                contentDescription = stringResource(R.string.widget_resize_handle_bottom),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 14.dp)
                    .testTag("widget_handle_bottom_${widget.id}"),
                onDragDelta = { _, _, accY ->
                    isResizing = true
                    val deltaRows = (accY / cellHeightPx).roundToInt()
                    val desiredSpanY = (baseSpanSafe(widget.spanY, rows) + deltaRows).coerceIn(minSpanY, rows - previewRow)
                    if (GridGeometry.fitsAt(previewCol, previewRow, previewSpanX, desiredSpanY, columns, rows, occupiedWithoutSelf)) {
                        previewSpanY = desiredSpanY
                    }
                },
                onDragEnd = {
                    isResizing = false
                    val newCell = GridGeometry.colRowToCell(previewCol, previewRow, columns)
                    onResizeCommit(newCell, previewSpanX, previewSpanY)
                }
            )

            // Top resize handle
            ResizeEdgeHandle(
                contentDescription = stringResource(R.string.widget_resize_handle_top),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-14).dp)
                    .testTag("widget_handle_top_${widget.id}"),
                onDragDelta = { _, _, accY ->
                    isResizing = true
                    val bottomEdge = baseRow + baseSpanSafe(widget.spanY, rows)
                    val deltaRows = (accY / cellHeightPx).roundToInt()
                    val desiredRow = (baseRow + deltaRows).coerceIn(0, (bottomEdge - minSpanY).coerceAtLeast(0))
                    val desiredSpanY = (bottomEdge - desiredRow).coerceIn(minSpanY, rows)
                    if (GridGeometry.fitsAt(previewCol, desiredRow, previewSpanX, desiredSpanY, columns, rows, occupiedWithoutSelf)) {
                        previewRow = desiredRow
                        previewSpanY = desiredSpanY
                    }
                },
                onDragEnd = {
                    isResizing = false
                    val newCell = GridGeometry.colRowToCell(previewCol, previewRow, columns)
                    onResizeCommit(newCell, previewSpanX, previewSpanY)
                }
            )
        }
    }
}

private fun baseSpanSafe(span: Int, limit: Int): Int = span.coerceIn(1, limit)

@Composable
private fun ResizeEdgeHandle(
    contentDescription: String,
    modifier: Modifier = Modifier,
    onDragDelta: (Offset, Float, Float) -> Unit,
    onDragEnd: () -> Unit
) {
    var accX by remember { mutableFloatStateOf(0f) }
    var accY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(48.dp)
            .semantics { this.contentDescription = contentDescription }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        accX = 0f
                        accY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accX += dragAmount.x
                        accY += dragAmount.y
                        onDragDelta(dragAmount, accX, accY)
                    },
                    onDragEnd = {
                        accX = 0f
                        accY = 0f
                        onDragEnd()
                    },
                    onDragCancel = {
                        accX = 0f
                        accY = 0f
                        onDragEnd()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
        )
    }
}
