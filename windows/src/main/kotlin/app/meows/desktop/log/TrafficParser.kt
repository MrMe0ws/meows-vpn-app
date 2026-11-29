package app.meows.desktop.log

/**
 * Разбор строк журнала ядра в соединения. Домен берём по порядку: SNI из пары «detour → accepted» → запомненный IP → DNS-ответ ядра.
 * Строки `taking detour [выход] for [tcp:домен:порт]` идут перед `accepted …`, но при параллельных соединениях перемешиваются,
 * поэтому держим короткую очередь detour-записей и сопоставляем по протоколу, порту и выходу в пределах [pairWindowMs].
 */
class TrafficParser(private val names: HostNames = HostNames(), private val pairWindowMs: Long = 2000) {
    private class Detour(val proto: String, val domain: String, val port: String, val out: String, val time: Long)

    private val queue = ArrayDeque<Detour>()
    private val detourTarget = Regex("""^(?:(tcp|udp):)?(.+):(\d+)$""")

    /** `taking detour [out] for [tcp:domain:port]`. IP вместо домена — не запоминаем. */
    @Synchronized fun onDetour(out: String, target: String, now: Long) {
        val m = detourTarget.find(target.trim()) ?: return
        val host = m.groupValues[2]
        if (host.startsWith("[") || isIpLiteral(host)) return
        queue.addLast(Detour(m.groupValues[1].ifEmpty { "tcp" }, host.lowercase(), m.groupValues[3], out.lowercase(), now))
        if (queue.size > 64) queue.removeFirst()
    }

    /** Собственный DNS-запрос ядра: его detour — последний в очереди, соединению пользователя он не принадлежит. */
    @Synchronized fun onCoreDns() { queue.removeLastOrNull() }

    /** `got answer: домен TypeA -> [ip …]`. */
    fun onAnswer(domain: String, ips: List<String>) { ips.forEach { names.rememberDns(it, domain.trimEnd('.')) } }

    /** `accepted …`: null — строку не показываем (DNS ядра, loopback). */
    @Synchronized fun onAccepted(protoRaw: String, destRaw: String, detour: String, now: Long): TrafficLine? {
        // «https://host/путь» (запросы DoH и т. п.) → «host:443»; обычное «host:порт» не трогаем
        val dest = if (destRaw.startsWith("http://") || destRaw.startsWith("https://"))
            destRaw.substringAfter("://").substringBefore('/').let { if (':' in it) it else it + (if (destRaw.startsWith("https")) ":443" else ":80") } else destRaw
        val out = detour.substringAfterLast(">>").substringAfterLast("->").trim().lowercase()
        val route = when {
            "dns" in out -> return null
            "direct" in out || "freedom" in out -> Route.Direct
            "block" in out || "blackhole" in out || "reject" in out -> Route.Block
            else -> Route.Vpn
        }
        if (dest.startsWith("127.") || dest.startsWith("[::1]")) return null
        val port = dest.substringAfterLast(":")
        val host = dest.substringBeforeLast(":").removePrefix("[").removeSuffix("]")
        val proto = protoRaw.ifEmpty { "tcp" }.lowercase()
        val paired = takeDetour(proto, port, out, now)
        val ip = isIpLiteral(host)
        val name = when {
            !ip -> null                                      // ядро уже получило домен (прокси-режим) — он в host
            paired != null -> paired.domain.also { names.rememberSni(host, it) }
            else -> names.lookup(host)
        }
        val local = isLocalTraffic(proto, host, port)
        return TrafficLine(now, proto.uppercase(), host, port, route, name = name, local = local)
    }

    /** Самая старая непарная запись с тем же протоколом, портом и выходом не старше окна; устаревшие выбрасываем. */
    private fun takeDetour(proto: String, port: String, out: String, now: Long): Detour? {
        while (queue.isNotEmpty() && now - queue.first().time > pairWindowMs) queue.removeFirst()
        val i = queue.indexOfFirst { it.port == port && it.out == out && it.proto == proto }
        return if (i >= 0) queue.removeAt(i) else null
    }
}
