package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.AnswerResult
import app.hadsa.domain.scene.BalanceSpec
import app.hadsa.domain.scene.BalanceState
import app.hadsa.domain.scene.Tilt
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BalanceLogicTest {
    private val spec = BalanceSpec.from(SceneParams())

    /** الحل الأمثل: 3 ضد 3 ثم 1 ضد 1. يجب أن ينجح لكل موضع ممكن للعملة الثقيلة. */
    private fun solve(heavy: Int): Int {
        var attempt = 0
        while (BalanceState.heavyFor(spec, attempt) != heavy) attempt++
        val st = BalanceState(spec, attempt)
        for (c in 0..2) st.placeLeft(c)
        for (c in 3..5) st.placeRight(c)
        val group = when (st.weigh()!!) {
            Tilt.Left -> listOf(0, 1, 2)
            Tilt.Right -> listOf(3, 4, 5)
            Tilt.Level -> listOf(6, 7, 8)
        }
        st.left.clear(); st.right.clear()
        st.placeLeft(group[0]); st.placeRight(group[1])
        val pick = when (st.weigh()!!) {
            Tilt.Left -> group[0]
            Tilt.Right -> group[1]
            Tilt.Level -> group[2]
        }
        assertEquals(AnswerResult.Correct, st.answer(pick))
        return pick
    }

    @Test fun optimalStrategyAlwaysFindsHeavyCoinInTwoWeighings() {
        val found = mutableSetOf<Int>()
        for (h in 0 until 9) found.add(solve(h))
        assertEquals(9, found.size)
    }

    @Test fun heavyCoinChangesBetweenAttemptsAndIsInRange() {
        val seen = (0 until 40).map { BalanceState.heavyFor(spec, it) }
        assertTrue(seen.all { it in 0 until 9 })
        assertTrue(seen.toSet().size >= 5)
        assertTrue((1 until 40).count { seen[it] == seen[it - 1] } < 12)
    }

    @Test fun weighingsLimitedAndPansNeedCoins() {
        val st = BalanceState(spec, 0)
        assertNull(st.weigh()) // كفّتان فارغتان
        st.placeLeft(0); st.placeRight(1)
        assertNotNull(st.weigh()); assertNotNull(st.weigh())
        assertNull(st.weigh()) // انتهت الوزنتان
        assertEquals(0, st.weighingsLeft)
    }

    @Test fun cannotAnswerBeforeUsingBothWeighings() {
        val st = BalanceState(spec, 0)
        assertEquals(AnswerResult.NotYet, st.answer(st.heavy))
        st.placeLeft(0); st.placeRight(1); st.weigh()
        assertEquals(AnswerResult.NotYet, st.answer(st.heavy))
        st.weigh()
        assertEquals(AnswerResult.Correct, st.answer(st.heavy))
        assertEquals(AnswerResult.Wrong, st.answer((st.heavy + 1) % 9))
    }

    @Test fun movingCoinBetweenPansAndCapacity() {
        val st = BalanceState(spec, 0)
        for (c in 0..3) assertTrue(st.placeLeft(c))
        assertTrue(!st.placeLeft(4)) // الكفّة ممتلئة (4)
        assertTrue(st.placeRight(0)) // ينتقل من اليسار إلى اليمين
        assertTrue(0 !in st.left && 0 in st.right)
    }

    @Test fun realLevelParses() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s015.json").readText(Charsets.UTF_8), "ar")
        assertEquals("coin_balance", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        assertEquals(9, BalanceSpec.from(l.scene!!.params).coins)
    }
}
