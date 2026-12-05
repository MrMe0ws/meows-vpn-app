package app.meows.desktop.ui.settings.pages

import androidx.compose.runtime.Composable
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.tr
import app.meows.desktop.ui.settings.Group
import app.meows.desktop.ui.settings.NavRow
import app.meows.desktop.ui.settings.SettingsPageScaffold
import app.meows.desktop.ui.settings.SwitchRow
import app.meows.desktop.ui.settings.routeProfileTitle

/** «Маршрутизация»: весь трафик через VPN, профили маршрутизации, российские сайты напрямую. */
@Composable
internal fun RoutingPage(app: AppModel, onBack: (() -> Unit)?, openProfiles: () -> Unit) = SettingsPageScaffold(tr("Маршрутизация"), onBack) {
    Group(null, tr("Основные правила (российское напрямую, заблокированное через VPN) приходят вместе с подпиской.")) {
        SwitchRow(tr("Весь трафик через VPN"), null, app.allVpn, app::chooseAllVpn)
    }
    Group(tr("Для опытных"), tr("Эти настройки меняют работу сети. Если не уверены, оставьте по умолчанию.")) {
        NavRow(tr("Профили маршрутизации"), routeProfileTitle(app), openProfiles)
        SwitchRow(
            tr("Все российские сайты напрямую"),
            if (app.allVpn) tr("В режиме «Весь трафик через VPN» не действует") else tr("Расширенно, поверх правил подписки"),
            app.ruDirect, !app.allVpn, app::chooseRuDirect,
        )
    }
}
