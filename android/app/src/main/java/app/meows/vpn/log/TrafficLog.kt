package app.meows.vpn.log

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Журнал соединений (~2000, отдельно от событий, чтобы поток соединений их не вытеснял). Питается из [AppLog.addCore].
 * Имя для IP без домена добирается обратным DNS в фоне и показывается с «≈». Ссылку подписки сюда не пишем.
 */
object TrafficLog {
    const val MAX = 2000
    private const val TRIM = 400
    private const val MERGE_MS = 3000L
    private val buf = ArrayList<TrafficLine>()
    private val rev = MutableStateFlow(0)
    private val parser = TrafficParser()
    /** Выключается в юнит-тестах (там нет сети). */
    @Volatile var ptrEnabled = true

    val revision: StateFlow<Int> get() = rev

    /** true — строка поглощена (журнал доступа/подробности ядра), в CORE её писать не надо. */
    fun accept(line: String, now: Long = System.currentTimeMillis()): Boolean {
        val r = parser.onLine(line, now)
        r.conn?.let { add(it) }
        return r.consumed
    }

    @Synchronized private fun add(c0: TrafficLine) {
        var c = c0
        // PTR — только для «напрямую»: запрос идёт мимо VPN (наш процесс исключён из туннеля) к DNS провайдера;
        // для соединений через VPN он раскрыл бы провайдеру адреса, которые VPN от него скрывает.
        if (c.name == null && !c.local && c.route == Route.Direct && ptrEnabled && isIpLiteral(c.host)) {
            val ptr = ReverseDns.cached(c.host)
            if (ptr != null) c = c.copy(name = ptr, approx = true) else ReverseDns.request(c.host) { fillName(c.host, it) }
        }
        val last = buf.lastOrNull()
        if (last != null && last.shown == c.shown && last.port == c.port && last.route == c.route && c.time - last.time < MERGE_MS) return   // повторы подряд
        buf.add(c)
        if (buf.size > MAX) buf.subList(0, TRIM).clear()
        rev.value++
    }

    /** Пришёл обратный DNS: подписываем уже записанные соединения с этим IP. */
    @Synchronized private fun fillName(ip: String, name: String) {
        var changed = false
        for (i in buf.indices) if (buf[i].host == ip && buf[i].name == null) { buf[i] = buf[i].copy(name = name, approx = true); changed = true }
        if (changed) rev.value++
    }

    @Synchronized fun snapshot(): List<TrafficLine> = buf.toList()
    @Synchronized fun clear() { buf.clear(); rev.value++ }
}
