package app.meows.desktop.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.meows.desktop.ui.components.Switch
import app.meows.desktop.ui.components.hand

/** Подпись группы в меню режима («Что пускать через VPN», «Маршрутизация»). */
@Composable
fun ModeMenuLabel(text: String) = Text(
    text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
)

/** Пункт-вариант (один из нескольких): выбранный подсвечен фоном и акцентной иконкой. */
@Composable
fun ModeMenuItem(icon: ImageVector, title: String, hint: String, selected: Boolean, onClick: () -> Unit) =
    MenuRow(icon, title, hint, selected, Modifier.selectable(selected, onClick = onClick, role = Role.RadioButton))

/** Пункт с переключателем справа. */
@Composable
fun SwitchMenuItem(icon: ImageVector, title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) =
    MenuRow(icon, title, hint, false, Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange)) {
        Switch(checked, null)
    }

@Composable
private fun MenuRow(
    icon: ImageVector, title: String, hint: String, selected: Boolean, action: Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp).clip(MaterialTheme.shapes.medium)
            .background(if (selected) cs.secondaryContainer else Color.Transparent)
            .then(action).hand().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(if (selected) cs.primary else cs.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, Modifier.size(20.dp), tint = if (selected) cs.onPrimary else cs.onSurfaceVariant) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (selected) cs.onSecondaryContainer else cs.onSurface)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant)
        }
        if (trailing != null) { Spacer(Modifier.width(12.dp)); trailing() }
    }
}
