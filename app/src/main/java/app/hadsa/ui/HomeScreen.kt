package app.hadsa.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hadsa.BuildConfig
import app.hadsa.R

/** الشاشة الرئيسية: مكتبة ليلية، الدماغ المفكّر، لوحة الاسم، أزرار سميكة، ورصيد العملات. */
@Composable
fun HomeScreen(
    coins: Int?,
    onPlay: () -> Unit,
    onLevels: () -> Unit,
    onSettings: () -> Unit,
    onTuning: () -> Unit,
) {
    val pulse by rememberGlowPulse()
    Box(Modifier.fillMaxSize()) {
        LibraryBackdrop()
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                if (coins != null) CoinPill(coins)
            }
            Spacer(Modifier.weight(1f))
            HadsaMascot()
            // ضغطة مطولة على لوحة الاسم تفتح لوحة المعايرة، في debug فقط.
            TitleSign(
                modifier = if (BuildConfig.DEBUG) {
                    Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { onTuning() }) }
                } else {
                    Modifier
                },
            )
            Spacer(Modifier.weight(1f))
            val s = 0.985f + (pulse - 0.92f) * 0.2f
            GameButton(
                text = "▶  " + stringResource(R.string.play),
                top = Color(0xFF7CE04A), bottom = Color(0xFF2FA82A), edge = Color(0xFF1B6B1E),
                onClick = onPlay, enabled = coins != null, height = 76.dp, fontSize = 30,
                modifier = Modifier.fillMaxWidth().graphicsLayer(scaleX = s, scaleY = s),
            )
            Spacer(Modifier.height(14.dp))
            GameButton(
                text = stringResource(R.string.levels_button),
                top = Color(0xFF9B6BFF), bottom = Color(0xFF6A3DE0), edge = Color(0xFF3F1F99),
                onClick = onLevels, enabled = coins != null,
                modifier = Modifier.fillMaxWidth(0.85f),
            )
            Spacer(Modifier.height(12.dp))
            GameButton(
                text = stringResource(R.string.settings_button),
                top = Color(0xFF4DA3FF), bottom = Color(0xFF2468D9), edge = Color(0xFF123F8F),
                onClick = onSettings,
                modifier = Modifier.fillMaxWidth(0.85f),
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun CoinPill(coins: Int) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier
            .background(Color(0xFF1B1244), shape)
            .border(3.dp, Color(0xFF7B4BFF), shape)
            .padding(start = 6.dp, end = 18.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(Modifier.size(32.dp)) {
            drawCircle(Color(0xFFB8860B), radius = size.minDimension / 2f)
            drawCircle(Color(0xFFFFD43B), radius = size.minDimension / 2f - 3f)
            drawCircle(Color(0xFFE0A800), radius = size.minDimension / 3.2f, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
        }
        Text("$coins", style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White))
    }
}
