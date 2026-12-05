package app.meows.desktop.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.dp
import app.meows.desktop.ui.components.Switch
import app.meows.desktop.ui.components.hand

/**
 * Группа настроек, как в системных настройках Android: каждый пункт — своя плитка, между плитками крошечный зазор.
 * Внешние углы группы крупные, внутренние — мелкие. Плиткой становится каждый верхний элемент [content].
 */
@Composable
internal fun Group(title: String?, footer: String? = null, content: @Composable () -> Unit) {
    val tile = MaterialTheme.colorScheme.surfaceContainer
    Column(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp)) {
        if (title != null) Text(title.uppercase(), Modifier.padding(start = 12.dp, bottom = 8.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        val tiles = remember { ArrayList<Rect>() }
        Layout(
            content,
            Modifier.fillMaxWidth().drawBehind {
                tiles.forEachIndexed { i, r ->
                    val t = CornerRadius((if (i == 0) TILE_OUTER else TILE_INNER).toPx())
                    val b = CornerRadius((if (i == tiles.lastIndex) TILE_OUTER else TILE_INNER).toPx())
                    drawPath(Path().apply { addRoundRect(RoundRect(r, t, t, b, b)) }, tile)
                }
            },
        ) { measurables, constraints ->
            val gap = TILE_GAP.roundToPx()
            val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
            val shown = placeables.filter { it.height > 0 }   // пустые узлы (например, диалоги) плитками не считаем
            val height = shown.sumOf { it.height } + gap * (shown.size - 1).coerceAtLeast(0)
            layout(constraints.maxWidth, height) {
                tiles.clear()
                var y = 0
                placeables.forEach { p ->
                    if (p.height == 0) { p.place(0, y); return@forEach }
                    val i = tiles.size
                    val top = if (i == 0) TILE_OUTER else TILE_INNER
                    val bottom = if (i == shown.lastIndex) TILE_OUTER else TILE_INNER
                    val shape = RoundedCornerShape(top, top, bottom, bottom)
                    tiles.add(Rect(0f, y.toFloat(), constraints.maxWidth.toFloat(), (y + p.height).toFloat()))
                    p.placeWithLayer(0, y) { this.shape = shape; clip = true }
                    y += p.height + gap
                }
            }
        }
        if (footer != null) Text(footer, Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val TILE_OUTER = 28.dp
private val TILE_INNER = 4.dp
private val TILE_GAP = 2.dp

@Composable
internal fun SwitchRow(title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) = SwitchRow(title, sub, checked, true, onChange)

@Composable
internal fun SwitchRow(title: String, sub: String?, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) = ListItem(
    modifier = if (enabled) Modifier.clickable { onChange(!checked) }.hand() else Modifier.alpha(0.5f), colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    headlineContent = { Text(title) }, supportingContent = sub?.let { { Text(it) } }, trailingContent = { Switch(checked, onChange, enabled = enabled) },
)
