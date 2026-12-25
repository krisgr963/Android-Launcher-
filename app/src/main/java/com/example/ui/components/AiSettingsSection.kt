package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiConfig
import com.example.model.AiErrorKind
import com.example.model.AiProviderType

@Composable
internal fun AiAssistantSettingsSection(
    aiConfig: AiConfig,
    onProviderChange: (AiProviderType) -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onClearGeminiKey: () -> Unit,
    onSaveGeminiModel: (String) -> Unit,
    onSaveOpenAiConfig: (baseUrl: String, model: String) -> Unit,
    onSaveOpenAiKey: (String) -> Unit,
    onClearOpenAiKey: () -> Unit
) {
    var geminiKeyDraft by remember { mutableStateOf("") }
    var geminiModelDraft by remember(aiConfig.geminiModel) { mutableStateOf(aiConfig.geminiModel) }
    var openAiUrlDraft by remember(aiConfig.openAiBaseUrl) { mutableStateOf(aiConfig.openAiBaseUrl) }
    var openAiModelDraft by remember(aiConfig.openAiModel) { mutableStateOf(aiConfig.openAiModel) }
    var openAiKeyDraft by remember { mutableStateOf("") }
    var endpointSavedNotice by remember { mutableStateOf(false) }

    SectionHeader(stringResource(R.string.settings_ai_section))
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.settings_ai_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AiProviderType.entries.forEach { provider ->
            val labelRes = when (provider) {
                AiProviderType.OFFLINE_ONLY -> R.string.ai_provider_offline
                AiProviderType.GEMINI_BYOK -> R.string.ai_provider_gemini
                AiProviderType.OPENAI_COMPATIBLE -> R.string.ai_provider_openai
            }
            FilterChip(
                selected = aiConfig.provider == provider,
                onClick = {
                    endpointSavedNotice = false
                    onProviderChange(provider)
                },
                leadingIcon = if (aiConfig.provider == provider && provider != AiProviderType.OFFLINE_ONLY) {
                    {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null,
                label = { Text(stringResource(labelRes)) },
                modifier = Modifier.testTag("ai_provider_chip_${provider.name.lowercase()}")
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    when (aiConfig.provider) {
        AiProviderType.OFFLINE_ONLY -> {
            Text(
                text = stringResource(R.string.ai_config_hint_offline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AiProviderType.GEMINI_BYOK -> {
            KeyStatusBanner(isSaved = aiConfig.hasGeminiKey)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = geminiKeyDraft,
                onValueChange = { geminiKeyDraft = it },
                label = { Text(stringResource(R.string.ai_gemini_key_label)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_gemini_key_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (geminiKeyDraft.isNotBlank()) {
                            onSaveGeminiKey(geminiKeyDraft.trim())
                            geminiKeyDraft = ""
                        }
                    },
                    enabled = geminiKeyDraft.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_gemini_save_key_button")
                ) {
                    Text(stringResource(R.string.ai_save_key))
                }
                if (aiConfig.hasGeminiKey) {
                    OutlinedButton(
                        onClick = onClearGeminiKey,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("ai_gemini_clear_key_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.ai_clear_key),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.ai_clear_key))
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = geminiModelDraft,
                onValueChange = {
                    geminiModelDraft = it
                    endpointSavedNotice = false
                },
                label = { Text(stringResource(R.string.ai_gemini_model_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_gemini_model_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    onSaveGeminiModel(geminiModelDraft)
                    endpointSavedNotice = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_gemini_save_model_button")
            ) {
                Text(stringResource(R.string.ai_save_endpoint))
            }
            if (endpointSavedNotice) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.ai_endpoint_saved),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        AiProviderType.OPENAI_COMPATIBLE -> {
            OutlinedTextField(
                value = openAiUrlDraft,
                onValueChange = {
                    openAiUrlDraft = it
                    endpointSavedNotice = false
                },
                label = { Text(stringResource(R.string.ai_openai_url_label)) },
                placeholder = { Text(stringResource(R.string.ai_openai_url_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_openai_url_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = openAiModelDraft,
                onValueChange = {
                    openAiModelDraft = it
                    endpointSavedNotice = false
                },
                label = { Text(stringResource(R.string.ai_openai_model_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_openai_model_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    onSaveOpenAiConfig(openAiUrlDraft, openAiModelDraft)
                    endpointSavedNotice = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_openai_save_endpoint_button")
            ) {
                Text(stringResource(R.string.ai_save_endpoint))
            }
            if (endpointSavedNotice) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.ai_endpoint_saved),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            KeyStatusBanner(isSaved = aiConfig.hasOpenAiKey)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = openAiKeyDraft,
                onValueChange = { openAiKeyDraft = it },
                label = { Text(stringResource(R.string.ai_openai_key_label)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_openai_key_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (openAiKeyDraft.isNotBlank()) {
                            onSaveOpenAiKey(openAiKeyDraft.trim())
                            openAiKeyDraft = ""
                        }
                    },
                    enabled = openAiKeyDraft.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_openai_save_key_button")
                ) {
                    Text(stringResource(R.string.ai_save_key))
                }
                if (aiConfig.hasOpenAiKey) {
                    OutlinedButton(
                        onClick = onClearOpenAiKey,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("ai_openai_clear_key_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.ai_clear_key),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.ai_clear_key))
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyStatusBanner(isSaved: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSaved) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isSaved) Icons.Outlined.CheckCircle else Icons.Outlined.Key,
            contentDescription = null,
            tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(if (isSaved) R.string.ai_key_saved else R.string.ai_key_not_set),
            style = MaterialTheme.typography.bodySmall,
            color = if (isSaved) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun aiErrorMessage(kind: AiErrorKind, httpCode: Int?): String {
    return when (kind) {
        AiErrorKind.DISABLED -> stringResource(R.string.ai_error_disabled)
        AiErrorKind.MISSING_KEY -> stringResource(R.string.ai_error_missing_key)
        AiErrorKind.MISSING_URL -> stringResource(R.string.ai_error_missing_url)
        AiErrorKind.INSECURE_URL -> stringResource(R.string.ai_error_insecure_url)
        AiErrorKind.INVALID_URL -> stringResource(R.string.ai_error_invalid_url)
        AiErrorKind.OFFLINE -> stringResource(R.string.ai_error_offline)
        AiErrorKind.TIMEOUT -> stringResource(R.string.ai_error_timeout)
        AiErrorKind.HTTP_ERROR -> stringResource(R.string.ai_error_http, httpCode ?: 0)
        AiErrorKind.PARSE_ERROR -> stringResource(R.string.ai_error_parse)
        AiErrorKind.EMPTY_NOTES -> stringResource(R.string.ai_error_empty_notes)
        AiErrorKind.GENERIC -> stringResource(R.string.ai_error_generic)
    }
}
