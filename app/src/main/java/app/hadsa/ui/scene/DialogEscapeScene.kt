package app.hadsa.ui.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.DialogEscapeLogic
import app.hadsa.domain.scene.DialogEscapeSpec
import app.hadsa.domain.scene.DialogTouch
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * «أغلق النافذة»: نافذة منبثقة تسدّ الشاشة بثلاثة أزرار لا تفعل شيئاً سوى الرجّ.
 * الحل: لمس الخلفية المعتمة خارج النافذة. لا عقوبة على الأزرار.
 */
@Composable
fun DialogEscapeScene(ctx: SceneContext, params: SceneParams) {
    val spec = remember(ctx.level.id) { DialogEscapeSpec.from(params) }
    val open = remember(ctx.level.id) { Animatable(1f) }   // 1 مفتوحة → 0 مغلقة
    val shake = remember(ctx.level.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            detectTapGestures { o ->
                val n = TouchLogic.normalizedTouch(o.x, o.y, size.width.toFloat(), size.height.toFloat())
                    ?: return@detectTapGestures
                if (open.value < 1f) return@detectTapGestures
                when (DialogEscapeLogic.classify(n.first, n.second, spec)) {
                    DialogTouch.OUTSIDE -> scope.launch {
                        ctx.reportNearness(1f)
                        open.animateTo(0f, tween(if (ctx.reduceMotion) 100 else 350))
                        ctx.solved()
                    }
                    DialogTouch.DECOY -> {
                        ctx.haptic(Proximity.FAR)
                        if (!ctx.reduceMotion) scope.launch { shake.snapTo(1f); shake.animateTo(0f, tween(400)) }
                    }
                    DialogTouch.BODY -> ctx.reportNearness(DialogEscapeLogic.nearness(n.first, n.second, spec))
                }
            }
        },
    ) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF3A5A8A), Color(0xFF1E2F4F))))
        // محتوى الخلفية: بطاقات هادئة تظهر حين تُغلق النافذة.
        for (i in 0 until 4) {
            drawRoundRect(Color(0x33FFFFFF), Offset(w * 0.08f, h * (0.08f + i * 0.22f)), Size(w * 0.84f, h * 0.16f), CornerRadius(w * 0.03f))
        }
        val o = open.value
        if (o <= 0.01f) return@Canvas
        drawRect(Color.Black.copy(alpha = 0.6f * o))
        val dx = sin(shake.value * 22f) * shake.value * w * 0.012f
        val cx = ((spec.left + spec.width / 2) * w).toFloat() + dx
        val cy = ((spec.top + spec.height / 2) * h).toFloat()
        val dw = (spec.width * w).toFloat() * (0.85f + 0.15f * o)
        val dh = (spec.height * h).toFloat() * (0.85f + 0.15f * o)
        val tl = Offset(cx - dw / 2, cy - dh / 2)
        drawRoundRect(Color(0xFFF4EEFF).copy(alpha = o), tl, Size(dw, dh), CornerRadius(dw * 0.05f))
        // أسطر نص وهمية.
        for (i in 0 until 3) {
            drawRoundRect(Color(0xFFB9AEDB).copy(alpha = o), Offset(tl.x + dw * 0.08f, tl.y + dh * (0.12f + i * 0.14f)), Size(dw * (0.84f - i * 0.15f), dh * 0.06f), CornerRadius(dh * 0.03f))
        }
        // الأزرار الثلاثة.
        val rowTop = tl.y + dh * (1f - DialogEscapeLogic.BUTTON_ROW_FRACTION.toFloat())
        val bw = dw / DialogEscapeLogic.BUTTONS
        val colors = listOf(Color(0xFF7A5AC8), Color(0xFF4FA36A), Color(0xFFD08A3C))
        for (i in 0 until DialogEscapeLogic.BUTTONS) {
            drawRoundRect(
                colors[i].copy(alpha = o),
                Offset(tl.x + bw * i + bw * 0.08f, rowTop + dh * 0.04f),
                Size(bw * 0.84f, dh * DialogEscapeLogic.BUTTON_ROW_FRACTION.toFloat() * 0.7f),
                CornerRadius(bw * 0.1f),
            )
        }
    }
}
