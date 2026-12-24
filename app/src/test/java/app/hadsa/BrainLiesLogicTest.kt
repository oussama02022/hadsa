package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.BrainLiesLogic
import app.hadsa.domain.scene.BrainLiesSpec
import app.hadsa.domain.scene.BrainPress
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrainLiesLogicTest {
    private val spec = BrainLiesSpec(listOf("green", "red", "blue"), "red", listOf("a", "b", "c"), "w")

    @Test fun targetIndexAndPressClassification() {
        assertEquals(1, spec.targetIndex)
        assertEquals(BrainPress.Target, BrainLiesLogic.press(1, spec))
        assertEquals(BrainPress.Decoy(0), BrainLiesLogic.press(0, spec))
        assertEquals(BrainPress.Decoy(2), BrainLiesLogic.press(2, spec))
    }

    @Test fun lineEscalatesAndClamps() {
        assertEquals("a", BrainLiesLogic.lineFor(0, spec))
        assertEquals("b", BrainLiesLogic.lineFor(1, spec))
        assertEquals("c", BrainLiesLogic.lineFor(2, spec))
        assertEquals("c", BrainLiesLogic.lineFor(99, spec))
        assertEquals("a", BrainLiesLogic.lineFor(-3, spec))
    }

    @Test fun missingParamsDoNotCrash() {
        val s = BrainLiesSpec.from(SceneParams())
        assertEquals(listOf("green", "red", "blue"), s.order)
        assertEquals(1, s.targetIndex)
        assertTrue(s.lines.isNotEmpty())
    }

    @Test fun realLevelWarnsAgainstTheRealTarget() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s009.json").readText(Charsets.UTF_8), "ar")
        assertEquals("brain_lies", l.scene!!.id)
        val s = BrainLiesSpec.from(l.scene!!.params)
        assertTrue(s.targetIndex >= 0)
        assertTrue(s.lines.first().contains("الأحمر"))
        assertEquals(3, s.order.toSet().size)
    }
}
