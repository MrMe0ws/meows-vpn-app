package app.meows.desktop.ui.nav

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.ui.unit.IntOffset

private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * Смена раздела справа от рейки — «fade through» (Material 3): старая страница быстро гаснет,
 * новая появляется чуть позже и слегка поднимается снизу. Рейка не двигается.
 */
fun pageTransition(): ContentTransform = ContentTransform(
    targetContentEnter = fadeIn(tween(220, delayMillis = 90, easing = Emphasized)) +
        slideInVertically(tween<IntOffset>(320, delayMillis = 60, easing = Emphasized)) { it / 24 },
    initialContentExit = fadeOut(tween(90)),
    sizeTransform = SizeTransform(clip = false),
)
