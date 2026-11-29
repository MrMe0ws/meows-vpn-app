package app.meows.desktop.log

enum class Route { Direct, Vpn, Block }

/**
 * Одно соединение: куда и каким путём пошло по правилам маршрутизации.
 * [ip] — адрес из журнала ядра; [name] — домен (SNI / запомненный / из DNS-ответа); [ptr] — имя из обратного DNS (подставляется позже).
 * Показываем `name ?: ptr ?: ip`. [local] — служебный локальный трафик (скрыт в интерфейсе по умолчанию).
 */
data class TrafficLine(
    val time: Long, val proto: String, val ip: String, val port: String, val route: Route,
    val name: String? = null, val ptr: String? = null, val local: Boolean = false,
) {
    val host: String get() = name ?: ptr ?: ip
    val dest: String get() = (if (name == null && ptr == null && ':' in ip) "[$ip]" else host) + ":" + port
    /** Имя получено только из обратного DNS — это имя хоста провайдера, а не обязательно сайта. */
    val approx: Boolean get() = name == null && ptr != null
    val hasName: Boolean get() = name != null || ptr != null
}
