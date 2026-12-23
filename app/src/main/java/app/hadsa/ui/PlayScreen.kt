package app.hadsa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.Level
import app.hadsa.domain.LevelType
import app.hadsa.ui.scene.SceneHost

/** يعرض المراحل بالتتابع بدءاً من [startIndex]. النجاح يُبلَّغ عنه عبر [onLevelSolved] ويُحفظ هناك. */
@Composable
fun PlayScreen(
    levels: List<Level>,
    startIndex: Int,
    onLevelSolved: (Level) -> Unit,
    onExit: () -> Unit,
) {
    if (levels.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.no_levels))
            Button(onClick = onExit) { Text(stringResource(R.string.back)) }
        }
        return
    }
    var index by remember(startIndex) { mutableIntStateOf(startIndex.coerceIn(0, levels.lastIndex)) }
    val level = levels[index]
    val isLast = index == levels.lastIndex
    val context = LocalContext.current
    LaunchedEffect(index, levels) {
        levels.getOrNull(index + 1)?.let { if (it.asset.isNotBlank()) prefetchLevelImage(context, it.asset) }
    }
    when (level.type) {
        LevelType.TOUCH -> TouchPuzzleScreen(level, isLast, { onLevelSolved(level) }, { index += 1 }, onExit)
        LevelType.DRAG -> DragPuzzleScreen(level, isLast, { onLevelSolved(level) }, { index += 1 }, onExit)
        LevelType.DOUBT -> DoubtPuzzleScreen(level, isLast, { onLevelSolved(level) }, { index += 1 }, onExit)
        LevelType.SCENE -> SceneHost(level, isLast, { onLevelSolved(level) }, { index += 1 }, onExit)
    }
}
