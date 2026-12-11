package com.catlaunta.data

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A reply-capable notification action, as the listener sees it. */
@Immutable
data class ReplyActionData(
    val resultKey: String,
    val pendingIntent: PendingIntent,
)

/** Full detail of the most recent notification of an app, for the pop-up. */
@Immutable
data class NotificationDetail(
    val key: String,
    val packageName: String,
    val postTime: Long,
    val title: String,
    val text: String,
    val reply: ReplyActionData?,
    val contentIntent: PendingIntent? = null,
)

/** Platform-free view of a notification action, for [ReplyExtractor] tests. */
data class RawReplyAction(val resultKey: String?)

object ReplyExtractor {

    /** Index of the first action carrying a usable RemoteInput, or -1. */
    fun findReplyIndex(actions: List<RawReplyAction>): Int =
        actions.indexOfFirst { !it.resultKey.isNullOrBlank() }
}

/**
 * In-memory detail store fed by [CatNotificationListener]. Holds the listener
 * instance so the UI can dismiss and reply without a service binding dance.
 * Notification content is never persisted or logged.
 */
object NotificationDetailStore {

    private val _details = MutableStateFlow<Map<String, NotificationDetail>>(emptyMap())
    val details: StateFlow<Map<String, NotificationDetail>> = _details.asStateFlow()

    @Volatile
    private var listener: CatNotificationListener? = null

    fun attach(listener: CatNotificationListener) {
        this.listener = listener
    }

    fun detach(listener: CatNotificationListener) {
        if (this.listener === listener) this.listener = null
        _details.value = emptyMap()
    }

    /** Keeps the most recent detail per package. */
    fun replace(details: List<NotificationDetail>) {
        val byPackage = HashMap<String, NotificationDetail>()
        for (detail in details) {
            val current = byPackage[detail.packageName]
            if (current == null || detail.postTime >= current.postTime) {
                byPackage[detail.packageName] = detail
            }
        }
        _details.value = byPackage
    }

    /** Opens the notification itself, allowing background starts on API 34+. */
    fun openNotification(key: String): Boolean {
        val service = listener ?: return false
        val detail = _details.value.values.firstOrNull { it.key == key } ?: return false
        val intent = detail.contentIntent ?: return false
        return runCatching {
            val options = if (android.os.Build.VERSION.SDK_INT >= 34) {
                android.app.ActivityOptions.makeBasic().apply {
                    setPendingIntentBackgroundActivityStartMode(
                        android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                    )
                }
            } else {
                null
            }
            intent.send(service, 0, Intent(), null, null, null, options?.toBundle())
            true
        }.getOrDefault(false)
    }

    fun cancel(key: String) {
        runCatching { listener?.cancelNotification(key) }
    }

    /** Sends a quick reply through the notification's own RemoteInput action. */
    fun reply(key: String, text: String): Boolean {
        val service = listener ?: return false
        val detail = _details.value.values.firstOrNull { it.key == key } ?: return false
        val reply = detail.reply ?: return false
        if (text.isBlank()) return false
        return runCatching {
            val remoteInput = RemoteInput.Builder(reply.resultKey).build()
            val intent = Intent()
            RemoteInput.addResultsToIntent(
                arrayOf(remoteInput),
                intent,
                Bundle().apply { putCharSequence(reply.resultKey, text) },
            )
            reply.pendingIntent.send(service, 0, intent)
            true
        }.getOrDefault(false)
    }
}
