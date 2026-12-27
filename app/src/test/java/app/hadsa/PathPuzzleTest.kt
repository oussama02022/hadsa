package app.hadsa

import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.PathInput.Restart
import app.hadsa.domain.puzzle.PathInput.Undo
import app.hadsa.domain.puzzle.PathInput.Visit
import app.hadsa.domain.puzzle.PathPuzzle
import app.hadsa.domain.puzzle.PuzzleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PathPuzzleTest {
    private val h = HintSet("a", "b", "c", "aha")
    private val nodes = listOf("a", "b", "c", "d", "e")
    // سلسلة بسيطة a-b-c-d-e
    private val edges = listOf("a" to "b", "b" to "c", "c" to "d", "d" to "e")

    private fun p() = PathPuzzle(nodes, edges, h)

    @Test
    fun `walking the chain solves`() {
        val s = p()
        listOf("a", "b", "c", "d", "e").forEach { s.apply(Visit(it)) }
        assertEquals(PuzzleStatus.Solved, s.status)
        assertFalse(s.apply(Undo))
    }

    @Test
    fun `non adjacent or visited nodes are rejected`() {
        val s = p()
        s.apply(Visit("a"))
        assertFalse(s.apply(Visit("c")))
        assertFalse(s.apply(Visit("a")))
        assertEquals(setOf("b"), s.options())
    }

    @Test
    fun `dead end is detected and undo or restart recovers`() {
        val nodes2 = listOf("a", "b", "c", "d")
        val s = PathPuzzle(nodes2, listOf("a" to "b", "b" to "c", "c" to "d", "b" to "d"), h)
        s.apply(Visit("b")); s.apply(Visit("d")); s.apply(Visit("c"))
        assertTrue(s.isDeadEnd)
        assertTrue(s.apply(Undo)); assertTrue(s.apply(Undo)); assertTrue(s.apply(Undo))
        assertTrue(s.visited.isEmpty())
        s.apply(Visit("a")); s.apply(Restart)
        assertTrue(s.visited.isEmpty())
        assertFalse(s.apply(Restart))
    }

    @Test
    fun `unsolvable graphs are rejected at build`() {
        // نجمة: لا مسار هاملتوني
        val star = listOf("c", "x", "y", "z")
        assertThrows(IllegalArgumentException::class.java) {
            PathPuzzle(star, listOf("c" to "x", "c" to "y", "c" to "z"), h)
        }
    }

    @Test
    fun `bad setups rejected`() {
        assertThrows(IllegalArgumentException::class.java) { PathPuzzle(listOf("a", "b", "c"), emptyList(), h) }
        assertThrows(IllegalArgumentException::class.java) { PathPuzzle(nodes, listOf("a" to "zz"), h) }
        assertThrows(IllegalArgumentException::class.java) { PathPuzzle(nodes, listOf("a" to "a"), h) }
    }

    @Test
    fun `random walk on a 3x3 grid passes the gate`() {
        val ids = (0 until 9).map { "n$it" }
        // شبكة 3×3
        val e = mutableListOf<Pair<String, String>>()
        for (r in 0..2) for (c in 0..2) {
            if (c < 2) e += "n${r * 3 + c}" to "n${r * 3 + c + 1}"
            if (r < 2) e += "n${r * 3 + c}" to "n${(r + 1) * 3 + c}"
        }
        val r = FairnessGate.randomPlay({ PathPuzzle(ids, e, h) }, { Visit(it.pick(ids)) }, runs = 10000, maxInputs = 12)
        assertTrue(FairnessGate.passes(r))
    }
}
