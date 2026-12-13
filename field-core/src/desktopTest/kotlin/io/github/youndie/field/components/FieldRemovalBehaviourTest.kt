package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-103, the designer's 23, 42 and 46: an item the app removes fades over `overlay.fade` and its place closes over
 * `field.merge` (a list row, an input chip in a [FieldChipRow]); a list row grows with its content up to three lines;
 * the action plate stands only under a swipe with an action.
 */
@OptIn(ExperimentalTestApi::class)
class FieldRemovalBehaviourTest {
    private val fadeMs = io.github.youndie.field.tokens.FieldTokens.Motion.OVERLAY_FADE_MS
    private val mergeMs = io.github.youndie.field.tokens.FieldTokens.Field.MERGE_MS

    private fun listRows(host: FieldHostState): List<FieldPrim> =
        host.registered.filter { it.k == "n" && it.w == 358.0 }.sortedBy { it.y }

    /**
     * One frame of an app's removal of «Bravo»: how far its row's middle stands from the ground, as a share of where it
     * stood at rest (1 the row, 0 the ground), and where «Charlie» stands.
     */
    private class Frame(
        val ms: Long,
        val bravo: Double,
        val charlie: Double,
        val bravoListed: Int,
    )

    private fun channels(c: Color): List<Float> = listOf(c.red, c.green, c.blue).map { it * 255 }

    private fun appRemoves(reduced: Boolean): List<Frame> {
        val frames = ArrayList<Frame>()
        runSkikoComposeUiTest(Size(390f, 400f), Density(1f)) {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var ground = Color.Unspecified
            val items = mutableStateListOf("Alpha", "Bravo", "Charlie", "Delta")
            setContent {
                // The light theme: a block faded edge and fill each at its alpha shows its edge through as a band
                // darker than both the surface and the ground.
                FieldTheme(FieldMode.Light, reducedMotion = reduced) {
                    ground = FieldTheme.colors.ground
                    FieldHost(Modifier.size(390.dp, 400.dp).background(FieldTheme.colors.ground)) {
                        state = LocalFieldHost.current
                        FieldList(items, { it }, Modifier.offset(16.dp, 20.dp).width(358.dp), onClick = {}) {
                            BasicText(it)
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(64)
            val host = assertNotNull(state)
            assertEquals(listOf(20.0, 76.0, 132.0, 188.0), listRows(host).map { it.y }, "at rest")

            // Bravo's row's middle, clear of its words.
            fun middle(): List<Float> = channels(onRoot().captureToImage().toPixelMap()[300, 104])
            val rest = middle()
            val g = channels(ground)

            // Per channel, the share of the way from the ground to the row at rest; the most of the three.
            fun share(px: List<Float>): Double = px.indices.maxOf { ((px[it] - g[it]) / (rest[it] - g[it])).toDouble() }
            assertTrue(rest.indices.any { abs(rest[it] - g[it]) >= 8 }, "the row stands off the ground: $rest, $g")
            items.remove("Bravo")
            for (t in 1..50) {
                mainClock.advanceTimeBy(16)
                frames +=
                    Frame(
                        t * 16L,
                        share(middle()),
                        onNodeWithText("Charlie")
                            .fetchSemanticsNode()
                            .boundsInRoot.top
                            .toDouble(),
                        onAllNodesWithText("Bravo").fetchSemanticsNodes().size,
                    )
            }
            assertEquals(listOf(20.0, 76.0, 132.0), listRows(host).map { it.y }, "the rest grown together")
        }
        return frames
    }

    @Test
    fun `a row the app removes fades over overlay fade, then its place closes over field merge`() {
        val frames = appRemoves(reduced = false)
        val log = frames.joinToString { "${it.ms}:${"%.2f".format(it.bravo)}/${it.charlie}" }
        assertTrue(frames.all { it.bravoListed == 0 }, "the leaving row is out of the semantics at once: $log")
        val start = frames.first().charlie
        val moved = frames.indexOfFirst { it.charlie != start }
        assertTrue(moved > 0, "the place closes: $log")
        // Fading: the row's middle goes from the row to the ground one way, over frames, never past either; nothing
        // else moves meanwhile.
        val fading = frames.take(moved).map { it.bravo }
        assertTrue(fading.count { it in 0.05..0.95 } >= 6, "it fades over frames: $log")
        assertTrue(fading.all { it in -0.05..1.05 }, "never darker or lighter than the row and the ground: $log")
        assertTrue(fading.zipWithNext().all { (a, b) -> b <= a + 0.02 && a - b <= 0.3 }, "one way, no step: $log")
        val fadedAt = frames.indexOfFirst { it.bravo < 0.02 }
        assertTrue(fadedAt in 0 until moved, "faded out before the place closes: $log")
        assertTrue(abs(frames[fadedAt].ms - fadeMs) <= 48, "faded over overlay.fade: ${frames[fadedAt].ms} ms, $log")
        // Closing: the row under it comes up by the row's height, never down first, one way and over frames.
        val ys = frames.drop(moved - 1).map { it.charlie }
        assertTrue(ys.zipWithNext().all { (a, b) -> b <= a }, "the place only closes, never opens first: $log")
        assertTrue(ys.zipWithNext().all { (a, b) -> a - b <= 12.0 }, "no jump while it closes: $log")
        assertEquals(56.0, start - ys.last(), 0.5, "closed by the row's height: $log")
        val closedAt = frames.indexOfFirst { abs(it.charlie - ys.last()) < 0.01 }
        val closing = frames[closedAt].ms - frames[moved - 1].ms
        assertTrue(abs(closing - mergeMs) <= 48, "closed over field.merge: $closing ms, $log")
    }

    @Test
    fun `under reduced motion a row the app removes is gone at once`() {
        val frames = appRemoves(reduced = true)
        // «Charlie»'s words stood at 148 in its row at 132; in the first frame its row is where «Bravo»'s was.
        val ys = frames.map { it.charlie }
        assertEquals(1, ys.distinct().size, "closed in the first frame: $ys")
        assertTrue(ys.first() < 132, "closed in the first frame: $ys")
    }

    private val two = "Two lines of text for this row, which is long enough to wrap"
    private val five =
        "A long name for a row that the app gives it, which wraps to a second line, to a third line, and on to a " +
            "fourth and a fifth line, all of it a name"

    @Test
    fun `a row grows with its content to three lines, then ends in an ellipsis`() {
        for (density in listOf(1f, 2f)) {
            runSkikoComposeUiTest(Size(390f * density, 600f * density), Density(density)) {
                var state: FieldHostState? = null
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(density)) {
                        FieldTheme {
                            FieldHost(Modifier.size(390.dp, 600.dp)) {
                                state = LocalFieldHost.current
                                Column(Modifier.offset(16.dp, 20.dp).width(358.dp)) {
                                    FieldList(listOf("Short", two, five, "Last"), { it }, onClick = {}) {
                                        BasicText(
                                            it,
                                            style = FieldTheme.typography.body,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    // A dense list: a row of 48 keeps 12 above and below its lines.
                                    FieldList(
                                        listOf("Dense", two),
                                        { it },
                                        Modifier.offset(0.dp, 24.dp),
                                        48.dp,
                                        onClick = {},
                                    ) {
                                        BasicText(
                                            it,
                                            style = FieldTheme.typography.body,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                waitForIdle()
                val host = assertNotNull(state)
                val rows = listRows(host)
                assertEquals(
                    listOf(56.0, 80.0, 104.0, 56.0, 48.0, 72.0),
                    rows.map { it.h },
                    "density $density: one line at 56, two at 80, three and more at 104; dense 48 and 72",
                )
                assertEquals(
                    listOf(20.0, 76.0, 156.0, 260.0),
                    rows.take(4).map { it.y },
                    "density $density: each row stands under the one above, as tall as it grew",
                )
                val layouts = ArrayList<TextLayoutResult>()
                onNodeWithText(five).performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
                    val _ = it(layouts)
                }
                val text = layouts.single()
                assertEquals(3, text.lineCount, "density $density: three lines")
                // Cut after its third line by the row's room, where Skia draws the ellipsis (seen in the frames);
                // Skiko's `isLineEllipsized` does not report an ellipsis set by the height.
                assertTrue(
                    text.didOverflowHeight && text.getLineEnd(2, visibleEnd = true) < five.length,
                    "density $density: the text goes on past its third line, cut there: end " +
                        "${text.getLineEnd(2, true)} of ${five.length}, overflow ${text.didOverflowHeight}",
                )
                // The text is centred in its row: 16 above and below its three lines.
                val top = onNodeWithText(five, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top / density
                assertEquals(156.0 + 16.0, top.toDouble(), 0.5, "density $density: its lines 16 in from the top")
            }
        }
    }

    private fun distance(
        a: Color,
        b: Color,
    ): Float = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue)) * 255

    private fun ComposeUiTest.dragHeld(name: String) {
        val node = onNodeWithText(name)
        node.performTouchInput { down(center) }
        repeat(20) {
            node.performTouchInput { moveBy(Offset(-4f, 0f)) }
            mainClock.advanceTimeBy(16)
        }
        mainClock.advanceTimeBy(64)
    }

    @Test
    fun `a row dragged without an action tears away over bare ground, a swipe to delete over the plate`() {
        // Beside the row's end, where the trash is not: the plate's surface under a swipe to delete, the ground under
        // the card panel's drag (the designer's 46).
        val seen = HashMap<String, Triple<Color, Color, Color>>()
        for (panel in listOf("cards", "list")) {
            runSkikoComposeUiTest(Size(390f, 300f), Density(1f)) {
                mainClock.autoAdvance = false
                val items = mutableStateListOf("Headphones", "Mouse", "Speaker")
                var colors: io.github.youndie.field.theme.FieldColors? = null
                setContent {
                    FieldTheme(FieldMode.Light) {
                        colors = FieldTheme.colors
                        FieldHost(Modifier.size(390.dp, 300.dp).background(FieldTheme.colors.ground)) {
                            val m = Modifier.offset(16.dp, 20.dp).width(358.dp)
                            val text: @androidx.compose.runtime.Composable (String) -> Unit = {
                                BasicText(it, style = FieldTheme.typography.body)
                            }
                            if (panel == "cards") {
                                FieldCardPanel(3, m, rowHeight = 56.dp, onClick = {}) { text(items[it]) }
                            } else {
                                FieldList(items, { it }, m, onDelete = { items.remove(it) }) { text(it) }
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(64)
                dragHeld("Mouse")
                val shot: PixelMap = onRoot().captureToImage().toPixelMap()
                // The dragged row stands 12 under its slot at 76, its middle at 116; the panel ends at 374.
                val c = assertNotNull(colors)
                seen[panel] = Triple(shot[366, 116], c.ground, c.surface)
            }
        }
        val (card, ground, surface) = seen.getValue("cards")
        val list = seen.getValue("list").first
        assertTrue(
            distance(card, ground) < distance(card, surface),
            "the card panel's drag stands on the ground: $card, ground $ground, surface $surface",
        )
        assertTrue(
            distance(list, surface) < distance(list, ground),
            "a swipe to delete stands on the plate: $list, ground $ground, surface $surface",
        )
    }

    /** Where an input chip's label stands, and how much its box differs from the ground, frame by frame. */
    private class ChipFrame(
        val ms: Long,
        val ink: Double,
        val trackpad: Float,
        val mouseListed: Int,
    )

    private fun chipRemoves(reduced: Boolean): Pair<List<ChipFrame>, List<String>> {
        val frames = ArrayList<ChipFrame>()
        val removed = ArrayList<String>()
        runSkikoComposeUiTest(Size(420f, 160f), Density(1f)) {
            mainClock.autoAdvance = false
            val chips = mutableStateListOf("Keyboard", "Mouse", "Trackpad", "Speaker")
            var ground = Color.Unspecified
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    ground = FieldTheme.colors.ground
                    FieldHost(Modifier.size(420.dp, 160.dp).background(FieldTheme.colors.ground)) {
                        FieldChipRow(chips, { it }, Modifier.offset(16.dp, 20.dp).width(380.dp)) { c ->
                            FieldInputChip(c, {
                                removed += c
                                chips.remove(c)
                            })
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(64)
            val mouse: Rect = onNodeWithText("Mouse").fetchSemanticsNode().boundsInRoot
            val mouseX = mouse.left
            val remove = onAllNodesWithContentDescription("Clear")[1].fetchSemanticsNode().boundsInRoot.center

            fun ink(): Double {
                val shot = onRoot().captureToImage().toPixelMap()
                var sum = 0.0
                for (y in mouse.top.toInt() until mouse.bottom.toInt()) {
                    for (x in mouse.left.toInt() until mouse.right.toInt()) sum += distance(shot[x, y], ground)
                }
                return sum
            }
            frames += ChipFrame(0, ink(), onNodeWithText("Trackpad").fetchSemanticsNode().boundsInRoot.left, 1)
            // The real path: the remove clicked.
            onAllNodesWithContentDescription("Clear")[1].performClick()
            for (t in 1..40) {
                mainClock.advanceTimeBy(16)
                // A tap on where its remove was, while it fades, reaches nothing.
                if (t == 4 && !reduced) onRoot().performTouchInput { click(remove) }
                frames +=
                    ChipFrame(
                        t * 16L,
                        ink(),
                        onNodeWithText("Trackpad").fetchSemanticsNode().boundsInRoot.left - mouseX,
                        onAllNodesWithText("Mouse").fetchSemanticsNodes().size,
                    )
            }
            frames[0] = ChipFrame(0, frames[0].ink, frames[0].trackpad - mouseX, 1)
        }
        return frames to removed
    }

    @Test
    fun `an input chip the app removes fades, then its place closes and the chips after it move up`() {
        val (frames, removed) = chipRemoves(reduced = false)
        val log = frames.joinToString { "${it.ms}:${"%.0f".format(it.ink)}/${it.trackpad}" }
        assertEquals(listOf("Mouse"), removed, "removed once; a tap on the fading chip reaches nothing: $log")
        assertTrue(frames.drop(1).all { it.mouseListed == 0 }, "out of the semantics at once: $log")
        val ink0 = frames.first().ink
        assertTrue(ink0 > 100, "the chip's label drawn at rest: $log")
        val start = frames.first().trackpad
        val moved = frames.indexOfFirst { it.trackpad != start }
        assertTrue(moved > 0, "its place closes: $log")
        // From where the press's wave leaves it brightest, to the frame before the place starts closing.
        val peak = frames.take(moved).indices.maxBy { frames[it].ink }
        val fading = frames.subList(peak, moved).map { it.ink / frames[peak].ink }
        assertTrue(fading.count { it in 0.05..0.95 } >= 5, "it fades over frames: $log")
        assertTrue(fading.zipWithNext().all { (a, b) -> b <= a + 0.02 && a - b <= 0.35 }, "one way, no step: $log")
        assertTrue(fading.last() < 0.02, "gone before its place closes: $log")
        assertTrue(abs(frames[moved - 1].ms - fadeMs) <= 48, "faded over overlay.fade: $log")
        val xs = frames.drop(moved - 1).map { it.trackpad }
        assertTrue(xs.zipWithNext().all { (a, b) -> b <= a }, "the next chip only moves up: $log")
        val travel = xs.first() - xs.last()
        assertTrue(xs.zipWithNext().all { (a, b) -> a - b <= travel * 0.25 }, "no jump: $log")
        assertTrue(xs.count { abs(it - xs.last()) > 0.5 } >= 9, "closing over frames: $log")
        assertEquals(0f, xs.last(), 1f, "the next chip ends where the removed one began: $log")
    }

    @Test
    fun `under reduced motion an input chip the app removes is gone at once`() {
        val (frames, removed) = chipRemoves(reduced = true)
        assertEquals(listOf("Mouse"), removed)
        assertEquals(0f, frames[1].trackpad, 1f, "the next chip in its place in the first frame")
    }
}
