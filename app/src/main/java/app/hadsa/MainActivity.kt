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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import app.hadsa.ui.ComingSoonScreen
import app.hadsa.ui.screenTransition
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
import app.hadsa.ui.scene.LocalReduceMotion
import app.hadsa.ui.PlayScreen
import app.hadsa.ui.SettingsScreen
import app.hadsa.ui.debug.LoadProblemsBanner
import app.hadsa.ui.debug.PlaygroundScreen
import app.hadsa.ui.debug.TuningScreen
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import app.hadsa.ui.HomeScreen
import app.hadsa.ui.LoadingScreen
import kotlinx.coroutines.delay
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
        // ملء الشاشة (طلب المالك): الأشرطة مخفية وتظهر مؤقتاً بسحبة من الحافة، والرسم يمتد خلف القصّة.
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        hideSystemBars()
        languageStore = LanguageStore(this)
        // قرار المالك (D4): اللعبة بالعربية فقط. لا اختيار لغة.
        if (languageStore.chosen() != AppLanguage.ARABIC) languageStore.choose(AppLanguage.ARABIC)
        levelRepository = LevelRepository(this)
        progressRepository = ProgressRepository(this)
        settingsRepository = SettingsRepository(this)

        setContent {
            HadsaTheme {
                run {
                    // T-111: الشاشة والفهرس يبقيان بعد إعادة إنشاء النشاط أو قتل العملية.
                    var screen by rememberSaveable {
                        mutableStateOf(Screen.HOME)
                    }
                    var startIndex by rememberSaveable { mutableStateOf(RESUME) }
                    var showPlayground by rememberSaveable { mutableStateOf(false) }
                    val progress: Progress? by progressRepository.progress.collectAsState(initial = null)

                    // المراحل لا تُحفظ مع الحالة؛ تُحمَّل عند دخول الخريطة أو اللعب أو تغيّر اللغة.
                    // T-112: القراءة على خيط IO؛ تبقى `null` حتى تجهز (الخريطة واللعب تنتظران).
                    val language = AppLanguage.ARABIC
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
                    val reduceMotion by settingsRepository.reduceMotion.collectAsState(initial = false)
                    // T-106: جدول الاهتزاز يُعدَّل من لوحة المعايرة (debug فقط) ويُفقد عند قتل العملية.
                    var hapticProfile by remember { mutableStateOf(HapticProfile.DEFAULT) }

                    // شاشة المعايرة لا تُستعاد في release.
                    LaunchedEffect(screen) {
                        val safe = sanitizeRestored(screen, BuildConfig.DEBUG)
                        if (safe != screen) screen = safe
                        if (screen == Screen.PICKER) screen = Screen.HOME
                    }

                    // T-110: الرجوع يصعد خطوة بدل الخروج؛ null يعني ترك النظام يُخرج التطبيق.
                    val backDestination = backTarget(screen, languageChosen = languageStore.chosen() != null)
                    BackHandler(enabled = backDestination != null) {
                        backDestination?.let { screen = it }
                    }

                    // الخلفية تمتد تحت الأشرطة (Surface كامل الشاشة)، والمحتوى داخل المنطقة الآمنة.
                    CompositionLocalProvider(
                        LocalVibrationEnabled provides vibrationEnabled,
                        LocalReduceMotion provides reduceMotion,
                        LocalHapticProfile provides hapticProfile,
                    ) {
                        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                            AnimatedContent(
                                targetState = screen,
                                transitionSpec = { screenTransition(reduceMotion) },
                                label = "screen",
                            ) { target ->
                            when (target) {
                                Screen.PICKER -> Unit // لم يعد موجوداً: العربية فقط (يُحوَّل إلى HOME أدناه)
                                Screen.HOME -> HomeScreen(
                                    coins = progress?.coins,
                                    onPlay = {
                                        startIndex = RESUME
                                        screen = Screen.PLAY
                                    },
                                    onLevels = { screen = Screen.MAP },
                                    onSettings = { screen = Screen.SETTINGS },
                                    onTuning = { if (BuildConfig.DEBUG) screen = Screen.TUNING },
                                    onExit = { finishAffinity() },
                                )
                                Screen.SETTINGS -> SettingsScreen(
                                    vibrationEnabled = vibrationEnabled,
                                    onVibrationChange = { enabled ->
                                        scope.launch { settingsRepository.setVibrationEnabled(enabled) }
                                    },
                                    reduceMotion = reduceMotion,
                                    onReduceMotionChange = { enabled ->
                                        scope.launch { settingsRepository.setReduceMotion(enabled) }
                                    },
                                    onBack = { screen = Screen.HOME },
                                )
                                Screen.TUNING -> if (BuildConfig.DEBUG) {
                                    if (showPlayground) {
                                        PlaygroundScreen(onBack = { showPlayground = false })
                                    } else {
                                        TuningScreen(
                                            profile = hapticProfile,
                                            onProfileChange = { hapticProfile = it },
                                            onBack = { screen = Screen.HOME },
                                            onOpenPlayground = { showPlayground = true },
                                        )
                                    }
                                }
                                Screen.MAP -> if (levelsLoaded && levels.isEmpty()) {
                                    ComingSoonScreen(onBack = { screen = Screen.HOME })
                                } else if (levelsLoaded) {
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
                                    if (levelsLoaded && levels.isEmpty()) {
                                        ComingSoonScreen(onBack = { screen = Screen.HOME })
                                    } else if (startIndex != RESUME && levels.isNotEmpty()) {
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
                            }
                            // شاشة التحميل (أقل من 5 ثوانٍ) فوق كل شيء ثم تتلاشى؛ لا تتكرر بعد تدوير الشاشة.
                            var introDone by rememberSaveable { mutableStateOf(false) }
                            AnimatedVisibility(visible = !introDone, enter = EnterTransition.None, exit = fadeOut(tween(500))) {
                                LoadingScreen(onDone = { introDone = true })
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

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
