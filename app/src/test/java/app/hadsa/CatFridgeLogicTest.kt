package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.SceneParams
import app.hadsa.domain.scene.CatFridgeLogic
import app.hadsa.domain.scene.CatFridgePhase
import app.hadsa.domain.scene.CatFridgeSpec
import app.hadsa.domain.scene.CatFridgeTouch
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatFridgeLogicTest {
    private val spec = CatFridgeSpec.from(SceneParams())
    private val aspect = 0.75
    private val asleep = CatFridgePhase.ASLEEP

    @Test fun fridgeBeatsCatWhenAsleepAndKeyOnlyAfterReveal() {
        assertEquals(CatFridgeTouch.FRIDGE, CatFridgeLogic.classify(spec.fridgeX, spec.fridgeY, spec, aspect, asleep))
        assertEquals(CatFridgeTouch.CAT, CatFridgeLogic.classify(spec.catX, spec.catY - 0.05, spec, aspect, asleep))
        // المفتاح تحت القطة: قبل الكشف لمسه يعدّ لمس القطة لا المفتاح.
        assertEquals(CatFridgeTouch.CAT, CatFridgeLogic.classify(spec.keyX, spec.keyY, spec, aspect, asleep))
        assertEquals(CatFridgeTouch.KEY, CatFridgeLogic.classify(spec.keyX, spec.keyY, spec, aspect, CatFridgePhase.REVEALED))
        val overlap = spec.copy(catX = spec.fridgeX, catY = spec.fridgeY)
        assertEquals(CatFridgeTouch.FRIDGE, CatFridgeLogic.classify(spec.fridgeX, spec.fridgeY, overlap, aspect, asleep))
        assertEquals(CatFridgeTouch.OTHER, CatFridgeLogic.classify(0.95, 0.05, spec, aspect, asleep))
    }

    @Test fun touchingTheCatNeverAdvancesButFridgeThenKeyDo() {
        assertEquals(asleep, CatFridgeLogic.onTouch(asleep, CatFridgeTouch.CAT))
        assertEquals(asleep, CatFridgeLogic.onTouch(asleep, CatFridgeTouch.KEY))
        assertEquals(CatFridgePhase.LURING, CatFridgeLogic.onTouch(asleep, CatFridgeTouch.FRIDGE))
        // أثناء مشي القطة لا يتغير شيء بلمس المفتاح أو الثلاجة.
        assertEquals(CatFridgePhase.LURING, CatFridgeLogic.onTouch(CatFridgePhase.LURING, CatFridgeTouch.KEY))
        assertEquals(CatFridgePhase.REVEALED, CatFridgeLogic.lureFinished(CatFridgePhase.LURING))
        assertEquals(asleep, CatFridgeLogic.lureFinished(asleep))
        assertEquals(CatFridgePhase.SOLVED, CatFridgeLogic.onTouch(CatFridgePhase.REVEALED, CatFridgeTouch.KEY))
    }

    @Test fun nearnessGuidesToFridgeThenKeyAndIsOneOnlyOnHit() {
        val far = CatFridgeLogic.nearness(0.95, 0.95, spec, aspect, asleep)
        val mid = CatFridgeLogic.nearness(spec.fridgeX + 0.3, spec.fridgeY, spec, aspect, asleep)
        val close = CatFridgeLogic.nearness(spec.fridgeX + 0.2, spec.fridgeY, spec, aspect, asleep)
        assertTrue(far < mid && mid < close && close < 1f)
        assertEquals(1f, CatFridgeLogic.nearness(spec.fridgeX, spec.fridgeY, spec, aspect, asleep), 0f)
        assertEquals(1f, CatFridgeLogic.nearness(spec.keyX, spec.keyY, spec, aspect, CatFridgePhase.REVEALED), 0f)
        assertEquals(0.9f, CatFridgeLogic.nearness(0.5, 0.5, spec, aspect, CatFridgePhase.LURING), 0f)
    }

    @Test fun realSceneLevelParsesAndAreasAreReachableAndSeparate() {
        val l = LevelParser.parse(File("src/main/assets/levels/pack02/s102.json").readText(Charsets.UTF_8), "ar")
        assertEquals("cat_fridge", l.scene!!.id)
        assertEquals(3, l.text.hints.size)
        val s = CatFridgeSpec.from(l.scene!!.params)
        for ((x, y, r) in listOf(
            Triple(s.fridgeX, s.fridgeY, s.fridgeRadius),
            Triple(s.catX, s.catY, s.catRadius),
            Triple(s.keyX, s.keyY, s.keyRadius),
        )) {
            assertTrue("نصف القطر لا يقل عن 0.055", r >= 0.055)
            assertTrue("المنطقة داخل اللوحة", x - r >= 0.0 && x + r <= 1.0 && y - r >= 0.0 && y + r <= 1.0)
        }
        // الثلاجة لا تتداخل مع القطة (وإلا صار لمس القطة يفتح الثلاجة).
        val gap = app.hadsa.domain.TouchLogic.distance(s.fridgeX, s.fridgeY, s.catX, s.catY, l.aspect)
        assertTrue("الثلاجة بعيدة عن القطة", gap > s.fridgeRadius + s.catRadius)
    }
}
