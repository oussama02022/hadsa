package app.hadsa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.Level

/** يعرض مراحل «المس» بالتتابع. حفظ التقدم الدائم يأتي في الخطوة 4. */
@Composable
fun PlayScreen(levels: List<Level>, onExit: () -> Unit) {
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
    var index by remember { mutableIntStateOf(0) }
    val level = levels[index]
    TouchPuzzleScreen(
        level = level,
        isLast = index == levels.lastIndex,
        onNext = { index += 1 },
        onExit = onExit,
    )
}
