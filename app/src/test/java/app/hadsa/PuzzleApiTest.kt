package app.hadsa

import app.hadsa.domain.core.EventBus
import app.hadsa.domain.core.GameEvent
import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.HintController
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.Puzzle
import app.hadsa.domain.puzzle.PuzzleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleApiTest {
    private val hints = HintSet("a", "b", "c", "aha")

    /** لغز اختباري: يجب إدخال التسلسل الصحيح بالترتيب؛ أي خطأ يعيد البداية. */
    private class Sequence(private val code: List<Int>) : Puzzle<Int> {
        private var pos = 0
        override var status: PuzzleStatus = PuzzleStatus.Playing
            private set
        override val hints = HintSet("a", "b", "c", "aha")
        override fun apply(input: Int): Boolean {
            if (status != PuzzleStatus.Playing) return false
            if (input == code[pos]) { pos++; if (pos == code.size) status = PuzzleStatus.Solved }
            else pos = 0
            return true
        }
    }

    @Test
    fun `finished puzzle ignores input`() {
        val p = Sequence(listOf(1))
        assertTrue(p.apply(1))
        assertEquals(PuzzleStatus.Solved, p.status)
        assertFalse(p.apply(1))
    }

    @Test
    fun `hint tiers escalate emit events and stop at three`() {
        val bus = EventBus()
        val seen = mutableListOf<Int>()
        bus.on<GameEvent.HintUsed> { seen.add(it.tier) }
        val c = HintController("L1", hints, bus)
        assertEquals("a", c.next()); assertEquals("b", c.next()); assertEquals("c", c.next())
        assertEquals("c", c.next())
        assertEquals(listOf(1, 2, 3), seen)
        c.reset()
        assertEquals("a", c.next())
    }

    @Test
    fun `hint set rejects blank or identical hints`() {
        assertThrows(IllegalArgumentException::class.java) { HintSet("", "b", "c", "d") }
        assertThrows(IllegalArgumentException::class.java) { HintSet("x", "x", "c", "d") }
    }

    @Test
    fun `gate rejects a puzzle solved by one random tap`() {
        val easy = FairnessGate.randomPlay({ Sequence(listOf(0)) }, { it.nextInt(2) }, runs = 2000)
        assertTrue(easy.rate > 0.9)
        assertFalse(FairnessGate.passes(easy))
    }

    @Test
    fun `gate accepts a puzzle needing a long exact sequence`() {
        val code = listOf(3, 1, 4, 1, 5, 2, 0, 6)
        val r = FairnessGate.randomPlay({ Sequence(code) }, { it.nextInt(7) }, runs = 5000)
        assertTrue(FairnessGate.passes(r))
    }

    @Test
    fun `gate is deterministic for a seed`() {
        val a = FairnessGate.randomPlay({ Sequence(listOf(0, 1)) }, { it.nextInt(2) }, runs = 500, seed = 9)
        val b = FairnessGate.randomPlay({ Sequence(listOf(0, 1)) }, { it.nextInt(2) }, runs = 500, seed = 9)
        assertEquals(a, b)
    }
}
