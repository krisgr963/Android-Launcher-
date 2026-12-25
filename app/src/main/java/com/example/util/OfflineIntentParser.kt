package com.example.util

import com.example.model.AppInfo
import com.example.model.OfflineIntentMatch
import com.example.model.OfflineIntentType

/**
 * Fast local offline intent parser for common device commands.
 * Runs synchronously in memory with zero network calls.
 */
object OfflineIntentParser {

    /**
     * Checks whether a search query starts with an AI prefix ("? " or "ai ")
     * and returns the stripped prompt if so.
     */
    fun extractAiPrefixPrompt(rawQuery: String): String? {
        val leadingTrimmed = rawQuery.trimStart()
        return when {
            leadingTrimmed.startsWith("? ") -> leadingTrimmed.drop(2).trim()
            leadingTrimmed.startsWith("ai ", ignoreCase = true) -> leadingTrimmed.drop(3).trim()
            leadingTrimmed.equals("?", ignoreCase = false) -> ""
            else -> null
        }
    }

    /**
     * Parses simple natural-language commands into instant local actions.
     */
    fun parse(rawQuery: String, installedApps: List<AppInfo>): OfflineIntentMatch? {
        val normalized = rawQuery
            .trim()
            .lowercase()
            .replace(Regex("[.!?]+$"), "")
            .replace(Regex("\\s+"), " ")
        if (normalized.length < 3) return null

        // Flashlight intents
        when (normalized) {
            "turn on flashlight",
            "switch on flashlight",
            "enable flashlight",
            "flashlight on",
            "turn on torch",
            "torch on",
            "light on" -> return OfflineIntentMatch(OfflineIntentType.FLASHLIGHT_ON)

            "turn off flashlight",
            "switch off flashlight",
            "disable flashlight",
            "flashlight off",
            "turn off torch",
            "torch off",
            "light off" -> return OfflineIntentMatch(OfflineIntentType.FLASHLIGHT_OFF)

            "toggle flashlight",
            "toggle torch",
            "flashlight",
            "torch" -> return OfflineIntentMatch(OfflineIntentType.FLASHLIGHT_TOGGLE)
        }

        // Camera intents
        when (normalized) {
            "open camera",
            "launch camera",
            "start camera",
            "take a photo",
            "take a picture",
            "take photo",
            "take picture" -> return OfflineIntentMatch(OfflineIntentType.OPEN_CAMERA)
        }

        // System shortcut intents
        when (normalized) {
            "open settings",
            "launch settings",
            "device settings",
            "system settings" -> return OfflineIntentMatch(OfflineIntentType.OPEN_SETTINGS)

            "open wifi",
            "open wi-fi",
            "turn on wifi",
            "turn on wi-fi",
            "wifi settings",
            "wi-fi settings" -> return OfflineIntentMatch(OfflineIntentType.OPEN_WIFI)

            "open bluetooth",
            "turn on bluetooth",
            "bluetooth settings" -> return OfflineIntentMatch(OfflineIntentType.OPEN_BLUETOOTH)

            "open battery",
            "battery settings",
            "check battery",
            "battery status" -> return OfflineIntentMatch(OfflineIntentType.OPEN_BATTERY)

            "set alarm",
            "set an alarm",
            "open alarm",
            "open clock",
            "open alarms",
            "launch clock" -> return OfflineIntentMatch(OfflineIntentType.OPEN_ALARM)
        }

        // "open <app>" / "launch <app>" / "start <app>"
        val openPrefixes = listOf("open ", "launch ", "start ")
        val matchedPrefix = openPrefixes.firstOrNull { normalized.startsWith(it) }
        if (matchedPrefix != null) {
            val appQuery = normalized.removePrefix(matchedPrefix).trim()
            if (appQuery.length >= 2) {
                val visibleApps = installedApps.filter { !it.isHidden }
                val exactMatch = visibleApps.firstOrNull {
                    it.displayLabel.equals(appQuery, ignoreCase = true) ||
                        it.label.equals(appQuery, ignoreCase = true)
                }
                val prefixMatch = exactMatch ?: visibleApps.firstOrNull {
                    it.displayLabel.lowercase().startsWith(appQuery) ||
                        it.label.lowercase().startsWith(appQuery)
                }
                val containsMatch = prefixMatch ?: visibleApps.firstOrNull {
                    it.displayLabel.lowercase().contains(appQuery) ||
                        it.label.lowercase().contains(appQuery)
                }
                if (containsMatch != null) {
                    return OfflineIntentMatch(
                        type = OfflineIntentType.OPEN_APP,
                        targetApp = containsMatch
                    )
                }
            }
        }

        return null
    }
}
