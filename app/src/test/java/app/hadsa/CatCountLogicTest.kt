package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.CatCountLogic
import app.hadsa.domain.scene.CatCountSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatCountLogicTest {
    private val spec = CatCountSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun onlyTheTargetCatIsWhite() {
        for (i in 1..12) assertEquals(i == spec.target, CatCountLogic.isWhite(i, spec))
        assertFalse(CatCountLogic.whiteIsWaiting(spec.target - 1, spec))
        assertTrue(CatCountLogic.whiteIsWaiting(spec.target, spec))
    }

    @Test fun jumpArcStartsLeftEndsRightAndPeaksOverFence() {
        val (x0, y0) = CatCountLogic.jumpPos(0.0, spec)
        val (x1, y1) = CatCountLogic.jumpPos(1.0, spec)
        val (xm, ym) = CatCountLogic.jumpPos(0.5, spec)
        assertTrue(x0 < spec.fenceX && x1 > spec.fenceX)
        assertEquals(spec.groundY, y0, 1e-9)
        assertEquals(spec.groundY, y1, 1e-9)
        assertEquals(spec.fenceX, xm, 1e-9)
        assertTrue(ym < spec.groundY - spec.jumpHeight * 0.99)
    }

    @Test fun hitWhiteOnlyNearTheSittingCat() {
        assertTrue(CatCountLogic.hitWhite(spec.whiteX, spec.whiteY, spec, aspect))
        assertFalse(CatCountLogic.hitWhite(0.1, 0.1, spec, aspect))
    }

    @Test fun nearnessGrowsWithCountAndNeverReachesOne() {
        var prev = -1f
        for (c in 0..spec.target + 3) {
            val n = CatCountLogic.nearness(c, spec)
            assertTrue(n >= prev && n < 1f)
            prev = n
        }
        assertEquals(0f, CatCountLogic.nearness(0, spec), 0f)
    }

    @Test fun realLevelParsesAndIsReachable() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s008.json").readText(Charsets.UTF_8), "ar")
        assertEquals("cat_count", l.scene!!.id)
        val s = CatCountSpec.from(l.scene!!.params)
        assertEquals(7, s.target)
        assertTrue(CatCountLogic.hitWhite(s.whiteX, s.whiteY, s, l.aspect))
        assertTrue(s.whiteX in 0.6..0.95 && s.whiteY in 0.5..0.9)
    }
}
