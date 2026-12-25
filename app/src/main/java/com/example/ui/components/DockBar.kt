package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppInfo
import com.example.model.DragSource
import com.example.model.DropTarget
import com.example.model.HomeItem
import com.example.ui.theme.GlassBackdropBox
import com.example.ui.theme.LocalGlassTokens

@Composable
fun DockBar(
    dockSize: Int,
    dockItems: List<HomeItem>,
    icons: Map<String, ImageBitmap>,
    iconScale: Float,
    compactMode: Boolean,
    desktopLocked: Boolean,
    dragController: DragController,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo, HomeItem) -> Unit,
    onAppSwipeUp: (AppInfo) -> Unit,
    onFolderClick: (Long) -> Unit,
    onDropComplete: (DragSource, DropTarget) -> Unit,
    onRemoveItem: (HomeItem) -> Unit,
    onLockedEditAttempt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val haptic = LocalHapticFeedback.current
    val itemsBySlot = remember(dockItems) { dockItems.associateBy { it.cellIndex } }
    val dockShape = RoundedCornerShape(if (compactMode) 24.dp else 30.dp)
    val dockHeight = if (compactMode) 66.dp else 80.dp
    val slotHeight = if (compactMode) 56.dp else 64.dp
    val baseIconSize = ((if (compactMode) 48.dp else 54.dp) * iconScale).coerceIn(40.dp, 62.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                horizontal = if (compactMode) 12.dp else 16.dp,
                vertical = if (compactMode) 4.dp else 10.dp
            )
            .testTag("launcher_dock")
    ) {
        GlassBackdropBox(
            surfaceColor = glass.dockBackground.copy(alpha = 1f),
            shape = dockShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(dockHeight)
                .border(1.dp, glass.glassBorder, dockShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dockHeight)
                    .padding(horizontal = if (compactMode) 6.dp else 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (slot in 0 until dockSize) {
                    val item = itemsBySlot[slot]
                    val target = DropTarget.DockSlot(slot)
                    val isHovered = dragController.hoveredTarget == target &&
                        dragController.activeSource != null &&
                        dragController.activeSource?.previewWidget == null
                    val isBeingDragged = dragController.activeSource?.itemId != null &&
                        item != null &&
                        dragController.activeSource?.itemId == item.id &&
                        dragController.activeSource?.let { src ->
                            src is DragSource.HomeGridItem && src.item::class == item::class
                        } == true

                    var slotOriginInRoot by remember { mutableStateOf(Offset.Zero) }
                    var menuExpanded by remember { mutableStateOf(false) }

                    val highlightBg by animateColorAsState(
                        targetValue = if (isHovered) glass.dropHighlight else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                        label = "dock_slot_bg"
                    )
                    val highlightBorder by animateColorAsState(
                        targetValue = if (isHovered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                        label = "dock_slot_border"
                    )
                    val slotCd = when (item) {
                        is HomeItem.App -> stringResource(R.string.home_grid_item_cd, item.app.displayLabel)
                        is HomeItem.Folder -> stringResource(R.string.folder_item_cd, item.title, item.apps.size)
                        is HomeItem.Widget -> stringResource(R.string.widget_cd, item.providerLabel)
                        null -> stringResource(R.string.drag_target_dock)
                    }

                    val hasSwipeUp = item is HomeItem.App && !item.app.swipeUpComponentKey.isNullOrBlank()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(slotHeight)
                            .clip(RoundedCornerShape(18.dp))
                            .background(highlightBg)
                            .border(1.5.dp, highlightBorder, RoundedCornerShape(18.dp))
                            .onGloballyPositioned { coords ->
                                slotOriginInRoot = coords.positionInRoot()
                                dragController.registerBounds(target, coords.boundsInRoot())
                            }
                            .semantics { contentDescription = slotCd }
                            .testTag("dock_slot_$slot")
                            .pointerInput(item?.id, item?.let { it::class }) {
                                if (item != null) {
                                    detectTapGestures(
                                        onTap = {
                                            when (item) {
                                                is HomeItem.App -> onAppClick(item.app)
                                                is HomeItem.Folder -> onFolderClick(item.id)
                                                is HomeItem.Widget -> Unit
                                            }
                                        }
                                    )
                                }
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
                                                dragController.beginDrag(
                                                    source = DragSource.HomeGridItem(item),
                                                    initialRootOffset = slotOriginInRoot + localOffset
                                                )
                                            }
                                        },
                                        onDrag = { change, _ ->
                                            if (!desktopLocked) {
                                                change.consume()
                                                dragController.updateDrag(slotOriginInRoot + change.position)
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
                            .pointerInput(item?.id, hasSwipeUp) {
                                if (item is HomeItem.App && hasSwipeUp) {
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
                                            if (accY < -40f) {
                                                change.consume()
                                                fired = true
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onAppSwipeUp(item.app)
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
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        alpha = if (isBeingDragged) 0.25f else 1f
                                    }
                                ) {
                                    when (item) {
                                        is HomeItem.App -> Box(contentAlignment = Alignment.TopCenter) {
                                            AppIconImage(
                                                app = item.app,
                                                iconBitmap = icons[item.app.componentKey],
                                                size = baseIconSize
                                            )
                                            if (hasSwipeUp) {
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
                                            size = baseIconSize
                                        )
                                        is HomeItem.Widget -> Unit
                                    }
                                }

                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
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
