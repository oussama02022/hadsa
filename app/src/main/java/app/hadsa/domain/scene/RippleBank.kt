package app.hadsa.domain.scene

/**
 * موجات اللمس لإطار المشهد: سعة ثابتة بلا تخصيص أثناء الرسم (SCENE_ENGINE §5).
 * الموجة الأقدم تُستبدل عند الامتلاء. الإحداثيات نسبية 0..1، والزمن بالمللي ثانية.
 */
class RippleBank(val capacity: Int = 4, val lifetimeMs: Long = 600) {
    private val xs = FloatArray(capacity)
    private val ys = FloatArray(capacity)
    private val starts = LongArray(capacity) { NONE }
    private var next = 0

    fun add(x: Float, y: Float, nowMs: Long) {
        xs[next] = x; ys[next] = y; starts[next] = nowMs
        next = (next + 1) % capacity
    }

    /** تقدّم الموجة i من 0 إلى 1، أو -1 إن لم تكن فعّالة. */
    fun progress(i: Int, nowMs: Long): Float {
        val s = starts[i]
        if (s == NONE) return -1f
        val age = nowMs - s
        return if (age < 0 || age >= lifetimeMs) -1f else age.toFloat() / lifetimeMs
    }

    fun x(i: Int) = xs[i]
    fun y(i: Int) = ys[i]

    fun anyActive(nowMs: Long): Boolean = (0 until capacity).any { progress(it, nowMs) >= 0f }

    private companion object { const val NONE = Long.MIN_VALUE }
}
