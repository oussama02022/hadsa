package app.hadsa.data

import android.content.Context
import android.util.Log
import app.hadsa.AppLanguage
import app.hadsa.domain.Level
import app.hadsa.domain.LevelParser
import app.hadsa.domain.LevelType

class LevelRepository(private val context: Context) {

    /** مراحل «المس» في الحزمة، مرتبة. الأنواع الأخرى تُتجاهل حتى تُبنى شاشاتها. */
    fun loadTouchLevels(packId: String, language: AppLanguage): List<Level> {
        val dir = "levels/$packId"
        val files = context.assets.list(dir).orEmpty().filter { it.endsWith(".json") }
        return files.mapNotNull { name ->
            runCatching {
                val json = context.assets.open("$dir/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
                LevelParser.parse(json, language.tag)
            }.onFailure { Log.w(TAG, "تعذّر قراءة المرحلة $name", it) }.getOrNull()
        }.filter { it.type == LevelType.TOUCH }.sortedBy { it.order }
    }

    private companion object {
        const val TAG = "LevelRepository"
    }
}
