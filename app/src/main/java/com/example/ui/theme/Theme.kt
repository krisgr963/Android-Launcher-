package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SlateDarkColorScheme = darkColorScheme(
    primary = SlateCyan,
    onPrimary = ObsidianBackground,
    primaryContainer = ObsidianSurfaceHigh,
    onPrimaryContainer = SlateCyan,
    secondary = SlateIndigo,
    onSecondary = ObsidianBackground,
    secondaryContainer = ObsidianSurfaceElevated,
    onSecondaryContainer = ObsidianTextPrimary,
    background = ObsidianBackground,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = ObsidianTextSecondary,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1F2937),
    error = SlateError,
    onError = ObsidianBackground
)

private val SlateLightColorScheme = lightColorScheme(
    primary = FrostAccent,
    onPrimary = Color.White,
    primaryContainer = FrostSurfaceHigh,
    onPrimaryContainer = FrostAccent,
    secondary = SlateIndigoDeep,
    onSecondary = Color.White,
    secondaryContainer = FrostSurfaceElevated,
    onSecondaryContainer = FrostTextPrimary,
    background = FrostBackground,
    onBackground = FrostTextPrimary,
    surface = FrostSurface,
    onSurface = FrostTextPrimary,
    surfaceVariant = FrostSurfaceElevated,
    onSurfaceVariant = FrostTextSecondary,
    outline = FrostOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFBE123C),
    onError = Color.White
)

private val SlateShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Immutable
data class LauncherGlassTokens(
    val dockBackground: Color,
    val searchBackground: Color,
    val folderSurface: Color,
    val folderPreviewTile: Color,
    val glassBorder: Color,
    val dropHighlight: Color,
    val overlayText: Color,
    val overlayTextMuted: Color
)

private val DarkGlassTokens = LauncherGlassTokens(
    dockBackground = Color(0x9E0E1522),
    searchBackground = Color(0xA6121A2A),
    folderSurface = Color(0xEB101726),
    folderPreviewTile = Color(0x521E2A42),
    glassBorder = Color(0x28FFFFFF),
    dropHighlight = SlateCyan.copy(alpha = 0.28f),
    overlayText = Color(0xFFF8FAFC),
    overlayTextMuted = Color(0xCCCBD5E1)
)

private val LightGlassTokens = LauncherGlassTokens(
    dockBackground = Color(0xBFFFFFFF),
    searchBackground = Color(0xD9FFFFFF),
    folderSurface = Color(0xF5F8FAFC),
    folderPreviewTile = Color(0xB3E2E8F0),
    glassBorder = Color(0x330F172A),
    dropHighlight = FrostAccent.copy(alpha = 0.24f),
    overlayText = Color(0xFF0F172A),
    overlayTextMuted = Color(0xCC334155)
)

val LocalGlassTokens = staticCompositionLocalOf { DarkGlassTokens }

@Composable
fun SlateLauncherTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SlateDarkColorScheme else SlateLightColorScheme
    val glassTokens = if (darkTheme) DarkGlassTokens else LightGlassTokens

    CompositionLocalProvider(LocalGlassTokens provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SlateTypography,
            shapes = SlateShapes,
            content = content
        )
    }
}
