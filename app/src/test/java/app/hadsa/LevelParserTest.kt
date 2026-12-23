package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.domain.LevelType
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LevelParserTest {
    // مسار نسبي لمجلد الوحدة app/ عند تشغيل اختبارات Gradle.
    private fun levelJson(n: Int) =
        File("src/test/fixtures/levels/pack01/l%03d.json".format(n)).readText(Charsets.UTF_8)

    @Test fun parsesTouchLevelInArabic() {
        val l = LevelParser.parse(levelJson(1), "ar")
        assertEquals("p01_l001", l.id)
        assertEquals(LevelType.TOUCH, l.type)
        assertEquals("أين كوب الشاي؟", l.text.instruction)
        assertEquals(3, l.text.hints.size)
        assertNotNull(l.touch)
        assertEquals(0.62, l.touch!!.target.x, 1e-9)
    }

    @Test fun parsesSameLevelInEnglish() {
        val l = LevelParser.parse(levelJson(1), "en")
        assertEquals("Where is the tea glass?", l.text.instruction)
        assertEquals(3, l.text.hints.size)
    }

    @Test fun nonTouchLevelsHaveNoTouchSpec() {
        val drag = LevelParser.parse(levelJson(2), "en")
        assertEquals(LevelType.DRAG, drag.type)
        assertNull(drag.touch)
        assertEquals(LevelType.DOUBT, LevelParser.parse(levelJson(3), "en").type)
    }

    @Test(expected = Exception::class) fun unsupportedLanguageFails() {
        LevelParser.parse(levelJson(1), "fr")
    }

    @Test(expected = IllegalArgumentException::class) fun wrongSchemaVersionFails() {
        LevelParser.parse(levelJson(1).replace("\"schemaVersion\": 1", "\"schemaVersion\": 2"), "ar")
    }
}
