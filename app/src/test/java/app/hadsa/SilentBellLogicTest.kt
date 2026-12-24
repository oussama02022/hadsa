package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.SilentBellLogic
import app.hadsa.domain.scene.SilentBellSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SilentBellLogicTest {
    private val spec = SilentBellSpec.from(SceneParams())

    @Test fun opensOnlyAfterFullIdleWait() {
        val st = SilentBellLogic.start(1000)
        assertFalse(SilentBellLogic.opens(st, 1000 + spec.waitMs - 1, spec))
        assertTrue(SilentBellLogic.opens(st, 1000 + spec.waitMs, spec))
    }

    @Test fun touchResetsTheWaitAndCountsTouches() {
        var st = SilentBellLogic.start(0)
        st = SilentBellLogic.touch(st, 4000, spec)
        assertEquals(1, st.touches)
        assertFalse(SilentBellLogic.opens(st, 4000 + spec.waitMs - 1, spec))
        assertTrue(SilentBellLogic.opens(st, 4000 + spec.waitMs, spec))
    }

    @Test fun angerRisesPerTouchCapsAtOneAndDecays() {
        var st = SilentBellLogic.start(0)
        repeat(10) { st = SilentBellLogic.touch(st, 100L * (it + 1), spec) }
        assertEquals(1.0, SilentBellLogic.angerAt(st, 1000, spec), 1e-9)
        val later = SilentBellLogic.angerAt(st, 1000 + 2000, spec)
        assertTrue(later < 1.0 && later > 0.0)
        assertEquals(0.0, SilentBellLogic.angerAt(st, 1000 + 60000, spec), 0.0)
    }

    @Test fun progressRisesToOneOnlyWhenOpen() {
        val st = SilentBellLogic.start(0)
        assertEquals(0f, SilentBellLogic.progress(st, 0, spec), 0f)
        val mid = SilentBellLogic.progress(st, spec.waitMs / 2, spec)
        assertTrue(mid > 0.4f && mid < 0.6f)
        assertTrue(SilentBellLogic.progress(st, spec.waitMs - 1, spec) < 1f)
        assertEquals(1f, SilentBellLogic.progress(st, spec.waitMs, spec), 0f)
    }

    @Test fun backwardsClockNeverOpensEarly() {
        val st = SilentBellLogic.start(5000)
        assertEquals(0L, SilentBellLogic.idleMs(st, 100))
        assertFalse(SilentBellLogic.opens(st, 100, spec))
    }

    @Test fun realLevelWaitIsPlayable() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s011.json").readText(Charsets.UTF_8), "ar")
        assertEquals("silent_bell", l.scene!!.id)
        val s = SilentBellSpec.from(l.scene!!.params)
        assertEquals(5000L, s.waitMs)
    }
}
