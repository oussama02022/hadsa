package app.hadsa.domain.motion

/**
 * خط زمني يجمع انتقالات لعدة قيم مسمّاة. يُبنى بـ [Builder] ثم يُقرأ بـ [sample] عند أي زمن.
 * بلا حالة ولا ساعة: نفس الزمن يعطي نفس القيم دائمًا (قابل للاختبار والإعادة).
 */
class Timeline private constructor(private val entries: List<Entry>) {
    data class Entry(val key: String, val startMs: Long, val tween: Tween)

    val durationMs: Long = entries.maxOfOrNull { it.startMs + it.tween.totalMs } ?: 0L

    /** قيمة كل مفتاح عند الزمن [tMs]. مع [reduceMotion] تُرجع القيم النهائية فورًا. */
    fun sample(tMs: Long, reduceMotion: Boolean = false): Map<String, Float> {
        val out = LinkedHashMap<String, Float>()
        val byKey = entries.groupBy { it.key }
        for ((key, list) in byKey) {
            val sorted = list.sortedBy { it.startMs }
            out[key] = if (reduceMotion) {
                sorted.last().tween.to
            } else {
                val started = sorted.lastOrNull { tMs >= it.startMs }
                if (started == null) sorted.first().tween.from
                else started.tween.valueAt(tMs - started.startMs)
            }
        }
        return out
    }

    fun isDone(tMs: Long): Boolean = tMs >= durationMs

    class Builder {
        private val list = mutableListOf<Entry>()
        private var cursor = 0L      // نهاية آخر مجموعة متسلسلة
        private var lastStart = 0L   // بداية آخر إضافة (لـ with)

        /** يبدأ بعد انتهاء كل ما سبق. */
        fun then(key: String, tween: Tween): Builder {
            val start = maxOf(cursor, list.maxOfOrNull { it.startMs + it.tween.totalMs } ?: 0L)
            list.add(Entry(key, start, tween))
            lastStart = start
            cursor = start + tween.totalMs
            return this
        }

        /** يبدأ مع آخر إضافة في اللحظة نفسها. */
        fun with(key: String, tween: Tween): Builder {
            list.add(Entry(key, lastStart, tween))
            cursor = maxOf(cursor, lastStart + tween.totalMs)
            return this
        }

        /** يؤخّر ما بعده [ms] ميلّي ثانية. */
        fun wait(ms: Long): Builder {
            require(ms >= 0)
            val end = list.maxOfOrNull { it.startMs + it.tween.totalMs } ?: 0L
            lastStart = end + ms
            cursor = lastStart
            return this
        }

        fun build(): Timeline = Timeline(list.toList())
    }

    companion object {
        fun build(block: Builder.() -> Unit): Timeline = Builder().apply(block).build()
    }
}
