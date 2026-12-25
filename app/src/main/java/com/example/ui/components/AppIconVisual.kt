package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AppInfo
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.abs

@Composable
fun AppIconImage(
    app: AppInfo,
    iconBitmap: ImageBitmap?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val cornerRadius = (size * 0.24f).coerceAtLeast(10.dp)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape),
        contentAlignment = Alignment.Center
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = app.label,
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
                    text = app.label.firstOrNull()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary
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
    val outerCorner = (size * 0.26f).coerceAtLeast(12.dp)
    val outerShape = RoundedCornerShape(outerCorner)
    val miniSize = (size - 14.dp) / 2f
    val previewApps = apps.take(4)

    Box(
        modifier = modifier
            .size(size)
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
                    AppIconImage(app = app, iconBitmap = icons[app.componentKey], size = miniSize)
                } ?: Box(modifier = Modifier.size(miniSize))
                previewApps.getOrNull(1)?.let { app ->
                    AppIconImage(app = app, iconBitmap = icons[app.componentKey], size = miniSize)
                } ?: Box(modifier = Modifier.size(miniSize))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                previewApps.getOrNull(2)?.let { app ->
                    AppIconImage(app = app, iconBitmap = icons[app.componentKey], size = miniSize)
                } ?: Box(modifier = Modifier.size(miniSize))
                previewApps.getOrNull(3)?.let { app ->
                    AppIconImage(app = app, iconBitmap = icons[app.componentKey], size = miniSize)
                } ?: Box(modifier = Modifier.size(miniSize))
            }
        }
    }
}

@Composable
fun LauncherIconLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = glass.overlayText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}
