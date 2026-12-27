package app.hadsa

import app.hadsa.domain.puzzle.BalanceInput.Guess
import app.hadsa.domain.puzzle.BalanceInput.Weigh
import app.hadsa.domain.puzzle.BalancePuzzle
import app.hadsa.domain.puzzle.CodeFeedback
import app.hadsa.domain.puzzle.CodePuzzle
import app.hadsa.domain.puzzle.DialPuzzle
import app.hadsa.domain.puzzle.FairnessGate
import app.hadsa.domain.puzzle.GuessCode
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.MemoryPuzzle
import app.hadsa.domain.puzzle.Pad
import app.hadsa.domain.puzzle.PuzzleStatus
import app.hadsa.domain.puzzle.Turn
import app.hadsa.domain.puzzle.WeighResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LastEnginesTest {
    private val h = HintSet("a", "b", "c", "aha")

    // ---------- Dial ----------
    @Test
    fun `dial turns wrap and linked dials move together`() {
        val p = DialPuzzle(3, 3, mapOf(0 to listOf(1)), listOf(0), h)
        assertEquals(1, p.valueOf(0)); assertEquals(1, p.valueOf(1)); assertEquals(0, p.valueOf(2))
        p.apply(Turn(0)); p.apply(Turn(0))
        assertEquals(PuzzleStatus.Solved, p.status) // 1+2 = 3 ≡ 0 لكلا القرصين
    }

    @Test
    fun `dial invalid turn ignored and bad setups rejected`() {
        val p = DialPuzzle(3, 4, emptyMap(), listOf(2), h)
        assertFalse(p.apply(Turn(9)))
        assertThrows(IllegalArgumentException::class.java) { DialPuzzle(3, 4, emptyMap(), emptyList(), h) }
        assertThrows(IllegalArgumentException::class.java) { DialPuzzle(3, 4, mapOf(0 to listOf(0)), listOf(1), h) }
    }

    @Test
    fun `dial turn limit fails`() {
        val p = DialPuzzle(3, 5, emptyMap(), listOf(0, 0), h, maxTurns = 2)
        p.apply(Turn(1)); p.apply(Turn(1))
        assertEquals(PuzzleStatus.Failed("turns"), p.status)
    }

    // ---------- Memory ----------
    private val pads = setOf("r", "g", "b")
    private val seq = listOf("r", "g", "g", "b")

    @Test
    fun `memory rounds grow and finish`() {
        val p = MemoryPuzzle(seq, pads, h)
        assertEquals(listOf("r"), p.toShow)
        p.apply(Pad("r"))
        assertEquals(2, p.round); assertEquals(listOf("r", "g"), p.toShow)
        listOf("r", "g").forEach { p.apply(Pad(it)) }
        listOf("r", "g", "g").forEach { p.apply(Pad(it)) }
        listOf("r", "g", "g", "b").forEach { p.apply(Pad(it)) }
        assertEquals(PuzzleStatus.Solved, p.status)
    }

    @Test
    fun `memory mistake costs a life and replays the round`() {
        val p = MemoryPuzzle(seq, pads, h, lives = 2)
        p.apply(Pad("r"))
        p.apply(Pad("r")); p.apply(Pad("b")) // خطأ
        assertEquals(1, p.livesLeft); assertEquals(0, p.entered); assertEquals(2, p.round)
        p.apply(Pad("r")); p.apply(Pad("b"))
        assertEquals(PuzzleStatus.Failed("wrong"), p.status)
    }

    @Test
    fun `memory unknown pad ignored and bad setup rejected`() {
        val p = MemoryPuzzle(seq, pads, h)
        assertFalse(p.apply(Pad("zzz")))
        assertThrows(IllegalArgumentException::class.java) { MemoryPuzzle(listOf("r", "g"), pads, h) }
    }

    // ---------- Balance ----------
    private val items = (1..9).map { "i$it" }

    @Test
    fun `balance weighings reveal the heavy side`() {
        val p = BalancePuzzle(items, "i5", 2, h)
        p.apply(Weigh(setOf("i1", "i2", "i3"), setOf("i4", "i5", "i6")))
        p.apply(Weigh(setOf("i4"), setOf("i5")))
        assertEquals(listOf(WeighResult.RightHeavier, WeighResult.RightHeavier), p.history)
        assertEquals(0, p.weighingsLeft)
        p.apply(Guess("i5"))
        assertEquals(PuzzleStatus.Solved, p.status)
    }

    @Test
    fun `balance rejects bad weighings and extra weighings`() {
        val p = BalancePuzzle(items, "i5", 1, h)
        assertFalse(p.apply(Weigh(setOf("i1"), setOf("i2", "i3"))))
        assertFalse(p.apply(Weigh(setOf("i1"), setOf("i1"))))
        assertFalse(p.apply(Weigh(emptySet(), emptySet())))
        assertFalse(p.apply(Weigh(setOf("zz"), setOf("i2"))))
        assertTrue(p.apply(Weigh(setOf("i1"), setOf("i2"))))
        assertEquals(WeighResult.Equal, p.history[0])
        assertFalse(p.apply(Weigh(setOf("i3"), setOf("i4"))))
    }

    @Test
    fun `balance wrong guess fails`() {
        val p = BalancePuzzle(items, "i5", 2, h)
        p.apply(Guess("i1"))
        assertEquals(PuzzleStatus.Failed("wrong"), p.status)
    }

    @Test
    fun `balance gate exposes 9 items and accepts 81`() {
        fun run(n: Int): Boolean {
            val ids = (1..n).map { "i$it" }
            val r = FairnessGate.randomPlay(
                { BalancePuzzle(ids, ids[n / 2], 3, h) },
                { rng -> Guess(rng.pick(ids)) }, runs = 10000, maxInputs = 3,
            )
            return FairnessGate.passes(r)
        }
        assertFalse(run(9))
        assertTrue(run(81))
    }

    // ---------- Code ----------
    @Test
    fun `code feedback counts exact and misplaced`() {
        val p = CodePuzzle(listOf(1, 2, 3, 4), 6, 8, h)
        p.apply(GuessCode(listOf(1, 3, 2, 5)))
        assertEquals(CodeFeedback(1, 2), p.history[0].second)
    }

    @Test
    fun `code feedback handles duplicates`() {
        val p = CodePuzzle(listOf(1, 1, 2, 3), 6, 8, h)
        p.apply(GuessCode(listOf(1, 2, 1, 1)))
        // 1 في مكانه (exact=1)؛ الباقي: السر {1,2,3} مقابل التخمين {2,1,1} → 1 و2 = misplaced 2
        assertEquals(CodeFeedback(1, 2), p.history[0].second)
    }

    @Test
    fun `code solved failed and invalid guesses`() {
        val p = CodePuzzle(listOf(1, 2, 3), 4, 2, h)
        assertFalse(p.apply(GuessCode(listOf(1, 2))))
        assertFalse(p.apply(GuessCode(listOf(1, 2, 9))))
        assertEquals(2, p.guessesLeft)
        p.apply(GuessCode(listOf(0, 0, 0))); p.apply(GuessCode(listOf(0, 0, 0)))
        assertEquals(PuzzleStatus.Failed("guesses"), p.status)
        val q = CodePuzzle(listOf(1, 2, 3), 4, 2, h)
        q.apply(GuessCode(listOf(1, 2, 3)))
        assertEquals(PuzzleStatus.Solved, q.status)
    }

    @Test
    fun `code gate accepts 4 of 6 with 8 guesses`() {
        val r = FairnessGate.randomPlay(
            { CodePuzzle(listOf(2, 5, 1, 3), 6, 8, h) },
            { rng -> GuessCode(List(4) { rng.nextInt(6) }) }, runs = 10000, maxInputs = 8,
        )
        assertTrue(FairnessGate.passes(r))
    }
}
