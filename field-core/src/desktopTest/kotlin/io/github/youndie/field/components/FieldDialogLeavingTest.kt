package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** B-89: the dialog given `open` fades out the way it came in, answers nothing while it goes, and returns the focus. */
@OptIn(ExperimentalTestApi::class)
class FieldDialogLeavingTest {
    private class Page {
        var open by mutableStateOf(false)
        var confirmed = 0
        var dismissed = 0
        var ground = Color.Unspecified
        val opener = FocusRequester()
    }

    /** As an app composes it: a host on the light ground (half the scrim reads there), an opener, the dialog over it. */
    private fun ComposeUiTest.page(returnFocus: Boolean = true): Page {
        val p = Page()
        setContent {
            FieldTheme(FieldMode.Light, breathe = false) {
                p.ground = FieldTheme.colors.ground
                FieldHost(Modifier.size(390.dp, 600.dp).background(FieldTheme.colors.ground).testTag("host")) {
                    Box {
                        Column {
                            FieldButton("Open", { p.open = true }, Modifier.focusRequester(p.opener))
                            FieldButton("Behind", {})
                        }
                        FieldDialog(
                            p.open,
                            "Forget?",
                            "Forget",
                            {
                                p.confirmed++
                                p.open = false
                            },
                            {
                                p.dismissed++
                                p.open = false
                            },
                            text = "Gone.",
                            dismissLabel = "Cancel",
                            returnFocus = if (returnFocus) p.opener else null,
                        )
                    }
                }
            }
        }
        mainClock.advanceTimeBy(32)
        return p
    }

    private fun ComposeUiTest.scrim(): Float = onNodeWithTag("host").captureToImage().toPixelMap()[10, 590].red

    private fun ComposeUiTest.panes(): Int =
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Forget?")).fetchSemanticsNodes().size

    private fun ComposeUiTest.focusedText(): List<String> =
        onAllNodes(isFocused()).fetchSemanticsNodes().map { n ->
            n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: "?"
        }

    @Test
    fun `it fades out with its scrim by every way it is let go, as it came in`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page()
            val ways: List<Pair<String, ComposeUiTest.() -> Unit>> =
                listOf(
                    "Cancel" to { onNodeWithText("Cancel").performMouseInput { click() } },
                    "Forget" to { onNodeWithText("Forget").performMouseInput { click() } },
                    "the scrim" to { onNodeWithTag("host").performMouseInput { click(Offset(10f, 590f)) } },
                    "Escape" to { onNodeWithTag("host").performKeyInput { pressKey(Key.Escape) } },
                )
            for ((way, act) in ways) {
                p.open = true
                mainClock.advanceTimeBy(400)
                val g = p.ground.red
                val full = g * 0.5f
                assertEquals(full, scrim(), 0.01f, "$way: open")
                act()
                assertTrue(!p.open, "$way let it go")
                val frames =
                    (1..20).map {
                        mainClock.advanceTimeBy(16)
                        scrim() to panes()
                    }
                val values = listOf(full) + frames.map { it.first }
                val steps = values.zipWithNext { a, b -> b - a }
                // No cut: from the scrim to the ground in steps, none above a third of the way (150 ms of 16 ms frames).
                assertTrue(steps.all { it <= (g - full) / 3 }, "$way: steps ${steps.map { "%.3f".format(it) }}")
                assertTrue(values.any { it in (full + 0.2f * (g - full))..(g - 0.2f * (g - full)) }, "$way: $values")
                assertEquals(g, values.last(), 0.01f, "$way: the ground at the end")
                assertEquals(0, frames.last().second, "$way: it has left the composition")
            }
            assertEquals(1, p.confirmed)
            assertEquals(3, p.dismissed)
        }

    @Test
    fun `leaving, it takes no tap and no key, and a reader no longer finds it`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page(returnFocus = false)
            p.open = true
            mainClock.advanceTimeBy(400)
            val forget = onNodeWithText("Forget").fetchSemanticsNode().boundsInRoot.center
            onNodeWithText("Cancel").performTouchInput { click() }
            mainClock.advanceTimeBy(48)
            assertEquals(1, p.dismissed)
            assertEquals(0, panes(), "a reader finds the dialog that goes")
            onNodeWithTag("host").performTouchInput { click(forget) }
            mainClock.advanceTimeBy(16)
            onNodeWithTag("host").performTouchInput { click(Offset(10f, 590f)) }
            mainClock.advanceTimeBy(400)
            assertEquals(0, p.confirmed, "a button tapped while the dialog goes")
            assertEquals(1, p.dismissed, "the scrim tapped while the dialog goes")
            // By the keyboard: «Forget» focused, Escape, then Enter on it still focused on the way out.
            p.open = true
            mainClock.advanceTimeBy(400)
            repeat(2) {
                onNodeWithTag("host").performKeyInput { pressKey(Key.Tab) }
                mainClock.advanceTimeBy(32)
            }
            assertEquals(listOf("Forget"), focusedText())
            onNodeWithTag("host").performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(48)
            assertEquals(2, p.dismissed)
            onNodeWithTag("host").performKeyInput { pressKey(Key.Enter) }
            onNodeWithTag("host").performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(400)
            assertEquals(0, p.confirmed, "a key on a button while the dialog goes")
            assertEquals(2, p.dismissed, "Escape while the dialog goes")
        }

    @Test
    fun `the focus moves in as it opens and back to the opener as it starts to go`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val p = page()
            runOnUiThread { p.opener.requestFocus() }
            mainClock.advanceTimeBy(32)
            assertEquals(listOf("Open"), focusedText())
            p.open = true
            mainClock.advanceTimeBy(400)
            assertTrue("Open" !in focusedText(), "the focus left the opener: ${focusedText()}")
            repeat(4) {
                onNodeWithTag("host").performKeyInput { pressKey(Key.Tab) }
                mainClock.advanceTimeBy(32)
                val f = focusedText()
                assertTrue(f == listOf("Cancel") || f == listOf("Forget"), "Tab ${it + 1} on $f")
            }
            onNodeWithTag("host").performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(48)
            assertEquals(1, p.dismissed)
            assertTrue(scrim() < p.ground.red - 0.02f, "still fading out at 48 ms")
            assertEquals(listOf("Open"), focusedText(), "the opener has the focus back as the dialog goes")
            mainClock.advanceTimeBy(400)
            assertEquals(listOf("Open"), focusedText())
        }
}
