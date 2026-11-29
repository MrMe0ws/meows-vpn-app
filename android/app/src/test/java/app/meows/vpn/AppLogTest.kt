package app.meows.vpn

import app.meows.vpn.log.AppLog
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLogTest {
    @Test fun coreSkipsStatsAndKeepsOrder() {
        AppLog.clear()
        AppLog.addCore("XKSTAT 1 2 3 4")
        AppLog.addCore("XKOK")
        AppLog.addCore("started")
        AppLog.add("VPN", "x")
        assertEquals(listOf("CORE" to "started", "VPN" to "x"), AppLog.snapshot().map { it.tag to it.text })
    }

    @Test fun ringBufferIsCapped() {
        AppLog.clear()
        repeat(AppLog.MAX + 50) { AppLog.add("APP", "$it") }
        val s = AppLog.snapshot()
        assertEquals(true, s.size <= AppLog.MAX)
        assertEquals("${AppLog.MAX + 49}", s.last().text)
    }
}
