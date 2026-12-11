package com.catlaunta.data

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Keeps [NotificationPreviewStore] and [NotificationDetailStore] in sync with
 * the notifications currently posted by other apps. Reseeding from
 * `activeNotifications` on every event means removing the newest notification
 * correctly falls back to the next one.
 */
class CatNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        NotificationDetailStore.attach(this)
        reseed()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        reseed()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        reseed()
    }

    override fun onListenerDisconnected() {
        NotificationDetailStore.detach(this)
        NotificationPreviewStore.clear()
    }

    private fun reseed() {
        val active = runCatching { activeNotifications }
            .getOrDefault(emptyArray<StatusBarNotification>())

        val candidates = active.mapNotNull { runCatching { it.toCandidate() }.getOrNull() }
        NotificationPreviewStore.replace(candidates)

        val details = active.mapNotNull { runCatching { it.toDetail() }.getOrNull() }
        NotificationDetailStore.replace(details)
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

    /**
     * Full detail for the app pop-up: the most recent usable notification per
     * package (group summaries and media notifications excluded — the player
     * block already represents those). Secret notifications expose neither
     * content nor a reply action.
     */
    private fun StatusBarNotification.toDetail(): NotificationDetail? {
        val notification: Notification = notification ?: return null
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        val extras = notification.extras
        if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return null

        val secret = notification.visibility == Notification.VISIBILITY_SECRET
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()?.trim().orEmpty()
        val text = listOf(
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT),
            extras.getCharSequence(Notification.EXTRA_TEXT),
            extras.getCharSequence(Notification.EXTRA_SUB_TEXT),
        ).firstOrNull { !it.isNullOrBlank() }?.toString()?.trim().orEmpty()

        if (!secret && title.isEmpty() && text.isEmpty()) return null

        val reply = if (secret) {
            null
        } else {
            val actions = notification.actions.orEmpty()
            val raw = actions.map { action ->
                RawReplyAction(action.remoteInputs?.firstOrNull()?.resultKey)
            }
            val index = ReplyExtractor.findReplyIndex(raw)
            if (index >= 0) {
                val action = actions[index]
                ReplyActionData(
                    resultKey = raw[index].resultKey.orEmpty(),
                    pendingIntent = action.actionIntent,
                )
            } else {
                null
            }
        }

        return NotificationDetail(
            key = key.orEmpty(),
            packageName = packageName.orEmpty(),
            postTime = postTime,
            title = if (secret) NotificationFilter.SECRET_TEXT else title,
            text = if (secret) "" else text,
            reply = reply,
            contentIntent = notification.contentIntent,
        )
    }
}
