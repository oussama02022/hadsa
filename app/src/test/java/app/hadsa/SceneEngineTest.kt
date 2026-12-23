package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.LevelType
import app.hadsa.domain.Proximity
import app.hadsa.domain.scene.SceneProgress
import app.hadsa.domain.scene.proximityForNearness
import app.hadsa.domain.scene.reportNearness
import app.hadsa.domain.scene.revealHint
import app.hadsa.domain.scene.solve
import app.hadsa.ui.scene.SceneRegistry
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** محرك المشاهد (ADR-019، S-1): القراءة، الحالة، وتطابق السجل مع scenes.json. */
class SceneEngineTest {
    private val sceneJson = """
        {"schemaVersion":1,"id":"p02_s001","packId":"p02","order":1,"type":"scene","difficulty":"easy",
         "languageDependent":true,"contentVersion":1,"reward":{"coins":7},
         "text":{"ar":{"title":"اطفئ النور","instruction":"أطفئ الغرفة.","hints":["أ","ب"],"aha":"المفتاح."}},
         "scene":{"id":"tap_target","params":{"x":0.25,"radius":0.1,"n":3,"label":"س","on":true,"skip":[1]}}}
    """.trimIndent()

    @Test fun parsesSceneLevelWithoutAssetAndEnglish() {
        val l = LevelParser.parse(sceneJson, "ar")
        assertEquals(LevelType.SCENE, l.type)
        assertEquals("", l.asset)
        assertEquals(7, l.coins)
        assertNull(l.touch)
        val spec = l.scene!!
        assertEquals("tap_target", spec.id)
        assertEquals(0.25, spec.params.double("x", 0.0), 1e-9)
        assertEquals(3, spec.params.int("n", 0))
        assertEquals("س", spec.params.string("label", ""))
        assertTrue(spec.params.bool("on", false))
        assertEquals(9.0, spec.params.double("missing", 9.0), 1e-9)
        assertFalse(spec.params.values.containsKey("skip")) // المصفوفات غير مدعومة في v1
    }

    @Test fun nearnessMapsToProximity() {
        assertEquals(Proximity.FAR, proximityForNearness(0f))
        assertEquals(Proximity.FAR, proximityForNearness(0.39f))
        assertEquals(Proximity.NEAR, proximityForNearness(0.4f))
        assertEquals(Proximity.CLOSE, proximityForNearness(0.75f))
        assertEquals(Proximity.CLOSE, proximityForNearness(0.99f))
        assertEquals(Proximity.HIT, proximityForNearness(1f))
        assertEquals(Proximity.FAR, proximityForNearness(Float.NaN))
    }

    @Test fun reportNearnessClampsAndIgnoresNoChange() {
        val p = SceneProgress().reportNearness(5f)
        assertEquals(1f, p.nearness, 0f)
        assertEquals(Proximity.HIT, p.proximity)
        assertFalse("القرب وحده لا يحلّ المشهد", p.solved)
        assertSame(p, p.reportNearness(1f))
        assertEquals(0f, SceneProgress().reportNearness(-3f).nearness, 0f)
    }

    @Test fun solveIsIdempotentAndFreezesProgress() {
        val s = SceneProgress().solve()
        assertTrue(s.solved)
        assertEquals(Proximity.HIT, s.proximity)
        assertSame(s, s.solve())
        assertSame(s, s.reportNearness(0.1f))
    }

    @Test fun hintsAreCappedAndStopAfterSolve() {
        val level = LevelParser.parse(sceneJson, "ar")
        var p = SceneProgress()
        repeat(5) { p = p.revealHint(level) }
        assertEquals(2, p.hintsShown)
        val solved = SceneProgress().solve()
        assertSame(solved, solved.revealHint(level))
    }

    @Test fun registryMatchesScenesJson() {
        val d = JSONObject(File("src/main/assets/scenes.json").readText(Charsets.UTF_8))
        assertEquals(1, d.getInt("scenesVersion"))
        val arr = d.getJSONArray("scenes")
        val listed = List(arr.length()) { arr.getString(it) }.toSet()
        assertEquals(listed.size, arr.length())
        assertEquals("السجل وscenes.json يجب أن يتطابقا", listed, SceneRegistry.scenes.keys)
        SceneRegistry.scenes.values.forEach { assertNotNull(it) }
    }
}
