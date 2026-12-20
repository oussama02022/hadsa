package app.hadsa.domain

/** وصف نقي للاهتزاز (بلا Android) كي تُختبر قواعده: التدرج، والإيقاف الكامل من الإعدادات. */
sealed interface HapticPlan {
    /** نبضة واحدة؛ [amplitude] من 1 إلى 255. */
    data class OneShot(val durationMs: Long, val amplitude: Int) : HapticPlan

    /** تتابع توقف/اهتزاز بلا تكرار. */
    data class Waveform(val timings: List<Long>) : HapticPlan
}

/**
 * خطة الاهتزاز لمستوى القرب [proximity]، أو null إن كان الاهتزاز مُوقَفاً من الإعدادات.
 * الشدة تتصاعد: FAR < NEAR < CLOSE (من [profile])، والنجاح نمط ثابت مميز.
 */
fun hapticPlan(enabled: Boolean, proximity: Proximity, profile: HapticProfile = HapticProfile.DEFAULT): HapticPlan? {
    if (!enabled) return null
    val pulse = profile.pulseFor(proximity)
        ?: return HapticPlan.Waveform(listOf(0L, 40L, 60L, 80L))
    return HapticPlan.OneShot(pulse.durationMs, pulse.amplitude)
}
