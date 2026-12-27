package app.hadsa.domain.puzzle

sealed interface PuzzleStatus {
    data object Playing : PuzzleStatus
    data object Solved : PuzzleStatus
    data class Failed(val reason: String) : PuzzleStatus
}

/**
 * عقد كل لغز: منطق نقي بلا واجهة ولا زمن ولا عشوائية خفية.
 * [I] نوع الإدخال الذي يفهمه اللغز (نقرة على عنصر، سحب إلى خانة، حرف...).
 * أي آلية جديدة تُنفّذ هذا العقد فقط، فتعمل معها التلميحات وبوابة العدالة والأحداث.
 */
interface Puzzle<in I> {
    val status: PuzzleStatus

    /** يطبّق إدخالًا. يرجع true إن غيّر الحالة. بعد الحل/الفشل يُتجاهل كل إدخال (false). */
    fun apply(input: I): Boolean

    /** تلميحات اللغز مرتّبة من الأخف إلى الأوضح. */
    val hints: HintSet
}

val PuzzleStatus.isFinished: Boolean get() = this !is PuzzleStatus.Playing
