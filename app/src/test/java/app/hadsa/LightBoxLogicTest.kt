package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.scene.DropResult
import app.hadsa.domain.scene.LightBoxLogic
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LightBoxLogicTest {
    private val bin = LightBoxLogic.BIN

    @Test fun grabbingChipsWorksAndEmptySpaceDoesNot() {
        assertEquals(0, LightBoxLogic.chipAt(LightBoxLogic.CHIPS[0].cx, LightBoxLogic.CHIPS[0].cy))
        assertEquals(1, LightBoxLogic.chipAt(LightBoxLogic.CHIPS[1].cx, LightBoxLogic.CHIPS[1].cy))
        assertEquals(-1, LightBoxLogic.chipAt(0.1, 0.1))
    }

    @Test fun droppingHeavyWordInBinLiftsBox() {
        val c = LightBoxLogic.CHIPS[0]
        assertEquals(DropResult.Lifted, LightBoxLogic.dropAt(0, bin.cx - c.cx, bin.cy - c.cy))
    }

    @Test fun droppingVeryWordInBinIsWrongAndBoxStaysHeavy() {
        val c = LightBoxLogic.CHIPS[1]
        assertEquals(DropResult.WrongWord, LightBoxLogic.dropAt(1, bin.cx - c.cx, bin.cy - c.cy))
    }

    @Test fun droppingElsewhereReturnsAndTapsAloneNeverSolve() {
        assertEquals(DropResult.Back, LightBoxLogic.dropAt(0, 0.0, 0.0))
        assertEquals(DropResult.Back, LightBoxLogic.dropAt(0, -0.2, 0.1))
        assertFalse(LightBoxLogic.solvesByTapAlone())
    }

    @Test fun chipsDoNotOverlapAndSitOnBox() {
        val a = LightBoxLogic.CHIPS[0]
        val b = LightBoxLogic.CHIPS[1]
        assertTrue(b.right < a.left)
        for (c in listOf(a, b)) {
            assertTrue(c.left >= LightBoxLogic.BOX.left && c.right <= LightBoxLogic.BOX.right)
            assertTrue(c.bottom - c.top >= 0.055)
        }
        assertTrue(LightBoxLogic.boxLift(1.0) < -0.7)
    }

    @Test fun realLevelParses() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s010.json").readText(Charsets.UTF_8), "ar")
        assertEquals("light_box", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
    }
}
