package com.catlaunta.data

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Keeps [NotificationPreviewStore] in sync with the notifications currently
 * posted by other apps. Reseeding from `activeNotifications` on every event
 * means removing the newest notification correctly falls back to the next one.
 */
class CatNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        reseed()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        reseed()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        reseed()
    }

    override fun onListenerDisconnected() {
        NotificationPreviewStore.clear()
    }

    private fun reseed() {
        val candidates = runCatching { activeNotifications }
            .getOrDefault(emptyArray<StatusBarNotification>())
            .mapNotNull { it.toCandidate() }
        NotificationPreviewStore.replace(candidates)
    }

    private fun StatusBarNotification.toCandidate(): NotificationCandidate? {
        val notification: Notification = notification ?: return null
        val extras = notification.extras

        val text = listOf(
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT),
            extras.getCharSequence(Notification.EXTRA_TEXT),
            extras.getCharSequence(Notification.EXTRA_SUB_TEXT),
            extras.getCharSequence(Notification.EXTRA_TITLE),
        ).firstOrNull { !it.isNullOrBlank() }?.toString()

        return NotificationCandidate(
            packageName = packageName.orEmpty(),
            postTime = postTime,
            text = text,
            isOngoing = notification.flags and Notification.FLAG_ONGOING_EVENT != 0,
            isTransportCategory = notification.category == Notification.CATEGORY_TRANSPORT,
            isGroupSummary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            // MediaStyle notifications carry their session token in the extras.
            isMediaStyle = extras.containsKey(Notification.EXTRA_MEDIA_SESSION),
            visibilitySecret = notification.visibility == Notification.VISIBILITY_SECRET,
        )
    }
}
