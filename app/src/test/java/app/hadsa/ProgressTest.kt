package app.hadsa

import app.hadsa.domain.LevelProgress
import app.hadsa.domain.LevelStatus
import app.hadsa.domain.statuses
import app.hadsa.domain.Progress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val ids = listOf("a", "b", "c")

    @Test fun completeAddsLevelAndCoins() {
        val p = Progress().complete("a", 5)
        assertTrue(p.isCompleted("a"))
        assertEquals(5, p.coins)
    }

    @Test fun completeIsIdempotent() {
        val once = Progress().complete("a", 5)
        val twice = once.complete("a", 5)
        assertSame(once, twice)
        assertEquals(5, twice.coins)
    }

    @Test fun negativeRewardIsTreatedAsZero() = assertEquals(0, Progress().complete("a", -3).coins)

    @Test fun openAllOpensEveryUncompletedLevelButKeepsCompleted() {
        val st = LevelProgress.statuses(ids, Progress().complete("a", 0), openAll = true)
        assertEquals(LevelStatus.COMPLETED, st[0])
        assertTrue(st.drop(1).all { it == LevelStatus.OPEN })
        assertTrue(LevelProgress.statuses(ids, Progress()).drop(1).all { it == LevelStatus.LOCKED })
    }

    @Test fun firstLevelAlwaysUnlocked() = assertTrue(LevelProgress.isUnlocked(ids, 0, Progress()))

    @Test fun nextLevelLocksUntilPreviousCompleted() {
        assertFalse(LevelProgress.isUnlocked(ids, 1, Progress()))
        assertTrue(LevelProgress.isUnlocked(ids, 1, Progress().complete("a", 0)))
        assertFalse(LevelProgress.isUnlocked(ids, 2, Progress().complete("a", 0)))
    }

    @Test fun outOfRangeIsLocked() = assertFalse(LevelProgress.isUnlocked(ids, 5, Progress()))

    @Test fun firstOpenIndexResumes() {
        assertEquals(0, LevelProgress.firstOpenIndex(ids, Progress()))
        assertEquals(2, LevelProgress.firstOpenIndex(ids, Progress().complete("a", 0).complete("b", 0)))
    }

    @Test fun firstOpenIndexNullWhenAllDone() {
        val all = Progress().complete("a", 0).complete("b", 0).complete("c", 0)
        assertNull(LevelProgress.firstOpenIndex(ids, all))
    }
}
