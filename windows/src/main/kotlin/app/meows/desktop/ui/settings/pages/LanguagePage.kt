package app.meows.desktop.ui.settings.pages

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.meows.desktop.AppModel
import app.meows.desktop.i18n.Lang
import app.meows.desktop.i18n.tr
import app.meows.desktop.ui.components.SegmentedButton
import app.meows.desktop.ui.settings.Group
import app.meows.desktop.ui.settings.SettingsPageScaffold

/** «Язык»: авто (как в системе), русский, английский. */
@Composable
internal fun LanguagePage(app: AppModel, onBack: (() -> Unit)?) = SettingsPageScaffold(tr("Язык"), onBack) {
    Group(null, tr("«Авто» — как в Windows: русский для русской системы, иначе английский.")) {
        val langs = listOf(tr("Авто"), "Русский", "English")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(16.dp)) {
            langs.forEachIndexed { i, m -> SegmentedButton(selected = Lang.choice == i, onClick = { app.chooseLang(i) }, shape = SegmentedButtonDefaults.itemShape(i, langs.size)) { Text(m) } }
        }
    }
}
