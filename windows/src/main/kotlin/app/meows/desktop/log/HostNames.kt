package app.meows.desktop.log

private fun <V> lru(max: Int) = object : LinkedHashMap<String, V>(16, 0.75f, true) {
    override fun removeEldestEntry(e: MutableMap.MutableEntry<String, V>?) = size > max
}

/** Память «IP → домен»: удачные пары SNI (приоритет) и ответы DNS ядра; по ~5000 последних. */
class HostNames {
    private val fromSni = lru<String>(5000)
    private val fromDns = lru<String>(5000)
    private fun key(ip: String) = ip.removePrefix("[").removeSuffix("]").lowercase()

    @Synchronized fun rememberSni(ip: String, domain: String) { fromSni[key(ip)] = domain }
    @Synchronized fun rememberDns(ip: String, domain: String) { fromDns[key(ip)] = domain }
    @Synchronized fun sni(ip: String): String? = fromSni[key(ip)]
    @Synchronized fun dns(ip: String): String? = fromDns[key(ip)]
    /** Запомненный по SNI, иначе из DNS-ответа. */
    fun lookup(ip: String): String? = sni(ip) ?: dns(ip)
}
