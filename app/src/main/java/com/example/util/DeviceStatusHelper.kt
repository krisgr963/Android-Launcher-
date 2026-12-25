package com.example.util

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import com.example.model.DeviceStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads live device telemetry (battery percentage/charging, internal storage, Wi-Fi state)
 * directly from Android system services.
 */
object DeviceStatusHelper {

    private const val BYTES_PER_GB = 1024f * 1024f * 1024f

    suspend fun read(context: Context): DeviceStatus = withContext(Dispatchers.IO) {
        val battery = readBattery(context)
        val (usedGb, totalGb) = readStorage()
        val wifiOn = isWifiConnected(context)
        DeviceStatus(
            batteryPercent = battery.first,
            isCharging = battery.second,
            storageUsedGb = usedGb,
            storageTotalGb = totalGb,
            isWifiConnected = wifiOn
        )
    }

    private fun readBattery(context: Context): Pair<Int, Boolean> {
        return runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            pct to charging
        }.getOrDefault(0 to false)
    }

    private fun readStorage(): Pair<Float, Float> {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalBytes = stat.totalBytes.toFloat()
            val freeBytes = stat.availableBytes.toFloat()
            val usedGb = ((totalBytes - freeBytes) / BYTES_PER_GB).coerceAtLeast(0f)
            val totalGb = (totalBytes / BYTES_PER_GB).coerceAtLeast(0f)
            usedGb to totalGb
        }.getOrDefault(0f to 0f)
    }

    private fun isWifiConnected(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }.getOrDefault(false)
    }
}
