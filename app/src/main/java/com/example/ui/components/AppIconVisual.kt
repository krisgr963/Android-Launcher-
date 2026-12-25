package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppInfo
import com.example.model.BadgeStyle
import com.example.model.IconShapeStyle
import com.example.ui.theme.LocalBadgeStyle
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.LocalIconShapeStyle
import com.example.ui.theme.LocalLabelFontScale
import com.example.ui.theme.LocalNotificationCounts
import kotlin.math.abs

fun iconShapeFor(style: IconShapeStyle): Shape = when (style) {
    IconShapeStyle.CIRCLE -> CircleShape
    IconShapeStyle.SQUIRCLE -> RoundedCornerShape(percent = 34)
    IconShapeStyle.ROUNDED_SQUARE -> RoundedCornerShape(percent = 22)
    IconShapeStyle.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 14
    )
}

@Composable
fun AppIconImage(
    app: AppInfo,
    iconBitmap: ImageBitmap?,
    size: Dp,
    modifier: Modifier = Modifier,
    showBadge: Boolean = true
) {
    val shapeStyle = LocalIconShapeStyle.current
    val shape = iconShapeFor(shapeStyle)
    val badgeStyle = LocalBadgeStyle.current
    val counts = LocalNotificationCounts.current
    val unreadCount = if (showBadge) counts[app.packageName] ?: 0 else 0

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
            contentAlignment = Alignment.Center
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.displayLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val hash = abs(app.packageName.hashCode())
                val primary = MaterialTheme.colorScheme.primary
                val secondary = MaterialTheme.colorScheme.secondary
                val brush = if (hash % 2 == 0) {
                    Brush.linearGradient(listOf(primary.copy(alpha = 0.85f), secondary.copy(alpha = 0.85f)))
                } else {
                    Brush.linearGradient(listOf(secondary.copy(alpha = 0.85f), primary.copy(alpha = 0.75f)))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(brush),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.displayLabel.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        if (unreadCount > 0 && badgeStyle != BadgeStyle.OFF && size >= 36.dp) {
            NotificationBadgeOverlay(
                count = unreadCount,
                style = badgeStyle,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
            )
        }
    }
}

@Composable
private fun NotificationBadgeOverlay(
    count: Int,
    style: BadgeStyle,
    modifier: Modifier = Modifier
) {
    when (style) {
        BadgeStyle.OFF -> Unit
        BadgeStyle.DOT -> {
            Box(
                modifier = modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
        BadgeStyle.COUNT -> {
            val text = if (count > 99) "99+" else count.toString()
            Box(
                modifier = modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun FolderPreviewIcon(
    apps: List<AppInfo>,
    icons: Map<String, ImageBitmap>,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val outerShape = iconShapeFor(LocalIconShapeStyle.current)
    val badgeStyle = LocalBadgeStyle.current
    val counts = LocalNotificationCounts.current
    val miniSize = (size - 14.dp) / 2f
    val previewApps = apps.take(4)
    val folderUnread = apps.sumOf { counts[it.packageName] ?: 0 }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(outerShape)
                .background(glass.folderPreviewTile)
                .border(1.dp, glass.glassBorder, outerShape)
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    previewApps.getOrNull(0)?.let { app ->
                        AppIconImage(app = app, iconBitmap = icons[app.componentKey], size = miniSize, showBadge = false)
                    } ?: Box(modifier = Modifier.size(miniSize))
                    previewApps.getOrNull(1)?.let { app ->
                        AppIconImage(app = app, iconBitmap = icons[app.componentKey], size = miniSize, showBadge = false)
                    } ?: Box(modifier = Modifier.size(miniSize))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    previewApps.getOrNull(2)?.let { app ->
                        AppIconImage(app = app, iconBitmap = icons[app.componentKey], size = miniSize, showBadge = false)
                    } ?: Box(modifier = Modifier.size(miniSize))
                    previewApps.getOrNull(3)?.let { app ->
                        AppIconImage(app = app, iconBitmap = icons[app.componentKey], size = miniSize, showBadge = false)
                    } ?: Box(modifier = Modifier.size(miniSize))
                }
            }
        }

        if (folderUnread > 0 && badgeStyle != BadgeStyle.OFF) {
            NotificationBadgeOverlay(
                count = folderUnread,
                style = badgeStyle,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
            )
        }
    }
}

@Composable
fun LauncherIconLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val fontScale = LocalLabelFontScale.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = (11f * fontScale).sp,
            lineHeight = (14f * fontScale).sp
        ),
        color = glass.overlayText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}
