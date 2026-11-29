package app.meows.desktop.vpn

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import app.meows.desktop.data.SettingsStore

/** Результат проверки пары портов локального прокси. */
enum class PortCheck { Ok, Bad, Same }

/**
 * Порты локального прокси (SOCKS5 и HTTP на 127.0.0.1), который ядро открывает в режиме «Системный прокси».
 * Хранятся в settings.json (`socksPort`, `httpPort`); значения по умолчанию — `CoreProcess.SOCKS_PORT/HTTP_PORT`.
 * [onChange] — переподключиться, если порт сменился при включённом прокси-режиме.
 */
class Inbounds(private val settings: SettingsStore, private val onChange: () -> Unit) {
    var socks by mutableIntStateOf(settings.int("socksPort", CoreProcess.SOCKS_PORT))
        private set
    var http by mutableIntStateOf(settings.int("httpPort", CoreProcess.HTTP_PORT))
        private set

    init { if (check(socks.toString(), http.toString()) != PortCheck.Ok) { socks = CoreProcess.SOCKS_PORT; http = CoreProcess.HTTP_PORT } }

    /** Сохраняет порты, если они верны; иначе ничего не меняет и возвращает причину. */
    fun save(s: String, h: String): PortCheck {
        val r = check(s, h)
        if (r != PortCheck.Ok) return r
        apply(s.trim().toInt(), h.trim().toInt())
        return r
    }

    fun reset() = apply(CoreProcess.SOCKS_PORT, CoreProcess.HTTP_PORT)

    private fun apply(s: Int, h: Int) {
        if (s == socks && h == http) return
        socks = s; http = h
        settings.set("socksPort", s); settings.set("httpPort", h)
        onChange()
    }

    companion object {
        /** Порт — целое 1024..65535; два порта должны различаться. */
        fun check(s: String, h: String): PortCheck {
            val a = s.trim().toIntOrNull()?.takeIf { it in 1024..65535 }
            val b = h.trim().toIntOrNull()?.takeIf { it in 1024..65535 }
            return if (a == null || b == null) PortCheck.Bad else if (a == b) PortCheck.Same else PortCheck.Ok
        }
    }
}
