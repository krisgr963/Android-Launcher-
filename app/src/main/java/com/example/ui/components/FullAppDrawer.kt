package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppInfo
import com.example.model.DrawerSortOrder
import com.example.model.DrawerTab
import com.example.model.ProfileStatus
import com.example.model.UserProfileType
import com.example.ui.theme.GlassBackdropBox
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private sealed interface ActiveDrawerTab {
    data object All : ActiveDrawerTab
    data object Favorites : ActiveDrawerTab
    data object Work : ActiveDrawerTab
    data object Private : ActiveDrawerTab
    data class Custom(val tabId: Long) : ActiveDrawerTab
}

private val ALPHABET = listOf("#") + ('A'..'Z').map { it.toString() }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullAppDrawer(
    visible: Boolean,
    apps: List<AppInfo>,
    icons: Map<String, ImageBitmap>,
    drawerTabs: List<DrawerTab>,
    profileStatus: ProfileStatus,
    columns: Int,
    sortOrder: DrawerSortOrder,
    showRecents: Boolean,
    compactMode: Boolean,
    autoFocusSearch: Boolean,
    onDismiss: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onSortOrderChange: (DrawerSortOrder) -> Unit,
    onOpenHiddenApps: () -> Unit,
    onCreateTab: (String) -> Unit,
    onDeleteTab: (Long) -> Unit,
    onToggleAppInTab: (Long, String) -> Unit,
    onBulkAddToHome: (List<AppInfo>) -> Unit,
    onBulkAddToTab: (Long, List<AppInfo>) -> Unit,
    onBulkHide: (List<AppInfo>) -> Unit,
    onToggleWorkPaused: (Boolean) -> Unit,
    onTogglePrivateLocked: (Boolean) -> Unit
) {
    if (visible) {
        BackHandler { onDismiss() }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 5 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 5 })
    ) {
        val glass = LocalGlassTokens.current
        val keyboard = LocalSoftwareKeyboardController.current
        val scope = rememberCoroutineScope()
        val focusRequester = remember { FocusRequester() }

        var query by remember { mutableStateOf("") }
        var showCreateTabDialog by remember { mutableStateOf(false) }
        var editingCustomTab by remember { mutableStateOf<DrawerTab?>(null) }
        var activeFastScrollLetter by remember { mutableStateOf<String?>(null) }
        var fastScrollPointerY by remember { mutableFloatStateOf(0f) }
        var isSelectMode by remember { mutableStateOf(false) }
        var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
        var showBulkTabPicker by remember { mutableStateOf(false) }

        val tabList = remember(profileStatus.hasWorkProfile, profileStatus.hasPrivateSpace, drawerTabs) {
            buildList<ActiveDrawerTab> {
                add(ActiveDrawerTab.All)
                add(ActiveDrawerTab.Favorites)
                if (profileStatus.hasWorkProfile) add(ActiveDrawerTab.Work)
                if (profileStatus.hasPrivateSpace) add(ActiveDrawerTab.Private)
                drawerTabs.forEach { add(ActiveDrawerTab.Custom(it.id)) }
            }
        }

        val pagerState = rememberPagerState(
            initialPage = 0,
            pageCount = { tabList.size.coerceAtLeast(1) }
        )

        LaunchedEffect(tabList.size) {
            if (pagerState.currentPage >= tabList.size && tabList.isNotEmpty()) {
                pagerState.scrollToPage(0)
            }
        }

        val activeTab = tabList.getOrElse(pagerState.currentPage) { ActiveDrawerTab.All }

        LaunchedEffect(visible, autoFocusSearch) {
            if (visible && autoFocusSearch) {
                delay(180L)
                runCatching { focusRequester.requestFocus() }
            } else if (!visible) {
                query = ""
                isSelectMode = false
                selectedKeys = emptySet()
            }
        }

        fun sortApps(list: List<AppInfo>): List<AppInfo> = when (sortOrder) {
            DrawerSortOrder.ALPHABETICAL -> list.sortedBy { it.displayLabel.lowercase() }
            DrawerSortOrder.MOST_USED -> list.sortedWith(
                compareByDescending<AppInfo> { it.launchCount }
                    .thenByDescending { it.lastLaunchedAt }
                    .thenBy { it.displayLabel.lowercase() }
            )
            DrawerSortOrder.RECENT -> list.sortedWith(
                compareByDescending<AppInfo> { it.lastLaunchedAt }
                    .thenBy { it.displayLabel.lowercase() }
            )
        }

        fun appsForTab(tab: ActiveDrawerTab): List<AppInfo> {
            val nonHidden = apps.filter { !it.isHidden }
            val trimmed = query.trim()
            val baseList = if (trimmed.isNotEmpty()) {
                nonHidden.filter { app ->
                    app.displayLabel.contains(trimmed, ignoreCase = true) ||
                        app.label.contains(trimmed, ignoreCase = true) ||
                        app.packageName.contains(trimmed, ignoreCase = true)
                }
            } else {
                when (tab) {
                    ActiveDrawerTab.All -> nonHidden.filter { it.profileType == UserProfileType.PERSONAL }
                    ActiveDrawerTab.Favorites -> nonHidden.filter { it.isFavorite }
                    ActiveDrawerTab.Work -> nonHidden.filter { it.profileType == UserProfileType.WORK }
                    ActiveDrawerTab.Private -> nonHidden.filter { it.profileType == UserProfileType.PRIVATE }
                    is ActiveDrawerTab.Custom -> {
                        val custom = drawerTabs.firstOrNull { it.id == tab.tabId }
                        val keys = custom?.appKeys.orEmpty()
                        nonHidden.filter { it.componentKey in keys }
                    }
                }
            }
            return sortApps(baseList)
        }

        val recentApps = remember(apps) {
            apps.filter { !it.isHidden && it.lastLaunchedAt > 0L }
                .sortedByDescending { it.lastLaunchedAt }
                .take(6)
        }

        val currentTabApps = remember(apps, query, activeTab, drawerTabs, sortOrder) {
            appsForTab(activeTab)
        }

        val selectedApps = remember(apps, selectedKeys) {
            apps.filter { it.componentKey in selectedKeys }
        }

        fun toggleSelected(app: AppInfo) {
            selectedKeys = if (app.componentKey in selectedKeys) {
                selectedKeys - app.componentKey
            } else {
                selectedKeys + app.componentKey
            }
        }

        fun exitSelectMode() {
            isSelectMode = false
            selectedKeys = emptySet()
            showBulkTabPicker = false
        }

        GlassBackdropBox(
            surfaceColor = glass.drawerBackground.copy(alpha = 1f),
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("full_app_drawer")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top handle & actions row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isSelectMode) {
                                stringResource(R.string.drawer_selected_count, selectedKeys.size)
                            } else {
                                stringResource(R.string.all_apps)
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (isSelectMode) exitSelectMode() else isSelectMode = true
                                },
                                modifier = Modifier.testTag("drawer_select_mode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Checklist,
                                    contentDescription = stringResource(R.string.drawer_select_apps),
                                    tint = if (isSelectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    keyboard?.hide()
                                    onOpenHiddenApps()
                                },
                                modifier = Modifier.testTag("drawer_hidden_apps_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VisibilityOff,
                                    contentDescription = stringResource(R.string.hidden_apps_title),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    keyboard?.hide()
                                    exitSelectMode()
                                    onDismiss()
                                },
                                modifier = Modifier.testTag("drawer_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    // Dedicated search bar
                    val searchShape = RoundedCornerShape(24.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .heightIn(min = 50.dp)
                            .clip(searchShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, glass.glassBorder, searchShape)
                            .padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_apps_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        currentTabApps.firstOrNull()?.let { top ->
                                            keyboard?.hide()
                                            onDismiss()
                                            onAppClick(top)
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("drawer_search_input")
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.clear_search),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Tabs / Categories bar synced with HorizontalPager
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabList.forEachIndexed { idx, tab ->
                            val isSelected = idx == pagerState.currentPage
                            when (tab) {
                                ActiveDrawerTab.All -> FilterChip(
                                    selected = isSelected,
                                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                                    label = { Text(stringResource(R.string.drawer_tab_all)) },
                                    modifier = Modifier.testTag("drawer_tab_all")
                                )
                                ActiveDrawerTab.Favorites -> FilterChip(
                                    selected = isSelected,
                                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(stringResource(R.string.drawer_tab_favorites)) },
                                    modifier = Modifier.testTag("drawer_tab_favorites")
                                )
                                ActiveDrawerTab.Work -> FilterChip(
                                    selected = isSelected,
                                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.WorkOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text(stringResource(R.string.drawer_tab_work)) },
                                    modifier = Modifier.testTag("drawer_tab_work")
                                )
                                ActiveDrawerTab.Private -> FilterChip(
                                    selected = isSelected,
                                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (profileStatus.isPrivateLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.drawer_tab_private)) },
                                    modifier = Modifier.testTag("drawer_tab_private")
                                )
                                is ActiveDrawerTab.Custom -> {
                                    val custom = drawerTabs.firstOrNull { it.id == tab.tabId }
                                    if (custom != null) {
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                                            label = { Text(custom.title) },
                                            modifier = Modifier.testTag("drawer_tab_custom_${custom.id}")
                                        )
                                    }
                                }
                            }
                        }
                        FilterChip(
                            selected = false,
                            onClick = { showCreateTabDialog = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = stringResource(R.string.drawer_new_tab),
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(stringResource(R.string.drawer_new_tab)) },
                            modifier = Modifier.testTag("drawer_add_tab_button")
                        )
                    }

                    // Compact sort chips row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DrawerSortOrder.entries.forEach { order ->
                            val labelRes = when (order) {
                                DrawerSortOrder.ALPHABETICAL -> R.string.drawer_sort_alpha
                                DrawerSortOrder.MOST_USED -> R.string.drawer_sort_most_used
                                DrawerSortOrder.RECENT -> R.string.drawer_sort_recent
                            }
                            FilterChip(
                                selected = sortOrder == order,
                                onClick = { onSortOrderChange(order) },
                                label = {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("drawer_sort_${order.name.lowercase()}")
                            )
                        }
                    }

                    // Swipeable HorizontalPager across all App Drawer tabs
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = activeFastScrollLetter == null && query.isEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("drawer_tab_pager")
                    ) { pageIndex ->
                        val pageTab = tabList.getOrElse(pageIndex) { ActiveDrawerTab.All }
                        val pageApps = remember(apps, query, pageTab, drawerTabs, sortOrder) {
                            appsForTab(pageTab)
                        }
                        val gridState = rememberLazyGridState()
                        val letterIndexMap = remember(pageApps) {
                            val map = mutableMapOf<String, Int>()
                            pageApps.forEachIndexed { idx, app ->
                                val ch = app.displayLabel.firstOrNull()?.uppercaseChar()
                                val key = if (ch != null && ch in 'A'..'Z') ch.toString() else "#"
                                map.putIfAbsent(key, idx)
                            }
                            map
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            // Optional Recently Used strip on All tab
                            if (showRecents && query.isEmpty() && pageTab == ActiveDrawerTab.All && recentApps.isNotEmpty() && !isSelectMode) {
                                Text(
                                    text = stringResource(R.string.drawer_recent_section),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(if (compactMode) 4.dp else 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drawer_recent_row")
                                ) {
                                    lazyItems(recentApps, key = { "recent_${it.componentKey}" }) { app ->
                                        Column(
                                            modifier = Modifier
                                                .width(if (compactMode) 60.dp else 68.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .combinedClickable(
                                                    onClick = {
                                                        keyboard?.hide()
                                                        onDismiss()
                                                        onAppClick(app)
                                                    },
                                                    onLongClick = { onAppLongClick(app) }
                                                )
                                                .padding(vertical = if (compactMode) 4.dp else 6.dp, horizontal = 2.dp)
                                                .testTag("drawer_recent_${app.packageName}"),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            AppIconImage(
                                                app = app,
                                                iconBitmap = icons[app.componentKey],
                                                size = if (compactMode) 42.dp else 46.dp
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = app.displayLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(if (compactMode) 2.dp else 6.dp))
                            }

                            // Contextual tab toolbar (Work Pause/Resume, Private Lock/Unlock, Custom Tab Edit/Delete)
                            when (pageTab) {
                                ActiveDrawerTab.Work -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (profileStatus.isWorkPaused) {
                                                stringResource(R.string.profile_work_paused_hint)
                                            } else {
                                                stringResource(R.string.apps_count, pageApps.size)
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = { onToggleWorkPaused(!profileStatus.isWorkPaused) },
                                            modifier = Modifier.testTag("toggle_work_profile_button")
                                        ) {
                                            Icon(
                                                imageVector = if (profileStatus.isWorkPaused) Icons.Outlined.PlayCircleOutline else Icons.Outlined.PauseCircleOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                if (profileStatus.isWorkPaused) stringResource(R.string.profile_resume_work)
                                                else stringResource(R.string.profile_pause_work)
                                            )
                                        }
                                    }
                                }
                                ActiveDrawerTab.Private -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (profileStatus.isPrivateLocked) {
                                                stringResource(R.string.profile_private_locked_hint)
                                            } else {
                                                stringResource(R.string.apps_count, pageApps.size)
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = { onTogglePrivateLocked(!profileStatus.isPrivateLocked) },
                                            modifier = Modifier.testTag("toggle_private_space_button")
                                        ) {
                                            Icon(
                                                imageVector = if (profileStatus.isPrivateLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                if (profileStatus.isPrivateLocked) stringResource(R.string.profile_unlock_private)
                                                else stringResource(R.string.profile_lock_private)
                                            )
                                        }
                                    }
                                }
                                is ActiveDrawerTab.Custom -> {
                                    val tab = drawerTabs.firstOrNull { it.id == pageTab.tabId }
                                    if (tab != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 2.dp),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(onClick = { editingCustomTab = tab }) {
                                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(stringResource(R.string.drawer_manage_tab_apps))
                                            }
                                            IconButton(
                                                onClick = { onDeleteTab(tab.id) },
                                                modifier = Modifier.testTag("delete_custom_tab_${tab.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = stringResource(R.string.drawer_delete_tab),
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                else -> Spacer(modifier = Modifier.height(4.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                if (pageApps.isEmpty()) {
                                    val emptyMsg = when (pageTab) {
                                        ActiveDrawerTab.Favorites -> stringResource(R.string.drawer_no_favorites)
                                        ActiveDrawerTab.Private -> if (profileStatus.isPrivateLocked) {
                                            stringResource(R.string.profile_private_locked_hint)
                                        } else stringResource(R.string.no_apps_found)
                                        ActiveDrawerTab.Work -> if (profileStatus.isWorkPaused) {
                                            stringResource(R.string.profile_work_paused_hint)
                                        } else stringResource(R.string.no_apps_found)
                                        is ActiveDrawerTab.Custom -> stringResource(R.string.drawer_no_tab_apps)
                                        ActiveDrawerTab.All -> stringResource(R.string.no_apps_found)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = emptyMsg,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            if (pageTab == ActiveDrawerTab.Private && profileStatus.isPrivateLocked) {
                                                Spacer(modifier = Modifier.height(14.dp))
                                                Button(onClick = { onTogglePrivateLocked(false) }) {
                                                    Text(stringResource(R.string.profile_unlock_private))
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    val showFastScroll = query.isEmpty() && sortOrder == DrawerSortOrder.ALPHABETICAL && pageApps.size >= 8
                                    LazyVerticalGrid(
                                        state = gridState,
                                        columns = GridCells.Fixed(columns),
                                        contentPadding = PaddingValues(
                                            start = if (compactMode) 8.dp else 12.dp,
                                            end = if (showFastScroll) 34.dp else (if (compactMode) 8.dp else 12.dp),
                                            top = if (compactMode) 2.dp else 6.dp,
                                            bottom = if (isSelectMode) 88.dp else 24.dp
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(if (compactMode) 6.dp else 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(if (compactMode) 2.dp else 4.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(pageApps, key = { it.componentKey }) { app ->
                                            val isSelected = isSelectMode && app.componentKey in selectedKeys
                                            Column(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                                        else Color.Transparent
                                                    )
                                                    .border(
                                                        width = if (isSelected) 1.5.dp else 0.dp,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                        shape = RoundedCornerShape(14.dp)
                                                    )
                                                    .combinedClickable(
                                                        onClick = {
                                                            if (isSelectMode) {
                                                                toggleSelected(app)
                                                            } else {
                                                                keyboard?.hide()
                                                                onDismiss()
                                                                onAppClick(app)
                                                            }
                                                        },
                                                        onLongClick = {
                                                            if (isSelectMode) {
                                                                toggleSelected(app)
                                                            } else {
                                                                onAppLongClick(app)
                                                            }
                                                        }
                                                    )
                                                    .padding(
                                                        vertical = if (compactMode) 5.dp else 8.dp,
                                                        horizontal = if (compactMode) 2.dp else 4.dp
                                                    )
                                                    .testTag("drawer_app_${app.packageName}"),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Box(contentAlignment = Alignment.BottomEnd) {
                                                    AppIconImage(
                                                        app = app,
                                                        iconBitmap = icons[app.componentKey],
                                                        size = if (compactMode) 46.dp else 54.dp,
                                                        showBadge = !isSelectMode
                                                    )
                                                    if (isSelectMode) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(20.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (isSelected) MaterialTheme.colorScheme.primary
                                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                                )
                                                                .border(
                                                                    1.5.dp,
                                                                    MaterialTheme.colorScheme.surface,
                                                                    CircleShape
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (isSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Check,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                            }
                                                        }
                                                    } else if (sortOrder == DrawerSortOrder.MOST_USED && app.launchCount > 0) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                                        ) {
                                                            Text(
                                                                text = stringResource(R.string.drawer_launch_count, app.launchCount),
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(if (compactMode) 3.dp else 6.dp))
                                                Text(
                                                    text = app.displayLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }

                                    if (showFastScroll) {
                                        AlphabetFastScroller(
                                            availableLetters = letterIndexMap.keys,
                                            activeLetter = activeFastScrollLetter,
                                            onLetterSelected = { letter, yPx ->
                                                activeFastScrollLetter = letter
                                                fastScrollPointerY = yPx
                                                val targetIdx = letterIndexMap[letter]
                                                    ?: letterIndexMap.entries.firstOrNull { it.key >= letter }?.value
                                                if (targetIdx != null) {
                                                    scope.launch { gridState.scrollToItem(targetIdx) }
                                                }
                                            },
                                            onRelease = { activeFastScrollLetter = null },
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .padding(end = 4.dp, top = 8.dp, bottom = 12.dp)
                                        )
                                    }

                                    val bubbleLetter = activeFastScrollLetter
                                    if (bubbleLetter != null && pageIndex == pagerState.currentPage) {
                                        val offsetPx = (fastScrollPointerY - with(LocalDensity.current) { 28.dp.toPx() }).roundToInt()
                                            .coerceAtLeast(0)
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(end = 46.dp)
                                                .offset { IntOffset(x = 0, y = offsetPx) }
                                                .size(56.dp)
                                                .shadow(12.dp, CircleShape)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = bubbleLetter,
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Contextual bottom bar for Multi-Select bulk actions
                AnimatedVisibility(
                    visible = isSelectMode,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 8.dp,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .border(1.dp, glass.glassBorder, RoundedCornerShape(24.dp))
                            .testTag("drawer_bulk_action_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    if (selectedApps.isNotEmpty()) {
                                        onBulkAddToHome(selectedApps)
                                        exitSelectMode()
                                    }
                                },
                                enabled = selectedApps.isNotEmpty(),
                                modifier = Modifier.testTag("drawer_bulk_add_home_button")
                            ) {
                                Icon(Icons.Outlined.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.drawer_bulk_add_home))
                            }
                            TextButton(
                                onClick = { showBulkTabPicker = true },
                                enabled = selectedApps.isNotEmpty(),
                                modifier = Modifier.testTag("drawer_bulk_add_tab_button")
                            ) {
                                Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.drawer_bulk_add_tab))
                            }
                            TextButton(
                                onClick = {
                                    if (selectedApps.isNotEmpty()) {
                                        onBulkHide(selectedApps)
                                        exitSelectMode()
                                    }
                                },
                                enabled = selectedApps.isNotEmpty(),
                                modifier = Modifier.testTag("drawer_bulk_hide_button")
                            ) {
                                Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.drawer_bulk_hide))
                            }
                            TextButton(
                                onClick = { exitSelectMode() },
                                modifier = Modifier.testTag("drawer_bulk_cancel_button")
                            ) {
                                Text(stringResource(R.string.drawer_bulk_cancel))
                            }
                        }
                    }
                }

                if (showCreateTabDialog) {
                    CreateTabDialog(
                        onDismiss = { showCreateTabDialog = false },
                        onCreate = { name ->
                            onCreateTab(name)
                            showCreateTabDialog = false
                        }
                    )
                }

                val editTab = editingCustomTab
                if (editTab != null) {
                    EditDrawerTabAppsDialog(
                        tab = drawerTabs.firstOrNull { it.id == editTab.id } ?: editTab,
                        allApps = apps.filter { !it.isHidden },
                        icons = icons,
                        onToggleApp = { key -> onToggleAppInTab(editTab.id, key) },
                        onDismiss = { editingCustomTab = null }
                    )
                }

                if (showBulkTabPicker) {
                    AlertDialog(
                        onDismissRequest = { showBulkTabPicker = false },
                        title = { Text(stringResource(R.string.drawer_bulk_pick_tab)) },
                        text = {
                            if (drawerTabs.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.drawer_bulk_no_tabs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    drawerTabs.forEach { tab ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    onBulkAddToTab(tab.id, selectedApps)
                                                    exitSelectMode()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                                .testTag("drawer_bulk_pick_tab_${tab.id}"),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(tab.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = stringResource(R.string.apps_count, tab.appKeys.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showBulkTabPicker = false }) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AlphabetFastScroller(
    availableLetters: Set<String>,
    activeLetter: String?,
    onLetterSelected: (String, Float) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    var heightPx by remember { mutableFloatStateOf(1f) }

    fun letterForY(y: Float): String {
        val ratio = (y / heightPx).coerceIn(0f, 0.9999f)
        val index = (ratio * ALPHABET.size).toInt().coerceIn(0, ALPHABET.lastIndex)
        return ALPHABET[index]
    }

    Column(
        modifier = modifier
            .width(26.dp)
            .fillMaxHeight()
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(availableLetters) {
                detectTapGestures { offset ->
                    onLetterSelected(letterForY(offset.y), offset.y)
                    onRelease()
                }
            }
            .pointerInput(availableLetters) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        onLetterSelected(letterForY(offset.y), offset.y)
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        onLetterSelected(letterForY(change.position.y), change.position.y)
                    },
                    onDragEnd = onRelease,
                    onDragCancel = onRelease
                )
            }
            .testTag("drawer_alphabet_scroller"),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ALPHABET.forEach { letter ->
            val isPresent = letter in availableLetters
            val isActive = letter == activeLetter
            Text(
                text = letter,
                fontSize = if (isActive) 11.sp else 9.sp,
                fontWeight = if (isActive || isPresent) FontWeight.SemiBold else FontWeight.Normal,
                color = when {
                    isActive -> MaterialTheme.colorScheme.primary
                    isPresent -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                }
            )
        }
    }
}

@Composable
private fun CreateTabDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.drawer_new_tab)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.drawer_tab_name_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_tab_name_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.trim().isNotEmpty()) onCreate(name.trim())
                },
                modifier = Modifier.testTag("confirm_create_tab_button")
            ) {
                Text(stringResource(R.string.drawer_create_tab))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun EditDrawerTabAppsDialog(
    tab: DrawerTab,
    allApps: List<AppInfo>,
    icons: Map<String, ImageBitmap>,
    onToggleApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tab.title) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                items(allApps.size) { index ->
                    val app = allApps[index]
                    val checked = app.componentKey in tab.appKeys
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleApp(app.componentKey) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(app = app, iconBitmap = icons[app.componentKey], size = 34.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = app.displayLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Checkbox(checked = checked, onCheckedChange = { onToggleApp(app.componentKey) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
        }
    )
}
