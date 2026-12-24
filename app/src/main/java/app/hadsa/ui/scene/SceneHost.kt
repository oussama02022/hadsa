package app.hadsa.ui.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.hadsa.ui.HadsaMascot
import app.hadsa.domain.scene.moodFor
import app.hadsa.domain.Level
import app.hadsa.domain.Proximity
import app.hadsa.domain.scene.SceneProgress
import app.hadsa.domain.scene.reportNearness
import app.hadsa.domain.scene.revealHint
import app.hadsa.domain.scene.solve
import app.hadsa.ui.PuzzleScaffold
import app.hadsa.ui.rememberHaptics

/** شاشة مرحلة من نوع scene: الهيكل المشترك (عنوان/تلميحات/آه) حول مشهد من [SceneRegistry]. */
@Composable
fun SceneHost(
    level: Level,
    isLast: Boolean,
    onSolved: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit,
) {
    val spec = requireNotNull(level.scene) { "المرحلة ليست من نوع scene" }
    val content = SceneRegistry.scenes[spec.id]
    val pulse = rememberHaptics()
    val reduceMotionNow = LocalReduceMotion.current
    var progress by remember(level.id) { mutableStateOf(SceneProgress()) }
    val currentPulse by rememberUpdatedState(pulse)

    LaunchedEffect(level.id, progress.solved) { if (progress.solved) onSolved() }

    val ctx = remember(level.id) {
        object : SceneContext {
            override val level: Level = level
            override fun reportNearness(value: Float) {
                val next = progress.reportNearness(value)
                if (next !== progress) {
                    progress = next
                    next.proximity?.let { currentPulse(it) }
                }
            }
            override fun solved() {
                val next = progress.solve()
                if (next !== progress) {
                    progress = next
                    currentPulse(Proximity.HIT)
                }
            }
            override fun haptic(proximity: Proximity) = currentPulse(proximity)
            override val reduceMotion: Boolean = reduceMotionNow
        }
    }

    PuzzleScaffold(
        level = level,
        proximity = progress.proximity,
        message = null,
        hintsShown = progress.hintsShown,
        solved = progress.solved,
        isLast = isLast,
        onRevealHint = { progress = progress.revealHint(level) },
        onNext = onNext,
        onExit = onExit,
    ) { boardModifier ->
        Box(boardModifier) {
            // الخلفية المرسومة بالكود تسبق صورة الفصل.
            val hasRoom = SceneRooms.has(spec.id)
            val image = if (hasRoom) null else SceneBackgrounds.resFor(spec.params.string("bg", ""))
            SceneStage(level.id, background = image) {
                if (hasRoom) SceneRoom(spec.id)
                if (content != null) content(ctx, spec.params)
            }
            // رفيق صغير يتفاعل مع القرب؛ لا يلتقط اللمس فلا يتدخل في المشهد.
            HadsaMascot(
                Modifier.align(Alignment.BottomEnd).padding(8.dp).alpha(0.92f),
                size = 72.dp,
                mood = moodFor(progress.proximity, progress.solved),
            )
        }
    }
}
