package io.github.youndie.field.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * B-99, the designer's 32: Tab goes round inside a modal overlay — the dialog, the bottom sheet, the modal side sheet
 * and the modal drawer — past its last control to its first and, with Shift, before its first to its last, never onto
 * the page under the scrim nor onto the holder the focus first lands on, which draws nothing.
 */
@OptIn(ExperimentalTestApi::class)
class FieldOverlayKeyboardTest {
    private fun ComposeUiTest.focused(): String =
        onAllNodes(isFocused()).fetchSemanticsNodes().joinToString { n ->
            n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
                ?: n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
                ?: "(nothing drawn)"
        }

    /** Opens [overlay] over a page with an opener and «Behind», then reads the focus after each Tab and Shift+Tab. */
    private fun round(
        tabs: Int,
        shiftTabs: Int,
        overlay: @Composable (open: Boolean, dismiss: () -> Unit, opener: FocusRequester) -> Unit,
    ): Pair<List<String>, List<String>> {
        val forward = ArrayList<String>()
        val back = ArrayList<String>()
        runComposeUiTest {
            mainClock.autoAdvance = false
            var open by mutableStateOf(false)
            val opener = FocusRequester()
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp).testTag("host")) {
                        Column(Modifier.padding(top = 200.dp)) {
                            FieldButton("Open", { open = true }, Modifier.focusRequester(opener))
                            FieldButton("Behind", {})
                        }
                        overlay(open, { open = false }, opener)
                    }
                }
            }
            mainClock.advanceTimeBy(32)
            open = true
            mainClock.advanceTimeBy(500)
            repeat(tabs) {
                onNodeWithTag("host").performKeyInput { pressKey(Key.Tab) }
                mainClock.advanceTimeBy(32)
                forward += focused()
            }
            repeat(shiftTabs) {
                onNodeWithTag("host").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
                mainClock.advanceTimeBy(32)
                back += focused()
            }
        }
        return forward to back
    }

    @Test
    fun `Tab goes round a dialog's buttons both ways`() {
        val (forward, back) =
            round(4, 3) { open, dismiss, opener ->
                FieldDialog(open, "Forget?", "Forget", dismiss, dismiss, dismissLabel = "Cancel", returnFocus = opener)
            }
        assertEquals(listOf("Cancel", "Forget", "Cancel", "Forget"), forward)
        assertEquals(listOf("Cancel", "Forget", "Cancel"), back)
    }

    @Test
    fun `Tab goes round a bottom sheet's rows both ways`() {
        val (forward, back) =
            round(5, 4) { open, dismiss, opener ->
                FieldBottomSheet(open, dismiss, Modifier.fillMaxSize(), returnFocus = opener) {
                    repeat(3) { i -> FieldSheetItem("Row ${i + 1}", {}) }
                }
            }
        assertEquals(listOf("Row 1", "Row 2", "Row 3", "Row 1", "Row 2"), forward)
        assertEquals(listOf("Row 1", "Row 3", "Row 2", "Row 1"), back)
    }

    @Test
    fun `Tab goes round a modal side sheet's controls both ways`() {
        val (forward, back) =
            round(4, 3) { open, dismiss, opener ->
                FieldModalSideSheet(open, dismiss, "Filters", returnFocus = opener) {
                    FieldButton("One", {})
                    FieldButton("Two", {})
                }
            }
        assertEquals(listOf("Close", "One", "Two", "Close"), forward)
        assertEquals(listOf("Two", "One", "Close"), back)
    }

    @Test
    fun `Tab goes round a modal drawer's items both ways, and Shift+Tab first goes to the last`() {
        val items =
            listOf(
                FieldNavItem("Home", FieldIcons.Home),
                FieldNavItem("Search", FieldIcons.Search),
                FieldNavItem("Settings", FieldIcons.Tune),
            )
        val (forward, _) =
            round(4, 0) { open, dismiss, opener ->
                FieldModalNavigationDrawer(open, dismiss, items, 0, {}, returnFocus = opener)
            }
        assertEquals(listOf("Home", "Search", "Settings", "Home"), forward)
        // Straight after opening, from the holder: Shift+Tab goes to the last item, not off the drawer.
        val (_, back) =
            round(0, 4) { open, dismiss, opener ->
                FieldModalNavigationDrawer(open, dismiss, items, 0, {}, returnFocus = opener)
            }
        assertEquals(listOf("Settings", "Search", "Home", "Settings"), back)
    }
}
