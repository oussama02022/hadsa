package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.BreathingPillowLogic
import app.hadsa.domain.scene.BreathingPillowSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BreathingPillowLogicTest {
    private val s = BreathingPillowSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun pillowsAreHitAtCenters() {
        for (i in 0 until BreathingPillowSpec.COUNT) {
            val c = BreathingPillowLogic.center(i)
            assertEquals(i, BreathingPillowLogic.pillowAt(c.first, c.second, s, aspect))
        }
        assertEquals(-1, BreathingPillowLogic.pillowAt(0.5, 0.95, s, aspect))
    }

    @Test fun onlyCatPillowTremblesAndRevealsAfterHold() {
        for (i in 0 until BreathingPillowSpec.COUNT) {
            val t = BreathingPillowLogic.tremor(i, s.holdMs, s)
            assertEquals(i == s.catIndex, t > 0f)
            assertEquals(i == s.catIndex, BreathingPillowLogic.revealed(i, s.holdMs, s))
        }
        assertFalse(BreathingPillowLogic.revealed(s.catIndex, s.holdMs - 1, s))
        assertEquals(0f, BreathingPillowLogic.tremor(s.catIndex, 0, s), 0f)
    }

    @Test fun tremorGrowsAndNearnessIsOneOnlyAtReveal() {
        val a = BreathingPillowLogic.tremor(s.catIndex, 100, s)
        val b = BreathingPillowLogic.tremor(s.catIndex, 700, s)
        assertTrue(b > a)
        assertTrue(BreathingPillowLogic.nearness(s.catIndex, s.holdMs - 1, s) < 1f)
        assertEquals(1f, BreathingPillowLogic.nearness(s.catIndex, s.holdMs, s), 0f)
        val other = (s.catIndex + 1) % BreathingPillowSpec.COUNT
        assertTrue(BreathingPillowLogic.nearness(other, 5000, s) < 1f)
    }

    @Test fun realLevelParses() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s113.json").readText(Charsets.UTF_8), "ar")
        assertEquals("breathing_pillow", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        assertTrue(BreathingPillowSpec.from(l.scene!!.params).radius >= 0.055)
    }
}
