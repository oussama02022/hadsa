package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/** معاملات مشهد «اطفئ النور» كلها نسب 0..1 من عرض اللوحة، بقيم افتراضية آمنة. */
data class LampSwitchSpec(
    val switchX: Double,
    val switchY: Double,
    val radius: Double,
    val near: Double,
    val lampX: Double,
    val lampY: Double,
    val lampRadius: Double,
) {
    companion object {
        fun from(p: SceneParams) = LampSwitchSpec(
            switchX = p.double("switchX", 0.9),
            switchY = p.double("switchY", 0.35),
            radius = p.double("radius", 0.085),
            near = p.double("near", 0.55),
            lampX = p.double("lampX", 0.5),
            lampY = p.double("lampY", 0.3),
            lampRadius = p.double("lampRadius", 0.16),
        )
    }
}

enum class LampTouch { SWITCH, LAMP, WALL }

object LampSwitchLogic {
    /** ماذا لمس اللاعب؟ المفتاح أولاً (يغلب المصباح لو تداخلا). */
    fun classify(x: Double, y: Double, s: LampSwitchSpec, aspect: Double): LampTouch = when {
        TouchLogic.distance(x, y, s.switchX, s.switchY, aspect) <= s.radius -> LampTouch.SWITCH
        TouchLogic.distance(x, y, s.lampX, s.lampY, aspect) <= s.lampRadius -> LampTouch.LAMP
        else -> LampTouch.WALL
    }

    /** قرب اللمسة من المفتاح: 0 بعيد، يقترب من 1 (دون بلوغه) كلما قرُبت، و1 عند الإصابة. */
    fun nearness(x: Double, y: Double, s: LampSwitchSpec, aspect: Double): Float {
        val d = TouchLogic.distance(x, y, s.switchX, s.switchY, aspect)
        if (d <= s.radius) return 1f
        val span = (s.near - s.radius).coerceAtLeast(1e-6)
        return (1.0 - (d - s.radius) / span).coerceIn(0.0, 0.99).toFloat()
    }
}
