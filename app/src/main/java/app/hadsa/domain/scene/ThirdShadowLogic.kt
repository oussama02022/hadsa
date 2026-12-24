package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import kotlin.math.PI
import kotlin.math.sin

/** معاملات «الظل الثالث». الإحداثيات نسب 0..1 (x من العرض، y من الارتفاع). */
data class ThirdShadowSpec(
    val lampX: Double, val lampY: Double, val lampRadius: Double,
    val catX: Double, val catY: Double,
    val clockX: Double, val clockY: Double,
    val curtainX: Double, val curtainY: Double,
    val shadowRadius: Double,
    val stretch: Double,
    val sway: Double,
    val periodSec: Double,
    val near: Double,
) {
    companion object {
        fun from(p: SceneParams) = ThirdShadowSpec(
            lampX = p.double("lampX", 0.5), lampY = p.double("lampY", 0.22), lampRadius = p.double("lampRadius", 0.12),
            catX = p.double("catX", 0.22), catY = p.double("catY", 0.5),
            clockX = p.double("clockX", 0.5), clockY = p.double("clockY", 0.62),
            curtainX = p.double("curtainX", 0.78), curtainY = p.double("curtainY", 0.5),
            shadowRadius = p.double("shadowRadius", 0.11),
            stretch = p.double("stretch", 0.4),
            sway = p.double("sway", 0.07),
            periodSec = p.double("periodSec", 3.2),
            near = p.double("near", 0.6),
        )
    }
}

object ThirdShadowLogic {
    /** مركز ظلّ جسم: يبتعد عن المصباح بنسبة `stretch` من المسافة بينهما. */
    fun shadowOf(objX: Double, objY: Double, lampX: Double, lampY: Double, stretch: Double): Pair<Double, Double> =
        Pair(
            (objX + (objX - lampX) * stretch).coerceIn(0.05, 0.95),
            (objY + (objY - lampY) * stretch).coerceIn(0.05, 0.95),
        )

    /** ظلّ الستارة: يتمايل وحده ولا يتأثر بالمصباح أبداً. */
    fun curtainShadow(s: ThirdShadowSpec, tSec: Double): Pair<Double, Double> =
        Pair(s.curtainX + s.sway * sin(2.0 * PI * tSec / s.periodSec), s.curtainY)

    fun grabsLamp(x: Double, y: Double, lampX: Double, lampY: Double, s: ThirdShadowSpec, aspect: Double): Boolean =
        TouchLogic.distance(x, y, lampX, lampY, aspect) <= s.lampRadius * 1.3

    fun hitsCurtain(x: Double, y: Double, s: ThirdShadowSpec, tSec: Double, aspect: Double): Boolean {
        val c = curtainShadow(s, tSec)
        return TouchLogic.distance(x, y, c.first, c.second, aspect) <= s.shadowRadius * 1.2
    }

    /** القرب عند اللمس: 1 فقط على ظل الستارة، وإلا يتدرّج حتى 0.99. */
    fun nearness(x: Double, y: Double, s: ThirdShadowSpec, tSec: Double, aspect: Double): Float {
        if (hitsCurtain(x, y, s, tSec, aspect)) return 1f
        val c = curtainShadow(s, tSec)
        val d = TouchLogic.distance(x, y, c.first, c.second, aspect)
        val r = s.shadowRadius * 1.2
        val span = (s.near - r).coerceAtLeast(1e-6)
        return (1.0 - (d - r) / span).coerceIn(0.0, 0.99).toFloat()
    }
}
