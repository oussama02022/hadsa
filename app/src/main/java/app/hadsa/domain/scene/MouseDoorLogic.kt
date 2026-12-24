package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import kotlin.math.abs

/** معاملات «باب الفأر»: ثلاثة أبواب كبيرة متساوية التباعد وفتحة صغيرة قرب الأرض. نسب من العرض/الارتفاع. */
data class MouseDoorSpec(
    val doorX0: Double,
    val doorDx: Double,
    val doorY: Double,
    val doorW: Double,
    val doorH: Double,
    val holeX: Double,
    val holeY: Double,
    val holeRadius: Double,
    val near: Double,
) {
    val doorCount: Int get() = 3

    fun doorCenterX(i: Int): Double = doorX0 + doorDx * i

    companion object {
        fun from(p: SceneParams) = MouseDoorSpec(
            doorX0 = p.double("doorX0", 0.2),
            doorDx = p.double("doorDx", 0.3),
            doorY = p.double("doorY", 0.4),
            doorW = p.double("doorW", 0.24),
            doorH = p.double("doorH", 0.38),
            holeX = p.double("holeX", 0.72),
            holeY = p.double("holeY", 0.9),
            holeRadius = p.double("holeRadius", 0.065),
            near = p.double("near", 0.4),
        )
    }
}

sealed interface MouseDoorTouch {
    data class Door(val index: Int) : MouseDoorTouch
    data object Hole : MouseDoorTouch
    data object Wall : MouseDoorTouch
}

object MouseDoorLogic {
    /** الفتحة أولاً (هدف صغير يجب ألا يحجبه شيء)، ثم الأبواب، ثم الجدار. */
    fun classify(x: Double, y: Double, s: MouseDoorSpec, aspect: Double): MouseDoorTouch {
        if (TouchLogic.distance(x, y, s.holeX, s.holeY, aspect) <= s.holeRadius) return MouseDoorTouch.Hole
        for (i in 0 until s.doorCount) {
            if (abs(x - s.doorCenterX(i)) <= s.doorW / 2 && abs(y - s.doorY) <= s.doorH / 2) {
                return MouseDoorTouch.Door(i)
            }
        }
        return MouseDoorTouch.Wall
    }

    /** قرب اللمسة من الفتحة (1 عند الإصابة، ويقترب منها دون بلوغها). الأبواب لا تعطي قرباً (فخ). */
    fun nearness(x: Double, y: Double, s: MouseDoorSpec, aspect: Double): Float {
        val d = TouchLogic.distance(x, y, s.holeX, s.holeY, aspect)
        if (d <= s.holeRadius) return 1f
        val span = (s.near - s.holeRadius).coerceAtLeast(1e-6)
        return (1.0 - (d - s.holeRadius) / span).coerceIn(0.0, 0.99).toFloat()
    }
}
