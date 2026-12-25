package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiResponseState
import com.example.model.AppInfo
import com.example.model.AppShortcutInfo
import com.example.model.ContactMatch
import com.example.model.OfflineIntentMatch
import com.example.model.SystemCommandType
import com.example.model.UniversalSearchState
import com.example.model.WebSearchEngine
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TopHeaderAndSearch(
    searchQuery: String,
    searchFocusSignal: Int,
    compactMode: Boolean,
    showSearchBar: Boolean,
    showAiAndResults: Boolean,
    universalSearch: UniversalSearchState,
    aiResponseState: AiResponseState,
    icons: Map<String, ImageBitmap>,
    isContactsPermissionGranted: Boolean,
    isDarkMode: Boolean,
    is24HourClock: Boolean,
    webSearchEngine: WebSearchEngine,
    onSearchFocused: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onLaunchTopMatch: () -> Unit,
    onAskAi: (String) -> Unit,
    onCopyAiAnswer: (String) -> Unit,
    onDismissAiAnswer: () -> Unit,
    onExecuteOfflineIntent: (OfflineIntentMatch) -> Unit,
    onCopyMathResult: (String) -> Unit,
    onExecuteCommand: (SystemCommandType) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onShortcutClick: (AppShortcutInfo) -> Unit,
    onFolderClick: (Long) -> Unit,
    onCallContact: (ContactMatch) -> Unit,
    onSmsContact: (ContactMatch) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onWebSearch: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val horizontalPadding = if (compactMode) 14.dp else 20.dp
    val headerTopPad = if (compactMode) 4.dp else 8.dp
    val headerBottomPad = if (compactMode) {
        if (showSearchBar) 8.dp else 2.dp
    } else {
        if (showSearchBar) 14.dp else 6.dp
    }

    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            val delayToNextMinute = 60_000L - (currentTimeMillis % 60_000L)
            delay(delayToNextMinute.coerceIn(500L, 60_000L))
        }
    }

    val timePattern = if (is24HourClock) "HH:mm" else "h:mm"
    val timeText = remember(currentTimeMillis / 60_000L, is24HourClock) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(currentTimeMillis))
    }
    val dateText = remember(currentTimeMillis / 60_000L) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(currentTimeMillis))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
    ) {
        // Clock & date header + quick dark/light toggle + settings button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = headerTopPad, bottom = headerBottomPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = timeText,
                    style = if (compactMode) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium,
                    color = glass.overlayText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onClockClick() }
                        .padding(end = 8.dp)
                        .testTag("header_clock")
                )
                Text(
                    text = dateText,
                    style = if (compactMode) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                    color = glass.overlayTextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDateClick() }
                        .padding(end = 8.dp, top = 1.dp, bottom = 1.dp)
                        .testTag("header_date")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(glass.searchBackground)
                        .border(1.dp, glass.glassBorder, CircleShape)
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = stringResource(R.string.toggle_theme),
                            tint = glass.overlayText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(glass.searchBackground)
                        .border(1.dp, glass.glassBorder, CircleShape)
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.open_settings),
                            tint = glass.overlayText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (showSearchBar) {
            QuickSearchBarPill(
                searchQuery = searchQuery,
                searchFocusSignal = searchFocusSignal,
                compactMode = compactMode,
                inputTestTag = "quick_search_input",
                clearTestTag = "clear_search_button",
                onFocused = onSearchFocused,
                onSearchQueryChange = onSearchQueryChange,
                onClearSearch = onClearSearch,
                onLaunchTopMatch = onLaunchTopMatch
            )

            if (showAiAndResults) {
                SearchResultsAndAiOverlay(
                    searchQuery = searchQuery,
                    universalSearch = universalSearch,
                    aiResponseState = aiResponseState,
                    icons = icons,
                    isContactsPermissionGranted = isContactsPermissionGranted,
                    webSearchEngine = webSearchEngine,
                    expandUpward = false,
                    onAskAi = onAskAi,
                    onCopyAiAnswer = onCopyAiAnswer,
                    onDismissAiAnswer = onDismissAiAnswer,
                    onExecuteOfflineIntent = onExecuteOfflineIntent,
                    onCopyMathResult = onCopyMathResult,
                    onExecuteCommand = onExecuteCommand,
                    onAppClick = onAppClick,
                    onShortcutClick = onShortcutClick,
                    onFolderClick = onFolderClick,
                    onCallContact = onCallContact,
                    onSmsContact = onSmsContact,
                    onRequestContactsPermission = onRequestContactsPermission,
                    onWebSearch = onWebSearch
                )
            }
        }
    }
}

@Composable
fun QuickSearchBarPill(
    searchQuery: String,
    searchFocusSignal: Int,
    compactMode: Boolean,
    inputTestTag: String,
    clearTestTag: String,
    onFocused: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onLaunchTopMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassTokens.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(searchFocusSignal) {
        if (searchFocusSignal > 0) {
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }

    val searchShape = RoundedCornerShape(if (compactMode) 20.dp else 24.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(searchShape)
            .background(glass.searchBackground)
            .border(1.dp, glass.glassBorder, searchShape)
            .padding(start = if (compactMode) 14.dp else 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(if (compactMode) 18.dp else 20.dp)
        )
        Spacer(modifier = Modifier.width(if (compactMode) 10.dp else 12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = if (compactMode) 9.dp else 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (searchQuery.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_universal_hint),
                    style = if (compactMode) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                    color = glass.overlayTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = searchQuery,
                onValueChange = {
                    onFocused()
                    onSearchQueryChange(it)
                },
                singleLine = true,
                textStyle = (if (compactMode) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge)
                    .copy(color = glass.overlayText),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        onLaunchTopMatch()
                        keyboard?.hide()
                    },
                    onGo = {
                        onLaunchTopMatch()
                        keyboard?.hide()
                    },
                    onDone = {
                        onLaunchTopMatch()
                        keyboard?.hide()
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { if (it.isFocused) onFocused() }
                    .testTag(inputTestTag)
            )
        }
        if (searchQuery.isNotEmpty()) {
            IconButton(
                onClick = onClearSearch,
                modifier = Modifier.testTag(clearTestTag)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.clear_search),
                    tint = glass.overlayTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun SearchResultsAndAiOverlay(
    searchQuery: String,
    universalSearch: UniversalSearchState,
    aiResponseState: AiResponseState,
    icons: Map<String, ImageBitmap>,
    isContactsPermissionGranted: Boolean,
    webSearchEngine: WebSearchEngine,
    expandUpward: Boolean,
    onAskAi: (String) -> Unit,
    onCopyAiAnswer: (String) -> Unit,
    onDismissAiAnswer: () -> Unit,
    onExecuteOfflineIntent: (OfflineIntentMatch) -> Unit,
    onCopyMathResult: (String) -> Unit,
    onExecuteCommand: (SystemCommandType) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onShortcutClick: (AppShortcutInfo) -> Unit,
    onFolderClick: (Long) -> Unit,
    onCallContact: (ContactMatch) -> Unit,
    onSmsContact: (ContactMatch) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onWebSearch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val itemPadding = if (expandUpward) {
        Modifier.padding(bottom = 8.dp)
    } else {
        Modifier.padding(top = 8.dp)
    }

    val aiBlock: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = aiResponseState !is AiResponseState.Idle,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            AiAnswerCard(
                state = aiResponseState,
                onCopy = onCopyAiAnswer,
                onDismiss = onDismissAiAnswer,
                modifier = itemPadding
            )
        }
    }

    val resultsBlock: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = searchQuery.isNotBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            UniversalSearchPanel(
                state = universalSearch,
                icons = icons,
                isContactsPermissionGranted = isContactsPermissionGranted,
                onCopyMathResult = { value ->
                    onCopyMathResult(value)
                    keyboard?.hide()
                },
                onExecuteOfflineIntent = { intent ->
                    keyboard?.hide()
                    onExecuteOfflineIntent(intent)
                },
                onAskAi = { prompt ->
                    keyboard?.hide()
                    onAskAi(prompt)
                },
                onExecuteCommand = { cmd ->
                    onExecuteCommand(cmd)
                    if (cmd != SystemCommandType.FLASHLIGHT) {
                        keyboard?.hide()
                    }
                },
                onAppClick = { app ->
                    keyboard?.hide()
                    onAppClick(app)
                },
                onShortcutClick = { sc ->
                    keyboard?.hide()
                    onShortcutClick(sc)
                },
                onFolderClick = { folderId ->
                    keyboard?.hide()
                    onFolderClick(folderId)
                },
                onCallContact = { contact ->
                    keyboard?.hide()
                    onCallContact(contact)
                },
                onSmsContact = { contact ->
                    keyboard?.hide()
                    onSmsContact(contact)
                },
                onRequestContactsPermission = onRequestContactsPermission,
                onWebSearch = { q ->
                    keyboard?.hide()
                    onWebSearch(q)
                },
                webSearchEngine = webSearchEngine,
                modifier = itemPadding
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (expandUpward) {
            resultsBlock()
            aiBlock()
        } else {
            aiBlock()
            resultsBlock()
        }
    }
}
