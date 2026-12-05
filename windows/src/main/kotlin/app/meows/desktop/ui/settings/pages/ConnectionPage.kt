package app.meows.desktop.ui.settings.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.tr
import app.meows.desktop.ui.components.Switch
import app.meows.desktop.ui.components.hand
import app.meows.desktop.ui.settings.Group
import app.meows.desktop.ui.settings.SettingsPageScaffold
import app.meows.desktop.ui.settings.SwitchRow

/** «Запуск и переключение»: автозапуск с Windows, подключение при запуске, автопереключение серверов. */
@Composable
internal fun ConnectionPage(app: AppModel, onBack: (() -> Unit)?, openAutoSwitch: () -> Unit) = SettingsPageScaffold(tr("Запуск и переключение"), onBack) {
    Group(tr("Запуск"), tr("При автозапуске Meows стартует свёрнутым в трей.")) {
        SwitchRow(tr("Запускать вместе с Windows"), null, app.autoStart, app::chooseAutoStart)
        SwitchRow(tr("Подключаться при запуске"), tr("Если подписка добавлена"), app.autoConnect, app::chooseAutoConnect)
    }
    Group(tr("Серверы")) {
        SplitSwitchRow(
            tr("Автопереключение серверов"), if (app.autoSwitch) app.switchFilter.summary(app.sub?.servers.orEmpty()) else tr("Выключено"),
            app.autoSwitch, openAutoSwitch, app::chooseAutoSwitch,
        )
    }
}

/** Строка с переходом и отдельным тумблером: текст открывает подробности, тумблер включает. */
@Composable
private fun SplitSwitchRow(title: String, sub: String, checked: Boolean, onOpen: () -> Unit, onChange: (Boolean) -> Unit) {
    Row(Modifier.height(IntrinsicSize.Min)) {
        // текст и стрелка — одна нажимаемая область: подсветка при наведении заливает их вместе
        Row(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onOpen).hand(), verticalAlignment = Alignment.CenterVertically) {
            ListItem(
                modifier = Modifier.weight(1f), colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(title) }, supportingContent = { Text(sub) },
            )
            Icon(Icons.Rounded.ChevronRight, null, Modifier.padding(end = 16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        VerticalDivider(Modifier.padding(vertical = 12.dp))
        Box(Modifier.fillMaxHeight().clickable { onChange(!checked) }.hand().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) { Switch(checked, onChange) }
    }
}
