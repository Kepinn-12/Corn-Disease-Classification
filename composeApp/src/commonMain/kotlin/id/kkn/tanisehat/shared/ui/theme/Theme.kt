package id.kkn.tanisehat.shared.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.kkn.tanisehat.shared.*
import kotlin.math.roundToInt

internal val Forest = Color(0xFF103F35)
internal val Green = Color(0xFF287A5B)
internal val Cream = Color(0xFFFAFBF7)
internal val Leaf = Color(0xFFA8DFC0)
internal val Ink = Color(0xFF172E27)
internal val Quiet = Color(0xFF435E53)
internal val Stroke = Color(0xFFB3CFC0)
internal val Gold = Color(0xFFE9AD45)
internal val Warning = Color(0xFF795311)
internal val DiseaseScore.percent: Int get() = (probability * 100).roundToInt()
internal const val UNCERTAIN_RESULT_TITLE = "Hasil Belum Meyakinkan"
internal const val OBJECT_WARNING = "Kesesuaian objek pada foto belum dapat dipastikan."
internal val Amber = Color(0xFFFFF2D8)
internal val Trouble = Color(0xFFB74438)
internal val Mist = Color(0xFFEEF6F1)
internal val Gutter = 20.dp
internal val Curve = RoundedCornerShape(24.dp)
internal val type = Typography(
    headlineMedium = TextStyle(fontSize = 30.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 25.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 21.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
)
internal val colors = lightColorScheme(
    primary = Forest, onPrimary = Color.White,
    primaryContainer = Leaf, onPrimaryContainer = Ink,
    secondary = Green, secondaryContainer = Leaf,
    background = Cream, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = Color(0xFFEEF6F1), onSurfaceVariant = Quiet,
    outline = Stroke, error = Trouble,
)
