package app.meows.desktop.log

private val ipv4Re = Regex("""\d{1,3}(\.\d{1,3}){3}""")
private val localUdpPorts = setOf(5355, 5353, 1900, 137, 138, 67, 68)   // LLMNR, mDNS, SSDP, NetBIOS, DHCP

/** Похоже на IP-адрес (IPv4 или IPv6, без скобок), а не на доменное имя. */
fun isIpLiteral(h: String): Boolean = ipv4Re.matches(h) || (':' in h && h.all { it.isLetterOrDigit() || it == ':' || it == '.' || it == '%' })

/** Адрес, который не в интернете: loopback, частная сеть, link-local, multicast, broadcast. */
fun isLocalAddress(raw: String): Boolean {
    val h = raw.removePrefix("[").removeSuffix("]").substringBefore('%').lowercase()
    if (ipv4Re.matches(h)) {
        val o = h.split('.').map { it.toIntOrNull() ?: return false }
        return o[0] == 10 || o[0] == 127 || o[0] in 224..255 && (o[0] < 240 || h == "255.255.255.255") ||
            o[0] == 169 && o[1] == 254 || o[0] == 172 && o[1] in 16..31 || o[0] == 192 && o[1] == 168
    }
    if (':' !in h) return false
    if (h == "::1" || h == "::") return true
    val first = h.substringBefore(':').ifEmpty { "0" }.padStart(4, '0')
    return first.startsWith("ff") || first.startsWith("fc") || first.startsWith("fd") || first[0] == 'f' && first[1] == 'e' && first[2] in "89ab"
}

/** Локальный/служебный трафик: локальный адрес или известный служебный порт UDP (LLMNR, mDNS, SSDP, NetBIOS, DHCP). */
fun isLocalTraffic(proto: String, host: String, port: String): Boolean =
    isLocalAddress(host) || proto.equals("udp", true) && (port.toIntOrNull() in localUdpPorts)
