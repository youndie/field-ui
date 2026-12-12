package io.github.youndie.field.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.KitGoldens
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-117: a list row that opens on its actions, as a messenger's list of chats does — it stays open past half the
 * actions' width or flung, a tap on an action runs it and closes the row, Delete flies the row off, one row stands open
 * at a time, and the keyboard and a screen reader reach the actions.
 */
@OptIn(ExperimentalTestApi::class)
class FieldListRevealTest {
    /** What the list told the app. */
    private class Told {
        val clicked = ArrayList<String>()
        val muted = ArrayList<String>()
        val deleted = ArrayList<String>()
    }

    /**
     * A list of four rows 358 wide at x 16 that open on «Mute» and the list's Delete (120 dp), the app removing what it
     * is told to delete; [scroll], if given, scrolls a column the list stands in.
     */
    private fun ComposeUiTest.list(
        told: Told,
        reduced: Boolean = false,
        rtl: Boolean = false,
        scroll: ScrollState? = null,
        removeOnMute: Boolean = false,
    ) {
        val items = mutableStateListOf("Alpha", "Bravo", "Charlie", "Delta")
        setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                FieldTheme(reducedMotion = reduced) {
                    FieldHost(Modifier.size(390.dp, 400.dp)) {
                        val list = @androidx.compose.runtime.Composable {
                            FieldList(
                                items,
                                { it },
                                Modifier.offset(16.dp, 20.dp).width(358.dp),
                                onClick = { told.clicked += it },
                                onDelete = {
                                    told.deleted += it
                                    items.remove(it)
                                },
                                actions = { item ->
                                    listOf(
                                        FieldListAction(FieldIcons.Notifications, "Mute") {
                                            told.muted += item
                                            if (removeOnMute) items.remove(item)
                                        },
                                    )
                                },
                            ) { BasicText(it) }
                        }
                        if (scroll != null) {
                            Column(Modifier.size(390.dp, 300.dp).verticalScroll(scroll)) {
                                list()
                                Spacer(Modifier.height(600.dp))
                            }
                        } else {
                            list()
                        }
                    }
                }
            }
        }
        mainClock.advanceTimeBy(32)
    }

    /**
     * The x of [name]'s words, which move with its row, less their 16 dp inside it: the row's left edge. Their position,
     * not their bounds, which a scroll's clip cuts.
     */
    private fun ComposeUiTest.rowX(name: String): Float =
        onNodeWithText(name, useUnmergedTree = true).fetchSemanticsNode().positionInRoot.x - 16f

    /** A drag of [name] by [by] dp (left when negative), 4 dp a frame — 250 dp a second, under a flick — then let go. */
    private fun ComposeUiTest.drag(
        name: String,
        by: Float,
    ) {
        val node = onNodeWithText(name)
        node.performTouchInput { down(center) }
        mainClock.advanceTimeBy(16)
        val step = if (by < 0) -4f else 4f
        repeat((kotlin.math.abs(by) / 4).toInt()) {
            node.performTouchInput { moveBy(Offset(step, 0f)) }
            mainClock.advanceTimeBy(16)
        }
        node.performTouchInput { up() }
    }

    /** A flick of [name] by [by] dp over three moves 8 ms apart — about 1 000 dp a second for 24 dp. */
    private fun ComposeUiTest.flick(
        name: String,
        by: Float,
    ) {
        onNodeWithText(name).performTouchInput {
            down(center)
            repeat(3) { moveBy(Offset(by / 3, 0f), delayMillis = 8) }
            up()
        }
    }

    private fun ComposeUiTest.settle() = mainClock.advanceTimeBy(400)

    private fun ComposeUiTest.tap(name: String) =
        onNodeWithText(name).performTouchInput {
            down(center)
            up()
        }

    private fun ComposeUiTest.action(label: String) = onNode(hasContentDescription(label))

    @Test
    fun `a row let go past half its actions' width stays open on them`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            list(Told())
            drag("Bravo", -64f)
            settle()
            // 16 dp from the panel's left, opened by two touch targets and 12 dp either side of them.
            assertEquals(16f - 120f, rowX("Bravo"), 0.5f, "open by 120 dp")
            assertEquals(16f, rowX("Alpha"), 0.5f)
            // The actions stand in the space it left: Delete last, its touch target 12 dp in from the panel's end.
            val mute = action("Mute").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val delete = action("Delete").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertEquals(16f + 358f - 12f, delete.right, 0.5f, "Delete 12 dp in from the end")
            assertEquals(delete.left, mute.right, 0.5f, "Mute just before it")
            assertTrue(mute.left >= rowX("Bravo") + 358f + 12f - 0.5f, "clear of the row: ${mute.left}")
            assertTrue(action("Mute").fetchSemanticsNode().config.contains(SemanticsActions.OnClick))
        }

    @Test
    fun `a row let go short of half its actions' width closes`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            list(Told())
            drag("Bravo", -56f)
            settle()
            assertEquals(16f, rowX("Bravo"), 0.5f, "back in its place")
            assertEquals(0, onAllNodes(hasContentDescription("Delete")).fetchSemanticsNodes().size, "no actions")
        }

    @Test
    fun `a flick opens a row however short, and a flick back closes it`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            list(Told())
            flick("Bravo", -24f)
            settle()
            assertEquals(16f - 120f, rowX("Bravo"), 0.5f, "flung open from 24 dp")
            flick("Bravo", 24f)
            settle()
            assertEquals(16f, rowX("Bravo"), 0.5f, "flung closed")
        }

    @Test
    fun `with actions a long swipe opens the row and deletes nothing`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val told = Told()
            list(told)
            drag("Bravo", -200f)
            mainClock.advanceTimeBy(800)
            assertEquals(emptyList(), told.deleted)
            assertEquals(16f - 120f, rowX("Bravo"), 0.5f, "open, not torn off")
            val charlie = onNodeWithText("Charlie")
            charlie.performTouchInput { down(center) }
            mainClock.advanceTimeBy(16)
            repeat(10) {
                charlie.performTouchInput { moveBy(Offset(4f, 0f)) }
                mainClock.advanceTimeBy(16)
            }
            assertEquals(16f, rowX("Charlie"), 0.5f, "a row does not move towards the end")
            charlie.performTouchInput { up() }
        }

    @Test
    fun `one row stands open at a time`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val told = Told()
            list(told)
            drag("Bravo", -64f)
            settle()
            drag("Charlie", -64f)
            settle()
            assertEquals(16f, rowX("Bravo"), 0.5f, "Bravo closed as Charlie opened")
            assertEquals(16f - 120f, rowX("Charlie"), 0.5f)
            // A tap on another row closes the open one and does nothing else.
            tap("Alpha")
            settle()
            assertEquals(16f, rowX("Charlie"), 0.5f, "Charlie closed by a tap on Alpha")
            assertEquals(emptyList(), told.clicked, "the tap that closed a row opened nothing")
            tap("Alpha")
            mainClock.advanceTimeBy(100)
            assertEquals(listOf("Alpha"), told.clicked, "with nothing open a tap clicks")
            // A row the keyboard opens closes the one a finger opened.
            drag("Bravo", -64f)
            settle()
            val rows = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            rows[3].requestFocus()
            rows[3].performKeyInput { pressKey(Key.DirectionLeft) }
            settle()
            assertEquals(16f - 120f, rowX("Delta"), 0.5f, "Delta opened by the keyboard")
            assertEquals(16f, rowX("Bravo"), 0.5f, "Bravo closed as Delta opened")
        }

    @Test
    fun `a tap on the open row closes it and does nothing else`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val told = Told()
            list(told)
            drag("Bravo", -64f)
            settle()
            tap("Bravo")
            settle()
            assertEquals(16f, rowX("Bravo"), 0.5f, "closed")
            assertEquals(emptyList(), told.clicked)
            assertEquals(0, onAllNodes(hasContentDescription("Mute")).fetchSemanticsNodes().size)
            tap("Bravo")
            mainClock.advanceTimeBy(100)
            assertEquals(listOf("Bravo"), told.clicked, "closed, a tap clicks it")
        }

    @Test
    fun `a tap on an action runs it and closes the row`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val told = Told()
            list(told)
            drag("Bravo", -64f)
            settle()
            action("Mute").performTouchInput {
                down(center)
                up()
            }
            settle()
            assertEquals(listOf("Bravo"), told.muted)
            assertEquals(emptyList(), told.clicked)
            assertEquals(16f, rowX("Bravo"), 0.5f, "closed after its action")
        }

    @Test
    fun `a tap on Delete flies the row off, closes its place, and only then deletes it`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val told = Told()
            list(told)
            drag("Bravo", -64f)
            settle()
            action("Delete").performTouchInput {
                down(center)
                up()
            }
            mainClock.advanceTimeBy(160)
            assertTrue(rowX("Bravo") < 16f - 120f - 100f, "flying off from where it stood: ${rowX("Bravo")}")
            assertEquals(emptyList(), told.deleted, "not yet")
            mainClock.advanceTimeBy(600)
            assertEquals(listOf("Bravo"), told.deleted)
            val charlie = onNodeWithText("Charlie", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val alpha = onNodeWithText("Alpha", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertEquals(56f, charlie.top - alpha.top, 0.5f, "the rest grown together")
            assertEquals(0, onAllNodes(hasContentDescription("Delete")).fetchSemanticsNodes().size, "no actions left")
        }

    @Test
    fun `an open row the app removes by an action closes as it fades`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val told = Told()
            list(told, removeOnMute = true)
            drag("Bravo", -64f)
            settle()
            action("Mute").performTouchInput {
                down(center)
                up()
            }
            mainClock.advanceTimeBy(96)
            val mid = rowX("Bravo")
            assertTrue(mid > 16f - 120f + 10f && mid < 16f, "on its way back while it fades: $mid")
            mainClock.advanceTimeBy(600)
            assertEquals(listOf("Bravo"), told.muted)
            assertEquals(0, onAllNodes(hasContentDescription("Mute")).fetchSemanticsNodes().size)
        }

    @Test
    fun `a screen reader finds the actions, Delete last, among the row's own`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val told = Told()
            list(told)
            val rows = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            assertEquals(4, rows.fetchSemanticsNodes().size)
            val bravo = rows[1].fetchSemanticsNode().config[SemanticsActions.CustomActions]
            assertEquals(listOf("Mute", "Delete"), bravo.map { it.label })
            runOnIdle { bravo[0].action() }
            mainClock.advanceTimeBy(100)
            assertEquals(listOf("Bravo"), told.muted)
            runOnIdle { bravo[1].action() }
            mainClock.advanceTimeBy(800)
            assertEquals(listOf("Bravo"), told.deleted)
        }

    @Test
    fun `the keyboard opens a row on its actions and closes it`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            val told = Told()
            list(told)
            val rows = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            rows[1].requestFocus()
            rows[1].performKeyInput { pressKey(Key.DirectionLeft) }
            settle()
            assertEquals(16f - 120f, rowX("Bravo"), 0.5f, "opened by the arrow towards the start")
            action("Mute").assertIsFocused()
            action("Mute").performKeyInput { pressKey(Key.Escape) }
            settle()
            assertEquals(16f, rowX("Bravo"), 0.5f, "closed by Escape")
            rows[1].assertIsFocused()
            rows[1].performKeyInput { pressKey(Key.DirectionLeft) }
            settle()
            rows[1].performKeyInput { pressKey(Key.DirectionRight) }
            settle()
            assertEquals(16f, rowX("Bravo"), 0.5f, "closed by the arrow towards the end")
            rows[1].performKeyInput { pressKey(Key.DirectionLeft) }
            settle()
            action("Mute").performKeyInput { pressKey(Key.Enter) }
            settle()
            assertEquals(listOf("Bravo"), told.muted, "Enter on an action runs it")
            assertEquals(16f, rowX("Bravo"), 0.5f)
            rows[1].assertIsFocused()
            assertEquals(emptyList(), told.clicked)
        }

    @Test
    fun `a scroll closes the open row`() {
        val scroll = ScrollState(0)
        runComposeUiTest {
            mainClock.autoAdvance = false
            list(Told(), scroll = scroll)
            drag("Bravo", -64f)
            settle()
            assertEquals(16f - 120f, rowX("Bravo"), 0.5f)
            runOnIdle { runBlocking { scroll.scrollTo(40) } }
            settle()
            assertEquals(16f, rowX("Bravo"), 0.5f, "closed by the scroll")
        }
    }

    @Test
    fun `under reduced motion a row opens and closes at once`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            list(Told(), reduced = true)
            drag("Bravo", -64f)
            mainClock.advanceTimeBy(16)
            assertEquals(16f - 120f, rowX("Bravo"), 0.5f, "open at once")
            tap("Bravo")
            mainClock.advanceTimeBy(16)
            assertEquals(16f, rowX("Bravo"), 0.5f, "closed at once")
        }

    @Test
    fun `right to left a row opens dragged right, its actions at the left`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            list(Told(), rtl = true)
            drag("Bravo", 64f)
            settle()
            val delete = action("Delete").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val mute = action("Mute").fetchSemanticsNode().boundsInRoot
            assertEquals(16f + 12f, delete.left, 0.5f, "Delete 12 dp in from the left, the end")
            assertEquals(delete.right, mute.left, 0.5f)
            assertEquals(120f, rowX("Bravo") - rowX("Alpha"), 0.5f, "open by 120 dp to the right")
        }

    @Test
    fun `an open row matches its golden in both themes`() {
        val results =
            listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                KitGoldens.compare("FieldList_Open_$mode", 390, 260, {
                    mainClock.autoAdvance = false
                    drag("Bravo", -64f)
                    mainClock.advanceTimeBy(600)
                }) {
                    FieldTheme(mode) {
                        Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                            FieldList(
                                listOf("Alpha", "Bravo", "Charlie"),
                                { it },
                                Modifier.offset(16.dp, 20.dp).width(358.dp),
                                onClick = {},
                                onDelete = {},
                                actions = { listOf(FieldListAction(FieldIcons.Notifications, "Mute") {}) },
                            ) {
                                BasicText(it, style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text))
                            }
                        }
                    }
                }
            }
        results.forEach { println("open $it") }
        for (r in results) assertTrue(r.pixels <= HostAllowance.pixels(r.stem), "$r")
    }
}
