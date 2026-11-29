package app.meows.vpn.log

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Route { Direct, Vpn, Block }

/**
 * Одно соединение из журнала доступа ядра. [host] — адрес из `accepted` (IP или домен), [name] — домен, если удалось узнать
 * (SNI, DNS-ответ или обратный DNS — тогда [approx]). [local] — локальный/служебный трафик, по умолчанию скрыт.
 */
data class TrafficLine(
    val time: Long, val proto: String, val host: String, val port: String, val route: Route,
    val name: String? = null, val approx: Boolean = false, val local: Boolean = false,
) {
    /** Что показываем главной строкой: домен или, если домена нет, IP. */
    val shown: String get() = name ?: host
    /** Мелкая строка под доменом: IP, только когда показан домен. */
    val ip: String? get() = if (name != null) host else null
    val title: String get() = (if (approx) "≈ " else "") + (if (':' in shown) "[$shown]" else shown) + ":" + port

    companion object {
        fun routeTitle(r: Route) = when (r) { Route.Direct -> "напрямую"; Route.Vpn -> "через VPN"; Route.Block -> "заблокировано" }

        /** Строка для «Скопировать/Поделиться»: `[12:00:01] TCP ≈ host:443 (1.2.3.4) → через VPN`. */
        fun format(t: TrafficLine): String {
            val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(t.time))
            val ip = t.ip?.let { " ($it)" } ?: ""
            return "[$time] ${t.proto} ${t.title}$ip → ${routeTitle(t.route)}"
        }
    }
}
