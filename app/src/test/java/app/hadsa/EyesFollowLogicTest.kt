package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.EyesFollowLogic
import app.hadsa.domain.scene.EyesFollowSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EyesFollowLogicTest {
    private val s = EyesFollowSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun onlyTrackerReactsToFinger() {
        val a = 0.1 to 0.9
        val b = 0.9 to 0.9
        for (i in 0 until EyesFollowSpec.COUNT) {
            assertEquals("اللوحة $i", i == s.tracker, EyesFollowLogic.reacts(i, s, a, b, aspect))
        }
    }

    @Test fun trackerLooksTowardFingerAndIsBounded() {
        val c = EyesFollowLogic.center(s.tracker)
        val right = EyesFollowLogic.pupil(s.tracker, s, c.first + 0.4, c.second, aspect)
        val left = EyesFollowLogic.pupil(s.tracker, s, c.first - 0.4, c.second, aspect)
        assertTrue(right.first > 0.9 && left.first < -0.9)
        val near = EyesFollowLogic.pupil(s.tracker, s, c.first + 0.01, c.second, aspect)
        assertTrue(near.first in 0.0..0.3)
        assertEquals(0.0 to 0.0, EyesFollowLogic.pupil(s.tracker, s, null, null, aspect))
    }

    @Test fun framesHitAndDoNotOverlap() {
        for (i in 0 until EyesFollowSpec.COUNT) {
            val c = EyesFollowLogic.center(i)
            assertEquals(i, EyesFollowLogic.frameAt(c.first, c.second, s, aspect))
        }
        assertEquals(-1, EyesFollowLogic.frameAt(0.02, 0.95, s, aspect))
        assertEquals(1f, EyesFollowLogic.nearness(s.tracker, s), 0f)
        assertTrue(EyesFollowLogic.nearness((s.tracker + 1) % 5, s) < 1f)
        assertFalse(EyesFollowLogic.nearness(-1, s) >= 0.45f)
    }

    @Test fun realLevelParses() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s119.json").readText(Charsets.UTF_8), "ar")
        assertEquals("eyes_follow", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val sp = EyesFollowSpec.from(l.scene!!.params)
        assertTrue(sp.frameRadius >= 0.055)
    }
}
