package app.hadsa.domain.scene

import kotlin.math.sin

/**
 * تلميح بصري لطيف يظهر حين يتوقف اللاعب عن التفاعل: لا شيء قبل [delayMs]، ثم يرتفع تدريجياً
 * في 600ms وينبض. أي لمسة تعيد العدّ (يمرّر المشهد وقت آخر لمسة). نتيجته 0..1.
 */
object IdleHint {
    private const val RAMP_MS = 600.0

    fun strength(nowMs: Long, lastActionMs: Long, delayMs: Long): Float {
        val idle = nowMs - lastActionMs - delayMs
        if (idle <= 0L) return 0f
        val ramp = (idle / RAMP_MS).coerceAtMost(1.0)
        val pulse = 0.5 + 0.5 * sin(idle / 260.0)
        return (ramp * (0.35 + 0.65 * pulse)).toFloat()
    }
}
