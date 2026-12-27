package app.hadsa.domain.puzzle

import app.hadsa.domain.core.EventBus
import app.hadsa.domain.core.GameEvent

/** ثلاث درجات: تنبيه عام، تضييق، كشف. + جملة «آها» تُعرض بعد الحل لتشرح الفكرة. */
data class HintSet(
    val nudge: String,
    val narrow: String,
    val reveal: String,
    val ahaLine: String,
) {
    init {
        require(listOf(nudge, narrow, reveal, ahaLine).all { it.isNotBlank() }) { "كل تلميح يجب ألا يكون فارغًا" }
        require(nudge != narrow && narrow != reveal) { "التلميحات يجب أن تختلف" }
    }

    fun forTier(tier: Int): String = when (tier) {
        1 -> nudge
        2 -> narrow
        else -> reveal
    }
}

/**
 * يتتبّع الدرجة المستعملة ويبثّ HintUsed. كل طلب يرفع الدرجة حتى 3 ثم يعيد الأخيرة دون بث جديد.
 * الاستحقاق (إعلان/عملات) ليس مسؤوليته: يستمع النظام الاقتصادي للحدث.
 */
class HintController(
    private val levelId: String,
    private val hints: HintSet,
    private val bus: EventBus? = null,
) {
    var tier: Int = 0
        private set

    fun next(): String {
        if (tier < MAX_TIER) {
            tier++
            bus?.emit(GameEvent.HintUsed(levelId, tier))
        }
        return hints.forTier(tier)
    }

    fun reset() { tier = 0 }

    companion object { const val MAX_TIER = 3 }
}
