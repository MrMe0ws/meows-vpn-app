package app.meows.desktop.ui.home

import app.meows.desktop.i18n.tr
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.meows.desktop.ConnState
import app.meows.desktop.ui.components.SmoothImage
import app.meows.desktop.ui.components.hand

/**
 * Кнопка подключения: спящий кот → дуга с мягким неоном по кругу → лапка в цвете темы внутри «дышащего» неонового кольца.
 * Неон — размытая копия кольца/лапки ([glowArc], blur), без радиальной заливки; в светлой теме слабее.
 */
@Composable
fun ConnectButton(state: ConnState, size: Dp, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant
    val plate = MaterialTheme.colorScheme.surfaceContainerHigh
    val halo = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) 0.6f else 0.45f
    val inf = rememberInfiniteTransition(label = "btn")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "spin")
    val pulse by inf.animateFloat(0.96f, 1.03f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "pulse")
    val breathe by inf.animateFloat(0.55f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "breathe")
    val connected = state == ConnState.Connected

    // без clip: свечение выходит за круг кнопки; нажатие ловит отдельный круглый слой сверху
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 7.dp.toPx(); val inset = stroke / 2 + 2.dp.toPx()
            val arc = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val r = arc.width / 2
            when (state) {
                ConnState.Connected -> glowArc(primary.copy(alpha = halo * breathe), center, r, 16.dp.toPx(), 12.dp.toPx())
                ConnState.Connecting -> glowArc(primary.copy(alpha = halo), center, r, 10.dp.toPx(), 6.dp.toPx(), spin, 260f)
                else -> {}
            }
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
            when (state) {
                ConnState.Connected -> drawArc(primary, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
                ConnState.Connecting -> drawArc(primary, spin, 260f, false, Offset(inset, inset), arc, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                else -> {}
            }
        }
        Box(Modifier.fillMaxSize().padding(size * 0.09f).clip(CircleShape).background(plate), contentAlignment = Alignment.Center) {
            Crossfade(state == ConnState.Idle, label = "cat") { sleeping ->
                if (sleeping) Box(Modifier.fillMaxSize()) {
                    // SmoothImage: заранее уменьшенная картинка — иначе на 2K кот и лапка «песочные» (ui/components/SmoothImage.kt)
                    SmoothImage("sleep_cat.png", tr("Кот спит — нажмите, чтобы подключиться"), Modifier.fillMaxSize().padding(size * 0.1f))
                    SleepZzz(size, Modifier.align(Alignment.TopEnd).padding(top = size * 0.12f, end = size * 0.16f))
                }
                else Box(Modifier.fillMaxSize().padding(size * 0.22f).scale(if (connected) pulse else 1f)) {
                    if (connected) SmoothImage(
                        "paw.png", null, Modifier.fillMaxSize().blur(10.dp, BlurredEdgeTreatment.Unbounded),
                        colorFilter = ColorFilter.tint(primary), alpha = 0.6f * breathe,
                    )
                    SmoothImage(
                        "paw.png", tr("Подключение"), Modifier.fillMaxSize(),
                        colorFilter = ColorFilter.tint(primary), alpha = if (connected) 1f else 0.4f + 0.4f * breathe,
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize().clip(CircleShape).clickable(remember { MutableInteractionSource() }, indication = null) { onClick() }.hand())
    }
}
