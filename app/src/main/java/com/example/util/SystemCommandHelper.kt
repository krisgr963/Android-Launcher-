package com.example.util

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import com.example.model.SystemCommandMatch
import com.example.model.SystemCommandType

/**
 * Matches system keywords typed into Universal Search and handles instant actions
 * such as toggling the device flashlight or opening system panels.
 */
object SystemCommandHelper {

    private data class CommandRule(
        val type: SystemCommandType,
        val keywords: List<String>
    )

    private val RULES = listOf(
        CommandRule(SystemCommandType.WIFI, listOf("wifi", "wi-fi", "internet", "network")),
        CommandRule(SystemCommandType.BLUETOOTH, listOf("bluetooth", "bt", "headphones")),
        CommandRule(SystemCommandType.FLASHLIGHT, listOf("flashlight", "torch", "flash", "light")),
        CommandRule(SystemCommandType.SETTINGS, listOf("settings", "preferences", "prefs")),
        CommandRule(SystemCommandType.BATTERY, listOf("battery", "power", "charging", "saver")),
        CommandRule(SystemCommandType.ALARM, listOf("alarm", "timer", "clock", "wake"))
    )

    fun matchCommands(query: String, isFlashlightOn: Boolean): List<SystemCommandMatch> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        return RULES.mapNotNull { rule ->
            val matched = rule.keywords.any { kw ->
                kw.startsWith(q) || q.contains(kw)
            }
            if (matched) {
                SystemCommandMatch(
                    type = rule.type,
                    isActive = rule.type == SystemCommandType.FLASHLIGHT && isFlashlightOn
                )
            } else null
        }
    }

    /**
     * Toggles the rear camera torch without requiring runtime CAMERA permission (API 23+).
     * Returns the new torch state on success, or null if no flash unit exists.
     */
    fun toggleFlashlight(context: Context, currentlyOn: Boolean): Boolean? {
        val cameraManager = context.getSystemService(CameraManager::class.java) ?: return null
        return runCatching {
            val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return null

            val target = !currentlyOn
            cameraManager.setTorchMode(torchCameraId, target)
            target
        }.getOrNull()
    }
}
