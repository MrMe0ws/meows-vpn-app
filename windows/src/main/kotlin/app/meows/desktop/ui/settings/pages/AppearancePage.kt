package app.meows.desktop.ui.settings.pages

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.tr
import app.meows.desktop.ui.components.SegmentedButton
import app.meows.desktop.ui.components.hand
import app.meows.desktop.ui.settings.Group
import app.meows.desktop.ui.settings.SettingsPageScaffold
import app.meows.desktop.ui.settings.SwitchRow
import app.meows.desktop.ui.theme.Palettes

/** «Оформление»: светлая/тёмная, палитра, фон в цвет палитры и чёрный фон (для тёмной). */
@Composable
internal fun AppearancePage(app: AppModel, onBack: (() -> Unit)?) = SettingsPageScaffold(tr("Оформление"), onBack) {
    Group(tr("Тема")) {
        val modes = listOf(tr("Авто"), tr("Светлая"), tr("Тёмная"))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(16.dp)) {
            modes.forEachIndexed { i, m -> SegmentedButton(selected = app.themeMode == i, onClick = { app.setTheme(i) }, shape = SegmentedButtonDefaults.itemShape(i, modes.size)) { Text(m) } }
        }
    }
    Group(tr("Цвет"), tr("«Серая» и «Монохром» — спокойные палитры без яркого цвета.")) {
        Column(Modifier.padding(16.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Palettes.seeds.forEachIndexed { i, c -> Swatch(c, app.palette == i) { app.choosePalette(i) } }
            }
            Spacer(Modifier.height(8.dp))
            Text(Palettes.names[app.palette.coerceIn(0, Palettes.names.lastIndex)], style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Group(tr("Тёмная тема")) {
        SwitchRow(
            tr("Фон в цвет палитры"), tr("Выключено — тёмный нейтральный фон, цвет палитры только у кнопок и акцентов"),
            app.tintedBg, app::chooseTintedBg,
        )
        SwitchRow(tr("Чёрный фон (AMOLED)"), null, app.amoled, app::chooseAmoled)
    }
}

@Composable
private fun Swatch(color: Color, selected: Boolean, onClick: () -> Unit) = Surface(
    onClick = onClick, shape = CircleShape, color = color, modifier = Modifier.size(44.dp).hand(),
    border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
) { Box(contentAlignment = Alignment.Center) { if (selected) Icon(Icons.Rounded.Check, tr("Выбрано"), tint = Color.Black.copy(alpha = 0.75f)) } }
