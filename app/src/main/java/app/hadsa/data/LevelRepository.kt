package app.hadsa.data

import android.content.Context
import android.util.Log
import app.hadsa.AppLanguage
import app.hadsa.domain.LoadProblem
import app.hadsa.domain.LoadReport
import app.hadsa.domain.Manifest
import app.hadsa.domain.ManifestParser
import app.hadsa.domain.buildLoadReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LevelRepository(private val context: Context) {

    /**
     * كل المراحل بترتيب `levels/manifest.json` مع تقرير بالمشاكل (T-117، T-120).
     * الملف الذي يفشل تحليله لا يُسقَط بصمت: يظهر في [LoadReport.problems] ويُسجَّل في Logcat.
     */
    suspend fun loadReport(language: AppLanguage): LoadReport = withContext(Dispatchers.IO) {
        val manifest = try {
            ManifestParser.parse(readAsset(Manifest.FILE_PATH))
        } catch (e: Exception) {
            Log.w(TAG, "تعذّر قراءة الفهرس", e)
            return@withContext LoadReport(emptyList(), listOf(LoadProblem("manifest.json", e.message ?: "تعذّر قراءة الفهرس")))
        }
        val files = manifest.levelPaths().mapNotNull { path ->
            runCatching { path to readAsset(path) }
                .onFailure { Log.w(TAG, "تعذّر فتح الملف $path", it) }
                .getOrNull()
        }.toMap()
        val report = buildLoadReport(manifest, files, language.tag)
        report.problems.forEach { Log.w(TAG, "مرحلة مُسقَطة: ${it.file} — ${it.reason}") }
        report
    }

    private fun readAsset(path: String): String =
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private companion object {
        const val TAG = "LevelRepository"
    }
}
