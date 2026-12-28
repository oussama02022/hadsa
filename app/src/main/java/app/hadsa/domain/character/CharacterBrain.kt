package app.hadsa.domain.character

import app.hadsa.domain.core.EventBus
import app.hadsa.domain.core.GameEvent

enum class Mood { Idle, Curious, Happy, Sad, Thinking, Sleepy }

/**
 * دماغ الشخصية: حالة مزاجية تُشتق من الأحداث والزمن. بلا ساعة: الزمن يُمرَّر.
 * الأولوية: Happy > Sad > Thinking > Curious؛ حالة مؤقتة لا تحل محل أعلى منها وهي سارية.
 * بعد [sleepAfterMs] دون أي حدث تنام، وأي حدث يوقظها.
 */
class CharacterBrain(
    private val sleepAfterMs: Long = 20_000L,
    private val happyMs: Long = 2_500L,
    private val sadMs: Long = 1_800L,
    private val thinkingMs: Long = 2_000L,
    private val curiousMs: Long = 600L,
) {
    private var temp: Mood = Mood.Idle
    private var tempUntil = 0L
    private var lastEventAt = 0L

    /** المزاج عند [nowMs]. */
    fun mood(nowMs: Long): Mood {
        if (temp != Mood.Idle && nowMs < tempUntil) return temp
        return if (nowMs - lastEventAt >= sleepAfterMs) Mood.Sleepy else Mood.Idle
    }

    fun onEvent(event: GameEvent, nowMs: Long) {
        lastEventAt = nowMs
        val (m, d) = when (event) {
            is GameEvent.Solved -> Mood.Happy to happyMs
            is GameEvent.Failed -> Mood.Sad to sadMs
            is GameEvent.HintUsed -> Mood.Thinking to thinkingMs
            is GameEvent.Touched -> Mood.Curious to curiousMs
        }
        val active = temp != Mood.Idle && nowMs < tempUntil
        if (!active || priority(m) >= priority(temp)) {
            temp = m
            tempUntil = nowMs + d
        }
    }

    /** يربط الدماغ بالناقل؛ [now] تعطي الزمن الحالي. يرجع مقبض الإلغاء. */
    fun attach(bus: EventBus, now: () -> Long): EventBus.Subscription =
        bus.on(GameEvent::class.java) { onEvent(it, now()) }

    private fun priority(m: Mood): Int = when (m) {
        Mood.Happy -> 4
        Mood.Sad -> 3
        Mood.Thinking -> 2
        Mood.Curious -> 1
        else -> 0
    }
}
