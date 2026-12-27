package app.hadsa.domain.motion

import kotlin.math.abs
import kotlin.math.ceil

data class SpringState(val x: Float, val v: Float = 0f)

/**
 * نابض بكتلة 1. [stiffness] الصلابة، [damping] التخميد (أقل من 2√k يعطي ارتدادًا).
 * التكامل بخطوات ثابتة صغيرة فيكون الناتج حتميًا وثابتًا مهما كان معدل الإطارات.
 */
class Spring(private val stiffness: Float = 220f, private val damping: Float = 20f) {
    init {
        require(stiffness > 0f && damping >= 0f)
    }

    fun step(state: SpringState, target: Float, dtMs: Long): SpringState {
        val dt = dtMs.coerceIn(0L, MAX_STEP_MS)
        if (dt == 0L) return state
        val n = ceil(dt.toDouble() / SUB_MS).toInt()
        val h = dt / 1000f / n
        var x = state.x
        var v = state.v
        repeat(n) {
            val a = stiffness * (target - x) - damping * v
            v += a * h
            x += v * h
        }
        return SpringState(x, v)
    }

    fun isSettled(state: SpringState, target: Float, eps: Float = 0.001f): Boolean =
        abs(state.x - target) < eps && abs(state.v) < eps

    private companion object {
        const val SUB_MS = 4.0
        const val MAX_STEP_MS = 100L
    }
}
