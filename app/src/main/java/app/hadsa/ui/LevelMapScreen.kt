package app.hadsa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.Level
import app.hadsa.domain.LevelProgress
import app.hadsa.domain.LevelStatus
import app.hadsa.domain.Progress
import app.hadsa.domain.statuses

/** خريطة المراحل: المكتملة ✓ والمفتوحة بالرقم والمقفلة 🔒. الضغط على مفتوحة أو مكتملة يبدأها. */
@Composable
fun LevelMapScreen(
    levels: List<Level>,
    progress: Progress,
    onOpen: (index: Int) -> Unit,
    onBack: () -> Unit,
) {
    val statuses = LevelProgress.statuses(levels.map { it.id }, progress)
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.levels_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(levels) { index, _ ->
                val status = statuses[index]
                val label = when (status) {
                    LevelStatus.COMPLETED -> "✓"
                    LevelStatus.OPEN -> "${index + 1}"
                    LevelStatus.LOCKED -> "🔒"
                }
                val modifier = Modifier.aspectRatio(1f)
                if (status == LevelStatus.COMPLETED) {
                    OutlinedButton(onClick = { onOpen(index) }, modifier = modifier) { Text(label) }
                } else {
                    Button(onClick = { onOpen(index) }, enabled = status == LevelStatus.OPEN, modifier = modifier) {
                        Text(label)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onBack) { Text(stringResource(R.string.back)) }
    }
}
