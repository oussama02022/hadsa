package app.hadsa

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-213: تدقيق ملفي النصوص (الإنجليزية الافتراضية والعربية): مفاتيح متطابقة، لا نص فارغ، نفس المتغيرات. */
class StringsAuditTest {
    private fun load(path: String): List<Pair<String, String>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(path))
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) }
            .map { it.attributes.getNamedItem("name").nodeValue to it.textContent }
    }

    private val en = load("src/main/res/values/strings.xml")
    private val ar = load("src/main/res/values-ar/strings.xml")

    private fun placeholders(s: String) = Regex("%(\\d+\\$)?[sdf]").findAll(s).map { it.value }.sorted().toList()

    @Test fun noDuplicateKeysInEitherFile() {
        assertEquals("مفاتيح مكررة في values", en.size, en.map { it.first }.toSet().size)
        assertEquals("مفاتيح مكررة في values-ar", ar.size, ar.map { it.first }.toSet().size)
    }

    @Test fun bothLanguagesHaveTheSameKeys() {
        val enKeys = en.map { it.first }.toSet()
        val arKeys = ar.map { it.first }.toSet()
        assertEquals("ينقص العربية: ${enKeys - arKeys}", emptySet<String>(), enKeys - arKeys)
        assertEquals("ينقص الإنجليزية: ${arKeys - enKeys}", emptySet<String>(), arKeys - enKeys)
    }

    @Test fun noBlankValues() {
        for ((name, value) in en) assertTrue("values/$name فارغ", value.isNotBlank())
        for ((name, value) in ar) assertTrue("values-ar/$name فارغ", value.isNotBlank())
    }

    @Test fun placeholdersMatchBetweenLanguages() {
        val arMap = ar.toMap()
        for ((name, enValue) in en) {
            val arValue = arMap[name] ?: continue
            assertEquals("متغيرات $name لا تتطابق", placeholders(enValue), placeholders(arValue))
        }
    }

    @Test fun arabicValuesContainArabicLettersUnlessLanguageNames() {
        val exempt = setOf("language_english", "app_name")
        for ((name, value) in ar) {
            if (name in exempt) continue
            assertTrue("values-ar/$name بلا حروف عربية: $value", value.any { it in '\u0600'..'\u06FF' })
        }
    }
}
