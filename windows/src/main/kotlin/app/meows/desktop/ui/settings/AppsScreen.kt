package app.meows.desktop.ui.settings

import app.meows.desktop.ui.components.pageWidth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.tr
import app.meows.desktop.ui.components.IconButton
import app.meows.desktop.ui.components.hand
import app.meows.desktop.vpn.AppsMode
import app.meows.desktop.vpn.VpnMode

/** «Прокси для приложений»: какие программы идут мимо VPN или только через него. Работает в режиме «Все программы». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(app: AppModel, onBack: () -> Unit) {
    val net = app.net
    var picking by remember { mutableStateOf(false) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { TopAppBar(modifier = Modifier.pageWidth(), title = { Text(tr("Прокси для приложений")) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Назад")) } }) },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).pageWidth()) {
            Group(
                tr("Как работать"),
                if (app.mode == VpnMode.Tun) tr("Список программ действует в режиме «Все программы»; при смене настройки соединение переподключится.")
                else tr("Сейчас выбран режим «Системный прокси»: список не действует. Включите режим «Все программы» на главном экране."),
            ) {
                ModeRow(tr("Как задумано"), tr("Правила маршрутизации решают сами"), net.appsMode == AppsMode.Off) { net.chooseAppsMode(AppsMode.Off) }
                ModeRow(tr("Выбранные — напрямую"), tr("Эти программы идут мимо VPN, остальные — через него"), net.appsMode == AppsMode.Bypass) { net.chooseAppsMode(AppsMode.Bypass) }
                ModeRow(tr("Через VPN — только выбранные"), tr("Через VPN идут только эти программы, остальные — напрямую"), net.appsMode == AppsMode.Only) { net.chooseAppsMode(AppsMode.Only) }
            }
            Group(
                tr("Программы"),
                if (net.appsMode != AppsMode.Off && net.apps.isEmpty()) tr("Список пуст — пока ни одна программа не выбрана, правило не действует.") else null,
            ) {
                net.apps.toList().forEach { name ->
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent), headlineContent = { Text(name) },
                        trailingContent = { IconButton(onClick = { net.setApps(net.apps.filter { it != name }) }) { Icon(Icons.Rounded.Close, tr("Убрать")) } },
                    )
                }
                ListItem(
                    modifier = Modifier.clickable { picking = true }.hand(), colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = { Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary) },
                    headlineContent = { Text(tr("Добавить"), color = MaterialTheme.colorScheme.primary) },
                )
            }
        }
        if (picking) AppsPickerDialog(net.apps.toList(), { name ->
            if (net.apps.any { it.equals(name, ignoreCase = true) }) net.setApps(net.apps.filter { !it.equals(name, ignoreCase = true) }) else net.setApps(net.apps.toList() + name)
        }) { picking = false }
    }
}

@Composable
private fun ModeRow(title: String, sub: String, selected: Boolean, onClick: () -> Unit) = ListItem(
    modifier = Modifier.clickable(onClick = onClick).hand(), colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    leadingContent = { RadioButton(selected, onClick = null) },
    headlineContent = { Text(title) }, supportingContent = { Text(sub) },
)
