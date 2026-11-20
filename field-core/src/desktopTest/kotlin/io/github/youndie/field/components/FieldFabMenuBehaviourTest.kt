package io.github.youndie.field.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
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
}
