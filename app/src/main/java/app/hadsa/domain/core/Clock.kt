package app.hadsa.domain.core

/** ساعة اللعبة. المنطق النقي يستقبل Clock ولا يقرأ الوقت الحقيقي مباشرة. */
interface Clock {
    fun nowMs(): Long
}

/** الساعة الحقيقية (زمن رتيب لا يتأثر بتغيير ساعة الجهاز). */
object SystemClock : Clock {
    override fun nowMs(): Long = System.nanoTime() / 1_000_000L
}

/** ساعة يدوية للاختبارات: الزمن لا يتحرك إلا بـ advance. */
class ManualClock(private var now: Long = 0L) : Clock {
    override fun nowMs(): Long = now

    fun advance(ms: Long) {
        require(ms >= 0) { "cannot go back in time" }
        now += ms
    }
}
