package app.hadsa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLanguageTest {
    @Test fun arabicTagMaps() = assertEquals(AppLanguage.ARABIC, AppLanguage.fromTag("ar"))
    @Test fun englishTagMaps() = assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
    @Test fun regionSuffixIsIgnored() {
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromTag("ar-DZ"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en_US"))
    }
    @Test fun unsupportedOrMissingIsNull() {
        assertNull(AppLanguage.fromTag("fr"))
        assertNull(AppLanguage.fromTag(null))
        assertNull(AppLanguage.fromTag(""))
    }
}
