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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LauncherSettings
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import com.example.model.WallpaperStyle
import com.example.ui.theme.LocalGlassTokens

@Composable
fun SetupOnboardingOverlay(
    settings: LauncherSettings,
    isNotificationAccessGranted: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onCompactModeChange: (Boolean) -> Unit,
    onWallpaperChange: (WallpaperStyle) -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onColumnsChange: (Int) -> Unit,
    onRowsChange: (Int) -> Unit,
    onSearchPositionChange: (SearchBarPosition) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onFinish: () -> Unit
) {
    val glass = LocalGlassTokens.current
    var step by remember { mutableIntStateOf(0) }

    BackHandler {
        if (step > 0) step -= 1 else onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.64f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("setup_onboarding_overlay"),
        contentAlignment = Alignment.Center
    ) {
        val cardShape = RoundedCornerShape(28.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(cardShape)
                .background(glass.folderSurface)
                .border(1.dp, glass.glassBorder, cardShape)
                .padding(20.dp)
        ) {
            // Header row with step count & skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.setup_step_indicator, step + 1),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.testTag("setup_skip_button")
                ) {
                    Text(stringResource(R.string.setup_skip))
                }
            }

            // Progress dots
            Row(
                modifier = Modifier.padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(3) { idx ->
                    val active = idx == step
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (active) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else glass.glassBorder
                            )
                    )
                }
            }

            Text(
                text = stringResource(R.string.setup_welcome_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = glass.overlayText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.setup_welcome_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = glass.overlayTextMuted
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    0 -> {
                        Text(
                            text = stringResource(R.string.setup_step_style),
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.overlayText
                        )

                        // Theme chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                ThemeMode.DARK_GRAY to R.string.theme_dark_gray,
                                ThemeMode.AMOLED to R.string.theme_amoled,
                                ThemeMode.LIGHT to R.string.theme_light
                            ).forEach { (mode, labelRes) ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(stringResource(labelRes)) },
                                    modifier = Modifier.testTag("setup_theme_${mode.name.lowercase()}")
                                )
                            }
                        }

                        // Compact density switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_compact_mode),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = glass.overlayText
                                )
                                Text(
                                    text = stringResource(R.string.settings_compact_mode_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.overlayTextMuted
                                )
                            }
                            Switch(
                                checked = settings.compactMode,
                                onCheckedChange = onCompactModeChange,
                                modifier = Modifier.testTag("setup_compact_switch")
                            )
                        }

                        // Wallpaper selector
                        Text(
                            text = stringResource(R.string.settings_wallpaper),
                            style = MaterialTheme.typography.titleSmall,
                            color = glass.overlayTextMuted
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WallpaperStyle.entries.forEach { style ->
                                val labelRes = when (style) {
                                    WallpaperStyle.OBSIDIAN -> R.string.settings_wallpaper_obsidian
                                    WallpaperStyle.DUSK -> R.string.settings_wallpaper_dusk
                                    WallpaperStyle.MINIMAL -> R.string.settings_wallpaper_minimal
                                    WallpaperStyle.CUSTOM -> R.string.settings_wallpaper_custom
                                }
                                FilterChip(
                                    selected = settings.wallpaper == style,
                                    onClick = {
                                        if (style == WallpaperStyle.CUSTOM && settings.customWallpaperPath.isNullOrBlank()) {
                                            onPickCustomWallpaper()
                                        } else {
                                            onWallpaperChange(style)
                                        }
                                    },
                                    label = { Text(stringResource(labelRes)) },
                                    modifier = Modifier.testTag("setup_wallpaper_${style.name.lowercase()}")
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onPickCustomWallpaper,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_pick_wallpaper_button")
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                stringResource(
                                    if (settings.customWallpaperPath.isNullOrBlank()) R.string.wallpaper_pick_photo
                                    else R.string.wallpaper_change_photo
                                )
                            )
                        }
                    }

                    1 -> {
                        Text(
                            text = stringResource(R.string.setup_step_layout),
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.overlayText
                        )

                        OptionChipRow(
                            label = stringResource(R.string.settings_columns),
                            options = listOf(4, 5),
                            selected = settings.columns,
                            onSelect = onColumnsChange,
                            tagPrefix = "setup_cols"
                        )

                        OptionChipRow(
                            label = stringResource(R.string.settings_rows),
                            options = listOf(4, 5, 6),
                            selected = settings.rows,
                            onSelect = onRowsChange,
                            tagPrefix = "setup_rows"
                        )

                        Text(
                            text = stringResource(R.string.settings_search_position),
                            style = MaterialTheme.typography.titleSmall,
                            color = glass.overlayTextMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SearchBarPosition.entries.forEach { pos ->
                                val labelRes = when (pos) {
                                    SearchBarPosition.TOP -> R.string.search_pos_top
                                    SearchBarPosition.BOTTOM -> R.string.search_pos_bottom
                                    SearchBarPosition.BOTH -> R.string.search_pos_both
                                }
                                FilterChip(
                                    selected = settings.searchBarPosition == pos,
                                    onClick = { onSearchPositionChange(pos) },
                                    label = { Text(stringResource(labelRes)) },
                                    modifier = Modifier.testTag("setup_search_pos_${pos.name.lowercase()}")
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = stringResource(R.string.setup_step_finish),
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.overlayText
                        )
                        Text(
                            text = stringResource(R.string.setup_step_finish_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.overlayTextMuted
                        )

                        OutlinedButton(
                            onClick = onSetDefaultLauncher,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setup_default_launcher_button")
                        ) {
                            Icon(Icons.Outlined.Home, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.set_default_launcher))
                        }

                        if (isNotificationAccessGranted) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                            OutlinedButton(
                                onClick = onOpenNotificationSettings,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_notification_access_button")
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.badge_permission_grant))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Footer navigation buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    TextButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.testTag("setup_back_button")
                    ) {
                        Text(stringResource(R.string.setup_back))
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (step < 2) {
                    Button(
                        onClick = { step += 1 },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("setup_next_button")
                    ) {
                        Text(stringResource(R.string.setup_next))
                    }
                } else {
                    Button(
                        onClick = onFinish,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("setup_finish_button")
                    ) {
                        Text(stringResource(R.string.setup_get_started))
                    }
                }
            }
        }
    }
}
