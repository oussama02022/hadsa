package app.hadsa

import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.Press
import app.hadsa.domain.puzzle.PuzzleStatus
import app.hadsa.domain.puzzle.TogglePuzzle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TogglePuzzleTest {
    private val h = HintSet("a", "b", "c", "aha")

    @Test
    fun `pressing the scramble again solves it`() {
        val scramble = listOf(0, 4, 8)
        val p = TogglePuzzle(3, 3, scramble, h)
        assertTrue(p.litCount > 0)
        scramble.forEach { p.apply(Press(it)) }
        assertEquals(PuzzleStatus.Solved, p.status)
        assertFalse(p.apply(Press(0)))
    }

    @Test
    fun `a press flips the cell and its neighbours only`() {
        val p = TogglePuzzle(3, 3, listOf(4), h) // مركز: 5 مصابيح
        assertEquals(5, p.litCount)
        assertTrue(p.isOn(4) && p.isOn(1) && p.isOn(3) && p.isOn(5) && p.isOn(7))
        assertFalse(p.isOn(0))
    }

    @Test
    fun `corner press flips three`() {
        val p = TogglePuzzle(3, 3, listOf(0), h)
        assertEquals(3, p.litCount)
    }

    @Test
    fun `press order does not matter`() {
        val a = TogglePuzzle(4, 4, listOf(1, 6, 11), h)
        listOf(11, 1, 6).forEach { a.apply(Press(it)) }
        assertEquals(PuzzleStatus.Solved, a.status)
    }

    @Test
    fun `out of range press is ignored`() {
        val p = TogglePuzzle(3, 3, listOf(4), h)
        assertFalse(p.apply(Press(99))); assertFalse(p.apply(Press(-1)))
        assertEquals(0, p.presses)
    }

    @Test
    fun `press limit fails`() {
        val p = TogglePuzzle(3, 3, listOf(0, 4, 8), h, maxPresses = 2)
        p.apply(Press(1)); p.apply(Press(2))
        assertEquals(PuzzleStatus.Failed("presses"), p.status)
    }

    @Test
    fun `already solved start is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { TogglePuzzle(3, 3, emptyList(), h) }
        assertThrows(IllegalArgumentException::class.java) { TogglePuzzle(3, 3, listOf(4, 4), h) }
        assertThrows(IllegalArgumentException::class.java) { TogglePuzzle(3, 3, listOf(20), h) }
    }

    @Test
    fun `random presses on a 4x4 board pass the gate`() {
        val r = FairnessGate.randomPlay(
            { TogglePuzzle(4, 4, listOf(0, 5, 6, 10, 15), h) },
            { Press(it.nextInt(16)) }, runs = 10000, maxInputs = 12,
        )
        assertTrue(FairnessGate.passes(r))
    }
}
