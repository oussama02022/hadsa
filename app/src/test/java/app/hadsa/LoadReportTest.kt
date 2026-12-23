package app.hadsa

import app.hadsa.domain.LoadReport
import app.hadsa.domain.buildLoadReport
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadReportTest {
    private val dir = File("src/test/fixtures/levels/pack01")
    private fun real(name: String) = File(dir, name).readText(Charsets.UTF_8)

    @Test fun validFilesLoadSortedByOrderWithNoProblems() {
        val report = buildLoadReport(mapOf("l002.json" to real("l002.json"), "l001.json" to real("l001.json")), "en")
        assertEquals(listOf(1, 2), report.levels.map { it.order })
        assertTrue(report.problems.isEmpty())
    }

    @Test fun brokenJsonIsReportedWithFileNameNotDroppedSilently() {
        val report = buildLoadReport(mapOf("l001.json" to real("l001.json"), "bad.json" to "{not json"), "en")
        assertEquals(1, report.levels.size)
        assertEquals(listOf("bad.json"), report.problems.map { it.file })
        assertTrue(report.problems.single().reason.isNotBlank())
    }

    @Test fun missingRequiredFieldIsReported() {
        val broken = real("l001.json").replace("\"difficulty\"", "\"difficulty_removed\"")
        val report = buildLoadReport(mapOf("l001.json" to broken), "en")
        assertTrue(report.levels.isEmpty())
        assertEquals("l001.json", report.problems.single().file)
    }

    @Test fun unknownTypeIsReported() {
        val broken = real("l001.json").replace("\"type\": \"touch\"", "\"type\": \"swipe\"")
        val report = buildLoadReport(mapOf("l001.json" to broken), "en")
        assertEquals(listOf("l001.json"), report.problems.map { it.file })
    }

    @Test fun missingLanguageTextIsReportedPerLanguage() {
        val noEnglish = real("l001.json").replace("\"en\": {", "\"en_removed\": {")
        assertEquals(1, buildLoadReport(mapOf("l001.json" to noEnglish), "en").problems.size)
        assertTrue(buildLoadReport(mapOf("l001.json" to noEnglish), "ar").problems.isEmpty())
    }

    @Test fun emptyInputGivesEmptyReport() {
        assertEquals(LoadReport.EMPTY, buildLoadReport(emptyMap(), "en"))
    }

    @Test fun problemsAreListedInFileNameOrder() {
        val report = buildLoadReport(mapOf("b.json" to "x", "a.json" to "y"), "en")
        assertEquals(listOf("a.json", "b.json"), report.problems.map { it.file })
    }
}
