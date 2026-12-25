package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.icons.IconPackManager
import com.example.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Thread-safe icon cache converting Android [Drawable] icons into crisp [ImageBitmap]s
 * on [Dispatchers.IO]. Priority: per-app custom icon -> active global icon pack -> badged system icon.
 */
class IconCache(
    private val context: Context,
    private val iconPackManager: IconPackManager,
    private val iconSizePx: Int = 168
) {
    private val cache = LruCache<String, ImageBitmap>(240)

    @Volatile
    var activeIconPackPackage: String? = null

    fun setGlobalIconPack(packageName: String?) {
        if (activeIconPackPackage != packageName) {
            activeIconPackPackage = packageName
            cache.evictAll()
        }
    }

    fun getCached(cacheKey: String): ImageBitmap? = cache.get(cacheKey)

    private fun buildCacheKey(app: AppInfo, globalPack: String?): String {
        val overridePart = if (!app.customIconPackPkg.isNullOrBlank() && !app.customIconName.isNullOrBlank()) {
            "c:${app.customIconPackPkg}:${app.customIconName}"
        } else {
            "g:${globalPack.orEmpty()}"
        }
        return "${app.componentKey}|$overridePart"
    }

    suspend fun preloadAll(
        apps: List<AppInfo>,
        handleLookup: (Long) -> UserHandle?
    ): Map<String, ImageBitmap> = withContext(Dispatchers.IO) {
        val globalPack = activeIconPackPackage
        val result = HashMap<String, ImageBitmap>(apps.size)
        for (app in apps) {
            val cacheKey = buildCacheKey(app, globalPack)
            val cached = cache.get(cacheKey)
            if (cached != null) {
                result[app.componentKey] = cached
            } else {
                val loaded = runCatching {
                    val drawable = loadDrawable(app, globalPack, handleLookup(app.userSerialNumber))
                    drawableToBitmap(drawable, iconSizePx).asImageBitmap()
                }.getOrNull()
                if (loaded != null) {
                    cache.put(cacheKey, loaded)
                    result[app.componentKey] = loaded
                }
            }
        }
        result
    }

    suspend fun loadPackPreviewBitmap(packPackage: String, drawableName: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val key = "packpreview:$packPackage:$drawableName"
            cache.get(key)?.let { return@withContext it }
            val drawable = iconPackManager.loadDrawableByName(packPackage, drawableName) ?: return@withContext null
            runCatching {
                val bmp = drawableToBitmap(drawable, 128).asImageBitmap()
                cache.put(key, bmp)
                bmp
            }.getOrNull()
        }

    private fun loadDrawable(
        app: AppInfo,
        globalPack: String?,
        userHandle: UserHandle?
    ): Drawable {
        // 1. Per-app custom icon override
        if (!app.customIconPackPkg.isNullOrBlank() && !app.customIconName.isNullOrBlank()) {
            iconPackManager.loadDrawableByName(app.customIconPackPkg, app.customIconName)?.let {
                return it
            }
        }

        // 2. Global third-party icon pack
        if (!globalPack.isNullOrBlank()) {
            iconPackManager.loadIconForComponent(globalPack, app.packageName, app.activityName)?.let {
                return it
            }
        }

        // 3. System badged icon via LauncherApps (preserves Work & Private badges)
        val densityDpi = context.resources.displayMetrics.densityDpi
        if (userHandle != null) {
            val launcherApps = context.getSystemService(LauncherApps::class.java)
            if (launcherApps != null) {
                val matches = runCatching {
                    launcherApps.getActivityList(app.packageName, userHandle)
                }.getOrNull()
                val info = matches?.firstOrNull { it.componentName.className == app.activityName }
                    ?: matches?.firstOrNull()
                if (info != null) {
                    return info.getBadgedIcon(densityDpi)
                }
            }
        }
        val pm = context.packageManager
        val component = ComponentName(app.packageName, app.activityName)
        return try {
            pm.getActivityIcon(component)
        } catch (_: PackageManager.NameNotFoundException) {
            pm.getApplicationIcon(app.packageName)
        }
    }

    fun invalidatePackage(packageName: String) {
        val snapshot = cache.snapshot()
        snapshot.keys
            .filter { it.startsWith("$packageName/") || it.contains(":$packageName/") }
            .forEach { cache.remove(it) }
    }

    fun invalidateApp(componentKey: String) {
        val snapshot = cache.snapshot()
        snapshot.keys
            .filter { it.startsWith("$componentKey|") }
            .forEach { cache.remove(it) }
    }

    fun clear() {
        cache.evictAll()
    }

    fun drawableToBitmap(drawable: Drawable, sizePx: Int = iconSizePx): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width == sizePx && src.height == sizePx) {
                return src
            }
            return Bitmap.createScaledBitmap(src, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
