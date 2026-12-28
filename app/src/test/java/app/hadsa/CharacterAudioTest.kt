package app.hadsa

import app.hadsa.domain.audio.SoundDecision
import app.hadsa.domain.audio.SoundPolicy
import app.hadsa.domain.character.CharacterBrain
import app.hadsa.domain.character.Mood
import app.hadsa.domain.core.EventBus
import app.hadsa.domain.core.GameEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterAudioTest {
    @Test
    fun `starts idle then reacts and returns to idle`() {
        val b = CharacterBrain()
        assertEquals(Mood.Idle, b.mood(0))
        b.onEvent(GameEvent.Solved("L", 1), 1000)
        assertEquals(Mood.Happy, b.mood(1100))
        assertEquals(Mood.Happy, b.mood(3499))
        assertEquals(Mood.Idle, b.mood(3500))
    }

    @Test
    fun `lower priority does not override an active higher one`() {
        val b = CharacterBrain()
        b.onEvent(GameEvent.Solved("L", 1), 0)
        b.onEvent(GameEvent.Touched(0f, 0f), 100)
        assertEquals(Mood.Happy, b.mood(200))
        b.onEvent(GameEvent.Failed("L", "x"), 300)
        assertEquals(Mood.Happy, b.mood(400)) // الحزن أدنى من السعادة السارية
    }

    @Test
    fun `higher priority overrides`() {
        val b = CharacterBrain()
        b.onEvent(GameEvent.Touched(0f, 0f), 0)
        assertEquals(Mood.Curious, b.mood(100))
        b.onEvent(GameEvent.HintUsed("L", 1), 200)
        assertEquals(Mood.Thinking, b.mood(300))
    }

    @Test
    fun `falls asleep after silence and any event wakes`() {
        val b = CharacterBrain(sleepAfterMs = 1000)
        assertEquals(Mood.Idle, b.mood(500))
        assertEquals(Mood.Sleepy, b.mood(1000))
        b.onEvent(GameEvent.Touched(0f, 0f), 5000)
        assertEquals(Mood.Curious, b.mood(5100))
        assertEquals(Mood.Idle, b.mood(5800))
        assertEquals(Mood.Sleepy, b.mood(6001))
    }

    @Test
    fun `attach listens to the bus until cancelled`() {
        val bus = EventBus(); var t = 0L
        val b = CharacterBrain()
        val sub = b.attach(bus) { t }
        t = 10; bus.emit(GameEvent.Failed("L", "x"))
        assertEquals(Mood.Sad, b.mood(20))
        sub.cancel()
        assertEquals(0, bus.listenerCount())
    }

    @Test
    fun `sound policy mutes and respects master volume`() {
        val p = SoundPolicy()
        p.muted = true
        assertEquals(SoundDecision.Skip("muted"), p.request("tap", 0))
        p.muted = false; p.masterVolume = 0f
        assertEquals(SoundDecision.Skip("volume"), p.request("tap", 0))
        p.masterVolume = 5f
        assertEquals(SoundDecision.Play("tap", 1f), p.request("tap", 0))
    }

    @Test
    fun `cooldown blocks the same cue but not others`() {
        val p = SoundPolicy(cooldownMs = 100)
        assertTrue(p.request("tap", 0) is SoundDecision.Play)
        assertEquals(SoundDecision.Skip("cooldown"), p.request("tap", 50))
        assertTrue(p.request("win", 50) is SoundDecision.Play)
        assertTrue(p.request("tap", 100) is SoundDecision.Play)
    }

    @Test
    fun `voice cap blocks then frees after duration`() {
        val p = SoundPolicy(maxVoices = 2, cooldownMs = 0, durations = mapOf("long" to 1000L))
        assertTrue(p.request("long", 0) is SoundDecision.Play)
        assertTrue(p.request("long", 1) is SoundDecision.Play)
        assertEquals(SoundDecision.Skip("voices"), p.request("long", 2))
        assertTrue(p.request("long", 1001) is SoundDecision.Play)
    }
}
