package app.meows.desktop.ui.settings.pages

import androidx.compose.runtime.Composable
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.tr
import app.meows.desktop.ui.settings.Group
import app.meows.desktop.ui.settings.SettingsPageScaffold
import app.meows.desktop.ui.settings.SwitchRow
import app.meows.desktop.vpn.VpnMode

/** «Защита от обрыва»: kill switch — блок интернета вне туннеля (только режим «Все программы», docs/features/net-options.md). */
@Composable
internal fun GuardPage(app: AppModel, onBack: (() -> Unit)?) = SettingsPageScaffold(tr("Защита от обрыва"), onBack) {
    val tun = app.mode == VpnMode.Tun
    Group(null, tr("Локальная сеть (роутер, принтеры) остаётся доступной. Если Meows закроется или упадёт, блок снимается сам.")) {
        SwitchRow(
            tr("Блокировать интернет без VPN"),
            if (tun) tr("Если VPN отвалится, весь интернет будет заблокирован, пока он не переподключится или вы не нажмёте «Отключить»")
            else tr("Работает только в режиме «Все программы»"),
            app.net.killSwitch, tun, app.net::chooseKillSwitch,
        )
    }
}
