package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import kotlin.math.hypot

/**
 * «النافذة المرسومة»: لوحة تبدو نافذة وتغطي نافذة حقيقية. اسحب اللوحة جانباً فيظهر مقبض النافذة الحقيقية
 * (وكان مقبضها المرسوم في المكان نفسه تماماً). المس المقبض الحقيقي لفتحها. الإحداثيات نسب.
 */
data class PaintedWindowSpec(
    val cx: Double, val cy: Double, val pw: Double, val ph: Double, val handleR: Double,
) {
    /** موضع المقبض (مرسوماً كان أو حقيقياً): في منتصف النافذة، أسفل خط الوسط قليلاً. */
    val handleX get() = cx
    val handleY get() = cy + ph * 0.06

    companion object {
        fun from(p: SceneParams) = PaintedWindowSpec(
            cx = p.double("cx", 0.5), cy = p.double("cy", 0.40),
            pw = p.double("pw", 0.54), ph = p.double("ph", 0.40),
            handleR = p.double("handleR", 0.085),
        )
    }
}

object PaintedWindowLogic {
    const val MAX_DX = 0.62
    const val MAX_DY = 0.25

    fun clampOffset(ox: Double, oy: Double): Pair<Double, Double> = ox.coerceIn(-MAX_DX, MAX_DX) to oy.coerceIn(-MAX_DY, MAX_DY)

    /** مستطيل اللوحة بعد الإزاحة (ox,oy). */
    fun paintingRect(spec: PaintedWindowSpec, ox: Double, oy: Double): CardRect =
        CardRect(spec.cx + ox - spec.pw / 2, spec.cy + oy - spec.ph / 2, spec.cx + ox + spec.pw / 2, spec.cy + oy + spec.ph / 2)

    fun onPainting(x: Double, y: Double, spec: PaintedWindowSpec, ox: Double, oy: Double): Boolean =
        paintingRect(spec, ox, oy).contains(x, y)

    /** المسافة (بمقياس العرض) من المقبض إلى أقرب نقطة في اللوحة؛ 0 إن كان تحتها. */
    fun gapToPainting(spec: PaintedWindowSpec, ox: Double, oy: Double, aspect: Double): Double {
        val r = paintingRect(spec, ox, oy)
        val dx = maxOf(r.left - spec.handleX, 0.0, spec.handleX - r.right)
        val dy = maxOf(r.top - spec.handleY, 0.0, spec.handleY - r.bottom)
        return hypot(dx, dy / aspect)
    }

    /** المقبض الحقيقي ظاهر حين لا تغطيه اللوحة (بهامش يكفي ليُلمس). */
    fun handleUncovered(spec: PaintedWindowSpec, ox: Double, oy: Double, aspect: Double): Boolean =
        gapToPainting(spec, ox, oy, aspect) >= spec.handleR * 0.9

    /** عند رفع الإصبع: تبقى اللوحة مكانها إن انكشف المقبض، وإلا ترتدّ إلى موضعها. */
    fun staysAside(spec: PaintedWindowSpec, ox: Double, oy: Double, aspect: Double): Boolean =
        handleUncovered(spec, ox, oy, aspect)

    fun hitsRealHandle(x: Double, y: Double, spec: PaintedWindowSpec, ox: Double, oy: Double, aspect: Double): Boolean =
        handleUncovered(spec, ox, oy, aspect) && TouchLogic.distance(x, y, spec.handleX, spec.handleY, aspect) <= spec.handleR

    /** ميل اللوحة المعلّقة بمسمار في أعلاها: تتأرجح مع السحب الأفقي. */
    fun tiltDeg(ox: Double): Float = (ox * 26.0).coerceIn(-16.0, 16.0).toFloat()

    /** مساحة اللمسة العشوائية التي تحلّ المرحلة قبل تحريك اللوحة = 0 (المقبض مغطّى). */
    fun solvableBeforeMoving(spec: PaintedWindowSpec, aspect: Double): Boolean = handleUncovered(spec, 0.0, 0.0, aspect)
}
