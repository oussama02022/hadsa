package app.hadsa.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.Level
import app.hadsa.domain.Proximity

@Composable
fun rememberLevelImage(asset: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(asset) {
        runCatching {
            context.assets.open(asset).use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
        }.getOrNull()
    }
}

/**
 * الإطار المشترك لكل الألغاز: العنوان والتعليمة، ثم اللوحة ([board])،
 * ثم رد الفعل والتلميحات وأزرار الرجوع/التلميح/التالي.
 * [message] نص مخصص يحلّ محل نص القرب (مثلاً تلميح الفخ في لغز «اشكّ»).
 */
@Composable
fun PuzzleScaffold(
    level: Level,
    proximity: Proximity?,
    message: String?,
    hintsShown: Int,
    solved: Boolean,
    isLast: Boolean,
    onRevealHint: () -> Unit,
    onNext: () -> Unit,
    onExit: () -> Unit,
    board: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(level.text.title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(level.text.instruction, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))

        board()

        Spacer(Modifier.height(12.dp))
        val feedback = message ?: proximity?.let { stringResource(feedbackText(it)) }
        if (feedback != null) Text(feedback, style = MaterialTheme.typography.titleMedium)

        level.text.hints.take(hintsShown).forEach {
            Text("💡 $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        }

        Spacer(Modifier.height(16.dp))
        if (solved) {
            Text(level.text.aha, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            Button(onClick = if (isLast) onExit else onNext, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(if (isLast) R.string.all_done_back else R.string.next_level))
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onExit) { Text(stringResource(R.string.back)) }
                OutlinedButton(onClick = onRevealHint, enabled = hintsShown < level.text.hints.size) {
                    Text(stringResource(R.string.hint_button, hintsShown, level.text.hints.size))
                }
            }
        }
    }
}

internal fun glowColor(p: Proximity): Color = when (p) {
    Proximity.FAR -> Color(0xFF4A90D9)
    Proximity.NEAR -> Color(0xFFF2C14E)
    Proximity.CLOSE -> Color(0xFFF08A24)
    Proximity.HIT -> Color(0xFF3DBE6B)
}

internal fun glowScale(p: Proximity): Float = when (p) {
    Proximity.FAR -> 1.5f
    Proximity.NEAR -> 2.0f
    Proximity.CLOSE -> 2.6f
    Proximity.HIT -> 3.4f
}

internal fun feedbackText(p: Proximity): Int = when (p) {
    Proximity.FAR -> R.string.feedback_far
    Proximity.NEAR -> R.string.feedback_near
    Proximity.CLOSE -> R.string.feedback_close
    Proximity.HIT -> R.string.feedback_found
}
