package app.meows.desktop.ui.settings.pages

import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import app.meows.desktop.AppInfo
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.tr
import app.meows.desktop.ui.about.UpdateBlock
import app.meows.desktop.ui.settings.Group
import app.meows.desktop.ui.settings.SettingsPageScaffold
import app.meows.desktop.ui.settings.SwitchRow

/** «Обновления»: автопроверка, ручная проверка, скачивание и установка; версия приложения. */
@Composable
internal fun UpdatesPage(app: AppModel, onBack: (() -> Unit)?) = SettingsPageScaffold(tr("Обновления"), onBack) {
    val u = app.updates
    var auto by remember { mutableStateOf(u.autoCheck) }   // autoCheck не наблюдаемый — держим копию для тумблера
    Group(null, tr("Приложение обновляется через GitHub: скачивает установщик и ставит его сам. Проверка — не чаще раза в 12 часов.")) {
        SwitchRow(tr("Искать обновления"), tr("При запуске приложения"), auto) { auto = it; u.autoCheck = it }
        UpdateBlock(app)
    }
    Group(tr("О приложении")) {
        ListItem(colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = { Text(tr("Версия")) }, trailingContent = { Text(AppInfo.VERSION) })
    }
}
