package app.hadsa.domain

/** نبضة اهتزاز واحدة. القيم خارج النطاق ترفضها الإنشاء كي لا تصل لـ Android. */
data class Pulse(val durationMs: Long, val amplitude: Int) {
    init {
        require(durationMs in 1..MAX_DURATION_MS) { "المدة خارج المدى: $durationMs" }
        require(amplitude in 1..255) { "الشدة خارج المدى: $amplitude" }
    }

    companion object {
        const val MAX_DURATION_MS = 300L
    }
}

/**
 * جدول القرب ← نبضة (قابل للتعديل من لوحة المعايرة في debug).
 * نمط النجاح (HIT) ثابت ولا يُعايَر هنا.
 */
data class HapticProfile(val far: Pulse, val near: Pulse, val close: Pulse) {

    /** نبضة هذا المستوى، أو null لـ HIT لأنه نمط ثابت وليس نبضة. */
    fun pulseFor(proximity: Proximity): Pulse? = when (proximity) {
        Proximity.FAR -> far
        Proximity.NEAR -> near
        Proximity.CLOSE -> close
        Proximity.HIT -> null
    }

    fun with(proximity: Proximity, pulse: Pulse): HapticProfile = when (proximity) {
        Proximity.FAR -> copy(far = pulse)
        Proximity.NEAR -> copy(near = pulse)
        Proximity.CLOSE -> copy(close = pulse)
        Proximity.HIT -> this
    }

    /** نص قابل للنسخ ليسجّله المالك: far=15ms/40 near=30ms/110 close=55ms/190 */
    fun asText(): String =
        "far=${far.durationMs}ms/${far.amplitude} near=${near.durationMs}ms/${near.amplitude} close=${close.durationMs}ms/${close.amplitude}"

    companion object {
        /** القيم الافتراضية (هي نفسها التي كانت مكتوبة في Haptics قبل T-106). */
        val DEFAULT = HapticProfile(far = Pulse(15, 40), near = Pulse(30, 110), close = Pulse(55, 190))
    }
}
