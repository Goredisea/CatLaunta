package com.catlaunta.data

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import java.util.Calendar

/** Today-screen-time lookups for the app pop-up (usage access optional). */
object ScreenTimeProvider {

    fun hasUsageAccess(context: Context): Boolean = runCatching {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    /** Foreground time today for [packageName] in ms, null without access. */
    fun todayForegroundMs(context: Context, packageName: String): Long? {
        if (!hasUsageAccess(context)) return null
        return runCatching {
            val manager = context.getSystemService(UsageStatsManager::class.java)
                ?: return null
            val now = System.currentTimeMillis()
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val stats = manager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                calendar.timeInMillis,
                now,
            ).orEmpty()
            stats
                .filter { it.packageName == packageName }
                .sumOf { it.totalTimeInForeground }
                .takeIf { it > 0L }
        }.getOrNull()
    }
}
