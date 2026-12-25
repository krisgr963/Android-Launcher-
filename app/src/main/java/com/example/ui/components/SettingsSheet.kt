package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LauncherSettings
import com.example.model.WallpaperStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: LauncherSettings,
    pageCount: Int,
    onDismiss: () -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onWallpaperChange: (WallpaperStyle) -> Unit,
    onColumnsChange: (Int) -> Unit,
    onRowsChange: (Int) -> Unit,
    onDockSizeChange: (Int) -> Unit,
    onShowLabelsChange: (Boolean) -> Unit,
    onIconScaleChange: (Float) -> Unit,
    onClock24hChange: (Boolean) -> Unit,
    onOpenPageManager: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onResetLayout: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showResetConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .testTag("settings_sheet")
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(16.dp))
            SectionHeader(stringResource(R.string.settings_appearance))

            ToggleRow(
                label = stringResource(R.string.settings_dark_mode),
                checked = settings.darkMode,
                onCheckedChange = onDarkModeChange,
                testTag = "settings_dark_mode_switch"
            )

            ToggleRow(
                label = stringResource(R.string.settings_clock_24h),
                checked = settings.is24HourClock,
                onCheckedChange = onClock24hChange,
                testTag = "settings_clock_24h_switch"
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_wallpaper),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WallpaperStyle.entries.forEach { style ->
                    val labelRes = when (style) {
                        WallpaperStyle.OBSIDIAN -> R.string.settings_wallpaper_obsidian
                        WallpaperStyle.DUSK -> R.string.settings_wallpaper_dusk
                        WallpaperStyle.MINIMAL -> R.string.settings_wallpaper_minimal
                    }
                    FilterChip(
                        selected = settings.wallpaper == style,
                        onClick = { onWallpaperChange(style) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.testTag("wallpaper_chip_${style.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))
            SectionHeader(stringResource(R.string.settings_grid))

            Spacer(modifier = Modifier.height(6.dp))
            OptionChipRow(
                label = stringResource(R.string.settings_columns),
                options = listOf(4, 5),
                selected = settings.columns,
                onSelect = onColumnsChange,
                tagPrefix = "cols_chip"
            )

            Spacer(modifier = Modifier.height(8.dp))
            OptionChipRow(
                label = stringResource(R.string.settings_rows),
                options = listOf(4, 5, 6),
                selected = settings.rows,
                onSelect = onRowsChange,
                tagPrefix = "rows_chip"
            )

            Spacer(modifier = Modifier.height(8.dp))
            OptionChipRow(
                label = stringResource(R.string.settings_dock_slots),
                options = listOf(4, 5),
                selected = settings.dockSize,
                onSelect = onDockSizeChange,
                tagPrefix = "dock_chip"
            )

            Spacer(modifier = Modifier.height(6.dp))
            ToggleRow(
                label = stringResource(R.string.settings_show_labels),
                checked = settings.showLabels,
                onCheckedChange = onShowLabelsChange,
                testTag = "settings_show_labels_switch"
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_icon_size),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${(settings.iconScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = settings.iconScale,
                onValueChange = onIconScaleChange,
                valueRange = 0.8f..1.2f,
                steps = 7,
                modifier = Modifier.testTag("settings_icon_scale_slider")
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            SectionHeader(stringResource(R.string.settings_pages))
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenPageManager()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_manage_pages_button")
            ) {
                Icon(Icons.Outlined.ViewCarousel, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("${stringResource(R.string.manage_pages)} ($pageCount)")
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSetDefaultLauncher,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_default_launcher_button")
            ) {
                Icon(Icons.Outlined.Home, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.set_default_launcher))
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showResetConfirm = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_reset_layout_button")
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_reset_layout))
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetLayout()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text(
                        stringResource(R.string.action_reset),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun OptionChipRow(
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
