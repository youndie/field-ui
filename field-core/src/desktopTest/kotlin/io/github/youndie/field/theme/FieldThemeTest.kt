package io.github.youndie.field.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.tokens.FieldTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** B-08: the theme's palettes, switches and strings, as a consumer reads them. */
@OptIn(ExperimentalTestApi::class)
class FieldThemeTest {
    private fun read(
        mode: FieldMode = FieldMode.Dark,
        accent: FieldAccent = FieldAccent.Cyan,
        reducedMotion: Boolean = false,
        breathe: Boolean = true,
        strings: FieldStrings = FieldStrings(),
    ): Captured {
        var captured: Captured? = null
        runComposeUiTest {
            setContent {
                FieldTheme(mode, accent, reducedMotion, breathe, strings) {
                    captured =
                        Captured(
                            FieldTheme.colors,
                            FieldTheme.reducedMotion,
                            FieldTheme.breathe,
                            FieldTheme.strings,
                            FieldTheme.mode,
                            FieldTheme.accent,
                        )
                }
            }
            waitForIdle()
        }
        return captured!!
    }

    private class Captured(
        val colors: FieldColors,
        val reducedMotion: Boolean,
        val breathe: Boolean,
        val strings: FieldStrings,
        val mode: FieldMode,
        val accent: FieldAccent,
    )

    @Test
    fun `six palettes, each the tokens of its theme and accent`() {
        val expected =
            mapOf(
                (FieldMode.Dark to FieldAccent.Cyan) to FieldTokens.CyanDark,
                (FieldMode.Light to FieldAccent.Cyan) to FieldTokens.CyanLight,
                (FieldMode.Dark to FieldAccent.Amber) to FieldTokens.AmberDark,
                (FieldMode.Light to FieldAccent.Amber) to FieldTokens.AmberLight,
                (FieldMode.Dark to FieldAccent.Violet) to FieldTokens.VioletDark,
                (FieldMode.Light to FieldAccent.Violet) to FieldTokens.VioletLight,
            )
        for ((key, accentTokens) in expected) {
            val (mode, accent) = key
            val c = read(mode, accent).colors
            val t = if (mode == FieldMode.Dark) FieldTokens.Dark else FieldTokens.Light
            val tag = "$mode $accent"
            assertEquals(t.ground, c.ground, tag)
            assertEquals(t.surface, c.surface, tag)
            assertEquals(t.line, c.line, tag)
            assertEquals(t.text, c.text, tag)
            assertEquals(t.muted, c.muted, tag)
            assertEquals(t.disabled, c.disabled, tag)
            assertEquals(t.divider, c.divider, tag)
            assertEquals(t.error, c.error, tag)
            assertEquals(t.success, c.success, tag)
            assertEquals(t.warning, c.warning, tag)
            assertEquals(accentTokens.accent, c.accent, tag)
            assertEquals(accentTokens.accentFill, c.accentFill, tag)
            // The pages' --focus: the text colour in the dark theme, the accent in the light one.
            assertEquals(if (mode == FieldMode.Dark) t.text else accentTokens.accent, c.focus, tag)
        }
    }

    @Test
    fun `reduced motion is the theme's to force, and it stops the breathing`() {
        val forced = read(reducedMotion = true)
        assertTrue(forced.reducedMotion)
        assertFalse(forced.breathe, "no breathing under reduced motion")
        val free = read(reducedMotion = false)
        assertFalse(free.reducedMotion)
        assertTrue(free.breathe)
        assertFalse(read(breathe = false).breathe)
    }

    @Test
    fun `the default on the desktop JVM is motion on, and the strings are English`() {
        var reduced: Boolean? = null
        var strings: FieldStrings? = null
        runComposeUiTest {
            setContent {
                FieldTheme {
                    reduced = FieldTheme.reducedMotion
                    strings = FieldTheme.strings
                }
            }
            waitForIdle()
        }
        assertEquals(false, reduced)
        assertEquals("Close", strings!!.close)
        assertEquals("Clear", strings.clear)
        assertEquals("Закрыть", read(strings = FieldStrings(close = "Закрыть")).strings.close)
    }

    @Test
    fun `reading the theme outside FieldTheme fails and says so`() {
        val e =
            assertFailsWith<IllegalStateException> {
                runComposeUiTest { setContent { FieldTheme.colors } }
            }
        assertTrue(e.message!!.contains("outside FieldTheme"), e.message)
    }

    @Composable
    private fun Swatches() {
        Row {
            for (c in listOf(
                FieldTheme.colors.ground,
                FieldTheme.colors.surface,
                FieldTheme.colors.line,
                FieldTheme.colors.accent,
                FieldTheme.colors.accentFill,
            )) {
                Box(Modifier.size(12.dp).background(c))
            }
            BasicText(
                "${FieldTheme.mode} ${FieldTheme.accent}",
                style = FieldTheme.typography.label.copy(color = FieldTheme.colors.text),
            )
        }
    }

    @Test
    fun `a fixture shows the six palettes with the type roles`() =
        runComposeUiTest {
            setContent {
                Column(Modifier.testTag("palettes").background(Color.Black)) {
                    for (mode in FieldMode.entries) {
                        for (accent in FieldAccent.entries) {
                            FieldTheme(mode, accent, reducedMotion = false) { Swatches() }
                        }
                    }
                }
            }
            onNodeWithTag("palettes").assertIsDisplayed()
        }
}
