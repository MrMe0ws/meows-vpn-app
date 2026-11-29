package app.meows.vpn.ui.settings.pages

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meows.vpn.MeowsViewModel
import app.meows.vpn.XKStore
import app.meows.vpn.i18n.tr
import app.meows.vpn.log.AppLog
import app.meows.vpn.log.TrafficLine
import app.meows.vpn.log.TrafficLog

private const val TRAFFIC = "TRAFFIC"
private fun filters() = listOf(tr("Всё") to null, tr("Трафик") to TRAFFIC, "VPN" to "VPN", tr("Ядро") to "CORE", tr("Подписка") to "SUB")

/** «Для опытных → Логи»: события VPN, вывод ядра и обновление подписки. Ссылка подписки в журнал не попадает. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsPage(vm: MeowsViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val rev by AppLog.revision.collectAsState()
    val trev by TrafficLog.revision.collectAsState()
    var tag by remember { mutableStateOf<String?>(null) }
    var showLocal by remember { mutableStateOf(false) }
    val traffic = tag == TRAFFIC
    val events = remember(rev, tag) { if (traffic) emptyList() else AppLog.snapshot().filter { tag == null || it.tag == tag } }
    val conns = remember(trev, tag, showLocal) { if (traffic) TrafficLog.snapshot().filter { showLocal || !it.local } else emptyList() }
    val count = if (traffic) conns.size else events.size
    val list = rememberLazyListState()
    // новые строки внизу; если пользователь листает вверх (не в конце списка) — прокрутку не трогаем
    LaunchedEffect(count, tag) {
        val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        if (count > 0 && last >= count - 3) list.scrollToItem(count - 1)
    }
    // копируется и отправляется то, что показано фильтром (для «Трафика» — видимый список соединений)
    val text = { if (traffic) conns.joinToString("\n") { TrafficLine.format(it) } else events.joinToString("\n") { AppLog.format(it) } }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(tr("Логи")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Назад")) } },
                actions = {
                    IconButton(onClick = { copyLogs(ctx, text()); vm.toast = tr("Логи скопированы") }, enabled = count > 0) { Icon(Icons.Rounded.ContentCopy, tr("Скопировать")) }
                    IconButton(onClick = { shareLogs(ctx, text()) }, enabled = count > 0) { Icon(Icons.Rounded.Share, tr("Поделиться")) }
                    IconButton(onClick = AppLog::clear, enabled = count > 0) { Icon(Icons.Rounded.DeleteSweep, tr("Очистить")) }
                },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters().forEach { (title, t) -> FilterChip(selected = tag == t, onClick = { tag = t }, label = { Text(title) }) }
            }
            if (traffic) FilterChip(selected = showLocal, onClick = { showLocal = !showLocal }, label = { Text(tr("Локальная сеть")) }, modifier = Modifier.padding(top = 8.dp))
            Surface(Modifier.fillMaxSize().padding(top = 12.dp, bottom = 16.dp), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                if (count == 0) {
                    val off = !vm.flag(XKStore.P_TRAFFIC, true)
                    Text(
                        when {
                            !traffic -> tr("Пока пусто. Здесь появятся события подключения, подписки и ядра.")
                            off -> tr("Журнал трафика выключен. Включите его в «Для опытных → Журнал трафика».")
                            else -> tr("Пока пусто. Подключитесь к VPN — здесь появятся соединения приложений.")
                        },
                        Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else SelectionContainer {
                    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(12.dp)) {
                        if (traffic) items(conns) { TrafficRow(it) }
                        else items(events) { l ->
                            Text(AppLog.format(l), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

private fun copyLogs(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("meows-logs", text))
}

private fun shareLogs(ctx: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    runCatching { ctx.startActivity(Intent.createChooser(send, tr("Поделиться")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
