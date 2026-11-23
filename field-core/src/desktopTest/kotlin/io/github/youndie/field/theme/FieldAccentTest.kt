package io.github.youndie.field.theme

import androidx.compose.ui.graphics.Color
import io.github.youndie.field.tokens.FieldTokens
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * B-56: an accent from hue and chroma by the design's rule (R2-Colors): lightness follows the ground, the fill is the
 * accent at 26 % over it. The rule is held to the three shipped accents, and a custom one to the contrast floor.
 */
class FieldAccentTest {
    private fun channels(c: Color) = listOf(c.red, c.green, c.blue).map { (it * 255).roundToInt() }

    private fun assertNear(
        expected: Color,
        actual: Color,
        what: String,
    ) {
        val d = channels(expected).zip(channels(actual)).maxOf { (a, b) -> abs(a - b) }
        assertTrue(d <= 1, "$what: ${channels(expected)} vs ${channels(actual)}")
    }

    /** The shipped accents' OKLCH, as the colour page lists them, with their tokens. */
    private val shipped =
        listOf(
            Triple(doubleArrayOf(0.76, 0.125, 225.0), FieldTokens.CyanDark, FieldTokens.Dark.ground),
            Triple(doubleArrayOf(0.52, 0.13, 238.0), FieldTokens.CyanLight, FieldTokens.Light.ground),
            Triple(doubleArrayOf(0.8, 0.15, 78.0), FieldTokens.AmberDark, FieldTokens.Dark.ground),
            Triple(doubleArrayOf(0.54, 0.12, 68.0), FieldTokens.AmberLight, FieldTokens.Light.ground),
            Triple(doubleArrayOf(0.72, 0.14, 305.0), FieldTokens.VioletDark, FieldTokens.Dark.ground),
            Triple(doubleArrayOf(0.52, 0.17, 300.0), FieldTokens.VioletLight, FieldTokens.Light.ground),
        )

    @Test
    fun `the rule reproduces the shipped accents and their fills within one unit a channel`() {
        for ((lch, tokens, ground) in shipped) {
            val (l, c, h) = lch.toList()
            assertNear(tokens.accent, oklchToSrgb(l, c, h), "oklch($l $c $h)")
            assertNear(tokens.accentFill, over(tokens.accent, ground, FieldTokens.ACCENT_FILL), "its fill")
        }
    }

    @Test
    fun `a custom accent's light theme stands where the shipped ones stand against the ground`() {
        for ((_, tokens, ground) in shipped.filter { it.third == FieldTokens.Light.ground }) {
            assertTrue(
                contrast(tokens.accent, ground) >= 4.5,
                "a shipped light accent: ${contrast(tokens.accent, ground)}",
            )
        }
        // Cyan's hue and chroma: 0.53 gives 4.4 against the light ground, so the rule lowers it.
        val cyan = FieldAccent.of(238.0, 0.13).tokens(FieldMode.Light)
        val c = contrast(cyan.accent, FieldTokens.Light.ground)
        assertTrue(c in 4.5..4.8, "lowered just enough: $c")
    }

    @Test
    fun `every hue and chroma keeps text on its fill at 4_5 to 1 and the accent apart from the ground`() {
        val worst = HashMap<String, Double>()
        for (h in 0 until 360 step 5) {
            for (c in listOf(0.0, 0.05, 0.1, 0.15, 0.2, 0.3)) {
                val a = FieldAccent.of(h.toDouble(), c)
                for (mode in FieldMode.entries) {
                    val t = if (mode == FieldMode.Dark) FieldTokens.Dark else FieldTokens.Light
                    val k = a.tokens(mode)
                    assertEquals(over(k.accent, t.ground, FieldTokens.ACCENT_FILL), k.accentFill, "the fill is 26 %")
                    val onFill = contrast(t.text, k.accentFill)
                    val onGround = contrast(k.accent, t.ground)
                    worst.merge("$mode text on fill", onFill, ::minOf)
                    worst.merge("$mode accent on ground", onGround, ::minOf)
                    assertTrue(onFill >= 4.5, "$mode h=$h c=$c: text on the fill $onFill")
                    assertTrue(onGround >= 4.5, "$mode h=$h c=$c: the accent on the ground $onGround")
                }
            }
        }
        println("B-56 worst contrasts over 72 hues × 6 chromas: $worst")
    }

    @Test
    fun `a colour outside sRGB is clipped per channel as the design's light cyan is`() {
        // oklch(0.52 0.13 238): red below 0 in linear sRGB; clipped it is #0071AA, the token; reduced in chroma, #0071A3.
        assertEquals(FieldTokens.CyanLight.accent, oklchToSrgb(0.52, 0.13, 238.0))
        val far = channels(oklchToSrgb(0.76, 0.4, 150.0))
        assertTrue(far[0] == 0 && far[2] == 0 && far[1] > 200, "a far green clips red and blue at 0: $far")
    }

    @Test
    fun `accents are equal by their colours and the shipped ones keep their names`() {
        assertEquals(FieldAccent.of(200.0, 0.1), FieldAccent.of(200.0, 0.1))
        assertNotEquals(FieldAccent.of(200.0, 0.1), FieldAccent.of(201.0, 0.1))
        assertNotEquals<FieldAccent>(FieldAccent.Cyan, FieldAccent.of(225.0, 0.125))
        assertEquals(listOf("Cyan", "Amber", "Violet"), FieldAccent.entries.map { it.toString() })
        assertEquals(
            FieldAccent.of(10.0, 0.1).tokens(FieldMode.Dark).accent,
            FieldColors.of(FieldMode.Dark, FieldAccent.of(10.0, 0.1)).accent,
        )
        assertFailsWith<IllegalArgumentException> { FieldAccent.of(Double.NaN, 0.1) }
        assertFailsWith<IllegalArgumentException> { FieldAccent.of(10.0, -0.1) }
    }
}
