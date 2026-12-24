package app.hadsa.ui

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.data.ImageLoader
import app.hadsa.domain.HintCooldown
import app.hadsa.domain.Level
import app.hadsa.domain.LevelType
import app.hadsa.domain.Proximity
import app.hadsa.domain.cooldownsFor
import app.hadsa.domain.ceilSeconds
import app.hadsa.domain.fitBoard
import kotlinx.coroutines.delay

/**
 * T-112: الصورة تُفك على خيط IO بمقاس يناسب عرض الشاشة؛ تكون `null` حتى تجهز
 * (الشاشات تتعامل مع `null` أصلاً).
 */
@Composable
fun rememberLevelImage(asset: String): ImageBitmap? {
    val context = LocalContext.current
    val loader = remember(context) { sharedImageLoader(context.applicationContext) }
    val widthPx = context.resources.displayMetrics.widthPixels
    val state = produceState<ImageBitmap?>(initialValue = null, asset, widthPx) {
        value = loader.load(asset, widthPx, widthPx)?.asImageBitmap()
    }
    return state.value
}

/** T-112: هيكل رمادي بمقاس اللوحة حتى تجهز الصورة. */
@Composable
fun ImagePlaceholder() {
    Box(Modifier.fillMaxSize().background(Color(0xFF2A2A33)))
}

/** T-112: يسخّن الذاكرة المؤقتة بصورة المرحلة التالية بنفس مقاس [rememberLevelImage]. */
suspend fun prefetchLevelImage(context: android.content.Context, asset: String) {
    val widthPx = context.resources.displayMetrics.widthPixels
    sharedImageLoader(context.applicationContext).load(asset, widthPx, widthPx)
}

private var imageLoaderInstance: ImageLoader? = null

private fun sharedImageLoader(appContext: android.content.Context): ImageLoader =
    synchronized(ImageLoader::class.java) {
        imageLoaderInstance ?: ImageLoader(appContext).also { imageLoaderInstance = it }
    }

/**
 * الإطار المشترك لكل الألغاز: العنوان والتعليمة، ثم اللوحة ([board])،
 * ثم رد الفعل والتلميحات وأزرار الرجوع/التلميح/التالي.
 * T-118: بلا تمرير. اللوحة تأخذ ما تبقى من الارتفاع وتُعرض بأكبر مقاس بنسبة الصورة يتسع فيها،
 * و[board] يستلم [Modifier] بهذا المقاس ويجب أن يستعمله على عنصره الجذري كما هو
 * (فيعمل اللمس على المستطيل نفسه الذي يُرسم).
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
    board: @Composable (Modifier) -> Unit,
) {
    // T-216: مهلة ثابتة بين التلميحات (محسوبة من ظهور السابق). تُفقد عند إعادة إنشاء الشاشة مع حالة اللغز.
    val cooldown = remember(level.id) {
        HintCooldown({ SystemClock.elapsedRealtime() }, cooldownsFor(level.text.hints.size))
    }
    var hintWaitMs by remember(level.id) { mutableStateOf(0L) }
    LaunchedEffect(level.id, hintsShown) {
        if (hintsShown == 0 && cooldown.revealedCount != 0) cooldown.reset()
        while (true) {
            val r = cooldown.remainingMs() ?: 0L
            hintWaitMs = r
            if (r == 0L) break
            delay(250)
        }
    }
    Box(Modifier.fillMaxSize()) {
    ArtBackground(R.drawable.art_bg_library_a, dim = 0.62f)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // شارة المرحلة: رمز نوع اللغز + رقمها.
        Text(
            "${level.type.glyph()}  ${stringResource(R.string.level_n, level.order)}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .padding(horizontal = 14.dp, vertical = 5.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            level.text.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)) {
            Text(
                "🔍  ${level.text.instruction}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        Spacer(Modifier.height(12.dp))

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth().heightIn(min = 160.dp),
            contentAlignment = Alignment.Center,
        ) {
            val fit = fitBoard(maxWidth.value, maxHeight.value, level.aspect)
            // الإطار المستدير والظل على الجذر نفسه فيبقى اللمس على المستطيل المرسوم (T-118).
            val frame = MaterialTheme.shapes.medium
            // ADR-020: لا توهّج قرب ولا أي إشارة مساعدة؛ الإطار ثابت.
            val frameColor = MaterialTheme.colorScheme.outline
            board(
                Modifier
                    .size(fit.width.dp, fit.height.dp)
                    .shadow(10.dp, frame)
                    .clip(frame)
                    .border(2.dp, frameColor, frame),
            )
            if (solved) SolveBurst(Modifier.size(fit.width.dp, fit.height.dp))
        }

        Spacer(Modifier.height(12.dp))
        // ADR-020: لا نص «اقتربت/ابتعدت»؛ يظهر فقط [message] الصريح (مثل «وجدتها» عند الحل).
        val feedback = message
        if (feedback != null) {
            val tint = MaterialTheme.colorScheme.primary
            Surface(shape = MaterialTheme.shapes.large, color = tint.copy(alpha = 0.22f), contentColor = MaterialTheme.colorScheme.onSurface) {
                Text(
                    feedback,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }

        level.text.hints.take(hintsShown).forEach {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                Text(
                    "💡 $it",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        if (solved) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    Text(
                        "✨ ${stringResource(R.string.aha_label)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        level.text.aha,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            ArtButton(
                text = stringResource(if (isLast) R.string.all_done_back else R.string.next_level),
                bg = R.drawable.art_btn_green,
                onClick = if (isLast) onExit else onNext,
                height = 64.dp,
                modifier = Modifier.fillMaxWidth(0.9f),
            )
        } else {
            val hintEnabled = hintsShown < level.text.hints.size && hintWaitMs == 0L
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ArtButton(
                    text = stringResource(R.string.back),
                    bg = R.drawable.art_btn_purple,
                    onClick = onExit,
                    height = 56.dp,
                    fontSize = 18,
                    modifier = Modifier.weight(1f),
                )
                ArtButton(
                    text = if (hintWaitMs > 0L && hintsShown < level.text.hints.size) {
                        stringResource(R.string.hint_wait, ceilSeconds(hintWaitMs))
                    } else {
                        stringResource(R.string.hint_button, hintsShown, level.text.hints.size)
                    },
                    bg = R.drawable.art_btn_blue,
                    onClick = { if (cooldown.reveal()) onRevealHint() },
                    enabled = hintEnabled,
                    height = 56.dp,
                    fontSize = 18,
                    modifier = Modifier.weight(1.4f),
                )
            }
        }
    }
    }
}

/** رمز نوع اللغز: بحث، تركيب، شك. */
internal fun LevelType.glyph(): String = when (this) {
    LevelType.TOUCH -> "🔍"
    LevelType.DRAG -> "🧩"
    LevelType.DOUBT -> "🤔"
    LevelType.SCENE -> "✨"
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
