package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shortcut
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppInfo
import com.example.model.AppShortcutInfo
import com.example.model.ContactMatch
import com.example.model.HomeItem
import com.example.model.OfflineIntentMatch
import com.example.model.OfflineIntentType
import com.example.model.SystemCommandMatch
import com.example.model.SystemCommandType
import com.example.model.UniversalSearchState
import com.example.model.WebSearchEngine
import com.example.ui.theme.GlassBackdropBox
import com.example.ui.theme.LocalGlassTokens

@Composable
fun UniversalSearchPanel(
    state: UniversalSearchState,
    icons: Map<String, ImageBitmap>,
    isContactsPermissionGranted: Boolean,
    onCopyMathResult: (String) -> Unit,
    onExecuteOfflineIntent: (OfflineIntentMatch) -> Unit,
    onAskAi: (String) -> Unit,
    onExecuteCommand: (SystemCommandType) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onShortcutClick: (AppShortcutInfo) -> Unit,
    onFolderClick: (Long) -> Unit,
    onCallContact: (ContactMatch) -> Unit,
    onSmsContact: (ContactMatch) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onWebSearch: (String) -> Unit,
    webSearchEngine: WebSearchEngine = WebSearchEngine.GOOGLE,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val panelShape = RoundedCornerShape(22.dp)
    val queryLower = state.query.trim().lowercase()
    val filteredPinnedFolders = if (queryLower.isEmpty()) {
        state.pinnedFolders
    } else {
        state.pinnedFolders.filter { it.title.lowercase().contains(queryLower) }
    }
    val filteredPinnedApps = if (queryLower.isEmpty()) {
        state.pinnedApps
    } else {
        state.pinnedApps.filter { it.displayLabel.lowercase().contains(queryLower) }
    }
    val hasLocalMatches = state.mathResult != null ||
        state.offlineIntent != null ||
        state.commands.isNotEmpty() ||
        filteredPinnedFolders.isNotEmpty() ||
        filteredPinnedApps.isNotEmpty() ||
        state.apps.isNotEmpty() ||
        state.shortcuts.isNotEmpty() ||
        state.folders.isNotEmpty() ||
        state.contacts.isNotEmpty()

    GlassBackdropBox(
        surfaceColor = glass.folderSurface.copy(alpha = 1f),
        shape = panelShape,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, glass.glassBorder, panelShape)
            .testTag("search_results_panel")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
        ) {
            // 0a. Local Offline Intent Quick Action
            val intentMatch = state.offlineIntent
            if (intentMatch != null) {
                item(key = "offline_intent") {
                    SearchSectionLabel(stringResource(R.string.ai_intent_section))
                    OfflineIntentRow(
                        match = intentMatch,
                        onClick = { onExecuteOfflineIntent(intentMatch) }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // 0b. Discreet "Ask AI" chip
            if (state.strippedAiPrompt.isNotBlank()) {
                item(key = "ask_ai_chip_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = { onAskAi(state.query) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.ai_ask_chip),
                                    color = glass.overlayText
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ),
                            border = AssistChipDefaults.assistChipBorder(
                                enabled = true,
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.testTag("search_ask_ai_chip")
                        )
                        if (state.isAiPrefixQuery) {
                            Text(
                                text = state.strippedAiPrompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.overlayTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.ai_ask_prompt_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.overlayTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else if (state.isAiPrefixQuery) {
                item(key = "ask_ai_prefix_hint") {
                    Text(
                        text = stringResource(R.string.ai_ask_prompt_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.overlayTextMuted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            // 1. Inline Math Result
            val math = state.mathResult
            if (math != null) {
                item(key = "math_result") {
                    SearchSectionLabel(stringResource(R.string.search_section_math))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { onCopyMathResult(math.formattedResult) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("search_math_result_card"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Calculate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "= ${math.formattedResult}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = glass.overlayText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${math.expression}  •  ${stringResource(R.string.search_math_copy_hint)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.overlayTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.search_math_copy_hint),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // 2. Quick System Command Chips
            if (state.commands.isNotEmpty()) {
                item(key = "system_commands") {
                    SearchSectionLabel(stringResource(R.string.search_section_commands))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.commands.forEach { cmd ->
                            CommandActionChip(
                                command = cmd,
                                onClick = { onExecuteCommand(cmd.type) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // 2b. Pinned Folders & Favorite Apps
            if (filteredPinnedFolders.isNotEmpty() || filteredPinnedApps.isNotEmpty()) {
                item(key = "pinned_header") {
                    SearchSectionLabel(stringResource(R.string.search_section_pinned))
                }
                items(
                    count = filteredPinnedFolders.size,
                    key = { idx -> "pinned_folder_${filteredPinnedFolders[idx].id}" }
                ) { idx ->
                    val folder = filteredPinnedFolders[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onFolderClick(folder.id) }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("search_pinned_folder_$idx"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FolderPreviewIcon(
                            apps = folder.apps,
                            icons = icons,
                            size = 36.dp,
                            style = folder.style,
                            tint = folder.tint,
                            isCoverMode = folder.isCoverMode
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.overlayText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.apps_count, folder.apps.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.overlayTextMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ArrowOutward,
                            contentDescription = folder.title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                val shownPinnedApps = filteredPinnedApps.take(4)
                items(
                    count = shownPinnedApps.size,
                    key = { idx -> "pinned_app_${shownPinnedApps[idx].componentKey}" }
                ) { idx ->
                    val app = shownPinnedApps[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAppClick(app) }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("search_pinned_app_$idx"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(
                            app = app,
                            iconBitmap = icons[app.componentKey],
                            size = 36.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = app.displayLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = glass.overlayText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowOutward,
                            contentDescription = app.displayLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 3. Installed Apps
            if (state.apps.isNotEmpty()) {
                item(key = "apps_header") {
                    SearchSectionLabel(stringResource(R.string.search_section_apps))
                }
                val topApps = state.apps.take(6)
                items(
                    count = topApps.size,
                    key = { idx -> "app_${topApps[idx].componentKey}" }
                ) { idx ->
                    val app = topApps[idx]
                    val isTop = idx == 0 && state.mathResult == null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAppClick(app) }
                            .background(
                                if (isTop) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                            )
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("search_result_item_$idx"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(
                            app = app,
                            iconBitmap = icons[app.componentKey],
                            size = 36.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.overlayText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isTop) {
                                Text(
                                    text = "Enter to launch",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ArrowOutward,
                            contentDescription = stringResource(R.string.launch_top_match, app.displayLabel),
                            tint = if (isTop) MaterialTheme.colorScheme.primary else glass.overlayTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (idx < topApps.lastIndex) {
                        HorizontalDivider(
                            color = glass.glassBorder,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            // 4. App Shortcuts
            if (state.shortcuts.isNotEmpty()) {
                item(key = "shortcuts_header") {
                    SearchSectionLabel(stringResource(R.string.search_section_shortcuts))
                }
                val topShortcuts = state.shortcuts.take(4)
                items(
                    count = topShortcuts.size,
                    key = { idx -> "sc_${topShortcuts[idx].shortcut.packageName}_${topShortcuts[idx].shortcut.id}" }
                ) { idx ->
                    val match = topShortcuts[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onShortcutClick(match.shortcut) }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("search_shortcut_item_$idx"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(
                            app = match.parentApp,
                            iconBitmap = icons[match.parentApp.componentKey],
                            size = 32.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = match.shortcut.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.overlayText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = match.parentApp.displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.overlayTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Shortcut,
                            contentDescription = null,
                            tint = glass.overlayTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 5. Local Folders
            if (state.folders.isNotEmpty()) {
                item(key = "folders_header") {
                    SearchSectionLabel(stringResource(R.string.search_section_folders))
                }
                val topFolders = state.folders.take(4)
                items(
                    count = topFolders.size,
                    key = { idx -> "folder_${topFolders[idx].id}" }
                ) { idx ->
                    val folder: HomeItem.Folder = topFolders[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onFolderClick(folder.id) }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("search_folder_item_$idx"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FolderPreviewIcon(
                            apps = folder.apps,
                            icons = icons,
                            size = 36.dp,
                            style = folder.style,
                            tint = folder.tint,
                            isCoverMode = folder.isCoverMode
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.overlayText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.apps_count, folder.apps.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.overlayTextMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ArrowOutward,
                            contentDescription = folder.title,
                            tint = glass.overlayTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 6. Contacts (permission-gated)
            if (state.contacts.isNotEmpty()) {
                item(key = "contacts_header") {
                    SearchSectionLabel(stringResource(R.string.search_section_contacts))
                }
                items(
                    count = state.contacts.size,
                    key = { idx -> "contact_${state.contacts[idx].id}_${state.contacts[idx].phoneNumber}" }
                ) { idx ->
                    val contact = state.contacts[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            .testTag("search_contact_item_$idx"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = contact.displayName.firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.overlayText
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = glass.overlayText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = contact.phoneNumber,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.overlayTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onCallContact(contact) },
                            modifier = Modifier.testTag("search_contact_call_$idx")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Call,
                                contentDescription = stringResource(R.string.search_contacts_call, contact.displayName),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { onSmsContact(contact) },
                            modifier = Modifier.testTag("search_contact_sms_$idx")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Message,
                                contentDescription = stringResource(R.string.search_contacts_sms, contact.displayName),
                                tint = glass.overlayText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else if (!isContactsPermissionGranted && state.query.trim().length >= 2 && state.mathResult == null) {
                item(key = "contacts_permission_prompt") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRequestContactsPermission)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("search_enable_contacts_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonSearch,
                            contentDescription = null,
                            tint = glass.overlayTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.search_contacts_enable),
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.overlayTextMuted
                        )
                    }
                }
            }

            if (!hasLocalMatches && !state.isAiPrefixQuery) {
                item(key = "no_matches") {
                    Text(
                        text = stringResource(R.string.no_apps_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.overlayTextMuted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            // 7. Always-available fallback Web Search row
            item(key = "web_search_fallback") {
                HorizontalDivider(
                    color = glass.glassBorder,
                    thickness = 0.75.dp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onWebSearch(state.query) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("search_web_fallback_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    val engineLabelRes = when (webSearchEngine) {
                        WebSearchEngine.GOOGLE -> R.string.engine_google
                        WebSearchEngine.DUCKDUCKGO -> R.string.engine_duckduckgo
                        WebSearchEngine.BRAVE -> R.string.engine_brave
                        WebSearchEngine.BING -> R.string.engine_bing
                        WebSearchEngine.STARTPAGE -> R.string.engine_startpage
                    }
                    Text(
                        text = stringResource(
                            R.string.search_web_fallback_engine,
                            stringResource(engineLabelRes),
                            state.query.trim()
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.overlayText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowOutward,
                        contentDescription = null,
                        tint = glass.overlayTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun CommandActionChip(
    command: SystemCommandMatch,
    onClick: () -> Unit
) {
    val labelRes = when (command.type) {
        SystemCommandType.WIFI -> R.string.cmd_wifi
        SystemCommandType.BLUETOOTH -> R.string.cmd_bluetooth
        SystemCommandType.FLASHLIGHT -> if (command.isActive) R.string.cmd_flashlight_on else R.string.cmd_flashlight_off
        SystemCommandType.SETTINGS -> R.string.cmd_settings
        SystemCommandType.BATTERY -> R.string.cmd_battery
        SystemCommandType.ALARM -> R.string.cmd_alarm
    }
    val icon = when (command.type) {
        SystemCommandType.WIFI -> Icons.Outlined.Wifi
        SystemCommandType.BLUETOOTH -> Icons.Outlined.Bluetooth
        SystemCommandType.FLASHLIGHT -> if (command.isActive) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff
        SystemCommandType.SETTINGS -> Icons.Outlined.Settings
        SystemCommandType.BATTERY -> Icons.Outlined.BatteryChargingFull
        SystemCommandType.ALARM -> Icons.Outlined.Alarm
    }

    FilterChip(
        selected = command.isActive,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        label = { Text(stringResource(labelRes)) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        ),
        modifier = Modifier.testTag("search_cmd_chip_${command.type.name.lowercase()}")
    )
}

@Composable
private fun OfflineIntentRow(
    match: OfflineIntentMatch,
    onClick: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val label = when (match.type) {
        OfflineIntentType.FLASHLIGHT_ON -> stringResource(R.string.ai_intent_flashlight_on)
        OfflineIntentType.FLASHLIGHT_OFF -> stringResource(R.string.ai_intent_flashlight_off)
        OfflineIntentType.FLASHLIGHT_TOGGLE -> stringResource(R.string.ai_intent_flashlight_toggle)
        OfflineIntentType.OPEN_CAMERA -> stringResource(R.string.ai_intent_open_camera)
        OfflineIntentType.OPEN_SETTINGS -> stringResource(R.string.ai_intent_open_settings)
        OfflineIntentType.OPEN_WIFI -> stringResource(R.string.ai_intent_open_wifi)
        OfflineIntentType.OPEN_BLUETOOTH -> stringResource(R.string.ai_intent_open_bluetooth)
        OfflineIntentType.OPEN_BATTERY -> stringResource(R.string.ai_intent_open_battery)
        OfflineIntentType.OPEN_ALARM -> stringResource(R.string.ai_intent_open_alarm)
        OfflineIntentType.OPEN_APP -> stringResource(
            R.string.ai_intent_open_app,
            match.targetApp?.displayLabel.orEmpty()
        )
    }
    val icon = when (match.type) {
        OfflineIntentType.FLASHLIGHT_ON -> Icons.Outlined.FlashlightOn
        OfflineIntentType.FLASHLIGHT_OFF -> Icons.Outlined.FlashlightOff
        OfflineIntentType.FLASHLIGHT_TOGGLE -> Icons.Outlined.FlashlightOn
        OfflineIntentType.OPEN_CAMERA -> Icons.Outlined.CameraAlt
        OfflineIntentType.OPEN_SETTINGS -> Icons.Outlined.Settings
        OfflineIntentType.OPEN_WIFI -> Icons.Outlined.Wifi
        OfflineIntentType.OPEN_BLUETOOTH -> Icons.Outlined.Bluetooth
        OfflineIntentType.OPEN_BATTERY -> Icons.Outlined.BatteryChargingFull
        OfflineIntentType.OPEN_ALARM -> Icons.Outlined.Alarm
        OfflineIntentType.OPEN_APP -> Icons.Outlined.PlayArrow
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("search_offline_intent_card"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = glass.overlayText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.ai_intent_run_hint),
                style = MaterialTheme.typography.labelSmall,
                color = glass.overlayTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ArrowOutward,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
    }
}
