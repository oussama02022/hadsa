package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import kotlin.math.abs
import kotlin.math.atan2

/**
 * «٦ أكبر من ٩»: لوحة عليها تعبير. تدويرها 180° يقلب كل رمز فيصير التعبير المطلوب.
 * تُلمس اللوحة وتُدار بالإصبع حول مركزها وتُفلَت؛ إن كانت قرب 180° تحلّ المرحلة.
 */
data class FlipDigitsSpec(val expr: String, val target: String, val tolDeg: Double) {
    companion object {
        fun from(p: SceneParams) = FlipDigitsSpec(
            expr = p.string("expr", "6<9"),
            target = p.string("target", "6>9"),
            tolDeg = p.double("tolDeg", 20.0).coerceIn(5.0, 45.0),
        )
    }
}

object FlipDigitsLogic {
    private val upsideDown = mapOf(
        '0' to '0', '1' to '1', '6' to '9', '8' to '8', '9' to '6',
        '<' to '>', '>' to '<', '=' to '=', '+' to '+', '-' to '-',
    )

    /** ما تراه عينك بعد تدوير التعبير 180° (يعكس الترتيب ويقلب كل رمز)، أو null إن كان فيه رمز غير قابل للقلب. */
    fun rotate180(expr: String): String? {
        val out = StringBuilder()
        for (c in expr.reversed()) out.append(upsideDown[c] ?: return null)
        return out.toString()
    }

    fun normalizeDeg(a: Double): Double = ((a % 360.0) + 360.0) % 360.0

    /** أصغر فرق بين زاويتين (-180..180]. */
    fun delta(from: Double, to: Double): Double {
        var d = normalizeDeg(to - from)
        if (d > 180.0) d -= 360.0
        return d
    }

    fun angleOf(x: Double, y: Double, cx: Double, cy: Double): Double =
        Math.toDegrees(atan2(y - cy, x - cx))

    fun distTo180(angle: Double): Double = abs(delta(angle, 180.0))

    fun isFlipped(angle: Double, spec: FlipDigitsSpec): Boolean = distTo180(angle) <= spec.tolDeg

    /** القرب: يزداد كلما اقتربت اللوحة من 180°؛ لا يبلغ 1 قبل الإفلات. */
    fun nearness(angle: Double): Float {
        val closeness = 1.0 - distTo180(angle) / 180.0
        return (closeness * closeness * 0.95).toFloat()
    }
}
