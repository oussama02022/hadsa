package app.hadsa.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
        LibraryBackdrop()
        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            HadsaMascot()
            Spacer(Modifier.height(4.dp))
            TitleSign()
            Spacer(Modifier.weight(1.2f))
            Text(
                stringResource(R.string.loading_label),
                style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White),
            )
            Spacer(Modifier.height(10.dp))
            ProgressBar(loadingFraction(ms), loadingPercent(ms))
            Spacer(Modifier.height(20.dp))
            Crossfade(targetState = tipIndexAt(ms, order), animationSpec = tween(350), label = "tip") { idx ->
                Text(
                    "💡 " + stringResource(TipRes[idx]),
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White, textAlign = TextAlign.Center),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xCC140F3A), RoundedCornerShape(24.dp))
                        .border(2.dp, Color(0xFF7B4BFF).copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ProgressBar(fraction: Float, percent: Int) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(Color(0xFF1B1244), shape)
            .border(3.dp, Color(0xFF7B4BFF), shape)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                .background(Brush.verticalGradient(listOf(Color(0xFFFFE066), Color(0xFFF59F00))), RoundedCornerShape(16.dp)),
        )
        Text(
            "$percent%",
            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White),
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
