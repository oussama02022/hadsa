package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.GridResult
import app.hadsa.domain.scene.WordGridLogic
import app.hadsa.domain.scene.WordGridSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordGridLogicTest {
    private val a = 0.75
    private val spec = WordGridSpec.from(SceneParams())

    @Test fun centersAreRtlAndHitTestRoundTrips() {
        val (x0, _) = WordGridLogic.center(0, a)
        val (x1, _) = WordGridLogic.center(1, a)
        assertTrue(x0 > x1)
        for (c in 0 until 16) {
            val (x, y) = WordGridLogic.center(c, a)
            assertEquals(c, WordGridLogic.cellAt(x, y, a))
            assertTrue(y < 1.0 && y > 0.0)
        }
        assertEquals(-1, WordGridLogic.cellAt(0.5, 0.05, a))
    }

    @Test fun lastRowFitsOnScreen() {
        val (_, y) = WordGridLogic.center(15, a)
        assertTrue(y + WordGridLogic.CELL * a / 2 < 0.97)
    }

    @Test fun extendRules() {
        assertEquals(listOf(5), WordGridLogic.extend(emptyList(), 5))
        assertEquals(listOf(5, 6), WordGridLogic.extend(listOf(5), 6))
        assertEquals(listOf(5, 6), WordGridLogic.extend(listOf(5, 6), 15)) // غير مجاورة
        assertEquals(listOf(5, 6, 10), WordGridLogic.extend(listOf(5, 6, 10), 5)) // تكرار
        assertEquals(listOf(5, 6, 10), WordGridLogic.extend(listOf(5, 6), 10)) // قطري/مجاور
        assertEquals(listOf(5, 6), WordGridLogic.extend(listOf(5, 6, 10), 6)) // تراجع
    }

    @Test fun evaluateFoundWrongAndRepeat() {
        for ((i, w) in spec.words.withIndex()) {
            val p = WordGridLogic.pathOf(w, spec.letters)
            assertNotNull(w, p)
            assertEquals(GridResult.Found(i), WordGridLogic.evaluate(p!!, spec, emptySet()))
            assertEquals(GridResult.AlreadyFound, WordGridLogic.evaluate(p, spec, setOf(i)))
        }
        assertEquals(GridResult.TooShort, WordGridLogic.evaluate(listOf(0), spec, emptySet()))
        assertEquals(GridResult.Wrong, WordGridLogic.evaluate(listOf(0, 1), spec, emptySet()))
    }

    @Test fun realLevelIsSolvableAndHasFourWords() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s013.json").readText(Charsets.UTF_8), "ar")
        assertEquals("word_grid", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val sp = WordGridSpec.from(l.scene!!.params)
        assertEquals(16, sp.letters.size)
        assertEquals(4, sp.words.size)
        for (w in sp.words) assertTrue(w, WordGridLogic.canForm(w, sp.letters))
        assertFalse(sp.words.any { it.length < 3 })
    }
}
