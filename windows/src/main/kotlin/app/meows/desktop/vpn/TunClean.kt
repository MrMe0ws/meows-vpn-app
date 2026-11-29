package app.meows.desktop.vpn

import app.meows.desktop.data.AppDirs
import app.meows.desktop.log.AppLog
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Очистка «залипшего» адаптера MeowsTun: `meows-core.exe tunclean` удаляет остатки прошлого запуска (после сбоя или аварийного выхода).
 * Вызывается между попытками подключения в режиме «Все программы». Любой сбой игнорируем — это только помощь следующей попытке.
 */
object TunClean {
    fun run() {
        if (!AppDirs.coreExe.exists()) return
        runCatching {
            val p = ProcessBuilder(AppDirs.coreExe.absolutePath, "tunclean").redirectErrorStream(true).start()
            val out = StringBuilder()
            val reader = thread(isDaemon = true, name = "meows-tunclean-out") {
                runCatching { p.inputStream.bufferedReader().useLines { s -> s.forEach { if (out.length < 300) out.append(it).append(' ') } } }
            }
            val done = p.waitFor(10, TimeUnit.SECONDS)
            if (!done) p.destroyForcibly()
            reader.join(500)
            val code = if (done) p.exitValue().toString() else "таймаут 10 с"
            AppLog.add("VPN", "Очистка адаптера MeowsTun: $code" + if (out.isNotBlank()) " · ${out.toString().trim()}" else "")
        }.onFailure { AppLog.add("VPN", "Очистка адаптера MeowsTun не запустилась: ${it.message}") }
    }
}
