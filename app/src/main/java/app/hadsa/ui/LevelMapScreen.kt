package app.hadsa.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.Level
import app.hadsa.domain.LevelProgress
import app.hadsa.domain.LevelStatus
import app.hadsa.domain.Progress
import app.hadsa.domain.statuses

/** خريطة المراحل: المكتملة بالأخضر مع ✓ والرقم، والمفتوحة بالأمبر، والمقفلة خافتة بـ 🔒. الضغط على مفتوحة أو مكتملة يبدأها. */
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
                LevelTile(index = index, status = statuses[index], onOpen = { onOpen(index) })
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onBack) { Text(stringResource(R.string.back)) }
    }
}

private val DoneGreen = Color(0xFF3DBE6B)

@Composable
private fun LevelTile(index: Int, status: LevelStatus, onOpen: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (fill, ink) = when (status) {
        LevelStatus.COMPLETED -> DoneGreen.copy(alpha = 0.22f) to scheme.onSurface
        LevelStatus.OPEN -> scheme.primary to scheme.onPrimary
        LevelStatus.LOCKED -> scheme.onSurface.copy(alpha = 0.08f) to scheme.onSurface.copy(alpha = 0.45f)
    }
    val border = if (status == LevelStatus.COMPLETED) BorderStroke(2.dp, DoneGreen) else null
    Surface(
        onClick = onOpen,
        enabled = status != LevelStatus.LOCKED,
        shape = MaterialTheme.shapes.medium,
        color = fill,
        contentColor = ink,
        border = border,
        modifier = Modifier.aspectRatio(1f),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            when (status) {
                LevelStatus.LOCKED -> Text("🔒", style = MaterialTheme.typography.titleLarge)
                LevelStatus.OPEN -> Text("${index + 1}", style = MaterialTheme.typography.headlineSmall)
                LevelStatus.COMPLETED -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("✓", style = MaterialTheme.typography.titleLarge, color = DoneGreen)
                    Text("${index + 1}", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
