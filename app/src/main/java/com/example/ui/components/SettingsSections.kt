package com.example.ui.components

import android.os.Build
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccentStyle
import com.example.model.BadgeStyle
import com.example.model.GestureAction
import com.example.model.IconPackInfo
import com.example.model.IconShapeStyle
import com.example.model.ThemeMode
import com.example.ui.theme.SlateAmber
import com.example.ui.theme.SlateCyan
import com.example.ui.theme.SlateEmerald
import com.example.ui.theme.SlateIndigo
import com.example.ui.theme.SlateRose
import kotlin.math.roundToInt

@Composable
internal fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
internal fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
internal fun OptionChipRow(
    label: String,
    options: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { value ->
                FilterChip(
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    label = { Text(value.toString()) },
                    modifier = Modifier.testTag("${tagPrefix}_$value")
                )
            }
        }
    }
}

@Composable
internal fun GestureChoiceRow(
    label: String,
    selected: GestureAction,
    options: List<GestureAction>,
    onSelect: (GestureAction) -> Unit,
    tagPrefix: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { action ->
                val textRes = when (action) {
                    GestureAction.APP_DRAWER -> R.string.gesture_app_drawer
                    GestureAction.SEARCH -> R.string.gesture_search
                    GestureAction.NOTIFICATION_SHADE -> R.string.gesture_notifications
                    GestureAction.LOCK_SCREEN -> R.string.gesture_lock_screen
                    GestureAction.NONE -> R.string.gesture_none
                }
                FilterChip(
                    selected = action == selected,
                    onClick = { onSelect(action) },
                    label = { Text(stringResource(textRes)) },
                    modifier = Modifier.testTag("${tagPrefix}_${action.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
internal fun ThemeAndAccentSection(
    themeMode: ThemeMode,
    accentStyle: AccentStyle,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentStyleChange: (AccentStyle) -> Unit
) {
    SectionHeader(stringResource(R.string.settings_theme_section))
    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = stringResource(R.string.settings_theme_mode),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(4.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ThemeMode.entries.forEach { mode ->
            val labelRes = when (mode) {
                ThemeMode.DARK_GRAY -> R.string.theme_dark_gray
                ThemeMode.AMOLED -> R.string.theme_amoled
                ThemeMode.LIGHT -> R.string.theme_light
                ThemeMode.FOLLOW_SYSTEM -> R.string.theme_system
            }
            FilterChip(
                selected = themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                label = { Text(stringResource(labelRes)) },
                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.settings_accent_color),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(4.dp))
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AccentStyle.entries.forEach { accent ->
            if (accent == AccentStyle.DYNAMIC && !supportsDynamic) return@forEach
            val labelRes = when (accent) {
                AccentStyle.DYNAMIC -> R.string.accent_dynamic
                AccentStyle.CYAN -> R.string.accent_cyan
                AccentStyle.INDIGO -> R.string.accent_indigo
                AccentStyle.EMERALD -> R.string.accent_emerald
                AccentStyle.AMBER -> R.string.accent_amber
                AccentStyle.ROSE -> R.string.accent_rose
            }
            val swatch = when (accent) {
                AccentStyle.DYNAMIC -> MaterialTheme.colorScheme.primary
                AccentStyle.CYAN -> SlateCyan
                AccentStyle.INDIGO -> SlateIndigo
                AccentStyle.EMERALD -> SlateEmerald
                AccentStyle.AMBER -> SlateAmber
                AccentStyle.ROSE -> SlateRose
            }
            FilterChip(
                selected = accentStyle == accent,
                onClick = { onAccentStyleChange(accent) },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    )
                },
                label = { Text(stringResource(labelRes)) },
                modifier = Modifier.testTag("accent_chip_${accent.name.lowercase()}")
            )
        }
    }
}

@Composable
internal fun BlurAndLockSection(
    blurEnabled: Boolean,
    glassOpacity: Float,
    desktopLocked: Boolean,
    onBlurEnabledChange: (Boolean) -> Unit,
    onGlassOpacityChange: (Float) -> Unit,
    onDesktopLockedChange: (Boolean) -> Unit
) {
    SectionHeader(stringResource(R.string.settings_blur_glass))
    Spacer(modifier = Modifier.height(4.dp))

    ToggleRow(
        label = stringResource(R.string.settings_blur_enabled),
        checked = blurEnabled,
        onCheckedChange = onBlurEnabledChange,
        testTag = "settings_blur_switch"
    )

    Spacer(modifier = Modifier.height(4.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.settings_glass_opacity),
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = "${(glassOpacity * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
    Slider(
        value = glassOpacity,
        onValueChange = onGlassOpacityChange,
        valueRange = 0.35f..0.95f,
        steps = 11,
        modifier = Modifier.testTag("settings_glass_opacity_slider")
    )

    Spacer(modifier = Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = if (desktopLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 10.dp).size(20.dp)
        )
        ToggleRow(
            label = stringResource(R.string.settings_desktop_lock),
            subtitle = stringResource(R.string.settings_desktop_lock_desc),
            checked = desktopLocked,
            onCheckedChange = onDesktopLockedChange,
            testTag = "settings_desktop_lock_switch"
        )
    }
}

@Composable
internal fun IconShapeRow(
    selected: IconShapeStyle,
    onSelect: (IconShapeStyle) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_icon_shape),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconShapeStyle.entries.forEach { shape ->
                val labelRes = when (shape) {
                    IconShapeStyle.CIRCLE -> R.string.shape_circle
                    IconShapeStyle.SQUIRCLE -> R.string.shape_squircle
                    IconShapeStyle.ROUNDED_SQUARE -> R.string.shape_rounded_square
                    IconShapeStyle.TEARDROP -> R.string.shape_teardrop
                }
                FilterChip(
                    selected = selected == shape,
                    onClick = { onSelect(shape) },
                    label = { Text(stringResource(labelRes)) },
                    modifier = Modifier.testTag("shape_chip_${shape.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
internal fun IconPackSection(
    iconPacks: List<IconPackInfo>,
    selectedPackage: String?,
    onSelectPack: (String?) -> Unit
) {
    SectionHeader(stringResource(R.string.settings_icon_pack_section))
    Spacer(modifier = Modifier.height(6.dp))

    IconPackOptionRow(
        label = stringResource(R.string.icon_pack_system_default),
        selected = selectedPackage == null,
        onClick = { onSelectPack(null) },
        testTag = "icon_pack_default"
    )
    iconPacks.forEach { pack ->
        IconPackOptionRow(
            label = pack.label,
            selected = selectedPackage == pack.packageName,
            onClick = { onSelectPack(pack.packageName) },
            testTag = "icon_pack_${pack.packageName}"
        )
    }

    if (iconPacks.isEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.icon_pack_none_installed),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun IconPackOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
internal fun BadgesSection(
    badgeStyle: BadgeStyle,
    isAccessGranted: Boolean,
    onBadgeStyleChange: (BadgeStyle) -> Unit,
    onOpenNotificationSettings: () -> Unit
) {
    SectionHeader(stringResource(R.string.settings_badges_section))
    Spacer(modifier = Modifier.height(6.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BadgeStyle.entries.forEach { style ->
            val labelRes = when (style) {
                BadgeStyle.OFF -> R.string.badge_style_off
                BadgeStyle.DOT -> R.string.badge_style_dot
                BadgeStyle.COUNT -> R.string.badge_style_count
            }
            FilterChip(
                selected = badgeStyle == style,
                onClick = { onBadgeStyleChange(style) },
                label = { Text(stringResource(labelRes)) },
                modifier = Modifier.testTag("badge_chip_${style.name.lowercase()}")
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    if (isAccessGranted) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                .clickable(onClick = onOpenNotificationSettings)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("settings_notification_access_active"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.badge_permission_granted),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    } else {
        Text(
            text = stringResource(R.string.badge_permission_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = onOpenNotificationSettings,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_enable_notification_access_button")
        ) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.badge_permission_grant))
        }
    }
}

@Composable
internal fun BackupAndRestoreSection(
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    SectionHeader(stringResource(R.string.settings_backup_section))
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.backup_note_included),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(8.dp))

    OutlinedButton(
        onClick = onExportBackup,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_export_backup_button")
    ) {
        Icon(Icons.Outlined.Backup, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.backup_export_button))
    }

    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
        onClick = onImportBackup,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_import_backup_button")
    ) {
        Icon(Icons.Outlined.Restore, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.backup_import_button))
    }
}

@Composable
internal fun SearchAndDashboardSection(
    dashboardEnabled: Boolean,
    isContactsPermissionGranted: Boolean,
    onDashboardEnabledChange: (Boolean) -> Unit,
    onRequestContactsPermission: () -> Unit
) {
    SectionHeader(stringResource(R.string.settings_dashboard_section))
    Spacer(modifier = Modifier.height(4.dp))

    ToggleRow(
        label = stringResource(R.string.settings_dashboard_page),
        subtitle = stringResource(R.string.settings_dashboard_page_desc),
        checked = dashboardEnabled,
        onCheckedChange = onDashboardEnabledChange,
        testTag = "settings_dashboard_page_switch"
    )

    Spacer(modifier = Modifier.height(8.dp))
    if (isContactsPermissionGranted) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("settings_contacts_access_active"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.search_contacts_enabled),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    } else {
        Text(
            text = stringResource(R.string.settings_contacts_search_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = onRequestContactsPermission,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_contacts_access_button")
        ) {
            Icon(Icons.Outlined.PersonSearch, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.search_contacts_enable))
        }
    }
}
