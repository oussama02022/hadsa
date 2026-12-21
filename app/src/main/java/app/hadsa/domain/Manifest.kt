package app.hadsa.domain

import org.json.JSONObject

/** فصل في الفهرس: مراحله بالترتيب، ومجلده تحت `levels/` (T-120). */
data class ManifestChapter(
    val id: String,
    val order: Int,
    val packId: String,
    val dir: String,
    val title: Map<String, String>,
    val levelIds: List<String>,
)

/** `levels/manifest.json`: المصدر الوحيد لترتيب المراحل والفصول. */
data class Manifest(val chapters: List<ManifestChapter>) {
    /** مسارات ملفات المراحل نسبةً إلى مجلد assets، بترتيب الفصول ثم ترتيب المراحل داخلها. */
    fun levelPaths(): List<String> =
        chapters.sortedBy { it.order }.flatMap { ch ->
            ch.levelIds.map { "$LEVELS_DIR/${ch.dir}/${levelFileName(it)}" }
        }

    companion object {
        const val LEVELS_DIR = "levels"
        const val FILE_PATH = "levels/manifest.json"
    }
}

/** اسم ملف المرحلة من معرّفها: `p01_l001` ← `l001.json`. */
fun levelFileName(levelId: String): String = levelId.substringAfter('_') + ".json"

object ManifestParser {
    fun parse(json: String): Manifest {
        val o = JSONObject(json)
        require(o.getInt("manifestVersion") == 1) { "manifestVersion غير مدعوم" }
        val arr = o.getJSONArray("chapters")
        val chapters = (0 until arr.length()).map { i ->
            val c = arr.getJSONObject(i)
            val title = c.getJSONObject("title")
            val ids = c.getJSONArray("levels")
            ManifestChapter(
                id = c.getString("id"),
                order = c.getInt("order"),
                packId = c.getString("packId"),
                dir = c.getString("dir"),
                title = title.keys().asSequence().associateWith { title.getString(it) },
                levelIds = (0 until ids.length()).map { ids.getString(it) },
            )
        }
        return Manifest(chapters)
    }
}

/**
 * يبني [LoadReport] بترتيب الفهرس ([files]: مسار الأصل ← محتوى JSON).
 * ملف مذكور في الفهرس ومفقود أو فاسد يدخل في المشاكل ولا يُسقَط بصمت.
 */
fun buildLoadReport(manifest: Manifest, files: Map<String, String>, languageTag: String): LoadReport {
    val levels = mutableListOf<Level>()
    val problems = mutableListOf<LoadProblem>()
    for (path in manifest.levelPaths()) {
        val name = path.substringAfterLast('/')
        val json = files[path]
        if (json == null) {
            problems += LoadProblem(name, "الملف مذكور في الفهرس لكنه مفقود أو تعذّرت قراءته")
            continue
        }
        try {
            levels += LevelParser.parse(json, languageTag)
        } catch (e: Exception) {
            problems += LoadProblem(name, e.message ?: e::class.java.simpleName)
        }
    }
    return LoadReport(levels, problems)
}
