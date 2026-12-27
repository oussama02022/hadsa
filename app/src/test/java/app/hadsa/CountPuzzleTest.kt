package app.hadsa

import app.hadsa.domain.puzzle.CountInput.Answer
import app.hadsa.domain.puzzle.CountInput.Mark
import app.hadsa.domain.puzzle.CountPuzzle
import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.PuzzleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CountPuzzleTest {
    private val h = HintSet("a", "b", "c", "aha")
    private val items = setOf("a", "b", "c")

    @Test
    fun `right answer solves`() {
        val p = CountPuzzle(7, items, h)
        p.apply(Answer(7))
        assertEquals(PuzzleStatus.Solved, p.status)
        assertFalse(p.apply(Answer(7)))
    }

    @Test
    fun `wrong answer fails with single attempt`() {
        val p = CountPuzzle(7, items, h)
        p.apply(Answer(6))
        assertEquals(PuzzleStatus.Failed("attempts"), p.status)
    }

    @Test
    fun `several attempts allow retry`() {
        val p = CountPuzzle(7, items, h, maxAttempts = 3)
        p.apply(Answer(1)); p.apply(Answer(2))
        assertEquals(PuzzleStatus.Playing, p.status)
        p.apply(Answer(7))
        assertEquals(PuzzleStatus.Solved, p.status)
        assertEquals(3, p.attempts)
    }

    @Test
    fun `marks toggle and never affect the result`() {
        val p = CountPuzzle(2, items, h)
        assertTrue(p.apply(Mark("a")))
        assertTrue(p.isMarked("a"))
        p.apply(Mark("a"))
        assertFalse(p.isMarked("a"))
        p.apply(Mark("b")); p.apply(Mark("c"))
        assertEquals(2, p.markedCount)
        assertEquals(PuzzleStatus.Playing, p.status)
        assertFalse(p.apply(Mark("zzz")))
    }

    @Test
    fun `negative correct answer is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { CountPuzzle(-1, items, h) }
    }

    @Test
    fun `gate rejects small range but accepts a wide range with one attempt`() {
        val small = FairnessGate.randomPlay({ CountPuzzle(3, items, h, maxAttempts = 3) }, { Answer(it.nextInt(0, 9)) }, runs = 3000)
        assertFalse(FairnessGate.passes(small))
        val wide = FairnessGate.randomPlay({ CountPuzzle(37, items, h) }, { Answer(it.nextInt(0, 99)) }, runs = 10000)
        assertTrue(FairnessGate.passes(wide))
    }
}
