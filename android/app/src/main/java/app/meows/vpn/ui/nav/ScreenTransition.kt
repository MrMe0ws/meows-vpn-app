package app.meows.vpn.ui.nav

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException

/** Эмфатическая кривая Material 3 (standard decelerate с длинным хвостом). */
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * Переход Главная ⇄ Настройки по оси X (Material «shared axis»): вперёд — новый экран въезжает справа,
 * старый чуть уходит влево и гаснет; назад — зеркально.
 */
fun AnimatedContentTransitionScope<Boolean>.screenTransition(forward: Boolean): ContentTransform {
    val slide = tween<androidx.compose.ui.unit.IntOffset>(450, easing = Emphasized)
    val appear = tween<Float>(300, delayMillis = 60, easing = Emphasized)
    val vanish = tween<Float>(150)
    return if (forward)
        (slideInHorizontally(slide) { it / 4 } + fadeIn(appear)) togetherWith (slideOutHorizontally(slide) { -it / 6 } + fadeOut(vanish))
    else
        (slideInHorizontally(slide) { -it / 6 } + fadeIn(appear)) togetherWith (slideOutHorizontally(slide) { it / 4 } + fadeOut(vanish))
}

/**
 * Системный жест «назад» с предиктивной анимацией (Android 14+): пока палец тянет, [onProgress] получает 0..1;
 * жест отпущен — [onBack], отменён — прогресс плавно возвращается к 0. На старых версиях ведёт себя как обычный BackHandler.
 */
@Composable
fun ScreenBackHandler(enabled: Boolean, onProgress: (Float) -> Unit, onBack: () -> Unit) {
    PredictiveBackHandler(enabled) { events ->
        try {
            events.collect { onProgress(it.progress) }
            onBack()
        } catch (e: CancellationException) {
            onProgress(0f)   // жест отменён — экран возвращается на место
            throw e
        }
    }
}

/** Экран «уменьшается» и сдвигается вслед за жестом назад (прогресс читается в фазе рисовки — без перекомпозиции). */
fun Modifier.predictiveBackLayer(progress: () -> Float): Modifier = graphicsLayer {
    val p = progress()
    if (p > 0f) {
        val s = 1f - 0.1f * p
        scaleX = s; scaleY = s
        translationX = size.width * 0.04f * p
        shape = RoundedCornerShape(28.dp * p)
        clip = true
    }
}
