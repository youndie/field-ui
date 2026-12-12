package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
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
                nodes[i].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { val _ = it(layout) }
                assertEquals(
                    TextOverflow.Ellipsis,
                    layout.single().layoutInput.overflow,
                    "«${texts[i]}» ends in an ellipsis",
                )
                assertTrue(layout.single().hasVisualOverflow, "«${texts[i]}» is longer than its room")
            }
        }

    /** The tops of the lines of 2 dp registered with [host], in dp, from the top. */
    private fun lines(host: FieldHostState): List<Double> =
        host.registered
            .filter { it.k == "l" && it.h == 2.0 }
            .map { it.y }
            .sorted()

    /**
     * F-text-field-03: the label stood in a box of 16, the value in a row of 28 and the line at a fixed 50, so at font
     * scale 2 the label and the value were cut and the line ran through the value; the search's 48 the same. They grow
     * with the font — the label's 32, the row's 52 — and the line stands under them; at scale 1 nothing moves.
     */
    @Test
    fun `at font scale 2 the field and the search grow and their lines stand under the text`() {
        for (scale in listOf(1f, 2f)) {
            runSkikoComposeUiTest(Size(400f, 500f), Density(1f, scale)) {
                mainClock.autoAdvance = false
                var host: FieldHostState? = null
                setContent {
                    FieldTheme(breathe = false) {
                        FieldHost(Modifier.size(400.dp, 500.dp)) {
                            host = LocalFieldHost.current
                            Column {
                                FieldTextField("Gypsy", {}, Modifier.width(300.dp).testTag("f"), label = "Name")
                                FieldSearchBar("Gypsy", {}, Modifier.width(300.dp).testTag("s"))
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(100)
                val f = onNodeWithTag("f").fetchSemanticsNode().boundsInRoot
                val s = onNodeWithTag("s").fetchSemanticsNode().boundsInRoot
                val (fl, sl) = lines(assertNotNull(host))
                // The label's line and the row's line of 24 scale; the gaps (4, 2, 12, 6) and the 4 dp of the row do not.
                assertEquals(
                    16.0 * scale + 4 + (4 + 24 * scale) + 2,
                    fl - f.top,
                    0.5,
                    "the field's line at scale $scale",
                )
                assertEquals(12 + (4 + 24.0 * scale) + 6, sl - s.top, 0.5, "the search's line at scale $scale")
                assertEquals(sl + 2, s.bottom.toDouble(), 0.5, "the search ends with its line at scale $scale")
                val layout = mutableListOf<TextLayoutResult>()
                onNode(
                    hasText("NAME"),
                    useUnmergedTree = true,
                ).performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
                    val _ = it(layout)
                }
                val l = layout.single()
                // Within a pixel: the line's 16 trims Roboto's ascent and descent by a fraction already at scale 1.
                assertTrue(l.multiParagraph.height <= l.size.height + 1, "the label is not cut at scale $scale: $l")
            }
        }
    }

    /**
     * F-text-field-04: a multiline field kept its row of 28, showing its last line and the cut descenders of the one
     * above. The row grows with its lines, 2 dp above and below, and the line, the helper and the jolt's place go down.
     */
    @Test
    fun `a multiline field grows with its lines and sends its jolt from its line`() =
        runSkikoComposeUiTest(Size(400f, 300f), Density(1f)) {
            mainClock.autoAdvance = false
            var host: FieldHostState? = null
            var status by mutableStateOf(FieldTextFieldStatus.Neutral)
            setContent {
                FieldTheme(breathe = false) {
                    FieldHost(Modifier.size(400.dp, 300.dp)) {
                        host = LocalFieldHost.current
                        FieldTextField(
                            "One\nTwo\nThree",
                            {},
                            Modifier.width(300.dp).testTag("f"),
                            label = "Notes",
                            helper = "Three lines",
                            status = status,
                            singleLine = false,
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            val h = assertNotNull(host)
            // The label 16, 4, the row 2 + 3 × 24 + 2, then 2 to the line.
            assertEquals(98.0, lines(h).single(), 0.5, "the line under three lines")
            val helper = onNode(hasText("Three lines"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertEquals(104f, helper.top, 0.5f, "the helper 4 dp under the line")
            status = FieldTextFieldStatus.Error
            mainClock.advanceTimeBy(32)
            val jolt = h.medium.live.first { it.lam == 20.0 }
            assertEquals(99.0, jolt.y, 0.5, "the jolt from the line's middle")
        }

    private val devices = listOf("Keyboard", "Keyboard Bluetooth", "Kettle", "Headphones")

    /** The sample's search: the devices starting with the query, a pick setting the query to it. */
    @Composable
    private fun SampleSearch(onQuery: (String) -> Unit = {}) {
        var query by remember { mutableStateOf("") }
        onQuery(query)
        val matches = if (query.isEmpty()) emptyList() else devices.filter { it.startsWith(query, ignoreCase = true) }
        FieldSearchBar(
            query,
            { query = it },
            Modifier.width(300.dp).testTag("s"),
            suggestions = matches,
            onSuggestionClick = { query = matches[it] },
        )
    }

    /** How many nodes say [text]: the bar's query is one, each suggestion row another. */
    private fun androidx.compose.ui.test.ComposeUiTest.saying(text: String): Int =
        onAllNodes(hasText(text, substring = false), useUnmergedTree = true).fetchSemanticsNodes().size

    /**
     * F-text-field-07: a pick set `away`, and the query it set — the pick itself — reset it, so the suggestions stayed
     * open on the picked word's matches: «Kettle» under «Kettle». A pick puts them away; typing brings them back.
     */
    @Test
    fun `a pick puts the suggestions away though it sets the query`() =
        runSkikoComposeUiTest(Size(400f, 400f), Density(1f)) {
            mainClock.autoAdvance = false
            var query = ""
            setContent {
                FieldTheme(
                    breathe = false,
                ) { Box(Modifier.size(400.dp, 400.dp)) { SampleSearch { query = it } } }
            }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("s").performTouchInput { click(Offset(100f, 24f)) }
            onNodeWithTag("s").performTextInput("K")
            mainClock.advanceTimeBy(400)
            assertEquals(1, saying("Kettle"), "open: the row")
            onNode(hasText("Kettle") and !hasSetTextAction(), useUnmergedTree = true).performTouchInput { click() }
            mainClock.advanceTimeBy(600)
            assertEquals("Kettle", query)
            assertEquals(1, saying("Kettle"), "the query alone, no row under it")
            onNodeWithTag("s").performTextInput("s")
            mainClock.advanceTimeBy(600)
            assertEquals(0, onAllNodes(hasText("Keyboard"), useUnmergedTree = true).fetchSemanticsNodes().size)
        }

    /**
     * F-text-field-08: after a pick the caret stayed where it was in the old query, after the «K» of «Kettle», so the
     * next letter landed inside the word. A query the app sets puts the caret at its end; typing keeps it where it is.
     */
    @Test
    fun `after a pick the caret stands at the query's end`() =
        runSkikoComposeUiTest(Size(400f, 400f), Density(1f)) {
            mainClock.autoAdvance = false
            var query = ""
            setContent {
                FieldTheme(
                    breathe = false,
                ) { Box(Modifier.size(400.dp, 400.dp)) { SampleSearch { query = it } } }
            }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("s").performTouchInput { click(Offset(100f, 24f)) }
            onNodeWithTag("s").performTextInput("K")
            mainClock.advanceTimeBy(400)
            onNode(hasText("Kettle") and !hasSetTextAction(), useUnmergedTree = true).performTouchInput { click() }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("s").performTextInput("s")
            mainClock.advanceTimeBy(100)
            assertEquals("Kettles", query)
            // Typing in the middle stays in the middle.
            onNodeWithTag("s").performKeyInput {
                pressKey(Key.MoveHome)
                pressKey(Key.DirectionRight)
            }
            onNodeWithTag("s").performTextInput("n")
            mainClock.advanceTimeBy(100)
            assertEquals("Knettles", query)
        }

    private fun androidx.compose.ui.test.ComposeUiTest.growth() =
        onAllNodes(hasTestTag(MENU_GROWTH_TAG), useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }

    /**
     * F-text-field-10: the suggestions stood at their full size and a clip uncovered them from the top over 200 ms —
     * no bottom edge, the rows' words cut mid-height — and under reduced motion came and went in one frame. They grow
     * as the combo field's list: a block out of the line's edge, taller every frame, then the rows.
     */
    @Test
    fun `the suggestions grow as a block out of the line`() =
        runSkikoComposeUiTest(Size(400f, 400f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldTheme(breathe = false) { Box(Modifier.size(400.dp, 400.dp)) { SampleSearch() } } }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("s").performTouchInput { click(Offset(100f, 24f)) }
            mainClock.advanceTimeBy(300)
            val bar = onNodeWithTag("s").fetchSemanticsNode().boundsInRoot
            onNodeWithTag("s").performTextInput("K")
            val blocks =
                List(30) {
                    mainClock.advanceTimeBy(16)
                    growth().singleOrNull()
                }.filterNotNull().filter { it.width > 0f }
            assertTrue(blocks.size >= 8, "a block grows over frames: ${blocks.size}")
            // From the line's edge: the bar's bottom, 2 dp up.
            assertEquals(bar.bottom - 2f, blocks.first().top, 1f, "from the line: ${blocks.first()}")
            assertTrue(blocks.zipWithNext().all { (a, b) -> b.height >= a.height }, "taller every frame: $blocks")
            mainClock.advanceTimeBy(200)
            assertTrue(growth().isEmpty(), "grown, the block goes")
            assertEquals(2, saying("Keyboard Bluetooth") + saying("Kettle"))
        }

    /**
     * F-text-field-09: when the suggestions ran out — a letter with no match, the clear button — the panel and its rows
     * were gone in the next frame, under reduced motion too. It closes as it opened: the block shrinks back into the
     * line, and under reduced motion the rows fade.
     */
    @Test
    fun `when the suggestions run out the panel closes over frames`() {
        for (reduced in listOf(false, true)) {
            runSkikoComposeUiTest(Size(400f, 400f), Density(1f)) {
                mainClock.autoAdvance = false
                setContent {
                    FieldTheme(breathe = false, reducedMotion = reduced) {
                        Box(Modifier.size(400.dp, 400.dp)) { SampleSearch() }
                    }
                }
                mainClock.advanceTimeBy(100)
                onNodeWithTag("s").performTouchInput { click(Offset(100f, 24f)) }
                onNodeWithTag("s").performTextInput("K")
                mainClock.advanceTimeBy(500)
                assertEquals(1, saying("Kettle"), "open")
                onNodeWithTag("s").performTextInput("z")
                mainClock.advanceTimeBy(64)
                if (reduced) {
                    assertEquals(1, saying("Kettle"), "under reduced motion the rows fade out")
                } else {
                    assertTrue(growth().isNotEmpty(), "the block shrinks back into the line")
                }
                mainClock.advanceTimeBy(500)
                assertEquals(0, saying("Kettle"), "closed (reduced $reduced)")
                assertTrue(growth().isEmpty())
            }
        }
    }

    /**
     * F-text-field-11: at the window's bottom the panel was placed under the bar whatever the room, and the window
     * pushed it up over the bar, its query and the caret, while it grew. It opens above, as the combo field's list,
     * and never covers the bar in any frame.
     */
    @Test
    fun `at the window's bottom the suggestions open above the bar and never cover it`() =
        runSkikoComposeUiTest(Size(400f, 300f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(breathe = false) {
                    Box(Modifier.size(400.dp, 300.dp)) {
                        Box(Modifier.offset(y = 230.dp)) { SampleSearch() }
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("s").performTouchInput { click(Offset(100f, 24f)) }
            mainClock.advanceTimeBy(300)
            val bar = onNodeWithTag("s").fetchSemanticsNode().boundsInRoot
            onNodeWithTag("s").performTextInput("K")
            repeat(30) {
                mainClock.advanceTimeBy(16)
                val rows = onAllNodes(hasText("Ke", substring = true) and !hasSetTextAction(), useUnmergedTree = true)
                val drawn = growth() + rows.fetchSemanticsNodes().map { it.boundsInRoot }
                drawn.filter { it.width > 0f }.forEach { r ->
                    assertTrue(r.bottom <= bar.top + 2f, "frame $it: $r over the bar $bar")
                }
            }
            val kettle = onNode(hasText("Kettle") and !hasSetTextAction(), useUnmergedTree = true).fetchSemanticsNode()
            assertTrue(kettle.boundsInRoot.bottom <= bar.top, "the panel stands above the bar")
        }

    /**
     * After F-text-field-10 the panel closes over `field.morph`: a click back into the bar while it still shrank after
     * the blur reached the closing popup as a press outside it and put the suggestions away, so focusing the bar again
     * showed none. A closing panel takes no dismissal.
     */
    @Test
    fun `focused again while its panel closes, the bar shows its suggestions again`() =
        runSkikoComposeUiTest(Size(400f, 400f), Density(1f)) {
            mainClock.autoAdvance = false
            var focus: androidx.compose.ui.focus.FocusManager? = null
            setContent {
                FieldTheme(breathe = false) {
                    focus = androidx.compose.ui.platform.LocalFocusManager.current
                    Box(Modifier.size(400.dp, 400.dp)) { SampleSearch() }
                }
            }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("s").performTouchInput { click(Offset(100f, 24f)) }
            onNodeWithTag("s").performTextInput("K")
            mainClock.advanceTimeBy(500)
            assertEquals(1, saying("Kettle"), "open")
            focus?.clearFocus()
            mainClock.advanceTimeBy(160)
            assertTrue(growth().isNotEmpty(), "closing")
            onNodeWithTag("s").performTouchInput { click(Offset(100f, 24f)) }
            mainClock.advanceTimeBy(600)
            assertEquals(1, saying("Kettle"), "open again")
        }

    /**
     * A pick closes the panel with the rows it showed: the query it sets changed the suggestions in the frame the panel
     * started to close, and «Kettle» picked from «K» closed as a panel of one row, the other two gone in that frame.
     */
    @Test
    fun `a pick closes the panel with the rows it showed`() =
        runSkikoComposeUiTest(Size(400f, 400f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(
                    breathe = false,
                    reducedMotion = true,
                ) { Box(Modifier.size(400.dp, 400.dp)) { SampleSearch() } }
            }
            mainClock.advanceTimeBy(100)
            onNodeWithTag("s").performTouchInput { click(Offset(100f, 24f)) }
            onNodeWithTag("s").performTextInput("K")
            mainClock.advanceTimeBy(500)
            onNode(hasText("Kettle") and !hasSetTextAction(), useUnmergedTree = true).performTouchInput { click() }
            mainClock.advanceTimeBy(48)
            assertEquals(1, saying("Keyboard Bluetooth"), "the rows fade out as they stood")
            mainClock.advanceTimeBy(500)
            assertEquals(0, saying("Keyboard Bluetooth"), "closed")
        }
}
