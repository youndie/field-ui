package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-20: the capsule collapses into the circle; the menu opens, acts and closes by pointer and keyboard. */
@OptIn(ExperimentalTestApi::class)
class FieldFabMenuBehaviourTest {
    private fun widths(reduced: Boolean): List<Double> {
        val out = ArrayList<Double>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var expanded by mutableStateOf(true)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldExtendedFab("Create", FieldIcons.Add, {}, expanded = expanded)
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)

            fun w() = host.registered.single { it.k == "a" }.w
            out += w()
            expanded = false
            for (t in listOf(16L, 124L, 300L)) {
                mainClock.advanceTimeBy(t)
                out += w()
            }
        }
        return out
    }

    @Test
    fun `the capsule collapses into the circle over field morph, at once under reduced motion`() {
        val (full, _, mid, end) = widths(reduced = false)
        assertTrue(full > 100, "as wide as its label: $full")
        assertEquals(56.0, end, 0.5)
        assertTrue(mid in 60.0..full - 4, "mid-way at 140 ms: $mid")
        assertEquals(56.0, widths(reduced = true)[2], 0.5)
    }

    @Test
    fun `the extended FAB is clicked, is a light source and is 56 tall`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            var clicks = 0
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldExtendedFab("Create", FieldIcons.Add, { clicks++ }, Modifier.testTag("x"))
                    }
                }
            }
            onNodeWithTag("x").performClick()
            assertEquals(1, clicks)
            onNodeWithTag("x").assertHeightIsEqualTo(56.dp)
            assertEquals(1.0, assertNotNull(state).registered.single { it.k == "a" }.e)
        }

    @Test
    fun `the menu opens, an action acts and closes it, and Escape closes it`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            var open by mutableStateOf(false)
            var noted = 0
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldFabMenu(
                            open,
                            { open = it },
                            listOf(
                                FieldFabMenuItem("Note", FieldIcons.Edit) { noted++ },
                                FieldFabMenuItem("A much longer reminder", FieldIcons.Notifications) {},
                            ),
                            contentDescription = "Actions",
                        )
                    }
                }
            }
            onNodeWithText("Note").assertDoesNotExist()
            onNodeWithContentDescription("Actions").performClick()
            assertEquals(true, open)
            waitForIdle()
            val host = assertNotNull(state)
            val fab = host.registered.single { it.w == 56.0 && it.h == 56.0 }
            assertEquals("n", fab.k)
            assertEquals(1.0, fab.s, "open, the FAB is the selected block")
            val capsules = host.registered.filter { it.h == 48.0 }
            assertEquals(1, capsules.map { it.w }.distinct().size, "every action as wide as the widest")
            assertTrue(
                capsules[0].w in 169.0..300.0,
                "the widest grows past 168, to its content, not the screen: ${capsules[0].w}",
            )
            onNodeWithText("Note").performClick()
            assertEquals(1, noted)
            assertEquals(false, open)
            open = true
            waitForIdle()
            onNodeWithContentDescription("Close").performKeyInput { pressKey(Key.Escape) }
            assertEquals(false, open)
        }

    /**
     * B-89 F-fab-01: the menu's FAB turns from the accent to `accent.fill`, and back, over the frames its actions
     * fade in, never in one: the fill left of the icon, read every frame, moves by at most a quarter of the way.
     */
    @Test
    fun `the menu's FAB turns with its actions, not in one frame`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var open by mutableStateOf(false)
            var accent = Color.Unspecified
            var fill = Color.Unspecified
            setContent {
                FieldTheme {
                    accent = FieldTheme.colors.accent
                    fill = FieldTheme.colors.accentFill
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        FieldFabMenu(
                            open,
                            { open = it },
                            listOf(FieldFabMenuItem("Note", FieldIcons.Edit) {}),
                            contentDescription = "Actions",
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(400)

            // How far the fill stands from the accent toward `accent.fill`, 0 to 1, by its red, green and blue.
            fun turned(): Float {
                val node = onNode(hasStateDescription("Collapsed") or hasStateDescription("Expanded"))
                val px = node.captureToImage().toPixelMap()[8, 28]
                val total = abs(fill.red - accent.red) + abs(fill.green - accent.green) + abs(fill.blue - accent.blue)
                return (abs(px.red - accent.red) + abs(px.green - accent.green) + abs(px.blue - accent.blue)) / total
            }

            // The icons' ink: pixels of the icon's 24 dp square standing off the fill beside it by more than 48.
            fun ink(): Int {
                val map =
                    onNode(
                        hasStateDescription("Collapsed") or hasStateDescription("Expanded"),
                    ).captureToImage().toPixelMap()
                val f = map[8, 28]
                var n = 0
                for (x in 16 until 40) {
                    for (y in 16 until 40) {
                        val p = map[x, y]
                        if (maxOf(abs(p.red - f.red), abs(p.green - f.green), abs(p.blue - f.blue)) * 255 > 48) n++
                    }
                }
                return n
            }
            val plus = ink()
            for (target in listOf(true, false)) {
                val seen = mutableListOf(turned())
                var halfway = 0
                open = target
                repeat(30) {
                    mainClock.advanceTimeBy(16)
                    seen += turned()
                    if (abs(seen.last() - 0.5f) < abs(seen[halfway] - 0.5f)) halfway = seen.size - 1
                    // Half-way the plus, turned by an eighth, lies on the close icon: one icon, not a star of both.
                    if (seen.size - 1 == halfway) {
                        val n = ink()
                        assertTrue(
                            n < plus * 1.4f,
                            "open = $target, half-way the icons draw $n px against the plus's $plus",
                        )
                    }
                }
                val (from, to) = if (target) 0f to 1f else 1f to 0f
                assertEquals(from, seen.first(), 0.05f, "open = ${!target} at rest: $seen")
                assertEquals(to, seen.last(), 0.05f, "open = $target at rest: $seen")
                val step = seen.zipWithNext { a, b -> abs(b - a) }.max()
                assertTrue(step < 0.25f, "open = $target, the largest step in one frame is $step: $seen")
                assertTrue(seen.count { it in 0.1f..0.9f } >= 6, "open = $target, frames on the way: $seen")
            }
        }

    /**
     * B-89 F-fab-02: the capsule clips its label, so the label is gone before the shrinking edge reaches its end. At
     * every expansion whose edge cuts through the label, no ink of it stands inside the capsule; whole, it does.
     */
    @Test
    fun `the extended FAB's label is gone before its edge cuts it`() {
        for (d in listOf(1f, 2f)) {
            runComposeUiTest {
                mainClock.autoAdvance = false
                var e by mutableStateOf(1f)
                var accent = Color.Unspecified
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(d)) {
                        FieldTheme {
                            accent = FieldTheme.colors.accent
                            Box(Modifier.size(300.dp, 100.dp)) {
                                ExtendedFab("Create a note", FieldIcons.Add, {}, Modifier.testTag("x"), e, true, null)
                            }
                        }
                    }
                }
                mainClock.advanceTimeBy(32)

                // The label's ink between its start, 48 dp in, and [right]: pixels on its middle rows that stand off
                // the accent by more than 24 in a channel.
                fun ink(right: Int): Int {
                    val map = onNodeWithTag("x").captureToImage().toPixelMap()
                    var n = 0
                    for (x in (48 * d).toInt() until right) {
                        for (y in (map.height / 2 - (4 * d).toInt())..(map.height / 2 + (4 * d).toInt())) {
                            val p = map[x, y]
                            val off =
                                maxOf(
                                    abs(p.red - accent.red),
                                    abs(p.green - accent.green),
                                    abs(p.blue - accent.blue),
                                )
                            if (off * 255 > 24) n++
                        }
                    }
                    return n
                }
                val full = onNodeWithTag("x").fetchSemanticsNode().size.width
                val labelEnd = full - (16 * d).toInt()
                assertTrue(ink(labelEnd) > 50, "whole, the label is drawn (density $d)")
                var cut = 0
                for (i in 100 downTo 30) {
                    e = i / 100f
                    mainClock.advanceTimeBy(16)
                    val w = onNodeWithTag("x").fetchSemanticsNode().size.width
                    if (labelEnd <= w - 1) continue
                    cut++
                    // Inside the capsule, clear of its rounded end.
                    val n = ink(w - (3 * d).toInt())
                    assertEquals(0, n, "density $d, expansion $e: the edge at $w px cuts the label ending at $labelEnd")
                }
                assertTrue(cut > 10, "the sweep reached the expansions that cut the label: $cut")
            }
        }
    }

    /**
     * B-89 F-fab-03: a key that closes the menu from an action — Escape, or Enter on it — hands focus back to the
     * menu's FAB, instead of leaving it on an action that stops answering; a mouse's click on an action does not.
     */
    @Test
    fun `a key that closes the menu from an action hands focus back to its FAB`() =
        runComposeUiTest {
            var open by mutableStateOf(true)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        FieldFabMenu(
                            open,
                            { open = it },
                            listOf(FieldFabMenuItem("Note", FieldIcons.Edit) {}),
                            contentDescription = "Actions",
                        )
                    }
                }
            }
            for (key in listOf(Key.Escape, Key.Enter)) {
                open = true
                waitForIdle()
                onNodeWithText("Note").performSemanticsAction(SemanticsActions.RequestFocus)
                onNodeWithText("Note").assertIsFocused()
                onNodeWithText("Note").performKeyInput { pressKey(key) }
                waitForIdle()
                assertEquals(false, open, "$key closes the menu")
                onNodeWithContentDescription("Actions").assertIsFocused()
            }
            open = true
            waitForIdle()
            onNodeWithText("Note").performMouseInput { click(center) }
            waitForIdle()
            assertEquals(false, open)
            onNodeWithContentDescription("Actions").assertIsNotFocused()
        }

    /**
     * B-107, the designer's 39 (B-89 F-fab-04): the menu's FAB stands where it stood closed, wherever the menu is
     * placed, and its actions open towards the room round it — below a FAB nearer the top, from the start edge of one
     * nearer the start.
     */
    @Test
    fun `the FAB stands still when the menu opens, and its actions open towards the free space`() {
        val corners =
            listOf(
                Alignment.TopStart to Pair(false, false),
                Alignment.TopEnd to Pair(false, true),
                Alignment.BottomStart to Pair(true, false),
                Alignment.BottomEnd to Pair(true, true),
            )
        for ((corner, way) in corners) {
            val (above, fromEnd) = way
            runComposeUiTest {
                var open by mutableStateOf(false)
                setContent {
                    FieldTheme {
                        FieldHost(Modifier.size(420.dp, 360.dp)) {
                            Box(Modifier.size(420.dp, 360.dp).padding(16.dp)) {
                                FieldFabMenu(
                                    open,
                                    { open = it },
                                    listOf(
                                        FieldFabMenuItem("Note", FieldIcons.Edit) {},
                                        FieldFabMenuItem("Search", FieldIcons.Search) {},
                                    ),
                                    Modifier.align(corner),
                                    contentDescription = "Actions",
                                )
                            }
                        }
                    }
                }
                val closed = onNodeWithContentDescription("Actions").fetchSemanticsNode().boundsInRoot
                open = true
                waitForIdle()
                val fab = onNodeWithContentDescription("Close").fetchSemanticsNode().boundsInRoot
                assertEquals(closed, fab, "$corner: the FAB does not move when the menu opens")
                val first = onNodeWithText("Note").fetchSemanticsNode().boundsInRoot
                val last = onNodeWithText("Search").fetchSemanticsNode().boundsInRoot
                assertTrue(first.top < last.top, "$corner: the actions keep their order down the page")
                if (above) {
                    assertEquals(fab.top - 8f, last.bottom, "$corner: the actions stand 8 dp above the FAB")
                } else {
                    assertEquals(fab.bottom + 8f, first.top, "$corner: the actions stand 8 dp below the FAB")
                }
                if (fromEnd) {
                    assertEquals(fab.right, first.right, "$corner: the actions end at the FAB's end")
                } else {
                    assertEquals(fab.left, first.left, "$corner: the actions start at the FAB's start")
                }
            }
        }
    }

    /**
     * B-107: the actions stand past the menu's bounds and still take a pointer, and a finger's press on one shows at
     * once, not after the tap timeout a press inside a scroll waits (B-93): the menu is not a scroll.
     */
    @Test
    fun `an action past the menu's bounds takes a finger, its press shown at once`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var noted = 0
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(420.dp, 360.dp)) {
                        state = LocalFieldHost.current
                        Box(Modifier.size(420.dp, 360.dp).padding(16.dp)) {
                            FieldFabMenu(
                                true,
                                {},
                                listOf(FieldFabMenuItem("Note", FieldIcons.Edit) { noted++ }),
                                Modifier.align(Alignment.BottomEnd),
                            )
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(500)
            val host = assertNotNull(state)
            onNodeWithText("Note").performTouchInput { down(center) }
            mainClock.advanceTimeBy(48)
            val capsule = host.registered.single { it.h == 48.0 }
            assertTrue((capsule.p ?: 0.0) > 0.0, "48 ms after the finger, the press shows: p = ${capsule.p}")
            onNodeWithText("Note").performTouchInput { up() }
            mainClock.advanceTimeBy(100)
            assertEquals(1, noted, "the action took the finger's tap")
        }
}
