package app.hadsa

import app.hadsa.domain.LevelProgress
import app.hadsa.domain.LevelStatus
import app.hadsa.domain.Progress
import app.hadsa.domain.statuses
import org.junit.Assert.assertEquals
import org.junit.Test

class LevelMapTest {
    private val ids = listOf("a", "b", "c", "d")

    @Test fun freshProgressOpensOnlyFirst() {
        assertEquals(
            listOf(LevelStatus.OPEN, LevelStatus.LOCKED, LevelStatus.LOCKED, LevelStatus.LOCKED),
            LevelProgress.statuses(ids, Progress()),
        )
    }

    @Test fun completingUnlocksNext() {
        val p = Progress().complete("a", 5).complete("b", 5)
        assertEquals(
            listOf(LevelStatus.COMPLETED, LevelStatus.COMPLETED, LevelStatus.OPEN, LevelStatus.LOCKED),
            LevelProgress.statuses(ids, p),
        )
    }

    @Test fun allCompleted() {
        val p = ids.fold(Progress()) { acc, id -> acc.complete(id, 1) }
        assertEquals(ids.map { LevelStatus.COMPLETED }, LevelProgress.statuses(ids, p))
    }

    @Test fun noLevelsGivesNoStatuses() {
        assertEquals(emptyList<LevelStatus>(), LevelProgress.statuses(emptyList(), Progress()))
    }
}
