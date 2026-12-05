package app.meows.desktop.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.MaskFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.PaintStrokeCap

/**
 * Мягкий неон: размытая (гауссом Skia) дуга под чётким кольцом кнопки подключения.
 * [width] — толщина дуги, [sigma] — радиус размытия, оба в пикселях; углы — как у drawArc (0° — справа, по часовой).
 * Свечение выходит за кнопку — родитель не должен её обрезать.
 */
internal fun DrawScope.glowArc(color: Color, center: Offset, radius: Float, width: Float, sigma: Float, start: Float = 0f, sweep: Float = 360f) {
    val p = Paint().apply {
        this.color = color.toArgb()
        mode = PaintMode.STROKE
        strokeWidth = width
        strokeCap = PaintStrokeCap.ROUND
        isAntiAlias = true
        maskFilter = MaskFilter.makeBlur(FilterBlurMode.NORMAL, sigma)
    }
    try {
        drawIntoCanvas { it.nativeCanvas.drawArc(center.x - radius, center.y - radius, center.x + radius, center.y + radius, start, sweep, false, p) }
    } finally {
        p.close()
    }
}
