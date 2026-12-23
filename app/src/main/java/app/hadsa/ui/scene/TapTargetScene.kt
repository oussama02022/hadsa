package app.hadsa.ui.scene

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/**
 * مشهد اختباري صغير يمرّن الواجهة: اللمس قرب هدف (x,y,radius,near,close بنسب 0..1).
 * ليس لغزاً للاعبين؛ يثبت أن reportNearness/solved تصل إلى الهيكل.
 */
@Composable
fun TapTargetScene(ctx: SceneContext, params: SceneParams) {
    val tx = params.double("x", 0.5)
    val ty = params.double("y", 0.5)
    val radius = params.double("radius", 0.1)
    val near = params.double("near", 0.5)
    val aspect = ctx.level.aspect
    Canvas(
        Modifier.fillMaxSize().pointerInput(ctx.level.id) {
            detectTapGestures { o ->
                val n = TouchLogic.normalizedTouch(o.x, o.y, size.width.toFloat(), size.height.toFloat())
                    ?: return@detectTapGestures
                val d = TouchLogic.distance(n.first, n.second, tx, ty, aspect)
                if (d <= radius) ctx.solved()
                else ctx.reportNearness((1.0 - (d - radius) / (near - radius).coerceAtLeast(1e-6)).toFloat().coerceIn(0f, 0.99f))
            }
        },
    ) {
        drawRect(Color(0xFF1B2140))
    }
}
