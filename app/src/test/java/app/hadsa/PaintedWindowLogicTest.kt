package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.PaintedWindowLogic
import app.hadsa.domain.scene.PaintedWindowSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaintedWindowLogicTest {
    private val s = PaintedWindowSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun handleIsCoveredAtStartSoNoTapCanSolveIt() {
        assertFalse(PaintedWindowLogic.solvableBeforeMoving(s, aspect))
        assertFalse(PaintedWindowLogic.hitsRealHandle(s.handleX, s.handleY, s, 0.0, 0.0, aspect))
        assertTrue(PaintedWindowLogic.onPainting(s.handleX, s.handleY, s, 0.0, 0.0))
    }

    @Test fun draggingFarEnoughRevealsHandleAndPaintingStays() {
        val (ox, oy) = PaintedWindowLogic.clampOffset(-0.6, 0.0)
        assertTrue(PaintedWindowLogic.handleUncovered(s, ox, oy, aspect))
        assertTrue(PaintedWindowLogic.staysAside(s, ox, oy, aspect))
        assertTrue(PaintedWindowLogic.hitsRealHandle(s.handleX, s.handleY, s, ox, oy, aspect))
        // سحب قصير: يبقى مغطّى فترتدّ اللوحة.
        assertFalse(PaintedWindowLogic.staysAside(s, -0.12, 0.0, aspect))
        assertFalse(PaintedWindowLogic.hitsRealHandle(s.handleX, s.handleY, s, -0.12, 0.0, aspect))
    }

    @Test fun clampKeepsOffsetInRangeAndBothDirectionsWork() {
        assertEquals(-PaintedWindowLogic.MAX_DX, PaintedWindowLogic.clampOffset(-5.0, 0.0).first, 0.0)
        assertEquals(PaintedWindowLogic.MAX_DY, PaintedWindowLogic.clampOffset(0.0, 5.0).second, 0.0)
        assertTrue(PaintedWindowLogic.handleUncovered(s, PaintedWindowLogic.MAX_DX, 0.0, aspect))
    }

    @Test fun tiltIsBoundedAndSigned() {
        assertTrue(PaintedWindowLogic.tiltDeg(-0.6) < 0f)
        assertTrue(PaintedWindowLogic.tiltDeg(0.6) > 0f)
        assertTrue(kotlin.math.abs(PaintedWindowLogic.tiltDeg(5.0)) <= 16f)
        assertEquals(0f, PaintedWindowLogic.tiltDeg(0.0), 0f)
    }

    @Test fun realLevelParsesAndHandleTouchable() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s007.json").readText(Charsets.UTF_8), "ar")
        assertEquals("painted_window", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val sp = PaintedWindowSpec.from(l.scene!!.params)
        assertTrue(sp.handleR >= 0.055)
        assertTrue(sp.cx - sp.pw / 2 >= 0.0 && sp.cx + sp.pw / 2 <= 1.0)
        // يمكن كشف المقبض داخل حدود السحب المسموحة بالاتجاهين.
        assertTrue(PaintedWindowLogic.handleUncovered(sp, -PaintedWindowLogic.MAX_DX, 0.0, l.aspect))
        assertTrue(PaintedWindowLogic.handleUncovered(sp, PaintedWindowLogic.MAX_DX, 0.0, l.aspect))
    }
}
