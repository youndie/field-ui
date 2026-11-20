package io.github.youndie.field.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-35: the selection bar travels and lights; items are tabs the pointer and the keyboard select. */
@OptIn(ExperimentalTestApi::class)
class FieldNavigationBehaviourTest {
    private val items =
        listOf(
            FieldNavItem("Home", FieldIcons.Home),
            FieldNavItem("Search", FieldIcons.Search),
            FieldNavItem("Settings", FieldIcons.Tune),
        )

    /** The selection bar: the accent shape that emits. */
    private fun bar(host: FieldHostState): FieldPrim = host.registered.single { it.k == "a" && it.e == 1.0 }

    private fun travel(
        rail: Boolean,
        reduced: Boolean,
    ): List<Double> {
        val out = ArrayList<Double>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        state = LocalFieldHost.current
                        if (rail) {
                            FieldNavigationRail(items, selected, { selected = it }, Modifier.height(400.dp))
                        } else {
                            FieldNavigationBar(items, selected, { selected = it }, Modifier.width(390.dp))
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)

            fun at() = if (rail) bar(host).y else bar(host).x
            out += at()
            selected = 2
            for (t in listOf(16L, 124L, 300L)) {
                mainClock.advanceTimeBy(t)
                out += at()
            }
        }
        return out
    }

    @Test
    fun `the bar travels over field morph, and jumps under reduced motion`() {
        val (start, early, mid, end) = travel(rail = false, reduced = false)
        assertEquals(8.0, start, 0.5)
        assertEquals(8.0 + 2 * 130.0, end, 0.5)
        assertTrue(mid in start + 20..end - 20 && early < mid, "mid-way at $mid")
        assertEquals(8.0 + 260, travel(rail = false, reduced = true)[2], 0.5)
    }

    @Test
    fun `the rail's bar travels down its items the same way`() {
        val (start, _, mid, end) = travel(rail = true, reduced = false)
        assertEquals(4.0 + 8, start, 0.5)
        assertEquals(4.0 + 2 * 76 + 8, end, 0.5)
        assertTrue(mid in start + 20..end - 20, "mid-way at $mid")
    }

    @Test
    fun `the bar is the light source and the line is not`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 200.dp)) {
                        state = LocalFieldHost.current
                        FieldNavigationBar(items, 0, {}, Modifier.width(390.dp))
                    }
                }
            }
            waitForIdle()
            val host = assertNotNull(state)
            assertEquals(114.0, bar(host).w)
            assertEquals(7.0, bar(host).h)
            assertEquals(null, host.registered.single { it.k == "a" && it.h == 2.0 }.e)
            assertEquals(1, host.registered.count { it.k == "g" && it.h == 64.0 }, "on the engine's plate")
        }

    @Test
    fun `items are tabs the pointer and the keyboard select, 64 and 72 tall`() =
        runComposeUiTest {
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    androidx.compose.foundation.layout.Column {
                        FieldNavigationBar(items, selected, { selected = it }, Modifier.width(390.dp))
                        FieldNavigationRail(items, 0, {})
                    }
                }
            }
            val tabs = onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            assertEquals(6, tabs.fetchSemanticsNodes().size)
            onAllNodes(
                SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Search")),
            )[0].performClick()
            assertEquals(1, selected)
            tabs[1].assertIsSelected()
            tabs[2].requestFocus()
            tabs[2].performKeyInput { pressKey(Key.Enter) }
            assertEquals(2, selected)
            tabs[0].assertHeightIsAtLeast(64.dp)
            tabs[3].assertHeightIsAtLeast(72.dp)
        }
}
