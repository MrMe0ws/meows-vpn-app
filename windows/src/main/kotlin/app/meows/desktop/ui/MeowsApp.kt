package app.meows.desktop.ui

import app.meows.desktop.i18n.tr
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import app.meows.desktop.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.meows.desktop.AppModel
import app.meows.desktop.ui.home.AddDialog
import app.meows.desktop.ui.home.HomeScreen
import app.meows.desktop.ui.about.AboutScreen
import app.meows.desktop.ui.logs.LogsScreen
import app.meows.desktop.ui.nav.MeowsRail
import app.meows.desktop.ui.nav.Page
import app.meows.desktop.ui.nav.pageTransition
import app.meows.desktop.ui.settings.SettingsScreen
import app.meows.desktop.ui.stats.StatsScreen

/** Корень: слева рейка разделов, справа — выбранный раздел; снэкбар, диалог добавления подписки и ошибки. */
@Composable
fun MeowsApp(app: AppModel) {
    var page by remember { mutableStateOf(Page.Home) }
    var adding by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(app.toast) { app.toast?.let { snackbar.showSnackbar(it); app.toast = null } }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        Row(Modifier.fillMaxSize().padding(pad)) {
            MeowsRail(page, { page = it }, onAdd = { adding = true }, expanded = app.railExpanded, onToggle = app::toggleRail)
            // Рейка на месте, содержимое сменяется «fade through» (ui/nav/PageTransition.kt)
            AnimatedContent(page, Modifier.weight(1f).fillMaxSize(), transitionSpec = { pageTransition() }, label = "pages") { p ->
                when (p) {
                    Page.Home -> HomeScreen(app, onAdd = { adding = true })
                    // Настройки, статистика, «О программе» — во всю ширину: прокрутка работает и над пустыми полями,
                    // а колонку до 760 dp по центру держит сам экран (ui/components/PageWidth.kt).
                    Page.Settings -> SettingsScreen(app) { page = Page.Home }
                    Page.Stats -> StatsScreen(app)
                    Page.Logs -> Centered { LogsScreen() }
                    Page.About -> AboutScreen(app)
                }
            }
        }
    }
    if (adding) AddDialog(onAdd = { app.addSubscription(it); page = Page.Home }, onDismiss = { adding = false })
    UpdateDialog(app)
    app.error?.let { (title, text) ->
        AlertDialog(
            onDismissRequest = { app.error = null },
            title = { Text(title) }, text = { Text(text) },
            confirmButton = { TextButton(onClick = { app.error = null }) { Text(tr("Понятно")) } },
        )
    }
}

/** «Логи»: колонка до 760 dp по центру (список прокручивается внутри своей карточки). Страницы с прокруткой — `Modifier.pageWidth()`. */
@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { Box(Modifier.widthIn(max = 760.dp).fillMaxSize()) { content() } }
}
