package app.hadsa.domain.core

/** أحداث عامة تتبادلها الأنظمة عبر EventBus. لا تحمل مراجع واجهة. */
sealed interface GameEvent {
    data class Solved(val levelId: String, val ms: Long) : GameEvent
    data class Failed(val levelId: String, val reason: String) : GameEvent
    data class HintUsed(val levelId: String, val tier: Int) : GameEvent
    data class Touched(val x: Float, val y: Float) : GameEvent
}
