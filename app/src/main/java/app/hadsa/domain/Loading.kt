package app.hadsa.domain

import kotlin.random.Random

/** مدة شاشة التحميل: أقل من 5 ثوانٍ دائماً. */
const val LOADING_TOTAL_MS = 4500L

/** كل كم نغيّر المعلومة السفلية. */
const val TIP_INTERVAL_MS = 2000L

// نقاط (الزمن المنقضي، النسبة) تجعل الشريط يتسارع ويتمهل كتحميل حقيقي بدل خط مستقيم.
private val KEYS = listOf(
    0f to 0f, 0.15f to 0.12f, 0.35f to 0.31f, 0.50f to 0.38f,
    0.72f to 0.74f, 0.85f to 0.81f, 1f to 1f,
)

/** نسبة التقدم من 0 إلى 1 عند [elapsedMs]؛ لا تنقص أبداً وتصل 1 عند [totalMs]. */
fun loadingFraction(elapsedMs: Long, totalMs: Long = LOADING_TOTAL_MS): Float {
    require(totalMs > 0)
    val t = (elapsedMs.toFloat() / totalMs).coerceIn(0f, 1f)
    for (i in 1 until KEYS.size) {
        val (t1, p1) = KEYS[i]
        if (t <= t1) {
            val (t0, p0) = KEYS[i - 1]
            return p0 + (p1 - p0) * ((t - t0) / (t1 - t0))
        }
    }
    return 1f
}

fun loadingPercent(elapsedMs: Long, totalMs: Long = LOADING_TOTAL_MS): Int =
    (loadingFraction(elapsedMs, totalMs) * 100f).toInt().coerceIn(0, 100)

/** ترتيب عشوائي للمعلومات؛ بذرة مختلفة في كل تشغيل. */
fun shuffledTipOrder(count: Int, seed: Int): List<Int> {
    require(count > 0)
    return (0 until count).shuffled(Random(seed))
}

/** رقم المعلومة المعروضة عند [elapsedMs]: تتبدّل كل [TIP_INTERVAL_MS] وفق [order]. */
fun tipIndexAt(elapsedMs: Long, order: List<Int>): Int {
    require(order.isNotEmpty())
    val slot = (elapsedMs / TIP_INTERVAL_MS).toInt().coerceAtLeast(0)
    return order[slot % order.size]
}
