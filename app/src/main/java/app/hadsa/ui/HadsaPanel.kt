package app.hadsa.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.hadsa.R
import app.hadsa.ui.theme.CairoFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val PanelTop = Color(0xFF2D1B69)
private val PanelBottom = Color(0xFF1A1045)
private val Gold = Color(0xFFFFD166)
private val GoldSoft = Color(0x99FFD166)

/**
 * لوحة بهوية حدسة (نيلي عميق، إطار ذهبي، نجمة ثمانية عند كل زاوية). تُرسم بالكود كله
 * بلا صور، فلا تنتظر فن اللوحات. المحتوى يوضع داخل عمود بحشوة تحفظ مسافة للزخرفة.
 */
@Composable
fun HadsaPanel(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    Column(
        modifier
            .background(Brush.verticalGradient(listOf(PanelTop, PanelBottom)), shape)
            .drawBehind { drawPanelFrame(corner.toPx()) }
            .padding(horizontal = 24.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

private fun DrawScope.drawPanelFrame(corner: Float) {
    val inset = 5.dp.toPx()
    drawRoundRect(
        color = Gold,
        topLeft = Offset(inset, inset),
        size = androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height - 2 * inset),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner - inset),
        style = Stroke(width = 2.dp.toPx()),
    )
    val r = 9.dp.toPx()
    val m = inset + 2.dp.toPx()
    for (x in listOf(m, size.width - m)) for (y in listOf(m, size.height - m)) {
        drawStar(Offset(x, y), r)
    }
}

/** نجمة ثمانية (ستة عشر رأساً بنصفي قطر متبادلين) بتعبئة ذهبية وحد داكن. */
private fun DrawScope.drawStar(center: Offset, outer: Float) {
    val inner = outer * 0.55f
    val path = Path()
    for (i in 0 until 16) {
        val radius = if (i % 2 == 0) outer else inner
        val angle = (i * 22.5 - 90.0) * PI / 180.0
        val x = center.x + radius * cos(angle).toFloat()
        val y = center.y + radius * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, Gold)
    drawPath(path, PanelBottom, style = Stroke(width = 1.dp.toPx()))
}

private val TitleStyle = TextStyle(
    fontFamily = CairoFamily,
    fontWeight = FontWeight.Black,
    fontSize = 26.sp,
    color = Gold,
    textAlign = TextAlign.Center,
)
private val BodyStyle = TextStyle(
    fontFamily = CairoFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    color = Color(0xFFFFF3D6),
    textAlign = TextAlign.Center,
)

/**
 * حوار بهوية حدسة: عنوان ونص وزر تأكيد، وزر ثانوي اختياري.
 * الأزرار بارتفاع 64dp (هدف لمس مريح). الإغلاق بالضغط خارج الحوار أو زر الرجوع يستدعي [onDismiss].
 */
@Composable
fun HadsaDialog(
    title: String,
    body: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String? = null,
) {
    Dialog(onDismissRequest = onDismiss) {
        HadsaPanel(Modifier.fillMaxWidth()) {
            Text(title, style = TitleStyle)
            Text(body, style = BodyStyle)
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (dismissText != null) {
                    ArtButton(dismissText, R.drawable.art_btn_purple, onDismiss, Modifier.weight(1f))
                }
                ArtButton(confirmText, R.drawable.art_btn_green, onConfirm, Modifier.weight(1f))
            }
        }
    }
}
