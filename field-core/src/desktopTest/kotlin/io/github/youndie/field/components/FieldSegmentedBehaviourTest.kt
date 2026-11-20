package io.github.youndie.field.components

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** B-17: the bar's travel and light, the items as tabs a reader and a click can reach. */
@OptIn(ExperimentalTestApi::class)
class FieldSegmentedBehaviourTest {
    private fun bar(host: FieldHostState): FieldPrim = host.registered.single { it.k == "a" && it.h == 7.0 }

    private fun travel(reduced: Boolean): List<Double> {
        val xs = ArrayList<Double>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 120.dp)) {
                        state = LocalFieldHost.current
                        FieldSegmented(listOf("День", "Неделя", "Месяц"), selected, {
                            selected = it
                        }, Modifier.offset(16.dp, 20.dp).width(320.dp))
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            val host = assertNotNull(state)
            xs += bar(host).x
            selected = 2
            for (t in listOf(16L, 124L, 300L)) {
                mainClock.advanceTimeBy(t)
                xs += bar(host).x
            }
        }
        return xs
    }

    @Test
    fun `the bar travels over 280 ms, and jumps under reduced motion`() {
        val (start, early, mid, end) = travel(reduced = false)
        assertEquals(16.0, start, 0.5)
        assertEquals(16.0 + 2 * 106.0, end, 0.5)
        assertTrue(mid in start + 20..end - 20, "mid-way at $mid")
        assertTrue(early < mid, "it moves")
        val r = travel(reduced = true)
        assertEquals(
            16.0 + 2 * 106.0,
            r[2],
            0.5,
            "under reduced motion the bar is there when the moving one is mid-way",
        )
    }

    @Test
    fun `the bar is the light source and the line is not`() =
        runComposeUiTest {
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 120.dp)) {
                        state = LocalFieldHost.current
                        FieldSegmented(listOf("A", "B"), 0, {}, Modifier.width(320.dp))
                    }
                }
            }
            waitForIdle()
            val host = assertNotNull(state)
            assertEquals(1.0, bar(host).e)
            assertEquals(null, host.registered.single { it.k == "a" && it.h == 2.0 }.e)
        }

    @Test
    fun `items are tabs, the selected one says so, and a click selects`() =
        runComposeUiTest {
            var selected by mutableIntStateOf(0)
            setContent {
                FieldTheme {
                    FieldTabs(
                        listOf("Все", "Рядом", "Мои"),
                        selected,
                        { selected = it },
                        Modifier.width(358.dp),
                    )
                }
            }
            onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).fetchSemanticsNodes().let {
                assertEquals(3, it.size)
            }
            onNodeWithText("РЯДОМ").performClick()
            assertEquals(1, selected)
            onNodeWithText("РЯДОМ").assertIsSelected()
        }
}
