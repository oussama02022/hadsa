package app.hadsa.domain.reaction

import app.hadsa.domain.core.EventBus
import app.hadsa.domain.core.GameEvent
import app.hadsa.domain.core.GameSettings

/** نبضة اهتزاز مجرّدة؛ التنفيذ الفعلي في طبقة المنصة. */
enum class HapticKind { Tick, Soft, Success, Fail }

/** تأثير بصري مجرّد (اسم يفسّره العرض: جسيمات، اهتزاز الشاشة، وميض...). */
enum class VisualKind { Sparkle, Burst, Shake, Pulse }

sealed interface Reaction {
    data class Haptic(val kind: HapticKind) : Reaction
    data class Sound(val cue: String) : Reaction
    data class Visual(val kind: VisualKind, val x: Float? = null, val y: Float? = null) : Reaction
}

/** وجهة التنفيذ. تُنفَّذ في طبقة المنصة (اهتزاز، SoundPool، Compose). */
interface ReactionSink {
    fun haptic(kind: HapticKind)
    fun sound(cue: String)
    fun visual(kind: VisualKind, x: Float?, y: Float?)
}

/** جدول: حدث ← تفاعلات. يمكن استبداله لكل عالم/لغز بلا لمس الأنظمة الأخرى. */
fun interface ReactionMap {
    fun reactionsFor(event: GameEvent): List<Reaction>
}

object DefaultReactions : ReactionMap {
    override fun reactionsFor(event: GameEvent): List<Reaction> = when (event) {
        is GameEvent.Touched -> listOf(Reaction.Haptic(HapticKind.Tick), Reaction.Sound("tap"))
        is GameEvent.Solved -> listOf(
            Reaction.Haptic(HapticKind.Success), Reaction.Sound("win"), Reaction.Visual(VisualKind.Burst),
        )
        is GameEvent.Failed -> listOf(
            Reaction.Haptic(HapticKind.Fail), Reaction.Sound("fail"), Reaction.Visual(VisualKind.Shake),
        )
        is GameEvent.HintUsed -> listOf(Reaction.Haptic(HapticKind.Soft), Reaction.Sound("hint"), Reaction.Visual(VisualKind.Pulse))
    }
}

/**
 * يستمع إلى EventBus ويوزّع التفاعلات على [ReactionSink] مع احترام الإعدادات:
 * الصوت والاهتزاز يُحجبان إن أُغلقا، والتأثيرات البصرية تُحجب مع تقليل الحركة.
 * [settings] دالة لتُقرأ القيمة الحالية في كل حدث (تتغير أثناء اللعب).
 */
class ReactionRouter(
    private val bus: EventBus,
    private val sink: ReactionSink,
    private val settings: () -> GameSettings,
    private val map: ReactionMap = DefaultReactions,
) {
    private var sub: EventBus.Subscription? = null

    fun start() {
        if (sub != null) return
        sub = bus.on(GameEvent::class.java) { dispatch(it) }
    }

    fun stop() { sub?.cancel(); sub = null }

    fun dispatch(event: GameEvent) {
        val s = settings()
        for (r in map.reactionsFor(event)) {
            when (r) {
                is Reaction.Haptic -> if (s.haptics) sink.haptic(r.kind)
                is Reaction.Sound -> if (s.sound) sink.sound(r.cue)
                is Reaction.Visual -> if (!s.reduceMotion) {
                    val e = event
                    val x = r.x ?: (e as? GameEvent.Touched)?.x
                    val y = r.y ?: (e as? GameEvent.Touched)?.y
                    sink.visual(r.kind, x, y)
                }
            }
        }
    }
}
