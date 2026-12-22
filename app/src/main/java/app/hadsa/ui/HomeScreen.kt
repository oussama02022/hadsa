package app.hadsa.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hadsa.BuildConfig
import app.hadsa.R

/** الشاشة الرئيسية: سماء بنجوم، يراعة، اسم اللعبة، رصيد، وزر لعب كبير نابض. */
@Composable
fun HomeScreen(
    coins: Int?,
    onPlay: () -> Unit,
    onLevels: () -> Unit,
    onSettings: () -> Unit,
    onTuning: () -> Unit,
    onChangeLanguage: () -> Unit,
) {
    val pulse by rememberGlowPulse()
    Box(Modifier.fillMaxSize()) {
        StarField()
        FloatingGlyphs()
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FireflyOrb()
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                // ضغطة مطولة على العنوان تفتح لوحة المعايرة، في debug فقط.
                modifier = if (BuildConfig.DEBUG) {
                    Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { onTuning() }) }
                } else {
                    Modifier
                },
            )
            Text(
                text = stringResource(R.string.home_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            if (coins != null) {
                Text(
                    text = stringResource(R.string.coins_label, coins),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                )
            } else {
                Spacer(Modifier.height(36.dp))
            }
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onPlay,
                enabled = coins != null,
                shape = RoundedCornerShape(36.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .graphicsLayer(scaleX = 0.98f + (pulse - 0.92f) * 0.25f, scaleY = 0.98f + (pulse - 0.92f) * 0.25f),
            ) { Text(stringResource(R.string.play), style = MaterialTheme.typography.headlineSmall) }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onLevels,
                    enabled = coins != null,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { Text(stringResource(R.string.levels_button)) }
                OutlinedButton(
                    onClick = onSettings,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { Text(stringResource(R.string.settings_button)) }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onChangeLanguage) {
                Text(stringResource(R.string.home_change_language), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
