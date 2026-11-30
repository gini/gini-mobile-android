package net.gini.android.bank.sdk

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Guards the English texts against title case: only the first word of a sentence, proper nouns
 * and acronyms may start with a capital letter.
 */
class EnglishStringsSentenceCaseTest {

    private val resourceFiles = listOf(
        "src/main/res/values-en/strings.xml",
        "src/main/res/values-en/plurals.xml",
    )

    private val allowedCapitalisedWords = setOf(
        // The company and product name.
        "Gini",
        // German name of the cash discount feature, used as the feature's name in English too.
        "Skonto",
        // German word for a credit note, quoted as it is printed on the document.
        "Gutschrift",
    )

    @Test
    fun `english strings use sentence case`() {
        val entries = resourceFiles.flatMap { readEntries(File(it)) }

        assertThat(entries).isNotEmpty()
        assertThat(offenders(entries)).isEmpty()
    }

    @Test
    fun `a capitalised word inside a sentence is reported with its key`() {
        val entries = listOf(
            "gc_schedule_payment" to "Schedule Payment",
            "gc_two_offenders" to "Open your Banking App now",
            "gc_hyphen_compounds" to "E-Invoices and a QR-Code",
            "gc_non_breaking_space" to "Schedule\u00A0Payment",
            "gc_after_bullet" to "•  Active Discount",
        )

        assertThat(offenders(entries)).containsExactly(
            "gc_schedule_payment: \"Payment\"",
            "gc_two_offenders: \"Banking\"",
            "gc_two_offenders: \"App\"",
            "gc_hyphen_compounds: \"Invoices\"",
            "gc_hyphen_compounds: \"Code\"",
            "gc_non_breaking_space: \"Payment\"",
            "gc_after_bullet: \"Discount\"",
        ).inOrder()
    }

    @Test
    fun `acronyms, sentence starts, quoted labels and allow-listed nouns are accepted`() {
        val entries = listOf(
            "acronym" to "IBAN detected",
            "plural_acronym" to "Several IBANs and a QR code in %1\$s",
            "after_colon" to "Tip: Take a photo",
            "quoted_label" to "Tap “Clear defaults” now",
            "allow_listed" to "With Skonto discount",
            "second_sentence" to "Service is unavailable. Try again",
            "after_question_and_exclamation" to "Ready? Great! Take a photo",
            "after_line_break" to "First line\\nSecond line",
            "after_ellipsis" to "Analyzing… Please wait",
            "after_escaped_ellipsis" to "Analyzing\\u2026 Please wait",
            "allow_listed_possessive" to "Use Gini’s scanner",
            "allow_listed_compound" to "A Skonto-related discount",
            "escaped_double_quotes" to "Tap \\\"Share\\\" now",
            "escaped_single_quotes" to "Tap \\'Share\\' now",
            "single_typographic_quotes" to "Tap ‘Share’ now",
            "german_quotes" to "Tap „Share“ now",
            "bullet_label" to "•  Active",
            "hyphen_compound" to "E-invoices and a QR-code",
        )

        assertThat(offenders(entries)).isEmpty()
    }

    private fun readEntries(file: File): List<Pair<String, String>> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        return childElements(root).flatMap { element ->
            when (element.tagName) {
                "string" -> listOf(element.getAttribute("name") to element.textContent)
                "plurals" -> childElements(element).map { item ->
                    "${element.getAttribute("name")}[${item.getAttribute("quantity")}]" to item.textContent
                }
                else -> emptyList()
            }
        }.filterNot { (_, value) -> value.trim().startsWith("@string/") }
    }

    private fun childElements(parent: Element): List<Element> =
        (0 until parent.childNodes.length).mapNotNull { parent.childNodes.item(it) as? Element }

    private fun offenders(entries: List<Pair<String, String>>): List<String> =
        entries.flatMap { (key, value) -> offendingWords(value).map { "$key: \"$it\"" } }

    private fun sentences(value: String): List<String> =
        value
            .replace("\\n", "\n")
            .replace("\\u0020", " ")
            .replace("\\u00A0", "\u00A0")
            .replace("\\u2026", "…")
            .replace("\\'", "'")
            .replace("\\\"", "\"")
            .split('.', '!', '?', ':', '\n', '…')

    /**
     * Words are separated by whitespace (including non-breaking spaces); a token without a letter
     * or digit (a bullet, a dash) is not a word. A word that opens with a quotation mark is a quoted
     * label and is not checked. Each part of a hyphen compound is checked on its own, so
     * "E-Invoices" is reported.
     */
    private fun offendingWords(value: String): List<String> =
        sentences(value).flatMap { sentence ->
            sentence.split(WORD_SEPARATOR)
                .filter { token -> token.any { it.isLetterOrDigit() } }
                .flatMap { if (it.first() in OPENING_QUOTES) listOf("") else it.split('-') }
                .drop(1)
                .map { part -> part.trim { !it.isLetterOrDigit() } }
                .filter { CAPITALISED_WORD.containsMatchIn(it) && !isAllowed(it) }
        }

    /** "Gini’s" is allowed because its leading letters are the allow-listed "Gini". */
    private fun isAllowed(word: String): Boolean =
        word.takeWhile { it.isLetter() } in allowedCapitalisedWords

    private companion object {
        val CAPITALISED_WORD = Regex("^[A-Z][a-z]")
        val WORD_SEPARATOR = Regex("[\\s\u00A0]+")
        const val OPENING_QUOTES = "“‘„\"'"
    }
}
