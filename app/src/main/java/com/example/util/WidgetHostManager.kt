package com.example.util

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import android.util.LruCache
import android.util.SizeF
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ViewParent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.WidgetAppGroup
import com.example.model.WidgetItemInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil

/**
 * Custom [AppWidgetHostView] subclass that preserves normal widget taps/clicks while cleanly
 * forwarding long-press gestures to Compose so users can enter resize/move/delete mode.
 */
class LauncherAppWidgetHostView(context: Context) : AppWidgetHostView(context) {
    var onLongPressWidget: (() -> Unit)? = null

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onLongPress(e: MotionEvent) {
                onLongPressWidget?.invoke()
            }
        }
    )

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(ev)
        if (ev.action == MotionEvent.ACTION_DOWN) {
            parent?.requestDisallowInterceptTouchEvent(false)
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(event)
        return super.onTouchEvent(event)
    }

    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        val p: ViewParent? = parent
        p?.requestDisallowInterceptTouchEvent(disallowIntercept)
    }
}

/**
 * Central manager for Android [AppWidgetHost] and [AppWidgetManager].
 *
 * Keeps widget host views bound strictly to the current Activity lifetime and cleared in
 * [clearHostViews] during Activity destruction to guarantee zero memory leaks.
 */
class WidgetHostManager(context: Context) {

    private val appContext = context.applicationContext
    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    val appWidgetHost: AppWidgetHost = object : AppWidgetHost(appContext, HOST_ID) {
        override fun onCreateView(
            context: Context,
            appWidgetId: Int,
            appWidget: AppWidgetProviderInfo?
        ): AppWidgetHostView {
            return LauncherAppWidgetHostView(context)
        }
    }

    private val hostViews = ConcurrentHashMap<Int, LauncherAppWidgetHostView>()
    private val previewCache = LruCache<String, ImageBitmap>(80)

    private var isListening = false

    fun startListening() {
        if (isListening) return
        runCatching {
            appWidgetHost.startListening()
            isListening = true
        }
    }

    fun stopListening() {
        if (!isListening) return
        runCatching {
            appWidgetHost.stopListening()
        }
        isListening = false
    }

    fun allocateAppWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteAppWidgetId(appWidgetId: Int) {
        hostViews.remove(appWidgetId)?.onLongPressWidget = null
        runCatching {
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        }
    }

    fun deleteAppWidgetIds(ids: List<Int>) {
        ids.forEach { deleteAppWidgetId(it) }
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun findProviderInfo(componentName: ComponentName): AppWidgetProviderInfo? {
        return runCatching {
            appWidgetManager.installedProviders.firstOrNull { it.provider == componentName }
        }.getOrNull()
    }

    fun bindAppWidgetIdIfAllowed(appWidgetId: Int, provider: ComponentName): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
        }.getOrDefault(false)
    }

    fun getOrCreateHostView(
        activityContext: Context,
        appWidgetId: Int,
        onLongPress: () -> Unit
    ): LauncherAppWidgetHostView? {
        val existing = hostViews[appWidgetId]
        if (existing != null) {
            existing.onLongPressWidget = onLongPress
            // Detach from any previous Compose AndroidView parent before re-attaching
            (existing.parent as? android.view.ViewGroup)?.removeView(existing)
            return existing
        }
        val info = getAppWidgetInfo(appWidgetId) ?: return null
        val created = runCatching {
            appWidgetHost.createView(activityContext, appWidgetId, info) as LauncherAppWidgetHostView
        }.getOrNull() ?: return null
        created.setAppWidget(appWidgetId, info)
        created.onLongPressWidget = onLongPress
        hostViews[appWidgetId] = created
        return created
    }

    fun updateWidgetSize(appWidgetId: Int, widthDp: Int, heightDp: Int) {
        val view = hostViews[appWidgetId] ?: return
        val safeW = widthDp.coerceAtLeast(40)
        val safeH = heightDp.coerceAtLeast(40)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.updateAppWidgetSize(
                    Bundle(),
                    listOf(SizeF(safeW.toFloat(), safeH.toFloat()))
                )
            } else {
                @Suppress("DEPRECATION")
                view.updateAppWidgetSize(Bundle(), safeW, safeH, safeW, safeH)
            }
        }
    }

    /**
     * Releases all cached [AppWidgetHostView] instances holding an Activity context.
     * Call from MainActivity.onDestroy().
     */
    fun clearHostViews() {
        hostViews.values.forEach { view ->
            view.onLongPressWidget = null
            (view.parent as? android.view.ViewGroup)?.removeView(view)
        }
        hostViews.clear()
    }

    fun clearPreviewCache() {
        previewCache.evictAll()
    }

    suspend fun loadWidgetGroups(columns: Int, rows: Int): List<WidgetAppGroup> =
        withContext(Dispatchers.IO) {
            val pm = appContext.packageManager
            val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())
            val metrics = appContext.resources.displayMetrics

            providers
                .filter { it.provider != null }
                .mapNotNull { info ->
                    val pkg = info.provider.packageName
                    val appLabel = runCatching {
                        val appInfo = pm.getApplicationInfo(pkg, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    }.getOrDefault(pkg).trim().ifEmpty { pkg }

                    val widgetLabel = runCatching {
                        info.loadLabel(pm).toString()
                    }.getOrDefault(appLabel).trim().ifEmpty { appLabel }

                    val description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching { info.loadDescription(appContext)?.toString().orEmpty() }.getOrDefault("")
                    } else {
                        ""
                    }

                    val (spanX, spanY) = computeDefaultSpan(info, metrics, columns, rows)
                    val (minSpanX, minSpanY) = computeMinSpan(info, metrics, columns, rows)
                    val canResizeH = (info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL) != 0
                    val canResizeV = (info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL) != 0

                    WidgetItemInfo(
                        providerPackage = pkg,
                        providerClass = info.provider.className,
                        appLabel = appLabel,
                        widgetLabel = widgetLabel,
                        description = description,
                        spanX = spanX,
                        spanY = spanY,
                        minSpanX = minSpanX,
                        minSpanY = minSpanY,
                        canResizeHorizontally = canResizeH,
                        canResizeVertically = canResizeV
                    )
                }
                .groupBy { it.providerPackage }
                .map { (pkg, widgets) ->
                    WidgetAppGroup(
                        packageName = pkg,
                        appLabel = widgets.first().appLabel,
                        widgets = widgets.sortedBy { it.widgetLabel.lowercase() }
                    )
                }
                .sortedBy { it.appLabel.lowercase() }
        }

    suspend fun loadWidgetPreview(widget: WidgetItemInfo): ImageBitmap? {
        previewCache.get(widget.key)?.let { return it }
        return withContext(Dispatchers.IO) {
            previewCache.get(widget.key)?.let { return@withContext it }
            val info = findProviderInfo(ComponentName(widget.providerPackage, widget.providerClass))
                ?: return@withContext null
            val density = appContext.resources.displayMetrics.densityDpi
            val drawable = runCatching {
                info.loadPreviewImage(appContext, density)
                    ?: info.loadIcon(appContext, density)
            }.getOrNull() ?: return@withContext null

            val bitmap = drawableToScaledBitmap(drawable, maxWidthPx = 420, maxHeightPx = 240)
            val imageBitmap = bitmap.asImageBitmap()
            previewCache.put(widget.key, imageBitmap)
            imageBitmap
        }
    }

    fun getMinSpanForWidget(
        providerPackage: String,
        providerClass: String,
        columns: Int,
        rows: Int
    ): Pair<Int, Int> {
        val info = findProviderInfo(ComponentName(providerPackage, providerClass))
            ?: return 1 to 1
        return computeMinSpan(info, appContext.resources.displayMetrics, columns, rows)
    }

    private fun computeDefaultSpan(
        info: AppWidgetProviderInfo,
        metrics: DisplayMetrics,
        columns: Int,
        rows: Int
    ): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val targetW = info.targetCellWidth
            val targetH = info.targetCellHeight
            if (targetW > 0 && targetH > 0) {
                return targetW.coerceIn(1, columns) to targetH.coerceIn(1, rows)
            }
        }
        val minWidthDp = info.minWidth / metrics.density
        val minHeightDp = info.minHeight / metrics.density
        val spanX = cellsForSizeDp(minWidthDp).coerceIn(1, columns)
        val spanY = cellsForSizeDp(minHeightDp).coerceIn(1, rows)
        return spanX to spanY
    }

    private fun computeMinSpan(
        info: AppWidgetProviderInfo,
        metrics: DisplayMetrics,
        columns: Int,
        rows: Int
    ): Pair<Int, Int> {
        val rawW = if (info.minResizeWidth > 0) info.minResizeWidth else info.minWidth
        val rawH = if (info.minResizeHeight > 0) info.minResizeHeight else info.minHeight
        val spanX = cellsForSizeDp(rawW / metrics.density).coerceIn(1, columns)
        val spanY = cellsForSizeDp(rawH / metrics.density).coerceIn(1, rows)
        return spanX to spanY
    }

    private fun cellsForSizeDp(sizeDp: Float): Int {
        // Android standard guideline: cells = ceil((sizeDp + 30) / 70)
        return ceil(((sizeDp + 30f) / 70f).toDouble()).toInt().coerceAtLeast(1)
    }

    private fun drawableToScaledBitmap(
        drawable: Drawable,
        maxWidthPx: Int,
        maxHeightPx: Int
    ): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            val scale = minOf(
                maxWidthPx.toFloat() / src.width.coerceAtLeast(1),
                maxHeightPx.toFloat() / src.height.coerceAtLeast(1),
                1f
            )
            val w = (src.width * scale).toInt().coerceAtLeast(1)
            val h = (src.height * scale).toInt().coerceAtLeast(1)
            return if (w == src.width && h == src.height) src
            else Bitmap.createScaledBitmap(src, w, h, true)
        }
        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxHeightPx
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxHeightPx
        val scale = minOf(
            maxWidthPx.toFloat() / intrinsicW,
            maxHeightPx.toFloat() / intrinsicH,
            1f
        )
        val w = (intrinsicW * scale).toInt().coerceAtLeast(1)
        val h = (intrinsicH * scale).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        private const val HOST_ID = 0x51A7E
    }
}
