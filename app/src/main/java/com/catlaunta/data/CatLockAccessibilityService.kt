package com.catlaunta.data

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Minimal accessibility service used for two home gestures: locking the
 * screen (`GLOBAL_ACTION_LOCK_SCREEN`, API 28+) and expanding the
 * notification shade as a fallback when reflection is blocked.
 * The user enables it manually in system Accessibility settings.
 */
class CatLockAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    companion object {
        @Volatile
        private var instance: CatLockAccessibilityService? = null

        fun isAvailable(): Boolean = instance != null

        fun lockScreen(): Boolean = runCatching {
            instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false
        }.getOrDefault(false)

        fun expandNotifications(): Boolean = runCatching {
            instance?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) ?: false
        }.getOrDefault(false)
    }
}
