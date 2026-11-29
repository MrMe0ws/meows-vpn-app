package app.meows.vpn

import app.meows.vpn.log.AppLog
import app.meows.vpn.log.Route
import app.meows.vpn.log.TrafficLog
import app.meows.vpn.log.TrafficParser
import app.meows.vpn.log.isLocalTraffic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrafficParserTest {
    private fun acc(p: TrafficParser, proto: String, dest: String, tag: String, t: Long) =
        p.onLine("2026/11/30 10:00:00 from tcp:10.0.0.2:5555 accepted $proto:$dest [tun-in >> $tag]", t).conn

    private fun detour(p: TrafficParser, out: String, target: String, t: Long) =
        p.onLine("2026/11/30 10:00:00 [Info] app/dispatcher: taking detour [$out] for [$target]", t)

    @Test fun pairsInterleavedDetoursByPortAndOutbound() {
        val p = TrafficParser()
        assertTrue(detour(p, "proxy", "tcp:a.example.com:443", 1000).consumed)
        detour(p, "direct", "tcp:b.example.ru:443", 1010)
        detour(p, "proxy", "tcp:c.example.com:8443", 1020)
        val b = acc(p, "tcp", "5.5.5.5:443", "direct", 1100)!!
        val c = acc(p, "tcp", "6.6.6.6:8443", "proxy", 1110)!!
        val a = acc(p, "tcp", "4.4.4.4:443", "proxy", 1120)!!
        assertEquals("b.example.ru", b.name); assertEquals(Route.Direct, b.route)
        assertEquals("c.example.com", c.name); assertEquals(Route.Vpn, c.route)
        assertEquals("a.example.com", a.name)
    }

    @Test fun oldestUnmatchedWinsAndStaleDetoursExpire() {
        val p = TrafficParser()
        detour(p, "proxy", "tcp:first.com:443", 0)
        detour(p, "proxy", "tcp:second.com:443", 100)
        assertEquals("first.com", acc(p, "tcp", "1.1.1.1:443", "proxy", 200)!!.name)
        assertEquals("second.com", acc(p, "tcp", "2.2.2.2:443", "proxy", 300)!!.name)
        detour(p, "proxy", "tcp:old.com:443", 1000)
        assertNull(acc(p, "tcp", "3.3.3.3:443", "proxy", 5000)!!.name)   // старше окна 2 с
    }

    @Test fun ipMemoryAndDnsFallback() {
        val p = TrafficParser()
        detour(p, "proxy", "tcp:site.com:443", 0)
        acc(p, "tcp", "9.9.9.9:443", "proxy", 10)
        assertEquals("site.com", acc(p, "tcp", "9.9.9.9:443", "proxy", 9000)!!.name)          // память SNI
        p.onLine("[Info] app/dns: got answer: dns-only.org. TypeA -> [7.7.7.7 8.8.4.4], rtt: 5ms", 0)
        assertEquals("dns-only.org", acc(p, "udp", "7.7.7.7:443", "proxy", 9100)!!.name)       // DNS-ответ
        assertNull(acc(p, "tcp", "1.2.3.4:443", "proxy", 9200)!!.name)                         // имени нет → IP
        assertEquals("1.2.3.4", acc(p, "tcp", "1.2.3.4:443", "proxy", 9200)!!.shown)
    }

    @Test fun skipsDnsLoopbackAndSwallowsInfo() {
        val p = TrafficParser()
        assertNull(p.onLine("from tcp:10.0.0.2:5 accepted tcp:8.8.8.8:53 [tun-in >> dns-out]", 0).conn)
        assertNull(p.onLine("from tcp:10.0.0.2:5 accepted tcp:127.0.0.1:1080 [tun-in >> direct]", 0).conn)
        val r = p.onLine("2026/11/30 [Info] app/proxyman: some noise", 0)
        assertTrue(r.consumed); assertNull(r.conn)
        assertTrue(p.onLine("from DNS accepted udp:1.1.1.1:53 [dns-in]", 0).consumed)
        assertFalse(p.onLine("[Warning] core: something real", 0).consumed)
    }

    @Test fun coreDnsDetourDoesNotStealUserDomain() {
        val p = TrafficParser()
        detour(p, "proxy", "tcp:user.com:443", 0)
        detour(p, "proxy", "tcp:dns.google:443", 5)
        p.onLine("from DNS accepted tcp:dns.google:443 [x]", 6)
        assertEquals("user.com", acc(p, "tcp", "1.1.1.1:443", "proxy", 10)!!.name)
    }

    @Test fun routeFromOutboundTag() {
        val p = TrafficParser()
        assertEquals(Route.Direct, acc(p, "tcp", "1.1.1.1:80", "freedom", 0)!!.route)
        assertEquals(Route.Block, acc(p, "tcp", "1.1.1.1:80", "block", 0)!!.route)
        assertEquals(Route.Block, acc(p, "tcp", "1.1.1.1:80", "blackhole", 0)!!.route)
        assertEquals(Route.Vpn, acc(p, "tcp", "1.1.1.1:80", "proxy-fi", 0)!!.route)
    }

    @Test fun localTrafficFlag() {
        for (h in listOf("224.0.0.251", "239.255.255.250", "255.255.255.255", "169.254.1.1", "10.1.2.3", "172.16.0.1", "192.168.1.5", "ff02::fb", "fe80::1"))
            assertTrue(h, isLocalTraffic("tcp", h, "443"))
        for (port in listOf("5355", "5353", "1900", "137", "138", "67", "68")) assertTrue(port, isLocalTraffic("udp", "8.8.8.8", port))
        assertFalse(isLocalTraffic("tcp", "8.8.8.8", "5353"))
        assertFalse(isLocalTraffic("tcp", "172.32.0.1", "443"))
        assertFalse(isLocalTraffic("tcp", "93.184.216.34", "443"))
        val p = TrafficParser()
        assertTrue(acc(p, "udp", "224.0.0.251:5353", "direct", 0)!!.local)
        assertFalse(acc(p, "tcp", "93.184.216.34:443", "proxy", 0)!!.local)
    }

    @Test fun logMergesRepeatsAndRoutesLinesAway() {
        AppLog.clear(); TrafficLog.ptrEnabled = false
        TrafficLog.accept("[Info] app/dispatcher: taking detour [proxy] for [tcp:x.com:443]", 0)
        TrafficLog.accept("from tcp:1:1 accepted tcp:1.1.1.1:443 [tun-in >> proxy]", 10)
        TrafficLog.accept("[Info] app/dispatcher: taking detour [proxy] for [tcp:x.com:443]", 20)
        TrafficLog.accept("from tcp:1:1 accepted tcp:1.1.1.1:443 [tun-in >> proxy]", 30)      // < 3 с — склеено
        TrafficLog.accept("from tcp:1:1 accepted tcp:1.1.1.1:443 [tun-in >> direct]", 40)     // другой путь — новая строка
        TrafficLog.accept("[Info] app/dispatcher: taking detour [proxy] for [tcp:x.com:443]", 4000)
        TrafficLog.accept("from tcp:1:1 accepted tcp:1.1.1.1:443 [tun-in >> proxy]", 4010)    // позже 3 с
        assertEquals(listOf(Route.Vpn, Route.Direct, Route.Vpn), TrafficLog.snapshot().map { it.route })
        AppLog.addCore("[Info] app/dispatcher: noise")
        AppLog.addCore("[Warning] real")
        assertEquals(listOf("[Warning] real"), AppLog.snapshot().map { it.text })
        AppLog.clear(); TrafficLog.ptrEnabled = true
    }
}
