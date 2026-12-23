package app.hadsa

import app.hadsa.domain.LevelParser
import app.hadsa.ui.scene.SceneBackgrounds
import java.io.File
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneBackgroundsTest {
    @Test fun everyBgNamedInSceneLevelsIsRegistered() {
        val files = File("src/main/assets/levels/pack02").listFiles { f -> f.name.endsWith(".json") }!!
        var checked = 0
        for (f in files) {
            val l = LevelParser.parse(f.readText(Charsets.UTF_8), "ar")
            val bg = l.scene?.params?.string("bg", "").orEmpty()
            if (bg.isNotEmpty()) {
                assertNotNull("${l.id}: خلفية غير مسجّلة في SceneBackgrounds: $bg", SceneBackgrounds.resFor(bg))
                checked++
            }
        }
        assertTrue("يجب أن تستعمل مرحلة واحدة على الأقل خلفية", checked > 0)
    }

    @Test fun unknownOrBlankNamesFallBackToNoImage() {
        assertNull(SceneBackgrounds.resFor("no_such_bg"))
        assertNull(SceneBackgrounds.resFor(""))
        assertNull(SceneBackgrounds.resFor(null))
    }
}
