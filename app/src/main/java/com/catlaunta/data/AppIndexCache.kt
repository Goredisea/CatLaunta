package com.catlaunta.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Metadata snapshot of one launchable app, exactly as persisted in the
 * on-disk apps index. Equality of two snapshots decides whether the
 * PackageManager sync changed anything worth rewriting.
 */
data class CachedAppMeta(
    val packageName: String,
    val activityName: String,
    val label: String,
    val normalizedLabel: String,
    val category: Int,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
)

/** Pure JSON codec for the apps index (unit-testable, no Android stubs). */
object AppIndexCodec {

    fun encode(metas: List<CachedAppMeta>): String {
        val root = metas.map { meta ->
            linkedMapOf<String, Any?>(
                "packageName" to meta.packageName,
                "activityName" to meta.activityName,
                "label" to meta.label,
                "normalizedLabel" to meta.normalizedLabel,
                "category" to meta.category,
                "firstInstallTime" to meta.firstInstallTime,
                "lastUpdateTime" to meta.lastUpdateTime,
            )
        }
        return JsonWriter.write(root)
    }

    fun decode(json: String?): List<CachedAppMeta>? {
        if (json.isNullOrBlank()) return null
        val parsed = runCatching { JsonParser(json).parseValue() }.getOrNull() as? List<*>
            ?: return null
        val metas = parsed.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            val map = item as? Map<String, Any?> ?: return@mapNotNull null
            val pkg = (map["packageName"] as? String)?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val act = (map["activityName"] as? String)?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            CachedAppMeta(
                packageName = pkg,
                activityName = act,
                label = (map["label"] as? String)?.takeIf { it.isNotBlank() } ?: pkg,
                normalizedLabel = (map["normalizedLabel"] as? String).orEmpty(),
                category = (map["category"] as? Number)?.toInt() ?: -1,
                firstInstallTime = (map["firstInstallTime"] as? Number)?.toLong() ?: 0L,
                lastUpdateTime = (map["lastUpdateTime"] as? Number)?.toLong() ?: 0L,
            )
        }
        return metas.takeIf { it.isNotEmpty() }
    }
}

/**
 * Disk snapshot of the launcher catalog (`cacheDir/apps_index_cache.json`).
 * Read on startup for an instant first frame; rewritten only when the
 * PackageManager sync actually changes the catalog.
 */
class AppIndexCache(context: Context) {

    private val file: File = File(context.cacheDir, "apps_index_cache.json")

    suspend fun read(): List<CachedAppMeta>? = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists()) return@runCatching null
            AppIndexCodec.decode(file.readText())
        }.getOrNull()
    }

    /** Writes only when [metas] differs from the stored snapshot. */
    suspend fun writeIfChanged(metas: List<CachedAppMeta>) {
        withContext(Dispatchers.IO) {
            runCatching {
                val current = if (file.exists()) AppIndexCodec.decode(file.readText()) else null
                if (current == metas) return@runCatching
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writeText(AppIndexCodec.encode(metas))
                if (!tmp.renameTo(file)) {
                    file.writeText(AppIndexCodec.encode(metas))
                    tmp.delete()
                }
            }
        }
    }
}

/**
 * Disk level of the icon cache: every rendered+tinted icon is stored as a
 * PNG under `cacheDir/rendered_icons/` so later process starts decode the
 * bitmap directly instead of re-rasterizing vectors / re-tinting / touching
 * appfilter.xml. File names embed the sanitized package so per-app
 * invalidation can delete exactly that app's variants.
 */
class DiskIconCache(context: Context) {

    private val dir: File = File(context.cacheDir, "rendered_icons").apply { mkdirs() }
    private val lock = Any()

    suspend fun get(key: String): Bitmap? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val file = fileFor(key)
            if (!file.exists()) return@synchronized null
            runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        }
    }

    suspend fun put(key: String, bitmap: Bitmap) {
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                runCatching {
                    val target = fileFor(key)
                    val tmp = File(dir, target.name + ".tmp")
                    tmp.outputStream().use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    if (!tmp.renameTo(target)) {
                        tmp.copyTo(target, overwrite = true)
                        tmp.delete()
                    }
                }
            }
        }
    }

    fun invalidate(packageName: String) {
        val prefix = sanitize(packageName) + "__"
        synchronized(lock) {
            dir.listFiles()?.forEach { file ->
                if (file.name.startsWith(prefix)) file.delete()
            }
        }
    }

    fun clear() {
        synchronized(lock) {
            dir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun fileFor(key: String): File {
        val pkg = key.substringBefore('|')
        return File(dir, "${sanitize(pkg)}__${sha256Hex(key)}.png")
    }

    private fun sanitize(value: String): String =
        value.map { c -> if (c.isLetterOrDigit() || c == '.' || c == '_' || c == '-') c else '_' }
            .joinToString("")

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }
}
