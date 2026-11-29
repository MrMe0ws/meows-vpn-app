package app.meows.vpn.ui.settings.pages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.meows.vpn.MeowsViewModel
import app.meows.vpn.XKStore
import app.meows.vpn.i18n.tr

/** Название режима списка приложений ("off" / "bypass" / "only") для строк настроек. */
fun appsModeTitle(mode: String): String = when (mode) {
    "off" -> tr("Системные настройки")
    "only" -> tr("VPN только для выбранных")
    else -> tr("Выбранные без VPN")
}

/** Выбор режима списка приложений: радиокнопки с пояснением. Применяется переподключением VPN. */
@Composable
fun AppsModeChooser(vm: MeowsViewModel, mode: String, onPick: (String) -> Unit) {
    val items = listOf(
        Triple("off", tr("Системные настройки"), tr("Список не используется: все приложения работают по общим правилам.")),
        Triple("bypass", tr("Выбранные без VPN"), tr("Выбранные приложения ходят напрямую, остальные — по правилам Meows.")),
        Triple("only", tr("VPN только для выбранных"), tr("Через VPN идут только выбранные приложения, остальные — напрямую. Если никого не выбрать, работает режим «Выбранные без VPN».")),
    )
    Column {
        items.forEach { (key, title, note) ->
            ListItem(
                modifier = Modifier.clickable { if (key != mode) { vm.setStrPref(XKStore.P_APPS_MODE, key, reconnect = true); onPick(key) } },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                leadingContent = { RadioButton(key == mode, onClick = null) },
                headlineContent = { Text(title) },
                supportingContent = { Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            )
        }
        Text(
            tr("Режим применяется при следующем подключении; если VPN включён, он переподключится сам."),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
