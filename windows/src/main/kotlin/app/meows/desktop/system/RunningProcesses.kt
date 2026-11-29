package app.meows.desktop.system

import java.io.File
import java.util.TreeSet

/** Имена запущенных сейчас программ (`chrome.exe`), без повторов и по алфавиту. Системные из папки Windows не берём. */
object RunningProcesses {
    fun exeNames(): List<String> {
        val out = TreeSet<String>(String.CASE_INSENSITIVE_ORDER)
        val win = System.getenv("WINDIR").orEmpty().lowercase()
        runCatching {
            val it = ProcessHandle.allProcesses().iterator()
            while (it.hasNext()) {
                val cmd = it.next().info().command()
                if (!cmd.isPresent) continue
                val path = cmd.get()
                if (win.isNotEmpty() && path.lowercase().startsWith(win)) continue
                val name = File(path).name
                if (name.endsWith(".exe", ignoreCase = true) && !name.equals("Meows.exe", ignoreCase = true)) out.add(name)
            }
        }
        return out.toList()
    }
}
