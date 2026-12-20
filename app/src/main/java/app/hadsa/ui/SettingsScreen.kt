package app.hadsa.ui

import androidx.compose.foundation.layout.Arrangement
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
    onBack: () -> Unit,
) {
    val pulse = rememberHaptics()
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Top,
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(stringResource(R.string.vibration_label), style = MaterialTheme.typography.titleMedium)
            Switch(checked = vibrationEnabled, onCheckedChange = onVibrationChange)
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.vibration_hint), style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(16.dp))
        // يجرّب التدرج كاملاً: بعيد ثم أقرب ثم قريب جداً ثم نجاح.
        OutlinedButton(
            enabled = vibrationEnabled,
            onClick = {
                scope.launch {
                    listOf(Proximity.FAR, Proximity.NEAR, Proximity.CLOSE, Proximity.HIT).forEach {
                        pulse(it)
                        delay(500)
                    }
                }
            },
        ) { Text(stringResource(R.string.vibration_test)) }

        Spacer(Modifier.height(32.dp))
        OutlinedButton(onClick = onBack) { Text(stringResource(R.string.back)) }
    }
}
