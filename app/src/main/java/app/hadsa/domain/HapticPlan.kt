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
 * الشدة تتصاعد: FAR < NEAR < CLOSE، والنجاح نمط مميز.
 */
fun hapticPlan(enabled: Boolean, proximity: Proximity): HapticPlan? {
    if (!enabled) return null
    return when (proximity) {
        Proximity.FAR -> HapticPlan.OneShot(15, 40)
        Proximity.NEAR -> HapticPlan.OneShot(30, 110)
        Proximity.CLOSE -> HapticPlan.OneShot(55, 190)
        Proximity.HIT -> HapticPlan.Waveform(listOf(0L, 40L, 60L, 80L))
    }
}
