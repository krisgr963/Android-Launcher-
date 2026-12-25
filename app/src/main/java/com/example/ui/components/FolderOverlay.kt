package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.AppInfo
import com.example.model.FolderStyle
import com.example.model.FolderTint
import com.example.model.HomeItem
import com.example.ui.theme.GlassBackdropBox
import com.example.ui.theme.LocalGlassTokens

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderOverlay(
    folder: HomeItem.Folder?,
    icons: Map<String, ImageBitmap>,
    onDismiss: () -> Unit,
    onRename: (Long, String) -> Unit,
    onUpdateAppearance: (Long, FolderStyle, FolderTint, Boolean, Boolean) -> Unit,
    onReorderApps: (Long, List<String>) -> Unit,
    onDissolve: (Long) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo, Long) -> Unit
) {
    val glass = LocalGlassTokens.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current

    if (folder != null) {
        BackHandler { onDismiss() }
    }

    AnimatedVisibility(
        visible = folder != null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        if (folder != null) {
            var titleDraft by remember(folder.id) { mutableStateOf(folder.title) }
            var showCustomize by remember(folder.id) { mutableStateOf(false) }
            var isArrangeMode by remember(folder.id) { mutableStateOf(false) }
            var localApps by remember(folder.id, folder.apps) { mutableStateOf(folder.apps) }
            val cellBounds = remember(folder.id) { mutableStateMapOf<String, Rect>() }
            var draggingKey by remember(folder.id) { mutableStateOf<String?>(null) }
            var dragOffset by remember(folder.id) { mutableStateOf(Offset.Zero) }
            var dragOriginInRoot by remember(folder.id) { mutableStateOf(Offset.Zero) }

            LaunchedEffect(folder.title) {
                titleDraft = folder.title
            }

            fun moveApp(fromIndex: Int, toIndex: Int) {
                if (fromIndex !in localApps.indices || toIndex !in localApps.indices || fromIndex == toIndex) return
                val mutable = localApps.toMutableList()
                val item = mutable.removeAt(fromIndex)
                mutable.add(toIndex, item)
                localApps = mutable
                onReorderApps(folder.id, mutable.map { it.componentKey })
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (titleDraft.trim().isNotEmpty() && titleDraft.trim() != folder.title) {
                                onRename(folder.id, titleDraft.trim())
                            }
                            onDismiss()
                        }
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                val cardShape = RoundedCornerShape(30.dp)
                GlassBackdropBox(
                    surfaceColor = glass.folderSurface.copy(alpha = 1f),
                    shape = cardShape,
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        .fillMaxWidth()
                        .border(
                            width = if (folder.tint == FolderTint.DEFAULT) 1.dp else 1.5.dp,
                            color = folderTintBorderColor(folder.tint),
                            shape = cardShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 10.dp, start = 16.dp, end = 16.dp)
                            .testTag("folder_popup_dialog")
                    ) {
                        // Header: editable title + Pin, Style, Arrange, Close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                if (titleDraft.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.folder_name_label),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = glass.overlayTextMuted
                                    )
                                }
                                BasicTextField(
                                    value = titleDraft,
                                    onValueChange = { updated ->
                                        titleDraft = updated
                                        if (updated.trim().isNotEmpty()) {
                                            onRename(folder.id, updated.trim())
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        color = glass.overlayText
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            onRename(folder.id, titleDraft.trim())
                                            focusManager.clearFocus()
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("folder_title_input")
                                )
                            }
                            IconButton(
                                onClick = {
                                    onUpdateAppearance(
                                        folder.id,
                                        folder.style,
                                        folder.tint,
                                        folder.isCoverMode,
                                        !folder.isPinnedInSearch
                                    )
                                },
                                modifier = Modifier.testTag("folder_pin_search_button")
                            ) {
                                Icon(
                                    imageVector = if (folder.isPinnedInSearch) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = stringResource(
                                        if (folder.isPinnedInSearch) R.string.folder_pinned_search
                                        else R.string.folder_pin_search
                                    ),
                                    tint = if (folder.isPinnedInSearch) MaterialTheme.colorScheme.primary else glass.overlayTextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { showCustomize = !showCustomize },
                                modifier = Modifier.testTag("folder_customize_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = stringResource(R.string.folder_customize),
                                    tint = if (showCustomize) MaterialTheme.colorScheme.primary else glass.overlayTextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { isArrangeMode = !isArrangeMode },
                                modifier = Modifier.testTag("folder_arrange_button")
                            ) {
                                Icon(
                                    imageVector = if (isArrangeMode) Icons.Outlined.Check else Icons.Outlined.SwapHoriz,
                                    contentDescription = stringResource(
                                        if (isArrangeMode) R.string.folder_reorder_done
                                        else R.string.folder_reorder
                                    ),
                                    tint = if (isArrangeMode) MaterialTheme.colorScheme.primary else glass.overlayTextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (titleDraft.trim().isNotEmpty()) {
                                        onRename(folder.id, titleDraft.trim())
                                    }
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("folder_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = glass.overlayTextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Collapsible folder customization controls: Cover Mode, Style, Tint
                        AnimatedVisibility(
                            visible = showCustomize,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = stringResource(R.string.folder_cover_mode),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = glass.overlayText
                                        )
                                        Text(
                                            text = stringResource(R.string.folder_cover_mode_desc),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.overlayTextMuted
                                        )
                                    }
                                    Switch(
                                        checked = folder.isCoverMode,
                                        onCheckedChange = { cover ->
                                            onUpdateAppearance(
                                                folder.id,
                                                folder.style,
                                                folder.tint,
                                                cover,
                                                folder.isPinnedInSearch
                                            )
                                        },
                                        modifier = Modifier.testTag("folder_cover_mode_switch")
                                    )
                                }

                                Text(
                                    text = stringResource(R.string.folder_style),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.overlayTextMuted
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FolderStyle.entries.forEach { style ->
                                        val labelRes = when (style) {
                                            FolderStyle.GRID -> R.string.folder_style_grid
                                            FolderStyle.STACK -> R.string.folder_style_stack
                                            FolderStyle.FAN -> R.string.folder_style_fan
                                            FolderStyle.CIRCLE -> R.string.folder_style_circle
                                        }
                                        FilterChip(
                                            selected = folder.style == style,
                                            onClick = {
                                                onUpdateAppearance(
                                                    folder.id,
                                                    style,
                                                    folder.tint,
                                                    folder.isCoverMode,
                                                    folder.isPinnedInSearch
                                                )
                                            },
                                            label = { Text(stringResource(labelRes)) },
                                            modifier = Modifier.testTag("folder_style_${style.name.lowercase()}")
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.folder_tint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.overlayTextMuted
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FolderTint.entries.forEach { tint ->
                                        val selected = folder.tint == tint
                                        val swatch = folderTintSwatchColor(tint)
                                        val cd = "Folder tint ${tint.name.lowercase()}"
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    onUpdateAppearance(
                                                        folder.id,
                                                        folder.style,
                                                        tint,
                                                        folder.isCoverMode,
                                                        folder.isPinnedInSearch
                                                    )
                                                }
                                                .semantics { contentDescription = cd }
                                                .testTag("folder_tint_${tint.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch.copy(alpha = if (tint == FolderTint.DEFAULT) 0.45f else 0.9f))
                                                    .border(
                                                        width = if (selected) 2.5.dp else 1.dp,
                                                        color = if (selected) glass.overlayText else glass.glassBorder,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = glass.glassBorder,
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )

                        if (localApps.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.folder_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.overlayTextMuted
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp)
                            ) {
                                itemsIndexed(
                                    items = localApps,
                                    key = { _, app -> app.componentKey }
                                ) { index, app ->
                                    val isDraggingThis = draggingKey == app.componentKey
                                    var itemOrigin by remember { mutableStateOf(Offset.Zero) }
                                    Box(
                                        modifier = Modifier
                                            .zIndex(if (isDraggingThis) 2f else 0f)
                                            .graphicsLayer {
                                                if (isDraggingThis) {
                                                    translationX = dragOffset.x
                                                    translationY = dragOffset.y
                                                    scaleX = 1.08f
                                                    scaleY = 1.08f
                                                    alpha = 0.92f
                                                }
                                            }
                                            .onGloballyPositioned { coords ->
                                                itemOrigin = coords.positionInRoot()
                                                cellBounds[app.componentKey] = coords.boundsInRoot()
                                            }
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(
                                                if (isArrangeMode) {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                                } else Color.Transparent
                                            )
                                            .border(
                                                width = if (isDraggingThis) 1.5.dp else 0.dp,
                                                color = if (isDraggingThis) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                            .pointerInput(isArrangeMode, app.componentKey, localApps.size) {
                                                if (!isArrangeMode) return@pointerInput
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        draggingKey = app.componentKey
                                                        dragOriginInRoot = itemOrigin
                                                        dragOffset = Offset.Zero
                                                    },
                                                    onDrag = { change, amount ->
                                                        change.consume()
                                                        dragOffset += amount
                                                        val pointer = itemOrigin + change.position
                                                        val currentIdx = localApps.indexOfFirst { it.componentKey == app.componentKey }
                                                        val targetEntry = cellBounds.entries.firstOrNull { (k, rect) ->
                                                            k != app.componentKey && rect.contains(pointer)
                                                        }
                                                        if (targetEntry != null && currentIdx >= 0) {
                                                            val targetIdx = localApps.indexOfFirst { it.componentKey == targetEntry.key }
                                                            if (targetIdx >= 0 && targetIdx != currentIdx) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                moveApp(currentIdx, targetIdx)
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        draggingKey = null
                                                        dragOffset = Offset.Zero
                                                    },
                                                    onDragCancel = {
                                                        draggingKey = null
                                                        dragOffset = Offset.Zero
                                                    }
                                                )
                                            }
                                            .combinedClickable(
                                                onClick = {
                                                    if (!isArrangeMode) {
                                                        onDismiss()
                                                        onAppClick(app)
                                                    }
                                                },
                                                onLongClick = {
                                                    if (!isArrangeMode) {
                                                        onAppLongClick(app, folder.id)
                                                    }
                                                }
                                            )
                                            .padding(vertical = 8.dp, horizontal = 4.dp)
                                            .testTag("folder_app_${app.packageName}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            AppIconImage(
                                                app = app,
                                                iconBitmap = icons[app.componentKey],
                                                size = if (isArrangeMode) 46.dp else 54.dp
                                            )
                                            Spacer(modifier = Modifier.height(5.dp))
                                            LauncherIconLabel(
                                                text = app.displayLabel,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            if (isArrangeMode) {
                                                Row(
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    IconButton(
                                                        onClick = { moveApp(index, index - 1) },
                                                        enabled = index > 0,
                                                        modifier = Modifier.testTag("folder_move_left_$index")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                                            contentDescription = stringResource(R.string.folder_move_left_cd, app.displayLabel),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { moveApp(index, index + 1) },
                                                        enabled = index < localApps.lastIndex,
                                                        modifier = Modifier.testTag("folder_move_right_$index")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                            contentDescription = stringResource(R.string.folder_move_right_cd, app.displayLabel),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.apps_count, localApps.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.overlayTextMuted,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                            TextButton(
                                onClick = { onDissolve(folder.id) },
                                modifier = Modifier.testTag("folder_ungroup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.UnfoldMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.dissolve_folder))
                            }
                        }
                    }
                }
            }
        }
    }
}
