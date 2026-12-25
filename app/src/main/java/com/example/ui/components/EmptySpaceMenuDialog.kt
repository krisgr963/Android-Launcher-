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
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GestureAction
import com.example.ui.theme.LocalGlassTokens

@Composable
fun EmptySpaceMenuDialog(
    doubleTapAction: GestureAction,
    onDoubleTapActionChange: (GestureAction) -> Unit,
    onDismiss: () -> Unit,
    onAddWidgets: () -> Unit,
    onManagePages: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val glass = LocalGlassTokens.current
    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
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
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .clip(cardShape)
                .background(glass.folderSurface)
                .border(1.dp, glass.glassBorder, cardShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(14.dp)
                .testTag("empty_space_menu_dialog"),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.menu_home_options),
                style = MaterialTheme.typography.titleMedium,
                color = glass.overlayText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )

            HomeMenuOptionRow(
                icon = Icons.Outlined.Widgets,
                label = stringResource(R.string.menu_widgets),
                accent = true,
                onClick = onAddWidgets,
                testTag = "empty_menu_widgets_button"
            )
            HomeMenuOptionRow(
                icon = Icons.Outlined.ViewCarousel,
                label = stringResource(R.string.manage_pages),
                accent = false,
                onClick = onManagePages,
                testTag = "empty_menu_pages_button"
            )
            HomeMenuOptionRow(
                icon = Icons.Outlined.Apps,
                label = stringResource(R.string.all_apps),
                accent = false,
                onClick = onOpenAppDrawer,
                testTag = "empty_menu_apps_button"
            )
            HomeMenuOptionRow(
                icon = Icons.Outlined.Settings,
                label = stringResource(R.string.settings_title),
                accent = false,
                onClick = onOpenSettings,
                testTag = "empty_menu_settings_button"
            )

            HorizontalDivider(
                color = glass.glassBorder,
                thickness = 0.75.dp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            Text(
                text = stringResource(R.string.empty_menu_double_tap),
                style = MaterialTheme.typography.labelMedium,
                color = glass.overlayTextMuted,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    GestureAction.SEARCH,
                    GestureAction.LOCK_SCREEN,
                    GestureAction.APP_DRAWER,
                    GestureAction.NOTIFICATION_SHADE,
                    GestureAction.NONE
                ).forEach { action ->
                    val labelRes = when (action) {
                        GestureAction.SEARCH -> R.string.gesture_search
                        GestureAction.LOCK_SCREEN -> R.string.gesture_lock_screen
                        GestureAction.APP_DRAWER -> R.string.gesture_app_drawer
                        GestureAction.NOTIFICATION_SHADE -> R.string.gesture_notifications
                        GestureAction.NONE -> R.string.gesture_none
                    }
                    FilterChip(
                        selected = doubleTapAction == action,
                        onClick = { onDoubleTapActionChange(action) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.testTag("empty_double_tap_${action.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeMenuOptionRow(
    icon: ImageVector,
    label: String,
    accent: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val glass = LocalGlassTokens.current
    val rowShape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(
                if (accent) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (accent) MaterialTheme.colorScheme.primary else glass.overlayTextMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (accent) MaterialTheme.colorScheme.primary else glass.overlayText
        )
    }
}
