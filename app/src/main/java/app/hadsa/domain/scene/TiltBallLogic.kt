package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import kotlin.math.abs
import kotlin.math.hypot

/** معاملات مشهد «أسقط الكرة»: كلها نسب 0..1 من عرض اللوحة، بقيم افتراضية آمنة. */
data class TiltBallSpec(
    val holeX: Double,
    val holeY: Double,
    val holeRadius: Double,
    val startX: Double,
    val startY: Double,
    val ballRadius: Double,
    val near: Double,
    val maxFallSpeed: Double,
) {
    companion object {
        fun from(p: SceneParams) = TiltBallSpec(
            holeX = p.double("holeX", 0.8),
            holeY = p.double("holeY", 0.78),
            holeRadius = p.double("holeRadius", 0.07),
            startX = p.double("startX", 0.2),
            startY = p.double("startY", 0.22),
            ballRadius = p.double("ballRadius", 0.045),
            near = p.double("near", 0.6),
            maxFallSpeed = p.double("maxFallSpeed", 1.1),
        )
    }
}

/** موضع الكرة وسرعتها (وحدات: عرض اللوحة، وثانية). */
data class BallState(val x: Double, val y: Double, val vx: Double = 0.0, val vy: Double = 0.0) {
    val speed: Double get() = hypot(vx, vy)
}

object TiltBallLogic {
    const val GRAVITY = 2.4        // عرض اللوحة لكل ث² عند ميل كامل
    const val DAMPING_PER_SEC = 0.35 // نسبة السرعة المتبقية بعد ثانية (احتكاك)
    const val BOUNCE = 0.45
    const val MAX_DT = 0.05

    /** بداية الكرة؛ startY نسبة من الارتفاع فتُحوَّل إلى وحدات العرض. */
    fun start(s: TiltBallSpec, aspect: Double) = BallState(s.startX, s.startY / aspect)

    /** مرشّح تمرير منخفض لقراءات الحسّاس: alpha في (0..1]، الأصغر أنعم. */
    fun smooth(prev: Double, raw: Double, alpha: Double = 0.15): Double {
        val a = alpha.coerceIn(0.0, 1.0)
        return prev + (raw - prev) * a
    }

    /** يحوّل قراءة التسارع (م/ث²) إلى ميل -1..1، مع منطقة ميتة صغيرة ليستقرّ الهاتف المسطّح. */
    fun tiltFromAccel(a: Double, dead: Double = 0.06): Double {
        val t = (a / 9.81).coerceIn(-1.0, 1.0)
        return if (abs(t) < dead) 0.0 else t
    }

    /**
     * خطوة فيزياء واحدة. [gx] و[gy] ميل -1..1 (موجب = نحو يمين/أسفل الشاشة).
     * الجدران ترد الكرة بارتداد خفيف. [aspect] = العرض/الارتفاع، فارتفاع اللوحة بوحدات العرض = 1/aspect.
     */
    fun step(st: BallState, gx: Double, gy: Double, dt: Double, s: TiltBallSpec, aspect: Double): BallState {
        val d = dt.coerceIn(0.0, MAX_DT)
        val damp = Math.pow(DAMPING_PER_SEC, d)
        var vx = (st.vx + gx.coerceIn(-1.0, 1.0) * GRAVITY * d) * damp
        var vy = (st.vy + gy.coerceIn(-1.0, 1.0) * GRAVITY * d) * damp
        var x = st.x + vx * d
        var y = st.y + vy * d
        val r = s.ballRadius
        val maxY = 1.0 / aspect - r
        if (x < r) { x = r; vx = abs(vx) * BOUNCE }
        if (x > 1.0 - r) { x = 1.0 - r; vx = -abs(vx) * BOUNCE }
        if (y < r) { y = r; vy = abs(vy) * BOUNCE }
        if (y > maxY) { y = maxY; vy = -abs(vy) * BOUNCE }
        return BallState(x, y, vx, vy)
    }

    /** مسافة الكرة من مركز الحفرة بوحدات العرض (y الكرة بوحدات العرض فيُحوَّل إلى نسبة الارتفاع). */
    private fun dist(st: BallState, s: TiltBallSpec, aspect: Double) =
        TouchLogic.distance(st.x, st.y * aspect, s.holeX, s.holeY, aspect)

    /** تسقط الكرة إن دخل مركزها الحفرة بسرعة لا تتجاوز الحدّ (السريعة تقفز فوقها). */
    fun fell(st: BallState, s: TiltBallSpec, aspect: Double): Boolean =
        dist(st, s, aspect) <= s.holeRadius && st.speed <= s.maxFallSpeed

    /** قرب 0..0.99 قبل السقوط، و1 عند السقوط. */
    fun nearness(st: BallState, s: TiltBallSpec, aspect: Double): Float {
        if (fell(st, s, aspect)) return 1f
        val d = dist(st, s, aspect)
        val span = (s.near - s.holeRadius).coerceAtLeast(1e-6)
        return (1.0 - (d - s.holeRadius) / span).coerceIn(0.0, 0.99).toFloat()
    }
}
