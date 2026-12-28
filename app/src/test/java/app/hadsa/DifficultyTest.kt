package app.hadsa

import app.hadsa.domain.puzzle.Difficulty
import app.hadsa.domain.puzzle.PuzzleProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DifficultyTest {
    private fun p(id: String, steps: Int, br: Double, traps: Int = 0, rate: Double = 0.0) =
        PuzzleProfile(id, steps, br, traps, rate)

    @Test
    fun `more steps and branching raise the score`() {
        assertTrue(Difficulty.score(p("a", 3, 3.0)) < Difficulty.score(p("b", 5, 3.0)))
        assertTrue(Difficulty.score(p("a", 3, 2.0)) < Difficulty.score(p("b", 3, 6.0)))
    }

    @Test
    fun `traps raise the score up to a cap`() {
        val base = Difficulty.score(p("a", 3, 3.0))
        assertTrue(Difficulty.score(p("b", 3, 3.0, traps = 2)) > base)
        assertEquals(Difficulty.score(p("c", 3, 3.0, traps = 5)), Difficulty.score(p("d", 3, 3.0, traps = 40)))
    }

    @Test
    fun `easy random success lowers the score`() {
        assertTrue(Difficulty.score(p("a", 4, 3.0, rate = 0.5)) < Difficulty.score(p("b", 4, 3.0, rate = 0.0)))
    }

    @Test
    fun `score stays within 0 to 100`() {
        assertTrue(Difficulty.score(p("a", 1, 1.0, rate = 1.0)) in 0..100)
        assertEquals(100, Difficulty.score(p("z", 50, 20.0, traps = 99)))
    }

    @Test
    fun `curve check flags a level easier than its predecessor`() {
        val ok = listOf(p("1", 3, 2.0), p("2", 4, 3.0), p("3", 5, 3.0, 1))
        assertTrue(Difficulty.checkCurve(ok).isEmpty())
        val bad = listOf(p("1", 5, 4.0, 2), p("2", 2, 2.0), p("3", 6, 4.0, 2))
        val v = Difficulty.checkCurve(bad)
        assertEquals(1, v.size)
        assertEquals("2", v[0].id)
    }

    @Test
    fun `tolerance forgives small dips`() {
        val dip = listOf(p("1", 4, 3.0, 1), p("2", 4, 3.0, 0))
        assertTrue(Difficulty.checkCurve(dip).isNotEmpty())
        assertTrue(Difficulty.checkCurve(dip, tolerance = 10).isEmpty())
    }

    @Test
    fun `invalid profiles are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { PuzzleProfile("x", 0, 2.0) }
        assertThrows(IllegalArgumentException::class.java) { PuzzleProfile("x", 2, 0.5) }
        assertThrows(IllegalArgumentException::class.java) { PuzzleProfile("x", 2, 2.0, randomRate = 2.0) }
    }
}
