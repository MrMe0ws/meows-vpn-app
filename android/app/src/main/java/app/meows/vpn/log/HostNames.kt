package app.meows.vpn.log

/** Память «IP → домен»: из SNI пары detour→accepted (надёжнее) и из DNS-ответов ядра; по ~5000 последних. */
class HostNames {
    private fun lru() = object : LinkedHashMap<String, String>(16, 0.75f, true) {
        override fun removeEldestEntry(e: MutableMap.MutableEntry<String, String>?) = size > 5000
    }
    private val sni = lru()
    private val dns = lru()

    @Synchronized fun rememberSni(ip: String, domain: String) { sni[ip] = domain }
    @Synchronized fun rememberDns(ip: String, domain: String) { dns[ip] = domain }
    /** Порядок: запомненный SNI → DNS-ответ. Обратный DNS подключает [TrafficLog] отдельно (он помечается «≈»). */
    @Synchronized fun lookup(ip: String): String? = sni[ip] ?: dns[ip]
}
