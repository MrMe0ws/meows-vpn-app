package app.meows.desktop.ui.settings

import app.meows.desktop.ui.components.pageWidth

import app.meows.desktop.i18n.tr
import app.meows.desktop.i18n.trf
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.meows.desktop.ui.components.SegmentedButton
import app.meows.desktop.vpn.AppsMode
import app.meows.desktop.vpn.IpPref
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.meows.desktop.AppModel
import app.meows.desktop.ui.components.IconButton

/** «Для опытных»: настройки, меняющие работу сети. По умолчанию трогать не нужно. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedScreen(app: AppModel, openProfiles: () -> Unit, openApps: () -> Unit, openInbounds: () -> Unit, onBack: () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { TopAppBar(modifier = Modifier.pageWidth(), title = { Text(tr("Для опытных")) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Назад")) } }) },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).pageWidth()) {
            Group(tr("Маршруты"), tr("Эти настройки меняют работу сети. Если не уверены, оставьте по умолчанию.")) {
                NavRow(tr("Профили маршрутизации"), routeProfileTitle(app), openProfiles)
                SwitchRow(tr("Все российские сайты напрямую"), if (app.allVpn) tr("В режиме «Весь трафик через VPN» не действует") else tr("Расширенно, поверх правил подписки"), app.ruDirect, !app.allVpn, app::chooseRuDirect)
            }
            Group(tr("Соединение"), tr("При смене этих настроек соединение переподключится.")) {
                IpPrefRow(app)
                SwitchRow(tr("Фрагментация"), tr("Делит начало соединения с сервером на части — помогает, если провайдер мешает подключиться. Может немного замедлить подключение."), app.net.fragment, app.net::chooseFragment)
                NavRow(tr("Прокси для приложений"), appsSummary(app), openApps)
                NavRow(tr("Локальный прокси (Inbounds)"), inboundsSummary(app), openInbounds)
            }
        }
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

private fun appsSummary(app: AppModel): String = when (app.net.appsMode) {
    AppsMode.Off -> tr("Как задумано")
    AppsMode.Bypass -> trf("Напрямую: %d", app.net.apps.size)
    AppsMode.Only -> trf("Только через VPN: %d", app.net.apps.size)
}
