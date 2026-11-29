package app.meows.vpn.ui.settings.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meows.vpn.i18n.tr
import app.meows.vpn.log.Route
import app.meows.vpn.log.TrafficLine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Строка вкладки «Трафик»: время · протокол · домен (IP мелко под ним) · значок пути. */
@Composable
fun TrafficRow(t: TrafficLine) {
    val mono = FontFamily.Monospace
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(t.time)), fontFamily = mono, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(t.proto, fontFamily = mono, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.weight(1f)) {
            Text(t.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            t.ip?.let { Text(it, fontFamily = mono, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        RouteBadge(t.route)
    }
}

/** Напрямую — нейтральный, через VPN — акцентный (primary), заблокировано — цвет ошибки. */
@Composable
private fun RouteBadge(r: Route) {
    val c = MaterialTheme.colorScheme
    val (bg, fg) = when (r) {
        Route.Direct -> c.surfaceContainerHighest to c.onSurfaceVariant
        Route.Vpn -> c.primaryContainer to c.onPrimaryContainer
        Route.Block -> c.errorContainer to c.onErrorContainer
    }
    Surface(shape = MaterialTheme.shapes.small, color = bg, contentColor = fg) {
        Text(tr(TrafficLine.routeTitle(r)), Modifier.widthIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
    }
}
