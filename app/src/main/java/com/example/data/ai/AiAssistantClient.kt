package com.example.data.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.model.AiConfig
import com.example.model.AiErrorKind
import com.example.model.AiProviderType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets

sealed interface AiCallResult<out T> {
    data class Success<T>(val data: T) : AiCallResult<T>
    data class Error(val kind: AiErrorKind, val httpCode: Int? = null) : AiCallResult<Nothing>
}

/**
 * Lightweight HTTP AI client built on HttpURLConnection + org.json.
 * Strict timeouts, HTTPS enforcement for remote hosts, response size cap, and zero credential logging.
 */
class AiAssistantClient(
    private val context: Context,
    private val credentialStore: AiCredentialStore
) {

    suspend fun askQuestion(config: AiConfig, prompt: String): AiCallResult<String> {
        val trimmedPrompt = prompt.trim()
        if (trimmedPrompt.isEmpty()) {
            return AiCallResult.Error(AiErrorKind.GENERIC)
        }
        val systemPrompt = "You are a concise mobile launcher assistant. " +
            "Answer clearly in 1 to 3 short sentences without markdown headers or fluff."
        return sendChat(config, systemPrompt, trimmedPrompt, maxTokens = 280)
    }

    suspend fun organizeNotesIntoChecklist(
        config: AiConfig,
        rawNotes: String
    ): AiCallResult<List<String>> {
        val trimmed = rawNotes.trim()
        if (trimmed.isEmpty()) {
            return AiCallResult.Error(AiErrorKind.EMPTY_NOTES)
        }
        val systemPrompt = "Convert the user's raw notes into a clean checklist of concise action items. " +
            "Respond ONLY with a JSON array of short strings (no markdown, no explanation). " +
            "Maximum 15 items."
        val response = sendChat(config, systemPrompt, trimmed, maxTokens = 512)
        return when (response) {
            is AiCallResult.Error -> response
            is AiCallResult.Success -> {
                val parsed = parseChecklistItems(response.data)
                if (parsed.isEmpty()) {
                    AiCallResult.Error(AiErrorKind.PARSE_ERROR)
                } else {
                    AiCallResult.Success(parsed)
                }
            }
        }
    }

    private suspend fun sendChat(
        config: AiConfig,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): AiCallResult<String> = withContext(Dispatchers.IO) {
        when (config.provider) {
            AiProviderType.OFFLINE_ONLY -> AiCallResult.Error(AiErrorKind.DISABLED)
            AiProviderType.GEMINI_BYOK -> callGemini(config, systemPrompt, userPrompt, maxTokens)
            AiProviderType.OPENAI_COMPATIBLE -> callOpenAiCompatible(config, systemPrompt, userPrompt, maxTokens)
        }
    }

    private fun callGemini(
        config: AiConfig,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): AiCallResult<String> {
        val apiKey = credentialStore.getGeminiKey()?.takeIf { it.isNotBlank() }
            ?: return AiCallResult.Error(AiErrorKind.MISSING_KEY)
        if (!isNetworkConnected()) {
            return AiCallResult.Error(AiErrorKind.OFFLINE)
        }

        val rawModel = config.geminiModel.trim().ifEmpty { AiConfig.DEFAULT_GEMINI_MODEL }
        val safeModel = if (MODEL_NAME_REGEX.matches(rawModel)) {
            rawModel
        } else {
            AiConfig.DEFAULT_GEMINI_MODEL
        }
        val encodedModel = URLEncoder.encode(safeModel, StandardCharsets.UTF_8.name())
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent"

        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemPrompt))
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.3)
                    put("maxOutputTokens", maxTokens)
                }
            )
        }

        val headers = mapOf(
            "x-goog-api-key" to apiKey,
            "Content-Type" to "application/json; charset=utf-8"
        )
        return when (val raw = executePost(endpoint, headers, payload.toString())) {
            is AiCallResult.Error -> raw
            is AiCallResult.Success -> extractGeminiText(raw.data)
        }
    }

    private fun callOpenAiCompatible(
        config: AiConfig,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): AiCallResult<String> {
        val validatedUrl = buildAndValidateOpenAiEndpoint(config.openAiBaseUrl)
            ?: return when {
                config.openAiBaseUrl.trim().isEmpty() -> AiCallResult.Error(AiErrorKind.MISSING_URL)
                isDisallowedCleartext(config.openAiBaseUrl.trim()) -> AiCallResult.Error(AiErrorKind.INSECURE_URL)
                else -> AiCallResult.Error(AiErrorKind.INVALID_URL)
            }

        val uri = runCatching { URI(validatedUrl) }.getOrNull()
            ?: return AiCallResult.Error(AiErrorKind.INVALID_URL)
        val isLoopback = isLocalHost(uri.host.orEmpty())
        if (!isLoopback && !isNetworkConnected()) {
            return AiCallResult.Error(AiErrorKind.OFFLINE)
        }

        val model = config.openAiModel.trim().ifEmpty { AiConfig.DEFAULT_OPENAI_MODEL }
        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", 0.3)
            put("max_tokens", maxTokens)
            put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", systemPrompt))
                    .put(JSONObject().put("role", "user").put("content", userPrompt))
            )
        }

        val headers = buildMap {
            put("Content-Type", "application/json; charset=utf-8")
            val optionalKey = credentialStore.getOpenAiKey()?.takeIf { it.isNotBlank() }
            if (optionalKey != null) {
                put("Authorization", "Bearer $optionalKey")
            }
        }
        return when (val raw = executePost(validatedUrl, headers, payload.toString())) {
            is AiCallResult.Error -> raw
            is AiCallResult.Success -> extractOpenAiText(raw.data)
        }
    }

    private fun executePost(
        endpoint: String,
        headers: Map<String, String>,
        jsonBody: String
    ): AiCallResult<String> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(endpoint)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                useCaches = false
                instanceFollowRedirects = false
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            connection.outputStream.use { out ->
                out.write(jsonBody.toByteArray(StandardCharsets.UTF_8))
                out.flush()
            }

            val code = connection.responseCode
            if (code in 200..299) {
                val body = connection.inputStream.use { readBoundedUtf8(it) }
                AiCallResult.Success(body)
            } else {
                // Consume error stream defensively without logging sensitive contents
                runCatching { connection.errorStream?.close() }
                AiCallResult.Error(AiErrorKind.HTTP_ERROR, httpCode = code)
            }
        } catch (_: SocketTimeoutException) {
            AiCallResult.Error(AiErrorKind.TIMEOUT)
        } catch (_: UnknownHostException) {
            AiCallResult.Error(AiErrorKind.OFFLINE)
        } catch (_: IOException) {
            AiCallResult.Error(AiErrorKind.GENERIC)
        } catch (_: SecurityException) {
            AiCallResult.Error(AiErrorKind.GENERIC)
        } finally {
            connection?.disconnect()
        }
    }

    private fun readBoundedUtf8(input: InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var total = 0
        while (total < MAX_RESPONSE_BYTES) {
            val read = input.read(buffer, 0, minOf(buffer.size, MAX_RESPONSE_BYTES - total))
            if (read == -1) break
            output.write(buffer, 0, read)
            total += read
        }
        return output.toString(StandardCharsets.UTF_8.name())
    }

    private fun extractGeminiText(responseBody: String): AiCallResult<String> {
        return runCatching {
            val root = JSONObject(responseBody)
            val candidates = root.optJSONArray("candidates") ?: return AiCallResult.Error(AiErrorKind.PARSE_ERROR)
            val first = candidates.optJSONObject(0) ?: return AiCallResult.Error(AiErrorKind.PARSE_ERROR)
            val content = first.optJSONObject("content") ?: return AiCallResult.Error(AiErrorKind.PARSE_ERROR)
            val parts = content.optJSONArray("parts") ?: return AiCallResult.Error(AiErrorKind.PARSE_ERROR)
            val text = buildString {
                for (i in 0 until parts.length()) {
                    val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (partText.isNotEmpty()) {
                        if (isNotEmpty()) append('\n')
                        append(partText)
                    }
                }
            }.trim()
            if (text.isEmpty()) AiCallResult.Error(AiErrorKind.PARSE_ERROR) else AiCallResult.Success(text)
        }.getOrElse {
            AiCallResult.Error(AiErrorKind.PARSE_ERROR)
        }
    }

    private fun extractOpenAiText(responseBody: String): AiCallResult<String> {
        return runCatching {
            val root = JSONObject(responseBody)
            val choices = root.optJSONArray("choices") ?: return AiCallResult.Error(AiErrorKind.PARSE_ERROR)
            val first = choices.optJSONObject(0) ?: return AiCallResult.Error(AiErrorKind.PARSE_ERROR)
            val message = first.optJSONObject("message")
            val text = (message?.optString("content") ?: first.optString("text")).trim()
            if (text.isEmpty()) AiCallResult.Error(AiErrorKind.PARSE_ERROR) else AiCallResult.Success(text)
        }.getOrElse {
            AiCallResult.Error(AiErrorKind.PARSE_ERROR)
        }
    }

    internal fun parseChecklistItems(rawText: String): List<String> {
        val cleaned = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        // Prefer JSON array output if present
        val jsonArrayText = run {
            val start = cleaned.indexOf('[')
            val end = cleaned.lastIndexOf(']')
            if (start >= 0 && end > start) cleaned.substring(start, end + 1) else null
        }
        if (jsonArrayText != null) {
            val parsedJson = runCatching {
                val arr = JSONArray(jsonArrayText)
                buildList {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i).trim()
                        if (item.isNotEmpty()) add(item.take(MAX_CHECKLIST_ITEM_LENGTH))
                    }
                }
            }.getOrNull()
            if (!parsedJson.isNullOrEmpty()) {
                return parsedJson.distinct().take(MAX_CHECKLIST_ITEMS)
            }
        }

        // Fallback to line-by-line bullet parsing
        return cleaned
            .lineSequence()
            .map { line ->
                line.trim()
                    .replace(Regex("^([•\\-*]|\\d+[.)]|\\[[ xX]?])\\s*"), "")
                    .trim()
            }
            .filter { it.isNotEmpty() }
            .map { it.take(MAX_CHECKLIST_ITEM_LENGTH) }
            .distinct()
            .take(MAX_CHECKLIST_ITEMS)
            .toList()
    }

    private fun buildAndValidateOpenAiEndpoint(rawBaseUrl: String): String? {
        val trimmed = rawBaseUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (host.isEmpty() || uri.rawUserInfo != null) return null
        if (scheme != "https" && !(scheme == "http" && isLocalHost(host))) return null

        val path = uri.rawPath.orEmpty().trimEnd('/')
        val fullUrl = when {
            path.endsWith("/chat/completions") -> trimmed
            path.endsWith("/v1") -> "$trimmed/chat/completions"
            path.isEmpty() -> "$trimmed/v1/chat/completions"
            else -> "$trimmed/chat/completions"
        }
        return if (runCatching { URL(fullUrl) }.isSuccess) fullUrl else null
    }

    private fun isDisallowedCleartext(rawBaseUrl: String): Boolean {
        val uri = runCatching { URI(rawBaseUrl) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        val host = uri.host?.lowercase() ?: return false
        return scheme == "http" && host.isNotEmpty() && !isLocalHost(host)
    }

    private fun isLocalHost(host: String): Boolean {
        val lower = host.lowercase()
        return lower == "localhost" ||
            lower == "127.0.0.1" ||
            lower == "10.0.2.2"
    }

    private fun isNetworkConnected(): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 20_000
        private const val MAX_RESPONSE_BYTES = 256 * 1024
        private const val MAX_CHECKLIST_ITEMS = 15
        private const val MAX_CHECKLIST_ITEM_LENGTH = 120
        private val MODEL_NAME_REGEX = Regex("^[a-zA-Z0-9._-]+$")
    }
}
