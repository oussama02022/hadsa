package app.hadsa

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.data.LevelRepository
import app.hadsa.data.ProgressRepository
import app.hadsa.domain.Level
import app.hadsa.domain.LevelProgress
import app.hadsa.domain.Progress
import app.hadsa.domain.Screen
import app.hadsa.domain.backTarget
import app.hadsa.ui.LevelMapScreen
import app.hadsa.ui.PlayScreen
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var languageStore: LanguageStore
    private lateinit var levelRepository: LevelRepository
    private lateinit var progressRepository: ProgressRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        // T-119: التطبيق يمتد تحت شريطي الحالة والتنقل (إجباري من Android 15)،
        // والمحتوى يُزاح لتفادي تداخله مع الأشرطة والقصّات.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        languageStore = LanguageStore(this)
        levelRepository = LevelRepository(this)
        progressRepository = ProgressRepository(this)

        setContent {
            MaterialTheme {
                // الخلفية تمتد تحت الأشرطة (Surface كامل الشاشة)، والمحتوى داخل المنطقة الآمنة.
                Surface(modifier = Modifier.fillMaxSize()) {
                    var screen by remember {
                        mutableStateOf(if (languageStore.chosen() == null) Screen.PICKER else Screen.HOME)
                    }
                    var levels by remember { mutableStateOf<List<Level>>(emptyList()) }
                    var startIndex by remember { mutableStateOf(0) }
                    val progress: Progress? by progressRepository.progress.collectAsState(initial = null)
                    val scope = rememberCoroutineScope()

                    // T-110: الرجوع يصعد خطوة بدل الخروج؛ null يعني ترك النظام يُخرج التطبيق.
                    val backDestination = backTarget(screen, languageChosen = languageStore.chosen() != null)
                    BackHandler(enabled = backDestination != null) {
                        backDestination?.let { screen = it }
                    }

                    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        when (screen) {
                            Screen.PICKER -> LanguagePickerScreen(
                                onChoose = { language ->
                                    languageStore.choose(language)
                                    screen = Screen.HOME
                                },
                            )
                            Screen.HOME -> HomeScreen(
                                coins = progress?.coins,
                                onPlay = {
                                    val current = progress ?: return@HomeScreen
                                    val language = languageStore.chosen() ?: AppLanguage.ENGLISH
                                    levels = levelRepository.loadLevels("pack01", language)
                                    startIndex = LevelProgress.firstOpenIndex(levels.map { it.id }, current) ?: 0
                                    screen = Screen.PLAY
                                },
                                onLevels = {
                                    val language = languageStore.chosen() ?: AppLanguage.ENGLISH
                                    levels = levelRepository.loadLevels("pack01", language)
                                    screen = Screen.MAP
                                },
                                onChangeLanguage = { screen = Screen.PICKER },
                            )
                            Screen.MAP -> LevelMapScreen(
                                levels = levels,
                                progress = progress ?: Progress(),
                                onOpen = { index ->
                                    startIndex = index
                                    screen = Screen.PLAY
                                },
                                onBack = { screen = Screen.HOME },
                            )
                            Screen.PLAY -> PlayScreen(
                                levels = levels,
                                startIndex = startIndex,
                                onLevelSolved = { level ->
                                    scope.launch { progressRepository.complete(level.id, level.coins) }
                                },
                                onExit = { screen = Screen.HOME },
                            )
                        }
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
private fun HomeScreen(coins: Int?, onPlay: () -> Unit, onLevels: () -> Unit, onChangeLanguage: () -> Unit) {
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
        if (coins != null) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.coins_label, coins), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onPlay,
            enabled = coins != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        ) { Text(stringResource(R.string.play), style = MaterialTheme.typography.titleLarge) }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onLevels, enabled = coins != null) {
            Text(stringResource(R.string.levels_button))
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onChangeLanguage) {
            Text(stringResource(R.string.home_change_language))
        }
    }
}
