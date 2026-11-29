package app.meows.desktop.vpn

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.meows.desktop.data.AppDirs
import app.meows.desktop.i18n.tr
import app.meows.desktop.log.AppLog
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Kill switch: `meows-core.exe guard` держит динамические фильтры WFP, которые блокируют весь трафик, кроме процессов meows-core.exe,
 * loopback, DHCP, локальной сети и адаптера MeowsTun. Фильтры живут, пока открыт stdin процесса: закрыли stdin (или упало приложение) —
 * фильтры снимаются, интернет возвращается (при аварии приложения это сделано намеренно).
 * Нужны права администратора; включается только в режиме «Все программы».
 */
object KillSwitch {
    @Volatile private var proc: Process? = null

    /** Блокировка сейчас включена (процесс защиты ответил `XKOK` и жив). */
    var armed by mutableStateOf(false)
        private set

    /** Запускает защиту и ждёт `XKOK` до 10 с. Уже включена — ничего не делает. */
    @Synchronized fun arm(): Result<Unit> {
        if (armed && proc?.isAlive == true) return Result.success(Unit)
        stopProc()
        return runCatching {
            require(AppDirs.coreExe.exists()) { "Не найден meows-core.exe" }
            val p = ProcessBuilder(AppDirs.coreExe.absolutePath, "guard").redirectErrorStream(true).start()
            proc = p
            val verdict = LinkedBlockingQueue<String>()
            thread(isDaemon = true, name = "meows-guard-out") {
                var settled = false
                runCatching {
                    p.inputStream.bufferedReader().useLines { s ->
                        s.forEach { l ->
                            if (!settled && (l.startsWith("XKOK") || l.startsWith("XKERR"))) { settled = true; verdict.put(l) }
                            else AppLog.add("VPN", "[guard] $l")
                        }
                    }
                }
                if (!settled) verdict.put("XKERR ${tr("процесс защиты завершился")}")
                onGuardExit(p)
            }
            val line = verdict.poll(10, TimeUnit.SECONDS)
            if (line == null || !line.startsWith("XKOK")) {
                stopProc()
                val why = line?.removePrefix("XKERR")?.trim()?.ifBlank { null } ?: tr("процесс защиты не ответил за 10 секунд")
                error(why)
            }
            armed = true
            AppLog.add("VPN", "Kill switch включён")
            Unit
        }.onFailure { AppLog.add("VPN", "Kill switch не включился: ${it.message}") }
    }

    /** Закрывает stdin защиты (фильтры снимаются), ждёт до 2 с, затем убивает процесс. */
    @Synchronized fun disarm() {
        if (proc != null) AppLog.add("VPN", "Kill switch выключен")
        stopProc()
    }

    private fun stopProc() {
        val p = proc
        proc = null
        armed = false
        if (p == null) return
        runCatching { p.outputStream.close() }
        val exited = runCatching { p.waitFor(2, TimeUnit.SECONDS) }.getOrDefault(false)
        if (!exited) p.destroyForcibly()
    }

    /** Процесс защиты завершился сам (не по нашей просьбе): блокировки больше нет. */
    private fun onGuardExit(p: Process) {
        synchronized(this) {
            if (proc === p) {
                proc = null; armed = false
                AppLog.add("VPN", "Kill switch: процесс защиты завершился — блокировка снята")
            }
        }
    }
}
