package app.hadsa

import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.PuzzleStatus
import app.hadsa.domain.puzzle.SelectInput.Submit
import app.hadsa.domain.puzzle.SelectInput.Toggle
import app.hadsa.domain.puzzle.SelectPuzzle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectPuzzleTest {
    private val h = HintSet("a", "b", "c", "aha")
    private val items = setOf("a", "b", "c", "d")
    private fun p(attempts: Int = 2) = SelectPuzzle(items, setOf("b", "d"), h, attempts)

    @Test
    fun `exact set submitted solves`() {
        val s = p()
        s.apply(Toggle("d")); s.apply(Toggle("b")); s.apply(Submit)
        assertEquals(PuzzleStatus.Solved, s.status)
        assertFalse(s.apply(Submit))
    }

    @Test
    fun `partial or extra selection is wrong and attempts run out`() {
        val s = p(2)
        s.apply(Toggle("b")); s.apply(Submit)
        assertEquals(PuzzleStatus.Playing, s.status)
        s.apply(Toggle("a")); s.apply(Submit)
        assertEquals(PuzzleStatus.Failed("attempts"), s.status)
    }

    @Test
    fun `toggle twice deselects`() {
        val s = p()
        s.apply(Toggle("a")); assertTrue(s.isSelected("a"))
        s.apply(Toggle("a")); assertFalse(s.isSelected("a"))
        assertEquals(0, s.selectedCount)
    }

    @Test
    fun `empty submit and unknown item are ignored`() {
        val s = p()
        assertFalse(s.apply(Submit))
        assertFalse(s.apply(Toggle("zzz")))
        assertEquals(0, s.attempts)
    }

    @Test
    fun `bad setups rejected`() {
        assertThrows(IllegalArgumentException::class.java) { SelectPuzzle(setOf("a", "b"), setOf("a"), h) }
        assertThrows(IllegalArgumentException::class.java) { SelectPuzzle(items, emptySet(), h) }
        assertThrows(IllegalArgumentException::class.java) { SelectPuzzle(items, items, h) }
        assertThrows(IllegalArgumentException::class.java) { SelectPuzzle(items, setOf("zz"), h) }
    }

    @Test
    fun `gate exposes odd-one-out of three and accepts pick-3-of-8`() {
        val three = setOf("a", "b", "c")
        val easy = FairnessGate.randomPlay(
            { SelectPuzzle(three, setOf("a"), h, 2) },
            { r -> if (r.nextInt(3) == 0) Submit else Toggle(r.pick(listOf("a", "b", "c"))) },
            runs = 3000, maxInputs = 12,
        )
        assertFalse(FairnessGate.passes(easy))

        val eight = (1..8).map { "i$it" }
        val hard = FairnessGate.randomPlay(
            { SelectPuzzle(eight.toSet(), setOf("i2", "i5", "i7"), h, 1) },
            { r -> if (r.nextInt(4) == 0) Submit else Toggle(r.pick(eight)) },
            runs = 10000, maxInputs = 14,
        )
        assertTrue(FairnessGate.passes(hard))
    }
}
