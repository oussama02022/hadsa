package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import kotlin.math.exp

/**
 * «عين الباب»: الغرفة خلف الباب مظلمة، وبقعة ضوء تتبع الإصبع تكشف ما خلفه. على لوح ثلاثة خطّافات:
 * حدوة وقبعة ومفتاح. الحل: ارفع إصبعك والبقعة فوق المفتاح. الإحداثيات نسب (y بنسبة الارتفاع).
 */
data class PeepholeSpec(
    val keyHook: Int,
    val lightRadius: Double,
    val hookRadius: Double,
    val plankY: Double,
) {
    companion object {
        const val HOOKS = 3
        fun from(p: SceneParams) = PeepholeSpec(
            keyHook = p.int("keyHook", 2).coerceIn(0, HOOKS - 1),
            lightRadius = p.double("lightRadius", 0.17),
            hookRadius = p.double("hookRadius", 0.075),
            plankY = p.double("plankY", 0.36),
        )
    }
}

sealed interface PeepRelease {
    object Key : PeepRelease
    data class Decoy(val hook: Int) : PeepRelease
    object Miss : PeepRelease
}

object PeepholeLogic {
    private val hookXs = doubleArrayOf(0.58, 0.71, 0.84)

    fun hookX(i: Int): Double = hookXs[i]

    /** هل الغرض (x,y) داخل بقعة الضوء المتمركزة في (lx,ly)؟ */
    fun lit(x: Double, y: Double, lx: Double, ly: Double, spec: PeepholeSpec, aspect: Double): Boolean =
        TouchLogic.distance(x, y, lx, ly, aspect) <= spec.lightRadius

    fun hookY(spec: PeepholeSpec): Double = spec.plankY + 0.06

    /** ماذا يحدث عند رفع الإصبع وبقعة الضوء في (lx,ly)؟ يلزم أن يكون الغرض مضاءً ومقصوداً. */
    fun release(lx: Double, ly: Double, spec: PeepholeSpec, aspect: Double): PeepRelease {
        var best = -1
        var bestD = Double.MAX_VALUE
        for (i in 0 until PeepholeSpec.HOOKS) {
            val d = TouchLogic.distance(lx, ly, hookX(i), hookY(spec), aspect)
            if (d <= spec.hookRadius && d < bestD) { best = i; bestD = d }
        }
        return when {
            best < 0 -> PeepRelease.Miss
            best == spec.keyHook -> PeepRelease.Key
            else -> PeepRelease.Decoy(best)
        }
    }

    /** تنعيم حركة البقعة خلف الإصبع (أسّي): يقترب من الهدف بنسبة تعتمد على الزمن لا على معدل الإطارات. */
    fun follow(cur: Double, target: Double, dtMs: Long, speed: Double = 0.018): Double {
        val k = 1.0 - exp(-speed * dtMs)
        return cur + (target - cur) * k
    }

    /** نسبة مساحة اللوحة التي يحلّ فيها رفع عشوائي: لاختبار أن الحل ليس عشوائياً. */
    fun solveAreaFraction(spec: PeepholeSpec, aspect: Double): Double {
        val rNormW = spec.hookRadius
        val rNormH = spec.hookRadius / aspect
        return Math.PI * rNormW * rNormH
    }
}
