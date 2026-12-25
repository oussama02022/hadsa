package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/**
 * «العدسة تكذب»: دائرتان؛ الصغرى تحت عدسة مكبّرة فتبدو أكبر من الأخرى. أزل العدسة ثم المس الأكبر فعلاً.
 * الإحداثيات نسب من العرض/الارتفاع. الدائرة 0 = الكبرى الحقيقية، 1 = الصغرى.
 */
data class LensSpec(
    val bigX: Double, val bigY: Double, val bigR: Double,
    val smallX: Double, val smallY: Double, val smallR: Double,
    val magnify: Double, val lensR: Double,
) {
    /** الدائرة الصغرى تبدو أكبر من الكبرى تحت العدسة (شرط المقلب). */
    val deceives get() = smallR * magnify > bigR && smallR < bigR

    companion object {
        fun from(p: SceneParams) = LensSpec(
            bigX = p.double("bigX", 0.30), bigY = p.double("bigY", 0.46), bigR = p.double("bigR", 0.13),
            smallX = p.double("smallX", 0.70), smallY = p.double("smallY", 0.46), smallR = p.double("smallR", 0.10),
            magnify = p.double("magnify", 1.55), lensR = p.double("lensR", 0.17),
        )
    }
}

sealed interface LensTap {
    object Solved : LensTap
    data class Wrong(val circle: Int) : LensTap
    object None : LensTap
}

object LensLogic {
    const val MIN_Y = 0.12
    const val MAX_Y = 0.80

    fun clampLens(x: Double, y: Double): Pair<Double, Double> = x.coerceIn(0.10, 0.90) to y.coerceIn(MIN_Y, MAX_Y)

    fun onLens(x: Double, y: Double, lx: Double, ly: Double, spec: LensSpec, aspect: Double): Boolean =
        TouchLogic.distance(x, y, lx, ly, aspect) <= spec.lensR

    /** العدسة تغطي الدائرة إن تداخلت معها (تُشوّه ما يُرى منها). */
    fun covers(lx: Double, ly: Double, cx: Double, cy: Double, r: Double, spec: LensSpec, aspect: Double): Boolean =
        TouchLogic.distance(lx, ly, cx, cy, aspect) < spec.lensR + r * 0.5

    fun anyCovered(lx: Double, ly: Double, spec: LensSpec, aspect: Double): Boolean =
        covers(lx, ly, spec.bigX, spec.bigY, spec.bigR, spec, aspect) ||
            covers(lx, ly, spec.smallX, spec.smallY, spec.smallR, spec, aspect)

    fun tap(x: Double, y: Double, lx: Double, ly: Double, spec: LensSpec, aspect: Double): LensTap {
        val inBig = TouchLogic.distance(x, y, spec.bigX, spec.bigY, aspect) <= spec.bigR
        val inSmall = TouchLogic.distance(x, y, spec.smallX, spec.smallY, aspect) <= spec.smallR
        val circle = when { inBig -> 0; inSmall -> 1; else -> return LensTap.None }
        return if (circle == 0 && !anyCovered(lx, ly, spec, aspect)) LensTap.Solved else LensTap.Wrong(circle)
    }
}
