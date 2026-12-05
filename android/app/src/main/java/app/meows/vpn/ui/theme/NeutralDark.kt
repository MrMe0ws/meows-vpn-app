package app.meows.vpn.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.materialkolor.hct.Hct
import com.materialkolor.ktx.toColor
import com.materialkolor.ktx.toHct

/**
 * Тёмная тема по умолчанию: фон и карточки почти нейтральные (тёмно-серые с едва заметным оттенком палитры),
 * а цвет палитры — только в акцентах: кольцо, выбранные пункты, тональные кнопки, переключатели.
 * Так палитры отличаются друг от друга акцентом, а не заливкой всего окна. Старый вид — [tintedDark] (настройка «Фон в цвет палитры»). Копия Windows-версии (ui/theme/NeutralDark.kt) — правятся вместе.
 */
fun ColorScheme.neutralDark(seed: Color): ColorScheme {
    val hct = seed.toHct()
    val hue = hct.hue
    val colorful = hct.chroma > 16.0   // «Серая», «Монохром» и т. п. — без цветных контейнеров
    fun n(tone: Double, chroma: Double = 3.0) = Hct.from(hue, if (colorful) chroma else minOf(chroma, hct.chroma), tone).toColor()
    fun a(tone: Double, chroma: Double) = Hct.from(hue, minOf(chroma, hct.chroma), tone).toColor()
    val base = copy(
        background = n(6.0), surface = n(6.0), surfaceDim = n(4.0),
        surfaceContainerLowest = n(4.0), surfaceContainerLow = n(9.0), surfaceContainer = n(11.0),
        surfaceContainerHigh = n(15.0), surfaceContainerHighest = n(19.0),
        onBackground = n(91.0, 4.0), onSurface = n(91.0, 4.0), onSurfaceVariant = n(68.0, 6.0),
        outline = n(50.0, 6.0), outlineVariant = n(28.0, 6.0),
    )
    if (!colorful) return base
    // контейнеры акцентов — глубокий цвет палитры на тёмном фоне: выбранный сервер, индикатор меню, тональные кнопки
    val container = a(25.0, 34.0)
    val onContainer = a(88.0, 44.0)
    return base.copy(
        primaryContainer = container, onPrimaryContainer = onContainer,
        secondaryContainer = container, onSecondaryContainer = onContainer,
    )
}
