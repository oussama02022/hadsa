package app.hadsa.domain.core

/**
 * ناقل أحداث بسيط من نوع إلى مستمعين. التسليم متزامن بترتيب الاشتراك.
 * إلغاء الاشتراك آمن أثناء التسليم، والاشتراك أثناء التسليم يبدأ من الحدث التالي.
 */
class EventBus {
    private class Entry(val type: Class<*>, val handler: (Any) -> Unit) {
        var active = true
    }

    /** مقبض الإلغاء. */
    fun interface Subscription {
        fun cancel()
    }

    private val entries = mutableListOf<Entry>()

    @Suppress("UNCHECKED_CAST")
    fun <E : Any> on(type: Class<E>, handler: (E) -> Unit): Subscription {
        val e = Entry(type) { ev -> handler(ev as E) }
        entries.add(e)
        return Subscription {
            e.active = false
            entries.remove(e)
        }
    }

    inline fun <reified E : Any> on(noinline handler: (E) -> Unit): Subscription =
        on(E::class.java, handler)

    fun emit(event: Any) {
        val snapshot = entries.toList()
        for (e in snapshot) {
            if (e.active && e.type.isInstance(event)) e.handler(event)
        }
    }

    fun listenerCount(): Int = entries.size
}
