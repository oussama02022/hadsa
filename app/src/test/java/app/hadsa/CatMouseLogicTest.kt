package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.CatMouseLogic
import app.hadsa.domain.scene.CatMouseSpec
import app.hadsa.domain.scene.CatPhase
import app.hadsa.domain.scene.CatState
import app.hadsa.domain.scene.KeyTap
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatMouseLogicTest {
    private val sp = CatMouseSpec.from(SceneParams())
    private val a = 0.75

    private fun run(start: CatState, seconds: Double, mx: Double, my: Double): CatState {
        var s = start
        var t = 0.0
        while (t < seconds) { s = CatMouseLogic.step(s, 0.016, mx, my, sp, a); t += 0.016 }
        return s
    }

    @Test fun sleepingCatNeverMovesAndKeyIsGuarded() {
        val s = run(CatMouseLogic.start(sp), 30.0, sp.mouseX, sp.mouseY)
        assertEquals(CatPhase.Asleep, s.phase)
        assertEquals(KeyTap.Swiped, CatMouseLogic.keyTap(s, sp, a))
        assertTrue(CatMouseLogic.covers(s, sp, a))
    }

    @Test fun luringCatAwayOpensWindowToTakeKey() {
        var s = CatMouseLogic.grabMouse(CatMouseLogic.start(sp))
        s = run(s, 0.3, sp.mouseX, sp.mouseY) // القط يركض نحو الفأر البعيد
        assertEquals(CatPhase.Chasing, s.phase)
        assertEquals(KeyTap.Swiped, CatMouseLogic.keyTap(s, sp, a)) // ما زال قريباً من المفتاح
        s = run(s, 2.7, sp.mouseX, sp.mouseY)
        assertEquals(CatPhase.Playing, s.phase)
        assertEquals(KeyTap.Taken, CatMouseLogic.keyTap(s, sp, a))
    }

    @Test fun catReturnsAndSleepsAgainSoWindowCloses() {
        var s = CatMouseLogic.grabMouse(CatMouseLogic.start(sp))
        s = run(s, 8.0, sp.mouseX, sp.mouseY)
        assertEquals(CatPhase.Asleep, s.phase)
        assertEquals(KeyTap.Swiped, CatMouseLogic.keyTap(s, sp, a))
    }

    @Test fun nearbyMouseGivesNoWindow() {
        var s = CatMouseLogic.grabMouse(CatMouseLogic.start(sp))
        s = run(s, 1.5, sp.keyX - 0.1, sp.keyY) // الفأر قرب المفتاح
        assertEquals(KeyTap.Swiped, CatMouseLogic.keyTap(s, sp, a))
    }

    @Test fun cannotGrabWhilePlaying() {
        assertTrue(!CatMouseLogic.canGrab(CatState(CatPhase.Playing, 0.3, 0.8)))
        assertTrue(CatMouseLogic.canGrab(CatState(CatPhase.Returning, 0.3, 0.8)))
    }

    @Test fun realLevelParses() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s014.json").readText(Charsets.UTF_8), "ar")
        assertEquals("cat_mouse", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val s = CatMouseSpec.from(l.scene!!.params)
        assertTrue(s.chaseSpeed < 0.6)
        assertTrue(s.playSec >= 1.5)
    }
}
