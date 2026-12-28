package app.hadsa

import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.Flip
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.MatchPuzzle
import app.hadsa.domain.puzzle.PuzzleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchPuzzleTest {
    private val h = HintSet("a", "b", "c", "aha")
    private val faces = listOf("x", "y", "x", "y")

    @Test
    fun `matching pairs solve`() {
        val p = MatchPuzzle(faces, h)
        p.apply(Flip(0)); p.apply(Flip(2))
        assertTrue(p.isMatched(0) && p.isMatched(2))
        p.apply(Flip(1)); p.apply(Flip(3))
        assertEquals(PuzzleStatus.Solved, p.status)
        assertFalse(p.apply(Flip(0)))
    }

    @Test
    fun `mismatch stays open until next flip then hides`() {
        val p = MatchPuzzle(faces, h)
        p.apply(Flip(0)); p.apply(Flip(1))
        assertTrue(p.hasMismatchPending)
        assertTrue(p.isFaceUp(0) && p.isFaceUp(1))
        p.apply(Flip(2))
        assertFalse(p.isFaceUp(0)); assertFalse(p.isFaceUp(1))
        assertTrue(p.isFaceUp(2))
    }

    @Test
    fun `hidden cards do not leak their face`() {
        val p = MatchPuzzle(faces, h)
        assertNull(p.faceOf(0))
        p.apply(Flip(0))
        assertEquals("x", p.faceOf(0))
    }

    @Test
    fun `flipping an open or matched card or bad index is ignored`() {
        val p = MatchPuzzle(faces, h)
        p.apply(Flip(0))
        assertFalse(p.apply(Flip(0)))
        assertFalse(p.apply(Flip(9)))
        assertFalse(p.apply(Flip(-1)))
        assertEquals(1, p.flips)
    }

    @Test
    fun `flip limit fails`() {
        val p = MatchPuzzle(faces, h, maxFlips = 3)
        p.apply(Flip(0)); p.apply(Flip(1)); p.apply(Flip(2))
        assertEquals(PuzzleStatus.Failed("flips"), p.status)
    }

    @Test
    fun `bad setups rejected`() {
        assertThrows(IllegalArgumentException::class.java) { MatchPuzzle(listOf("x", "x", "y"), h) }
        assertThrows(IllegalArgumentException::class.java) { MatchPuzzle(listOf("x", "x", "x", "y"), h) }
        assertThrows(IllegalArgumentException::class.java) { MatchPuzzle(faces, h, maxFlips = 1) }
    }

    @Test
    fun `gate rejects tiny board with many flips and accepts a tight flip limit on a large board`() {
        val easy = FairnessGate.randomPlay({ MatchPuzzle(faces, h) }, { Flip(it.nextInt(4)) }, runs = 3000, maxInputs = 12)
        assertFalse(FairnessGate.passes(easy))
        val big = (0 until 8).flatMap { listOf("k$it", "k$it") }
        val hard = FairnessGate.randomPlay({ MatchPuzzle(big, h, maxFlips = 20) }, { Flip(it.nextInt(16)) }, runs = 5000, maxInputs = 20)
        assertTrue(FairnessGate.passes(hard))
    }
}
