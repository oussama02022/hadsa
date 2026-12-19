package app.hadsa.domain

import kotlin.math.sqrt

enum class Proximity { FAR, NEAR, CLOSE, HIT }

object TouchLogic {

    /**
     * يحوّل لمسة بالبكسل إلى إحداثيات نسبية (0..1) داخل الصورة.
     * مساحة اللمس تساوي مساحة الصورة تماماً (الصندوق بنسبة الصورة)، فلا حاجة لحساب letterbox.
     * يرجع null إذا كانت اللمسة خارج الصورة أو الأبعاد غير صالحة.
     */
    fun normalizedTouch(px: Float, py: Float, width: Float, height: Float): Pair<Double, Double>? {
        if (width <= 0f || height <= 0f) return null
        val x = px.toDouble() / width
        val y = py.toDouble() / height
        return if (x in 0.0..1.0 && y in 0.0..1.0) x to y else null
    }

    /**
     * المسافة بوحدة «عرض الصورة». الفرق الرأسي يُقسَم على النسبة (عرض÷ارتفاع)
     * ليصير الاتجاهان بالوحدة نفسها حتى لو لم تكن الصورة مربعة.
     */
    fun distance(ax: Double, ay: Double, bx: Double, by: Double, aspect: Double): Double {
        val dx = ax - bx
        val dy = (ay - by) / aspect
        return sqrt(dx * dx + dy * dy)
    }

    fun classify(x: Double, y: Double, spec: TouchSpec, aspect: Double): Proximity {
        val d = distance(x, y, spec.target.x, spec.target.y, aspect)
        return when {
            d <= spec.target.radius -> Proximity.HIT
            d <= spec.warm.close -> Proximity.CLOSE
            d <= spec.warm.near -> Proximity.NEAR
            else -> Proximity.FAR
        }
    }
}
