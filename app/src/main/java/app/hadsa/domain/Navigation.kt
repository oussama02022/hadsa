package app.hadsa.domain

/** شاشات التطبيق الرئيسية. */
enum class Screen { PICKER, HOME, MAP, PLAY }

/**
 * الشاشة التي يعود إليها زر الرجوع من [from]، أو null إن كان الرجوع يعني الخروج من التطبيق.
 *
 * - PLAY ← MAP، MAP ← HOME، HOME ← خروج.
 * - PICKER في أول تشغيل (لم تُختر لغة بعد) ← خروج؛ وإن فُتحت من «تغيير اللغة» ← HOME.
 */
fun backTarget(from: Screen, languageChosen: Boolean): Screen? = when (from) {
    Screen.PLAY -> Screen.MAP
    Screen.MAP -> Screen.HOME
    Screen.HOME -> null
    Screen.PICKER -> if (languageChosen) Screen.HOME else null
}
