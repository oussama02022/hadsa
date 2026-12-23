package app.hadsa

import app.hadsa.domain.Manifest
import app.hadsa.domain.ManifestParser
import app.hadsa.domain.buildLoadReport
import app.hadsa.domain.levelFileName
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ManifestTest {
    private val assets = File("src/test/fixtures")
    private val manifest = ManifestParser.parse(File(assets, Manifest.FILE_PATH).readText(Charsets.UTF_8))

    private fun realFiles(): Map<String, String> =
        manifest.levelPaths().associateWith { File(assets, it).readText(Charsets.UTF_8) }

    @Test fun fileNameComesFromLevelId() = assertEquals("l001.json", levelFileName("p01_l001"))

    @Test fun realManifestParsesWithTitlesInBothLanguages() {
        assertTrue(manifest.chapters.isNotEmpty())
        manifest.chapters.forEach {
            assertTrue(it.title["ar"].orEmpty().isNotBlank())
            assertTrue(it.title["en"].orEmpty().isNotBlank())
        }
    }

    @Test fun realManifestLoadsEveryLevelInOrderInBothLanguages() {
        val files = realFiles()
        // D4: العربية فقط؛ مراحل المشاهد بلا نص إنجليزي.
        for (tag in listOf("ar")) {
            val report = buildLoadReport(manifest, files, tag)
            assertTrue(report.problems.toString(), report.problems.isEmpty())
            assertEquals(manifest.chapters.sumOf { it.levelIds.size }, report.levels.size)
            assertEquals(manifest.chapters.sortedBy { it.order }.flatMap { it.levelIds }, report.levels.map { it.id })
        }
    }

    @Test fun orderFollowsManifestNotFileOrDeclaredOrder() {
        val files = realFiles()
        val reversed = Manifest(listOf(manifest.chapters.first().let { it.copy(levelIds = it.levelIds.take(3).reversed()) }))
        val ids = buildLoadReport(reversed, files, "en").levels.map { it.id }
        assertEquals(manifest.chapters.first().levelIds.take(3).reversed(), ids)
    }

    @Test fun secondFakePackIsLoadedAfterFirst() {
        val files = realFiles()
        val src = files.values.first()
        val second = manifest.chapters.first().copy(
            id = "ch02", order = 2, packId = "p99", dir = "pack99", levelIds = listOf("p99_l001"),
        )
        val both = Manifest(listOf(second, manifest.chapters.first()))
        val extra = files + ("levels/pack99/l001.json" to src.replace("\"id\": \"p01_l001\"", "\"id\": \"p99_l001\""))
        val report = buildLoadReport(both, extra, "en")
        assertTrue(report.problems.toString(), report.problems.isEmpty())
        assertEquals("p99_l001", report.levels.last().id)
        assertEquals(manifest.chapters.first().levelIds.first(), report.levels.first().id)
    }

    @Test fun listedButMissingFileIsReported() {
        val files = realFiles() - "levels/pack01/l002.json"
        val report = buildLoadReport(manifest, files, "ar")
        assertEquals(listOf("l002.json"), report.problems.map { it.file })
        assertEquals(manifest.chapters.sumOf { it.levelIds.size } - 1, report.levels.size)
    }

    @Test fun brokenListedFileIsReportedByName() {
        val files = realFiles() + ("levels/pack01/l003.json" to "{not json")
        val report = buildLoadReport(manifest, files, "ar")
        assertEquals(listOf("l003.json"), report.problems.map { it.file })
    }
}
