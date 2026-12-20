package app.hadsa.domain

/** شاشات التطبيق الرئيسية. */
enum class Screen { PICKER, HOME, MAP, PLAY, SETTINGS, TUNING }

/**
 * الشاشة التي يعود إليها زر الرجوع من [from]، أو null إن كان الرجوع يعني الخروج من التطبيق.
 *
 * - PLAY ← MAP، MAP ← HOME، SETTINGS ← HOME، HOME ← خروج.
 * - PICKER في أول تشغيل (لم تُختر لغة بعد) ← خروج؛ وإن فُتحت من «تغيير اللغة» ← HOME.
 */
fun backTarget(from: Screen, languageChosen: Boolean): Screen? = when (from) {
    Screen.PLAY -> Screen.MAP
    Screen.MAP -> Screen.HOME
    Screen.HOME -> null
    Screen.SETTINGS -> Screen.HOME
    Screen.TUNING -> Screen.HOME
    Screen.PICKER -> if (languageChosen) Screen.HOME else null
}

/** قيمة startIndex التي تعني «استأنف من أول مرحلة غير مكتملة» (تُحسب مرة واحدة عند توفر المراحل والتقدم). */
const val RESUME = -1

/** هل تحتاج هذه الشاشة قائمة المراحل؟ المراحل لا تُحفظ مع الحالة، بل تُحمَّل عند الحاجة (T-111). */
fun Screen.needsLevels(): Boolean = this == Screen.MAP || this == Screen.PLAY

/**
 * يحدّد فهرس المرحلة التي يبدأ منها اللعب.
 * [requested] غير سالب: يُستعمل كما هو (بعد حصره في المدى). [RESUME]: أول مرحلة غير مكتملة، أو 0 إن اكتملت كلها.
 */
fun resolveStartIndex(requested: Int, levelIds: List<String>, progress: Progress): Int =
    if (requested >= 0) requested.coerceIn(0, maxOf(levelIds.lastIndex, 0))
    else LevelProgress.firstOpenIndex(levelIds, progress) ?: 0

/** شاشة المعايرة للـ debug فقط؛ لو استُعيدت في بناء release (بعد تبديل البناء مثلاً) نعود للرئيسية. */
fun sanitizeRestored(screen: Screen, debugBuild: Boolean): Screen =
    if (screen == Screen.TUNING && !debugBuild) Screen.HOME else screen
