package com.zevra.planner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zevra.planner.R
import com.zevra.planner.data.Appearance
import com.zevra.planner.data.ThemeMode
import com.zevra.planner.model.Accent

val Ink = Color(0xFF1D1D1F)
private val Paper = Color(0xFFF5F5F7)

/**
 * One soft event colour. [cover] fills the cover with [onCover] text on top; [petalLight] and [petalDark]
 * draw the flower a shade either side of it; [mark] is for ticks and progress on a normal page.
 */
data class AccentColors(
    val cover: Color, val petalLight: Color, val petalDark: Color, val mark: Color, val tint: Color, val onCover: Color,
)

@Composable
fun Accent.colors(): AccentColors {
    val dark = LocalDark.current
    fun of(light: List<Long>, night: List<Long>): AccentColors {
        val c = (if (dark) night else light).map { Color(it) }
        return AccentColors(c[0], c[1], c[2], c[3], c[4], if (dark) Paper else Ink)
    }
    return when (this) {
        Accent.MARIGOLD -> of(listOf(0xFFF6EBD3, 0xFFFBF4E4, 0xFFEEDDB8, 0xFF9A7B3F, 0xFFFAF4E6), listOf(0xFF3A3222, 0xFF484030, 0xFF2E281B, 0xFFD9BE85, 0xFF2C2822))
        Accent.ROSE -> of(listOf(0xFFF5E1E1, 0xFFFBEFEF, 0xFFEBCDCE, 0xFFA8696E, 0xFFFAF0F0), listOf(0xFF3B2A2C, 0xFF4A383A, 0xFF2F2123, 0xFFDDA6AA, 0xFF2C2526))
        Accent.PEACOCK -> of(listOf(0xFFDCEAEC, 0xFFECF4F5, 0xFFC6DCDF, 0xFF55828A, 0xFFEFF6F7), listOf(0xFF233437, 0xFF314447, 0xFF1B292B, 0xFF98C3CA, 0xFF22292B))
        Accent.LEAF -> of(listOf(0xFFE1EADF, 0xFFEFF4EE, 0xFFCDDCCA, 0xFF64825F, 0xFFF1F6F0), listOf(0xFF283427, 0xFF364435, 0xFF1F291E, 0xFFA8C6A3, 0xFF242A24))
        Accent.INDIGO -> of(listOf(0xFFE1E6F3, 0xFFEFF2F9, 0xFFCDD5EA, 0xFF66769F, 0xFFF1F4FA), listOf(0xFF292F3F, 0xFF383F51, 0xFF202532, 0xFFAAB8DD, 0xFF25272E))
        Accent.PLUM -> of(listOf(0xFFEBE2F0, 0xFFF5F0F8, 0xFFDCCDE4, 0xFF8A6F98, 0xFFF7F2F9), listOf(0xFF342B39, 0xFF43394A, 0xFF29222D, 0xFFC9AED6, 0xFF29252B))
    }
}

val LocalDark = staticCompositionLocalOf { false }

/** Meaning colours. Always shown with a word or an icon, never alone. */
data class StatusColors(val success: Color, val warning: Color, val error: Color, val info: Color)

val status: StatusColors
    @Composable get() = if (LocalDark.current) {
        StatusColors(Color(0xFF9CCBA4), Color(0xFFE0BE82), Color(0xFFE8A39B), Color(0xFFA6BCE6))
    } else {
        StatusColors(Color(0xFF3F7A4C), Color(0xFF8C6420), Color(0xFFB0483E), Color(0xFF4A66A0))
    }

/** Five chart colours checked for colour blindness in both themes, then grey for "Other". Never reorder. */
val chartColors: List<Color>
    @Composable get() = if (LocalDark.current) {
        listOf(Color(0xFF6F93D2), Color(0xFFB98530), Color(0xFF8A6AC6), Color(0xFF4AAE8A), Color(0xFFB8577A), Color(0xFF8E8E94))
    } else {
        listOf(Color(0xFF4F78BE), Color(0xFFD59B3A), Color(0xFF7A55A8), Color(0xFF4BA886), Color(0xFFA9476A), Color(0xFF8A8A90))
    }

val type: Typography @Composable get() = MaterialTheme.typography
val scheme: ColorScheme @Composable get() = MaterialTheme.colorScheme
val corners: Shapes @Composable get() = MaterialTheme.shapes

private val body = FontFamily(
    Font(R.font.figtree_400, FontWeight.Normal), Font(R.font.figtree_500, FontWeight.Medium),
    Font(R.font.figtree_600, FontWeight.SemiBold), Font(R.font.figtree_700, FontWeight.Bold),
)

private fun head(size: Int, line: Int, weight: FontWeight = FontWeight.SemiBold) =
    TextStyle(fontFamily = body, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = (-0.02 * size).sp)

private fun text(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = body, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private val typeScale = Typography(
    displaySmall = head(34, 40, FontWeight.Bold), headlineLarge = head(32, 38, FontWeight.Bold),
    headlineMedium = head(28, 34, FontWeight.SemiBold), headlineSmall = head(24, 30),
    titleLarge = head(20, 26), titleMedium = text(16, 22, FontWeight.SemiBold), titleSmall = text(14, 20, FontWeight.SemiBold),
    bodyLarge = text(16, 24), bodyMedium = text(14, 20), bodySmall = text(13, 18),
    labelLarge = text(15, 20, FontWeight.SemiBold), labelMedium = text(13, 16, FontWeight.Medium), labelSmall = text(12, 16, FontWeight.Medium),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp), extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ZevraTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val dark = when (appearance.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalDark provides dark) {
        val accent = appearance.accent.colors()
        val colorScheme = if (dark) {
            darkColorScheme(
                primary = Paper, onPrimary = Ink,
                primaryContainer = accent.tint, onPrimaryContainer = Paper,
                secondary = accent.mark, onSecondary = Ink,
                secondaryContainer = accent.cover, onSecondaryContainer = Paper,
                tertiary = accent.mark, onTertiary = Ink,
                background = Color(0xFF121213), onBackground = Paper,
                surface = Color(0xFF121213), onSurface = Paper,
                surfaceVariant = Color(0xFF2C2C2E), onSurfaceVariant = Color(0xFFAEAEB4),
                surfaceContainerLowest = Color(0xFF1C1C1E), surfaceContainerLow = Color(0xFF1C1C1E),
                surfaceContainer = Color(0xFF222224), surfaceContainerHigh = Color(0xFF2C2C2E), surfaceContainerHighest = Color(0xFF3A3A3C),
                outline = Color(0xFF7C7C82), outlineVariant = Color(0xFF323235),
                error = Color(0xFFE8A39B), onError = Ink,
            )
        } else {
            lightColorScheme(
                primary = Ink, onPrimary = Color.White,
                primaryContainer = accent.tint, onPrimaryContainer = Ink,
                secondary = accent.mark, onSecondary = Color.White,
                secondaryContainer = accent.cover, onSecondaryContainer = Ink,
                tertiary = accent.mark, onTertiary = Color.White,
                background = Color.White, onBackground = Ink,
                surface = Color.White, onSurface = Ink,
                surfaceVariant = Paper, onSurfaceVariant = Color(0xFF6A6A70),
                surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
                surfaceContainer = Paper, surfaceContainerHigh = Color(0xFFEFEFF1), surfaceContainerHighest = Color(0xFFE6E6E9),
                outline = Color(0xFF8A8A90), outlineVariant = Color(0xFFE6E6E9),
                error = Color(0xFFB0483E), onError = Color.White,
            )
        }
        MaterialTheme(colorScheme = colorScheme, typography = typeScale, shapes = shapes, content = content)
    }
}
