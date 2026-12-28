package app.hadsa.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.hadsa.BuildConfig
import app.hadsa.R

/** الشاشة الرئيسية: خلفية المكتبة، الدماغ المفكّر، لوحة الاسم، أزرار الأصول، رصيد العملات، الإعدادات والخروج. */
@Composable
fun HomeScreen(
    coins: Int?,
    onPlay: () -> Unit,
    onLevels: () -> Unit,
    onSettings: () -> Unit,
    onTuning: () -> Unit,
    onExit: () -> Unit,
) {
    val pulse by rememberGlowPulse()
    Box(Modifier.fillMaxSize()) {
        ArtBackground(R.drawable.art_bg_library_a, dim = 0.3f)
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp)) {
            val mascot = min(maxWidth * 0.85f, maxHeight * 0.34f)
            val sign = min(maxWidth * 0.92f, maxHeight * 0.28f * 1.52f)
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    ArtImage(
                        R.drawable.art_icon_gear,
                        Modifier.size(48.dp).clickable(onClick = onSettings),
                    )
                    if (coins != null) CoinPill(coins)
                }
                Spacer(Modifier.weight(0.5f))
                HaloMascot(mascot)
                // ضغطة مطولة على لوحة الاسم تفتح لوحة المعايرة، في debug فقط.
                TitleSign(
                    width = sign,
                    modifier = if (BuildConfig.DEBUG) {
                        Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { onTuning() }) }
                    } else {
                        Modifier
                    }.floating(amplitude = 3.dp),
                )
                Spacer(Modifier.weight(1f))
                val s = 0.985f + (pulse - 0.92f) * 0.2f
                ArtButton(
                    text = stringResource(R.string.play_game),
                    bg = R.drawable.art_btn_green,
                    onClick = onPlay,
                    enabled = coins != null,
                    height = 80.dp,
                    fontSize = 30,
                    modifier = Modifier.fillMaxWidth(0.9f).graphicsLayer(scaleX = s, scaleY = s),
                )
                Spacer(Modifier.height(12.dp))
                ArtButton(
                    text = stringResource(R.string.levels_button),
                    bg = R.drawable.art_btn_purple,
                    onClick = onLevels,
                    enabled = coins != null,
                    height = 64.dp,
                    modifier = Modifier.fillMaxWidth(0.78f),
                )
                Spacer(Modifier.height(14.dp))
                Column(Modifier.clickable(onClick = onExit), horizontalAlignment = Alignment.CenterHorizontally) {
                    ArtImage(R.drawable.art_icon_exit, Modifier.size(52.dp))
                    Text(
                        stringResource(R.string.exit_button),
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White),
                    )
                }
                Spacer(Modifier.height(8.dp))
                // رقم البناء لمعرفة أي نسخة على الهاتف (debug فقط).
                if (BuildConfig.DEBUG) {
                    Text(
                        BuildConfig.BUILD_ID,
                        style = TextStyle(fontSize = 11.sp, color = Color(0xCCFFFFFF)),
                    )
                }
            }
        }
    }
}

@Composable
private fun CoinPill(coins: Int) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier
            .background(Color(0xDD1B1244), shape)
            .border(3.dp, Color(0xFF7B4BFF), shape)
            .padding(start = 8.dp, end = 18.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ArtImage(R.drawable.art_icon_coin, Modifier.size(32.dp))
        Text("$coins", style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White))
    }
}
