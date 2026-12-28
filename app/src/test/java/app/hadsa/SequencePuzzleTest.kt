package app.hadsa

import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.PuzzleStatus
import app.hadsa.domain.puzzle.SequencePuzzle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SequencePuzzleTest {
    private val h = HintSet("a", "b", "c", "aha")
    private fun p(reset: Boolean = true, max: Int? = null) =
        SequencePuzzle(listOf("x", "y", "z"), h, reset, max)

    @Test
    fun `correct order solves`() {
        val s = p()
        listOf("x", "y", "z").forEach { s.apply(it) }
        assertEquals(PuzzleStatus.Solved, s.status)
        assertNull(s.expectedNext())
        assertFalse(s.apply("x"))
    }

    @Test
    fun `wrong input resets progress when configured`() {
        val s = p()
        s.apply("x"); s.apply("y"); s.apply("q")
        assertEquals(0, s.progress)
        assertEquals(1, s.mistakes)
        assertEquals("x", s.expectedNext())
    }

    @Test
    fun `wrong input keeps progress when reset disabled`() {
        val s = p(reset = false)
        s.apply("x"); s.apply("q")
        assertEquals(1, s.progress)
        assertEquals("y", s.expectedNext())
    }

    @Test
    fun `too many mistakes fail the puzzle`() {
        val s = p(max = 2)
        s.apply("q"); assertEquals(PuzzleStatus.Playing, s.status)
        s.apply("q"); assertEquals(PuzzleStatus.Failed("mistakes"), s.status)
        assertFalse(s.apply("x"))
    }

    @Test
    fun `code shorter than two is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { SequencePuzzle(listOf("x"), h) }
    }

    @Test
    fun `random tapping on a 6 of 8 sequence passes the fairness gate`() {
        val ids = (0 until 8).map { "i$it" }
        val code = listOf(3, 1, 4, 6, 2, 7).map { ids[it] }
        val r = FairnessGate.randomPlay({ SequencePuzzle(code, h) }, { it.pick(ids) }, runs = 5000, maxInputs = 12)
        assertTrue(FairnessGate.passes(r))
    }

    @Test
    fun `a 3 of 3 sequence is exposed as too easy by the gate`() {
        val ids = listOf("a", "b", "c")
        val r = FairnessGate.randomPlay({ SequencePuzzle(listOf("a", "b"), h, resetOnWrong = false) }, { it.pick(ids) }, runs = 3000)
        assertFalse(FairnessGate.passes(r))
    }
}
