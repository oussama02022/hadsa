package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/** معاملات «الكأس تطفو». كل المواضع نسب من العرض (x) ومن الارتفاع (y) ما لم يُذكر غير ذلك. */
data class GlassFloatSpec(
    val faucetX: Double,
    val faucetY: Double,
    val faucetW: Double,
    val faucetRadius: Double,
    val glassX: Double,
    val glassY: Double,
    val glassW: Double,
    val glassH: Double,
    val step: Double,
    val keyReady: Double,
    val keyRadius: Double,
) {
    /** مركز المفتاح (نسبة من الارتفاع) عند منسوب ماء [level]؛ يبدأ في القاع ويطفو مع الماء. */
    fun keyCenterY(level: Double): Double {
        val bottom = glassY + glassH / 2 - glassH * 0.14
        val top = glassY - glassH / 2 + glassH * 0.22
        return bottom - (bottom - top) * GlassFloatLogic.keyRise(level)
    }

    companion object {
        fun from(p: SceneParams) = GlassFloatSpec(
            faucetX = p.double("faucetX", 0.5),
            faucetY = p.double("faucetY", 0.2),
            faucetW = p.double("faucetW", 0.32),
            faucetRadius = p.double("faucetRadius", 0.14),
            glassX = p.double("glassX", 0.62),
            glassY = p.double("glassY", 0.66),
            glassW = p.double("glassW", 0.3),
            glassH = p.double("glassH", 0.3),
            step = p.double("step", 0.25),
            keyReady = p.double("keyReady", 0.9),
            keyRadius = p.double("keyRadius", 0.09),
        )
    }
}

enum class GlassTouch { FAUCET, KEY, WALL }

object GlassFloatLogic {
    /** تصنيف اللمس. المفتاح أولاً لأنه الأصغر. */
    fun classify(x: Double, y: Double, level: Double, s: GlassFloatSpec, aspect: Double): GlassTouch = when {
        TouchLogic.distance(x, y, s.glassX, s.keyCenterY(level), aspect) <= s.keyRadius -> GlassTouch.KEY
        TouchLogic.distance(x, y, s.faucetX, s.faucetY, aspect) <= s.faucetRadius -> GlassTouch.FAUCET
        else -> GlassTouch.WALL
    }

    /** كل لمسة على الصنبور ترفع المنسوب خطوة، وبعد الامتلاء يفيض الماء فقط ولا يتغيّر شيء. */
    fun fill(level: Double, step: Double): Double = (level + step.coerceAtLeast(0.0)).coerceAtMost(1.0)

    fun isFull(level: Double): Boolean = level >= 1.0 - 1e-9

    /** يصير المفتاح قابلاً للإمساك حين يقترب من الحافة. */
    fun keyGrabbable(level: Double, s: GlassFloatSpec): Boolean = level >= s.keyReady

    /** ارتفاع المفتاح 0..1 من القاع إلى الحافة: لا يتحرك قبل أن يصل الماء إلى مستواه. */
    fun keyRise(level: Double): Double = (level * 1.05).coerceIn(0.0, 1.0)

    /** القرب = تقدّم الملء (دون بلوغ 1 قبل الإمساك بالمفتاح). */
    fun nearness(level: Double): Float = (level * 0.95).coerceIn(0.0, 0.99).toFloat()
}
