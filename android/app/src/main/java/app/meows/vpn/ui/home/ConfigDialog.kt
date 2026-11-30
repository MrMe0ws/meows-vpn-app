package app.meows.vpn.ui.home

import app.meows.vpn.i18n.tr
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meows.vpn.MeowsViewModel
import app.meows.vpn.XKStore

/**
 * JSON-конфигурация сервера (стрелка «›» или долгое нажатие): лист примерно на 88% высоты (сверху остаётся затемнённая главная). Закрывается кнопкой «Назад» в шапке
 * или свайпом вниз. Лист и блок кода — разных тонов, чтобы не сливаться с экраном под ними.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigDialog(vm: MeowsViewModel, st: XKStore, index: Int, onDismiss: () -> Unit) {
    val cfg = remember(index) { st.prettyConfig(index) }
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surfaceContainerHigh,
    ) {
        Column(Modifier.fillMaxHeight(0.88f).navigationBarsPadding()) {   // не на весь экран: сверху виден затемнённый экран приложения
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.ArrowBack, tr("Назад")) }
                Text(
                    st.servers().getOrNull(index)?.title ?: tr("Конфигурация"),
                    style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), maxLines = 1,
                )
                IconButton(onClick = { vm.copy(cfg, "config"); vm.toast = tr("Скопировано") }) { Icon(Icons.Rounded.ContentCopy, tr("Копировать")) }
            }
            // блок кода: и вертикальная, и горизонтальная прокрутка — длинные строки (ключи, SNI) не переносятся
            Surface(
                color = cs.surfaceContainerLowest, shape = RoundedCornerShape(20.dp),
                modifier = Modifier.weight(1f).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Text(
                        cfg, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp,
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    )
                }
            }
        }
    }
}
