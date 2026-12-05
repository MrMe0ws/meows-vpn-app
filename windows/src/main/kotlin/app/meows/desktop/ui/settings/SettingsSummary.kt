package app.meows.desktop.ui.settings

import androidx.compose.runtime.Composable
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.Lang
import app.meows.desktop.i18n.tr
import app.meows.desktop.i18n.trf
import app.meows.desktop.ui.theme.Palettes
import app.meows.desktop.vpn.AppsMode
import app.meows.desktop.vpn.IpPref
import app.meows.desktop.vpn.VpnMode

/** Короткая сводка под названием раздела в списке: что сейчас выбрано. */
@Composable
internal fun summary(app: AppModel, page: SettingsPage): String = when (page) {
    SettingsPage.Appearance -> listOf(tr("Авто"), tr("Светлая"), tr("Тёмная"))[app.themeMode.coerceIn(0, 2)] + " · " +
        Palettes.names[app.palette.coerceIn(0, Palettes.names.lastIndex)]
    SettingsPage.Language -> listOf(tr("Авто"), "Русский", "English")[Lang.choice.coerceIn(0, 2)]
    SettingsPage.Connection -> joinOrOff(
        tr("С Windows").takeIf { app.autoStart }, tr("Автоподключение").takeIf { app.autoConnect }, tr("Автопереключение").takeIf { app.autoSwitch },
    )
    SettingsPage.Guard -> when {
        app.mode != VpnMode.Tun -> tr("Только в режиме «Все программы»")
        app.net.killSwitch -> tr("Включена")
        else -> tr("Выключена")
    }
    SettingsPage.Routing -> if (app.allVpn) tr("Весь трафик через VPN") else routeProfileTitle(app)
    SettingsPage.Apps -> appsSummary(app)
    SettingsPage.System -> joinOrOff(tr("В трей при закрытии").takeIf { app.closeToTray }, tr("Напоминания").takeIf { app.remind })
    SettingsPage.Updates -> if (app.updates.autoCheck) tr("Искать при запуске") else tr("Вручную")
    SettingsPage.Network -> listOfNotNull(ipPrefLabel(app.net.ipPref), tr("Фрагментация").takeIf { app.net.fragment }).joinToString(" · ")
    SettingsPage.Inbounds -> inboundsSummary(app)
}

private fun joinOrOff(vararg parts: String?): String = parts.filterNotNull().joinToString(" · ").ifEmpty { tr("Выключено") }

internal fun ipPrefLabel(v: IpPref): String = when (v) { IpPref.V4 -> "IPv4"; IpPref.V6 -> "IPv6"; IpPref.Auto -> tr("IP: авто") }

internal fun appsSummary(app: AppModel): String = when (app.net.appsMode) {
    AppsMode.Off -> tr("Как задумано")
    AppsMode.Bypass -> trf("Напрямую: %d", app.net.apps.size)
    AppsMode.Only -> trf("Только через VPN: %d", app.net.apps.size)
}
