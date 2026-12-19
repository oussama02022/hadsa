package app.hadsa

import app.hadsa.domain.Circle
import app.hadsa.domain.Proximity
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.TouchSpec
import app.hadsa.domain.WarmRadii
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TouchLogicTest {
    private val spec = TouchSpec(Circle(0.5, 0.5, 0.05), WarmRadii(near = 0.30, close = 0.15))

    @Test fun centerIsHit() = assertEquals(Proximity.HIT, TouchLogic.classify(0.5, 0.5, spec, 1.0))

    @Test fun insideRadiusIsHit() = assertEquals(Proximity.HIT, TouchLogic.classify(0.54, 0.5, spec, 1.0))

    @Test fun justOutsideTargetIsClose() = assertEquals(Proximity.CLOSE, TouchLogic.classify(0.56, 0.5, spec, 1.0))

    @Test fun midRangeIsNear() = assertEquals(Proximity.NEAR, TouchLogic.classify(0.5, 0.25, spec, 1.0))

    @Test fun farAway() = assertEquals(Proximity.FAR, TouchLogic.classify(0.05, 0.95, spec, 1.0))

    @Test fun justInsideTargetEdgeIsHit() = assertEquals(Proximity.HIT, TouchLogic.classify(0.549, 0.5, spec, 1.0))

    @Test fun wideImageScalesVerticalDistance() {
        // نسبة 2:1 → فرق رأسي 0.2 يساوي 0.1 بوحدة العرض، أي ضمن close (0.15) لا near.
        assertEquals(0.1, TouchLogic.distance(0.5, 0.7, 0.5, 0.5, aspect = 2.0), 1e-9)
        assertEquals(Proximity.CLOSE, TouchLogic.classify(0.5, 0.7, spec, 2.0))
    }

    @Test fun tallImageStretchesVerticalDistance() {
        // نسبة 0.5 → فرق رأسي 0.1 يساوي 0.2 بوحدة العرض، أي near لا close.
        assertEquals(Proximity.NEAR, TouchLogic.classify(0.5, 0.6, spec, 0.5))
    }

    @Test fun normalizedTouchInside() {
        val n = TouchLogic.normalizedTouch(540f, 270f, 1080f, 1080f)
        assertNotNull(n)
        assertEquals(0.5, n!!.first, 1e-9)
        assertEquals(0.25, n.second, 1e-9)
    }

    @Test fun normalizedTouchEdgesAreInside() {
        assertNotNull(TouchLogic.normalizedTouch(0f, 0f, 100f, 100f))
        assertNotNull(TouchLogic.normalizedTouch(100f, 100f, 100f, 100f))
    }

    @Test fun normalizedTouchOutsideIsNull() {
        assertNull(TouchLogic.normalizedTouch(-1f, 50f, 100f, 100f))
        assertNull(TouchLogic.normalizedTouch(50f, 101f, 100f, 100f))
    }

    @Test fun zeroSizeIsNull() {
        assertNull(TouchLogic.normalizedTouch(1f, 1f, 0f, 100f))
        assertNull(TouchLogic.normalizedTouch(1f, 1f, 100f, 0f))
    }
}
