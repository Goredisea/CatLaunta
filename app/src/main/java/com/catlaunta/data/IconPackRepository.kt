package com.catlaunta.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Xml
import com.catlaunta.model.IconPackInfo
import java.io.File
import java.io.InputStream
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

/**
 * Discovers ADW/Nova/AndDoes icon packs and reads their appfilter.xml. Only the
 * selected pack is parsed, and the parsed map is cached per pack version.
 */
class IconPackRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val lock = Any()
    private val packCache = mutableMapOf<String, PackData>()

    suspend fun loadInstalledPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, IconPackInfo>()

        THEME_ACTIONS.forEach { action ->
            val intent = Intent(action).addCategory(Intent.CATEGORY_DEFAULT)
            @Suppress("DEPRECATION")
            runCatching { packageManager.queryIntentActivities(intent, 0) }
                .getOrDefault(emptyList()).forEach { info ->
                val packageName = info.activityInfo?.packageName ?: return@forEach
                if (packageName == appContext.packageName || packageName in found) {
                    return@forEach
                }
                val label = runCatching {
                    packageManager.getApplicationLabel(
                        packageManager.getApplicationInfo(packageName, 0),
                    ).toString()
                }.getOrDefault(packageName)
                found[packageName] = IconPackInfo(packageName, label)
            }
        }

        found.values.sortedWith(
            compareBy<IconPackInfo>(
                { it.packageName !in ARCTICONS_PACKAGES },
                { it.label.lowercase(Locale.ROOT) },
            ),
        )
    }

    suspend fun drawableFor(
        packPackage: String?,
        component: ComponentName,
    ): Drawable? {
        if (packPackage.isNullOrBlank()) return null
        val data = packData(packPackage) ?: return null
        val drawableName = AppFilter.resolveDrawableName(
            data.drawables,
            data.packageDrawables,
            component.flattenToString(),
        ) ?: return null
        return data.drawable(packPackage, drawableName)
    }

    fun invalidate(packageName: String? = null) {
        synchronized(lock) {
            if (packageName.isNullOrBlank()) {
                packCache.clear()
            } else {
                packCache.remove(packageName)
            }
        }
    }

    private suspend fun packData(packageName: String): PackData? = withContext(Dispatchers.IO) {
        val version = runCatching {
            packageManager.getPackageInfo(packageName, 0).lastUpdateTime
        }.getOrDefault(0L)
        if (version == 0L) return@withContext null

        synchronized(lock) {
            packCache[packageName]?.takeIf { it.lastUpdateTime == version }
        }?.let { return@withContext it }

        // Disk level: the parsed appfilter map for this exact pack version.
        // Only a lastUpdateTime change (pack updated) invalidates it.
        val fromDisk = runCatching { loadPackFromDisk(packageName, version) }.getOrNull()
        if (fromDisk != null) {
            synchronized(lock) { packCache[packageName] = fromDisk }
            return@withContext fromDisk
        }

        val loaded = runCatching { loadPack(packageName, version) }.getOrNull()
            ?: return@withContext null
        runCatching { savePackToDisk(packageName, version, loaded.drawables) }
        synchronized(lock) { packCache[packageName] = loaded }
        loaded
    }

    private fun indexFile(packageName: String): File {
        val dir = File(appContext.cacheDir, "iconpacks").apply { mkdirs() }
        val safe = packageName.map { c ->
            if (c.isLetterOrDigit() || c == '.' || c == '_' || c == '-') c else '_'
        }.joinToString("")
        return File(dir, "$safe.json")
    }

    private fun loadPackFromDisk(packageName: String, version: Long): PackData? {
        val file = indexFile(packageName)
        if (!file.exists()) return null
        val cached = IconPackIndexCodec.decode(file.readText()) ?: return null
        if (cached.packageName != packageName || cached.lastUpdateTime != version) return null
        if (cached.drawables.isEmpty()) return null
        val packContext = appContext.createPackageContext(packageName, 0)
        return PackData(
            resources = packContext.resources,
            drawables = cached.drawables,
            lastUpdateTime = version,
        )
    }

    private fun savePackToDisk(packageName: String, version: Long, drawables: Map<String, String>) {
        val file = indexFile(packageName)
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(IconPackIndexCodec.encode(packageName, version, drawables))
        if (!tmp.renameTo(file)) {
            file.writeText(IconPackIndexCodec.encode(packageName, version, drawables))
            tmp.delete()
        }
    }

    private fun loadPack(packageName: String, version: Long): PackData? {
        val packContext = appContext.createPackageContext(packageName, 0)
        val drawables = readAppFilter(packContext) ?: return null
        if (drawables.isEmpty()) return null
        return PackData(
            resources = packContext.resources,
            drawables = drawables,
            lastUpdateTime = version,
        )
    }

    private fun readAppFilter(context: Context): Map<String, String>? {
        val input = openAppFilter(context) ?: return null
        return input.use { stream ->
            val parser = Xml.newPullParser()
            runCatching {
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            }
            runCatching {
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            }
            parser.setInput(stream, null)

            val drawables = HashMap<String, String>()
            var event = parser.eventType
            var count = 0
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = AppFilter.normalizeComponent(
                        parser.getAttributeValue(null, "component"),
                    )
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (component != null && !drawable.isNullOrBlank()) {
                        drawables[component] = drawable
                        count++
                        if (count >= MAX_ENTRIES) break
                    }
                }
                event = runCatching { parser.next() }.getOrNull()
                    ?: break
            }
            drawables
        }
    }

    private fun openAppFilter(context: Context): InputStream? {
        runCatching { context.assets.open("appfilter.xml") }
            .getOrNull()
            ?.let { return it }

        val xmlId = context.resources.getIdentifier(
            "appfilter",
            "xml",
            context.packageName,
        )
        if (xmlId != 0) {
            return runCatching { context.resources.openRawResource(xmlId) }.getOrNull()
        }

        val rawId = context.resources.getIdentifier(
            "appfilter",
            "raw",
            context.packageName,
        )
        if (rawId == 0) return null
        return runCatching { context.resources.openRawResource(rawId) }.getOrNull()
    }

    private class PackData(
        val resources: Resources,
        val drawables: Map<String, String>,
        val lastUpdateTime: Long,
    ) {
        val packageDrawables: Map<String, String> = AppFilter.uniquePackageDrawables(drawables)
        private val resourceIds = mutableMapOf<String, Int>()

        fun drawable(packageName: String, drawableName: String): Drawable? {
            val id = synchronized(resourceIds) {
                resourceIds.getOrPut(drawableName) {
                    runCatching {
                        resources.getIdentifier(drawableName, "drawable", packageName)
                            .takeIf { it != 0 }
                            ?: resources.getIdentifier(drawableName, "mipmap", packageName)
                    }.getOrDefault(0)
                }
            }
            if (id == 0) return null
            return runCatching { resources.getDrawable(id, null) }.getOrNull()
        }
    }

    companion object {
        val ARCTICONS_PACKAGES = setOf(
            "com.donnnno.arcticons",
            "com.donnnno.arcticons.you",
        )
        val THEME_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.anddoes.launcher.THEME",
        )
        const val MAX_ENTRIES = 20_000
    }
}

/** Parsed appfilter snapshot persisted per pack version (see disk cache). */
internal data class IconPackIndex(
    val packageName: String,
    val lastUpdateTime: Long,
    val drawables: Map<String, String>,
)

/** Pure JSON codec for [IconPackIndex] (unit-testable). */
internal object IconPackIndexCodec {

    fun encode(packageName: String, lastUpdateTime: Long, drawables: Map<String, String>): String =
        JsonWriter.write(
            linkedMapOf<String, Any?>(
                "package" to packageName,
                "lastUpdateTime" to lastUpdateTime,
                "drawables" to drawables,
            ),
        )

    fun decode(json: String?): IconPackIndex? {
        if (json.isNullOrBlank()) return null
        val parsed = runCatching { JsonParser(json).parseValue() }.getOrNull() as? Map<*, *>
            ?: return null
        @Suppress("UNCHECKED_CAST")
        val root = parsed as Map<String, Any?>
        val pkg = (root["package"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val version = (root["lastUpdateTime"] as? Number)?.toLong() ?: return null
        @Suppress("UNCHECKED_CAST")
        val raw = root["drawables"] as? Map<String, Any?> ?: return null
        val drawables = raw.entries.mapNotNull { (k, v) ->
            val ks = (k as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val vs = (v as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            ks to vs
        }.toMap()
        return IconPackIndex(pkg, version, drawables)
    }
}
