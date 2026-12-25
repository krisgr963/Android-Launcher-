package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiNotesResult
import com.example.model.DashboardData
import com.example.model.DeviceStatus
import com.example.ui.theme.GlassBackdropBox
import com.example.ui.theme.LocalGlassTokens

@Composable
fun DashboardPage(
    dashboardData: DashboardData,
    deviceStatus: DeviceStatus,
    compactMode: Boolean,
    isOrganizingNotes: Boolean,
    notesAiResult: AiNotesResult,
    onNoteChange: (String) -> Unit,
    onOrganizeNotes: (String) -> Unit,
    onClearNotesAiResult: () -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDeleteChecklistItem: (String) -> Unit,
    onBatteryClick: () -> Unit,
    onStorageClick: () -> Unit,
    onWifiClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    var localNote by remember { mutableStateOf(dashboardData.noteText) }
    var newTaskText by remember { mutableStateOf("") }

    // Sync restored or externally updated note text without clobbering active typing
    LaunchedEffect(dashboardData.noteText) {
        if (localNote != dashboardData.noteText && dashboardData.noteText.isNotEmpty() && localNote.isEmpty()) {
            localNote = dashboardData.noteText
        } else if (dashboardData.noteText.isEmpty() && localNote.isEmpty()) {
            localNote = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = if (compactMode) 12.dp else 18.dp,
                vertical = if (compactMode) 4.dp else 8.dp
            )
            .testTag("dashboard_page"),
        verticalArrangement = Arrangement.spacedBy(if (compactMode) 8.dp else 12.dp)
    ) {
        // Compact Device Status Strip
        DeviceStatusStrip(
            status = deviceStatus,
            onBatteryClick = onBatteryClick,
            onStorageClick = onStorageClick,
            onWifiClick = onWifiClick
        )

        // Auto-saved Quick Notes Card
        val cardShape = RoundedCornerShape(24.dp)
        GlassBackdropBox(
            surfaceColor = glass.folderSurface.copy(alpha = 1f),
            shape = cardShape,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, glass.glassBorder, cardShape)
                .testTag("dashboard_notes_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compactMode) 12.dp else 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.dashboard_notes_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.overlayText
                        )
                    }
                    Text(
                        text = stringResource(R.string.dashboard_autosaved),
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.overlayTextMuted
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.35f))
                        .padding(12.dp)
                ) {
                    if (localNote.isEmpty()) {
                        Text(
                            text = stringResource(R.string.dashboard_notes_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.overlayTextMuted
                        )
                    }
                    BasicTextField(
                        value = localNote,
                        onValueChange = { updated ->
                            localNote = updated
                            onNoteChange(updated)
                            if (notesAiResult !is AiNotesResult.Idle) {
                                onClearNotesAiResult()
                            }
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = glass.overlayText),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        minLines = 3,
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_notes_input")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val feedbackModifier = Modifier.weight(1f).padding(end = 8.dp)
                    when (notesAiResult) {
                        is AiNotesResult.Idle -> Spacer(modifier = feedbackModifier)
                        is AiNotesResult.Success -> Text(
                            text = stringResource(R.string.dashboard_checklist_organized, notesAiResult.addedCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = feedbackModifier.testTag("dashboard_notes_ai_success")
                        )
                        is AiNotesResult.Error -> Text(
                            text = aiErrorMessage(notesAiResult.errorKind, notesAiResult.httpCode),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = feedbackModifier.testTag("dashboard_notes_ai_error")
                        )
                    }

                    TextButton(
                        onClick = { onOrganizeNotes(localNote) },
                        enabled = !isOrganizingNotes,
                        modifier = Modifier.testTag("dashboard_organize_checklist_button")
                    ) {
                        if (isOrganizingNotes) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.dashboard_organizing),
                                style = MaterialTheme.typography.labelMedium
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.dashboard_organize_checklist),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // Auto-saved Checklist Card
        GlassBackdropBox(
            surfaceColor = glass.folderSurface.copy(alpha = 1f),
            shape = cardShape,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, glass.glassBorder, cardShape)
                .testTag("dashboard_checklist_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compactMode) 12.dp else 16.dp)
            ) {
                val doneCount = dashboardData.checklist.count { it.checked }
                val totalCount = dashboardData.checklist.size

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Checklist,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.dashboard_checklist_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.overlayText
                        )
                    }
                    if (totalCount > 0) {
                        Text(
                            text = stringResource(R.string.dashboard_checklist_progress, doneCount, totalCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Add new checklist item row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.35f))
                        .padding(start = 12.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                        if (newTaskText.isEmpty()) {
                            Text(
                                text = stringResource(R.string.dashboard_checklist_add_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.overlayTextMuted
                            )
                        }
                        BasicTextField(
                            value = newTaskText,
                            onValueChange = { newTaskText = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = glass.overlayText),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val trimmed = newTaskText.trim()
                                    if (trimmed.isNotEmpty()) {
                                        onAddChecklistItem(trimmed)
                                        newTaskText = ""
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_checklist_input")
                        )
                    }
                    IconButton(
                        onClick = {
                            val trimmed = newTaskText.trim()
                            if (trimmed.isNotEmpty()) {
                                onAddChecklistItem(trimmed)
                                newTaskText = ""
                            }
                        },
                        modifier = Modifier.testTag("dashboard_checklist_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.dashboard_checklist_add_cd),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (dashboardData.checklist.isEmpty()) {
                    Text(
                        text = stringResource(R.string.dashboard_checklist_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.overlayTextMuted,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                } else {
                    dashboardData.checklist.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleChecklistItem(item.id) }
                                .padding(vertical = 2.dp)
                                .testTag("dashboard_checklist_item_$idx"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.checked,
                                onCheckedChange = { onToggleChecklistItem(item.id) }
                            )
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (item.checked) glass.overlayTextMuted else glass.overlayText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteChecklistItem(item.id) },
                                modifier = Modifier.testTag("dashboard_checklist_delete_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.dashboard_checklist_delete_cd),
                                    tint = glass.overlayTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < dashboardData.checklist.lastIndex) {
                            HorizontalDivider(
                                color = glass.glassBorder,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun DeviceStatusStrip(
    status: DeviceStatus,
    onBatteryClick: () -> Unit,
    onStorageClick: () -> Unit,
    onWifiClick: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val stripShape = RoundedCornerShape(20.dp)
    val storageProgress = if (status.storageTotalGb > 0f) {
        (status.storageUsedGb / status.storageTotalGb).coerceIn(0f, 1f)
    } else 0f

    GlassBackdropBox(
        surfaceColor = glass.folderSurface.copy(alpha = 1f),
        shape = stripShape,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, glass.glassBorder, stripShape)
            .testTag("dashboard_status_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Battery pill
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onBatteryClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("dashboard_status_battery"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (status.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                    contentDescription = stringResource(R.string.dashboard_status_battery),
                    tint = if (status.isCharging || status.batteryPercent > 20) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${status.batteryPercent}%",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.overlayText
                )
                Text(
                    text = if (status.isCharging) stringResource(R.string.dashboard_status_charging) else stringResource(R.string.dashboard_status_battery),
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.overlayTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Storage pill
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onStorageClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("dashboard_status_storage"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storage,
                    contentDescription = stringResource(R.string.dashboard_status_storage),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                val storageText = if (status.storageTotalGb > 0f) {
                    stringResource(
                        R.string.dashboard_status_storage_value,
                        status.storageUsedGb,
                        status.storageTotalGb
                    )
                } else {
                    "—"
                }
                Text(
                    text = storageText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.overlayText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { storageProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = glass.glassBorder
                )
            }

            // Wi-Fi pill
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onWifiClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("dashboard_status_wifi"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = if (status.isWifiConnected) Icons.Outlined.Wifi else Icons.Outlined.WifiOff,
                    contentDescription = stringResource(R.string.cmd_wifi),
                    tint = if (status.isWifiConnected) MaterialTheme.colorScheme.primary else glass.overlayTextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (status.isWifiConnected) stringResource(R.string.dashboard_status_wifi_on) else stringResource(R.string.dashboard_status_wifi_off),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.overlayText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.cmd_wifi),
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.overlayTextMuted,
                    maxLines = 1
                )
            }
        }
    }
}
