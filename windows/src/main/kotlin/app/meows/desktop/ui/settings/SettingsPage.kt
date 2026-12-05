package app.meows.desktop.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Разделы настроек (список слева / первый экран в узком окне). Тексты — русские ключи, переводятся `tr` при показе
 * (в enum `tr` вызывать нельзя — значение застынет на старте). Сводки под заголовками — `SettingsSummary.kt`.
 */
internal enum class SettingsPage(val section: String, val title: String, val icon: ImageVector) {
    Appearance("Внешний вид", "Оформление", Icons.Rounded.Palette),
    Language("Внешний вид", "Язык", Icons.Rounded.Translate),
    Connection("Подключение", "Запуск и переключение", Icons.Rounded.PowerSettingsNew),
    Guard("Подключение", "Защита от обрыва", Icons.Rounded.Shield),
    Routing("Трафик", "Маршрутизация", Icons.Rounded.Route),
    Apps("Трафик", "Прокси для приложений", Icons.Rounded.Apps),
    System("Приложение", "Система", Icons.Rounded.DesktopWindows),
    Updates("Приложение", "Обновления", Icons.Rounded.SystemUpdate),
    Network("Для опытных", "Соединение", Icons.Rounded.SettingsEthernet),
    Inbounds("Для опытных", "Локальный прокси (Inbounds)", Icons.Rounded.Lan),
}

/** Глубже страницы раздела: автопереключение (из «Запуск и переключение»), профили и редактор профиля (из «Маршрутизация»). */
internal sealed interface SettingsSub {
    data object AutoSwitch : SettingsSub
    data object Profiles : SettingsSub
    data class EditProfile(val id: String) : SettingsSub
}
