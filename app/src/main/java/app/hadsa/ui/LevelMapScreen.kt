package app.hadsa.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.hadsa.BuildConfig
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
    val statuses = LevelProgress.statuses(levels.map { it.id }, progress, openAll = BuildConfig.DEBUG)
    // T-220: لمس مقفلة يعرض سطراً قصيراً يشرح السبب (لا اهتزاز ولا عقوبة)؛ ويزول عند فتح مرحلة.
    var showLockedMessage by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
    ArtBackground(R.drawable.art_bg_library_a, dim = 0.55f)
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.levels_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "🧩  " + stringResource(R.string.levels_progress, statuses.count { it == LevelStatus.COMPLETED }, levels.size),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(levels) { index, level ->
                LevelTile(
                    index = index,
                    glyph = level.type.glyph(),
                    status = statuses[index],
                    onOpen = {
                        showLockedMessage = false
                        onOpen(index)
                    },
                    onLockedTap = { showLockedMessage = true },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (showLockedMessage) stringResource(R.string.level_locked_message) else "",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.height(24.dp),
        )
        Spacer(Modifier.height(4.dp))
        ArtButton(
            text = stringResource(R.string.back),
            bg = R.drawable.art_btn_purple,
            onClick = onBack,
            height = 56.dp,
            fontSize = 18,
            modifier = Modifier.fillMaxWidth(0.7f),
        )
    }
    }
}

private val DoneGreen = Color(0xFF3DBE6B)

@Composable
private fun LevelTile(index: Int, glyph: String, status: LevelStatus, onOpen: () -> Unit, onLockedTap: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (fill, ink) = when (status) {
        LevelStatus.COMPLETED -> DoneGreen.copy(alpha = 0.22f) to scheme.onSurface
        LevelStatus.OPEN -> scheme.primary to scheme.onPrimary
        LevelStatus.LOCKED -> scheme.onSurface.copy(alpha = 0.08f) to scheme.onSurface.copy(alpha = 0.45f)
    }
    val border = if (status == LevelStatus.COMPLETED) BorderStroke(2.dp, DoneGreen) else null
    // T-220: قارئ الشاشة يقرأ «المرحلة N» وحالتها (مكتملة/متاحة/مقفلة) لا الرمز.
    val label = stringResource(R.string.level_n, index + 1)
    val state = stringResource(
        when (status) {
            LevelStatus.COMPLETED -> R.string.level_state_completed
            LevelStatus.OPEN -> R.string.level_state_open
            LevelStatus.LOCKED -> R.string.level_state_locked
        },
    )
    Surface(
        onClick = if (status == LevelStatus.LOCKED) onLockedTap else onOpen,
        shape = MaterialTheme.shapes.medium,
        color = fill,
        contentColor = ink,
        border = border,
        modifier = Modifier.aspectRatio(1f).semantics {
            contentDescription = label
            stateDescription = state
        },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().clearAndSetSemantics {}) {
            when (status) {
                LevelStatus.LOCKED -> Text("🔒", style = MaterialTheme.typography.titleLarge)
                LevelStatus.OPEN -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${index + 1}", style = MaterialTheme.typography.headlineSmall)
                    Text(glyph, style = MaterialTheme.typography.labelMedium)
                }
                LevelStatus.COMPLETED -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ArtImage(R.drawable.art_icon_star, Modifier.size(24.dp))
                    Text("${index + 1}", style = MaterialTheme.typography.labelLarge)
                    Text(glyph, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
