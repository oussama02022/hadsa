package app.hadsa.domain.core

/** إعدادات اللاعب. كل حقل له قيمة افتراضية، والقيم التالفة تُستبدل بها دون خطأ. */
data class GameSettings(
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val reduceMotion: Boolean = false,
    val idleHintDelayMs: Long = 8_000L,
) {
    fun toMap(): Map<String, String> = mapOf(
        "sound" to sound.toString(),
        "haptics" to haptics.toString(),
        "reduceMotion" to reduceMotion.toString(),
        "idleHintDelayMs" to idleHintDelayMs.toString(),
    )

    companion object {
        const val MIN_IDLE_MS = 2_000L
        const val MAX_IDLE_MS = 60_000L

        fun fromMap(m: Map<String, String>): GameSettings {
            val d = GameSettings()
            return GameSettings(
                sound = m["sound"]?.toBooleanStrictOrNull() ?: d.sound,
                haptics = m["haptics"]?.toBooleanStrictOrNull() ?: d.haptics,
                reduceMotion = m["reduceMotion"]?.toBooleanStrictOrNull() ?: d.reduceMotion,
                idleHintDelayMs = (m["idleHintDelayMs"]?.toLongOrNull() ?: d.idleHintDelayMs)
                    .coerceIn(MIN_IDLE_MS, MAX_IDLE_MS),
            )
        }
    }
}
