package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalGlassTokens

@Composable
fun PageControlsBar(
    pageCount: Int,
    currentPage: Int,
    hasDashboardPage: Boolean,
    onSelectPage: (Int) -> Unit,
    onOpenPageManager: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Page manager trigger (add/remove pages)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(38.dp)
                .clip(CircleShape)
                .background(glass.searchBackground)
                .border(1.dp, glass.glassBorder, CircleShape)
                .clickable(onClick = onOpenPageManager)
                .testTag("manage_pages_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.ViewCarousel,
                contentDescription = stringResource(R.string.manage_pages),
                tint = glass.overlayTextMuted,
                modifier = Modifier.size(18.dp)
            )
        }

        // Animated page indicator dots (index 0 is Dashboard when enabled)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(glass.searchBackground.copy(alpha = 0.72f))
                .border(1.dp, glass.glassBorder, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 0 until pageCount) {
                val isSelected = index == currentPage
                val isDashboardDot = hasDashboardPage && index == 0
                val dotColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else glass.overlayTextMuted.copy(alpha = 0.45f),
                    label = "page_dot_c"
                )
                if (isDashboardDot) {
                    val dashWidth by animateDpAsState(
                        targetValue = if (isSelected) 18.dp else 10.dp,
                        label = "dash_dot_w"
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(dashWidth)
                            .clip(RoundedCornerShape(2.dp))
                            .background(dotColor)
                            .clickable { onSelectPage(index) }
                            .testTag("page_indicator_dashboard")
                    )
                } else {
                    val dotWidth by animateDpAsState(
                        targetValue = if (isSelected) 20.dp else 7.dp,
                        label = "page_dot_w"
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor)
                            .clickable { onSelectPage(index) }
                            .testTag("page_indicator_$index")
                    )
                }
            }
        }

        // All Apps drawer button
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(38.dp)
                .clip(CircleShape)
                .background(glass.searchBackground)
                .border(1.dp, glass.glassBorder, CircleShape)
                .clickable(onClick = onOpenAppDrawer)
                .testTag("app_drawer_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Apps,
                contentDescription = stringResource(R.string.open_app_drawer),
                tint = glass.overlayText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
