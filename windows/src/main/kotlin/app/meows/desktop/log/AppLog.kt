package app.meows.desktop.log

import androidx.compose.runtime.mutableStateListOf
import java.text.SimpleDateFormat
import java.util.Date

data class LogLine(val time: Long, val tag: String, val text: String)

/**
 * Журнал в памяти: события приложения (~1500 строк) и отдельно — соединения (~2000), чтобы поток соединений не вытеснял события.
 * Разбор соединений — `TrafficParser`, имена по IP — `HostNames`, обратный DNS — `ReverseDns`. Ссылки подписки сюда не пишем.
 */
object AppLog {
    val lines = mutableStateListOf<LogLine>()
    val traffic = mutableStateListOf<TrafficLine>()
    private val fmt = SimpleDateFormat("HH:mm:ss")
    // «from 127.0.0.1:5 accepted tcp:host:443 [tun-in >> proxy]» (TUN) или «accepted //host:443 [http-in -> direct]» (прокси-режим)
    private val accepted = Regex("""accepted (?:(tcp|udp):)?(?://)?(\S+)(?: \[(.+?)])?""")
    private val detour = Regex("""taking detour \[(.*?)] for \[(.*?)]""")
    private val answer = Regex("""got answer: (\S+) \S+ -> \[(.*?)]""")   // «got answer: www.google.com. TypeA -> [1.2.3.4 …], rtt: …»
    private val parser = TrafficParser()

    @Synchronized fun add(tag: String, text: String) {
        lines.add(LogLine(System.currentTimeMillis(), tag, text))
        if (lines.size > 1500) lines.subList(0, 300).clear()
    }

    /** Строка из вывода ядра: журнал доступа («accepted …») → соединения (возвращает true — строка поглощена), остальное → события ядра. */
    fun addCoreLine(line: String): Boolean {
        detour.find(line)?.let { d -> parser.onDetour(d.groupValues[1], d.groupValues[2], System.currentTimeMillis()); return true }
        answer.find(line)?.let { a -> parser.onAnswer(a.groupValues[1], a.groupValues[2].split(" ").filter { it.isNotBlank() }); return true }
        if ("[Info]" in line) return true                  // подробности ядра не показываем
        if ("from DNS accepted" in line) { parser.onCoreDns(); return true }       // собственные DNS-запросы ядра
        val m = accepted.find(line)
        if (m != null) {
            parser.onAccepted(m.groupValues[1], m.groupValues[2], m.groupValues[3], System.currentTimeMillis())?.let(::addTraffic)
            return true
        }
        add("CORE", line)
        return false
    }

    @Synchronized private fun addTraffic(t: TrafficLine) {
        // запасной вариант для IP без имени — обратный DNS (не для локальных адресов). Только для «напрямую»: в режиме
        // «Системный прокси» запрос ушёл бы к DNS провайдера и раскрыл адреса, которые идут через VPN.
        val line = if (t.name == null && !t.local && t.route == Route.Direct && isIpLiteral(t.ip)) withPtr(t) else t
        val last = traffic.lastOrNull()
        if (last != null && last.dest == line.dest && last.route == line.route && last.proto == line.proto && last.local == line.local && line.time - last.time < 3000) return   // повторы подряд
        traffic.add(line)
        if (traffic.size > 2000) traffic.subList(0, 400).clear()
    }

    private fun withPtr(t: TrafficLine): TrafficLine {
        ReverseDns.cached(t.ip)?.let { return t.copy(ptr = it) }
        ReverseDns.request(t.ip) { name -> applyPtr(t.ip, name) }
        return t
    }

    /** Пришёл PTR-ответ: дописываем имя в уже показанные строки с этим IP. */
    @Synchronized private fun applyPtr(ip: String, name: String) {
        for (i in traffic.indices) { val r = traffic[i]; if (r.ip == ip && r.name == null && r.ptr == null) traffic[i] = r.copy(ptr = name) }
    }

    @Synchronized fun clear() { lines.clear(); traffic.clear() }

    fun format(l: LogLine) = "[${fmt.format(Date(l.time))}] [${l.tag}] ${l.text}"
    fun time(t: Long): String = fmt.format(Date(t))
    fun format(t: TrafficLine) = "[${time(t.time)}] ${t.proto} ${if (t.approx) "≈ " else ""}${t.dest}${if (t.hasName) " (${t.ip})" else ""} → ${when (t.route) { Route.Direct -> "напрямую"; Route.Vpn -> "через VPN"; Route.Block -> "заблокировано" }}"
}
