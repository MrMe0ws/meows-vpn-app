package app.meows.desktop.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubAutoRefreshTest {
    private val hour = 3_600_000L
    private fun sub(updated: Long, interval: String? = null) =
        SubscriptionData("https://x/sub", "[]", interval?.let { mapOf("profile-update-interval" to it) } ?: emptyMap(), updated)

    @Test fun intervalFromHeader() = assertEquals(2 * hour, SubAutoRefresh.intervalMs(sub(0, "2")))

    @Test fun defaultIntervalWithoutHeader() {
        assertEquals(12 * hour, SubAutoRefresh.intervalMs(sub(0)))
        assertEquals(12 * hour, SubAutoRefresh.intervalMs(sub(0, "0")))
        assertEquals(12 * hour, SubAutoRefresh.intervalMs(sub(0, "abc")))
    }

    @Test fun dueAfterInterval() {
        val now = 100 * hour
        assertFalse(SubAutoRefresh.due(sub(now - hour, "2"), now))
        assertTrue(SubAutoRefresh.due(sub(now - 2 * hour, "2"), now))
        assertTrue(SubAutoRefresh.due(sub(now - 13 * hour), now))
    }
}
