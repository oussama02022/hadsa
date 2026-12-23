package app.hadsa

import app.hadsa.domain.Circle
import app.hadsa.domain.Level
import app.hadsa.domain.LevelParser
import app.hadsa.domain.LevelType
import app.hadsa.domain.TouchLogic
import app.hadsa.domain.buildLoadReport
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** حارس لمحتوى الحزمة الأولى: يفشل في CI إن كسر أحد ملفات المراحل قاعدة لعب. */
class LevelContentTest {
    private val dir = File("src/test/fixtures/levels/pack01")
    private val files = dir.listFiles { f -> f.name.endsWith(".json") }!!.sortedBy { it.name }

    private fun load(tag: String): List<Level> =
        files.map { LevelParser.parse(it.readText(Charsets.UTF_8), tag) }.sortedBy { it.order }

    private fun overlap(a: Circle, b: Circle, aspect: Double) =
        TouchLogic.distance(a.x, a.y, b.x, b.y, aspect) < a.radius + b.radius

    /** T-117: لا مرحلة تسقط بصمت. حذف حقل مطلوب من أي ملف يُفشل هذا الاختبار بدل أن يختفي. */
    @Test fun everyJsonFileLoadsInBothLanguagesWithNoProblems() {
        val texts = files.associate { it.name to it.readText(Charsets.UTF_8) }
        for (tag in listOf("ar", "en")) {
            val report = buildLoadReport(texts, tag)
            assertTrue("$tag: ${report.problems}", report.problems.isEmpty())
            assertEquals("$tag: عدد المراحل المحمّلة يساوي عدد الملفات", files.size, report.levels.size)
        }
    }

    @Test fun packHasConsecutiveOrderAndUniqueIds() {
        val levels = load("en")
        // كان العدد ثابتاً (10)؛ الحزمة تنمو بدفعات المصنع، فنشترط تسلسلاً بلا فجوات فقط.
        assertTrue(levels.size >= 10)
        assertEquals((1..levels.size).toList(), levels.map { it.order })
        assertEquals(levels.size, levels.map { it.id }.toSet().size)
    }

    @Test fun everyLevelParsesInBothLanguagesWithNonEmptyText() {
        for (tag in listOf("ar", "en")) {
            load(tag).forEach {
                assertTrue("${it.id}/$tag", it.text.title.isNotBlank() && it.text.instruction.isNotBlank() && it.text.aha.isNotBlank())
                assertTrue("${it.id}/$tag hints", it.text.hints.isNotEmpty())
            }
        }
    }

    @Test fun textsFollowTheVoiceRulesOfT108() {
        val ar = load("ar").associateBy { it.id }
        val en = load("en").associateBy { it.id }
        assertEquals(ar.keys, en.keys)
        for (id in ar.keys) {
            for ((tag, level) in listOf("ar" to ar.getValue(id), "en" to en.getValue(id))) {
                assertEquals("$id/$tag: ثلاثة تلميحات متدرجة", 3, level.text.hints.size)
                assertTrue("$id/$tag: التعليمة أطول من 90 حرفاً", level.text.instruction.length <= 90)
                assertTrue("$id/$tag: جملة آه أطول من 100 حرف", level.text.aha.length <= 100)
                assertEquals("$id/$tag: تلميحات مكررة", level.text.hints.size, level.text.hints.toSet().size)
            }
            assertEquals("$id: عدد التلميحات بين اللغتين", ar.getValue(id).text.hints.size, en.getValue(id).text.hints.size)
        }
    }

    @Test fun noTwoAdjacentLevelsShareAType() {
        val types = load("en").map { it.type }
        types.zipWithNext().forEachIndexed { i, (a, b) -> assertNotEquals("المرحلتان ${i + 1} و${i + 2}", a, b) }
    }

    @Test fun touchTargetsAreInsideWarmRadii() {
        load("en").filter { it.type == LevelType.TOUCH }.forEach {
            val t = it.touch!!
            assertTrue(it.id, t.warm.near > t.warm.close && t.warm.close >= t.target.radius)
        }
    }

    @Test fun dragItemsStartOutsideSlotsAndSlotsDoNotOverlap() {
        load("en").filter { it.type == LevelType.DRAG }.forEach { level ->
            val spec = level.drag!!
            spec.items.forEach { item ->
                spec.slots.forEach { slot ->
                    val d = TouchLogic.distance(item.startX, item.startY, slot.circle.x, slot.circle.y, level.aspect)
                    assertTrue("${level.id}: ${item.id} يبدأ داخل ${slot.id}", d > slot.circle.radius)
                }
            }
            for (i in spec.slots.indices) for (j in i + 1 until spec.slots.size) {
                assertTrue("${level.id}: تداخل الخانتين", !overlap(spec.slots[i].circle, spec.slots[j].circle, level.aspect))
            }
        }
    }

    @Test fun doubtDecoysNeverOverlapTheAnswer() {
        load("en").filter { it.type == LevelType.DOUBT }.forEach { level ->
            val spec = level.doubt!!
            assertTrue(level.id, spec.decoys.isNotEmpty())
            spec.decoys.forEach {
                assertTrue("${level.id}: فخ يتقاطع مع الجواب", !overlap(it.circle, spec.answer, level.aspect))
            }
        }
    }
}
