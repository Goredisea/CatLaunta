package com.catlaunta.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.res.ResourcesCompat
import com.catlaunta.R
import com.catlaunta.model.AppInfo
import com.catlaunta.model.IconPackInfo
import com.catlaunta.model.IconStyleMode
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads every launchable activity off the main thread. Icons are rendered once
 * to bitmaps and cached.
 *
 * Resolution order:
 * 1. selected icon pack drawable (colored, or restyled by mode if tinted)
 * 2. system icon in the selected mode: outline contour (default), filled
 *    silhouette, or the original colored icon
 * 3. thin ring with the app initial when the silhouette is a solid block
 */
class AppRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val iconCache = IconCache()
    private val diskIcons = DiskIconCache(appContext)
    private val indexCache = AppIndexCache(appContext)
    private val iconPacks = IconPackRepository(appContext)
    private val fallbackTypeface: Typeface = runCatching {
        ResourcesCompat.getFont(appContext, R.font.pixelar_regular)
    }.getOrNull() ?: Typeface.DEFAULT_BOLD

    @Volatile
    private var lastLoadedPack: String? = null

    private data class QueriedApp(
        val meta: CachedAppMeta,
        val resolveInfo: android.content.pm.ResolveInfo,
    )

    /** Full PackageManager sync: metadata + rendered icons, disk caches updated. */
    suspend fun loadApps(style: IconStyle): List<AppInfo> = withContext(Dispatchers.Default) {
        lastLoadedPack = style.iconPackPackage
        val queried = queryLauncherApps()
        // Persist the index only when the catalog actually changed.
        indexCache.writeIfChanged(queried.map { it.meta })

        val packageManager = appContext.packageManager
        queried.map { queriedApp ->
            val meta = queriedApp.meta
            // One corrupt app icon must never lose the rest of the list.
            val icon = runCatching {
                loadIcon(meta, style) {
                    runCatching { queriedApp.resolveInfo.loadIcon(packageManager) }.getOrNull()
                }
            }.getOrNull() ?: IconCache.asImage(fallback(meta.label, style))
            meta.toAppInfo(icon)
        }
    }

    /**
     * Instant first frame from the disk caches only (apps index + rendered
     * icons), no PackageManager scan. Null on a cold cache. The caller
     * publishes this immediately and then runs [loadApps] to sync.
     */
    suspend fun loadCachedApps(style: IconStyle): List<AppInfo>? = withContext(Dispatchers.Default) {
        lastLoadedPack = style.iconPackPackage
        val metas = indexCache.read() ?: return@withContext null
        if (metas.isEmpty()) return@withContext null
        val packageManager = appContext.packageManager
        metas.map { meta ->
            val icon = runCatching {
                loadIcon(meta, style) {
                    val component = ComponentName(meta.packageName, meta.activityName)
                    runCatching { packageManager.getActivityIcon(component) }.getOrNull()
                }
            }.getOrNull() ?: IconCache.asImage(fallback(meta.label, style))
            meta.toAppInfo(icon)
        }
    }

    /**
     * Warms the in-memory icon cache from disk (rendering only on a miss),
     * favorites first so Home is paint-ready, then the rest of the catalog
     * for scroll / alphabet scrub.
     */
    suspend fun prewarmIcons(style: IconStyle, favoritePackages: List<String>) {
        withContext(Dispatchers.Default) {
            val metas = indexCache.read() ?: return@withContext
            val byPackage = metas.associateBy { it.packageName }
            val ordered = favoritePackages.mapNotNull { byPackage[it] } +
                metas.filter { it.packageName !in favoritePackages.toSet() }
            val packageManager = appContext.packageManager
            ordered.forEach { meta ->
                runCatching {
                    loadIcon(meta, style) {
                        val component = ComponentName(meta.packageName, meta.activityName)
                        runCatching { packageManager.getActivityIcon(component) }.getOrNull()
                    }
                }
            }
        }
    }

    private fun CachedAppMeta.toAppInfo(icon: ImageBitmap): AppInfo = AppInfo(
        label = label,
        packageName = packageName,
        activityName = activityName,
        icon = icon,
        category = category,
        firstInstallTime = firstInstallTime,
        lastUpdateTime = lastUpdateTime,
        normalizedLabel = normalizedLabel,
    )

    private fun queryLauncherApps(): List<QueriedApp> {
        val packageManager = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        @Suppress("DEPRECATION")
        val resolveInfos: List<android.content.pm.ResolveInfo> = runCatching {
            packageManager.queryIntentActivities(intent, 0)
        }.getOrDefault(emptyList())

        val result = ArrayList<QueriedApp>(resolveInfos.size)
        for (resolveInfo in resolveInfos) {
            val activityInfo = resolveInfo.activityInfo ?: continue
            val packageName = activityInfo.packageName ?: continue
            val activityName = activityInfo.name ?: continue
            if (packageName == appContext.packageName) continue

            val label = runCatching { resolveInfo.loadLabel(packageManager)?.toString() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: packageName

            val appInfoFlags = runCatching {
                packageManager.getApplicationInfo(packageName, 0)
            }.getOrNull()
            val category = appInfoFlags?.category ?: -1
            val packageInfo = runCatching {
                packageManager.getPackageInfo(packageName, 0)
            }.getOrNull()
            val trimmed = label.trim()
            result += QueriedApp(
                meta = CachedAppMeta(
                    packageName = packageName,
                    activityName = activityName,
                    label = trimmed,
                    normalizedLabel = SearchRanker.normalize(trimmed),
                    category = category,
                    firstInstallTime = packageInfo?.firstInstallTime ?: 0L,
                    lastUpdateTime = packageInfo?.lastUpdateTime ?: 0L,
                ),
                resolveInfo = resolveInfo,
            )
        }

        return result
            .sortedBy { it.meta.label.lowercase(Locale.ROOT) }
            .distinctBy { it.meta.packageName }
    }

    suspend fun loadIconPacks(): List<IconPackInfo> = iconPacks.loadInstalledPacks()

    /** Whether the selected pack has any icon for [app] (coverage checks). */
    suspend fun hasPackIcon(app: AppInfo, packPackage: String?): Boolean {
        if (packPackage.isNullOrBlank()) return false
        val component = ComponentName(app.packageName, app.activityName)
        return runCatching { iconPacks.drawableFor(packPackage, component) != null }
            .getOrDefault(false)
    }

    @Volatile
    private var cachedArcticonsPackage: String? = null
    @Volatile
    private var arcticonsResolved = false

    private suspend fun arcticonsPackage(style: IconStyle): String? {
        if (style.iconPackPackage in IconPackRepository.ARCTICONS_PACKAGES) {
            return style.iconPackPackage
        }
        if (!arcticonsResolved) {
            arcticonsResolved = true
            cachedArcticonsPackage = runCatching { iconPacks.loadInstalledPacks() }
                .getOrDefault(emptyList())
                .firstOrNull { it.packageName in IconPackRepository.ARCTICONS_PACKAGES }
                ?.packageName
        }
        return cachedArcticonsPackage
    }

    fun invalidateIcon(packageName: String) {
        iconCache.invalidate(packageName)
        diskIcons.invalidate(packageName)
        iconPacks.invalidate(packageName)
        // A pack update changes the artwork behind every cached app icon.
        if (packageName == lastLoadedPack) {
            iconCache.clear()
            diskIcons.clear()
        }
    }

    fun invalidateAll() {
        iconCache.clear()
        diskIcons.clear()
        iconPacks.invalidate()
    }

    /**
     * Icon lookup chain: memory LRU -> disk PNG -> render. [systemIcon] is
     * only invoked on the render path, so cache hits never touch the
     * PackageManager nor any icon-pack parsing.
     */
    private suspend fun loadIcon(
        meta: CachedAppMeta,
        style: IconStyle,
        systemIcon: () -> Drawable?,
    ): ImageBitmap? {
        val packageName = meta.packageName
        val label = meta.label
        val key = buildString {
            append(packageName).append('|')
            append(meta.activityName).append('|')
            append(style.tintArgb).append('|')
            append(style.iconPackPackage).append('|')
            append(style.mode.name).append('|')
            append(style.tintIconPack).append('|')
            append(style.iconOverrides[packageName] ?: "auto")
        }
        iconCache.get(key)?.let { return it }
        diskIcons.get(key)?.let { bitmap ->
            val image = IconCache.asImage(bitmap)
            iconCache.put(key, image)
            return image
        }

        val override = style.iconOverrides[packageName]
        val bitmap: Bitmap = if (override == "letter") {
            fallback(label, style)
        } else {
            val effectiveStyle = when (override) {
                "original" -> style.copy(mode = IconStyleMode.ORIGINAL)
                "arcticons" -> style.copy(
                    iconPackPackage = arcticonsPackage(style) ?: style.iconPackPackage,
                )
                else -> style
            }
            val component = ComponentName(packageName, meta.activityName)
            val packDrawable = iconPacks.drawableFor(effectiveStyle.iconPackPackage, component)
            if (packDrawable != null) {
                renderPackIcon(label, packDrawable, effectiveStyle)
            } else if (effectiveStyle.iconPackPackage != null) {
                // Pack selected but this app is not covered by it: only a clean
                // native monochrome layer may be drawn; otherwise the letter
                // glyph fallback (never a filled foreground blob).
                renderUncoveredWithPack(label, systemIcon, effectiveStyle)
            } else {
                renderSystemIcon(label, systemIcon, effectiveStyle)
            }
        }

        val image = IconCache.asImage(bitmap)
        iconCache.put(key, image)
        diskIcons.put(key, bitmap)
        return image
    }

    private fun renderPackIcon(
        label: String,
        drawable: Drawable,
        style: IconStyle,
    ): Bitmap {
        val raw = IconCache.rasterize(drawable)
        if (!IconCache.hasContent(raw)) return fallback(label, style)

        // Arcticons is a thin line pack: tint it straight to the preset
        // color (SrcIn) so the lines survive intact instead of being
        // re-contoured by the outline morphology.
        if (style.iconPackPackage in IconPackRepository.ARCTICONS_PACKAGES) {
            return IconCache.tint(
                IconCache.trimAndFit(raw, paddingFraction = 0.02f),
                style.tintArgb,
            )
        }

        // Without tinting, the pack's own artwork wins over the base mode.
        if (!style.tintIconPack || style.mode == IconStyleMode.ORIGINAL) {
            return IconCache.trimAndFit(raw, paddingFraction = 0.02f)
        }

        // Tinting needs the glyph, not an adaptive icon's opaque back plate.
        val tintSource = if (drawable is AdaptiveIconDrawable) {
            drawable.foreground?.let { IconCache.rasterize(it) } ?: raw
        } else {
            raw
        }
        if (!IconCache.hasContent(tintSource) || IconCache.isSolidBlock(tintSource)) {
            return fallback(label, style)
        }

        val fitted = IconCache.trimAndFit(tintSource, paddingFraction = 0.03f)
        return when (style.mode) {
            IconStyleMode.OUTLINE -> IconCache.outline(fitted, style.tintArgb)
            IconStyleMode.FILLED, IconStyleMode.ORIGINAL ->
                IconCache.tint(fitted, style.tintArgb)
        }
    }

    private fun renderUncoveredWithPack(
        label: String,
        systemIcon: () -> Drawable?,
        style: IconStyle,
    ): Bitmap {
        val icon = systemIcon() ?: return fallback(label, style)
        val monochrome = if (icon is AdaptiveIconDrawable &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            runCatching { icon.monochrome }.getOrNull()
        } else {
            null
        } ?: return fallback(label, style)

        val raw = IconCache.rasterize(monochrome)
        if (!IconCache.hasContent(raw) || IconCache.isSolidBlock(raw)) {
            return fallback(label, style)
        }
        val fitted = IconCache.trimAndFit(raw)
        return when (style.mode) {
            IconStyleMode.OUTLINE -> IconCache.outline(fitted, style.tintArgb)
            IconStyleMode.FILLED -> IconCache.tint(fitted, style.tintArgb)
            IconStyleMode.ORIGINAL -> IconCache.trimAndFit(raw, paddingFraction = 0.02f)
        }
    }

    private fun renderSystemIcon(
        label: String,
        systemIcon: () -> Drawable?,
        style: IconStyle,
    ): Bitmap {
        val icon = systemIcon() ?: return fallback(label, style)

        if (style.mode == IconStyleMode.ORIGINAL) {
            // The full icon, background plate included: the user explicitly
            // asked for the system's own colors.
            val raw = IconCache.rasterize(icon)
            if (!IconCache.hasContent(raw)) return fallback(label, style)
            return IconCache.trimAndFit(raw, paddingFraction = 0.02f)
        }

        // Using only the foreground is what avoids drawing the adaptive icon's
        // solid background plate as one big colored block. The monochrome
        // layer (API 33+) is preferred when it is a clean glyph: it is the
        // layer the system itself designed for tinted silhouettes/outlines.
        val source = outlineSource(icon) ?: return fallback(label, style)

        val raw = IconCache.rasterize(source)
        if (!IconCache.hasContent(raw) || IconCache.isSolidBlock(raw)) {
            return fallback(label, style)
        }

        val fitted = IconCache.trimAndFit(raw)
        return when (style.mode) {
            IconStyleMode.OUTLINE -> IconCache.outline(fitted, style.tintArgb)
            IconStyleMode.FILLED, IconStyleMode.ORIGINAL ->
                IconCache.tint(fitted, style.tintArgb)
        }
    }

    private fun outlineSource(icon: Drawable): Drawable? {
        if (icon !is AdaptiveIconDrawable) return icon
        val monochrome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { icon.monochrome }.getOrNull()
        } else {
            null
        }
        val candidates = listOfNotNull(monochrome, icon.foreground)
        candidates.firstOrNull { candidate ->
            val raw = IconCache.rasterize(candidate)
            IconCache.hasContent(raw) && !IconCache.isSolidBlock(raw)
        }?.let { return it }
        return icon.foreground
    }

    private fun fallback(label: String, style: IconStyle): Bitmap =
        IconCache.fallbackInitial(
            label = label,
            tintArgb = style.tintArgb,
            typeface = fallbackTypeface,
        )
}
