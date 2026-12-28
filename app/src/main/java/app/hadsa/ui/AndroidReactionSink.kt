package app.hadsa.ui

import android.content.Context
import app.hadsa.domain.reaction.HapticKind
import app.hadsa.domain.reaction.ReactionSink
import app.hadsa.domain.reaction.VisualKind
import app.hadsa.domain.reaction.hapticPlanFor

/**
 * تنفيذ أندرويد لوجهة ردود الفعل. الاهتزاز حقيقي. الصوت: لا ملفات صوت في المشروع بعد
 * فيُسلَّم الاسم إلى [onSound] (يُربط بمدير الصوت لاحقًا). المرئي يُسلَّم إلى [onVisual] لطبقة العرض.
 */
class AndroidReactionSink(
    private val context: Context,
    private val onSound: (String) -> Unit = {},
    private val onVisual: (VisualKind, Float?, Float?) -> Unit = { _, _, _ -> },
) : ReactionSink {
    override fun haptic(kind: HapticKind) = Haptics.play(context, hapticPlanFor(kind))
    override fun sound(cue: String) = onSound(cue)
    override fun visual(kind: VisualKind, x: Float?, y: Float?) = onVisual(kind, x, y)
}
