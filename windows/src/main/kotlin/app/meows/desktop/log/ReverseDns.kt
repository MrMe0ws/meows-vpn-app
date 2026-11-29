package app.meows.desktop.log

import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.RejectedExecutionHandler
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** Обратный DNS (PTR) для IP без имени: в фоне, не больше 4 запросов одновременно, таймаут 3 с, результаты и неудачи кэшируются. */
object ReverseDns {
    private const val FAIL = ""
    private val cache = ConcurrentHashMap<String, String>()
    private val queued = ConcurrentHashMap.newKeySet<String>()
    private val daemon = java.util.concurrent.ThreadFactory { r -> Thread(r, "ptr").apply { isDaemon = true } }
    private val waiters = ThreadPoolExecutor(4, 4, 30, TimeUnit.SECONDS, LinkedBlockingQueue(256), daemon, RejectedExecutionHandler { _, _ -> })
    private val blockers = Executors.newCachedThreadPool(daemon)

    /** Готовое имя из кэша (null — нет или неудача). */
    fun cached(ip: String): String? = cache[ip]?.takeIf { it != FAIL }

    /** Запрошен ли уже этот адрес (в работе или в кэше). */
    fun known(ip: String): Boolean = cache.containsKey(ip) || ip in queued

    /** Запросить имя; [onResult] вызывается из фонового потока только при успехе. */
    fun request(ip: String, onResult: (String) -> Unit) {
        if (known(ip) || !queued.add(ip)) return
        waiters.execute {
            val name = try {
                val f = blockers.submit<String?> { InetAddress.getByName(ip).canonicalHostName.takeIf { it != ip && !isIpLiteral(it) } }
                try { f.get(3, TimeUnit.SECONDS) } catch (e: TimeoutException) { f.cancel(true); null }
            } catch (_: Exception) { null }
            cache[ip] = name ?: FAIL
            queued.remove(ip)
            if (name != null) onResult(name.lowercase())
        }
    }
}
