package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-89: how the text field and the search bar look and move, frame by frame — what the look-and-motion pass found in
 * the contact sheets (`logs/b-89/text-field.md`).
 */
@OptIn(ExperimentalTestApi::class)
class FieldTextFieldMotionTest {
    /** Pixels of [map] within 2 levels of [c] in every channel. */
    private fun count(
        map: PixelMap,
        c: Color,
    ): Int {
        var n = 0
        for (y in 0 until map.height) {
            for (x in 0 until map.width) {
                val p = map[x, y]
                if (abs(p.red - c.red) * 255 <= 2 && abs(p.green - c.green) * 255 <= 2 &&
                    abs(p.blue - c.blue) * 255 <= 2
                ) {
                    n++
                }
            }
        }
        return n
    }

    /**
     * F-text-field-02: selected text stood on the toolkit's blue (`#4286F4` at 40 %) in every theme and accent. It
     * stands on the accent's fill, in the field and in the search, dark and light.
     */
    @Test
    fun `selected text stands on the accent's fill, not the toolkit's blue`() {
        for (mode in FieldMode.entries) {
            for (search in listOf(false, true)) {
                runSkikoComposeUiTest(Size(400f, 200f), Density(1f)) {
                    mainClock.autoAdvance = false
                    lateinit var colors: FieldColors
                    setContent {
                        FieldTheme(mode, breathe = false) {
                            colors = FieldTheme.colors
                            Box(Modifier.size(400.dp, 200.dp).background(colors.ground)) {
                                var v by remember { mutableStateOf("Home network") }
                                if (search) {
                                    FieldSearchBar(v, { v = it }, Modifier.width(300.dp).testTag("f"))
                                } else {
                                    FieldTextField(v, { v = it }, Modifier.width(300.dp).testTag("f"))
                                }
                            }
                        }
                    }
                    mainClock.advanceTimeBy(100)
                    onNodeWithTag("f").performTouchInput { click(Offset(150f, 30f)) }
                    mainClock.advanceTimeBy(300)
                    onNodeWithTag("f").performTextInputSelection(TextRange(0, 12))
                    mainClock.advanceTimeBy(100)
                    val map = onNodeWithTag("f").captureToImage().toPixelMap()
                    val fill = count(map, colors.accentFill)
                    assertTrue(
                        fill > 800,
                        "the selection's fill: $fill px of the accent's fill ($mode, search $search)",
                    )
                }
            }
        }
    }

    /**
     * F-text-field-06: a disabled field's placeholder stayed `color.muted`, as an enabled one's, under its disabled
     * line. In the value row there is the placeholder alone, so the row holds no muted ink and some disabled ink.
     */
    @Test
    fun `a disabled field's placeholder is the disabled colour`() =
        runSkikoComposeUiTest(Size(400f, 200f), Density(1f)) {
            mainClock.autoAdvance = false
            lateinit var colors: FieldColors
            setContent {
                FieldTheme(breathe = false) {
                    colors = FieldTheme.colors
                    Box(Modifier.size(400.dp, 200.dp).background(colors.ground)) {
                        FieldTextField(
                            "",
                            {},
                            Modifier.width(300.dp).testTag("f"),
                            placeholder = "8080",
                            enabled = false,
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            val map = onNodeWithTag("f").captureToImage().toPixelMap()
            // The value row, 20..48 dp, under no label: its brightest ink is the placeholder's, no brighter than
            // `color.disabled` and well above the ground (dark theme: muted is far brighter than disabled).
            var top = 0f
            for (y in 20 until 48) for (x in 0 until map.width) top = maxOf(top, map[x, y].green)
            assertTrue(top * 255 > colors.ground.green * 255 + 30, "the placeholder is drawn: $top")
            assertTrue(
                top * 255 <= colors.disabled.green * 255 + 2,
                "no ink brighter than the disabled colour: ${top * 255}",
            )
        }

    /**
     * F-text-field-05: a long label was cut at a space — «THE NAME OF THE NETWORK AS THE ROUTER», a finished phrase — and
     * so were the placeholders. Each ends in an ellipsis, longer than its room.
     */
    @Test
    fun `a long label and placeholder end in an ellipsis`() =
        runSkikoComposeUiTest(Size(400f, 300f), Density(1f)) {
            mainClock.autoAdvance = false
            val label = "The name of the network as the router announces it"
            val hint = "For example the name written on the router's sticker"
            setContent {
                FieldTheme(breathe = false) {
                    androidx.compose.foundation.layout.Column(Modifier.size(400.dp, 300.dp)) {
                        FieldTextField("", {}, Modifier.width(300.dp), label = label, placeholder = hint)
                        FieldSearchBar("", {}, Modifier.width(300.dp), placeholder = hint)
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            val texts = listOf(label.uppercase(), hint, hint)
            val nodes = onAllNodes(hasText(label.uppercase()) or hasText(hint), useUnmergedTree = true)
            assertEquals(3, nodes.fetchSemanticsNodes().size, "the label and the two placeholders")
            repeat(3) { i ->
                val layout = mutableListOf<TextLayoutResult>()
                nodes[i].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
                assertEquals(
                    TextOverflow.Ellipsis,
                    layout.single().layoutInput.overflow,
                    "«${texts[i]}» ends in an ellipsis",
                )
                assertTrue(layout.single().hasVisualOverflow, "«${texts[i]}» is longer than its room")
            }
        }
}
