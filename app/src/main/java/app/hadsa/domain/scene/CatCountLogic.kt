package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import kotlin.math.sin

/** معاملات «عدّ القطط»: كل ضغطة تقفز قطة فوق السور، والقطة رقم [target] بيضاء. مواضع بنسب 0..1. */
data class CatCountSpec(
    val target: Int,
    val fenceX: Double,
    val groundY: Double,
    val jumpHeight: Double,
    val whiteX: Double,
    val whiteY: Double,
    val whiteRadius: Double,
) {
    companion object {
        fun from(p: SceneParams) = CatCountSpec(
            target = p.int("target", 7).coerceAtLeast(2),
            fenceX = p.double("fenceX", 0.5),
            groundY = p.double("groundY", 0.78),
            jumpHeight = p.double("jumpHeight", 0.22),
            whiteX = p.double("whiteX", 0.8),
            whiteY = p.double("whiteY", 0.72),
            whiteRadius = p.double("whiteRadius", 0.11),
        )
    }
}

object CatCountLogic {
    /** ترتيب القطة (1..): البيضاء هي رقم target فقط. */
    fun isWhite(order: Int, s: CatCountSpec) = order == s.target

    /** هل تقف القطة البيضاء بعد قفزتها (تبقى جالسة تنتظر اللمس)؟ */
    fun whiteIsWaiting(count: Int, s: CatCountSpec) = count >= s.target

    /** مسار القفزة: من اليسار (0.08) إلى اليمين (0.92) بقوس فوق السور؛ [p] تقدّم 0..1. */
    fun jumpPos(p: Double, s: CatCountSpec): Pair<Double, Double> {
        val t = p.coerceIn(0.0, 1.0)
        val x = 0.08 + (0.92 - 0.08) * t
        val y = s.groundY - s.jumpHeight * sin(Math.PI * t)
        return x to y
    }

    /** لمس القطة البيضاء الجالسة. */
    fun hitWhite(x: Double, y: Double, s: CatCountSpec, aspect: Double): Boolean =
        TouchLogic.distance(x, y, s.whiteX, s.whiteY, aspect) <= s.whiteRadius

    /** القرب: يرتفع مع عدد الضغطات حتى 0.9 عند البيضاء، ولا يبلغ 1 إلا باللمس. */
    fun nearness(count: Int, s: CatCountSpec): Float =
        (count.coerceAtLeast(0).coerceAtMost(s.target).toDouble() / s.target * 0.9).toFloat()
}
