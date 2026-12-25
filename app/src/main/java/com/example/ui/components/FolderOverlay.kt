package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppInfo
import com.example.model.HomeItem
import com.example.ui.theme.LocalGlassTokens

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderOverlay(
    folder: HomeItem.Folder?,
    icons: Map<String, ImageBitmap>,
    onDismiss: () -> Unit,
    onRename: (Long, String) -> Unit,
    onDissolve: (Long) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onMoveAppOut: (Long, AppInfo) -> Unit,
    onAppInfo: (AppInfo) -> Unit
) {
    val glass = LocalGlassTokens.current
    val focusManager = LocalFocusManager.current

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
            LaunchedEffect(folder.title) {
                titleDraft = folder.title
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
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                val cardShape = RoundedCornerShape(30.dp)
                Column(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(glass.folderSurface)
                        .border(1.dp, glass.glassBorder, cardShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .padding(top = 16.dp, bottom = 12.dp, start = 18.dp, end = 18.dp)
                        .testTag("folder_popup_dialog")
                ) {
                    // Editable folder title + close button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            if (titleDraft.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.folder_name_label),
                                    style = MaterialTheme.typography.headlineSmall,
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
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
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
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = glass.glassBorder,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    if (folder.apps.isEmpty()) {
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
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                        ) {
                            items(
                                items = folder.apps,
                                key = { it.componentKey }
                            ) { app ->
                                var itemMenuExpanded by remember { mutableStateOf(false) }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .combinedClickable(
                                            onClick = {
                                                onDismiss()
                                                onAppClick(app)
                                            },
                                            onLongClick = { itemMenuExpanded = true }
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
                                            size = 54.dp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LauncherIconLabel(
                                            text = app.label,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = itemMenuExpanded,
                                        onDismissRequest = { itemMenuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.remove_from_folder)) },
                                            onClick = {
                                                itemMenuExpanded = false
                                                onMoveAppOut(folder.id, app)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.app_info)) },
                                            onClick = {
                                                itemMenuExpanded = false
                                                onAppInfo(app)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.apps_count, folder.apps.size),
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
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(stringResource(R.string.dissolve_folder))
                        }
                    }
                }
            }
        }
    }
}
