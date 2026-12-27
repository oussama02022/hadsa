package app.hadsa.domain.core

/**
 * مولّد أعداد عشوائية بالبذرة (SplitMix64). نفس البذرة = نفس التسلسل على كل الأجهزة.
 * لا يعتمد على أندرويد ولا على java.util.Random.
 */
class Rng(seed: Long) {
    private var state: Long = seed

    private fun nextLong(): Long {
        state += -0x61c8864680b583ebL // 0x9E3779B97F4A7C15
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L // 0x94D049BB133111EB
        return z xor (z ushr 31)
    }

    /** عدد صحيح في [0, bound). */
    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive" }
        val r = (nextLong() ushr 33).toInt() // 31 بتًا موجبة
        return (r.toLong() * bound / (1L shl 31)).toInt()
    }

    /** عدد صحيح في [from, toInclusive]. */
    fun nextInt(from: Int, toInclusive: Int): Int {
        require(toInclusive >= from) { "empty range" }
        return from + nextInt(toInclusive - from + 1)
    }

    /** عدد حقيقي في [0, 1). */
    fun nextDouble(): Double = (nextLong() ushr 11).toDouble() / (1L shl 53).toDouble()

    fun nextBoolean(): Boolean = nextInt(2) == 1

    /** قائمة جديدة مخلوطة (Fisher–Yates) دون تعديل الأصل. */
    fun <T> shuffled(list: List<T>): List<T> {
        val a = list.toMutableList()
        for (i in a.size - 1 downTo 1) {
            val j = nextInt(i + 1)
            val t = a[i]; a[i] = a[j]; a[j] = t
        }
        return a
    }

    fun <T> pick(list: List<T>): T {
        require(list.isNotEmpty()) { "empty list" }
        return list[nextInt(list.size)]
    }

    /** مولّد فرعي مستقل مشتق من هذا ومن اسم؛ لا يؤثر على تسلسل الأصل. */
    fun fork(label: String): Rng {
        var h = state
        for (c in label) h = (h xor c.code.toLong()) * 0x100000001b3L
        return Rng(h)
    }
}
