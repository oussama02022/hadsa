package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.MouseDoorLogic
import app.hadsa.domain.scene.MouseDoorSpec
import app.hadsa.domain.scene.MouseDoorTouch
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MouseDoorLogicTest {
    private val spec = MouseDoorSpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun classifiesHoleDoorsAndWall() {
        assertEquals(MouseDoorTouch.Hole, MouseDoorLogic.classify(spec.holeX, spec.holeY, spec, aspect))
        for (i in 0 until 3) {
            assertEquals(MouseDoorTouch.Door(i), MouseDoorLogic.classify(spec.doorCenterX(i), spec.doorY, spec, aspect))
        }
        assertEquals(MouseDoorTouch.Wall, MouseDoorLogic.classify(0.02, 0.02, spec, aspect))
    }

    @Test fun holeWinsEvenIfADoorOverlapsIt() {
        val s = spec.copy(doorY = spec.holeY, doorH = 0.5, doorX0 = spec.holeX)
        assertEquals(MouseDoorTouch.Hole, MouseDoorLogic.classify(s.holeX, s.holeY, s, aspect))
    }

    @Test fun nearnessRisesTowardHoleAndIsOneOnHit() {
        val far = MouseDoorLogic.nearness(0.05, 0.05, spec, aspect)
        val mid = MouseDoorLogic.nearness(spec.holeX - 0.2, spec.holeY, spec, aspect)
        assertTrue(far < mid && mid < 1f)
        assertEquals(1f, MouseDoorLogic.nearness(spec.holeX, spec.holeY, spec, aspect), 0f)
    }

    @Test fun realLevelIsFairAndDoorsDoNotCoverHole() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s005.json").readText(Charsets.UTF_8), "ar")
        assertEquals("mouse_door", l.scene!!.id)
        val s = MouseDoorSpec.from(l.scene!!.params)
        assertTrue("هدف اللمس لا يقل عن 0.055", s.holeRadius >= 0.055)
        assertTrue(s.holeX - s.holeRadius >= 0.08 && s.holeX + s.holeRadius <= 0.92)
        assertEquals(MouseDoorTouch.Hole, MouseDoorLogic.classify(s.holeX, s.holeY, s, l.aspect))
        for (i in 0 until 3) assertTrue(s.doorCenterX(i) + s.doorW / 2 <= 1.0 && s.doorCenterX(i) - s.doorW / 2 >= 0.0)
    }
}
