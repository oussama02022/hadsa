package app.hadsa.data

import android.content.Context
import android.util.Log
import app.hadsa.AppLanguage
import app.hadsa.domain.Level
import app.hadsa.domain.LoadReport
import app.hadsa.domain.buildLoadReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LevelRepository(private val context: Context) {

    /**
     * مراحل الحزمة مرتبة مع تقرير بالمشاكل (T-117). الملف الذي يفشل تحليله لا يُسقَط بصمت:
     * يظهر في [LoadReport.problems] ويُسجَّل في Logcat.
     */
    suspend fun loadReport(packId: String, language: AppLanguage): LoadReport = withContext(Dispatchers.IO) {
        val dir = "levels/$packId"
        val names = context.assets.list(dir).orEmpty().filter { it.endsWith(".json") }
        val files = names.mapNotNull { name ->
            runCatching {
                name to context.assets.open("$dir/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.onFailure { Log.w(TAG, "تعذّر فتح الملف $name", it) }.getOrNull()
        }.toMap()
        val report = buildLoadReport(files, language.tag)
        val unreadable = names.size - files.size
        report.problems.forEach { Log.w(TAG, "مرحلة مُسقَطة: ${it.file} — ${it.reason}") }
        if (unreadable > 0) Log.w(TAG, "$unreadable ملف لم يُفتح")
        report
    }

    suspend fun loadLevels(packId: String, language: AppLanguage): List<Level> = loadReport(packId, language).levels

    private companion object {
        const val TAG = "LevelRepository"
    }
}
