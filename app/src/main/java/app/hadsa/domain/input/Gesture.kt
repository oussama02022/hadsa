package app.hadsa.domain.input

enum class SwipeDir { Left, Right, Up, Down }

/** إيماءة موحّدة تخرج من [GestureRecognizer]. الإحداثيات بالبكسل. */
sealed interface Gesture {
    data class Tap(val x: Float, val y: Float) : Gesture
    data class LongPress(val x: Float, val y: Float) : Gesture
    data class DragStart(val x: Float, val y: Float) : Gesture
    data class DragMove(val x: Float, val y: Float, val dx: Float, val dy: Float) : Gesture
    data class DragEnd(val x: Float, val y: Float) : Gesture
    data class Swipe(val dir: SwipeDir, val speedPxPerSec: Float) : Gesture
}
