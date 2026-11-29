package app.meows.desktop.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.meows.desktop.i18n.tr
import app.meows.desktop.i18n.trf
import app.meows.desktop.system.RunningProcesses
import app.meows.desktop.ui.components.TextButton
import app.meows.desktop.ui.components.hand

/** Выбор программ: список запущенных сейчас (с поиском) и ручной ввод имени. Нажатие добавляет или убирает программу. */
@Composable
internal fun AppsPickerDialog(selected: List<String>, onToggle: (String) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val running = remember { RunningProcesses.exeNames() }
    val q = query.trim()
    val shown = running.filter { q.isEmpty() || it.contains(q, ignoreCase = true) }
    val typed = if (q.isEmpty()) "" else if (q.contains('.')) q else "$q.exe"
    val canAddTyped = typed.isNotEmpty() && running.none { it.equals(typed, ignoreCase = true) } && selected.none { it.equals(typed, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Добавить программу")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(tr("Поиск или имя программы")) }, placeholder = { Text("chrome.exe") },
                )
                Column(Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    if (canAddTyped) PickerRow(trf("Добавить «%s»", typed), null, false, true) { onToggle(typed); query = "" }
                    shown.forEach { name -> PickerRow(name, null, selected.any { it.equals(name, true) }, false) { onToggle(name) } }
                    if (shown.isEmpty() && !canAddTyped) Text(tr("Запущенных программ не найдено"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(tr("Показаны программы, которые запущены сейчас. Если нужной нет, запустите её или введите имя вручную."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Готово")) } },
    )
}

@Composable
private fun PickerRow(title: String, sub: String?, checked: Boolean, isAdd: Boolean, onClick: () -> Unit) = ListItem(
    modifier = Modifier.clickable(onClick = onClick).hand(), colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    leadingContent = if (isAdd) { { Icon(Icons.Rounded.Add, null) } } else null,
    headlineContent = { Text(title) }, supportingContent = sub?.let { { Text(it) } },
    trailingContent = if (checked) { { Icon(Icons.Rounded.Check, tr("Выбрано"), tint = MaterialTheme.colorScheme.primary) } } else null,
)
