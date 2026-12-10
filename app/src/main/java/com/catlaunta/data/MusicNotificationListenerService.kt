package com.catlaunta.data

import android.service.notification.NotificationListenerService

/**
 * Paso 6 enabler service.
 *
 * Its only job is to exist as a component the user can grant notification
 * access to: `MediaSessionManager.getActiveSessions()` needs this
 * ComponentName to return the active media sessions (framework or compat,
 * e.g. Poweramp). All session work lives in [MusicRepository].
 */
class MusicNotificationListenerService : NotificationListenerService()
