package app.hadsa.domain.core

/** تخزين نصي بسيط مفتاح/قيمة. التطبيق يوفّر تنفيذًا فوق SharedPreferences، والاختبارات تستعمل MemoryStore. */
interface KeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
    fun keys(): Set<String>
}

class MemoryStore : KeyValueStore {
    private val map = LinkedHashMap<String, String>()
    override fun get(key: String): String? = map[key]
    override fun put(key: String, value: String) { map[key] = value }
    override fun remove(key: String) { map.remove(key) }
    override fun keys(): Set<String> = map.keys.toSet()
}
