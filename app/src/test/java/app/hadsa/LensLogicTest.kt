package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.LensLogic
import app.hadsa.domain.scene.LensSpec
import app.hadsa.domain.scene.LensTap
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LensLogicTest {
    private val s = LensSpec.from(SceneParams())
    private val a = 0.75

    @Test fun lensMakesSmallLookBiggerButItIsNot() {
        assertTrue(s.deceives)
    }

    @Test fun tapsWhileLensCoversNeverSolve() {
        // العدسة فوق الصغرى (الوضع الابتدائي): لا حلّ بأي لمسة.
        assertEquals(LensTap.Wrong(0), LensLogic.tap(s.bigX, s.bigY, s.smallX, s.smallY, s, a))
        assertEquals(LensTap.Wrong(1), LensLogic.tap(s.smallX, s.smallY, s.smallX, s.smallY, s, a))
        // العدسة فوق الكبرى أيضاً لا تحلّ.
        assertEquals(LensTap.Wrong(0), LensLogic.tap(s.bigX, s.bigY, s.bigX, s.bigY, s, a))
    }

    @Test fun lensAwayThenBigSolvesSmallWrong() {
        val (lx, ly) = 0.5 to 0.78
        assertFalse(LensLogic.anyCovered(lx, ly, s, a))
        assertEquals(LensTap.Solved, LensLogic.tap(s.bigX, s.bigY, lx, ly, s, a))
        assertEquals(LensTap.Wrong(1), LensLogic.tap(s.smallX, s.smallY, lx, ly, s, a))
        assertEquals(LensTap.None, LensLogic.tap(0.5, 0.2, lx, ly, s, a))
    }

    @Test fun lensCanReachAClearSpot() {
        val (lx, ly) = LensLogic.clampLens(0.5, 5.0)
        assertFalse(LensLogic.anyCovered(lx, ly, s, a))
    }

    @Test fun realLevelParsesAndIsConsistent() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s008.json").readText(Charsets.UTF_8), "ar")
        assertEquals("lying_lens", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val sp = LensSpec.from(l.scene!!.params)
        assertTrue(sp.deceives)
        assertTrue(sp.bigR >= 0.055 && sp.smallR >= 0.055)
        val (lx, ly) = LensLogic.clampLens(0.5, 5.0)
        assertFalse(LensLogic.anyCovered(lx, ly, sp, l.aspect))
    }
}
