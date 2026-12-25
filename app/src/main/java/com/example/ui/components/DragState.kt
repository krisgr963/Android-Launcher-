package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DragSource
import com.example.model.DropTarget
import com.example.model.HomeItem
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.hypot
import kotlin.math.roundToInt

@Stable
class DragController {
    var activeSource by mutableStateOf<DragSource?>(null)
        private set

    var startPositionInRoot by mutableStateOf(Offset.Zero)
        private set

    var pointerInRoot by mutableStateOf(Offset.Zero)
        private set

    var hasMovedPastSlop by mutableStateOf(false)
        private set

    var hoveredTarget by mutableStateOf<DropTarget?>(null)
        private set

    val targetBounds = mutableStateMapOf<DropTarget, Rect>()

    fun beginDrag(source: DragSource, initialRootOffset: Offset) {
        activeSource = source
        startPositionInRoot = initialRootOffset
        pointerInRoot = initialRootOffset
        hasMovedPastSlop = false
        hoveredTarget = findTargetAt(initialRootOffset)
    }

    fun updateDrag(rootOffset: Offset, touchSlopPx: Float = 24f) {
        if (activeSource == null) return
        pointerInRoot = rootOffset
        val dist = hypot(
            (rootOffset.x - startPositionInRoot.x).toDouble(),
            (rootOffset.y - startPositionInRoot.y).toDouble()
        ).toFloat()
        if (dist >= touchSlopPx) {
            hasMovedPastSlop = true
        }
        hoveredTarget = findTargetAt(rootOffset)
    }

    fun registerBounds(target: DropTarget, rect: Rect) {
        targetBounds[target] = rect
    }

    fun unregisterPageBounds(pageId: Long) {
        val toRemove = targetBounds.keys.filter { it is DropTarget.GridCell && it.pageId == pageId }
        toRemove.forEach { targetBounds.remove(it) }
    }

    fun unregisterDockBounds(slotRange: IntRange? = null) {
        val toRemove = targetBounds.keys.filter {
            it is DropTarget.DockSlot && (slotRange == null || it.slotIndex in slotRange)
        }
        toRemove.forEach { targetBounds.remove(it) }
    }

    fun findTargetAt(point: Offset): DropTarget? {
        val isDraggingWidget = activeSource?.previewWidget != null
        val candidates = if (isDraggingWidget) {
            targetBounds.entries.filter { it.key is DropTarget.GridCell }
        } else {
            targetBounds.entries.toList()
        }
        candidates.firstOrNull { (_, rect) -> rect.contains(point) }?.let { return it.key }
        return candidates
            .minByOrNull { (_, rect) ->
                val dx = (rect.center.x - point.x)
                val dy = (rect.center.y - point.y)
                dx * dx + dy * dy
            }
            ?.takeIf { (_, rect) -> rect.inflate(36f).contains(point) }
            ?.key
    }

    fun clearDrag(): Triple<DragSource?, DropTarget?, Boolean> {
        val result = Triple(activeSource, hoveredTarget, hasMovedPastSlop)
        activeSource = null
        hoveredTarget = null
        hasMovedPastSlop = false
        return result
    }
}

@Composable
fun DragFloatingOverlay(
    controller: DragController,
    icons: Map<String, ImageBitmap>,
    hoveredExistingItem: HomeItem?,
    modifier: Modifier = Modifier
) {
    val source = controller.activeSource
    val density = LocalDensity.current
    val glass = LocalGlassTokens.current
    val iconSize = 62.dp
    val halfPx = with(density) { (iconSize / 2).toPx() }
    val hintOffsetPx = with(density) { 58.dp.toPx() }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = source != null,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f)
        ) {
            if (source != null) {
                val previewWidget = source.previewWidget
                val previewFolder = source.previewFolder
                val previewApp = source.previewApp

                if (previewWidget != null) {
                    Row(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (controller.pointerInRoot.x - with(density) { 78.dp.toPx() }).roundToInt(),
                                    y = (controller.pointerInRoot.y - with(density) { 30.dp.toPx() }).roundToInt()
                                )
                            }
                            .shadow(16.dp, RoundedCornerShape(22.dp))
                            .background(glass.folderSurface, RoundedCornerShape(22.dp))
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${previewWidget.providerLabel.ifBlank { "Widget" }} (${previewWidget.spanX}×${previewWidget.spanY})",
                            style = MaterialTheme.typography.titleSmall,
                            color = glass.overlayText
                        )
                    }
                } else {
                    val hintText = when {
                        previewApp != null && hoveredExistingItem is HomeItem.App &&
                            hoveredExistingItem.id != source.itemId -> {
                            stringResource(R.string.drag_drop_hint_folder)
                        }
                        previewApp != null && hoveredExistingItem is HomeItem.Folder -> {
                            stringResource(R.string.drag_drop_hint_add_folder)
                        }
                        else -> null
                    }

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (controller.pointerInRoot.x - halfPx).roundToInt(),
                                    y = (controller.pointerInRoot.y - halfPx).roundToInt()
                                )
                            }
                            .graphicsLayer {
                                scaleX = 1.14f
                                scaleY = 1.14f
                                alpha = 0.94f
                            }
                            .shadow(16.dp, RoundedCornerShape(18.dp))
                    ) {
                        if (previewFolder != null) {
                            FolderPreviewIcon(
                                apps = previewFolder.apps,
                                icons = icons,
                                size = iconSize,
                                style = previewFolder.style,
                                tint = previewFolder.tint,
                                isCoverMode = previewFolder.isCoverMode
                            )
                        } else if (previewApp != null) {
                            AppIconImage(
                                app = previewApp,
                                iconBitmap = icons[previewApp.componentKey],
                                size = iconSize
                            )
                        }
                    }

                    if (hintText != null && controller.hasMovedPastSlop) {
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (controller.pointerInRoot.x - halfPx * 1.4f).roundToInt(),
                                        y = (controller.pointerInRoot.y - halfPx - hintOffsetPx).roundToInt()
                                    )
                                }
                                .background(glass.folderSurface, RoundedCornerShape(50))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = hintText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
