package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwipeUp
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppContextMenuState
import com.example.model.AppContextOrigin
import com.example.model.AppInfo
import com.example.model.AppShortcutInfo
import com.example.model.DrawerTab
import com.example.model.UserProfileType
import com.example.ui.theme.LocalGlassTokens

@Composable
fun AppContextMenuDialog(
    state: AppContextMenuState,
    icons: Map<String, ImageBitmap>,
    drawerTabs: List<DrawerTab>,
    assignedSwipeUpLabel: String?,
    loadShortcuts: suspend (AppInfo) -> List<AppShortcutInfo>,
    onDismiss: () -> Unit,
    onShortcutClick: (AppShortcutInfo) -> Unit,
    onAddToHome: () -> Unit,
    onMoveOutOfFolder: () -> Unit,
    onRemoveFromHome: () -> Unit,
    onConfigureSwipeUp: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleTab: (Long) -> Unit,
    onRename: () -> Unit,
    onChangeIcon: () -> Unit,
    onToggleHidden: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val glass = LocalGlassTokens.current
    val app = state.app
    var shortcuts by remember(app.componentKey) { mutableStateOf<List<AppShortcutInfo>>(emptyList()) }

    LaunchedEffect(app.componentKey) {
        shortcuts = loadShortcuts(app)
    }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        val cardShape = RoundedCornerShape(28.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .clip(cardShape)
                .background(glass.folderSurface)
                .border(1.dp, glass.glassBorder, cardShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(16.dp)
                .testTag("app_context_menu")
        ) {
            // App header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconImage(app = app, iconBitmap = icons[app.componentKey], size = 46.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.overlayText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when (app.profileType) {
                        UserProfileType.WORK -> "Work • ${app.packageName}"
                        UserProfileType.PRIVATE -> "Private • ${app.packageName}"
                        UserProfileType.PERSONAL -> app.packageName
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.overlayTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Native dynamic & static App Shortcuts
            if (shortcuts.isNotEmpty()) {
                HorizontalDivider(color = glass.glassBorder, thickness = 0.75.dp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.shortcuts_section),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
                shortcuts.forEach { shortcut ->
                    ContextMenuActionRow(
                        icon = Icons.Outlined.Bolt,
                        label = shortcut.label,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onShortcutClick(shortcut) },
                        testTag = "app_shortcut_${shortcut.id}"
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            HorizontalDivider(color = glass.glassBorder, thickness = 0.75.dp)
            Spacer(modifier = Modifier.height(4.dp))

            when (state.origin) {
                AppContextOrigin.DRAWER -> {
                    ContextMenuActionRow(
                        icon = Icons.Outlined.AddToHomeScreen,
                        label = stringResource(R.string.add_to_home),
                        onClick = onAddToHome,
                        testTag = "ctx_add_to_home"
                    )
                }
                AppContextOrigin.FOLDER -> {
                    ContextMenuActionRow(
                        icon = Icons.Outlined.AddToHomeScreen,
                        label = stringResource(R.string.remove_from_folder),
                        onClick = onMoveOutOfFolder,
                        testTag = "ctx_move_out_folder"
                    )
                }
                AppContextOrigin.HOME, AppContextOrigin.DOCK -> {
                    ContextMenuActionRow(
                        icon = Icons.Outlined.SwipeUp,
                        label = if (!assignedSwipeUpLabel.isNullOrBlank()) {
                            stringResource(R.string.swipe_up_assigned, assignedSwipeUpLabel)
                        } else {
                            stringResource(R.string.action_swipe_up_shortcut)
                        },
                        tint = if (!assignedSwipeUpLabel.isNullOrBlank()) MaterialTheme.colorScheme.primary else null,
                        onClick = onConfigureSwipeUp,
                        testTag = "ctx_swipe_up_shortcut"
                    )
                    ContextMenuActionRow(
                        icon = Icons.Outlined.RemoveCircleOutline,
                        label = stringResource(R.string.remove_from_home),
                        onClick = onRemoveFromHome,
                        testTag = "ctx_remove_from_home"
                    )
                }
            }

            ContextMenuActionRow(
                icon = if (app.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                label = if (app.isFavorite) {
                    stringResource(R.string.action_unpin_favorite)
                } else {
                    stringResource(R.string.action_pin_favorite)
                },
                onClick = onToggleFavorite,
                testTag = "ctx_toggle_favorite"
            )

            ContextMenuActionRow(
                icon = Icons.Outlined.DriveFileRenameOutline,
                label = stringResource(R.string.action_rename_app),
                onClick = onRename,
                testTag = "ctx_rename_app"
            )

            ContextMenuActionRow(
                icon = Icons.Outlined.Palette,
                label = stringResource(R.string.action_change_icon),
                onClick = onChangeIcon,
                testTag = "ctx_change_icon"
            )

            ContextMenuActionRow(
                icon = if (app.isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                label = if (app.isHidden) {
                    stringResource(R.string.action_unhide_app)
                } else {
                    stringResource(R.string.action_hide_app)
                },
                onClick = onToggleHidden,
                testTag = "ctx_hide_app"
            )

            if (drawerTabs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tab,
                        contentDescription = stringResource(R.string.action_add_to_tab),
                        tint = glass.overlayTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    drawerTabs.forEach { tab ->
                        val selected = app.componentKey in tab.appKeys
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleTab(tab.id) },
                            label = { Text(tab.title) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = glass.glassBorder, thickness = 0.75.dp)
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onAppInfo)
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                        .testTag("ctx_app_info"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = glass.overlayText, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.app_info),
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.overlayText
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onUninstall)
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                        .testTag("ctx_uninstall"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.uninstall),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextMenuActionRow(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val glass = LocalGlassTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint ?: glass.overlayText,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = glass.overlayText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
