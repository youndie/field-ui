package io.github.youndie.field.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.sample.screens.DesktopListScreen
import io.github.youndie.field.sample.screens.ListScreen
import io.github.youndie.field.sample.screens.MORPH_MS
import io.github.youndie.field.sample.screens.OPEN_DEVICE_TAG
import io.github.youndie.field.sample.screens.REDUCED_MORPH_MS
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.awt.image.BufferedImage
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-109, the designer's 26: opening a device on the list screens — its row parts from its panel over `field.split`,
 * then grows into the open card over `field.morph`, while the open one shrinks into its row and joins its panel.
 */
@OptIn(ExperimentalTestApi::class)
class DeviceOpeningTest {
    private val phone = listOf("Headphones", "Keyboard", "Living-room speaker", "Watch", "TV")
    private val desktop =
        listOf("Headphones", "Mouse", "Keyboard", "Living-room speaker", "Watch", "TV", "Printer", "Gamepad")

    /** A list screen as the sample hosts it, the clock held, the light still. */
    private fun screen(
        desk: Boolean,
        mode: FieldMode = FieldMode.Dark,
        reduced: Boolean = false,
        check: SkikoComposeUiTest.() -> Unit,
    ) {
        val (w, h) = if (desk) 1280 to 800 else 390 to 844
        runSkikoComposeUiTest(Size(w.toFloat(), h.toFloat()), Density(1f)) {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme(mode, breathe = false, reducedMotion = reduced) {
                    FieldHost(Modifier.fillMaxSize().background(FieldTheme.colors.ground).testTag("root")) {
                        Box(Modifier.size(w.dp, h.dp)) { if (desk) DesktopListScreen() else ListScreen() }
                    }
                }
            }
            mainClock.advanceTimeBy(600)
            check()
        }
    }

    private fun SkikoComposeUiTest.card(): Rect = onNodeWithTag(OPEN_DEVICE_TAG).fetchSemanticsNode().boundsInRoot

    /** Whether the open card shows [name]: its own words or, at a row's size, the row's. */
    private fun SkikoComposeUiTest.cardShows(name: String): Boolean =
        onAllNodes(hasText(name) and hasAnyAncestor(hasTestTag(OPEN_DEVICE_TAG)), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .isNotEmpty()

    /** The top of [name]'s word in its panel's row, not in the card. */
    private fun SkikoComposeUiTest.rowTop(name: String): Float {
        val inCard = card()
        return onAllNodesWithText(name, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { it.boundsInRoot }
            .first {
                !(it.top >= inCard.top - 0.5f && it.bottom <= inCard.bottom + 0.5f && it.left >= inCard.left - 0.5f)
            }.top
    }

    private fun SkikoComposeUiTest.tap(
        desk: Boolean,
        name: String,
    ) {
        val at = onAllNodesWithText(name, useUnmergedTree = true).fetchSemanticsNodes()[0].boundsInRoot.center
        if (desk) {
            onNodeWithTag("root").performMouseInput { click(at) }
        } else {
            onNodeWithTag("root").performTouchInput { click(at) }
        }
    }

    private fun SkikoComposeUiTest.shot(): BufferedImage = onNodeWithTag("root").captureToImage().toAwtImage()

    /** Pixels whose channels are more than 16 apart, the parity's measure. */
    private fun apart(
        a: BufferedImage,
        b: BufferedImage,
    ): Int {
        var n = 0
        for (y in 0 until a.height) {
            for (x in 0 until a.width) {
                val p = a.getRGB(x, y)
                val q = b.getRGB(x, y)
                val m =
                    maxOf(
                        abs((p shr 16 and 255) - (q shr 16 and 255)),
                        abs((p shr 8 and 255) - (q shr 8 and 255)),
                        abs((p and 255) - (q and 255)),
                    )
                if (m > 16) n++
            }
        }
        return n
    }

    private class Frame(
        val ms: Long,
        val card: Rect,
        val shows: String?,
    )

    /** Taps [name] and records 16 ms frames for [frames] frames: the card, and which device it shows. */
    private fun SkikoComposeUiTest.frames(
        desk: Boolean,
        from: String,
        name: String,
        frames: Int = 44,
        each: (Int) -> Unit = {},
    ): List<Frame> {
        val start = mainClock.currentTime
        tap(desk, name)
        return List(frames) { i ->
            mainClock.advanceTimeBy(16)
            each(i)
            Frame(
                mainClock.currentTime - start,
                card(),
                when {
                    cardShows(name) -> name
                    cardShows(from) -> from
                    else -> null
                },
            )
        }
    }

    @Test
    fun `the phone's row parts from its panel, then grows into the card, as the open one shrinks and joins`() =
        screen(desk = false) {
            val rest = card()
            assertEquals(168f, rest.height, 0.5f, "Keyboard's card: its name, two details and the actions")
            assertEquals(56f, rowTop("Watch") - rowTop("Living-room speaker"), 0.5f, "Watch in its panel at rest")
            val gaps = mutableListOf<Float>()
            val joins = mutableListOf<Float>()
            val f =
                frames(false, "Keyboard", "Watch") {
                    gaps += if (cardShows("Watch")) 0f else rowTop("Watch") - rowTop("Living-room speaker")
                    joins += if (cardShows("Keyboard")) 0f else rowTop("Keyboard") - rowTop("Headphones")
                }
            println("gaps $gaps")
            println("joins $joins")
            println("cards ${f.map { it.card.top to it.card.height }}")
            val k = f.indexOfFirst { it.shows == "Watch" }
            assertTrue(k > 0, "the card shows Watch at last")
            // The first half: the open card shrinks into its row over `field.morph` while Watch parts.
            // Timed from the first frame the card moved: the tap's own events take the clock some way first.
            val moved = f.indexOfFirst { abs(it.card.height - rest.height) > 0.5f }
            val half = f[k].ms - f[moved].ms
            assertTrue(
                half in 240L..300L,
                "the card turns to Watch once Keyboard's has shrunk: $half ms after it began",
            )
            assertTrue(f.take(k).all { it.shows == "Keyboard" }, "until then it is Keyboard's")
            val shrink = listOf(rest.height) + f.take(k).map { it.card.height }
            assertTrue(shrink.zipWithNext().all { (a, b) -> b <= a + 0.5f }, "Keyboard's card only shrinks: $shrink")
            assertEquals(56f, f[k - 1].card.height, 1.5f, "into its row's 56")
            assertTrue(
                gaps[moved + 7] in 57f..67f,
                "112 ms in Watch is parting: ${gaps[moved + 7]} dp under the speaker",
            )
            assertEquals(68f, gaps[k - 1], 0.5f, "parted by card.gap before it grows: ${gaps.take(k)}")
            // The second half: the card grows from Watch's row, where it stood, into Watch's card.
            assertEquals(56f, f[k].card.height, 1.5f, "the card starts at the row's 56")
            val grow = f.drop(k).map { it.card.height }
            assertTrue(grow.zipWithNext().all { (a, b) -> b >= a - 0.5f }, "Watch's card only grows: $grow")
            assertEquals(120f, grow.last(), 0.5f, "to its rest: its name and the actions")
            val steps = (shrink + grow).zipWithNext { a, b -> abs(b - a) }
            assertTrue(steps.max() < 12f, "no frame changes the card's height by 12 dp or more: $steps")
            assertEquals(56f, rowTop("Keyboard") - rowTop("Headphones"), 0.5f, "Keyboard has joined its panel")
        }

    @Test
    fun `the desktop's detail panel shrinks into the open row and grows from the tapped one`() =
        screen(desk = true) {
            val detail = card()
            assertEquals(Rect(580f, 184f, 1232f, 656f), detail)
            val keyboardRow = rowTop("Keyboard") - 16f
            val f = frames(true, "Keyboard", "Watch")
            val k = f.indexOfFirst { it.shows == "Watch" }
            val moved = f.indexOfFirst { it.card != detail }
            val half = f[k].ms - f[moved].ms
            assertTrue(half in 240L..300L, "the detail panel turns to Watch $half ms after it began to shrink")
            val end = f[k - 1].card
            assertEquals(Rect(128f, keyboardRow, 548f, keyboardRow + 56f), end, "shrunk into Keyboard's row")
            val start = f[k].card
            assertEquals(420f to 56f, start.width to start.height, "it grows from a row")
            assertEquals(128f, start.left, 0.5f)
            // Watch parted under Living-room speaker: four rows of 56 and two gaps below Keyboard's.
            assertEquals(keyboardRow + 56 + 12 + 56 + 12, start.top, 1f, "from Watch's row, where it parted")
            assertEquals(detail, f.last().card, "and back at its place")
            val tops = f.map { it.card.top }
            val steps =
                tops.take(k).zipWithNext { a, b -> abs(b - a) } + tops.drop(k).zipWithNext { a, b -> abs(b - a) }
            assertTrue(steps.max() < 30f, "within each half no frame moves it by 30 dp or more: $steps")
        }

    /**
     * Where the screen is laid out around the new device, each part stands where it stood: the frames on either side
     * differ only by the card's and the row's edge anti-aliasing. A row parting at the list's top or bottom leaves its
     * outer gap out, so the list does not jump by it.
     */
    @Test
    fun `the layout around the new device takes over without a jump`() {
        val cases =
            listOf(
                Triple(false, "Keyboard", "Watch"),
                Triple(false, "Keyboard", "Headphones"),
                Triple(false, "Keyboard", "TV"),
                Triple(true, "Keyboard", "Watch"),
                Triple(true, "Keyboard", "Headphones"),
                Triple(true, "Keyboard", "Gamepad"),
            )
        for (mode in listOf(FieldMode.Dark, FieldMode.Light)) {
            for ((desk, from, to) in cases) {
                screen(desk, mode) {
                    val shots = mutableListOf<BufferedImage>()
                    val f = frames(desk, from, to) { shots += shot() }
                    val k = f.indexOfFirst { it.shows == to }
                    val jump = apart(shots[k - 1], shots[k])
                    val case = "${if (desk) "desktop" else "phone"} $from to $to, $mode"
                    println("swap $case: $jump px")
                    assertTrue(jump <= 150, "$case: $jump px change where the layout takes over")
                }
            }
        }
    }

    @Test
    fun `under reduced motion the device opens at once and its words fade in`() {
        for (desk in listOf(false, true)) {
            screen(desk, reduced = true) {
                val names = if (desk) desktop else phone
                tap(desk, "Watch")
                mainClock.advanceTimeBy(16)
                assertTrue(cardShows("Watch"), "desktop $desk: the card is Watch's in the next frame")
                val first = shot()
                mainClock.advanceTimeBy(16)
                assertEquals(56f, rowTop("Keyboard") - rowTop(names[names.indexOf("Keyboard") - 1]), 0.5f)
                val card = card()
                if (desk) {
                    assertEquals(Rect(580f, 184f, 1232f, 656f), card, "the detail panel stands at its place")
                } else {
                    assertEquals(120f, card.height, 0.5f, "the card stands at its height")
                }
                mainClock.advanceTimeBy(300)
                val last = shot()
                assertTrue(apart(first, last) > 200, "desktop $desk: its words were still fading in")
            }
        }
    }

    @Test
    fun `a tap during a change waits for it, and the last tap is the one opened`() =
        screen(desk = false) {
            tap(false, "Watch")
            mainClock.advanceTimeBy(96)
            tap(false, "Headphones")
            mainClock.advanceTimeBy(32)
            tap(false, "TV")
            mainClock.advanceTimeBy(640)
            assertTrue(cardShows("Watch"), "the first change ends on Watch")
            mainClock.advanceTimeBy(1_000)
            assertTrue(cardShows("TV"), "then the last tap's device opens")
            assertEquals(120f, card().height, 0.5f)
        }

    /** The kit keeps its tokens to itself: the sample's numbers are held to the design's tokens.json here. */
    @Test
    fun `the opening's durations are the design's tokens`() {
        val tokens = Json.parseToJsonElement(File("../reference/design-system/tokens.json").readText()).jsonObject
        assertEquals(tokens["field"]!!.jsonObject["field.morph"]!!.jsonPrimitive.int, MORPH_MS, "field.morph")
        val reduced = tokens["reducedMotion"]!!.jsonObject["morph"]!!.jsonPrimitive.content
        assertEquals("cross-fade, $REDUCED_MORPH_MS ms", reduced, "reducedMotion.morph")
    }
}
