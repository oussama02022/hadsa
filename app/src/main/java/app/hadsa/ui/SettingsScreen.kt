package app.hadsa.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.Proximity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** إعدادات بحدها الأدنى: مفتاح الاهتزاز وزر تجربته. الحالة تأتي من الخارج. */
@Composable
fun SettingsScreen(
    vibrationEnabled: Boolean,
    onVibrationChange: (Boolean) -> Unit,
    reduceMotion: Boolean,
    onReduceMotionChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val pulse = rememberHaptics()
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
    ArtBackground(R.drawable.art_bg_library_a, dim = 0.55f)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Top,
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xDD1B1244), RoundedCornerShape(20.dp))
                .border(3.dp, Color(0xFF7B4BFF), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.vibration_label), style = MaterialTheme.typography.titleMedium)
            Switch(checked = vibrationEnabled, onCheckedChange = onVibrationChange)
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.vibration_hint), style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xDD1B1244), RoundedCornerShape(20.dp))
                .border(3.dp, Color(0xFF7B4BFF), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.reduce_motion_label), style = MaterialTheme.typography.titleMedium)
            Switch(checked = reduceMotion, onCheckedChange = onReduceMotionChange)
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.reduce_motion_hint), style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(16.dp))
        // يجرّب التدرج كاملاً: بعيد ثم أقرب ثم قريب جداً ثم نجاح.
        ArtButton(
            text = stringResource(R.string.vibration_test),
            bg = R.drawable.art_btn_blue,
            enabled = vibrationEnabled,
            height = 60.dp,
            modifier = Modifier.fillMaxWidth(0.8f).align(Alignment.CenterHorizontally),
            onClick = {
                scope.launch {
                    listOf(Proximity.FAR, Proximity.NEAR, Proximity.CLOSE, Proximity.HIT).forEach {
                        pulse(it)
                        delay(500)
                    }
                }
            },
        )

        Spacer(Modifier.weight(1f))
        ArtButton(
            text = stringResource(R.string.back),
            bg = R.drawable.art_btn_purple,
            onClick = onBack,
            height = 60.dp,
            modifier = Modifier.fillMaxWidth(0.8f).align(Alignment.CenterHorizontally),
        )
    }
    }
}
