package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.model.AccentStyle
import com.example.model.BadgeStyle
import com.example.model.IconShapeStyle
import com.example.model.ThemeMode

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
    val drawerBackground: Color,
    val folderPreviewTile: Color,
    val glassBorder: Color,
    val dropHighlight: Color,
    val overlayText: Color,
    val overlayTextMuted: Color,
    val blurEnabled: Boolean,
    val glassOpacity: Float
)

private val DefaultDarkGlassTokens = LauncherGlassTokens(
    dockBackground = Color(0xB818181B),
    searchBackground = Color(0xB81C1C20),
    folderSurface = Color(0xEB18181B),
    drawerBackground = Color(0xE8121212),
    folderPreviewTile = Color(0x5C27272A),
    glassBorder = Color(0x28FFFFFF),
    dropHighlight = SlateCyan.copy(alpha = 0.28f),
    overlayText = Color(0xFFF8FAFC),
    overlayTextMuted = Color(0xCCCBD5E1),
    blurEnabled = true,
    glassOpacity = 0.72f
)

val LocalGlassTokens = staticCompositionLocalOf { DefaultDarkGlassTokens }
val LocalIconShapeStyle = staticCompositionLocalOf { IconShapeStyle.ROUNDED_SQUARE }
val LocalLabelFontScale = staticCompositionLocalOf { 1.0f }
val LocalBadgeStyle = staticCompositionLocalOf { BadgeStyle.COUNT }
val LocalNotificationCounts = staticCompositionLocalOf<Map<String, Int>> { emptyMap() }

/**
 * Renders a frosted translucent backdrop layer behind content. Uses GPU [BlurEffect] on
 * Android 12+ (API 31+) when blur is enabled and gracefully falls back to higher-opacity
 * translucent glass tinting on older devices.
 */
@Composable
fun GlassBackdropBox(
    surfaceColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassTokens.current
    val density = LocalDensity.current
    val useRenderBlur = glass.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurRadiusPx = with(density) { 18.dp.toPx() }
    val effectiveAlpha = if (useRenderBlur) {
        glass.glassOpacity.coerceIn(0.35f, 0.95f)
    } else {
        (glass.glassOpacity + 0.14f).coerceIn(0.55f, 0.96f)
    }

    Box(modifier = modifier.clip(shape)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (useRenderBlur) {
                        Modifier.graphicsLayer {
                            renderEffect = BlurEffect(
                                radiusX = blurRadiusPx,
                                radiusY = blurRadiusPx,
                                edgeTreatment = TileMode.Clamp
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .background(surfaceColor.copy(alpha = effectiveAlpha))
        )
        content()
    }
}

@Composable
fun resolveIsDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.DARK_GRAY -> true
    ThemeMode.AMOLED -> true
    ThemeMode.LIGHT -> false
    ThemeMode.FOLLOW_SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun SlateLauncherTheme(
    themeMode: ThemeMode = ThemeMode.DARK_GRAY,
    accentStyle: AccentStyle = AccentStyle.CYAN,
    blurEnabled: Boolean = true,
    glassOpacity: Float = 0.72f,
    iconShape: IconShapeStyle = IconShapeStyle.ROUNDED_SQUARE,
    fontScale: Float = 1.0f,
    badgeStyle: BadgeStyle = BadgeStyle.COUNT,
    notificationCounts: Map<String, Int> = emptyMap(),
    content: @Composable () -> Unit
) {
    val isDark = resolveIsDarkTheme(themeMode)
    val isAmoled = themeMode == ThemeMode.AMOLED
    val context = LocalContext.current
    val colorScheme = buildColorScheme(
        context = context,
        isDark = isDark,
        isAmoled = isAmoled,
        accentStyle = accentStyle
    )

    val safeOpacity = glassOpacity.coerceIn(0.35f, 0.95f)
    val glassTokens = if (isDark) {
        val base = if (isAmoled) AmoledSurface else DarkGraySurface
        val drawerBase = if (isAmoled) AmoledBackground else DarkGrayBackground
        val borderAlpha = if (blurEnabled) 0.18f else 0.13f
        LauncherGlassTokens(
            dockBackground = base.copy(alpha = safeOpacity),
            searchBackground = base.copy(alpha = safeOpacity),
            folderSurface = base.copy(alpha = (safeOpacity + 0.18f).coerceAtMost(0.97f)),
            drawerBackground = drawerBase.copy(alpha = (safeOpacity + 0.14f).coerceAtMost(0.96f)),
            folderPreviewTile = colorScheme.surfaceVariant.copy(alpha = 0.56f),
            glassBorder = Color.White.copy(alpha = borderAlpha),
            dropHighlight = colorScheme.primary.copy(alpha = 0.28f),
            overlayText = Color(0xFFF8FAFC),
            overlayTextMuted = Color(0xCCCBD5E1),
            blurEnabled = blurEnabled,
            glassOpacity = safeOpacity
        )
    } else {
        val lightBase = Color(0xFFFFFFFF)
        val lightDrawer = FrostBackground
        val borderAlpha = if (blurEnabled) 0.16f else 0.12f
        LauncherGlassTokens(
            dockBackground = lightBase.copy(alpha = (safeOpacity + 0.08f).coerceAtMost(0.96f)),
            searchBackground = lightBase.copy(alpha = (safeOpacity + 0.10f).coerceAtMost(0.96f)),
            folderSurface = Color(0xFFF8FAFC).copy(alpha = (safeOpacity + 0.18f).coerceAtMost(0.98f)),
            drawerBackground = lightDrawer.copy(alpha = (safeOpacity + 0.14f).coerceAtMost(0.96f)),
            folderPreviewTile = Color(0xFFE2E8F0).copy(alpha = 0.72f),
            glassBorder = Color(0xFF0F172A).copy(alpha = borderAlpha),
            dropHighlight = colorScheme.primary.copy(alpha = 0.22f),
            overlayText = Color(0xFF0F172A),
            overlayTextMuted = Color(0xCC334155),
            blurEnabled = blurEnabled,
            glassOpacity = safeOpacity
        )
    }

    CompositionLocalProvider(
        LocalGlassTokens provides glassTokens,
        LocalIconShapeStyle provides iconShape,
        LocalLabelFontScale provides fontScale.coerceIn(0.85f, 1.25f),
        LocalBadgeStyle provides badgeStyle,
        LocalNotificationCounts provides notificationCounts
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SlateTypography,
            shapes = SlateShapes,
            content = content
        )
    }
}

private fun buildColorScheme(
    context: android.content.Context,
    isDark: Boolean,
    isAmoled: Boolean,
    accentStyle: AccentStyle
): ColorScheme {
    if (accentStyle == AccentStyle.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynamic = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return if (isAmoled) {
            dynamic.copy(
                background = AmoledBackground,
                surface = AmoledSurface,
                surfaceVariant = AmoledSurfaceElevated
            )
        } else {
            dynamic
        }
    }

    val (darkAccent, lightAccent, darkSecondary, lightSecondary) = when (accentStyle) {
        AccentStyle.DYNAMIC, AccentStyle.CYAN -> Quad(SlateCyan, FrostAccent, SlateIndigo, SlateIndigoDeep)
        AccentStyle.INDIGO -> Quad(SlateIndigo, SlateIndigoDeep, SlateCyan, SlateCyanDeep)
        AccentStyle.EMERALD -> Quad(SlateEmerald, SlateEmeraldDeep, SlateCyan, SlateCyanDeep)
        AccentStyle.AMBER -> Quad(SlateAmber, SlateAmberDeep, SlateRose, SlateRoseDeep)
        AccentStyle.ROSE -> Quad(SlateRose, SlateRoseDeep, SlateIndigo, SlateIndigoDeep)
    }

    return if (isDark) {
        val bg = if (isAmoled) AmoledBackground else DarkGrayBackground
        val surf = if (isAmoled) AmoledSurface else DarkGraySurface
        val elevated = if (isAmoled) AmoledSurfaceElevated else DarkGraySurfaceElevated
        val high = if (isAmoled) AmoledSurfaceHigh else DarkGraySurfaceHigh
        val outline = if (isAmoled) AmoledOutline else DarkGrayOutline
        darkColorScheme(
            primary = darkAccent,
            onPrimary = bg,
            primaryContainer = high,
            onPrimaryContainer = darkAccent,
            secondary = darkSecondary,
            onSecondary = bg,
            secondaryContainer = elevated,
            onSecondaryContainer = DarkTextPrimary,
            background = bg,
            onBackground = DarkTextPrimary,
            surface = surf,
            onSurface = DarkTextPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = DarkTextSecondary,
            outline = outline,
            outlineVariant = if (isAmoled) Color(0xFF1F1F24) else Color(0xFF2C2C32),
            error = SlateError,
            onError = bg
        )
    } else {
        lightColorScheme(
            primary = lightAccent,
            onPrimary = Color.White,
            primaryContainer = FrostSurfaceHigh,
            onPrimaryContainer = lightAccent,
            secondary = lightSecondary,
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
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
