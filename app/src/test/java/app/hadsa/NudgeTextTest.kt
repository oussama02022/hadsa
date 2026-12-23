package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.LevelType
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-218: نصوص تلميح الفخ تأتي من ملف المرحلة. */
class NudgeTextTest {
    private val dir = File("src/test/fixtures/levels/pack01")

    private fun doubtLevels(tag: String) =
        dir.listFiles { f -> f.name.endsWith(".json") }!!.sortedBy { it.name }
            .map { LevelParser.parse(it.readText(Charsets.UTF_8), tag) }
            .filter { it.type == LevelType.DOUBT }

    @Test fun everyDecoyNudgeHasTextInBothLanguages() {
        for (tag in listOf("ar", "en")) {
            val levels = doubtLevels(tag)
            assertTrue(levels.isNotEmpty())
            for (level in levels) for (decoy in level.doubt!!.decoys) {
                val text = level.text.nudges[decoy.nudge]
                assertTrue("${level.id}/$tag/${decoy.nudge}", !text.isNullOrBlank())
            }
        }
    }

    @Test fun nudgesDifferByLanguage() {
        val ar = doubtLevels("ar").first()
        val en = doubtLevels("en").first()
        val key = ar.doubt!!.decoys.first().nudge
        assertTrue(ar.text.nudges.getValue(key) != en.text.nudges.getValue(key))
    }

    @Test fun levelWithoutNudgesParsesToEmptyMap() {
        val json = File(dir, "l001.json").readText(Charsets.UTF_8)
        assertEquals(emptyMap<String, String>(), LevelParser.parse(json, "en").text.nudges)
    }
}
