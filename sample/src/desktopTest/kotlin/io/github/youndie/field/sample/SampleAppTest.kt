package io.github.youndie.field.sample

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** B-47: the sample walks every section in both themes with the clock held, and shows no Cyrillic (research D13). */
@OptIn(ExperimentalTestApi::class)
class SampleAppTest {
    private val window = Size(1280f, 900f)

    @Test
    fun `every section composes in both themes with the clock held`() {
        for (mode in FieldMode.entries) {
            runSkikoComposeUiTest(window, Density(1f)) {
                mainClock.autoAdvance = false
                setContent { FieldUiSample(initialMode = mode) }
                mainClock.advanceTimeBy(100)
                onNodeWithTag("sample-root").assertIsDisplayed()
                for (section in SampleSection.entries) {
                    onNodeWithText(section.title, ignoreCase = true).performClick()
                    // Motion runs on the held clock: a few frames, as a viewer would see them.
                    repeat(4) { mainClock.advanceTimeBy(250) }
                    onNodeWithTag("section-${section.name}").assertIsDisplayed()
                }
            }
        }
    }

    @Test
    fun `the header switches the theme`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            // The kit's motion never rests: the clock is held, or waiting for idle never ends.
            mainClock.autoAdvance = false
            setContent { FieldUiSample() }
            mainClock.advanceTimeBy(100)
            onNodeWithText("Light", ignoreCase = true).performClick()
            mainClock.advanceTimeBy(300)
            onNodeWithText("Violet", ignoreCase = true).performClick()
            mainClock.advanceTimeBy(300)
            onNodeWithText("Breathing").assertIsDisplayed()
            onNodeWithTag("sample-root").assertIsDisplayed()
        }

    @Test
    fun `the host hears the theme first and on each change (B-57)`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            mainClock.autoAdvance = false
            val heard = mutableListOf<FieldMode>()
            setContent { FieldUiSample(onModeChange = { heard += it }) }
            mainClock.advanceTimeBy(100)
            onNodeWithText("Light", ignoreCase = true).performClick()
            mainClock.advanceTimeBy(300)
            assertEquals(listOf(FieldMode.Dark, FieldMode.Light), heard)
        }

    @Test
    fun `at a phone's width the header fits and every section is reached (B-62)`() =
        runSkikoComposeUiTest(Size(390f, 844f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample() }
            mainClock.advanceTimeBy(100)
            // Every control of the header stands inside the window, the switches at their 44.
            for (name in listOf("Reduced motion", "Breathing")) {
                // The kit's row (B-108): the switch's box of 52 at its end, the label whole before it.
                val b = onNodeWithText(name).fetchSemanticsNode().boundsInRoot
                assertTrue(b.left >= 0f && b.right <= 390f && b.width >= 52f, "$name at $b")
                val word = onNodeWithText(name, useUnmergedTree = true).fetchSemanticsNode()
                assertTrue(
                    word.boundsInRoot.right <= b.right - 52f - 16f + 0.5f,
                    "$name's label at ${word.boundsInRoot}",
                )
                val layouts = mutableListOf<TextLayoutResult>()
                val _ =
                    word.config
                        .getOrNull(SemanticsActions.GetTextLayoutResult)
                        ?.action
                        ?.invoke(layouts)
                // Its one line shows every character (`hasVisualOverflow` reads the paragraph laid at the row's whole
                // remaining width, and Skiko's `isLineEllipsized` says false for a line cut to «Reduced moti…»).
                assertTrue(
                    layouts.isNotEmpty() &&
                        layouts.all { it.getLineEnd(0, visibleEnd = true) == it.layoutInput.text.length },
                    "$name cut to an ellipsis: ${layouts.map {
                        it.getLineEnd(
                            0,
                            visibleEnd = true,
                        )
                    }} of ${name.length}",
                )
            }
            for (word in listOf("Dark", "Light", "Cyan", "Amber", "Violet")) {
                val b = onNodeWithText(word, ignoreCase = true).fetchSemanticsNode().boundsInRoot
                assertTrue(b.left >= 0f && b.right <= 390f && b.width > 20f, "$word at $b")
            }
            for (section in SampleSection.entries) {
                // Past the window's edge the row is swiped by finger, as on a phone, until the tab is whole.
                // Its place, not `boundsInRoot`, which clips a tab past the edge to nothing.
                fun tabSpan(): ClosedFloatingPointRange<Float> {
                    val n = onNodeWithText(section.title, ignoreCase = true).fetchSemanticsNode()
                    return n.positionInRoot.x..(n.positionInRoot.x + n.size.width)
                }
                repeat(6) {
                    val over = tabSpan().endInclusive - 390f
                    if (over > 0f) {
                        // Dragged by what lies past the edge and held before lifting, so the row does not fling on.
                        val by = minOf(over + 16f, 300f)
                        onNodeWithTag("section-tabs").performTouchInput {
                            down(Offset(right - 20f, centerY))
                            repeat(10) { moveBy(Offset(-by / 10f, 0f)) }
                            advanceEventTime(300)
                            up()
                        }
                        // Past the fling: a tap on a moving row stops it instead of choosing.
                        repeat(24) { mainClock.advanceTimeBy(125) }
                    }
                }
                val span = tabSpan()
                assertTrue(span.start >= 0f && span.endInclusive <= 390f, "${section.title} reached at $span")
                onNodeWithText(section.title, ignoreCase = true).performClick()
                repeat(4) { mainClock.advanceTimeBy(250) }
                onNodeWithTag("section-${section.name}").assertIsDisplayed()
                // A section's title is shown whole, not cut to an ellipsis.
                val layouts = mutableListOf<TextLayoutResult>()
                val _ =
                    onNodeWithText(section.title, ignoreCase = true, useUnmergedTree = true)
                        .fetchSemanticsNode()
                        .config
                        .getOrNull(SemanticsActions.GetTextLayoutResult)
                        ?.action
                        ?.invoke(layouts)
                assertTrue(layouts.isNotEmpty() && layouts.none { it.hasVisualOverflow }, "${section.title} cut")
            }
        }

    @Test
    fun `at a phone's width the open section's tab is in view (B-112)`() {
        for (section in SampleSection.entries) {
            runSkikoComposeUiTest(Size(412f, 915f), Density(1f)) {
                mainClock.autoAdvance = false
                setContent { FieldUiSample(initialSection = section) }
                repeat(8) { mainClock.advanceTimeBy(100) }
                // Its place, not `boundsInRoot`, which clips a tab past the edge to nothing.
                val n = onNodeWithText(section.title, ignoreCase = true).fetchSemanticsNode()
                val span = n.positionInRoot.x..(n.positionInRoot.x + n.size.width)
                assertTrue(span.start >= 0f && span.endInclusive <= 412f, "${section.title} opened at $span")
            }
        }
    }

    @Test
    fun `the pull to refresh demo ends its refresh by itself (B-78)`() =
        runSkikoComposeUiTest(Size(1280f, 3000f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Communication) }
            mainClock.advanceTimeBy(600)
            onNodeWithText("Pull down to refresh").performTouchInput {
                down(center)
                repeat(40) {
                    moveBy(Offset(0f, 8f))
                    advanceEventTime(16)
                }
                up()
            }
            repeat(5) { mainClock.advanceTimeBy(100) }
            onNodeWithText("Refreshing… done in 2 s").assertIsDisplayed()
            repeat(25) { mainClock.advanceTimeBy(100) }
            onNodeWithText("Pull down to refresh").assertIsDisplayed()
        }

    @Test
    fun `a bottom sheet's scrim covers the header too (B-62 F04)`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Containment) }
            mainClock.advanceTimeBy(600)

            fun headerLuma(): Double {
                val px = onNodeWithTag("sample-root").captureToImage().toPixelMap()
                var sum = 0.0
                // The header's band, left of the switches: the name and the ground around it.
                for (y in 4 until 60) for (x in 4 until 380) px[x, y].let { sum += it.red + it.green + it.blue }
                return sum / (56 * 376)
            }
            val before = headerLuma()
            onNodeWithText("Bottom sheet").performSemanticsAction(SemanticsActions.OnClick)
            repeat(8) { mainClock.advanceTimeBy(100) }
            val after = headerLuma()
            assertTrue(after < before * 0.8, "header luma $before → $after")
        }

    @Test
    fun `no section shows Cyrillic`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample() }
            mainClock.advanceTimeBy(100)
            val cyrillic = Regex("[\\u0400-\\u04FF]")
            for (section in SampleSection.entries) {
                onNodeWithText(section.title, ignoreCase = true).performClick()
                mainClock.advanceTimeBy(500)
                val words =
                    onAllNodes(
                        androidx.compose.ui.test
                            .isRoot(),
                    ).fetchSemanticsNodes()
                        .flatMap { root ->
                            generateSequence(
                                listOf(root),
                            ) { level -> level.flatMap { it.children }.ifEmpty { null } }.flatten()
                        }.flatMap { n ->
                            n.config
                                .getOrNull(SemanticsProperties.Text)
                                .orEmpty()
                                .map { it.text } +
                                n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                                listOfNotNull(n.config.getOrNull(SemanticsProperties.EditableText)?.text)
                        }
                assertTrue(words.isNotEmpty(), "${section.title} shows words")
                val russian = words.filter { cyrillic.containsMatchIn(it) }
                assertTrue(russian.isEmpty(), "${section.title} shows $russian")
            }
        }

    private fun ComposeUiTest.loadingNow(): Boolean =
        onNodeWithText("Load").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription) == "Loading"

    /** The determinate progress demo's values, the bar's and the ring's, as a reader is told them. */
    private fun ComposeUiTest.shares(): List<Float> =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.ProgressBarRangeInfo] }
            .filter { it != ProgressBarRangeInfo.Indeterminate }
            .map { it.current }

    @Test
    fun `the loading button ends its load by itself and loads again on a click (B-96)`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample() }
            mainClock.advanceTimeBy(500)
            assertTrue(loadingNow(), "loading as the page opens")
            repeat(30) { mainClock.advanceTimeBy(100) }
            assertTrue(!loadingNow(), "the load ended by itself")
            onNodeWithText("Load").performMouseInput { click() }
            mainClock.advanceTimeBy(200)
            assertTrue(loadingNow(), "a click loads it again")
            repeat(30) { mainClock.advanceTimeBy(100) }
            assertTrue(!loadingNow(), "and it ends again")
        }

    @Test
    fun `the progress demo fills to 60 percent and stops, at once under reduced motion (B-96)`() =
        runSkikoComposeUiTest(Size(1280f, 1400f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Communication) }
            mainClock.advanceTimeBy(1500)
            val mid = shares()
            assertTrue(mid.size == 2 && mid.all { it in 0.1f..0.5f }, "filling: $mid")
            repeat(20) { mainClock.advanceTimeBy(100) }
            assertTrue(shares().all { abs(it - 0.6f) < 1e-3f }, "stopped at 60 %: ${shares()}")
            repeat(30) { mainClock.advanceTimeBy(100) }
            assertTrue(shares().all { abs(it - 0.6f) < 1e-3f }, "and still: ${shares()}")
            onNodeWithText("Replay").performMouseInput { click() }
            mainClock.advanceTimeBy(500)
            assertTrue(shares().all { it < 0.3f }, "replayed: ${shares()}")
            // Reduced motion on during a run: it stands at its end at once, and a replay does not move.
            onNodeWithText("Reduced motion").performMouseInput { click() }
            mainClock.advanceTimeBy(100)
            assertTrue(shares().all { abs(it - 0.6f) < 1e-3f }, "reduced, at its end: ${shares()}")
            onNodeWithText("Replay").performMouseInput { click() }
            for (t in 0 until 10) {
                mainClock.advanceTimeBy(16)
                assertTrue(shares().all { abs(it - 0.6f) < 1e-3f }, "reduced, frame $t of a replay: ${shares()}")
            }
        }

    @Test
    fun `the snackbar rises at the window's bottom edge and goes by the kit's timer (B-96, B-102)`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Communication) }
            mainClock.advanceTimeBy(500)
            onNodeWithText("Show a snackbar").performMouseInput { click() }
            val clicked = mainClock.currentTime
            repeat(5) { mainClock.advanceTimeBy(100) }
            val shown = onNodeWithText("Settings restored", useUnmergedTree = true).fetchSemanticsNode()
            val block = shown.parent?.boundsInRoot ?: shown.boundsInRoot
            // The kit's 16 dp from the screen's bottom edge, centred: the window's, not a box's mid-page.
            assertTrue(abs(block.bottom - (window.height - 16f)) <= 4f, "its bottom at ${block.bottom}")
            assertTrue(abs(block.center.x - window.width / 2) <= 2f, "centred: $block")
            // With its action «Close», the kit's 10 s from the moment it stands in its place, then its 200 ms down. The
            // clock advances by whole frames: read its time.
            mainClock.advanceTimeBy(9_500 - (mainClock.currentTime - clicked))
            assertTrue(
                onAllNodes(hasText("Settings restored"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(),
                "still shown at 9.5 s",
            )
            mainClock.advanceTimeBy(1_200)
            assertTrue(
                onAllNodes(hasText("Settings restored"), useUnmergedTree = true).fetchSemanticsNodes().isEmpty(),
                "gone by itself after 10 s",
            )
        }

    /** Opened with the mouse, closed with Escape: the opener holds the keyboard's focus again (B-89 F-bottom-sheet-11). */
    private fun ComposeUiTest.closesBackTo(
        opener: SemanticsNodeInteraction,
        what: String,
    ) {
        opener.performMouseInput { click() }
        repeat(5) { mainClock.advanceTimeBy(100) }
        opener.assertIsNotFocused()
        onNodeWithTag("sample-root").performKeyInput { pressKey(Key.Escape) }
        repeat(6) { mainClock.advanceTimeBy(100) }
        assertTrue(opener.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true, "$what: back")
    }

    @Test
    fun `every overlay gives the focus back to its opener (B-96)`() {
        runSkikoComposeUiTest(Size(1280f, 1800f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Containment) }
            mainClock.advanceTimeBy(500)
            for (name in listOf("Dialog", "Bottom sheet", "Side sheet")) closesBackTo(onNodeWithText(name), name)
        }
        runSkikoComposeUiTest(Size(1280f, 1800f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Navigation) }
            mainClock.advanceTimeBy(500)
            closesBackTo(onNode(hasContentDescription("Menu")), "the bar's menu")
            closesBackTo(onNodeWithText("Modal drawer"), "Modal drawer")
        }
    }

    @Test
    fun `the dialog fades out as it fades in (B-96)`() =
        runSkikoComposeUiTest(Size(1280f, 1800f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Containment) }
            mainClock.advanceTimeBy(500)

            // The ground right of the page's groups, which only the scrim darkens.
            fun ground(): Float =
                onNodeWithTag(
                    "sample-root",
                ).captureToImage().toPixelMap()[1200, 1700].let { it.red + it.green + it.blue }
            val bare = ground()
            onNodeWithText("Dialog").performMouseInput { click() }
            repeat(5) { mainClock.advanceTimeBy(100) }
            val dimmed = ground()
            assertTrue(dimmed < bare * 0.8f, "the scrim: $bare → $dimmed")
            onNodeWithText("Cancel").performMouseInput { click() }
            val frames =
                (1..20).map {
                    mainClock.advanceTimeBy(16)
                    ground()
                }
            val values = listOf(dimmed) + frames
            val steps = values.zipWithNext { a, b -> b - a }
            assertTrue(steps.all { it <= (bare - dimmed) / 3 }, "no cut: ${values.map { "%.3f".format(it) }}")
            assertTrue(abs(values.last() - bare) < 0.03f, "the ground at the end: ${values.last()} of $bare")
            assertTrue(onAllNodes(hasText("Cancel")).fetchSemanticsNodes().isEmpty(), "it has left")
        }

    private fun ComposeUiTest.state(of: SemanticsNodeInteraction): ToggleableState? =
        of.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ToggleableState)

    @Test
    fun `a tap on a label turns its control (B-96)`() {
        runSkikoComposeUiTest(window, Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample() }
            mainClock.advanceTimeBy(300)
            // The kit's row is the switch, named by its label (B-108); the clicks land on the label's own words.
            val breathing = onNodeWithText("Breathing")
            val reduced = onNodeWithText("Reduced motion")
            assertEquals(ToggleableState.On, state(breathing))
            onNodeWithText("Breathing", useUnmergedTree = true).performMouseInput { click() }
            mainClock.advanceTimeBy(300)
            assertEquals(ToggleableState.Off, state(breathing), "a click on «Breathing»")
            assertEquals(ToggleableState.Off, state(reduced))
            onNodeWithText("Reduced motion", useUnmergedTree = true).performTouchInput { click() }
            mainClock.advanceTimeBy(300)
            assertEquals(ToggleableState.On, state(reduced), "a tap on «Reduced motion»")
        }
        runSkikoComposeUiTest(Size(1280f, 1800f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Containment) }
            mainClock.advanceTimeBy(300)
            onNodeWithText("Side sheet").performMouseInput { click() }
            repeat(5) { mainClock.advanceTimeBy(100) }
            val near = onNodeWithText("Only nearby")
            assertEquals(ToggleableState.On, state(near))
            onNodeWithText("Only nearby", useUnmergedTree = true).performMouseInput { click() }
            mainClock.advanceTimeBy(300)
            assertEquals(ToggleableState.Off, state(near), "a click on «Only nearby»")
        }
    }

    @Test
    fun `a long label leaves the header's switch its width (B-96)`() =
        runSkikoComposeUiTest(Size(300f, 100f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(300.dp, 100.dp)) {
                        Toggle("Reduce the motion of every component in the kit", false, {}, Modifier.testTag("row"))
                    }
                }
            }
            mainClock.advanceTimeBy(100)
            // The switch has no node of its own (the row is the control, B-108): the label leaves the switch's box of
            // 52 and its gap of 16 at the row's end, and the row stays in the window.
            val row = onNodeWithTag("row").fetchSemanticsNode().boundsInRoot
            val word =
                onNodeWithText("Reduce the motion of every component in the kit", useUnmergedTree = true)
                    .fetchSemanticsNode()
                    .boundsInRoot
            assertTrue(row.right <= 300f && row.width >= 52f, "the row at $row")
            assertTrue(
                word.right <= row.right - 52f - 16f + 0.5f,
                "the label at $word leaves the switch its box in $row",
            )
        }

    @Test
    fun `the bell carries the compact badge on its corner (B-96)`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Communication) }
            mainClock.advanceTimeBy(300)
            val bell = onNode(hasContentDescription("Notifications")).fetchSemanticsNode().boundsInRoot
            val badge = onNode(hasContentDescription("3")).fetchSemanticsNode().boundsInRoot
            // The page's bell: a 24 dp icon, the badge 16 tall, its end 10 past the bell's and its top 6 above it.
            assertEquals(24f, bell.width, 0.5f, "the bell itself: $bell")
            assertEquals(16f, badge.height, 0.5f, "the compact badge: $badge")
            assertEquals(bell.right + 10f, badge.right, 0.5f, "its end: $badge by $bell")
            assertEquals(bell.top - 6f, badge.top, 0.5f, "its top: $badge by $bell")
        }

    @Test
    fun `the password field shows no typed letter (B-96)`() =
        runSkikoComposeUiTest(window, Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.TextInputs) }
            mainClock.advanceTimeBy(300)
            val password = onAllNodes(hasSetTextAction())[1]
            password.performMouseInput { click() }
            mainClock.advanceTimeBy(200)
            password.performTextInput("hunter22")
            mainClock.advanceTimeBy(300)
            // What is drawn is the transformed text: the layout the field lays out, not the value it holds.
            val layouts = mutableListOf<TextLayoutResult>()
            val _ =
                password
                    .fetchSemanticsNode()
                    .config
                    .getOrNull(
                        SemanticsActions.GetTextLayoutResult,
                    )?.action
                    ?.invoke(layouts)
            val drawn =
                layouts
                    .single()
                    .layoutInput.text.text
            assertEquals(8, drawn.length, "drawn: $drawn")
            assertTrue(drawn.none { it.isLetterOrDigit() }, "drawn in clear: $drawn")
        }

    /** The list demo's rows by name: the card above it shows «Keyboard» too, so the list's are the last. */
    private fun ComposeUiTest.listed(name: String): Int = onAllNodes(hasText(name)).fetchSemanticsNodes().size - 1

    private fun ComposeUiTest.swipeAway(name: String) {
        onAllNodes(hasText(name)).fetchSemanticsNodes().size.let { n ->
            onAllNodes(hasText(name))[n - 1].performTouchInput {
                down(center)
                repeat(10) { moveBy(Offset(20f, 0f)) }
                up()
            }
        }
    }

    @Test
    fun `restore during a row's exit keeps that row (B-96)`() =
        runSkikoComposeUiTest(Size(1280f, 1800f), Density(1f)) {
            mainClock.autoAdvance = false
            setContent { FieldUiSample(initialSection = SampleSection.Containment) }
            mainClock.advanceTimeBy(300)
            // The control: let go, the row leaves and the app removes it.
            swipeAway("Speaker")
            repeat(15) { mainClock.advanceTimeBy(100) }
            assertEquals(0, listed("Speaker"), "a swiped row is deleted")
            // Pressed while «Keyboard» is still flying off: every device comes back, «Keyboard» included, for good,
            // and in place: below the list nothing is pulled up by more than the leaving row's closing place.
            val three = onNodeWithText("Restore").fetchSemanticsNode().positionInRoot.y
            swipeAway("Keyboard")
            mainClock.advanceTimeBy(160)
            onNodeWithText("Restore").performMouseInput { click() }
            val restoreAt =
                (1..20).map {
                    mainClock.advanceTimeBy(100)
                    onNodeWithText("Restore").fetchSemanticsNode().positionInRoot.y
                }
            assertTrue(restoreAt.all { it >= three - 60f }, "the page jumped from $three: $restoreAt")
            for (name in listOf("Headphones", "Keyboard", "Speaker", "Watch")) {
                assertEquals(1, listed(name), "$name restored")
            }
            // A row let go after the restore is deleted as ever.
            swipeAway("Watch")
            repeat(15) { mainClock.advanceTimeBy(100) }
            assertEquals(0, listed("Watch"), "a row swiped after the restore is deleted")
        }

    @Test
    fun `after a real scroll the first tap on «Bottom sheet» opens it (B-96)`() {
        val scrolls: List<Pair<String, ComposeUiTest.() -> Unit>> =
            listOf(
                "the mouse wheel" to {
                    repeat(25) {
                        onNodeWithTag("sample-root").performMouseInput {
                            moveTo(Offset(640f, 600f))
                            scroll(3f)
                        }
                    }
                },
                "a finger" to {
                    onNodeWithTag("sample-root").performTouchInput {
                        down(Offset(900f, 800f))
                        repeat(20) { moveBy(Offset(0f, -35f)) }
                        advanceEventTime(300)
                        up()
                    }
                },
            )
        for ((way, scroll) in scrolls) {
            runSkikoComposeUiTest(window, Density(1f)) {
                mainClock.autoAdvance = false
                setContent { FieldUiSample(initialSection = SampleSection.Containment) }
                mainClock.advanceTimeBy(500)
                scroll()
                // Once the page has come to rest: a tap before then lands where the button is not yet.
                repeat(10) { mainClock.advanceTimeBy(100) }
                val b = onNodeWithText("Bottom sheet").fetchSemanticsNode().boundsInRoot
                assertTrue(b.bottom <= window.height, "$way brought it in: $b")
                onNodeWithText("Bottom sheet").performTouchInput { click() }
                repeat(8) { mainClock.advanceTimeBy(100) }
                onNodeWithText("Connect").assertIsDisplayed()
            }
        }
    }
}
