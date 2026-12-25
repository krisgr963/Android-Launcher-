package com.example.data.apps

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import com.example.model.AppInfo
import com.example.model.AppShortcutInfo
import com.example.model.AppShortcutMatch
import com.example.model.ProfileStatus
import com.example.model.UserProfileType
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
import java.util.concurrent.ConcurrentHashMap

/**
 * Queries launchable applications across all [UserManager.userProfiles] via [LauncherApps],
 * supports Work Profile pause/resume, Android 15+ Private Space lock/unlock, native app
 * shortcuts, badged icons cached on [Dispatchers.IO], and reactive package listeners.
 */
class AppRepository(
    private val context: Context,
    private val iconCache: IconCache,
    private val scope: CoroutineScope
) {
    val packageManager: PackageManager
        get() = context.packageManager

    private val launcherApps: LauncherApps? = context.getSystemService(LauncherApps::class.java)
    private val userManager: UserManager? = context.getSystemService(UserManager::class.java)

    private val userHandleBySerial = ConcurrentHashMap<Long, UserHandle>()
    private var workProfileHandle: UserHandle? = null
    private var privateSpaceHandle: UserHandle? = null

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    private val _icons = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val icons: StateFlow<Map<String, ImageBitmap>> = _icons.asStateFlow()

    private val _profileStatus = MutableStateFlow(ProfileStatus())
    val profileStatus: StateFlow<ProfileStatus> = _profileStatus.asStateFlow()

    private val _removedPackages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val removedPackages: SharedFlow<String> = _removedPackages.asSharedFlow()

    private var isReceiverRegistered = false
    private var isCallbackRegistered = false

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

    private val launcherAppsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            if (packageName != null) {
                iconCache.invalidatePackage(packageName)
                scope.launch {
                    _removedPackages.emit(packageName)
                    refreshApps()
                }
            }
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            scope.launch { refreshApps() }
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            if (packageName != null) iconCache.invalidatePackage(packageName)
            scope.launch { refreshApps() }
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            scope.launch { refreshApps() }
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            scope.launch { refreshApps() }
        }
    }

    fun registerPackageReceiver() {
        if (!isReceiverRegistered) {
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
        if (!isCallbackRegistered) {
            runCatching {
                launcherApps?.registerCallback(launcherAppsCallback)
                isCallbackRegistered = true
            }
        }
    }

    fun unregisterPackageReceiver() {
        if (isReceiverRegistered) {
            runCatching { context.unregisterReceiver(packageReceiver) }
            isReceiverRegistered = false
        }
        if (isCallbackRegistered) {
            runCatching { launcherApps?.unregisterCallback(launcherAppsCallback) }
            isCallbackRegistered = false
        }
    }

    fun getUserHandle(serialNumber: Long): UserHandle {
        return userHandleBySerial[serialNumber] ?: Process.myUserHandle()
    }

    fun launchApp(app: AppInfo): Boolean {
        val handle = getUserHandle(app.userSerialNumber)
        val component = ComponentName(app.packageName, app.activityName)
        val la = launcherApps
        if (la != null) {
            val launched = runCatching {
                la.startMainActivity(component, handle, null, null)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        // Fallback for primary profile
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                this.component = component
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppDetails(app: AppInfo) {
        val handle = getUserHandle(app.userSerialNumber)
        val component = ComponentName(app.packageName, app.activityName)
        val launched = runCatching {
            launcherApps?.startAppDetailsActivity(component, handle, null, null)
            true
        }.getOrDefault(false)
        if (!launched) {
            com.example.util.LauncherIntents.openAppInfo(context, app.packageName)
        }
    }

    suspend fun getShortcuts(app: AppInfo): List<AppShortcutInfo> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
        val la = launcherApps ?: return@withContext emptyList()
        queryShortcutsApi25(la, app)
    }

    @Volatile
    private var cachedShortcuts: List<AppShortcutInfo>? = null

    fun invalidateShortcutCache() {
        cachedShortcuts = null
    }

    suspend fun searchShortcuts(
        apps: List<AppInfo>,
        query: String,
        limit: Int = 5
    ): List<AppShortcutMatch> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2 || Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            return@withContext emptyList()
        }
        val la = launcherApps ?: return@withContext emptyList()
        val all = cachedShortcuts ?: queryAllShortcutsApi25(la, apps).also {
            cachedShortcuts = it
        }
        val appByPkgAndSerial = apps.associateBy { it.userSerialNumber to it.packageName }
        all.asSequence()
            .filter { !it.label.isBlank() && it.label.contains(trimmed, ignoreCase = true) }
            .mapNotNull { sc ->
                val parent = appByPkgAndSerial[sc.userSerialNumber to sc.packageName] ?: return@mapNotNull null
                if (parent.isHidden) return@mapNotNull null
                AppShortcutMatch(shortcut = sc, parentApp = parent)
            }
            .sortedBy { if (it.shortcut.label.startsWith(trimmed, ignoreCase = true)) 0 else 1 }
            .take(limit)
            .toList()
    }

    @RequiresApi(Build.VERSION_CODES.N_MR1)
    private fun queryAllShortcutsApi25(la: LauncherApps, apps: List<AppInfo>): List<AppShortcutInfo> {
        if (!la.hasShortcutHostPermission()) return emptyList()
        val seenPackages = mutableSetOf<Pair<Long, String>>()
        val collected = mutableListOf<AppShortcutInfo>()
        for (app in apps) {
            if (!seenPackages.add(app.userSerialNumber to app.packageName)) continue
            collected.addAll(queryShortcutsApi25(la, app))
        }
        return collected
    }

    @RequiresApi(Build.VERSION_CODES.N_MR1)
    private fun queryShortcutsApi25(la: LauncherApps, app: AppInfo): List<AppShortcutInfo> {
        if (!la.hasShortcutHostPermission()) return emptyList()
        val handle = getUserHandle(app.userSerialNumber)
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(app.packageName)
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        }
        return runCatching {
            la.getShortcuts(query, handle).orEmpty()
                .take(4)
                .map { info ->
                    val label = info.shortLabel?.toString()?.takeIf { it.isNotBlank() }
                        ?: info.longLabel?.toString()?.takeIf { it.isNotBlank() }
                        ?: info.id
                    AppShortcutInfo(
                        id = info.id,
                        packageName = info.`package`,
                        label = label,
                        userSerialNumber = app.userSerialNumber
                    )
                }
        }.getOrDefault(emptyList())
    }

    fun startShortcut(shortcut: AppShortcutInfo): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        val la = launcherApps ?: return false
        return startShortcutApi25(la, shortcut)
    }

    @RequiresApi(Build.VERSION_CODES.N_MR1)
    private fun startShortcutApi25(la: LauncherApps, shortcut: AppShortcutInfo): Boolean {
        val handle = getUserHandle(shortcut.userSerialNumber)
        return runCatching {
            la.startShortcut(shortcut.packageName, shortcut.id, null, null, handle)
            true
        }.getOrDefault(false)
    }

    fun setWorkProfilePaused(paused: Boolean): Boolean {
        val handle = workProfileHandle ?: return false
        return requestQuietMode(handle, paused)
    }

    fun setPrivateSpaceLocked(locked: Boolean): Boolean {
        val handle = privateSpaceHandle ?: return false
        return requestQuietMode(handle, locked)
    }

    private fun requestQuietMode(handle: UserHandle, enabled: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val ok = runCatching {
            userManager?.requestQuietModeEnabled(enabled, handle) ?: false
        }.getOrDefault(false)
        scope.launch { refreshApps() }
        return ok
    }

    suspend fun refreshApps(): List<AppInfo> {
        val (loaded, status) = withContext(Dispatchers.IO) {
            queryAllProfileApps()
        }
        _installedApps.value = loaded
        _profileStatus.value = status
        invalidateShortcutCache()
        val iconMap = iconCache.preloadAll(loaded) { serial -> userHandleBySerial[serial] }
        _icons.value = iconMap
        return loaded
    }

    suspend fun reloadIcons(apps: List<AppInfo>) {
        if (apps.isEmpty()) return
        val iconMap = iconCache.preloadAll(apps) { serial -> userHandleBySerial[serial] }
        _icons.value = iconMap
    }

    private fun queryAllProfileApps(): Pair<List<AppInfo>, ProfileStatus> {
        val la = launcherApps
        val um = userManager
        val selfPackage = context.packageName
        val myHandle = Process.myUserHandle()

        val result = mutableListOf<AppInfo>()
        var hasWork = false
        var isWorkPaused = false
        var hasPrivate = false
        var isPrivateLocked = false
        workProfileHandle = null
        privateSpaceHandle = null

        val profiles = runCatching { um?.userProfiles }.getOrNull().orEmpty()
        if (la != null && um != null && profiles.isNotEmpty()) {
            for (handle in profiles) {
                val serial = runCatching { um.getSerialNumberForUser(handle) }.getOrDefault(0L)
                userHandleBySerial[serial] = handle
                val profileType = classifyProfile(la, um, handle, myHandle)
                val quiet = runCatching { um.isQuietModeEnabled(handle) }.getOrDefault(false)

                when (profileType) {
                    UserProfileType.WORK -> {
                        hasWork = true
                        isWorkPaused = quiet
                        workProfileHandle = handle
                    }
                    UserProfileType.PRIVATE -> {
                        hasPrivate = true
                        isPrivateLocked = quiet
                        privateSpaceHandle = handle
                    }
                    UserProfileType.PERSONAL -> Unit
                }

                // Avoid listing locked Private Space apps until unlocked
                if (profileType == UserProfileType.PRIVATE && quiet) {
                    continue
                }

                val activities = runCatching { la.getActivityList(null, handle) }.getOrDefault(emptyList())
                for (activity in activities) {
                    val pkg = activity.componentName.packageName
                    if (pkg == selfPackage && profileType == UserProfileType.PERSONAL) continue
                    val label = activity.label?.toString()?.trim()?.ifEmpty { pkg } ?: pkg
                    result.add(
                        AppInfo(
                            packageName = pkg,
                            activityName = activity.componentName.className,
                            label = label,
                            userSerialNumber = serial,
                            profileType = profileType
                        )
                    )
                }
            }
        } else {
            // Fallback using PackageManager for primary profile
            val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, 0)
            }
            userHandleBySerial[0L] = myHandle
            for (info in resolveInfos) {
                val actInfo = info.activityInfo ?: continue
                if (actInfo.packageName == selfPackage) continue
                val label = runCatching { info.loadLabel(packageManager).toString() }
                    .getOrDefault(actInfo.packageName)
                    .trim()
                    .ifEmpty { actInfo.packageName }
                result.add(
                    AppInfo(
                        packageName = actInfo.packageName,
                        activityName = actInfo.name,
                        label = label,
                        userSerialNumber = 0L,
                        profileType = UserProfileType.PERSONAL
                    )
                )
            }
        }

        val sorted = result
            .distinctBy { it.componentKey }
            .sortedBy { it.label.lowercase() }

        return sorted to ProfileStatus(
            hasWorkProfile = hasWork,
            isWorkPaused = isWorkPaused,
            hasPrivateSpace = hasPrivate,
            isPrivateLocked = isPrivateLocked
        )
    }

    private fun classifyProfile(
        la: LauncherApps,
        um: UserManager,
        handle: UserHandle,
        myHandle: UserHandle
    ): UserProfileType {
        if (handle == myHandle) return UserProfileType.PERSONAL
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val userType = runCatching { la.getLauncherUserInfo(handle)?.userType }.getOrNull()
            if (userType == UserManager.USER_TYPE_PROFILE_PRIVATE) {
                return UserProfileType.PRIVATE
            }
            if (userType == UserManager.USER_TYPE_PROFILE_MANAGED) {
                return UserProfileType.WORK
            }
        }
        val isManaged = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { um.isManagedProfile }.getOrDefault(false)
        } else {
            false
        }
        return if (isManaged || handle != myHandle) UserProfileType.WORK else UserProfileType.PERSONAL
    }
}
