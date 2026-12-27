package app.hadsa

import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.OrderPuzzle
import app.hadsa.domain.puzzle.PuzzleStatus
import app.hadsa.domain.puzzle.Swap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderPuzzleTest {
    private val h = HintSet("a", "b", "c", "aha")
    private val t = listOf("a", "b", "c", "d")

    @Test
    fun `swapping into place solves`() {
        val p = OrderPuzzle(t, listOf("b", "a", "c", "d"), h)
        assertTrue(p.apply(Swap(0, 1)))
        assertEquals(PuzzleStatus.Solved, p.status)
        assertFalse(p.apply(Swap(0, 1)))
    }

    @Test
    fun `invalid swaps are ignored and not counted`() {
        val p = OrderPuzzle(t, listOf("b", "a", "c", "d"), h)
        assertFalse(p.apply(Swap(1, 1)))
        assertFalse(p.apply(Swap(0, 9)))
        assertFalse(p.apply(Swap(-1, 2)))
        assertEquals(0, p.moves)
    }

    @Test
    fun `min moves left counts cycles`() {
        // a,b,c,d ← d,c,b,a : دورتان (a↔d) و(b↔c) = 2
        assertEquals(2, OrderPuzzle(t, listOf("d", "c", "b", "a"), h).minMovesLeft())
        // دورة من 3: b,c,a,d = 2
        assertEquals(2, OrderPuzzle(t, listOf("b", "c", "a", "d"), h).minMovesLeft())
    }

    @Test
    fun `min moves is actually enough to solve`() {
        val p = OrderPuzzle(t, listOf("c", "d", "a", "b"), h)
        val need = p.minMovesLeft()
        assertEquals(2, need)
        p.apply(Swap(0, 2)); p.apply(Swap(1, 3))
        assertEquals(PuzzleStatus.Solved, p.status)
    }

    @Test
    fun `move limit fails the puzzle`() {
        val p = OrderPuzzle(t, listOf("d", "c", "b", "a"), h, moveLimit = 2)
        p.apply(Swap(0, 1)); p.apply(Swap(0, 1))
        assertEquals(PuzzleStatus.Failed("moves"), p.status)
    }

    @Test
    fun `correct count tracks progress`() {
        val p = OrderPuzzle(t, listOf("a", "c", "b", "d"), h)
        assertEquals(2, p.correctCount)
        p.apply(Swap(1, 2))
        assertEquals(4, p.correctCount)
    }

    @Test
    fun `bad setups are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { OrderPuzzle(t, t, h) }
        assertThrows(IllegalArgumentException::class.java) { OrderPuzzle(t, listOf("a", "b", "c", "x"), h) }
        assertThrows(IllegalArgumentException::class.java) { OrderPuzzle(listOf("a", "b"), listOf("b", "a"), h) }
    }

    @Test
    fun `random swaps on six items pass the gate but on three items fail`() {
        val six = listOf("a", "b", "c", "d", "e", "f")
        val start6 = listOf("f", "e", "d", "c", "b", "a")
        val r6 = FairnessGate.randomPlay({ OrderPuzzle(six, start6, h) }, { Swap(it.nextInt(6), it.nextInt(6)) }, runs = 5000, maxInputs = 12)
        assertTrue(FairnessGate.passes(r6))
        val three = listOf("a", "b", "c")
        val r3 = FairnessGate.randomPlay({ OrderPuzzle(three, listOf("b", "a", "c"), h) }, { Swap(it.nextInt(3), it.nextInt(3)) }, runs = 3000, maxInputs = 12)
        assertFalse(FairnessGate.passes(r3))
    }
}
