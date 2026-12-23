package app.hadsa

import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.BallState
import app.hadsa.domain.scene.TiltBallLogic
import app.hadsa.domain.scene.TiltBallSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TiltBallLogicTest {
    private val spec = TiltBallSpec.from(SceneParams())
    private val aspect = 0.75

    private fun run(st0: BallState, gx: Double, gy: Double, seconds: Double): BallState {
        var st = st0
        repeat((seconds / 0.016).toInt()) { st = TiltBallLogic.step(st, gx, gy, 0.016, spec, aspect) }
        return st
    }

    @Test fun flatPhoneKeepsBallStill() {
        val s = TiltBallLogic.start(spec, aspect)
        val after = run(s, 0.0, 0.0, 2.0)
        assertEquals(s.x, after.x, 1e-9)
        assertEquals(s.y, after.y, 1e-9)
    }

    @Test fun tiltRollsBallTowardTiltDirection() {
        val s = TiltBallLogic.start(spec, aspect)
        val after = run(s, 1.0, 0.0, 0.5)
        assertTrue(after.x > s.x + 0.05)
        assertEquals(s.y, after.y, 1e-9)
    }

    @Test fun wallsKeepBallInsideBoard() {
        val after = run(TiltBallLogic.start(spec, aspect), 1.0, 1.0, 6.0)
        assertTrue(after.x <= 1.0 - spec.ballRadius + 1e-9)
        assertTrue(after.y <= 1.0 / aspect - spec.ballRadius + 1e-9)
        val back = run(after, -1.0, -1.0, 8.0)
        assertTrue(back.x >= spec.ballRadius - 1e-9 && back.y >= spec.ballRadius - 1e-9)
    }

    @Test fun hugeFrameGapIsClamped() {
        val a = TiltBallLogic.step(BallState(0.5, 0.5), 1.0, 0.0, 10.0, spec, aspect)
        val b = TiltBallLogic.step(BallState(0.5, 0.5), 1.0, 0.0, TiltBallLogic.MAX_DT, spec, aspect)
        assertEquals(b.x, a.x, 1e-12)
    }

    @Test fun slowBallInsideHoleFallsFastOneDoesNot() {
        val inHole = BallState(spec.holeX, spec.holeY / aspect)
        assertTrue(TiltBallLogic.fell(inHole, spec, aspect))
        assertEquals(1f, TiltBallLogic.nearness(inHole, spec, aspect), 0f)
        val fast = inHole.copy(vx = spec.maxFallSpeed + 0.5)
        assertFalse(TiltBallLogic.fell(fast, spec, aspect))
        assertTrue(TiltBallLogic.nearness(fast, spec, aspect) < 1f)
    }

    @Test fun nearnessGrowsAsBallApproachesHole() {
        val far = TiltBallLogic.nearness(TiltBallLogic.start(spec, aspect), spec, aspect)
        val mid = TiltBallLogic.nearness(BallState(spec.holeX - 0.3, spec.holeY / aspect), spec, aspect)
        val close = TiltBallLogic.nearness(BallState(spec.holeX - 0.12, spec.holeY / aspect), spec, aspect)
        assertTrue(far < mid && mid < close && close < 1f)
    }

    @Test fun ballCanActuallyReachHoleByTilting() {
        // تحقّق من قابلية الحل: ميل نحو الحفرة ثم تهدئة يُسقط الكرة.
        var st = TiltBallLogic.start(spec, aspect)
        var fell = false
        var t = 0.0
        while (t < 12.0 && !fell) {
            val dx = spec.holeX - st.x
            val dy = spec.holeY / aspect - st.y
            // تحكّم بسيط: ميل نحو الهدف مخمَّد بالسرعة.
            val gx = (dx * 3 - st.vx * 1.2).coerceIn(-1.0, 1.0)
            val gy = (dy * 3 - st.vy * 1.2).coerceIn(-1.0, 1.0)
            st = TiltBallLogic.step(st, gx, gy, 0.016, spec, aspect)
            fell = TiltBallLogic.fell(st, spec, aspect)
            t += 0.016
        }
        assertTrue(fell)
    }

    @Test fun sensorHelpers() {
        assertEquals(0.0, TiltBallLogic.tiltFromAccel(0.3), 0.0)
        assertEquals(1.0, TiltBallLogic.tiltFromAccel(30.0), 0.0)
        assertEquals(-0.5, TiltBallLogic.tiltFromAccel(-4.905), 1e-9)
        assertEquals(0.15, TiltBallLogic.smooth(0.0, 1.0), 1e-9)
        assertEquals(1.0, TiltBallLogic.smooth(0.0, 1.0, 5.0), 0.0)
    }
}
