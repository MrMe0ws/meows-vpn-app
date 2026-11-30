package app.meows.desktop.ui.home

import app.meows.desktop.i18n.tr
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meows.desktop.data.ServerParser
import app.meows.desktop.ui.components.TextButton

/** JSON-конфигурация сервера (стрелка «›» в строке). Только для обычных подписок: у скрытых (зашифрованных) стрелки нет. */
@Composable
fun ConfigDialog(body: String, index: Int, title: String?, onDismiss: () -> Unit) {
    val cfg = remember(body, index) { runCatching { ServerParser.configs(body).getJSONObject(index).toString(2).replace("\\/", "/") }.getOrDefault("{}") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title ?: tr("Конфигурация")) },
        text = {
            Column(Modifier.height(360.dp).verticalScroll(rememberScrollState())) {
                Text(cfg, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 14.sp, modifier = Modifier.horizontalScroll(rememberScrollState()))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Закрыть")) } },
        dismissButton = { TextButton(onClick = { copyText(cfg) }) { Text(tr("Копировать")) } },
    )
}
