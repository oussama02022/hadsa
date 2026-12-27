package app.hadsa

import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.PuzzleStatus
import app.hadsa.domain.puzzle.SlotInput.Place
import app.hadsa.domain.puzzle.SlotInput.Take
import app.hadsa.domain.puzzle.SlotPuzzle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SlotPuzzleTest {
    private val h = HintSet("a", "b", "c", "aha")
    private fun p() = SlotPuzzle(
        items = setOf("i1", "i2", "i3", "decoy"),
        accepts = mapOf("s1" to setOf("i1"), "s2" to setOf("i2", "i3")),
        hints = h,
    )

    @Test
    fun `filling all slots correctly solves`() {
        val s = p()
        s.apply(Place("i1", "s1")); assertEquals(PuzzleStatus.Playing, s.status)
        s.apply(Place("i3", "s2"))
        assertEquals(PuzzleStatus.Solved, s.status)
        assertFalse(s.apply(Take("i1")))
    }

    @Test
    fun `decoy can be placed but does not solve`() {
        val s = p()
        s.apply(Place("i1", "s1")); s.apply(Place("decoy", "s2"))
        assertEquals(PuzzleStatus.Playing, s.status)
        assertEquals(1, s.correctCount)
        s.apply(Take("decoy")); s.apply(Place("i2", "s2"))
        assertEquals(PuzzleStatus.Solved, s.status)
    }

    @Test
    fun `occupied slot rejects and moving an item frees its old slot`() {
        val s = p()
        s.apply(Place("i1", "s2"))
        assertFalse(s.apply(Place("i2", "s2")))
        assertTrue(s.apply(Place("i1", "s1")))
        assertNull(s.itemIn("s2"))
        assertEquals("s1", s.slotOf("i1"))
    }

    @Test
    fun `unknown ids and empty take are ignored`() {
        val s = p()
        assertFalse(s.apply(Place("zzz", "s1")))
        assertFalse(s.apply(Place("i1", "nope")))
        assertFalse(s.apply(Take("i1")))
    }

    @Test
    fun `bad setups rejected`() {
        assertThrows(IllegalArgumentException::class.java) { SlotPuzzle(setOf("a"), mapOf("s" to setOf("a")), h) }
        assertThrows(IllegalArgumentException::class.java) {
            SlotPuzzle(setOf("a"), mapOf("s" to setOf("a"), "t" to setOf("zz")), h)
        }
    }

    @Test
    fun `gate exposes two slots two items and accepts five slots with decoys`() {
        val easy = FairnessGate.randomPlay(
            { SlotPuzzle(setOf("a", "b"), mapOf("s1" to setOf("a"), "s2" to setOf("b")), h) },
            { r -> if (r.nextBoolean()) Place("a", "s${r.nextInt(1, 2)}") else Place("b", "s${r.nextInt(1, 2)}") },
            runs = 3000,
        )
        assertFalse(FairnessGate.passes(easy))

        val items = (1..8).map { "i$it" }.toSet()
        val acc = (1..5).associate { "s$it" to setOf("i$it") }
        val hard = FairnessGate.randomPlay(
            { SlotPuzzle(items, acc, h) },
            { r -> if (r.nextInt(5) == 0) Take("i${r.nextInt(1, 8)}") else Place("i${r.nextInt(1, 8)}", "s${r.nextInt(1, 5)}") },
            runs = 5000, maxInputs = 14,
        )
        assertTrue(FairnessGate.passes(hard))
    }
}
