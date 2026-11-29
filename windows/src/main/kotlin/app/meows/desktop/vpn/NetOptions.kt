package app.meows.desktop.vpn

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.meows.desktop.data.SettingsStore
import org.json.JSONArray
import org.json.JSONObject

/** Предпочитаемый тип IP (опция ядра `ipPref`). По умолчанию IPv4: IPv6 вне туннеля блокируется — утечек нет. */
enum class IpPref(val key: String) { V4("v4"), V6("v6"), Auto("auto");
    companion object { fun of(k: String) = entries.firstOrNull { it.key == k } ?: V4 }
}

/** Прокси для приложений (опция ядра `appsMode`): как задумано правилами · выбранные напрямую · VPN только для выбранных. */
enum class AppsMode(val key: String) { Off("off"), Bypass("bypass"), Only("only");
    companion object { fun of(k: String) = entries.firstOrNull { it.key == k } ?: Off }
}

/**
 * Сетевые настройки «Для опытных» и kill switch: хранятся в settings.json, уходят в ядро полями опций (см. `core/routing.go: xkOpts`).
 * [onChange] — переподключиться, если VPN включён (новые опции применяются только перезапуском ядра).
 */
class NetOptions(private val settings: SettingsStore, private val onChange: () -> Unit) {
    var ipPref by mutableStateOf(IpPref.of(settings.str("ipPref", "v4")))
        private set
    var fragment by mutableStateOf(settings.bool("fragment", false))
        private set
    /** Блокировать интернет без VPN (только режим «Все программы», нужен администратор). */
    var killSwitch by mutableStateOf(settings.bool("killSwitch", false))
        private set
    var appsMode by mutableStateOf(AppsMode.of(settings.str("appsMode", "off")))
        private set
    /** Имена процессов (например `chrome.exe`) для [appsMode]. */
    val apps = mutableStateListOf<String>().apply {
        val a = JSONArray(settings.str("apps", "[]").ifBlank { "[]" })
        for (i in 0 until a.length()) a.optString(i).trim().takeIf { it.isNotEmpty() }?.let(::add)
    }

    fun chooseIpPref(v: IpPref) { if (v == ipPref) return; ipPref = v; settings.set("ipPref", v.key); onChange() }
    fun chooseFragment(v: Boolean) { fragment = v; settings.set("fragment", v); onChange() }
    fun chooseKillSwitch(v: Boolean) { killSwitch = v; settings.set("killSwitch", v); onChange() }
    fun chooseAppsMode(v: AppsMode) { if (v == appsMode) return; appsMode = v; settings.set("appsMode", v.key); onChange() }
    fun setApps(list: List<String>) {
        val clean = list.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        if (clean == apps.toList()) return
        apps.clear(); apps.addAll(clean); settings.set("apps", JSONArray(clean).toString())
        if (appsMode != AppsMode.Off) onChange()
    }

    /** Поля для опций ядра. */
    fun putInto(o: JSONObject): JSONObject {
        o.put("ipPref", ipPref.key).put("fragment", fragment).put("killSwitch", killSwitch)
        if (appsMode != AppsMode.Off && apps.isNotEmpty()) o.put("appsMode", appsMode.key).put("apps", JSONArray(apps.toList()))
        return o
    }
}
