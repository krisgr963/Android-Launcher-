package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Thread-safe icon cache converting Android [Drawable] icons into crisp [ImageBitmap]s
 * on [Dispatchers.IO] to keep scrolling and drag-and-drop jank-free.
 */
class IconCache(
    private val context: Context,
    private val iconSizePx: Int = 168
) {
    private val cache = LruCache<String, ImageBitmap>(180)

    fun getCached(componentKey: String): ImageBitmap? = cache.get(componentKey)

    suspend fun getOrLoad(app: AppInfo): ImageBitmap? {
        cache.get(app.componentKey)?.let { return it }
        return withContext(Dispatchers.IO) {
            cache.get(app.componentKey)?.let { return@withContext it }
            runCatching {
                val pm = context.packageManager
                val component = ComponentName(app.packageName, app.activityName)
                val drawable = try {
                    pm.getActivityIcon(component)
                } catch (_: PackageManager.NameNotFoundException) {
                    pm.getApplicationIcon(app.packageName)
                }
                val bitmap = drawableToBitmap(drawable, iconSizePx)
                val imageBitmap = bitmap.asImageBitmap()
                cache.put(app.componentKey, imageBitmap)
                imageBitmap
            }.getOrNull()
        }
    }

    suspend fun preloadAll(apps: List<AppInfo>): Map<String, ImageBitmap> =
        withContext(Dispatchers.IO) {
            val result = HashMap<String, ImageBitmap>(apps.size)
            for (app in apps) {
                val cached = cache.get(app.componentKey)
                if (cached != null) {
                    result[app.componentKey] = cached
                } else {
                    val loaded = runCatching {
                        val pm = context.packageManager
                        val component = ComponentName(app.packageName, app.activityName)
                        val drawable = try {
                            pm.getActivityIcon(component)
                        } catch (_: PackageManager.NameNotFoundException) {
                            pm.getApplicationIcon(app.packageName)
                        }
                        drawableToBitmap(drawable, iconSizePx).asImageBitmap()
                    }.getOrNull()
                    if (loaded != null) {
                        cache.put(app.componentKey, loaded)
                        result[app.componentKey] = loaded
                    }
                }
            }
            result
        }

    fun invalidatePackage(packageName: String) {
        val snapshot = cache.snapshot()
        val prefix = "$packageName/"
        snapshot.keys.filter { it.startsWith(prefix) }.forEach { cache.remove(it) }
    }

    fun clear() {
        cache.evictAll()
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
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
