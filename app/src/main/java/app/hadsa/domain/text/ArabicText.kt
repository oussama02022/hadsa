package app.hadsa.domain.text

/** تطبيع النص العربي للمقارنة والبحث (لا يغيّر النص المعروض). */
object ArabicText {
    private val TASHKEEL = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    private const val TATWEEL = '\u0640'

    /**
     * يزيل التشكيل والتطويل، ويوحّد الألف (أ إ آ ٱ ← ا)، والألف المقصورة (ى ← ي)،
     * والتاء المربوطة (ة ← ه) والهمزة على واو/ياء (ؤ ← و، ئ ← ي). يحذف المسافات الطرفية.
     */
    fun normalize(s: String): String {
        val b = StringBuilder(s.length)
        for (ch in TASHKEEL.replace(s, "")) {
            when (ch) {
                TATWEEL -> {}
                'أ', 'إ', 'آ', 'ٱ' -> b.append('ا')
                'ى' -> b.append('ي')
                'ة' -> b.append('ه')
                'ؤ' -> b.append('و')
                'ئ' -> b.append('ي')
                else -> b.append(ch)
            }
        }
        return b.toString().trim()
    }

    /** هل الحرف عربي أساسي (من ا إلى ي)؟ */
    fun isArabicLetter(c: Char): Boolean = c in '\u0621'..'\u064A'

    /** كلمة صالحة للّعب: حرفان على الأقل وكلها حروف عربية بعد إزالة التشكيل. */
    fun isPlayableWord(s: String): Boolean {
        val n = TASHKEEL.replace(s, "").replace(TATWEEL.toString(), "")
        return n.length >= 2 && n.all { isArabicLetter(it) }
    }

    /** مقارنة بعد التطبيع. */
    fun sameWord(a: String, b: String): Boolean = normalize(a) == normalize(b)
}
