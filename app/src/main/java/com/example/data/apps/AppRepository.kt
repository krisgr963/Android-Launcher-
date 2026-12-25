package com.example.data.apps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import com.example.model.AppInfo
import com.example.util.IconCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Queries launchable applications via [PackageManager], caches icons on [Dispatchers.IO],
 * and monitors package install/remove/change broadcasts.
 */
class AppRepository(
    private val context: Context,
    private val iconCache: IconCache,
    private val scope: CoroutineScope
) {
    val packageManager: PackageManager
        get() = context.packageManager
    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    private val _icons = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val icons: StateFlow<Map<String, ImageBitmap>> = _icons.asStateFlow()

    private val _removedPackages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val removedPackages: SharedFlow<String> = _removedPackages.asSharedFlow()

    private var isReceiverRegistered = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val packageName = intent.data?.schemeSpecificPart
            val isReplacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)

            if (packageName != null) {
                iconCache.invalidatePackage(packageName)
            }

            scope.launch {
                if (action == Intent.ACTION_PACKAGE_REMOVED && !isReplacing && packageName != null) {
                    _removedPackages.emit(packageName)
                }
                refreshApps()
            }
        }
    }

    fun registerPackageReceiver() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            context,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        isReceiverRegistered = true
    }

    fun unregisterPackageReceiver() {
        if (!isReceiverRegistered) return
        runCatching { context.unregisterReceiver(packageReceiver) }
        isReceiverRegistered = false
    }

    suspend fun refreshApps(): List<AppInfo> {
        val loaded = withContext(Dispatchers.IO) {
            queryLaunchableApps()
        }
        _installedApps.value = loaded
        val iconMap = iconCache.preloadAll(loaded)
        _icons.value = iconMap
        return loaded
    }

    suspend fun getIcon(app: AppInfo): ImageBitmap? {
        _icons.value[app.componentKey]?.let { return it }
        val loaded = iconCache.getOrLoad(app)
        if (loaded != null) {
            _icons.value = _icons.value + (app.componentKey to loaded)
        }
        return loaded
    }

    private fun queryLaunchableApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val selfPackage = context.packageName
        return resolveInfos
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != selfPackage }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val act = info.activityInfo.name
                val label = runCatching { info.loadLabel(pm).toString() }
                    .getOrDefault(pkg)
                    .trim()
                    .ifEmpty { pkg }
                AppInfo(
                    packageName = pkg,
                    activityName = act,
                    label = label
                )
            }
            .distinctBy { it.componentKey }
            .sortedBy { it.label.lowercase() }
            .toList()
    }
}
