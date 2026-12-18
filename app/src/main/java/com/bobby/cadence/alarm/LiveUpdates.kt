package com.bobby.cadence.alarm

import androidx.core.app.NotificationCompat

/**
 * Android 16 can pin an ongoing notification as a "Live Update" (status bar chip, lock screen, Samsung's Now Bar).
 * An app asks with one extra on the notification; older Android versions ignore it. The user can switch it off per app in
 * Settings, Notifications, Live updates, and the system decides whether the notification qualifies.
 */
object LiveUpdates {
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"

    fun promote(b: NotificationCompat.Builder) {
        b.extras.putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
    }
}
