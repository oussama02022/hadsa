package app.hadsa.ui.scene

import androidx.compose.runtime.Composable
import app.hadsa.domain.Level
import app.hadsa.domain.Proximity
import app.hadsa.domain.SceneParams

/** ما يعرفه المشهد عن اللعبة: لا يصل إلى الشاشات ولا التقدّم، بل يبلّغ فقط (SCENE_ENGINE §3). */
interface SceneContext {
    val level: Level
    /** 0..1؛ يتحول إلى توهّج/اهتزاز/نص القرب المشترك. */
    fun reportNearness(value: Float)
    /** يعلن حلّ المشهد. آمن للتكرار. */
    fun solved()
    /** اهتزاز يطابق درجة القرب. */
    fun haptic(proximity: Proximity)
    val reduceMotion: Boolean
}

typealias SceneContent = @Composable (SceneContext, SceneParams) -> Unit
