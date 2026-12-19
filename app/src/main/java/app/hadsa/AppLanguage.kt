package app.hadsa

/** اللغتان المدعومتان فقط. اللاعب يختار إحداهما مرة واحدة في أول تشغيل. */
enum class AppLanguage(val tag: String) {
    ARABIC("ar"),
    ENGLISH("en");

    companion object {
        /** يرجع null إذا لم تكن اللغة مدعومة (فلا نخمّن). */
        fun fromTag(tag: String?): AppLanguage? {
            val primary = tag?.substringBefore('-')?.substringBefore('_')?.lowercase()
            return entries.firstOrNull { it.tag == primary }
        }
    }
}
