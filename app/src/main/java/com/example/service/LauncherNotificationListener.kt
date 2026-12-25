package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.util.NotificationBadgeStore

/**
 * Optional, user-permitted [NotificationListenerService] that counts active non-ongoing,
 * non-summary notifications per package to power Slate Launcher badge dots and counters.
 */
class LauncherNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        publishActiveCounts()
    }

    override fun onListenerDisconnected() {
        NotificationBadgeStore.clear()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publishActiveCounts()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publishActiveCounts()
    }

    private fun publishActiveCounts() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val counts = HashMap<String, Int>()
        for (sbn in active) {
            val pkg = sbn.packageName ?: continue
            if (pkg == packageName) continue
            val notification = sbn.notification ?: continue
            // Skip ongoing services and group summaries so counts reflect real unread items
            if (sbn.isOngoing) continue
            if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) continue
            if ((notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) continue
            val increment = notification.number.takeIf { it > 0 } ?: 1
            counts[pkg] = (counts[pkg] ?: 0) + increment
        }
        NotificationBadgeStore.updateCounts(counts)
    }
}
