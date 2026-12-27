package app.hadsa.domain.core

/**
 * حفظ بإصدار وترحيل. ملف حفظ تالف أو بإصدار غير مفهوم لا يُسقط التطبيق:
 * تُنقل القيم القديمة إلى نسخة احتياطية `backup.<مفتاح>` ويبدأ الحفظ نظيفًا.
 *
 * @param current رقم إصدار المخطط الحالي (≥ 1).
 * @param migrations الدالة المفتاحها v ترحّل القيم من الإصدار v إلى v+1.
 */
class VersionedSave(
    private val store: KeyValueStore,
    private val current: Int,
    private val migrations: Map<Int, (Map<String, String>) -> Map<String, String>> = emptyMap(),
) {
    init { require(current >= 1) { "current must be >= 1" } }

    /** يقرأ كل القيم بعد الترحيل إلى الإصدار الحالي. */
    fun load(): Map<String, String> {
        val raw = store.get(VERSION_KEY)
        val stored: Int? = raw?.toIntOrNull()
        val values = store.keys()
            .filter { it != VERSION_KEY && !it.startsWith(BACKUP_PREFIX) }
            .associateWith { store.get(it).orEmpty() }
        if (raw == null) {
            // أول تشغيل، أو حفظ قديم بلا إصدار: يُعتبر الإصدار الحالي.
            store.put(VERSION_KEY, current.toString())
            return values
        }
        if (stored == null || stored < 1 || stored > current) {
            quarantine(values)
            store.put(VERSION_KEY, current.toString())
            return emptyMap()
        }
        var v = stored
        var out: Map<String, String> = values
        while (v < current) {
            val step = migrations[v]
            if (step == null) {
                quarantine(values)
                store.put(VERSION_KEY, current.toString())
                return emptyMap()
            }
            out = step(out)
            v++
        }
        if (stored != current) {
            for (k in values.keys) store.remove(k)
            for ((k, x) in out) store.put(k, x)
            store.put(VERSION_KEY, current.toString())
        }
        return out
    }

    fun write(key: String, value: String) {
        require(key != VERSION_KEY && !key.startsWith(BACKUP_PREFIX)) { "reserved key" }
        store.put(key, value)
    }

    private fun quarantine(values: Map<String, String>) {
        for ((k, v) in values) {
            store.put(BACKUP_PREFIX + k, v)
            store.remove(k)
        }
    }

    companion object {
        const val VERSION_KEY = "schema"
        const val BACKUP_PREFIX = "backup."
    }
}
