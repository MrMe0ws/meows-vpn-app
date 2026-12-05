package app.meows.desktop.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Автообновление подписок, пока приложение открыто: интервал из заголовка панели `profile-update-interval` (часы),
 * без заголовка — 12 ч (как режим «Авто» на Android). Проверка раз в 5 минут, обновление тихое (без тостов и окон ошибок).
 * Неудачная попытка повторяется не чаще раза в [RETRY_MS], чтобы без интернета не стучаться в панель каждые 5 минут.
 */
class SubAutoRefresh(private val scope: CoroutineScope, private val subs: () -> List<SubEntry>, private val refresh: (SubEntry) -> Unit) {
    private val lastTry = HashMap<Int, Long>()

    fun start() = scope.launch {
        while (true) {
            delay(CHECK_MS)
            val now = System.currentTimeMillis()
            for (e in subs()) {
                if (!due(e.data, now) || now - (lastTry[e.id] ?: 0L) < RETRY_MS) continue
                lastTry[e.id] = now
                runCatching { refresh(e) }
            }
        }
    }

    companion object {
        const val CHECK_MS = 5 * 60_000L
        const val RETRY_MS = 30 * 60_000L
        const val DEFAULT_HOURS = 12

        fun intervalMs(d: SubscriptionData): Long = (d.updateIntervalHours.takeIf { it > 0 } ?: DEFAULT_HOURS) * 3_600_000L

        fun due(d: SubscriptionData, now: Long): Boolean = now - d.updated >= intervalMs(d)
    }
}
