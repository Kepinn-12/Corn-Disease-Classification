package id.kkn.corndisease.shared.presentation

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val CanopyInk = Color(0xFF18332F)
internal val DeepCanopy = Color(0xFF122D29)
internal val HarvestAmber = Color(0xFFE7B657)
internal val RicePaper = Color(0xFFF7F4EB)
internal val MistSage = Color(0xFFA6BAB0)
internal val ClayAlert = Color(0xFFA34B35)
internal val MutedText = Color(0xFF53655E)
internal val DividerColor = Color(0xFFDEDFD4)
internal val Gutter = 20.dp
internal val ReadingWidth = 600.dp

private val colors = lightColorScheme(
    primary = CanopyInk, onPrimary = RicePaper,
    primaryContainer = HarvestAmber, onPrimaryContainer = DeepCanopy,
    secondary = MutedText, secondaryContainer = MistSage, onSecondaryContainer = DeepCanopy,
    background = RicePaper, onBackground = CanopyInk,
    surface = RicePaper, onSurface = CanopyInk, surfaceTint = RicePaper,
    surfaceVariant = MistSage, onSurfaceVariant = MutedText,
    outline = MutedText, outlineVariant = DividerColor,
    error = ClayAlert, onError = RicePaper
)

private fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = FontFamily.SansSerif, fontSize = size.sp,
        lineHeight = line.sp, fontWeight = weight, letterSpacing = if (size >= 26) (-0.6).sp else 0.sp)

private val typography = Typography(
    displaySmall = type(36, 41, FontWeight.SemiBold),
    headlineLarge = type(32, 38, FontWeight.Bold),
    headlineMedium = type(27, 33, FontWeight.Bold),
    titleLarge = type(21, 27, FontWeight.SemiBold),
    titleMedium = type(18, 25, FontWeight.SemiBold),
    bodyLarge = type(17, 25),
    bodyMedium = type(16, 23),
    bodySmall = type(14, 21),
    labelLarge = type(17, 23, FontWeight.SemiBold),
    labelMedium = type(14, 20, FontWeight.Medium),
    labelSmall = type(14, 20, FontWeight.Medium)
)

@Composable
internal fun CanopyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = colors, typography = typography,
        shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp), extraLarge = RoundedCornerShape(28.dp)),
        content = content
    )
}
