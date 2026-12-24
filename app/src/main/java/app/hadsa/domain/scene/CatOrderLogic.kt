package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/** معاملات «ترتيب القطة»: ثلاثة عناصر (0 نافذة، 1 ثلاجة، 2 سجادة) بمواضع نسبية، وترتيب جولة القطة. */
data class CatOrderSpec(
    val xs: List<Double>,
    val ys: List<Double>,
    val widths: List<Double>,
    val hitRadius: Double,
    val order: List<Int>,
) {
    companion object {
        fun from(p: SceneParams) = CatOrderSpec(
            xs = listOf(p.double("windowX", 0.27), p.double("fridgeX", 0.75), p.double("rugX", 0.5)),
            ys = listOf(p.double("windowY", 0.27), p.double("fridgeY", 0.4), p.double("rugY", 0.76)),
            widths = listOf(p.double("windowW", 0.3), p.double("fridgeW", 0.26), p.double("rugW", 0.42)),
            hitRadius = p.double("hitRadius", 0.14),
            order = SequenceGame.parseOrder(p.string("order", "012"), 3),
        )
    }
}

object CatOrderLogic {
    /** أقرب عنصر ضمن نصف قطر اللمس، أو -1. */
    fun itemAt(x: Double, y: Double, s: CatOrderSpec, aspect: Double): Int {
        var best = -1
        var bestD = Double.MAX_VALUE
        for (i in s.xs.indices) {
            val d = TouchLogic.distance(x, y, s.xs[i], s.ys[i], aspect)
            if (d <= s.hitRadius && d < bestD) { best = i; bestD = d }
        }
        return best
    }
}
