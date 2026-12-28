package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic

/**
 * «القط والفأر»: القط نائم فوق المفتاح. أمسك الفأر واسحبه؛ يستيقظ القط ويلاحقه (أبطأ من إصبعك).
 * إذا أفلتَّ الفأر بعيداً يذهب القط يلعب به نحو ثانيتين ثم يعود إلى المفتاح وينام. المس المفتاح
 * في تلك الفرصة وهو بعيد. لمس المفتاح والقط قريب = مخلب. لا حلّ دون الفأر (النائم لا يتحرك أبداً).
 * الإحداثيات نسب (x من العرض، y من الارتفاع)؛ المسافات بوحدة العرض عبر TouchLogic.distance.
 */
data class CatMouseSpec(
    val keyX: Double, val keyY: Double, val mouseX: Double, val mouseY: Double,
    val chaseSpeed: Double, val returnSpeed: Double, val playSec: Double, val guardR: Double,
) {
    companion object {
        fun from(p: SceneParams) = CatMouseSpec(
            keyX = p.double("keyX", 0.70), keyY = p.double("keyY", 0.76),
            mouseX = p.double("mouseX", 0.16), mouseY = p.double("mouseY", 0.89),
            chaseSpeed = p.double("chaseSpeed", 0.42), returnSpeed = p.double("returnSpeed", 0.55),
            playSec = p.double("playSec", 2.2), guardR = p.double("guardR", 0.25),
        )
    }
}

enum class CatPhase { Asleep, Chasing, Playing, Returning }

data class CatState(
    val phase: CatPhase,
    val catX: Double, val catY: Double,
    val timer: Double = 0.0, // ثوانٍ منذ بدء اللعب
)

sealed interface KeyTap {
    object Taken : KeyTap
    object Swiped : KeyTap
}

object CatMouseLogic {
    const val REACH = 0.07
    const val ARRIVE = 0.02
    /** أدنى مسافة بين الفأر والقط تُعدّ إمساكاً به (يمنع حل اللعبة بلمس الفأر أمام القط). */
    fun start(spec: CatMouseSpec) = CatState(CatPhase.Asleep, spec.keyX, spec.keyY - 0.01)

    fun grabMouse(s: CatState): CatState =
        if (s.phase == CatPhase.Chasing) s else s.copy(phase = CatPhase.Chasing, timer = 0.0)

    private fun toward(x: Double, y: Double, tx: Double, ty: Double, step: Double, aspect: Double): Pair<Double, Double> {
        val d = TouchLogic.distance(x, y, tx, ty, aspect)
        if (d <= step || d == 0.0) return tx to ty
        val k = step / d
        return x + (tx - x) * k to y + (ty - y) * k
    }

    fun step(s: CatState, dtSec: Double, mx: Double, my: Double, spec: CatMouseSpec, aspect: Double): CatState = when (s.phase) {
        CatPhase.Asleep -> s
        CatPhase.Chasing -> {
            val (nx, ny) = toward(s.catX, s.catY, mx, my, spec.chaseSpeed * dtSec, aspect)
            if (TouchLogic.distance(nx, ny, mx, my, aspect) <= REACH) CatState(CatPhase.Playing, nx, ny, 0.0)
            else s.copy(catX = nx, catY = ny)
        }
        CatPhase.Playing -> {
            val t = s.timer + dtSec
            if (t >= spec.playSec) CatState(CatPhase.Returning, s.catX, s.catY, 0.0) else s.copy(timer = t)
        }
        CatPhase.Returning -> {
            val (nx, ny) = toward(s.catX, s.catY, spec.keyX, spec.keyY - 0.01, spec.returnSpeed * dtSec, aspect)
            if (TouchLogic.distance(nx, ny, spec.keyX, spec.keyY - 0.01, aspect) <= ARRIVE) CatState(CatPhase.Asleep, spec.keyX, spec.keyY - 0.01)
            else s.copy(catX = nx, catY = ny)
        }
    }

    fun keyTap(s: CatState, spec: CatMouseSpec, aspect: Double): KeyTap {
        if (s.phase == CatPhase.Asleep) return KeyTap.Swiped
        val d = TouchLogic.distance(s.catX, s.catY, spec.keyX, spec.keyY, aspect)
        return if (d >= spec.guardR) KeyTap.Taken else KeyTap.Swiped
    }

    /** الفأر قابل للإمساك به؟ (الفأر لا يُمسك إن كان القط يلعب به الآن.) */
    fun canGrab(s: CatState) = s.phase != CatPhase.Playing

    /** هل القط يُخفي المفتاح (يغطيه)؟ يُرسم المفتاح تحته ويظهر حين يبتعد. */
    fun covers(s: CatState, spec: CatMouseSpec, aspect: Double) =
        TouchLogic.distance(s.catX, s.catY, spec.keyX, spec.keyY, aspect) < 0.10
}
