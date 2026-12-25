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
import androidx.compose.foundation.layout.height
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
import com.example.ui.theme.LocalGlassTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TopHeaderAndSearch(
    searchQuery: String,
    searchFocusSignal: Int,
    universalSearch: UniversalSearchState,
    aiResponseState: AiResponseState,
    icons: Map<String, ImageBitmap>,
    isContactsPermissionGranted: Boolean,
    isDarkMode: Boolean,
    is24HourClock: Boolean,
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
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(searchFocusSignal) {
        if (searchFocusSignal > 0) {
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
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
            .padding(horizontal = 20.dp)
    ) {
        // Clock & date header + quick dark/light toggle + settings button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayMedium,
                    color = glass.overlayText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onClockClick() }
                        .padding(end = 8.dp)
                        .testTag("header_clock")
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleSmall,
                    color = glass.overlayTextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDateClick() }
                        .padding(end = 8.dp, top = 2.dp, bottom = 2.dp)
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

        // Persistent frosted-glass Quick Search Bar
        val searchShape = RoundedCornerShape(24.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(searchShape)
                .background(glass.searchBackground)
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
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_universal_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = glass.overlayTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = glass.overlayText),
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
                        .testTag("quick_search_input")
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = onClearSearch,
                    modifier = Modifier.testTag("clear_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.clear_search),
                        tint = glass.overlayTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Inline AI Answer Card right below the search bar
        AnimatedVisibility(
            visible = aiResponseState !is AiResponseState.Idle,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            AiAnswerCard(
                state = aiResponseState,
                onCopy = onCopyAiAnswer,
                onDismiss = onDismissAiAnswer,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Instant Universal Search dropdown card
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
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
