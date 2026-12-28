package app.hadsa

import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.LevelSpec
import app.hadsa.domain.puzzle.Press
import app.hadsa.domain.puzzle.PuzzleProfile
import app.hadsa.domain.puzzle.QualityGate
import app.hadsa.domain.puzzle.SequencePuzzle
import app.hadsa.domain.puzzle.TogglePuzzle
import app.hadsa.domain.text.ArabicText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QualityWordsTest {
    private val good = HintSet("انظر جيدًا", "ابدأ من الطرف", "اضغط الزاوية أولًا", "كل ضغطة تغيّر الجيران أيضًا")

    private fun hardToggle(id: String = "toggle-1") = LevelSpec(
        id = id,
        factory = { TogglePuzzle(4, 4, listOf(0, 5, 6, 10, 15), good) },
        randomInput = { Press(it.nextInt(16)) },
        profile = PuzzleProfile(id, minSteps = 5, branching = 16.0, traps = 2),
    )

    @Test
    fun `a solid level passes the quality gate`() {
        val r = QualityGate.check(hardToggle(), runs = 3000)
        assertTrue(r.problems.toString(), r.passed)
        assertTrue(r.score > 0)
    }

    @Test
    fun `a trivial level is rejected with reasons`() {
        val ids = listOf("a", "b")
        val spec = LevelSpec(
            id = "easy",
            factory = { SequencePuzzle(ids, HintSet("1", "2", "3", "آها"), resetOnWrong = false) },
            randomInput = { it.pick(ids) },
            profile = PuzzleProfile("easy", minSteps = 2, branching = 2.0),
        )
        val r = QualityGate.check(spec, runs = 2000)
        assertFalse(r.passed)
        assertTrue(r.problems.any { "خطوات" in it })
        assertTrue(r.problems.any { "آها" in it })
        assertTrue(r.problems.any { "العشوائي" in it })
    }

    @Test
    fun `sequence check flags a descending difficulty curve`() {
        val hard = hardToggle("a")
        val easier = LevelSpec(
            id = "b",
            factory = { TogglePuzzle(3, 3, listOf(0, 4), good) },
            randomInput = { Press(it.nextInt(9)) },
            profile = PuzzleProfile("b", minSteps = 3, branching = 2.0),
        )
        val (reports, violations) = QualityGate.checkSequence(listOf(hard, easier))
        assertEquals(2, reports.size)
        assertTrue(violations.any { it.id == "b" })
    }

    @Test
    fun `normalize unifies alef taa marbuta and strips diacritics`() {
        assertEquals("اكل", ArabicText.normalize("أَكْل"))
        assertEquals("مدرسه", ArabicText.normalize("مدرسة"))
        assertEquals("علي", ArabicText.normalize("على"))
        assertEquals("كتاب", ArabicText.normalize("كـتـاب"))
        assertEquals("مسوول", ArabicText.normalize("مسؤول"))
    }

    @Test
    fun `playable word needs two arabic letters only`() {
        assertTrue(ArabicText.isPlayableWord("كَتَبَ"))
        assertFalse(ArabicText.isPlayableWord("ك"))
        assertFalse(ArabicText.isPlayableWord("abc"))
        assertFalse(ArabicText.isPlayableWord("كت1"))
    }

    @Test
    fun `sameWord ignores marks and alef variants`() {
        assertTrue(ArabicText.sameWord("إِنْسَان", "انسان"))
        assertFalse(ArabicText.sameWord("كتاب", "كتب"))
    }
}
