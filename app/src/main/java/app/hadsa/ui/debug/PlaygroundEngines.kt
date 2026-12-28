package app.hadsa.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.puzzle.BalanceInput
import app.hadsa.domain.puzzle.BalancePuzzle
import app.hadsa.domain.puzzle.CodePuzzle
import app.hadsa.domain.puzzle.CountInput
import app.hadsa.domain.puzzle.CountPuzzle
import app.hadsa.domain.puzzle.DialPuzzle
import app.hadsa.domain.puzzle.Flip
import app.hadsa.domain.puzzle.GuessCode
import app.hadsa.domain.puzzle.HintSet
import app.hadsa.domain.puzzle.MatchPuzzle
import app.hadsa.domain.puzzle.MemoryPuzzle
import app.hadsa.domain.puzzle.OrderPuzzle
import app.hadsa.domain.puzzle.Pad
import app.hadsa.domain.puzzle.PathInput
import app.hadsa.domain.puzzle.PathPuzzle
import app.hadsa.domain.puzzle.PuzzleStatus
import app.hadsa.domain.puzzle.SelectInput
import app.hadsa.domain.puzzle.SelectPuzzle
import app.hadsa.domain.puzzle.SlotInput
import app.hadsa.domain.puzzle.SlotPuzzle
import app.hadsa.domain.puzzle.Swap
import app.hadsa.domain.puzzle.Turn

private val hs = HintSet("1", "2", "3", "4")

@Composable
private fun st(s: PuzzleStatus): String = when (s) {
    PuzzleStatus.Playing -> stringResource(R.string.playground_status_playing)
    PuzzleStatus.Solved -> stringResource(R.string.playground_status_solved)
    is PuzzleStatus.Failed -> stringResource(R.string.playground_status_failed)
}

@Composable
private fun Btn(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.size(width = 52.dp, height = 48.dp),
        contentPadding = PaddingValues(0.dp),
    ) { Text(text) }
}

@Composable
private fun WideBtn(text: String, onClick: () -> Unit) = OutlinedButton(onClick = onClick) { Text(text) }

@Composable
private fun Title(res: Int, status: PuzzleStatus) {
    Text(stringResource(res) + " · " + st(status), style = MaterialTheme.typography.titleSmall)
}

/** باقي المحركات العشرة، كلٌّ قابل للّعب على هاتفك فوق منطقه الحقيقي. */
@Composable
fun EnginesSection() {
    Text(stringResource(R.string.playground_engines), style = MaterialTheme.typography.titleMedium)
    OrderDemo(); SlotDemo(); CountDemo(); MatchDemo(); SelectDemo()
    PathDemo(); DialDemo(); MemoryDemo(); BalanceDemo(); CodeDemo()
}

@Composable
private fun OrderDemo() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    var sel by remember { mutableIntStateOf(-1) }
    val p = remember(round) { OrderPuzzle(listOf("1", "2", "3", "4", "5"), listOf("3", "5", "1", "4", "2"), hs) }
    tick.let {}
    Title(R.string.playground_order, p.status)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        p.current.forEachIndexed { i, v ->
            OutlinedButton(
                onClick = {
                    if (sel < 0) sel = i else { p.apply(Swap(sel, i)); sel = -1; tick++ }
                },
                modifier = Modifier.size(52.dp), contentPadding = PaddingValues(0.dp),
            ) { Text(if (sel == i) "[$v]" else v) }
        }
    }
    WideBtn(stringResource(R.string.playground_restart)) { round++; sel = -1 }
}

@Composable
private fun SlotDemo() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    var sel by remember { mutableStateOf<String?>(null) }
    val p = remember(round) {
        SlotPuzzle(setOf("A", "B", "C", "X"), mapOf("1" to setOf("A"), "2" to setOf("B", "C")), hs)
    }
    tick.let {}
    Title(R.string.playground_slot, p.status)
    Text(stringResource(R.string.playground_slot_help))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (item in listOf("A", "B", "C", "X")) Btn(if (sel == item) "[$item]" else item) { sel = item }
        WideBtn("-") { sel?.let { s -> p.apply(SlotInput.Take(s)); tick++ } }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (slot in listOf("1", "2")) {
            WideBtn("$slot: " + (p.itemIn(slot) ?: "_")) { sel?.let { s -> p.apply(SlotInput.Place(s, slot)); tick++ } }
        }
    }
    WideBtn(stringResource(R.string.playground_restart)) { round++; sel = null }
}

@Composable
private fun CountDemo() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val ids = remember { (1..9).map { "m$it" } }
    val p = remember(round) { CountPuzzle(9, ids.toSet(), hs, maxAttempts = 1) }
    tick.let {}
    Title(R.string.playground_count, p.status)
    Text(stringResource(R.string.playground_count_help, p.markedCount))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ids.forEach { id -> Btn(if (p.isMarked(id)) "●" else "○") { p.apply(CountInput.Mark(id)); tick++ } }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (3..9).forEach { n -> Btn("$n") { p.apply(CountInput.Answer(n)); tick++ } }
    }
    WideBtn(stringResource(R.string.playground_restart)) { round++ }
}

@Composable
private fun MatchDemo() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val faces = remember(round) { app.hadsa.domain.core.Rng(round + 3L).shuffled(listOf("A", "A", "B", "B", "C", "C", "D", "D")) }
    val p = remember(round) { MatchPuzzle(faces, hs) }
    tick.let {}
    Title(R.string.playground_match, p.status)
    for (r in 0 until 2) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (c in 0 until 4) {
                val i = r * 4 + c
                Btn(p.faceOf(i) ?: "■") { p.apply(Flip(i)); tick++ }
            }
        }
    }
    Text(stringResource(R.string.playground_moves, p.flips))
    WideBtn(stringResource(R.string.playground_restart)) { round++ }
}

@Composable
private fun SelectDemo() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val ids = remember { listOf("1", "2", "3", "4", "5", "6") }
    val p = remember(round) { SelectPuzzle(ids.toSet(), setOf("2", "4", "5"), hs, maxAttempts = 2) }
    tick.let {}
    Title(R.string.playground_select, p.status)
    Text(stringResource(R.string.playground_select_help))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ids.forEach { id -> Btn(if (p.isSelected(id)) "[$id]" else id) { p.apply(SelectInput.Toggle(id)); tick++ } }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WideBtn(stringResource(R.string.playground_confirm)) { p.apply(SelectInput.Submit); tick++ }
        WideBtn(stringResource(R.string.playground_restart)) { round++ }
    }
}

@Composable
private fun PathDemo() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val ids = remember { (0 until 9).map { "n$it" } }
    val edges = remember {
        buildList {
            for (r in 0..2) for (c in 0..2) {
                if (c < 2) add("n${r * 3 + c}" to "n${r * 3 + c + 1}")
                if (r < 2) add("n${r * 3 + c}" to "n${(r + 1) * 3 + c}")
            }
        }
    }
    val p = remember(round) { PathPuzzle(ids, edges, hs) }
    tick.let {}
    Title(R.string.playground_path, p.status)
    for (r in 0 until 3) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (c in 0 until 3) {
                val id = "n${r * 3 + c}"
                val order = p.visited.indexOf(id)
                Btn(if (order >= 0) "${order + 1}" else "·") { p.apply(PathInput.Visit(id)); tick++ }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WideBtn(stringResource(R.string.playground_undo)) { p.apply(PathInput.Undo); tick++ }
        WideBtn(stringResource(R.string.playground_restart)) { round++ }
    }
}

@Composable
private fun DialDemo() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val p = remember(round) { DialPuzzle(4, 4, mapOf(0 to listOf(1), 2 to listOf(3)), listOf(0, 2, 2, 1), hs) }
    tick.let {}
    Title(R.string.playground_dial, p.status)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until 4) Btn("${p.valueOf(i)}") { p.apply(Turn(i)); tick++ }
    }
    WideBtn(stringResource(R.string.playground_restart)) { round++ }
}

@Composable
private fun MemoryDemo() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val p = remember(round) { MemoryPuzzle(listOf("1", "3", "2", "4", "1"), setOf("1", "2", "3", "4"), hs, lives = 2) }
    tick.let {}
    Title(R.string.playground_memory, p.status)
    Text(stringResource(R.string.playground_memory_show, p.toShow.joinToString(" "), p.livesLeft))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (id in listOf("1", "2", "3", "4")) Btn(id) { p.apply(Pad(id)); tick++ }
    }
    WideBtn(stringResource(R.string.playground_restart)) { round++ }
}

@Composable
private fun BalanceDemo() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val ids = remember { (1..9).map { "$it" } }
    val side = remember(round) { mutableStateListOf(*Array(9) { 0 }) } // 0 لا شيء، 1 يسار، 2 يمين
    val p = remember(round) { BalancePuzzle(ids, "7", 2, hs) }
    tick.let {}
    Title(R.string.playground_balance, p.status)
    Text(stringResource(R.string.playground_balance_help, p.weighingsLeft, p.history.joinToString(" ")))
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        ids.forEachIndexed { i, id ->
            Btn(when (side[i]) { 1 -> "L$id"; 2 -> "R$id"; else -> id }) { side[i] = (side[i] + 1) % 3 }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WideBtn(stringResource(R.string.playground_weigh)) {
            val l = ids.filterIndexed { i, _ -> side[i] == 1 }.toSet()
            val r = ids.filterIndexed { i, _ -> side[i] == 2 }.toSet()
            p.apply(BalanceInput.Weigh(l, r)); tick++
        }
        WideBtn(stringResource(R.string.playground_restart)) { round++ }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        ids.forEach { id -> Btn("?$id") { p.apply(BalanceInput.Guess(id)); tick++ } }
    }
}

@Composable
private fun CodeDemo() {
    var round by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val guess = remember(round) { mutableStateListOf(0, 0, 0) }
    val p = remember(round) { CodePuzzle(listOf(2, 4, 1), 5, 7, hs) }
    tick.let {}
    Title(R.string.playground_code, p.status)
    Text(stringResource(R.string.playground_code_help, p.guessesLeft))
    p.history.forEach { (g, fb) ->
        Text(g.joinToString("") + "  →  " + fb.exact + " / " + fb.misplaced)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until 3) Btn("${guess[i]}") { guess[i] = (guess[i] + 1) % 5 }
        WideBtn(stringResource(R.string.playground_guess)) { p.apply(GuessCode(guess.toList())); tick++ }
    }
    WideBtn(stringResource(R.string.playground_restart)) { round++ }
}
