package app.hadsa.domain.audio

sealed interface SoundDecision {
    data class Play(val cue: String, val volume: Float) : SoundDecision
    data class Skip(val reason: String) : SoundDecision
}

/**
 * سياسة تشغيل الصوت (منطق نقي، بلا SoundPool): كتم، مستوى رئيسي، سقف أصوات متزامنة،
 * وفترة تهدئة لكل مؤثر حتى لا يتراكم النقر. التنفيذ الفعلي يأخذ القرار ويشغّل.
 * @param durations مدة كل مؤثر بالميلّي ثانية (غير المعروف = 300).
 */
class SoundPolicy(
    private val maxVoices: Int = 4,
    private val cooldownMs: Long = 60L,
    private val durations: Map<String, Long> = emptyMap(),
) {
    init { require(maxVoices >= 1 && cooldownMs >= 0) }

    var muted: Boolean = false
    var masterVolume: Float = 1f
        set(v) { field = v.coerceIn(0f, 1f) }

    private val lastStart = HashMap<String, Long>()
    private val endTimes = ArrayList<Long>()

    fun request(cue: String, nowMs: Long): SoundDecision {
        if (muted) return SoundDecision.Skip("muted")
        if (masterVolume <= 0f) return SoundDecision.Skip("volume")
        lastStart[cue]?.let { if (nowMs - it < cooldownMs) return SoundDecision.Skip("cooldown") }
        endTimes.removeAll { it <= nowMs }
        if (endTimes.size >= maxVoices) return SoundDecision.Skip("voices")
        lastStart[cue] = nowMs
        endTimes += nowMs + (durations[cue] ?: DEFAULT_MS)
        return SoundDecision.Play(cue, masterVolume)
    }

    private companion object { const val DEFAULT_MS = 300L }
}
