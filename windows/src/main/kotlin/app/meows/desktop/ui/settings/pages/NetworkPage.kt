package app.meows.desktop.ui.settings.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.tr
import app.meows.desktop.ui.components.SegmentedButton
import app.meows.desktop.ui.settings.Group
import app.meows.desktop.ui.settings.SettingsPageScaffold
import app.meows.desktop.ui.settings.SwitchRow
import app.meows.desktop.vpn.IpPref

/** «Соединение» (для опытных): тип IP и фрагментация. Смена переподключает VPN. */
@Composable
internal fun NetworkPage(app: AppModel, onBack: (() -> Unit)?) = SettingsPageScaffold(tr("Соединение"), onBack) {
    Group(null, tr("При смене этих настроек соединение переподключится.")) {
        IpPrefRow(app)
        SwitchRow(
            tr("Фрагментация"),
            tr("Делит начало соединения с сервером на части — помогает, если провайдер мешает подключиться. Может немного замедлить подключение."),
            app.net.fragment, app.net::chooseFragment,
        )
    }
}

@Composable
private fun IpPrefRow(app: AppModel) {
    val items = listOf(IpPref.V4 to "IPv4", IpPref.V6 to "IPv6", IpPref.Auto to tr("Авто"))
    Column {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = { Text(tr("Предпочитаемый тип IP")) },
            supportingContent = { Text(tr("IPv4 — надёжнее: IPv6 вне VPN блокируется. «Авто» — как решит сеть.")) },
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            items.forEachIndexed { i, (v, label) -> SegmentedButton(selected = app.net.ipPref == v, onClick = { app.net.chooseIpPref(v) }, shape = SegmentedButtonDefaults.itemShape(i, items.size)) { Text(label) } }
        }
    }
}
