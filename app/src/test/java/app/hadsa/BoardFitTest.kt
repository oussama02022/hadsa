package app.hadsa

import app.hadsa.domain.BoardSize
import app.hadsa.domain.fitBoard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardFitTest {
    private val delta = 0.01f

    private fun assertFits(size: BoardSize, availW: Float, availH: Float, aspect: Double) {
        assertTrue("width ${size.width} exceeds $availW", size.width <= availW + delta)
        assertTrue("height ${size.height} exceeds $availH", size.height <= availH + delta)
        assertEquals(aspect, (size.width / size.height).toDouble(), 0.001)
    }

    // شاشة 360×640 dp: بعد الحشوة والنصوص تبقى للوحة مساحة تقريبية 328×320.
    private val w = 328f
    private val h = 320f

    @Test fun landscapeImageIsLimitedByWidth() {
        val s = fitBoard(w, h, 4.0 / 3.0)
        assertEquals(328f, s.width, delta)
        assertEquals(246f, s.height, delta)
        assertFits(s, w, h, 4.0 / 3.0)
    }

    @Test fun portraitImageIsLimitedByHeight() {
        val s = fitBoard(w, h, 3.0 / 4.0)
        assertEquals(320f, s.height, delta)
        assertEquals(240f, s.width, delta)
        assertFits(s, w, h, 3.0 / 4.0)
    }

    @Test fun squareImageIsLimitedByTheSmallerSide() {
        val s = fitBoard(w, h, 1.0)
        assertEquals(320f, s.width, delta)
        assertEquals(320f, s.height, delta)
        assertFits(s, w, h, 1.0)
    }

    @Test fun exactFitUsesAllTheSpace() {
        val s = fitBoard(400f, 200f, 2.0)
        assertEquals(400f, s.width, delta)
        assertEquals(200f, s.height, delta)
    }

    @Test fun veryTallAndVeryWideSpacesStillFit() {
        assertFits(fitBoard(100f, 1000f, 1.5), 100f, 1000f, 1.5)
        assertFits(fitBoard(1000f, 100f, 0.5), 1000f, 100f, 0.5)
    }

    @Test fun invalidInputsGiveZeroSize() {
        val zero = BoardSize(0f, 0f)
        assertEquals(zero, fitBoard(0f, 100f, 1.0))
        assertEquals(zero, fitBoard(100f, -1f, 1.0))
        assertEquals(zero, fitBoard(100f, 100f, 0.0))
        assertEquals(zero, fitBoard(100f, 100f, Double.NaN))
        assertEquals(zero, fitBoard(100f, 100f, Double.POSITIVE_INFINITY))
    }
}
