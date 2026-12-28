package app.hadsa.domain.daily

import java.time.LocalDate

/** التحدي اليومي: بذرة ثابتة لكل يوم، وسلسلة أيام متتالية. بلا ساعة: اليوم يُمرَّر كرقم. */
object Daily {
    /** رقم اليوم منذ 1970-01-01 لتاريخ محلي. */
    fun epochDay(year: Int, month: Int, day: Int): Long = LocalDate.of(year, month, day).toEpochDay()

    /** بذرة حتمية لليوم (SplitMix64 على رقم اليوم) فيحصل كل اللاعبين على لغز واحد في اليوم نفسه. */
    fun seedFor(epochDay: Long, salt: Long = 0x48414453L): Long {
        var z = epochDay * -0x61c8864680b583ebL + salt
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    data class Streak(val lastDay: Long?, val count: Int) {
        /** يُستدعى عند إكمال تحدي [today]: نفس اليوم لا يزيد، أمس يزيد، وفجوة تبدأ من 1. */
        fun completed(today: Long): Streak = when {
            lastDay == null -> Streak(today, 1)
            today == lastDay -> this
            today == lastDay + 1 -> Streak(today, count + 1)
            today > lastDay + 1 -> Streak(today, 1)
            else -> this // تاريخ أقدم (ساعة الجهاز عُدِّلت): نتجاهل
        }

        /** السلسلة الظاهرة اليوم: إن فاتك أمس فهي صفر (لم تُكسر رسميًا حتى تُكمل). */
        fun activeOn(today: Long): Int = if (lastDay != null && today - lastDay <= 1) count else 0
    }
}
