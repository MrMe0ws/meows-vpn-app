package app.meows.desktop.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Картинка из ресурсов, заранее уменьшенная до точного размера в пикселях экрана.
 * Зачем: на Windows Skia рисует крупные PNG (кот 900 px, лапка 512 px) без мип-карт, и при уменьшении в 4–5 раз
 * на мониторах 2K появляются «песок» и зубцы — `filterQuality` этого не лечит. Здесь уменьшение делает Java
 * пошагово (вдвое за шаг, бикубически), результат рисуется 1:1. Кэш — по имени и размеру.
 */
@Composable
fun SmoothImage(name: String, desc: String?, modifier: Modifier = Modifier, colorFilter: ColorFilter? = null, alpha: Float = 1f) {
    BoxWithConstraints(modifier) {
        val w = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
        val h = if (constraints.hasBoundedHeight) constraints.maxHeight else 0
        val bmp = remember(name, w, h) { Smooth.scaled(name, w, h) }
        if (bmp != null) Image(bmp, desc, Modifier.fillMaxSize(), colorFilter = colorFilter, alpha = alpha)
    }
}

private object Smooth {
    private val src = HashMap<String, BufferedImage?>()
    private val cache = HashMap<String, ImageBitmap?>()

    @Synchronized fun scaled(name: String, w: Int, h: Int): ImageBitmap? = cache.getOrPut("$name@${w}x$h") {
        val img = src.getOrPut(name) { runCatching { Smooth::class.java.classLoader.getResourceAsStream(name)?.use(ImageIO::read) }.getOrNull() }
            ?: return@getOrPut null
        if (w <= 0 || h <= 0) return@getOrPut img.toComposeImageBitmap()
        val k = min(w.toDouble() / img.width, h.toDouble() / img.height)   // вписать с сохранением пропорций
        val tw = max(1, (img.width * k).roundToInt()); val th = max(1, (img.height * k).roundToInt())
        downscale(img, tw, th).toComposeImageBitmap()
    }

    private fun downscale(img: BufferedImage, tw: Int, th: Int): BufferedImage {
        var cur = img
        var cw = img.width; var ch = img.height
        if (tw >= cw && th >= ch) return step(cur, tw, th)
        while (cw / 2 >= tw && ch / 2 >= th) { cw /= 2; ch /= 2; cur = step(cur, cw, ch) }
        return step(cur, tw, th)
    }

    private fun step(img: BufferedImage, w: Int, h: Int): BufferedImage {
        val out = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.drawImage(img, 0, 0, w, h, null)
        g.dispose()
        return out
    }
}
