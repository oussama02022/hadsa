package app.hadsa.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * هوية بصرية «ليل الألغاز»: خلفية نيلية عميقة تُبرز توهج القرب (الأزرق ثم الأصفر ثم البرتقالي ثم الأخضر)،
 * وأمبر دافئ للأزرار. ثابتة (داكنة دائماً) كي لا تتغير ألوان التوهج بتغيّر وضع النظام (يحسم A-24 مؤقتاً، بانتظار المالك).
 */
object HadsaColors {
    val NightTop = Color(0xFF1B1740)
    val NightBottom = Color(0xFF0E0C24)
    val Card = Color(0xFF2A2557)
    val Amber = Color(0xFFF2C14E)
    val OnAmber = Color(0xFF2B2108)
    val Ink = Color(0xFFF4F0FF)
    val InkSoft = Color(0xFFB9B3E0)
}

private val HadsaScheme = darkColorScheme(
    primary = HadsaColors.Amber,
    onPrimary = HadsaColors.OnAmber,
    secondary = Color(0xFF8FA8FF),
    onSecondary = Color(0xFF10163A),
    background = HadsaColors.NightBottom,
    onBackground = HadsaColors.Ink,
    surface = HadsaColors.Card,
    onSurface = HadsaColors.Ink,
    onSurfaceVariant = HadsaColors.InkSoft,
    outline = Color(0xFF6F68B0),
    surfaceVariant = Color(0xFF332E66),
)

private val HadsaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

private val base = Typography()
private val HadsaTypography = Typography(
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
    bodyLarge = base.bodyLarge.copy(letterSpacing = 0.sp),
    bodyMedium = base.bodyMedium.copy(letterSpacing = 0.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.sp),
).withFamily(CairoFamily)

/** يلفّ المحتوى بالسمة وبخلفية متدرجة تمتد تحت أشرطة النظام. */
@Composable
fun HadsaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = HadsaScheme, shapes = HadsaShapes, typography = HadsaTypography) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(HadsaColors.NightTop, HadsaColors.NightBottom))),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Transparent,
                contentColor = HadsaColors.Ink,
                content = content,
            )
        }
    }
}
