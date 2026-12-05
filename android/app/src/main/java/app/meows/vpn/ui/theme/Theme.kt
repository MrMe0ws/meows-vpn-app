package app.meows.vpn.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.materialkolor.rememberDynamicColorScheme

private val MeowsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private fun meowsTypography(): Typography {
    val d = Typography()
    return d.copy(
        headlineLarge = d.headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = d.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = d.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = d.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = d.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

private fun ColorScheme.amoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0B),
    surfaceContainer = Color(0xFF121212),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF222222),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MeowsTheme(
    themeMode: Int,       // 0 авто, 1 светлая, 2 тёмная
    palette: Int,
    dynamic: Boolean,     // цвета из обоев (Android 12+)
    amoled: Boolean,
    tintedBg: Boolean,    // тёмная: фон в цвет палитры (старый вид); по умолчанию нейтральный фон — neutralDark
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val ctx = LocalContext.current
    val idx = palette.coerceIn(0, Palettes.seeds.lastIndex)
    val kolor = rememberDynamicColorScheme(seedColor = Palettes.seeds[idx], isDark = dark, style = Palettes.styles[idx])
    var scheme = if (dynamic && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else kolor
    val useDynamic = dynamic && Build.VERSION.SDK_INT >= 31
    scheme = when {
        !dark || useDynamic -> scheme.separateLayers(dark)
        !tintedBg -> scheme.neutralDark(Palettes.seeds[idx])
        idx == INDIGO_PALETTE -> scheme.indigoDark()
        else -> scheme.tintedDark(Palettes.seeds[idx], Palettes.darkTint[idx])
    }
    if (dark && amoled) scheme = scheme.amoled()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val w = (view.context as? Activity)?.window ?: return@SideEffect
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = !dark
            c.isAppearanceLightNavigationBars = !dark
        }
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = meowsTypography(),
        shapes = MeowsShapes,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
