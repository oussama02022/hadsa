package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.PeepRelease
import app.hadsa.domain.scene.PeepholeLogic
import app.hadsa.domain.scene.PeepholeSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PeepholeLogicTest {
    private val s = PeepholeSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun releaseOverKeyWinsOverDecoyIsNotAWinAndOverNothingIsNothing() {
        val hy = PeepholeLogic.hookY(s)
        assertEquals(PeepRelease.Key, PeepholeLogic.release(PeepholeLogic.hookX(s.keyHook), hy, s, aspect))
        for (i in 0 until PeepholeSpec.HOOKS) {
            if (i == s.keyHook) continue
            assertEquals(PeepRelease.Decoy(i), PeepholeLogic.release(PeepholeLogic.hookX(i), hy, s, aspect))
        }
        assertEquals(PeepRelease.Miss, PeepholeLogic.release(0.2, 0.8, s, aspect))
    }

    @Test fun hooksAreSeparatedEnoughSoOneLightDoesNotCoverBoth() {
        val hy = PeepholeLogic.hookY(s)
        for (i in 0 until PeepholeSpec.HOOKS - 1) {
            val gap = app.hadsa.domain.TouchLogic.distance(PeepholeLogic.hookX(i), hy, PeepholeLogic.hookX(i + 1), hy, aspect)
            assertTrue("الخطّافان متقاربان", gap > s.hookRadius * 1.6)
        }
    }

    @Test fun litFollowsLightRadius() {
        assertTrue(PeepholeLogic.lit(0.5, 0.5, 0.5, 0.5, s, aspect))
        assertTrue(!PeepholeLogic.lit(0.9, 0.9, 0.1, 0.1, s, aspect))
    }

    @Test fun followConvergesAndIsFrameRateIndependent() {
        var a = 0.0
        repeat(120) { a = PeepholeLogic.follow(a, 1.0, 16) }
        var b = 0.0
        repeat(60) { b = PeepholeLogic.follow(b, 1.0, 32) }
        assertTrue(a > 0.9 && b > 0.9)
        assertEquals(a, b, 1e-9)
        assertEquals(1.0, PeepholeLogic.follow(1.0, 1.0, 16), 0.0)
    }

    @Test fun randomLiftSolvesOnlyAFewPercent() {
        assertTrue(PeepholeLogic.solveAreaFraction(s, aspect) < 0.03)
    }

    @Test fun realLevelParsesAndHookRadiusIsTouchable() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s006.json").readText(Charsets.UTF_8), "ar")
        assertEquals("peephole_door", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val sp = PeepholeSpec.from(l.scene!!.params)
        assertTrue(sp.hookRadius >= 0.055)
        assertTrue(sp.lightRadius > sp.hookRadius)
    }
}
