package app.meows.vpn.log

/** Результат разбора строки ядра: [consumed] — строка из журнала доступа (в CORE не пишем); [conn] — новое соединение. */
class TrafficResult(val consumed: Boolean, val conn: TrafficLine? = null)

/**
 * Разбор журнала доступа ядра (`core/conf.go: withAccessLog`) в соединения. Домен берём по порядку: SNI из пары
 * `taking detour [выход] for [tcp:домен:порт]` → `accepted …` → запомненный IP → DNS-ответ ядра (`got answer`).
 * Строки detour идут перед `accepted`, но при параллельных соединениях перемешиваются, поэтому держим очередь
 * недавних detour и сопоставляем каждый `accepted` с самой старой непарной записью того же протокола, порта и выхода в пределах [pairWindowMs].
 */
class TrafficParser(private val names: HostNames = HostNames(), private val pairWindowMs: Long = 2000) {
    private class Detour(val proto: String, val domain: String, val port: String, val out: String, val time: Long)

    private val queue = ArrayDeque<Detour>()
    private val detourRe = Regex("""taking detour \[(.*?)] for \[(.*?)]""")
    private val targetRe = Regex("""^(?:(tcp|udp):)?(.+):(\d+)$""")
    private val answerRe = Regex("""got answer: (\S+) \S+ -> \[(.*?)]""")   // «got answer: www.google.com. TypeA -> [1.2.3.4 …], rtt: …»
    // «accepted tcp:1.2.3.4:443 [tun-in >> proxy]» (TUN) или «accepted //host:443 [http-in -> direct]»
    private val acceptedRe = Regex("""accepted (?:(tcp|udp):)?(?://)?(\S+)(?: \[(.+?)])?""")

    fun onLine(line: String, now: Long = System.currentTimeMillis()): TrafficResult {
        detourRe.find(line)?.let { onDetour(it.groupValues[1], it.groupValues[2], now); return TrafficResult(true) }
        answerRe.find(line)?.let { a -> onAnswer(a.groupValues[1], a.groupValues[2].split(' ')); return TrafficResult(true) }
        if ("[Info]" in line) return TrafficResult(true)                   // подробности ядра не показываем
        if ("from DNS accepted" in line) { onCoreDns(); return TrafficResult(true) }
        val m = acceptedRe.find(line) ?: return TrafficResult(false)
        return TrafficResult(true, onAccepted(m.groupValues[1], m.groupValues[2], m.groupValues[3], now))
    }

    /** `taking detour [out] for [tcp:domain:port]`. IP вместо домена не запоминаем. */
    @Synchronized fun onDetour(out: String, target: String, now: Long) {
        val m = targetRe.find(target.trim()) ?: return
        val host = m.groupValues[2]
        if (host.startsWith("[") || isIpLiteral(host)) return
        queue.addLast(Detour(m.groupValues[1].ifEmpty { "tcp" }, host.lowercase(), m.groupValues[3], out.lowercase(), now))
        if (queue.size > 64) queue.removeFirst()
    }

    /** Собственный DNS-запрос ядра: его detour — последний в очереди, соединению пользователя он не принадлежит. */
    @Synchronized fun onCoreDns() { queue.removeLastOrNull() }

    fun onAnswer(domain: String, ips: List<String>) { ips.filter { it.isNotBlank() && isIpLiteral(it) }.forEach { names.rememberDns(it, domain.trimEnd('.')) } }

    /** `accepted …`: null — строку не показываем (DNS ядра, loopback). */
    @Synchronized fun onAccepted(protoRaw: String, destRaw: String, detour: String, now: Long): TrafficLine? {
        // «https://host/путь» (запросы DoH и т. п.) → «host:443»
        val dest = if (destRaw.startsWith("http://") || destRaw.startsWith("https://"))
            destRaw.substringAfter("://").substringBefore('/').let { if (':' in it) it else it + (if (destRaw.startsWith("https")) ":443" else ":80") } else destRaw
        val out = detour.substringAfterLast(">>").substringAfterLast("->").trim().lowercase()
        val route = when {
            "dns" in out -> return null                                    // внутренние DNS-запросы ядра
            "direct" in out || "freedom" in out -> Route.Direct
            "block" in out || "blackhole" in out || "reject" in out -> Route.Block
            else -> Route.Vpn
        }
        if (dest.startsWith("127.") || dest.startsWith("[::1]")) return null
        val port = dest.substringAfterLast(":")
        val host = dest.substringBeforeLast(":").removePrefix("[").removeSuffix("]")
        val proto = protoRaw.ifEmpty { "tcp" }.lowercase()
        val paired = takeDetour(proto, port, out, now)
        val name = when {
            !isIpLiteral(host) -> null                                     // ядро уже знает домен (прокси-режим) — он в host
            paired != null -> paired.domain.also { names.rememberSni(host, it) }
            else -> names.lookup(host)
        }
        return TrafficLine(now, proto.uppercase(), host, port, route, name = name, local = isLocalTraffic(proto, host, port))
    }

    /** Самая старая непарная запись с тем же протоколом, портом и выходом не старше окна; устаревшие выбрасываем. */
    private fun takeDetour(proto: String, port: String, out: String, now: Long): Detour? {
        while (queue.isNotEmpty() && now - queue.first().time > pairWindowMs) queue.removeFirst()
        val i = queue.indexOfFirst { it.port == port && it.out == out && it.proto == proto }
        return if (i >= 0) queue.removeAt(i) else null
    }
}
