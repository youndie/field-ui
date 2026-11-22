package io.github.youndie.field.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldStrings
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * B-99, the designer's 34: every overlay offers a reader «Dismiss» — the dialog, the bottom sheet, the modal side
 * sheet and drawer, the snackbar, a menu and a split button's list — which lets it go as Escape does, and offers none
 * once it is leaving.
 */
@OptIn(ExperimentalTestApi::class)
class FieldOverlayDismissTest {
    private val dismissable = SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)

    /** [overlay] composed open; its «Dismiss» performed once; then, while it leaves, how many nodes still offer one. */
    private fun dismissed(overlay: @Composable (open: Boolean, dismiss: () -> Unit) -> Unit): Pair<Int, Int> {
        var calls = 0
        var offered = -1
        runComposeUiTest {
            mainClock.autoAdvance = false
            var shown by mutableStateOf(true)
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 600.dp)) {
                        overlay(shown) {
                            calls++
                            shown = false
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(500)
            onNode(dismissable).performSemanticsAction(SemanticsActions.Dismiss)
            mainClock.advanceTimeBy(48)
            offered = onAllNodes(dismissable).fetchSemanticsNodes().size
        }
        return calls to offered
    }

    private val items =
        listOf(FieldNavItem("Home", FieldIcons.Home), FieldNavItem("Search", FieldIcons.Search))

    @Test
    fun `a dialog, the sheets and the drawer offer Dismiss, and none while they leave`() {
        val cases =
            mapOf<String, @Composable (Boolean, () -> Unit) -> Unit>(
                "dialog" to { o, d -> FieldDialog(o, "Forget?", "Forget", {}, d, dismissLabel = "Cancel") },
                "bottom sheet" to { o, d ->
                    FieldBottomSheet(o, d, Modifier.fillMaxSize()) { FieldSheetItem("Row", {}) }
                },
                "side sheet" to { o, d -> FieldModalSideSheet(o, d, "Filters") { FieldButton("One", {}) } },
                "drawer" to { o, d -> FieldModalNavigationDrawer(o, d, items, 0, {}) },
            )
        for ((name, overlay) in cases) {
            assertEquals(1 to 0, dismissed(overlay), "$name: (Dismiss calls, offered while leaving)")
        }
    }

    @Test
    fun `a snackbar offers Dismiss while its message shows`() {
        assertEquals(
            1 to 0,
            dismissed {
                shown,
                d,
                ->
                FieldSnackbarHost(if (shown) "Saved" else null, actionLabel = "Undo", onAction = {}, onDismiss = d)
            },
        )
    }

    @Test
    fun `a menu and a split button's list offer Dismiss`() {
        assertEquals(
            1 to 0,
            dismissed {
                shown,
                d,
                ->
                Box(Modifier.padding(top = 100.dp)) { FieldMenu(shown, d) { FieldMenuItem("Copy", {}) } }
            },
        )
        var calls = 0
        runComposeUiTest {
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(600.dp, 500.dp)) {
                        FieldSplitButton(
                            "Save",
                            {},
                            listOf("Save as…", "Export"),
                            { calls++ },
                            Modifier.testTag("split"),
                        )
                    }
                }
            }
            onNodeWithContentDescription(FieldStrings().moreActions).performClick()
            waitForIdle()
            onNode(dismissable).performSemanticsAction(SemanticsActions.Dismiss)
            waitForIdle()
            assertEquals(
                0,
                onAllNodes(dismissable).fetchSemanticsNodes().size,
                "the list let go",
            )
            onNodeWithTag("split").assertExists()
            assertEquals(0, calls, "no option picked")
        }
    }
}
