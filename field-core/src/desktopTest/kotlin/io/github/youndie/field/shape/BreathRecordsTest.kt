package io.github.youndie.field.shape

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.FieldHostState
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.type.FieldLabel
import io.github.youndie.field.type.FieldLabelStats
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * B-86: a breath re-records the shapes it lights and nothing else. On a Pixel 6a every breath re-recorded the
 * page — every label, every control — because a shape's light pass shared the page's layer.
 */
@OptIn(ExperimentalTestApi::class)
class BreathRecordsTest {
    @Test
    fun `a breath redraws no node beside a lit shape, no label in one and nothing a source holds`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            var state: FieldHostState? = null
            var besideDraws = 0
            var insideDraws = 0
            setContent {
                FieldTheme {
                    FieldHost(Modifier.size(390.dp, 300.dp)) {
                        state = LocalFieldHost.current
                        // The source.
                        Box(Modifier.offset(16.dp, 100.dp).size(120.dp, 48.dp).fieldShape(selected = 1f))
                        // A shape in its light, with a label inside: its light pass redraws, its text does not.
                        Box(Modifier.offset(150.dp, 100.dp).size(120.dp, 48.dp).fieldShape()) {
                            FieldLabel("Beside", FieldTheme.typography.body, Modifier.align(Alignment.Center))
                        }
                        // A lit card's content: a node inside the source itself.
                        Box(Modifier.offset(16.dp, 160.dp).size(120.dp, 30.dp).fieldShape(selected = 1f)) {
                            Box(Modifier.size(20.dp).drawBehind { insideDraws++ })
                        }
                        // A node beside both, in the host's own layer.
                        Box(Modifier.offset(16.dp, 200.dp).size(40.dp).drawBehind { besideDraws++ })
                    }
                }
            }
            mainClock.advanceTimeBy(200)
            waitForIdle()
            val host = assertNotNull(state)
            val labels = FieldLabelStats.draws
            val beside = besideDraws
            val inside = insideDraws
            val frames = host.lightFrame.longValue
            mainClock.advanceTimeBy(1000)
            waitForIdle()
            assertTrue(
                host.lightFrame.longValue - frames >= 10,
                "the light ticked ${host.lightFrame.longValue - frames} times",
            )
            assertEquals(beside, besideDraws, "the node beside redrawn during a second of breathing")
            assertEquals(labels, FieldLabelStats.draws, "the label redrawn during a second of breathing")
            assertEquals(inside, insideDraws, "the lit shape's content redrawn during a second of breathing")
        }
}
