package app.hadsa

import app.hadsa.domain.Progress
import app.hadsa.domain.RESUME
import app.hadsa.domain.Screen
import app.hadsa.domain.needsLevels
import app.hadsa.domain.resolveStartIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartIndexTest {
    private val ids = listOf("a", "b", "c")

    @Test fun resumeStartsAtFirstIncomplete() {
        val p = Progress().complete("a", 0)
        assertEquals(1, resolveStartIndex(RESUME, ids, p))
    }

    @Test fun resumeOnFreshProgressStartsAtZero() = assertEquals(0, resolveStartIndex(RESUME, ids, Progress()))

    @Test fun resumeWhenAllCompleteRestartsFromZero() {
        val all = Progress().complete("a", 0).complete("b", 0).complete("c", 0)
        assertEquals(0, resolveStartIndex(RESUME, ids, all))
    }

    @Test fun explicitIndexIsKept() = assertEquals(2, resolveStartIndex(2, ids, Progress()))

    @Test fun explicitIndexIsClampedIntoRange() {
        assertEquals(2, resolveStartIndex(99, ids, Progress()))
        assertEquals(0, resolveStartIndex(5, emptyList(), Progress()))
    }

    @Test fun resolvedIndexDoesNotDependOnLaterProgress() {
        // يُحسب مرة واحدة: بعد التثبيت لا يتغير حين يكتمل المستوى (وإلا قفز اللاعب لحظة النجاح).
        val fixed = resolveStartIndex(RESUME, ids, Progress())
        val afterSolving = resolveStartIndex(fixed, ids, Progress().complete("a", 5))
        assertEquals(0, afterSolving)
    }

    @Test fun onlyMapAndPlayNeedLevels() {
        assertTrue(Screen.MAP.needsLevels())
        assertTrue(Screen.PLAY.needsLevels())
        assertFalse(Screen.HOME.needsLevels())
        assertFalse(Screen.PICKER.needsLevels())
    }
}
