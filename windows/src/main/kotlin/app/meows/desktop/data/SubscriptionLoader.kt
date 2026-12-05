package app.meows.desktop.data

import app.meows.desktop.i18n.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Загрузка подписки с общим лимитом времени. У [SubscriptionClient] тайм-ауты только на отдельные шаги
 * (подключение, чтение), а у DNS-запроса в Java его нет совсем — без общего лимита кружок «обновляется» мог крутиться бесконечно.
 * Блокирующий запрос идёт в своей задаче: по лимиту мы просто перестаём его ждать (сокет закроется по своему тайм-ауту).
 */
object SubscriptionLoader {
    const val LIMIT_MS = 60_000L
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun load(raw: String, version: String): Result<SubscriptionData> {
        val job = io.async { SubscriptionClient.fetch(raw, version) }
        return withTimeoutOrNull(LIMIT_MS) { job.await() } ?: run {
            job.cancel()
            Result.failure(Exception(tr("Сервер подписки не ответил за минуту. Проверьте интернет и попробуйте ещё раз.")))
        }
    }
}
