package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/**
 * «القاطع الصغير»: ثمانية مصابيح مضاءة، وإطفاء أي مصباح يُشعل جاره (فخ: لا يمكن إطفاؤها كلها).
 * الحل: قاطع رئيسي صغير خلف الثلاجة؛ المس الثلاجة لتنزاح ثم المس القاطع. كل المواضع نسب 0..1.
 */
data class BreakerSpec(
    val count: Int,
    val cols: Int,
    val x0: Double,
    val dx: Double,
    val y0: Double,
    val dy: Double,
    val bulbRadius: Double,
    val fridgeX: Double,
    val fridgeY: Double,
    val fridgeW: Double,
    val fridgeH: Double,
    val slide: Double,
    val breakerRadius: Double,
) {
    fun bulbX(i: Int) = x0 + dx * (i % cols)
    fun bulbY(i: Int) = y0 + dy * (i / cols)

    /** مركز الثلاجة أفقياً: [open] 0 في مكانها … 1 منزاحة كلياً. القاطع خلفها عند fridgeX. */
    fun fridgeCenterX(open: Double) = fridgeX - slide * open.coerceIn(0.0, 1.0)

    companion object {
        fun from(p: SceneParams) = BreakerSpec(
            count = p.int("count", 8).coerceIn(2, 12),
            cols = p.int("cols", 4).coerceAtLeast(1),
            x0 = p.double("x0", 0.2),
            dx = p.double("dx", 0.2),
            y0 = p.double("y0", 0.24),
            dy = p.double("dy", 0.2),
            bulbRadius = p.double("bulbRadius", 0.075),
            fridgeX = p.double("fridgeX", 0.8),
            fridgeY = p.double("fridgeY", 0.74),
            fridgeW = p.double("fridgeW", 0.26),
            fridgeH = p.double("fridgeH", 0.34),
            slide = p.double("slide", 0.34),
            breakerRadius = p.double("breakerRadius", 0.05),
        )
    }
}

sealed interface BreakerTouch {
    data class Bulb(val index: Int) : BreakerTouch
    data object Fridge : BreakerTouch
    data object Breaker : BreakerTouch
    data object None : BreakerTouch
}

object BreakerLogic {
    fun allOn(count: Int): Int = (1 shl count) - 1

    fun isLit(mask: Int, i: Int) = (mask shr i) and 1 == 1

    fun litCount(mask: Int) = Integer.bitCount(mask)

    /** قلب مصباح: المضاء ينطفئ ويُشعل جاره التالي (دائرياً)، والمطفأ يُضاء. */
    fun toggle(mask: Int, i: Int, count: Int): Int {
        val bit = 1 shl i
        return if (mask and bit != 0) (mask and bit.inv()) or (1 shl ((i + 1) % count)) else mask or bit
    }

    /** القاطع أولاً إن انكشف (هدف صغير)، ثم الثلاجة، ثم المصابيح بالأقرب داخل نصف قطرها. */
    fun classify(x: Double, y: Double, s: BreakerSpec, aspect: Double, fridgeOpen: Double): BreakerTouch {
        if (fridgeOpen >= 0.95 && TouchLogic.distance(x, y, s.fridgeX, s.fridgeY, aspect) <= s.breakerRadius) {
            return BreakerTouch.Breaker
        }
        val fx = s.fridgeCenterX(fridgeOpen)
        if (kotlin.math.abs(x - fx) <= s.fridgeW / 2 && kotlin.math.abs(y - s.fridgeY) <= s.fridgeH / 2) {
            return BreakerTouch.Fridge
        }
        var best = -1
        var bestD = Double.MAX_VALUE
        for (i in 0 until s.count) {
            val d = TouchLogic.distance(x, y, s.bulbX(i), s.bulbY(i), aspect)
            if (d <= s.bulbRadius && d < bestD) { best = i; bestD = d }
        }
        return if (best >= 0) BreakerTouch.Bulb(best) else BreakerTouch.None
    }

    /** المصابيح فخ فلا قرب منها؛ الثلاجة تعطي قرباً متوسطاً (تقرّب من الحل). */
    fun nearness(touch: BreakerTouch): Float = when (touch) {
        BreakerTouch.Breaker -> 1f
        BreakerTouch.Fridge -> 0.6f
        else -> 0f
    }
}
