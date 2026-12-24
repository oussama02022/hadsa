package app.hadsa.domain.scene

import app.hadsa.domain.SceneParams

/**
 * «جرس لا يُضغط»: الباب مغلق وكل لمسة تُغضب الجرس. الحل ألا تلمس شيئاً [waitMs] فيفتح الباب.
 * الزمن بالمللي ثانية من ساعة إطارات رتيبة (لا تُمرَّر ساعة الجدار).
 */
data class SilentBellSpec(val waitMs: Long, val angerPerTouch: Double, val angerDecayPerSec: Double) {
    companion object {
        fun from(p: SceneParams) = SilentBellSpec(
            waitMs = p.int("waitMs", 5000).toLong().coerceAtLeast(500),
            angerPerTouch = p.double("angerPerTouch", 0.25),
            angerDecayPerSec = p.double("angerDecayPerSec", 0.2),
        )
    }
}

/** آخر لمسة (أو بداية المشهد) وعدد اللمسات والغضب الحالي 0..1. */
data class SilentBellState(val lastTouchMs: Long, val touches: Int = 0, val anger: Double = 0.0, val angerAtMs: Long = lastTouchMs)

object SilentBellLogic {
    fun start(nowMs: Long) = SilentBellState(lastTouchMs = nowMs)

    /** الغضب بعد تلاشٍ بطيء حتى [nowMs]. */
    fun angerAt(st: SilentBellState, nowMs: Long, s: SilentBellSpec): Double {
        val dt = ((nowMs - st.angerAtMs).coerceAtLeast(0L)) / 1000.0
        return (st.anger - s.angerDecayPerSec * dt).coerceIn(0.0, 1.0)
    }

    /** لمسة: تعيد العدّ من الصفر وتزيد الغضب. */
    fun touch(st: SilentBellState, nowMs: Long, s: SilentBellSpec): SilentBellState {
        val a = (angerAt(st, nowMs, s) + s.angerPerTouch).coerceAtMost(1.0)
        return SilentBellState(lastTouchMs = nowMs, touches = st.touches + 1, anger = a, angerAtMs = nowMs)
    }

    fun idleMs(st: SilentBellState, nowMs: Long): Long = (nowMs - st.lastTouchMs).coerceAtLeast(0L)

    fun opens(st: SilentBellState, nowMs: Long, s: SilentBellSpec): Boolean = idleMs(st, nowMs) >= s.waitMs

    /** تقدّم الانتظار 0..0.99 (للقرب والاهتزاز الهادئ)، و1 عند الفتح. */
    fun progress(st: SilentBellState, nowMs: Long, s: SilentBellSpec): Float =
        if (opens(st, nowMs, s)) 1f else (idleMs(st, nowMs).toDouble() / s.waitMs).coerceIn(0.0, 0.99).toFloat()
}
