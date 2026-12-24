package app.hadsa.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hadsa.R
import app.hadsa.ui.scene.LocalReduceMotion
import kotlin.math.roundToInt

/** صورة زخرفية من أصول `art/` (بلا وصف لقارئ الشاشة). */
@Composable
fun ArtImage(@DrawableRes id: Int, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Fit) {
    Image(painterResource(id), contentDescription = null, modifier = modifier, contentScale = contentScale)
}

/**
 * خلفية ملء الشاشة بقصّ من الجوانب، مع تعتيم خفيف وتدرّج أغمق في الأسفل لوضوح النصوص.
 * تتمدد خارج المنطقة الآمنة (خلف القصّة/الكاميرا)، بينما يبقى المحتوى داخلها.
 */
@Composable
fun ArtBackground(@DrawableRes id: Int, dim: Float = 0.25f, modifier: Modifier = Modifier.fillMaxSize()) {
    Box(modifier.bleedIntoSafeArea()) {
        Image(painterResource(id), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color(0xFF0E0A2A).copy(alpha = dim)))
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xCC0E0A2A)),
            ),
        )
    }
}

/** يكبّر العنصر بمقدار حواف المنطقة الآمنة دون تغيير المساحة التي يحجزها في التخطيط. */
@Composable
private fun Modifier.bleedIntoSafeArea(): Modifier {
    val insets = WindowInsets.safeDrawing
    return layout { measurable, constraints ->
        val left = insets.getLeft(this, layoutDirection)
        val top = insets.getTop(this)
        val right = insets.getRight(this, layoutDirection)
        val bottom = insets.getBottom(this)
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val placeable = measurable.measure(Constraints.fixed(width + left + right, height + top + bottom))
        layout(width, height) { placeable.place(-left, -top) }
    }
}

/** طفو هادئ لأعلى وأسفل؛ يتوقف مع «تقليل الحركة». */
@Composable
fun Modifier.floating(amplitude: Dp = 5.dp, delayMs: Int = 0): Modifier {
    val still = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "float")
    val phase = transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(delayMs),
        ),
        label = "floatY",
    )
    return if (still) this else graphicsLayer { translationY = phase.value * amplitude.toPx() }
}

/** الدماغ المفكّر وخلفه هالة ضوء ناعمة تفصله عن الخلفية. */
@Composable
fun HaloMascot(mascotSize: Dp) {
    Box(
        Modifier.drawBehind {
            val radius = size.minDimension * 0.7f
            drawCircle(
                Brush.radialGradient(
                    0f to Color(0x80FFD45A),
                    0.55f to Color(0x407B4BFF),
                    1f to Color.Transparent,
                    center = center,
                    radius = radius,
                ),
                radius = radius,
            )
        },
    ) {
        HadsaMascot(size = mascotSize)
    }
}

private val ButtonText = TextStyle(
    fontWeight = FontWeight.Black,
    color = Color.White,
    textAlign = TextAlign.Center,
    shadow = Shadow(Color(0x99000000), Offset(0f, 3f), 4f),
)

/**
 * زر بخلفية صورة من `art/` مقسومة ثلاثة أجزاء (طرفان مستديران لا يتشوهان ووسط يتمدد)،
 * وتنضغط عند اللمس. النص يُكتب بالكود.
 */
@Composable
fun ArtButton(
    text: String,
    @DrawableRes bg: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    enabled: Boolean = true,
    fontSize: Int = 22,
    @DrawableRes icon: Int? = null,
) {
    val image = ImageBitmap.imageResource(bg)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    Box(
        modifier
            .height(height)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) { drawThreeSlice(image) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (icon != null) ArtImage(icon, Modifier.size(height * 0.5f))
            Text(text, style = ButtonText.copy(fontSize = fontSize.sp))
        }
    }
}

private fun DrawScope.drawThreeSlice(img: ImageBitmap) {
    val srcH = img.height
    val srcW = img.width
    val dstH = size.height.roundToInt()
    val dstW = size.width.roundToInt()
    val cap = (srcH / 2).coerceAtMost(srcW / 2 - 1)
    val capDst = (cap * size.height / srcH).roundToInt()
    if (dstW < capDst * 2 + 2) {
        drawImage(img, dstSize = IntSize(dstW, dstH), filterQuality = FilterQuality.Medium)
        return
    }
    drawImage(img, IntOffset(0, 0), IntSize(cap, srcH), IntOffset(0, 0), IntSize(capDst, dstH), filterQuality = FilterQuality.Medium)
    drawImage(img, IntOffset(cap, 0), IntSize(srcW - 2 * cap, srcH), IntOffset(capDst, 0), IntSize(dstW - 2 * capDst, dstH), filterQuality = FilterQuality.Medium)
    drawImage(img, IntOffset(srcW - cap, 0), IntSize(cap, srcH), IntOffset(dstW - capDst, 0), IntSize(capDst, dstH), filterQuality = FilterQuality.Medium)
}

/** شريط تقدم من صور `art/`: التعبئة تُقصّ حسب [fraction] والنسبة المئوية فوقه. */
@Composable
fun ArtProgressBar(fraction: Float, percent: Int, modifier: Modifier = Modifier, height: Dp = 44.dp) {
    val container = ImageBitmap.imageResource(R.drawable.art_bar_container)
    val fill = ImageBitmap.imageResource(R.drawable.art_bar_fill)
    Box(modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width.roundToInt()
            val h = size.height.roundToInt()
            val pad = (h * 0.2f).roundToInt()
            val inner = w - 2 * pad
            clipRect(left = 0f, top = 0f, right = pad + inner * fraction.coerceIn(0f, 1f), bottom = size.height) {
                drawImage(fill, dstOffset = IntOffset(pad, pad), dstSize = IntSize(inner, h - 2 * pad), filterQuality = FilterQuality.Medium)
            }
            drawImage(container, dstSize = IntSize(w, h), filterQuality = FilterQuality.Medium)
        }
        Text("$percent%", style = ButtonText.copy(fontSize = 16.sp))
    }
}

/** لوحة الاسم: لوحة خشبية، شعار اللعبة كبيراً في وسطها، وعدسة مكبّرة عند الزاوية. */
@Composable
fun TitleSign(width: Dp, modifier: Modifier = Modifier) {
    // التركيب ثابت الاتجاه (يسار/يمين) كي لا تنقلب مواضع العدسة في RTL.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier.width(width).aspectRatio(1227f / 808f)) {
            ArtImage(R.drawable.art_sign_wood, Modifier.fillMaxSize(), ContentScale.FillBounds)
            ArtImage(
                R.drawable.art_logo_hadsa,
                Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = width * 0.1f),
            )
            ArtImage(
                R.drawable.art_magnifier,
                Modifier.align(Alignment.TopEnd).absoluteOffset(x = width * 0.08f, y = -width * 0.08f).size(width * 0.27f).rotate(8f),
            )
        }
    }
}

/** صندوق معلومة (يُرسم بالكود). */
@Composable
fun TipBox(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier
            .fillMaxWidth()
            .background(Color(0xDD140F3A), shape)
            .border(3.dp, Color(0xFF7B4BFF), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ArtImage(R.drawable.art_bulb_on, Modifier.size(34.dp))
        Text(
            text,
            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White),
            modifier = Modifier.weight(1f),
        )
    }
}
