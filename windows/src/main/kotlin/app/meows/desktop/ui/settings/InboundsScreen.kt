package app.meows.desktop.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.tr
import app.meows.desktop.i18n.trf
import app.meows.desktop.ui.components.Button
import app.meows.desktop.ui.components.IconButton
import app.meows.desktop.ui.components.OutlinedButton
import app.meows.desktop.ui.components.pageWidth
import app.meows.desktop.vpn.PortCheck

/** «Локальный прокси (Inbounds)»: порты SOCKS5 и HTTP на 127.0.0.1 для режима «Системный прокси». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboundsScreen(app: AppModel, onBack: () -> Unit) {
    val ib = app.inbounds
    var socks by remember { mutableStateOf(ib.socks.toString()) }
    var http by remember { mutableStateOf(ib.http.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { TopAppBar(modifier = Modifier.pageWidth(), title = { Text(tr("Локальный прокси (Inbounds)")) }, navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Назад")) } }) },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).pageWidth()) {
            Group(
                tr("Порты"),
                tr("Порты используются только в режиме «Системный прокси». Смените их, если порт уже занят другой программой (например, другим VPN-клиентом). Программам, которым нужна ручная настройка прокси, укажите адрес 127.0.0.1 и порт отсюда. Прокси слушает только этот компьютер. При смене порта соединение переподключится."),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PortField(tr("Порт SOCKS5"), socks) { socks = it; error = null }
                    PortField(tr("Порт HTTP"), http) { http = it; error = null }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            error = when (ib.save(socks, http)) {
                                PortCheck.Ok -> null
                                PortCheck.Bad -> tr("Порт — целое число от 1024 до 65535.")
                                PortCheck.Same -> tr("Порты SOCKS5 и HTTP должны различаться.")
                            }
                        }) { Text(tr("Сохранить")) }
                        OutlinedButton(onClick = { ib.reset(); socks = ib.socks.toString(); http = ib.http.toString(); error = null }) { Text(tr("Сбросить")) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortField(label: String, value: String, onChange: (String) -> Unit) =
    OutlinedTextField(value, { onChange(it.filter(Char::isDigit).take(5)) }, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true)

/** Подпись для строки в «Для опытных». */
internal fun inboundsSummary(app: AppModel): String = trf("SOCKS %d · HTTP %d", app.inbounds.socks, app.inbounds.http)
