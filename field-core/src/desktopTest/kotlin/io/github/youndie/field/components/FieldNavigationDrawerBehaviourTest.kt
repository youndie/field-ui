package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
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

/** B-36: items are tabs the pointer and the keyboard select, the bar travels, the modal is let go by scrim and Escape. */
@OptIn(ExperimentalTestApi::class)
class FieldNavigationDrawerBehaviourTest {
    private val items =
        listOf(
            FieldNavItem("Home", FieldIcons.Home),
            FieldNavItem("Search", FieldIcons.Search),
            FieldNavItem("Settings", FieldIcons.Tune),
        )

    @Test
    fun `a click and Enter select, the bar travels to the selected item, a disabled one does not act`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldNavigationDrawer(items, selected, { selected = it }, title = "Sections", enabled = {
                            it !=
                                2
                        })
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)

            fun bar() = host.registered.single { it.k == "a" && it.e == 1.0 }
            assertEquals(44.0 + 4, bar().y, 0.5)
            onNodeWithText("Search").performClick()
            mainClock.advanceTimeBy(140)
            assertEquals(1, selected)
            assertTrue(bar().y in 50.0..98.0, "travelling: ${bar().y}")
            mainClock.advanceTimeBy(300)
            assertEquals(44.0 + 52 + 4, bar().y, 0.5)
            val tabs = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            tabs[1].assertIsSelected()
            tabs[2].assertIsNotEnabled()
            tabs[0].requestFocus()
            tabs[0].performKeyInput { pressKey(Key.Enter) }
            mainClock.advanceTimeBy(32)
            assertEquals(0, selected)
        }

    @Test
    fun `the modal is 300 wide on a phone, 260 at least, and a tap on the scrim, Escape and a pick let it go`() =
        runComposeUiTest {
            var w by mutableStateOf(390)
            var dismissed = 0
            val picked = mutableListOf<Int>()
            setContent {
                FieldTheme {
                    Box(Modifier.size(w.dp, 600.dp).testTag("screen")) {
                        FieldModalNavigationDrawer(
                            true,
                            { dismissed++ },
                            items,
                            0,
                            { picked += it },
                            title = "Sections",
                        )
                    }
                }
            }
            val drawer = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))[0]
            drawer.assertWidthIsEqualTo(300.dp)
            onNodeWithTag("screen").performTouchInput { click(Offset(360f, 300f)) }
            assertEquals(1, dismissed)
            onNodeWithText("Search").performClick()
            assertEquals(listOf(1), picked, "the pick reaches the app")
            assertEquals(2, dismissed, "and lets the modal go (B-70)")
            onRoot().performKeyInput { pressKey(Key.Escape) }
            assertEquals(3, dismissed)
            w = 330
            drawer.assertWidthIsEqualTo(270.dp)
            w = 300
            drawer.assertWidthIsEqualTo(260.dp)
            // B-89 F-nav-drawer-07: on a screen narrower than 260 it takes the screen's width, not more.
            w = 240
            drawer.assertWidthIsEqualTo(240.dp)
        }

    @Test
    fun `Up and Down move the focus between enabled items, wrapping, and select nothing`() =
        runComposeUiTest {
            var selected by mutableIntStateOf(1)
            val four = items + FieldNavItem("Help", FieldIcons.Person)
            setContent {
                FieldTheme {
                    FieldNavigationDrawer(four, selected, { selected = it }, enabled = { it != 2 })
                }
            }
            val tabs = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            tabs[0].requestFocus()
            // B-89 F-nav-drawer-08 (from F-nav-bar-rail-06): the arrows walk the items, past the disabled one, round.
            tabs[0].performKeyInput { pressKey(Key.DirectionDown) }
            tabs[1].assertIsFocused()
            tabs[1].performKeyInput { pressKey(Key.DirectionDown) }
            tabs[3].assertIsFocused()
            tabs[3].performKeyInput { pressKey(Key.DirectionDown) }
            tabs[0].assertIsFocused()
            tabs[0].performKeyInput { pressKey(Key.DirectionUp) }
            tabs[3].assertIsFocused()
            tabs[3].performKeyInput { pressKey(Key.DirectionUp) }
            tabs[1].assertIsFocused()
            assertEquals(1, selected, "the arrows select nothing")
            tabs[3].requestFocus()
            tabs[3].performKeyInput { pressKey(Key.Enter) }
            assertEquals(3, selected, "Enter selects")
        }

    @Test
    fun `a label too long for the drawer ends in an ellipsis 16 dp before its end`() =
        runComposeUiTest {
            val long = "Notifications from every device you have ever paired"
            setContent {
                FieldTheme {
                    FieldNavigationDrawer(listOf(items[0], FieldNavItem(long, FieldIcons.Notifications)), 0, {})
                }
            }
            val d = density.density
            val label = onNodeWithText(long, useUnmergedTree = true)
            val layouts = mutableListOf<TextLayoutResult>()
            label
                .fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult]
                .action
                ?.invoke(layouts)
            // B-89 F-nav-drawer-05: one line, ending in an ellipsis rather than at a word with nothing to say so.
            val layout = layouts.single()
            assertEquals(1, layout.lineCount)
            // Skiko's layout does not say which line it ellipsized; the overflow it was given and the overflow it met do.
            assertEquals(TextOverflow.Ellipsis, layout.layoutInput.overflow)
            assertTrue(layout.hasVisualOverflow, "the label is longer than its line")
            val bounds = label.fetchSemanticsNode().boundsInRoot
            assertTrue(bounds.right <= (300 - 16) * d + 0.5f, "$bounds ends 16 dp before the drawer's end")
        }

    @Test
    fun `a pressed item's block fades in and out with its press`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        FieldNavigationDrawer(items, 0, {})
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)

            // The press block of «Search», 4 dp in: 292 × 48 at the item's place, 44 + 52 down.
            fun alpha() =
                host.registered
                    .singleOrNull { abs(it.w - 292) < 1 && abs(it.h - 48) < 1 && abs(it.y - 96) < 1 }
                    ?.al ?: 0.0
            assertEquals(0.0, alpha(), "at rest no block")
            onNodeWithText("Search").performTouchInput { down(center) }
            // B-89 F-nav-drawer-06: the block comes in over the press's 70 ms, not whole in the first frame…
            val seen =
                (1..6).map {
                    mainClock.advanceTimeBy(16)
                    alpha()
                }
            assertTrue(seen.any { it > 0.05 && it < 0.95 }, "coming in: $seen")
            mainClock.advanceTimeBy(100)
            assertEquals(1.0, alpha(), 0.001)
            onNodeWithText("Search").performTouchInput { up() }
            // …and goes over it, not in the frame the finger lifts.
            val going =
                (1..6).map {
                    mainClock.advanceTimeBy(16)
                    alpha()
                }
            assertTrue(going.any { it > 0.05 && it < 0.95 }, "going: $going")
            mainClock.advanceTimeBy(100)
            assertEquals(0.0, alpha(), 0.001)
        }

    @Test
    fun `items taller than the drawer's room scroll inside it, by a finger and by the focus`() =
        runComposeUiTest {
            val many = (1..16).map { FieldNavItem("Section $it", FieldIcons.Home) }
            setContent {
                FieldTheme {
                    Box(Modifier.size(390.dp, 500.dp)) {
                        FieldModalNavigationDrawer(true, {}, many, 0, {}, title = "Sections")
                    }
                }
            }
            // B-89 F-nav-drawer-04: sixteen items need 888 dp; in a screen of 500 the last is out of reach at first…
            onNodeWithText("Section 16").assertIsNotDisplayed()
            onNodeWithText("Section 5").performTouchInput { swipeUp(startY = centerY, endY = centerY - 400f) }
            waitForIdle()
            onNodeWithText("Section 16").assertIsDisplayed()
            // …and the focus brings an item into view: Up from the first goes round to the last, scrolled to.
            onNodeWithText("Section 16").performTouchInput { swipeDown(startY = centerY, endY = centerY + 480f) }
            waitForIdle()
            onNodeWithText("Section 16").assertIsNotDisplayed()
            onNodeWithText("Section 1").requestFocus()
            onNodeWithText("Section 1").performKeyInput { pressKey(Key.DirectionUp) }
            waitForIdle()
            onNodeWithText("Section 16").assertIsFocused()
            onNodeWithText("Section 16").assertIsDisplayed()
        }

    @Test
    fun `the modal takes the focus, keeps it, lets Escape close it, and gives it back to the opener as it goes`() =
        runComposeUiTest {
            var open by mutableStateOf(false)
            setContent {
                FieldTheme {
                    val opener = remember { FocusRequester() }
                    Box(Modifier.size(390.dp, 600.dp)) {
                        Column(Modifier.padding(top = 300.dp)) {
                            FieldButton("Open", { open = true }, Modifier.focusRequester(opener).testTag("opener"))
                            FieldButton("Behind", {}, Modifier.testTag("behind"))
                        }
                        FieldModalNavigationDrawer(open, { open = false }, items, 0, {}, returnFocus = opener)
                    }
                }
            }
            onNodeWithTag("opener").performClick()
            waitForIdle()
            // B-89 F-nav-drawer-01: opened by a pointer, the focus is the drawer's, not left on the opener…
            onNodeWithTag("opener").assertIsNotFocused()
            assertEquals(1, onAllNodes(isFocused()).fetchSemanticsNodes().size, "one node holds the focus")
            // …Tab walks the drawer and never the page under the scrim…
            repeat(6) {
                onRoot().performKeyInput { pressKey(Key.Tab) }
                onNodeWithTag("opener").assertIsNotFocused()
                onNodeWithTag("behind").assertIsNotFocused()
            }
            onNodeWithText("Settings").assertIsFocused()
            // …Escape is heard, and 64 ms into the 280 ms slide the drawer still stands and the focus is back.
            mainClock.autoAdvance = false
            onRoot().performKeyInput { pressKey(Key.Escape) }
            mainClock.advanceTimeBy(64)
            assertTrue(!open, "Escape let it go")
            val home = onNodeWithText("Home").fetchSemanticsNode().boundsInRoot
            assertTrue(home.right > 200 * density.density, "$home still on the screen")
            onNodeWithTag("opener").assertIsFocused()
            mainClock.advanceTimeBy(400)
            onNodeWithText("Home").assertDoesNotExist()
            onNodeWithTag("opener").assertIsFocused()
        }

    @Test
    fun `a leaving modal's items answer no tap and no key`() =
        runComposeUiTest {
            var open by mutableStateOf(false)
            var picked = 0
            setContent {
                FieldTheme {
                    Box(Modifier.size(390.dp, 600.dp).testTag("screen")) {
                        FieldModalNavigationDrawer(open, { open = false }, items, 0, { picked++ })
                    }
                }
            }
            open = true
            waitForIdle()
            mainClock.autoAdvance = false
            // B-89 F-nav-drawer-02: tapped where it stands 64 ms into the slide out, an item is not picked…
            open = false
            mainClock.advanceTimeBy(64)
            val settings = onNodeWithText("Settings").fetchSemanticsNode().boundsInRoot
            onNodeWithTag("screen").performTouchInput { click(settings.center) }
            mainClock.advanceTimeBy(32)
            assertEquals(0, picked, "a tap on a leaving item")
            mainClock.advanceTimeBy(400)
            // …and focused (no returnFocus takes the focus out) and given Enter 48 ms into the slide out, neither.
            open = true
            mainClock.advanceTimeBy(600)
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onNodeWithText("Search").assertIsFocused()
            open = false
            mainClock.advanceTimeBy(48)
            onRoot().performKeyInput { pressKey(Key.Enter) }
            mainClock.advanceTimeBy(32)
            assertEquals(0, picked, "Enter on a leaving item")
            mainClock.advanceTimeBy(400)
            open = true
            mainClock.advanceTimeBy(600)
            onNodeWithText("Search").performClick()
            assertEquals(1, picked, "open, an item answers")
        }

    @Test
    fun `under reduced motion the modal fades in and out where it stands over 150 ms`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var open by mutableStateOf(false)
            var state: FieldHostState? = null
            setContent {
                FieldTheme(reducedMotion = true) {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        state = LocalFieldHost.current
                        FieldModalNavigationDrawer(open, { open = false }, items, 0, {})
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)

            // The drawer's block, 300 wide: where it stands and how much of it is drawn.
            fun block() = host.registered.singleOrNull { it.k == "n" && abs(it.w - 300) < 1 }

            fun frames() =
                (1..12).map {
                    mainClock.advanceTimeBy(16)
                    block()?.let { it.x to (it.al ?: 1.0) }
                }
            // B-89 F-nav-drawer-03: not one frame's cut, a fade over `reducedMotion.morph`, and no slide.
            open = true
            val coming = frames()
            assertTrue(coming.any { it != null && it.second > 0.05 && it.second < 0.95 }, "coming in: $coming")
            assertTrue(coming.filterNotNull().all { abs(it.first) < 0.5 }, "where it stands: $coming")
            assertEquals(1.0, coming.last()?.second ?: 0.0, 0.001)
            open = false
            val going = frames()
            assertTrue(going.any { it != null && it.second > 0.05 && it.second < 0.95 }, "going: $going")
            assertTrue(going.filterNotNull().all { abs(it.first) < 0.5 }, "where it stands: $going")
            assertEquals(null, going.last(), "gone after 150 ms and a frame")
        }
}
