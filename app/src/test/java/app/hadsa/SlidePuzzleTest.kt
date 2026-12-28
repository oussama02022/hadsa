package app.hadsa

import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.PuzzleStatus
import app.hadsa.domain.puzzle.Slide
import app.hadsa.domain.puzzle.SlidePuzzle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SlidePuzzleTest {
    private val h = HintSet("a", "b", "c", "aha")

    // لوحة 3×3: الفراغ يبدأ في 8. تقليب: 7 ثم 4 ثم 5
    private val scramble = listOf(7, 4, 3)

    @Test
    fun `reversing the scramble solves`() {
        val p = SlidePuzzle(3, 3, scramble, h)
        assertEquals(3, p.blankCell)
        // عكس: الفراغ عند 3 ← يرجع إلى 4 ثم 7 ثم 8 بلمس تلك الخلايا
        listOf(4, 7, 8).forEach { assertTrue(p.apply(Slide(it))) }
        assertEquals(PuzzleStatus.Solved, p.status)
        assertFalse(p.apply(Slide(7)))
    }

    @Test
    fun `moves counted only when valid`() {
        val p = SlidePuzzle(3, 3, listOf(7), h) // الفراغ عند 7
        assertFalse(p.apply(Slide(0)))
        assertFalse(p.apply(Slide(99)))
        assertEquals(0, p.moves)
        assertTrue(p.apply(Slide(8)))
        assertEquals(1, p.moves)
    }

    @Test
    fun `correct count tracks`() {
        val p = SlidePuzzle(3, 3, listOf(7), h)
        assertEquals(7, p.correctCount) // 1..7 في مكانها، والبلاطة 8 انتقلت
    }

    @Test
    fun `move limit fails`() {
        val p = SlidePuzzle(3, 3, listOf(7, 4, 3), h, maxMoves = 2)
        p.apply(Slide(0)); p.apply(Slide(3))
        assertEquals(PuzzleStatus.Failed("moves"), p.status)
    }

    @Test
    fun `bad scrambles rejected`() {
        assertThrows(IllegalArgumentException::class.java) { SlidePuzzle(3, 3, emptyList(), h) }
        assertThrows(IllegalArgumentException::class.java) { SlidePuzzle(3, 3, listOf(0), h) }
        assertThrows(IllegalArgumentException::class.java) { SlidePuzzle(3, 3, listOf(7, 8), h) }
    }

    @Test
    fun `random touches on a 3x3 board pass the gate`() {
        val p = { SlidePuzzle(3, 3, listOf(7, 4, 3, 0, 1, 2, 5), h) }
        val r = FairnessGate.randomPlay(p, { Slide(it.nextInt(9)) }, runs = 10000, maxInputs = 12)
        assertTrue(FairnessGate.passes(r))
    }
}
