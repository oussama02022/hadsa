package app.hadsa.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hadsa.R
import kotlin.random.Random

private val BookColors = listOf(
    Color(0xFF3B5BA9), Color(0xFF8A3FA0), Color(0xFFB5532F), Color(0xFF2E7D6B),
    Color(0xFFC49A2B), Color(0xFF5A3E8E), Color(0xFF2F4F7F),
)

/** خلفية «مكتبة ليلية»: تدرج بنفسجي، رفوف كتب على الجانبين، ووهج مصباح علوي. رسم بالكود. */
@Composable
fun LibraryBackdrop(modifier: Modifier = Modifier.fillMaxSize()) {
    val books = remember { Random(21) }
    val rows = remember {
        List(9) { List(14) { books.nextInt(BookColors.size) to (0.5f + books.nextFloat() * 0.5f) } }
    }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2A1F6B), Color(0xFF140F3A), Color(0xFF1B1244))))
        drawCircle(
            Brush.radialGradient(listOf(Color(0x553D6BFF), Color.Transparent), Offset(w * 0.5f, h * 0.30f), w * 0.8f),
            radius = w * 0.8f, center = Offset(w * 0.5f, h * 0.30f),
        )
        val shelfW = w * 0.16f
        val rowH = h / rows.size
        listOf(0f, w - shelfW).forEach { x0 ->
            drawRect(Color(0xFF4A2F2A), Offset(x0, 0f), Size(shelfW, h))
            rows.forEachIndexed { r, row ->
                val top = r * rowH
                var x = x0 + 4f
                row.forEach { (ci, hk) ->
                    val bw = shelfW / 7f
                    if (x + bw < x0 + shelfW) {
                        drawRect(BookColors[ci], Offset(x, top + rowH * (1f - hk * 0.78f) - rowH * 0.1f), Size(bw * 0.9f, rowH * hk * 0.78f))
                    }
                    x += bw
                }
                drawRect(Color(0xFF6B4332), Offset(x0, top + rowH * 0.9f), Size(shelfW, rowH * 0.1f))
            }
        }
        // تعتيم الجانبين نحو المحتوى
        drawRect(Brush.horizontalGradient(listOf(Color(0xCC140F3A), Color.Transparent), 0f, shelfW * 1.5f), Offset.Zero, Size(shelfW * 1.5f, h))
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xCC140F3A)), w - shelfW * 1.5f, w), Offset(w - shelfW * 1.5f, 0f), Size(shelfW * 1.5f, h))
        // وهج مصباح
        drawCircle(
            Brush.radialGradient(listOf(Color(0x66FFC857), Color.Transparent), Offset(w * 0.18f, h * 0.05f), w * 0.4f),
            radius = w * 0.4f, center = Offset(w * 0.18f, h * 0.05f),
        )
    }
}

/** زر لعبة سميك: تدرج لوني وحافة سفلية، يضغط عند اللمس. */
@Composable
fun GameButton(
    text: String,
    top: Color,
    bottom: Color,
    edge: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 60.dp,
    enabled: Boolean = true,
    fontSize: Int = 22,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    val shape = RoundedCornerShape(height / 2)
    Box(
        modifier
            .height(height)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick),
    ) {
        Box(Modifier.matchParentSize().background(edge, shape))
        Box(
            Modifier
                .fillMaxWidth()
                .height(height - 6.dp)
                .background(Brush.verticalGradient(listOf(top, bottom)), shape)
                .border(2.dp, Color.White.copy(alpha = 0.28f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = TextStyle(fontSize = fontSize.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center))
        }
    }
}

private fun Modifier.matchParentSize(): Modifier = this.fillMaxSize()

/** لوحة خشبية باسم اللعبة وشعارها، كما في تصميم الشاشة الرئيسية. */
@Composable
fun TitleSign(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .background(Brush.verticalGradient(listOf(Color(0xFFB97A3F), Color(0xFF8A5528))), shape)
            .border(4.dp, Color(0xFF7B4BFF), shape)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            val title = stringResource(R.string.app_name)
            Text(title, style = TextStyle(fontSize = 64.sp, fontWeight = FontWeight.Black, color = Color(0xFF5A2E0C), drawStyle = Stroke(width = 14f)))
            Text(title, style = TextStyle(fontSize = 64.sp, fontWeight = FontWeight.Black, color = Color(0xFFFFD43B)))
        }
        Text(
            stringResource(R.string.home_slogan),
            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFF3D0), textAlign = TextAlign.Center),
            modifier = Modifier
                .background(Color(0xFF4A2A10), RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 6.dp),
        )
    }
}
