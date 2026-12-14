package com.ahmed.georemind.geo

/**
 * Pure decision logic for when a geofence event should become a notification.
 * Kept free of Android types so it is unit-testable on the JVM.
 */
object NotifyLogic {

    const val COOLDOWN_MS: Long = 30L * 60L * 1000L          // 30 minutes
    const val PASSING_BY_WINDOW_MS: Long = 60L * 1000L       // 60 seconds
    const val SNOOZE_MS: Long = 60L * 60L * 1000L            // 1 hour

    /**
     * Should we show a notification for this place right now?
     * Suppressed during the cooldown window unless this is a snooze re-notify.
     */
    fun shouldNotify(lastNotifiedAt: Long, now: Long, isSnooze: Boolean): Boolean {
        if (isSnooze) return true
        if (lastNotifiedAt <= 0L) return true
        return now - lastNotifiedAt >= COOLDOWN_MS
    }

    /**
     * Passing-by filter: an EXIT that arrives within [PASSING_BY_WINDOW_MS] of an
     * ENTER notification means the user only drove/walked past — cancel that
     * ENTER notification. Only applies to ENTER-type places (for EXIT/BOTH places
     * the exit itself is a wanted event).
     */
    fun shouldCancelEnterOnExit(
        triggerTypeName: String,
        lastEnterNotifiedAt: Long,
        now: Long
    ): Boolean {
        if (triggerTypeName != "ENTER") return false
        if (lastEnterNotifiedAt <= 0L) return false
        return now - lastEnterNotifiedAt in 0..PASSING_BY_WINDOW_MS
    }

    /** Notification id per place (stable so actions/cooldown can replace it). */
    fun notificationId(placeId: Long): Int = (placeId % 100_000L).toInt() + 1000
}
