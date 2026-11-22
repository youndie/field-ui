package io.github.youndie.field.qa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldComboField
import io.github.youndie.field.components.FieldMenu
import io.github.youndie.field.components.FieldMenuItem
import io.github.youndie.field.components.FieldPlainTooltip
import io.github.youndie.field.components.FieldTooltipBox
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** B-53 F08: a popup of the kit under a host — its own layout hierarchy — composes and draws, its shapes placed. */
@OptIn(ExperimentalTestApi::class)
class PopupInHostTest {
    @Test
    fun `a menu under a host draws, its block placed where the popup stands`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            setContent {
                FieldTheme {
                    FieldHost(Modifier.fillMaxSize()) {
                        state = LocalFieldHost.current
                        Box(Modifier.offset(100.dp, 100.dp).size(48.dp)) {
                            FieldMenu(true, {}) { FieldMenuItem("Connect", {}) }
                        }
                    }
                }
            }
            repeat(6) { mainClock.advanceTimeBy(100) }
            onNodeWithText("Connect").assertExists()
            // The anchor's end at 148, the menu 200 wide: pushed in to `overlay.inset` from the window's start (B-100);
            // its top 4 over the anchor's bottom.
            val d = density.density
            val block = assertNotNull(state).registered.single { it.w == 200.0 }
            assertEquals(8.0, block.x, 0.5)
            assertEquals(148.0 - 4.0, block.y, 0.5 / d)
        }

    @Test
    fun `a tooltip shown by the keyboard under a host draws`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme {
                    FieldHost(Modifier.fillMaxSize()) {
                        Box(Modifier.offset(100.dp, 200.dp)) {
                            FieldTooltipBox({ FieldPlainTooltip("Tip") }) { FieldComboField(listOf("A"), 0, {}) }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            onNodeWithText("A").performKeyInputTab()
            repeat(6) { mainClock.advanceTimeBy(100) }
        }
}

@OptIn(ExperimentalTestApi::class)
private fun androidx.compose.ui.test.SemanticsNodeInteraction.performKeyInputTab() {
    performKeyInput { pressKey(androidx.compose.ui.input.key.Key.Tab) }
}
