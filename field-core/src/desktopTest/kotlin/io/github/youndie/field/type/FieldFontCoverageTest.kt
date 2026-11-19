package io.github.youndie.field.type

import org.jetbrains.skia.Typeface
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-02: every character the design's artboards put on screen is in all four bundled instances, except
 * the ones listed here with their reason. Compose never falls back to the next face in a
 * `FontFamily`; a missing glyph is drawn by whatever the host has, differently per machine. Fixture
 * strings are copied from these artboards verbatim (research D11), so a fixture that brings a new
 * character brings it here first.
 */
class FieldFontCoverageTest {
    /** Text the artboards render: element text and the quoted strings their scripts build. */
    private val corpus: Set<Int> by lazy {
        val text = Regex(""">([^<]*)<|'([^'\n]*)'""")
        BundledFonts.designPages
            .flatMap { page ->
                text.findAll(page.readText()).map { it.groupValues[1] + it.groupValues[2] }.toList()
            }.joinToString("")
            .codePoints()
            .toArray()
            .filter { it > 0x20 && !Character.isWhitespace(it) && !Character.isISOControl(it) }
            .toSet()
    }

    /** → joins the event names in the `r5` prototypes' own log line (`ev`), not a component. */
    private val allowed = setOf("→")

    private fun missing(face: Typeface): Set<String> =
        corpus.filter { face.getUTF32Glyph(it).toInt() == 0 }.map { String(Character.toChars(it)) }.toSet()

    @Test
    fun `the corpus is the design, not an empty directory`() {
        assertEquals(33, BundledFonts.designPages.size, "artboards found")
        assertTrue(corpus.containsAll("ЖЯжщя".codePoints().toArray().toList()), "Cyrillic in the corpus")
        assertTrue(corpus.containsAll("ABab09".codePoints().toArray().toList()), "Latin in the corpus")
    }

    @Test
    fun `every instance draws every character of the design but the prototypes' log arrow`() {
        for (face in BundledFonts.all) {
            assertEquals(emptySet(), missing(face) - allowed, "${face.familyName} ${face.fontStyle.weight}")
        }
    }

    @Test
    fun `every instance carries the whole Russian alphabet and the Latin one`() {
        val alphabets = (('А'..'я') + 'Ё' + 'ё' + ('A'..'Z') + ('a'..'z')).map { it.code }
        for (face in BundledFonts.all) {
            assertEquals(emptyList(), alphabets.filter { face.getUTF32Glyph(it).toInt() == 0 }, face.familyName)
        }
    }
}
