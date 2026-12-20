package app.hadsa.domain

/** ملف مرحلة تعذّرت قراءته، مع السبب. */
data class LoadProblem(val file: String, val reason: String)

/** نتيجة تحميل حزمة: المراحل السليمة مرتبة، والمشاكل التي أُسقطت بسببها ملفات (T-117). */
data class LoadReport(val levels: List<Level>, val problems: List<LoadProblem>) {
    companion object {
        val EMPTY = LoadReport(emptyList(), emptyList())
    }
}

/**
 * يحوّل نصوص ملفات المراحل ([files]: اسم الملف ← محتوى JSON) إلى [LoadReport] بلغة [languageTag].
 * أي ملف يفشل تحليله لا يُسقَط بصمت: يدخل في [LoadReport.problems] باسمه وسببه.
 * منطق نقي بلا Android، يُختبر في CI على ملفات الحزمة الفعلية.
 */
fun buildLoadReport(files: Map<String, String>, languageTag: String): LoadReport {
    val levels = mutableListOf<Level>()
    val problems = mutableListOf<LoadProblem>()
    for ((name, json) in files.toSortedMap()) {
        try {
            levels += LevelParser.parse(json, languageTag)
        } catch (e: Exception) {
            problems += LoadProblem(name, e.message ?: e::class.java.simpleName)
        }
    }
    return LoadReport(levels.sortedBy { it.order }, problems)
}
