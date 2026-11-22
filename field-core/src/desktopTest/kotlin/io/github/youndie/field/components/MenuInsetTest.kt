package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-100, the designer's 38: a menu, the combo field's list and the split button's menu stand at least `overlay.inset`
 * (8 dp) from the window's edge — pushed in from its start and end, and flipped above their control (B-75) where below
 * they would come nearer its bottom than that. Before, a menu opened near the window's start stood flush on its edge
 * (B-89 F-menus-04).
 */
@OptIn(ExperimentalTestApi::class)
class MenuInsetTest {
    /** The menu's block, as its popup places it. */
    private fun ComposeUiTest.popup(): Rect =
        onNodeWithTag(MENU_CONTENT_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow

    private fun near(
        open: ComposeUiTest.() -> Unit,
        control: @Composable (Modifier) -> Unit,
        width: Dp,
    ) = runComposeUiTest {
        mainClock.autoAdvance = false
        var x by mutableStateOf(300.dp)
        var y by mutableStateOf(300.dp)
        setContent {
            FieldTheme(breathe = false) {
                Box(Modifier.fillMaxSize().testTag("window")) { control(Modifier.offset(x, y)) }
            }
        }
        mainClock.advanceTimeBy(100)
        open()
        mainClock.advanceTimeBy(600)
        val window = onNodeWithTag("window").fetchSemanticsNode().boundsInWindow
        val d = density.density
        val w = window.width / d
        val h = window.height / d
        // The start, the end, the top, and the bottom swept a dp at a time over the 48 dp where the flip falls.
        val places =
            listOf(0f to 300f, 2f to 300f, w - width.value to 300f, w - width.value - 3f to 300f, 300f to 0f) +
                (0..60).map { 300f to h - 220f + it * 2f }
        val near = mutableListOf<String>()
        for ((px, py) in places) {
            x = px.dp
            y = py.dp
            mainClock.advanceTimeBy(48)
            val p = popup()
            val gaps = listOf(p.left, p.top, window.right - p.right, window.bottom - p.bottom).map { it / d }
            if (gaps.any { it < 8f - 0.5f / d }) near += "at ($px, $py): $p gaps $gaps"
        }
        assertEquals(emptyList(), near, "places where it stood nearer the window's edge than 8 dp")
    }

    @Test
    fun `a menu stands 8 dp or more from the window's edge`() =
        near({}, { m ->
            Box(m) {
                FieldIconButton(FieldIcons.Tune, "Open", {})
                FieldMenu(true, {}) {
                    FieldMenuItem("Connect", {})
                    FieldMenuItem("Rename", {})
                }
            }
        }, 48.dp)

    @Test
    fun `the combo field's list stands 8 dp or more from the window's edge`() =
        near(
            { onNodeWithTag("combo").performClick() },
            { m -> FieldComboField(listOf("Home", "Work", "Guest"), 0, {}, m.width(260.dp).testTag("combo")) },
            260.dp,
        )

    @Test
    fun `the split button's menu stands 8 dp or more from the window's edge`() =
        near(
            { onNodeWithContentDescription("More actions").performClick() },
            { m -> Box(m) { FieldSplitButton("Save", {}, listOf("Save as", "Save a copy"), {}) } },
            168.dp,
        )

    @Test
    fun `the inset keeps the start first where the window is too narrow, and the flip still sends it above`() {
        assertEquals(8, insetInWindow(0, 200, 1000, 8))
        assertEquals(792, insetInWindow(900, 200, 1000, 8))
        assertEquals(8, insetInWindow(0, 200, 210, 8), "narrower than the popup and its two insets: the start wins")
        assertEquals(500, belowOrAbove(500, 300, 200, 708, 8), "ends 8 over the bottom: stays below")
        assertTrue(belowOrAbove(501, 300, 200, 708, 8) == 300, "would end 7 over the bottom: flips above")
        assertEquals(8, belowOrAbove(600, 2, 200, 708, 8), "above, never nearer the top than 8")
    }
}
