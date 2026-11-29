package app.meows.desktop.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Ширина колонки страниц-списков (настройки, статистика, «О программе»). */
val PageMaxWidth = 760.dp

/**
 * Содержимое страницы — колонка до [PageMaxWidth] по центру. Ставить ПОСЛЕ `verticalScroll(...)`:
 * тогда прокручивается вся ширина окна (колесо работает и над пустыми полями слева/справа), а сужается только содержимое.
 * Тот же модификатор у `TopAppBar` держит заголовок над колонкой.
 */
fun Modifier.pageWidth(): Modifier = this.wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = PageMaxWidth).fillMaxWidth()
