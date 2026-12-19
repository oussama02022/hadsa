package app.hadsa.data

import android.content.Context
import android.util.Log
import app.hadsa.AppLanguage
import app.hadsa.domain.Level
import app.hadsa.domain.LevelParser
import app.hadsa.domain.LevelType

class LevelRepository(private val context: Context) {

    /** مراحل الحزمة المدعومة، مرتبة. الأنواع التي لم تُبنَ شاشتها بعد تُتجاهل. */
    fun loadLevels(packId: String, language: AppLanguage): List<Level> {
        val dir = "levels/$packId"
        val files = context.assets.list(dir).orEmpty().filter { it.endsWith(".json") }
        return files.mapNotNull { name ->
            runCatching {
                val json = context.assets.open("$dir/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
                LevelParser.parse(json, language.tag)
            }.onFailure { Log.w(TAG, "تعذّر قراءة المرحلة $name", it) }.getOrNull()
        }.filter { it.type in SUPPORTED }.sortedBy { it.order }
    }

    private companion object {
        val SUPPORTED = setOf(LevelType.TOUCH, LevelType.DRAG, LevelType.DOUBT)
        const val TAG = "LevelRepository"
    }
}
