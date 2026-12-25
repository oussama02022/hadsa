package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.BrakeLogic
import app.hadsa.domain.scene.BrakeSpec
import app.hadsa.domain.scene.BrakeTap
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrakeLogicTest {
    private val s = BrakeSpec.from(SceneParams())
    private val a = 0.75

    @Test fun centerButtonBrakesAlways() {
        for (ms in listOf(0L, 700L, 1500L, 4321L)) assertEquals(BrakeTap.Brake, BrakeLogic.tap(s.cx, s.cy, s, BrakeLogic.angle(s, ms), a))
    }

    @Test fun tappingTheDotNeverSolves() {
        val ms = 2000L
        val (dx, dy) = BrakeLogic.dotPos(s, ms, a)
        assertEquals(BrakeTap.ChasedDot, BrakeLogic.tap(dx, dy, s, BrakeLogic.angle(s, ms), a))
    }

    @Test fun orbitIsAwayFromButtonSoDotNeverCoversIt() {
        assertTrue(s.orbit - s.dotR * 1.4 > s.buttonR)
    }

    @Test fun dotMovesFastEnoughToDiscourageChasing() {
        assertTrue(BrakeLogic.speed(s) > 1.5)
        val p1 = BrakeLogic.dotPos(s, 3000L, a)
        val p2 = BrakeLogic.dotPos(s, 3100L, a)
        assertTrue(kotlin.math.hypot(p2.first - p1.first, p2.second - p1.second) > s.dotR)
    }

    @Test fun slowdownGoesFromOneToZeroSmoothly() {
        assertEquals(1.0, BrakeLogic.slowdown(s, 0L), 1e-9)
        assertEquals(0.0, BrakeLogic.slowdown(s, 700L), 1e-9)
        assertTrue(BrakeLogic.slowdown(s, 350L) in 0.4..0.6)
    }

    @Test fun realLevelParses() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s009.json").readText(Charsets.UTF_8), "ar")
        assertEquals("brake_button", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val sp = BrakeSpec.from(l.scene!!.params)
        assertTrue(sp.buttonR >= 0.055)
        assertTrue(sp.orbit - sp.dotR * 1.4 > sp.buttonR)
    }
}
