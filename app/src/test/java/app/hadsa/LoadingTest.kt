package app.hadsa

import app.hadsa.domain.LOADING_TOTAL_MS
import app.hadsa.domain.TIP_INTERVAL_MS
import app.hadsa.domain.loadingFraction
import app.hadsa.domain.loadingPercent
import app.hadsa.domain.shuffledTipOrder
import app.hadsa.domain.tipIndexAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadingTest {
    @Test fun totalUnderFiveSeconds() {
        assertTrue(LOADING_TOTAL_MS < 5000)
    }

    @Test fun startsAtZeroEndsAtHundred() {
        assertEquals(0, loadingPercent(0))
        assertEquals(100, loadingPercent(LOADING_TOTAL_MS))
        assertEquals(100, loadingPercent(LOADING_TOTAL_MS * 3))
        assertEquals(0, loadingPercent(-50))
    }

    @Test fun neverDecreases() {
        var last = -1f
        var ms = 0L
        while (ms <= LOADING_TOTAL_MS) {
            val f = loadingFraction(ms)
            assertTrue("نقص عند $ms", f >= last)
            last = f
            ms += 25
        }
    }

    @Test fun isNotALine() {
        // في منتصف الوقت يتمهل الشريط (دون 50%) كتحميل حقيقي
        assertTrue(loadingPercent(LOADING_TOTAL_MS / 2) < 50)
    }

    @Test fun tipChangesEveryInterval() {
        val order = listOf(3, 1, 4, 0, 2)
        assertEquals(3, tipIndexAt(0, order))
        assertEquals(3, tipIndexAt(TIP_INTERVAL_MS - 1, order))
        assertEquals(1, tipIndexAt(TIP_INTERVAL_MS, order))
        assertEquals(4, tipIndexAt(TIP_INTERVAL_MS * 2, order))
    }

    @Test fun shuffleIsPermutationAndSeeded() {
        val a = shuffledTipOrder(8, 1)
        assertEquals((0 until 8).toList(), a.sorted())
        assertEquals(a, shuffledTipOrder(8, 1))
        assertNotEquals(shuffledTipOrder(8, 1), shuffledTipOrder(8, 2))
    }
}
