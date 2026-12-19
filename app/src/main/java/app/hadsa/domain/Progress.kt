package app.hadsa.domain

/** تقدّم اللاعب. غير قابل للتعديل؛ كل عملية ترجع نسخة جديدة. */
data class Progress(
    val completed: Set<String> = emptySet(),
    val coins: Int = 0,
) {
    fun isCompleted(levelId: String) = levelId in completed

    /** Idempotent: إعادة إرسال النجاح نفسه لا تمنح المكافأة مرتين (ترجع الكائن نفسه). */
    fun complete(levelId: String, reward: Int): Progress =
        if (levelId in completed) this
        else copy(completed = completed + levelId, coins = coins + reward.coerceAtLeast(0))
}

object LevelProgress {
    /** المرحلة الأولى مفتوحة دائماً، وكل مرحلة تُفتح بإكمال التي قبلها. */
    fun isUnlocked(levelIds: List<String>, index: Int, progress: Progress): Boolean =
        index in levelIds.indices && (index == 0 || progress.isCompleted(levelIds[index - 1]))

    /** أول مرحلة غير مكتملة، أو null إذا اكتملت كلها. */
    fun firstOpenIndex(levelIds: List<String>, progress: Progress): Int? =
        levelIds.indexOfFirst { !progress.isCompleted(it) }.takeIf { it >= 0 }
}
