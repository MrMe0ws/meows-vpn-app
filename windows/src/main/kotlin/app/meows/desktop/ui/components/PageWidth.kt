package app.meows.desktop.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier

/**
 * Ширина страниц-списков (настройки, статистика, «О программе»): во всё окно, как на главной, — растягиваются вместе с окном.
 * Отступ от краёв (16 dp) задаёт сама страница. Ставить ПОСЛЕ `verticalScroll(...)` и у `TopAppBar` — так все страницы одинаковые.
 * Раньше здесь была колонка до 760 dp по центру; на широком окне по бокам оставались пустые поля.
 */
fun Modifier.pageWidth(): Modifier = this.fillMaxWidth()
