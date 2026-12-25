package com.example.data.icons

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Xml
import androidx.core.content.res.ResourcesCompat
import com.example.model.IconPackEntry
import com.example.model.IconPackInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Discovers installed third-party ADW / Nova icon packs, parses `appfilter.xml` and `drawable.xml`,
 * and loads drawables safely on [Dispatchers.IO].
 */
class IconPackManager(private val context: Context) {

    private val pm: PackageManager = context.packageManager
    private val appFilterCache = ConcurrentHashMap<String, Map<String, String>>()
    private val drawableListCache = ConcurrentHashMap<String, List<IconPackEntry>>()

    suspend fun getInstalledIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val actions = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")
        val seen = linkedMapOf<String, IconPackInfo>()

        for (action in actions) {
            val intent = Intent(action)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching {
                    pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
                }.getOrDefault(emptyList())
            } else {
                @Suppress("DEPRECATION")
                runCatching {
                    pm.queryIntentActivities(intent, 0)
                }.getOrDefault(emptyList())
            }
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || pkg in seen) continue
                val label = runCatching {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrDefault(pkg).trim().ifEmpty { pkg }
                seen[pkg] = IconPackInfo(packageName = pkg, label = label)
            }
        }
        seen.values.sortedBy { it.label.lowercase() }
    }

    fun getAppFilter(packPackage: String): Map<String, String> {
        appFilterCache[packPackage]?.let { return it }
        val parsed = runCatching { parseAppFilter(packPackage) }.getOrDefault(emptyMap())
        appFilterCache[packPackage] = parsed
        return parsed
    }

    suspend fun getPackEntries(packPackage: String): List<IconPackEntry> = withContext(Dispatchers.IO) {
        drawableListCache[packPackage]?.let { return@withContext it }
        val parsed = runCatching { parseDrawableList(packPackage) }.getOrDefault(emptyList())
        drawableListCache[packPackage] = parsed
        parsed
    }

    fun loadIconForComponent(
        packPackage: String,
        packageName: String,
        activityName: String
    ): Drawable? {
        val map = getAppFilter(packPackage)
        if (map.isEmpty()) return null
        val componentA = "ComponentInfo{$packageName/$activityName}"
        val componentB = if (activityName.startsWith(packageName)) {
            "ComponentInfo{$packageName/${activityName.removePrefix(packageName)}}"
        } else null
        val drawableName = map[componentA]
            ?: componentB?.let { map[it] }
            ?: map["ComponentInfo{$packageName/}"]
            ?: return null
        return loadDrawableByName(packPackage, drawableName)
    }

    fun loadDrawableByName(packPackage: String, drawableName: String): Drawable? {
        if (drawableName.isBlank()) return null
        return runCatching {
            val resources = pm.getResourcesForApplication(packPackage)
            val resId = resolveDrawableId(resources, packPackage, drawableName)
            if (resId != 0) {
                ResourcesCompat.getDrawable(resources, resId, null)
            } else null
        }.getOrNull()
    }

    fun clearCaches() {
        appFilterCache.clear()
        drawableListCache.clear()
    }

    private fun resolveDrawableId(resources: Resources, pkg: String, name: String): Int {
        val direct = resources.getIdentifier(name, "drawable", pkg)
        if (direct != 0) return direct
        return resources.getIdentifier(name, "mipmap", pkg)
    }

    private fun parseAppFilter(packPackage: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val resources = pm.getResourcesForApplication(packPackage)
        val xmlResId = resources.getIdentifier("appfilter", "xml", packPackage)
        if (xmlResId != 0) {
            val parser = resources.getXml(xmlResId)
            readAppFilterParser(parser, result)
            return result
        }
        val assetStream: InputStream? = runCatching { resources.assets.open("appfilter.xml") }.getOrNull()
        assetStream?.use { stream ->
            val parser = Xml.newPullParser()
            parser.setInput(stream, "UTF-8")
            readAppFilterParser(parser, result)
        }
        return result
    }

    private fun readAppFilterParser(parser: XmlPullParser, out: MutableMap<String, String>) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    out[component] = drawable
                }
            }
            event = parser.next()
        }
    }

    private fun parseDrawableList(packPackage: String): List<IconPackEntry> {
        val result = linkedMapOf<String, IconPackEntry>()
        val resources = pm.getResourcesForApplication(packPackage)
        val xmlResId = resources.getIdentifier("drawable", "xml", packPackage)
        if (xmlResId != 0) {
            readDrawableParser(resources.getXml(xmlResId), result)
        } else {
            runCatching { resources.assets.open("drawable.xml") }.getOrNull()?.use { stream ->
                val parser = Xml.newPullParser()
                parser.setInput(stream, "UTF-8")
                readDrawableParser(parser, result)
            }
        }
        // Fallback: surface unique drawables discovered from appfilter.xml if drawable.xml is missing
        if (result.isEmpty()) {
            getAppFilter(packPackage).values.distinct().sorted().take(400).forEach { name ->
                result[name] = IconPackEntry(
                    drawableName = name,
                    label = formatEntryLabel(name)
                )
            }
        }
        return result.values.toList()
    }

    private fun readDrawableParser(parser: XmlPullParser, out: MutableMap<String, IconPackEntry>) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && out.size < 600) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!drawable.isNullOrBlank() && drawable !in out) {
                    out[drawable] = IconPackEntry(
                        drawableName = drawable,
                        label = formatEntryLabel(drawable)
                    )
                }
            }
            event = parser.next()
        }
    }

    private fun formatEntryLabel(raw: String): String {
        return raw.replace('_', ' ').replace('-', ' ').trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}
