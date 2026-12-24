package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.scene.DarkMemoryLogic
import app.hadsa.domain.scene.DarkMemorySpec
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DarkMemoryLogicTest {
    private val s = DarkMemorySpec.from(SceneParams())
    private val aspect = 0.75

    @Test fun holdMustBeLongEnough() {
        assertFalse(DarkMemoryLogic.triggers(s.holdMs - 1, s))
        assertTrue(DarkMemoryLogic.triggers(s.holdMs, s))
    }

    @Test fun brightnessRampsHoldsFadesAndIsDarkBefore() {
        assertEquals(0f, DarkMemoryLogic.brightness(-1, s), 0f)
        assertEquals(0f, DarkMemoryLogic.brightness(0, s), 0f)
        assertTrue(DarkMemoryLogic.brightness(100, s) in 0.1f..0.9f)
        assertEquals(1f, DarkMemoryLogic.brightness(s.litMs - 1, s), 0f)
        assertTrue(DarkMemoryLogic.brightness(s.litMs + 200, s) in 0.1f..0.9f)
        assertEquals(0f, DarkMemoryLogic.brightness(s.litMs + DarkMemoryLogic.FADE_MS, s), 0f)
    }

    @Test fun safeCountsOnlyInTheDark() {
        assertTrue(DarkMemoryLogic.onSafe(s.safeX, s.safeY, s, aspect))
        assertFalse(DarkMemoryLogic.canSolve(1f))
        assertFalse(DarkMemoryLogic.canSolve(0.5f))
        assertTrue(DarkMemoryLogic.canSolve(0f))
        assertEquals(1f, DarkMemoryLogic.nearness(s.safeX, s.safeY, s, aspect), 0f)
        assertTrue(DarkMemoryLogic.nearness(0.05, 0.05, s, aspect) < DarkMemoryLogic.nearness(s.safeX - 0.2, s.safeY, s, aspect))
    }

    @Test fun realLevelParsesAndSwitchAndSafeAreSeparate() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s110.json").readText(Charsets.UTF_8), "ar")
        assertEquals("dark_memory", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val sp = DarkMemorySpec.from(l.scene!!.params)
        assertTrue(sp.switchRadius >= 0.055 && sp.safeRadius >= 0.055)
        assertTrue(TouchLogic.distance(sp.switchX, sp.switchY, sp.safeX, sp.safeY, l.aspect) > sp.switchRadius + sp.safeRadius)
        assertTrue(sp.safeX + sp.safeRadius <= 1.0 && sp.safeY + sp.safeRadius <= 1.0)
    }
}
