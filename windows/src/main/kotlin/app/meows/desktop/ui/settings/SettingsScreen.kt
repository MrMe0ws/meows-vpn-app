package app.meows.desktop.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.meows.desktop.AppModel
import app.meows.desktop.ui.settings.pages.AppearancePage
import app.meows.desktop.ui.settings.pages.ConnectionPage
import app.meows.desktop.ui.settings.pages.GuardPage
import app.meows.desktop.ui.settings.pages.LanguagePage
import app.meows.desktop.ui.settings.pages.NetworkPage
import app.meows.desktop.ui.settings.pages.RoutingPage
import app.meows.desktop.ui.settings.pages.SystemPage
import app.meows.desktop.ui.settings.pages.UpdatesPage

/** Ширина области настроек, с которой список и страница стоят рядом (≈ «расширенный» класс окна Material 3). */
private val WIDE = 840.dp
private val LIST_WIDTH = 360.dp

/**
 * Настройки по канону Material 3 «список + детали»: в широком окне слева список разделов, справа открытый раздел;
 * в узком — один столбец: список → раздел (стрелка «назад» возвращает к списку). Подстраницы раздела открываются на месте раздела.
 */
@Composable
fun SettingsScreen(app: AppModel, onBack: () -> Unit) {
    var page by remember { mutableStateOf<SettingsPage?>(null) }   // null: в узком окне — список, в широком — первый раздел
    var sub by remember { mutableStateOf<SettingsSub?>(null) }
    val open: (SettingsPage) -> Unit = { page = it; sub = null }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= WIDE) Row(Modifier.fillMaxSize()) {
            val shown = page ?: SettingsPage.Appearance
            Box(Modifier.width(LIST_WIDTH).fillMaxHeight()) { SettingsList(app, shown, onBack, open) }
            Box(Modifier.weight(1f).fillMaxHeight()) { Detail(app, shown, null, sub) { sub = it } }
        } else {
            val p = page
            if (p == null) SettingsList(app, null, onBack, open)
            else Detail(app, p, { page = null; sub = null }, sub) { sub = it }
        }
    }
}

/** Открытый раздел или его подстраница. [back] — к списку (узкое окно) или null (широкое: список и так рядом). */
@Composable
private fun Detail(app: AppModel, page: SettingsPage, back: (() -> Unit)?, sub: SettingsSub?, setSub: (SettingsSub?) -> Unit) {
    when (sub) {
        SettingsSub.AutoSwitch -> return AutoSwitchScreen(app) { setSub(null) }
        SettingsSub.Profiles -> return ProfilesScreen(app, { setSub(null) }) { setSub(SettingsSub.EditProfile(it)) }
        is SettingsSub.EditProfile -> return ProfileEditScreen(app, sub.id) { setSub(SettingsSub.Profiles) }
        null -> {}
    }
    when (page) {
        SettingsPage.Appearance -> AppearancePage(app, back)
        SettingsPage.Language -> LanguagePage(app, back)
        SettingsPage.Connection -> ConnectionPage(app, back) { setSub(SettingsSub.AutoSwitch) }
        SettingsPage.Guard -> GuardPage(app, back)
        SettingsPage.Routing -> RoutingPage(app, back) { setSub(SettingsSub.Profiles) }
        SettingsPage.Apps -> AppsScreen(app, back)
        SettingsPage.System -> SystemPage(app, back)
        SettingsPage.Updates -> UpdatesPage(app, back)
        SettingsPage.Network -> NetworkPage(app, back)
        SettingsPage.Inbounds -> InboundsScreen(app, back)
    }
}
