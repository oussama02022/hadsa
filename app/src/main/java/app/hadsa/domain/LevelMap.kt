package app.hadsa.domain

enum class LevelStatus { COMPLETED, OPEN, LOCKED }

/** حالة كل مرحلة في الخريطة، بنفس قاعدة الفتح في [LevelProgress]. */
fun LevelProgress.statuses(levelIds: List<String>, progress: Progress): List<LevelStatus> =
    levelIds.mapIndexed { i, id ->
        when {
            progress.isCompleted(id) -> LevelStatus.COMPLETED
            isUnlocked(levelIds, i, progress) -> LevelStatus.OPEN
            else -> LevelStatus.LOCKED
        }
    }
