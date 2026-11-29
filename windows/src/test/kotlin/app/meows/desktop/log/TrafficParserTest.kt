package app.meows.desktop.log

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrafficParserTest {
    @Test fun localAddresses() {
        listOf("224.0.0.252", "239.255.255.250", "ff02::1:3", "[ff02::c]", "255.255.255.255", "169.254.1.5", "fe80::1", "fea0::2",
            "10.1.2.3", "172.16.0.1", "172.31.255.1", "192.168.0.10", "fc00::1", "fd12::3", "127.0.0.1", "::1").forEach { assertTrue(isLocalAddress(it), it) }
        listOf("8.8.8.8", "172.32.0.1", "172.15.0.1", "192.169.0.1", "2a00:1450::1", "fec0::1", "1.1.1.1").forEach { assertFalse(isLocalAddress(it), it) }
    }

    @Test fun localTrafficByPort() {
        assertTrue(isLocalTraffic("UDP", "8.8.8.8", "5355"))
        assertTrue(isLocalTraffic("udp", "192.168.1.255", "137"))
        assertTrue(isLocalTraffic("udp", "1.2.3.4", "1900"))
        assertFalse(isLocalTraffic("tcp", "1.2.3.4", "5355"))
        assertFalse(isLocalTraffic("udp", "1.2.3.4", "443"))
    }

    @Test fun localLineIsMarked() {
        val p = TrafficParser()
        val l = assertNotNull(p.onAccepted("udp", "[ff02::1:3]:5355", "tun-in >> direct", 1000))
        assertTrue(l.local)
        assertEquals("[ff02::1:3]:5355", l.dest)
    }

    @Test fun interleavedDetoursPairByPort() {
        val p = TrafficParser()
        p.onDetour("proxy", "tcp:a.example.com:443", 1000)
        p.onDetour("proxy", "tcp:b.example.com:8443", 1010)
        val b = assertNotNull(p.onAccepted("tcp", "2.2.2.2:8443", "tun-in >> proxy", 1020))
        val a = assertNotNull(p.onAccepted("tcp", "1.1.1.1:443", "tun-in >> proxy", 1030))
        assertEquals("b.example.com", b.name)
        assertEquals("a.example.com", a.name)
        assertEquals("b.example.com:8443", b.dest)
    }

    @Test fun oldestUnmatchedWinsAndExpires() {
        val p = TrafficParser()
        p.onDetour("proxy", "tcp:first.example.com:443", 1000)
        p.onDetour("proxy", "tcp:second.example.com:443", 1100)
        assertEquals("first.example.com", p.onAccepted("tcp", "1.1.1.1:443", "tun-in >> proxy", 1200)!!.name)
        assertEquals("second.example.com", p.onAccepted("tcp", "2.2.2.2:443", "tun-in >> proxy", 1300)!!.name)
        p.onDetour("proxy", "tcp:stale.example.com:443", 1000)
        assertNull(p.onAccepted("tcp", "3.3.3.3:443", "tun-in >> proxy", 5000)!!.name)
    }

    @Test fun outboundMustMatch() {
        val p = TrafficParser()
        p.onDetour("direct", "tcp:x.example.com:443", 1000)
        assertNull(p.onAccepted("tcp", "1.1.1.1:443", "tun-in >> proxy", 1100)!!.name)
    }

    @Test fun udpQuicDetour() {
        val p = TrafficParser()
        p.onDetour("proxy", "udp:www.youtube.com:443", 1000)
        val l = p.onAccepted("udp", "142.250.1.1:443", "tun-in >> proxy", 1050)!!
        assertEquals("www.youtube.com", l.name)
        assertEquals("UDP", l.proto)
    }

    @Test fun rememberedIpNamesNextConnection() {
        val p = TrafficParser()
        p.onDetour("proxy", "tcp:cdn.example.com:443", 1000)
        p.onAccepted("tcp", "5.5.5.5:443", "tun-in >> proxy", 1010)
        val next = p.onAccepted("tcp", "5.5.5.5:443", "tun-in >> proxy", 60_000)!!
        assertEquals("cdn.example.com", next.name)
    }

    @Test fun sniBeatsDnsAnswerAndDnsIsFallback() {
        val p = TrafficParser()
        p.onAnswer("dns.example.org.", listOf("9.9.9.9"))
        assertEquals("dns.example.org", p.onAccepted("tcp", "9.9.9.9:443", "tun-in >> direct", 1000)!!.name)
        p.onDetour("direct", "tcp:sni.example.org:443", 2000)
        assertEquals("sni.example.org", p.onAccepted("tcp", "9.9.9.9:443", "tun-in >> direct", 2010)!!.name)
        assertEquals("sni.example.org", p.onAccepted("tcp", "9.9.9.9:443", "tun-in >> direct", 9000)!!.name)
    }

    @Test fun ipDetourIgnoredAndDnsOutHidden() {
        val p = TrafficParser()
        p.onDetour("proxy", "tcp:1.2.3.4:443", 1000)
        assertNull(p.onAccepted("tcp", "1.2.3.4:443", "tun-in >> proxy", 1010)!!.name)
        assertNull(p.onAccepted("udp", "8.8.8.8:53", "tun-in >> dns-out", 1020))
    }

    @Test fun displayedNamePriority() {
        val l = TrafficLine(0, "TCP", "1.2.3.4", "443", Route.Vpn)
        assertEquals("1.2.3.4:443", l.dest)
        assertEquals("host.provider.net:443", l.copy(ptr = "host.provider.net").dest)
        assertTrue(l.copy(ptr = "x").approx)
        assertEquals("site.com:443", l.copy(ptr = "x", name = "site.com").dest)
        assertFalse(l.copy(ptr = "x", name = "site.com").approx)
    }
}
