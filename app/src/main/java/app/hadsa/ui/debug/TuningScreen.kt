package app.hadsa.ui.debug

import android.os.Vibrator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import app.hadsa.R
import app.hadsa.domain.HapticProfile
import app.hadsa.domain.Proximity
import app.hadsa.domain.Pulse
import app.hadsa.domain.hapticPlan
import app.hadsa.ui.Haptics

/** لوحة معايرة الإحساس (T-106): تعمل في debug فقط، والتعديل يسري فوراً على كل الشاشات. */
@Composable
fun TuningScreen(
    profile: HapticProfile,
    onProfileChange: (HapticProfile) -> Unit,
    onBack: () -> Unit,
    onOpenPlayground: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val hasAmplitudeControl = context.getSystemService(Vibrator::class.java)?.hasAmplitudeControl() == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text(stringResource(R.string.tuning_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(
                R.string.tuning_amplitude_control,
                stringResource(if (hasAmplitudeControl) R.string.tuning_yes else R.string.tuning_no),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )

        listOf(
            Proximity.FAR to R.string.tuning_far,
            Proximity.NEAR to R.string.tuning_near,
            Proximity.CLOSE to R.string.tuning_close,
        ).forEach { (proximity, label) ->
            val pulse = profile.pulseFor(proximity) ?: return@forEach
            Spacer(Modifier.height(20.dp))
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.tuning_duration, pulse.durationMs))
            Slider(
                value = pulse.durationMs.toFloat(),
                onValueChange = {
                    onProfileChange(profile.with(proximity, Pulse(it.toLong().coerceIn(1, Pulse.MAX_DURATION_MS), pulse.amplitude)))
                },
                valueRange = 5f..Pulse.MAX_DURATION_MS.toFloat(),
            )
            Text(stringResource(R.string.tuning_amplitude, pulse.amplitude))
            Slider(
                value = pulse.amplitude.toFloat(),
                onValueChange = {
                    onProfileChange(profile.with(proximity, Pulse(pulse.durationMs, it.toInt().coerceIn(1, 255))))
                },
                valueRange = 1f..255f,
            )
            OutlinedButton(onClick = { Haptics.play(context, hapticPlan(true, proximity, profile)) }) {
                Text(stringResource(R.string.tuning_try))
            }
        }

        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(profile.asText())) }) {
                Text(stringResource(R.string.tuning_copy))
            }
            OutlinedButton(onClick = { onProfileChange(HapticProfile.DEFAULT) }) {
                Text(stringResource(R.string.tuning_reset))
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onOpenPlayground) { Text(stringResource(R.string.playground_open)) }
            OutlinedButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        }
    }
}
