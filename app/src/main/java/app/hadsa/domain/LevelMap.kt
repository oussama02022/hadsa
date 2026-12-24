package app.hadsa.domain

enum class LevelStatus { COMPLETED, OPEN, LOCKED }

/**
 * حالة كل مرحلة في الخريطة، بنفس قاعدة الفتح في [LevelProgress].
 * `openAll` لنسخة debug فقط (تجربة أي مرحلة): غير المكتملة تظهر مفتوحة دائماً.
 */
fun LevelProgress.statuses(levelIds: List<String>, progress: Progress, openAll: Boolean = false): List<LevelStatus> =
    levelIds.mapIndexed { i, id ->
        when {
            progress.isCompleted(id) -> LevelStatus.COMPLETED
            openAll || isUnlocked(levelIds, i, progress) -> LevelStatus.OPEN
            else -> LevelStatus.LOCKED
        }
    }
