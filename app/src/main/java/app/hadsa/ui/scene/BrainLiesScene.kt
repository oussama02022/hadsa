package app.hadsa.ui.scene

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hadsa.R
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.BrainLiesLogic
import app.hadsa.domain.scene.BrainLiesSpec
import app.hadsa.domain.scene.BrainPress
import app.hadsa.ui.HadsaMascot
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@DrawableRes
private fun buttonRes(color: String): Int = when (color) {
    "red" -> R.drawable.prop_btn_red
    "green" -> R.drawable.prop_btn_green
    else -> R.drawable.prop_btn_blue
}

/**
 * «الدماغ يكذب»: الدماغ يحذّرك من الزر الأحمر بفقاعة، والحل ضغطه. الأزرار الأخرى تهتزّ فقط
 * ويزداد إلحاح الدماغ (لا عقوبة). العبارات من `params` (line0..2 وwinLine) لتبقى المحتوى خارج الكود.
 */
@Composable
fun BrainLiesScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { BrainLiesSpec.from(params) }
    var decoyPresses by remember(ctx.level.id) { mutableIntStateOf(0) }
    var won by remember(ctx.level.id) { mutableStateOf(false) }
    val shakes = remember(ctx.level.id) { spec.order.map { Animatable(0f) } }
    val scope = rememberCoroutineScope()
    val line = if (won) spec.winLine else BrainLiesLogic.lineFor(decoyPresses, spec)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val unit = maxWidth
        HadsaMascot(Modifier.align(Alignment.TopStart).padding(start = unit * 0.04f, top = unit * 0.1f), size = unit * 0.38f)
        // الفقاعة.
        Box(
            Modifier.align(Alignment.TopEnd).padding(end = unit * 0.05f, top = unit * 0.12f).size(width = unit * 0.5f, height = unit * 0.3f)
                .background(Color.White.copy(alpha = 0.96f), RoundedCornerShape(24.dp))
                .border(3.dp, Color(0xFF3A1F6B), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                line,
                Modifier.padding(10.dp),
                color = Color(0xFF2A1450),
                fontSize = (unit.value * 0.055f).sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )
        }
        // الأزرار الثلاثة.
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = unit * 0.18f, start = unit * 0.06f, end = unit * 0.06f),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            spec.order.forEachIndexed { i, color ->
                val dx = if (ctx.reduceMotion) 0f else sin(shakes[i].value * 26f) * shakes[i].value * 14f
                Image(
                    painterResource(buttonRes(color)),
                    contentDescription = null,
                    modifier = Modifier.size(unit * 0.24f).offset { IntOffset(dx.toInt(), 0) }
                        .pointerInput(ctx.level.id, i) {
                            detectTapGestures {
                                if (won) return@detectTapGestures
                                when (BrainLiesLogic.press(i, spec)) {
                                    BrainPress.Target -> {
                                        won = true
                                        ctx.reportNearness(1f)
                                        ctx.haptic(Proximity.HIT)
                                        scope.launch {
                                            delay(if (ctx.reduceMotion) 200 else 700)
                                            ctx.solved()
                                        }
                                    }
                                    is BrainPress.Decoy -> {
                                        decoyPresses += 1
                                        ctx.haptic(Proximity.FAR)
                                        scope.launch { shakes[i].snapTo(1f); shakes[i].animateTo(0f, tween(450)) }
                                    }
                                }
                            }
                        },
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}
