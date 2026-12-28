package app.hadsa

import app.hadsa.domain.Proximity
import app.hadsa.domain.scene.MascotLook
import app.hadsa.domain.scene.MascotMood
import app.hadsa.domain.scene.moodFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MascotMoodTest {
    @Test fun proximityMapsToMood() {
        assertEquals(MascotMood.Calm, moodFor(null, false))
        assertEquals(MascotMood.Calm, moodFor(Proximity.FAR, false))
        assertEquals(MascotMood.Surprised, moodFor(Proximity.NEAR, false))
        assertEquals(MascotMood.Excited, moodFor(Proximity.CLOSE, false))
        assertEquals(MascotMood.Happy, moodFor(Proximity.HIT, false))
    }

    @Test fun solvedAlwaysHappy() {
        assertEquals(MascotMood.Happy, moodFor(Proximity.FAR, true))
    }

    @Test fun excitementRisesWithCloseness() {
        val c = MascotLook.of(MascotMood.Calm)
        val s = MascotLook.of(MascotMood.Surprised)
        val e = MascotLook.of(MascotMood.Excited)
        assertTrue(c.marks < s.marks && s.marks < e.marks)
        assertTrue(c.bulb < s.bulb && s.bulb < e.bulb)
    }

    @Test fun showcaseKeepsFullLegacyAnimation() {
        val l = MascotLook.of(MascotMood.Showcase)
        assertEquals(1f, l.marks, 0f)
        assertEquals(1f, l.bulb, 0f)
        assertTrue(l.questions)
    }
}
