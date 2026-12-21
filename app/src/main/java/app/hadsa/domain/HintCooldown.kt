package app.hadsa.domain

/** ساعة أحادية الاتجاه بالميلي ثانية (في التطبيق: `SystemClock.elapsedRealtime()`). تُحقن لكي يبقى المنطق قابلاً للاختبار. */
fun interface MonotonicClock {
    fun nowMs(): Long
}

/** الميلي ثواني إلى ثوانٍ صحيحة بالتقريب لأعلى (للعرض: 1 ms ← 1 ث، 0 ← 0). */
fun ceilSeconds(ms: Long): Int = if (ms <= 0L) 0 else ((ms + 999L) / 1000L).toInt()

/** مهلات تلميحات مرحلة فيها [hintCount] تلميحاً: القيم الافتراضية ثم تكرار آخرها إن زاد العدد. */
fun cooldownsFor(hintCount: Int): List<Long> =
    List(hintCount.coerceAtLeast(1)) { HintCooldown.DEFAULT_COOLDOWNS_MS.getOrElse(it) { HintCooldown.DEFAULT_COOLDOWNS_MS.last() } }

/**
 * مهلة التلميحات المتدرجة (T-216، انظر `docs/ECONOMY.md` القسم 3).
 *
 * - التلميح الأول متاح فوراً دائماً.
 * - التلميح ذو الفهرس `i` يتاح بعد `cooldownsMs[i]` من **لحظة ظهور التلميح السابق**.
 * - المهلة **ثابتة ولا تتأثر باللمسات** (هذا النموذج هو البديل الثاني في ECONOMY.md؛
 *   القرار النهائي يُحسم في جلسة G1/G2 وقد يعدّل هذا المنطق).
 * - القيم تُمرَّر من الخارج (لا أرقام مدفونة في الواجهة)، والافتراضي هو [DEFAULT_COOLDOWNS_MS]،
 *   وستُقرأ لاحقاً من `economy.json` (T-502).
 *
 * الكائن لحظي (لمرحلة واحدة)؛ يُنشأ واحد جديد عند بدء كل مرحلة أو يُستدعى [reset].
 */
class HintCooldown(
    private val clock: MonotonicClock,
    private val cooldownsMs: List<Long> = DEFAULT_COOLDOWNS_MS,
) {
    init {
        require(cooldownsMs.isNotEmpty()) { "cooldownsMs must not be empty" }
        require(cooldownsMs.first() == 0L) { "the first hint must be free immediately" }
        require(cooldownsMs.all { it >= 0L }) { "cooldowns must not be negative" }
    }

    /** عدد التلميحات الكلي للمرحلة. */
    val totalHints: Int get() = cooldownsMs.size

    /** عدد التلميحات التي ظهرت فعلاً. */
    var revealedCount: Int = 0
        private set

    private var lastRevealedAtMs: Long = 0L

    /** هل ظهرت كل التلميحات. */
    val allRevealed: Boolean get() = revealedCount >= totalHints

    /**
     * الميلي ثواني المتبقية حتى يتاح التلميح التالي، أو `0` إن كان متاحاً الآن،
     * أو `null` إن ظهرت كل التلميحات. الساعة إن رجعت للخلف تُعامَل كأن لم يمرّ أي وقت.
     */
    fun remainingMs(): Long? {
        if (allRevealed) return null
        if (revealedCount == 0) return 0L
        val elapsed = (clock.nowMs() - lastRevealedAtMs).coerceAtLeast(0L)
        return (cooldownsMs[revealedCount] - elapsed).coerceAtLeast(0L)
    }

    /** هل يمكن إظهار التلميح التالي الآن. */
    fun canReveal(): Boolean = remainingMs() == 0L

    /** يُظهِر التلميح التالي إن كان متاحاً، ويُرجع `true`، وإلا لا يغيّر شيئاً ويُرجع `false`. */
    fun reveal(): Boolean {
        if (!canReveal()) return false
        revealedCount += 1
        lastRevealedAtMs = clock.nowMs()
        return true
    }

    /** يعيد الحالة لبداية مرحلة جديدة. */
    fun reset() {
        revealedCount = 0
        lastRevealedAtMs = 0L
    }

    companion object {
        /** من `docs/ECONOMY.md` القسم 3: فوراً، ثم 20 ثانية، ثم 30 ثانية. فرضيات تُعايَر. */
        val DEFAULT_COOLDOWNS_MS: List<Long> = listOf(0L, 20_000L, 30_000L)
    }
}
