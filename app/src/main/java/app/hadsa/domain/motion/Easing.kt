package app.hadsa.domain.motion

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/** دالة تباطؤ/تسارع: تأخذ تقدّم الزمن t في [0,1] وترجع تقدّم القيمة (قد يتجاوز [0,1] لتأثير الارتداد). */
fun interface Easing {
    fun at(t: Float): Float
}

object Easings {
    val Linear = Easing { it }
    val InQuad = Easing { it * it }
    val OutQuad = Easing { 1f - (1f - it) * (1f - it) }
    val InOutQuad = Easing { if (it < 0.5f) 2f * it * it else 1f - (-2f * it + 2f).pow(2) / 2f }
    val OutCubic = Easing { 1f - (1f - it).pow(3) }

    /** يتجاوز الهدف قليلًا ثم يعود (ارتداد خفيف). */
    val OutBack = Easing {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        val x = it - 1f
        1f + c3 * x * x * x + c1 * x * x
    }

    val OutBounce = Easing { t ->
        val n1 = 7.5625f
        val d1 = 2.75f
        when {
            t < 1f / d1 -> n1 * t * t
            t < 2f / d1 -> { val x = t - 1.5f / d1; n1 * x * x + 0.75f }
            t < 2.5f / d1 -> { val x = t - 2.25f / d1; n1 * x * x + 0.9375f }
            else -> { val x = t - 2.625f / d1; n1 * x * x + 0.984375f }
        }
    }

    val OutElastic = Easing { t ->
        if (t <= 0f) 0f
        else if (t >= 1f) 1f
        else {
            val c4 = (2.0 * PI / 3.0).toFloat()
            2f.pow(-10f * t) * sin((t * 10f - 0.75f) * c4) + 1f
        }
    }
}
