package app.hadsa

import app.hadsa.domain.core.EventBus
import app.hadsa.domain.core.GameEvent
import app.hadsa.domain.core.GameSettings
import app.hadsa.domain.reaction.DefaultReactions
import app.hadsa.domain.reaction.HapticKind
import app.hadsa.domain.reaction.Reaction
import app.hadsa.domain.reaction.ReactionMap
import app.hadsa.domain.reaction.ReactionRouter
import app.hadsa.domain.reaction.ReactionSink
import app.hadsa.domain.reaction.VisualKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReactionTest {
    private class Rec : ReactionSink {
        val log = mutableListOf<String>()
        override fun haptic(kind: HapticKind) { log += "h:$kind" }
        override fun sound(cue: String) { log += "s:$cue" }
        override fun visual(kind: VisualKind, x: Float?, y: Float?) { log += "v:$kind:$x:$y" }
    }

    private fun setup(s: GameSettings, map: ReactionMap = DefaultReactions): Triple<EventBus, Rec, ReactionRouter> {
        val bus = EventBus(); val rec = Rec()
        val r = ReactionRouter(bus, rec, { s }, map); r.start()
        return Triple(bus, rec, r)
    }

    @Test
    fun `solved triggers haptic sound and visual`() {
        val (bus, rec, _) = setup(GameSettings())
        bus.emit(GameEvent.Solved("L", 1000))
        assertEquals(listOf("h:Success", "s:win", "v:Burst:null:null"), rec.log)
    }

    @Test
    fun `settings mute sound and haptics`() {
        val (bus, rec, _) = setup(GameSettings(sound = false, haptics = false))
        bus.emit(GameEvent.Solved("L", 1))
        assertEquals(listOf("v:Burst:null:null"), rec.log)
    }

    @Test
    fun `reduce motion drops visuals only`() {
        val (bus, rec, _) = setup(GameSettings(reduceMotion = true))
        bus.emit(GameEvent.Failed("L", "x"))
        assertEquals(listOf("h:Fail", "s:fail"), rec.log)
    }

    @Test
    fun `settings are read live`() {
        var s = GameSettings()
        val bus = EventBus(); val rec = Rec()
        ReactionRouter(bus, rec, { s }).start()
        bus.emit(GameEvent.Touched(1f, 2f))
        s = s.copy(sound = false)
        bus.emit(GameEvent.Touched(1f, 2f))
        assertEquals(listOf("h:Tick", "s:tap", "h:Tick"), rec.log)
    }

    @Test
    fun `custom map replaces defaults and visual uses touch position`() {
        val map = ReactionMap { e ->
            if (e is GameEvent.Touched) listOf(Reaction.Visual(VisualKind.Sparkle)) else emptyList()
        }
        val (bus, rec, _) = setup(GameSettings(), map)
        bus.emit(GameEvent.Touched(3f, 4f))
        bus.emit(GameEvent.Solved("L", 1))
        assertEquals(listOf("v:Sparkle:3.0:4.0"), rec.log)
    }

    @Test
    fun `stop unsubscribes and start is idempotent`() {
        val bus = EventBus(); val rec = Rec()
        val r = ReactionRouter(bus, rec, { GameSettings() })
        r.start(); r.start()
        assertEquals(1, bus.listenerCount())
        r.stop()
        assertEquals(0, bus.listenerCount())
        bus.emit(GameEvent.Touched(0f, 0f))
        assertTrue(rec.log.isEmpty())
    }
}

class HapticPlansTest {
    @Test
    fun `every haptic kind has a valid plan`() {
        for (k in app.hadsa.domain.reaction.HapticKind.values()) {
            when (val p = app.hadsa.domain.reaction.hapticPlanFor(k)) {
                is app.hadsa.domain.HapticPlan.OneShot -> {
                    assertTrue(p.durationMs > 0); assertTrue(p.amplitude in 1..255)
                }
                is app.hadsa.domain.HapticPlan.Waveform -> {
                    assertTrue(p.timings.size >= 2); assertTrue(p.timings.all { it >= 0 })
                }
            }
        }
    }

    @Test
    fun `success and fail feel different`() {
        assertTrue(
            app.hadsa.domain.reaction.hapticPlanFor(app.hadsa.domain.reaction.HapticKind.Success) !=
                app.hadsa.domain.reaction.hapticPlanFor(app.hadsa.domain.reaction.HapticKind.Fail),
        )
    }
}
