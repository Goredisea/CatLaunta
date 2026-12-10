package com.catlaunta.data

import android.content.Context

/**
 * System-bar actions for home gestures. `expandNotificationsPanel` is a
 * hidden API: reflection finds it on some builds and is blocked on others
 * (targetSdk 35), so every step is optional and the accessibility service
 * (when the user enabled it) is the reliable fallback.
 */
object SystemBarActions {

    fun expandNotifications(context: Context): Boolean {
        if (expandViaReflection(context)) return true
        return CatLockAccessibilityService.expandNotifications()
    }

    private fun expandViaReflection(context: Context): Boolean = runCatching {
        val statusBarManager = context.getSystemService("statusbar") ?: return false
        val method = statusBarManager.javaClass.getMethod("expandNotificationsPanel")
        method.invoke(statusBarManager)
        true
    }.getOrDefault(false)

    fun lockScreen(): Boolean = CatLockAccessibilityService.lockScreen()
}
