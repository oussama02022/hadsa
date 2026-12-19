package app.hadsa

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.data.LevelRepository
import app.hadsa.domain.Level
import app.hadsa.ui.PlayScreen

private enum class Screen { PICKER, HOME, PLAY }

class MainActivity : AppCompatActivity() {

    private lateinit var languageStore: LanguageStore
    private lateinit var levelRepository: LevelRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        languageStore = LanguageStore(this)
        levelRepository = LevelRepository(this)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var screen by remember {
                        mutableStateOf(if (languageStore.chosen() == null) Screen.PICKER else Screen.HOME)
                    }
                    var levels by remember { mutableStateOf<List<Level>>(emptyList()) }

                    when (screen) {
                        Screen.PICKER -> LanguagePickerScreen(
                            onChoose = { language ->
                                languageStore.choose(language)
                                screen = Screen.HOME
                            },
                        )
                        Screen.HOME -> HomeScreen(
                            onPlay = {
                                val language = languageStore.chosen() ?: AppLanguage.ENGLISH
                                levels = levelRepository.loadTouchLevels("pack01", language)
                                screen = Screen.PLAY
                            },
                            onChangeLanguage = { screen = Screen.PICKER },
                        )
                        Screen.PLAY -> PlayScreen(levels = levels, onExit = { screen = Screen.HOME })
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguagePickerScreen(onChoose: (AppLanguage) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.choose_language),
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = { onChoose(AppLanguage.ARABIC) },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        ) { Text(stringResource(R.string.language_arabic), style = MaterialTheme.typography.titleLarge) }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onChoose(AppLanguage.ENGLISH) },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        ) { Text(stringResource(R.string.language_english), style = MaterialTheme.typography.titleLarge) }
    }
}

@Composable
private fun HomeScreen(onPlay: () -> Unit, onChangeLanguage: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.home_welcome),
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onPlay,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        ) { Text(stringResource(R.string.play), style = MaterialTheme.typography.titleLarge) }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onChangeLanguage) {
            Text(stringResource(R.string.home_change_language))
        }
    }
}
