package com.ahmed.georemind

import com.ahmed.georemind.geo.NotifyLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotifyLogicTest {

    private val now = 1_700_000_000_000L

    @Test
    fun `first notification always shows`() {
        assertTrue(NotifyLogic.shouldNotify(lastNotifiedAt = 0L, now = now, isSnooze = false))
    }

    @Test
    fun `cooldown suppresses repeat within 30 minutes`() {
        val tenMinutesAgo = now - 10L * 60L * 1000L
        assertFalse(NotifyLogic.shouldNotify(tenMinutesAgo, now, isSnooze = false))
    }

    @Test
    fun `notification shows again after cooldown`() {
        val thirtyOneMinutesAgo = now - 31L * 60L * 1000L
        assertTrue(NotifyLogic.shouldNotify(thirtyOneMinutesAgo, now, isSnooze = false))
    }

    @Test
    fun `snooze bypasses cooldown`() {
        val oneMinuteAgo = now - 60L * 1000L
        assertTrue(NotifyLogic.shouldNotify(oneMinuteAgo, now, isSnooze = true))
    }

    @Test
    fun `exit within 60s cancels enter notification for ENTER places`() {
        val thirtySecondsAgo = now - 30L * 1000L
        assertTrue(NotifyLogic.shouldCancelEnterOnExit("ENTER", thirtySecondsAgo, now))
    }

    @Test
    fun `exit after 60s keeps enter notification`() {
        val twoMinutesAgo = now - 2L * 60L * 1000L
        assertFalse(NotifyLogic.shouldCancelEnterOnExit("ENTER", twoMinutesAgo, now))
    }

    @Test
    fun `passing-by filter does not apply to EXIT or BOTH places`() {
        val thirtySecondsAgo = now - 30L * 1000L
        assertFalse(NotifyLogic.shouldCancelEnterOnExit("EXIT", thirtySecondsAgo, now))
        assertFalse(NotifyLogic.shouldCancelEnterOnExit("BOTH", thirtySecondsAgo, now))
    }

    @Test
    fun `notification ids are stable and distinct per place`() {
        assertEquals(NotifyLogic.notificationId(5L), NotifyLogic.notificationId(5L))
        assertTrue(NotifyLogic.notificationId(5L) != NotifyLogic.notificationId(6L))
    }
}
