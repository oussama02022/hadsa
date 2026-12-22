package app.hadsa

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hadsa.data.LevelRepository
import app.hadsa.data.ProgressRepository
import app.hadsa.ui.theme.HadsaTheme
import app.hadsa.data.SettingsRepository
import app.hadsa.domain.HapticProfile
import app.hadsa.domain.Level
import app.hadsa.domain.LoadReport
import app.hadsa.domain.Progress
import app.hadsa.domain.RESUME
import app.hadsa.domain.Screen
import app.hadsa.domain.backTarget
import app.hadsa.domain.needsLevels
import app.hadsa.domain.sanitizeRestored
import app.hadsa.domain.resolveStartIndex
import app.hadsa.ui.LevelMapScreen
import app.hadsa.ui.LocalHapticProfile
import app.hadsa.ui.LocalVibrationEnabled
import app.hadsa.ui.PlayScreen
import app.hadsa.ui.SettingsScreen
import app.hadsa.ui.debug.LoadProblemsBanner
import app.hadsa.ui.debug.TuningScreen
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var languageStore: LanguageStore
    private lateinit var levelRepository: LevelRepository
    private lateinit var progressRepository: ProgressRepository
    private lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        // T-112: في debug فقط، أي قراءة/كتابة قرص على الخيط الرئيسي تظهر في Logcat (تسجيل لا إنهاء).
        if (BuildConfig.DEBUG) {
            android.os.StrictMode.setThreadPolicy(
                android.os.StrictMode.ThreadPolicy.Builder().detectDiskReads().detectDiskWrites().penaltyLog().build(),
            )
        }
        // T-119: التطبيق يمتد تحت شريطي الحالة والتنقل (إجباري من Android 15)،
        // والمحتوى يُزاح لتفادي تداخله مع الأشرطة والقصّات.
        // خلفية اللعبة داكنة دائماً، فأيقونات الأشرطة فاتحة بصرف النظر عن وضع النظام.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        languageStore = LanguageStore(this)
        levelRepository = LevelRepository(this)
        progressRepository = ProgressRepository(this)
        settingsRepository = SettingsRepository(this)

        setContent {
            HadsaTheme {
                run {
                    // T-111: الشاشة والفهرس يبقيان بعد إعادة إنشاء النشاط أو قتل العملية.
                    var screen by rememberSaveable {
                        mutableStateOf(if (languageStore.chosen() == null) Screen.PICKER else Screen.HOME)
                    }
                    var startIndex by rememberSaveable { mutableStateOf(RESUME) }
                    val progress: Progress? by progressRepository.progress.collectAsState(initial = null)

                    // المراحل لا تُحفظ مع الحالة؛ تُحمَّل عند دخول الخريطة أو اللعب أو تغيّر اللغة.
                    // T-112: القراءة على خيط IO؛ تبقى `null` حتى تجهز (الخريطة واللعب تنتظران).
                    val language = languageStore.chosen() ?: AppLanguage.ENGLISH
                    val needsLevels = screen.needsLevels()
                    val loadedReport: LoadReport? by produceState<LoadReport?>(null, language, needsLevels) {
                        value = null
                        value = if (needsLevels) levelRepository.loadReport(language) else LoadReport.EMPTY
                    }
                    val loadReport: LoadReport = loadedReport ?: LoadReport.EMPTY
                    val levelsLoaded = loadedReport != null
                    val levels: List<Level> = loadReport.levels

                    // «استئناف» يُحسب مرة واحدة فقط؛ لو حُسب باستمرار لقفز اللاعب للمرحلة التالية لحظة النجاح.
                    LaunchedEffect(screen, startIndex, levels, progress) {
                        val current = progress
                        if (screen == Screen.PLAY && startIndex == RESUME && levels.isNotEmpty() && current != null) {
                            startIndex = resolveStartIndex(RESUME, levels.map { it.id }, current)
                        }
                    }
                    val scope = rememberCoroutineScope()
                    val vibrationEnabled by settingsRepository.vibrationEnabled.collectAsState(initial = true)
                    // T-106: جدول الاهتزاز يُعدَّل من لوحة المعايرة (debug فقط) ويُفقد عند قتل العملية.
                    var hapticProfile by remember { mutableStateOf(HapticProfile.DEFAULT) }

                    // شاشة المعايرة لا تُستعاد في release.
                    LaunchedEffect(screen) {
                        val safe = sanitizeRestored(screen, BuildConfig.DEBUG)
                        if (safe != screen) screen = safe
                    }

                    // T-110: الرجوع يصعد خطوة بدل الخروج؛ null يعني ترك النظام يُخرج التطبيق.
                    val backDestination = backTarget(screen, languageChosen = languageStore.chosen() != null)
                    BackHandler(enabled = backDestination != null) {
                        backDestination?.let { screen = it }
                    }

                    // الخلفية تمتد تحت الأشرطة (Surface كامل الشاشة)، والمحتوى داخل المنطقة الآمنة.
                    CompositionLocalProvider(
                        LocalVibrationEnabled provides vibrationEnabled,
                        LocalHapticProfile provides hapticProfile,
                    ) {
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
                                        startIndex = RESUME
                                        screen = Screen.PLAY
                                    },
                                    onLevels = { screen = Screen.MAP },
                                    onSettings = { screen = Screen.SETTINGS },
                                    onTuning = { if (BuildConfig.DEBUG) screen = Screen.TUNING },
                                    onChangeLanguage = { screen = Screen.PICKER },
                                )
                                Screen.SETTINGS -> SettingsScreen(
                                    vibrationEnabled = vibrationEnabled,
                                    onVibrationChange = { enabled ->
                                        scope.launch { settingsRepository.setVibrationEnabled(enabled) }
                                    },
                                    onBack = { screen = Screen.HOME },
                                )
                                Screen.TUNING -> if (BuildConfig.DEBUG) {
                                    TuningScreen(
                                        profile = hapticProfile,
                                        onProfileChange = { hapticProfile = it },
                                        onBack = { screen = Screen.HOME },
                                    )
                                }
                                Screen.MAP -> if (levelsLoaded) {
                                    LevelMapScreen(
                                        levels = levels,
                                        progress = progress ?: Progress(),
                                        onOpen = { index ->
                                            startIndex = index
                                            screen = Screen.PLAY
                                        },
                                        onBack = { screen = Screen.HOME },
                                    )
                                }
                                Screen.PLAY -> {
                                    // startIndex == RESUME: ننتظر المراحل والتقدم (قد يكونان قيد التحميل بعد قتل العملية).
                                    if (startIndex != RESUME && levels.isNotEmpty()) {
                                        PlayScreen(
                                            levels = levels,
                                            startIndex = startIndex,
                                            onLevelSolved = { level ->
                                                scope.launch { progressRepository.complete(level.id, level.coins) }
                                            },
                                            onExit = { screen = Screen.MAP }, // ADR-016: الخروج من اللعب يعود للخريطة
                                        )
                                    }
                                }
                            }
                            // T-117: شريط تحذير في debug فقط إن أُسقطت مراحل عند التحميل (يظهر في شاشتي الخريطة واللعب).
                            if (BuildConfig.DEBUG && loadReport.problems.isNotEmpty()) {
                                LoadProblemsBanner(loadReport.problems, Modifier.align(Alignment.TopCenter))
                            }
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
private fun HomeScreen(
    coins: Int?,
    onPlay: () -> Unit,
    onLevels: () -> Unit,
    onSettings: () -> Unit,
    onTuning: () -> Unit,
    onChangeLanguage: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.home_welcome),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            // ضغطة مطولة على العنوان تفتح لوحة المعايرة، في debug فقط.
            modifier = if (BuildConfig.DEBUG) {
                Modifier.pointerInput(Unit) { detectTapGestures(onLongPress = { onTuning() }) }
            } else {
                Modifier
            },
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
        OutlinedButton(onClick = onLevels, enabled = coins != null, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.levels_button))
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.settings_button))
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = onChangeLanguage, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.home_change_language))
        }
    }
}
