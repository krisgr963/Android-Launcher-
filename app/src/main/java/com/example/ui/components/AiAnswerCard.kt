package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiResponseState
import com.example.ui.theme.GlassBackdropBox
import com.example.ui.theme.LocalGlassTokens

@Composable
fun AiAnswerCard(
    state: AiResponseState,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state is AiResponseState.Idle) return
    val glass = LocalGlassTokens.current
    val cardShape = RoundedCornerShape(20.dp)

    GlassBackdropBox(
        surfaceColor = glass.folderSurface.copy(alpha = 1f),
        shape = cardShape,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (state is AiResponseState.Error) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                },
                shape = cardShape
            )
            .testTag("search_ai_answer_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (state is AiResponseState.Error) {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state is AiResponseState.Error) {
                                Icons.Outlined.ErrorOutline
                            } else {
                                Icons.Outlined.AutoAwesome
                            },
                            contentDescription = null,
                            tint = if (state is AiResponseState.Error) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (state) {
                            is AiResponseState.Success -> if (state.isOfflineIntent) {
                                stringResource(R.string.ai_card_offline_title)
                            } else {
                                stringResource(R.string.ai_card_title)
                            }
                            else -> stringResource(R.string.ai_card_title)
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (state is AiResponseState.Error) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state is AiResponseState.Success) {
                        IconButton(
                            onClick = { onCopy(state.answer) },
                            modifier = Modifier.testTag("search_ai_copy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.ai_card_copy),
                                tint = glass.overlayText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("search_ai_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.ai_card_dismiss),
                            tint = glass.overlayTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            when (state) {
                is AiResponseState.Idle -> Unit
                is AiResponseState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp, top = 4.dp, bottom = 2.dp)
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.ai_card_thinking),
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.overlayTextMuted
                        )
                    }
                }
                is AiResponseState.Success -> {
                    Text(
                        text = state.answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.overlayText,
                        modifier = Modifier
                            .padding(end = 10.dp, top = 2.dp)
                            .testTag("search_ai_answer_text")
                    )
                }
                is AiResponseState.Error -> {
                    Text(
                        text = aiErrorMessage(state.errorKind, state.httpCode),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.overlayText,
                        modifier = Modifier
                            .padding(end = 10.dp, top = 2.dp)
                            .testTag("search_ai_error_text")
                    )
                }
            }
        }
    }
}
