package app.hadsa

import app.hadsa.domain.calcInSampleSize
import org.junit.Assert.assertEquals
import org.junit.Test

class ImageSamplingTest {
    @Test fun smallerThanRequestedKeepsFullSize() = assertEquals(1, calcInSampleSize(800, 600, 1080, 1080))
    @Test fun exactSizeKeepsFullSize() = assertEquals(1, calcInSampleSize(1080, 1080, 1080, 1080))
    @Test fun doubleSizeHalves() = assertEquals(2, calcInSampleSize(2160, 2160, 1080, 1080))
    @Test fun neverDropsBelowRequested() = assertEquals(2, calcInSampleSize(3000, 3000, 1080, 1080))
    @Test fun shortSideLimits() = assertEquals(1, calcInSampleSize(4000, 1500, 1080, 1080))
    @Test fun largeFactorIsPowerOfTwo() = assertEquals(8, calcInSampleSize(4320, 4320, 540, 540))
    @Test fun invalidInputsGiveOne() {
        assertEquals(1, calcInSampleSize(0, 100, 100, 100))
        assertEquals(1, calcInSampleSize(100, 100, 0, 100))
        assertEquals(1, calcInSampleSize(-5, -5, 10, 10))
    }
}
