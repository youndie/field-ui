package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.engine.SwipeRow
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-24: the content pulled 32 dp with its arc, and refreshing at 48, against the Communication page. */
class FieldPullToRefreshTest {
    private val names = listOf("Наушники", "Клавиатура")

    @Test
    fun `both states match the Communication page in both themes`() {
        val results =
            listOf("Pulling", "Refreshing").flatMap { state ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compare("FieldPull_${state}_$mode") {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                Box(Modifier.offset(8.dp, 0.dp).width(300.dp)) {
                                    val pull = if (state == "Pulling") 32f else 48f
                                    val arc = if (state == "Pulling") 32f / 56f else 0.8f
                                    PullLayout(pull, arc, 0f) {
                                        PanelLayout(
                                            listOf(SwipeRow(), SwipeRow()),
                                            Double.NaN,
                                            48.dp,
                                            Modifier.width(300.dp),
                                            PanelStyle(disabledBlock = false, hoverTint = true, deletes = true),
                                        ) { i ->
                                            BasicText(
                                                names[i],
                                                style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("pull $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20: pulled (14–18 px), the arc at 32 / 56 = 0.571 where the page's dash is
         * 31.1 of 56.5, the round cap 0.02 of a turn apart, and the panel's joined corners (B-26); refreshing
         * (8–12 px), the arc's anti-aliasing and the same corners.
         */
        val KNOWN =
            mapOf(
                "FieldPull_Pulling_Dark" to 14,
                "FieldPull_Pulling_Light" to 18,
                "FieldPull_Refreshing_Dark" to 8,
                "FieldPull_Refreshing_Light" to 12,
            )
    }
}
