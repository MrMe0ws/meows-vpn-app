package app.meows.vpn.log

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LogLine(val time: Long, val tag: String, val text: String)

/**
 * Журнал приложения в памяти (кольцевой буфер ~1500 строк). Теги: APP, VPN, CORE, SUB.
 * VpnService работает в том же процессе, что и интерфейс (в манифесте нет `android:process`), поэтому файл не нужен.
 * Ссылку подписки и токены сюда не пишем — проверять при каждом новом вызове. Логика та же, что в Windows (`windows/.../log/AppLog.kt`).
 */
object AppLog {
    const val MAX = 1500
    private const val TRIM = 300
    private val buf = ArrayList<LogLine>()
    private val rev = MutableStateFlow(0)

    /** Растёт при каждом изменении журнала — экран подписывается и перечитывает [snapshot]. */
    val revision: StateFlow<Int> get() = rev

    @JvmStatic @Synchronized fun add(tag: String, text: String) {
        buf.add(LogLine(System.currentTimeMillis(), tag, text))
        if (buf.size > MAX) buf.subList(0, TRIM).clear()
        rev.value++
    }

    /** Строка вывода ядра. Счётчики `XKSTAT` и служебный `XKOK` в журнал не попадают. */
    @JvmStatic fun addCore(line: String) {
        val t = line.trim()
        if (t.isEmpty() || t.startsWith("XKSTAT") || t == "XKOK") return
        if (TrafficLog.accept(t)) return   // журнал доступа и подробности ядра ([Info]) → вкладка «Трафик», не в CORE
        add("CORE", t)
    }

    @JvmStatic fun clear() { synchronized(this) { buf.clear(); rev.value++ }; TrafficLog.clear() }

    @Synchronized fun snapshot(): List<LogLine> = buf.toList()

    fun format(l: LogLine): String = "[${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(l.time))}] [${l.tag}] ${l.text}"
}
