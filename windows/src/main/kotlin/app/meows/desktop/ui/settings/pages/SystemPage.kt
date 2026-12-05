package app.meows.desktop.ui.settings.pages

import androidx.compose.runtime.Composable
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.tr
import app.meows.desktop.ui.settings.Group
import app.meows.desktop.ui.settings.SettingsPageScaffold
import app.meows.desktop.ui.settings.SwitchRow

/** «Система»: трей и напоминания об окончании подписки. */
@Composable
internal fun SystemPage(app: AppModel, onBack: (() -> Unit)?) = SettingsPageScaffold(tr("Система"), onBack) {
    Group(null, tr("Иконка в трее: открыть, подключить/отключить, выйти.")) {
        SwitchRow(tr("Сворачивать в трей при закрытии"), tr("Окно скрывается, VPN продолжает работать"), app.closeToTray, app::chooseCloseToTray)
        SwitchRow(tr("Напоминать об окончании"), tr("Срок подписки и трафик — уведомление у иконки в трее"), app.remind, app::chooseRemind)
    }
}
