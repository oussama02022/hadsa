package app.hadsa.domain.motion

/** انتقال قيمة من [from] إلى [to] خلال [durationMs] بعد تأخير [delayMs]. بلا حالة: القيمة دالة في الزمن فقط. */
data class Tween(
    val from: Float,
    val to: Float,
    val durationMs: Long,
    val easing: Easing = Easings.OutCubic,
    val delayMs: Long = 0L,
) {
    init {
        require(durationMs >= 0) { "duration must be >= 0" }
        require(delayMs >= 0) { "delay must be >= 0" }
    }

    /** الزمن الكلي (تأخير + مدة). */
    val totalMs: Long get() = delayMs + durationMs

    fun valueAt(tMs: Long): Float {
        val local = tMs - delayMs
        if (local < 0) return from
        if (durationMs == 0L || local >= durationMs) return to
        return from + (to - from) * easing.at(local.toFloat() / durationMs.toFloat())
    }

    fun isDone(tMs: Long): Boolean = tMs >= totalMs
}
