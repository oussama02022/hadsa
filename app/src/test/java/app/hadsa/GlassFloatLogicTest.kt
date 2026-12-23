package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.GlassFloatLogic
import app.hadsa.domain.scene.GlassFloatSpec
import app.hadsa.domain.scene.GlassTouch
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassFloatLogicTest {
    private val spec = GlassFloatSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun fillingRaisesLevelAndCapsAtOne() {
        var l = 0.0
        repeat(10) { val n = GlassFloatLogic.fill(l, spec.step); assertTrue(n >= l); l = n }
        assertEquals(1.0, l, 0.0)
        assertTrue(GlassFloatLogic.isFull(l))
        assertEquals(1.0, GlassFloatLogic.fill(1.0, spec.step), 0.0) // الفيض لا يغيّر شيئاً
    }

    @Test fun keyRisesWithWaterAndIsNotGrabbableAtTheBottom() {
        assertFalse(GlassFloatLogic.keyGrabbable(0.0, spec))
        assertFalse(GlassFloatLogic.keyGrabbable(0.5, spec))
        assertTrue(GlassFloatLogic.keyGrabbable(1.0, spec))
        assertTrue(spec.keyCenterY(1.0) < spec.keyCenterY(0.5) && spec.keyCenterY(0.5) < spec.keyCenterY(0.0))
        // الارتفاع داخل الكأس دائماً
        for (i in 0..10) {
            val y = spec.keyCenterY(i / 10.0)
            assertTrue(y > spec.glassY - spec.glassH / 2 && y < spec.glassY + spec.glassH / 2)
        }
    }

    @Test fun classifiesFaucetKeyAndWall() {
        assertEquals(GlassTouch.FAUCET, GlassFloatLogic.classify(spec.faucetX, spec.faucetY, 0.0, spec, aspect))
        assertEquals(GlassTouch.KEY, GlassFloatLogic.classify(spec.glassX, spec.keyCenterY(0.0), 0.0, spec, aspect))
        assertEquals(GlassTouch.KEY, GlassFloatLogic.classify(spec.glassX, spec.keyCenterY(1.0), 1.0, spec, aspect))
        assertEquals(GlassTouch.WALL, GlassFloatLogic.classify(0.05, 0.95, 0.0, spec, aspect))
    }

    @Test fun nearnessTracksFillingButStaysBelowOne() {
        assertEquals(0f, GlassFloatLogic.nearness(0.0), 0f)
        assertTrue(GlassFloatLogic.nearness(0.5) < GlassFloatLogic.nearness(1.0))
        assertTrue(GlassFloatLogic.nearness(1.0) < 1f)
    }

    @Test fun realLevelIsSolvableByFillingThenGrabbing() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s006.json").readText(Charsets.UTF_8), "ar")
        assertEquals("glass_float", l.scene!!.id)
        val s = GlassFloatSpec.from(l.scene!!.params)
        var level = 0.0
        var taps = 0
        while (!GlassFloatLogic.keyGrabbable(level, s)) { level = GlassFloatLogic.fill(level, s.step); taps++; assertTrue(taps < 50) }
        assertTrue("عدد اللمسات معقول", taps in 2..8)
        assertEquals(GlassTouch.KEY, GlassFloatLogic.classify(s.glassX, s.keyCenterY(level), level, s, l.aspect))
        assertTrue(s.glassX + s.glassW / 2 <= 1.0)
        assertTrue(s.keyRadius >= 0.055 && s.faucetRadius >= 0.055)
    }
}
