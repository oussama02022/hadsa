package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.ChoiceCardsLogic
import app.hadsa.domain.scene.ChoiceResult
import app.hadsa.domain.scene.ChoiceSpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoiceCardsLogicTest {
    private fun spec(n: Int = 4, correct: Int = 3) = ChoiceSpec.from(
        SceneParams(
            buildMap<String, Any> {
                put("n", n); put("correct", correct); put("win", "برافو")
                for (i in 1..n) { put("o$i", "خيار$i"); put("r$i", "تعليق$i") }
            },
        ),
    )

    @Test fun slotsDoNotOverlapAreBigAndRightToLeft() {
        for (n in 2..6) {
            val r = (0 until n).map { ChoiceCardsLogic.slotRect(it, n) }
            for (i in r.indices) {
                assertTrue("العرض", r[i].right - r[i].left >= 0.3)
                assertTrue("الارتفاع", r[i].bottom - r[i].top >= 0.12)
                assertTrue(r[i].left >= 0.0 && r[i].right <= 1.0 && r[i].top >= 0.0 && r[i].bottom <= 1.0)
                for (j in i + 1 until r.size) {
                    val a = r[i]; val b = r[j]
                    val overlap = a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom
                    assertFalse("تداخل $i و$j عند n=$n", overlap)
                }
            }
        }
        // أول بطاقة على اليمين (RTL).
        assertTrue(ChoiceCardsLogic.slotRect(0, 4).cx > ChoiceCardsLogic.slotRect(1, 4).cx)
    }

    @Test fun slotAtFindsCenterAndMissesGaps() {
        for (i in 0 until 4) {
            val c = ChoiceCardsLogic.slotRect(i, 4)
            assertEquals(i, ChoiceCardsLogic.slotAt(c.cx, c.cy, 4))
        }
        assertEquals(-1, ChoiceCardsLogic.slotAt(0.5, 0.05, 4))
    }

    @Test fun onlyTheCorrectOptionWinsWrongOnesReact() {
        val s = spec()
        assertEquals(ChoiceResult.Correct, ChoiceCardsLogic.choose(2, s))
        assertEquals(ChoiceResult.Wrong("تعليق1"), ChoiceCardsLogic.choose(0, s))
        assertTrue(ChoiceCardsLogic.choose(1, s) is ChoiceResult.Wrong)
    }

    @Test fun shuffleIsAPermutationAndMovesCards() {
        for (seed in 0..30) {
            val a = ChoiceCardsLogic.shuffled(4, seed)
            assertEquals(listOf(0, 1, 2, 3), a.sorted())
            assertFalse("يجب أن يتغير الترتيب", a.indices.all { a[it] == it })
        }
        assertTrue((0..30).map { ChoiceCardsLogic.shuffled(4, it).toList() }.toSet().size > 3)
    }

    @Test fun lockAndReshuffleRules() {
        assertTrue(ChoiceCardsLogic.locked(0))
        assertTrue(ChoiceCardsLogic.locked(ChoiceCardsLogic.LOCK_MS - 1))
        assertFalse(ChoiceCardsLogic.locked(ChoiceCardsLogic.LOCK_MS))
        assertFalse(ChoiceCardsLogic.locked(-1))
        assertFalse(ChoiceCardsLogic.shouldReshuffle(1))
        assertTrue(ChoiceCardsLogic.shouldReshuffle(2))
        assertEquals(0, ChoiceCardsLogic.typed("مرحبا", -5))
        assertEquals(3, ChoiceCardsLogic.typed("مرحبا", 100, 32))
        assertEquals(5, ChoiceCardsLogic.typed("مرحبا", 10_000))
    }

    @Test fun realChoiceLevelsAreWellFormed() {
        val dir = File("src/main/assets/levels/pack02")
        val files = dir.listFiles { f -> f.name.endsWith(".json") }!!.sortedBy { it.name }
        var found = 0
        for (f in files) {
            val l = LevelParser.parse(f.readText(Charsets.UTF_8), "ar")
            if (l.scene?.id != "choice_cards") continue
            found++
            val s = ChoiceSpec.from(l.scene!!.params)
            assertEquals(3, l.text.hints.size)
            assertTrue("${f.name} فيها نص لكل خيار", s.labels.all { it.isNotBlank() })
            assertTrue("${f.name} تعليق لكل خيار خاطئ",
                s.reactions.withIndex().all { (i, r) -> i == s.correct || r.isNotBlank() })
            assertTrue("${f.name} تعليق فوز", s.win.isNotBlank())
            assertEquals("أسماء الخيارات لا تتكرر", s.labels.size, s.labels.toSet().size)
        }
        assertTrue("لا مراحل choice_cards", found >= 2)
    }
}
