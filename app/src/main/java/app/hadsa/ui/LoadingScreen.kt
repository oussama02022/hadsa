package app.hadsa.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.hadsa.R
import app.hadsa.domain.LOADING_TOTAL_MS
import app.hadsa.domain.loadingFraction
import app.hadsa.domain.loadingPercent
import app.hadsa.domain.shuffledTipOrder
import app.hadsa.domain.tipIndexAt
import kotlin.random.Random

private val TipRes = listOf(
    R.string.loading_tip_1, R.string.loading_tip_2, R.string.loading_tip_3, R.string.loading_tip_4,
    R.string.loading_tip_5, R.string.loading_tip_6, R.string.loading_tip_7, R.string.loading_tip_8,
)

/**
 * شاشة التحميل: الدماغ المتحرك، شريط بنسبة تتقدم كتحميل حقيقي (أقل من 5 ثوانٍ)،
 * ومعلومة سفلية تتبدل كل ثانيتين بترتيب عشوائي جديد في كل تشغيل. تستدعي [onDone] عند الاكتمال.
 */
@Composable
fun LoadingScreen(onDone: () -> Unit, modifier: Modifier = Modifier) {
    val elapsed = remember { Animatable(0f) }
    val order = remember { shuffledTipOrder(TipRes.size, Random.nextInt()) }
    LaunchedEffect(Unit) {
        elapsed.animateTo(LOADING_TOTAL_MS.toFloat(), tween(LOADING_TOTAL_MS.toInt(), easing = LinearEasing))
        onDone()
    }
    val ms = elapsed.value.toLong()
    Box(modifier.fillMaxSize()) {
        ArtBackground(R.drawable.art_bg_library_table, dim = 0.35f)
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            val mascot = min(maxWidth * 0.85f, maxHeight * 0.34f)
            val sign = min(maxWidth * 0.92f, maxHeight * 0.28f * 1.52f)
            val props = maxHeight * 0.12f
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.weight(0.4f))
                HadsaMascot(size = mascot)
                TitleSign(width = sign)
                Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                    ArtImage(R.drawable.art_prop_rubik, Modifier.size(props))
                    ArtImage(R.drawable.art_prop_puzzle_yellow, Modifier.size(props * 0.9f))
                    ArtImage(R.drawable.art_prop_knight, Modifier.size(props * 1.1f))
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.loading_label),
                    style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White),
                )
                Spacer(Modifier.height(8.dp))
                ArtProgressBar(loadingFraction(ms), loadingPercent(ms))
                Spacer(Modifier.height(16.dp))
                Crossfade(targetState = tipIndexAt(ms, order), animationSpec = tween(350), label = "tip") { idx ->
                    TipBox(stringResource(TipRes[idx]))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
