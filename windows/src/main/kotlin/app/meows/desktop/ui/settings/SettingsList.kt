package app.meows.desktop.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.tr
import app.meows.desktop.ui.components.hand
import app.meows.desktop.ui.components.pageWidth

/**
 * Список разделов настроек (левая панель list-detail). [selected] подсвечивается в широком окне;
 * в узком (selected = null) у строк стрелка «перейти».
 */
@Composable
internal fun SettingsList(app: AppModel, selected: SettingsPage?, onBack: () -> Unit, onOpen: (SettingsPage) -> Unit) {
    val scroll = rememberScrollState()
    Scaffold(containerColor = MaterialTheme.colorScheme.surface, topBar = { SettingsTopBar(tr("Настройки"), onBack) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(scroll).pageWidth()) {
            SettingsPage.entries.groupBy { it.section }.forEach { (section, pages) ->
                Group(tr(section)) {
                    pages.forEach { p -> PageRow(p, summary(app, p), p == selected, chevron = selected == null) { onOpen(p) } }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PageRow(page: SettingsPage, sub: String, selected: Boolean, chevron: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    ListItem(
        modifier = Modifier.clickable(onClick = onClick).hand(),
        colors = ListItemDefaults.colors(containerColor = if (selected) c.secondaryContainer else Color.Transparent),
        leadingContent = {
            Box(Modifier.size(40.dp).background(if (selected) c.primary else c.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(page.icon, null, Modifier.size(22.dp), tint = if (selected) c.onPrimary else c.onSecondaryContainer)
            }
        },
        headlineContent = { Text(tr(page.title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingContent = if (chevron) ({ Icon(Icons.Rounded.ChevronRight, null, tint = c.onSurfaceVariant) }) else null,
    )
}
