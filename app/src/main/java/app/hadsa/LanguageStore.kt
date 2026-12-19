package app.hadsa

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/** يحفظ أن اللاعب اختار لغته، ويطبّقها على التطبيق (فينقلب الاتجاه RTL/LTR تلقائياً). */
class LanguageStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("hadsa_settings", Context.MODE_PRIVATE)

    fun chosen(): AppLanguage? = AppLanguage.fromTag(prefs.getString(KEY_LANGUAGE, null))

    fun choose(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.tag).apply()
        apply(language)
    }

    fun apply(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
    }

    private companion object {
        const val KEY_LANGUAGE = "language"
    }
}
