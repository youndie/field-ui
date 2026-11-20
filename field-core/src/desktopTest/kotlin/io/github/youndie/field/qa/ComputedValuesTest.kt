package io.github.youndie.field.qa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.components.FieldCardPanel
import io.github.youndie.field.components.FieldCarousel
import io.github.youndie.field.components.FieldCircularProgress
import io.github.youndie.field.components.FieldComboField
import io.github.youndie.field.components.FieldDatePicker
import io.github.youndie.field.components.FieldDateRangePicker
import io.github.youndie.field.components.FieldLinearProgress
import io.github.youndie.field.components.FieldList
import io.github.youndie.field.components.FieldNavItem
import io.github.youndie.field.components.FieldNavigationBar
import io.github.youndie.field.components.FieldNavigationDrawer
import io.github.youndie.field.components.FieldNavigationRail
import io.github.youndie.field.components.FieldRangeSlider
import io.github.youndie.field.components.FieldSearchBar
import io.github.youndie.field.components.FieldSegmented
import io.github.youndie.field.components.FieldSlider
import io.github.youndie.field.components.FieldSplitButton
import io.github.youndie.field.components.FieldTabs
import io.github.youndie.field.components.FieldTimePicker
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldDate
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * B-53: the values an app computes and hands the kit — NaN, out of range, an inverted range, nothing to show, an index
 * past the end, the calendar's edges. A case passes when it composes and draws a few frames without throwing.
 */
@OptIn(ExperimentalTestApi::class)
class ComputedValuesTest {
    private val nav = listOf(FieldNavItem("Home", FieldIcons.Home), FieldNavItem("Search", FieldIcons.Search))

    private val cases: List<Pair<String, @Composable () -> Unit>> =
        listOf(
            "LinearProgress NaN" to { FieldLinearProgress(Float.NaN) },
            "LinearProgress -1" to { FieldLinearProgress(-1f) },
            "LinearProgress 2" to { FieldLinearProgress(2f) },
            "CircularProgress NaN" to { FieldCircularProgress(Float.NaN) },
            "CircularProgress 2" to { FieldCircularProgress(2f) },
            "Button progress NaN" to { FieldButton("Save", {}, loading = true, progress = Float.NaN) },
            "Slider NaN" to { FieldSlider(Float.NaN, {}) },
            "Slider out of range" to { FieldSlider(5f, {}) },
            "Slider empty range" to { FieldSlider(0.5f, {}, valueRange = 1f..1f) },
            "Slider steps -1" to { FieldSlider(0.5f, {}, steps = -1) },
            "Slider steps 1000" to { FieldSlider(0.5f, {}, steps = 1000) },
            "RangeSlider inverted" to { FieldRangeSlider(0.8f..0.2f, {}) },
            "RangeSlider NaN" to { FieldRangeSlider(Float.NaN..0.5f, {}) },
            "Segmented empty" to { FieldSegmented(emptyList(), 0, {}) },
            "Segmented index past the end" to { FieldSegmented(listOf("A", "B"), 5, {}) },
            "Segmented index -1" to { FieldSegmented(listOf("A", "B"), -1, {}) },
            "Tabs empty" to { FieldTabs(emptyList(), 0, {}) },
            "Tabs index past the end" to { FieldTabs(listOf("A", "B"), 7, {}) },
            "NavigationBar empty" to { FieldNavigationBar(emptyList(), 0, {}) },
            "NavigationBar index past the end" to { FieldNavigationBar(nav, 9, {}) },
            "NavigationRail index -1" to { FieldNavigationRail(nav, -1, {}) },
            "NavigationDrawer empty" to { FieldNavigationDrawer(emptyList(), 0, {}) },
            "NavigationDrawer index past the end" to { FieldNavigationDrawer(nav, 4, {}) },
            "Carousel none" to { FieldCarousel(0) },
            "Carousel -1" to { FieldCarousel(-1) },
            "CardPanel none" to { FieldCardPanel(0) { BasicText("x") } },
            "List none" to { FieldList(emptyList<String>(), { it }) { BasicText(it) } },
            "List duplicate keys" to { FieldList(listOf("A", "A"), { it }) { BasicText(it) } },
            "ComboField empty" to { FieldComboField(emptyList(), 0, {}) },
            "ComboField index past the end" to { FieldComboField(listOf("A"), 3, {}) },
            "SplitButton no options" to { FieldSplitButton("Save", {}, emptyList(), {}) },
            "SearchBar empty suggestion" to { FieldSearchBar("K", {}, suggestions = listOf("")) },
            "DatePicker year 1" to { FieldDatePicker(FieldDate(1, 1, 1), {}, FieldDate(1, 1, 1), {}, {}) },
            "DatePicker year 9999" to { FieldDatePicker(FieldDate(9999, 12, 31), {}, FieldDate(9999, 12, 31), {}, {}) },
            "DatePicker leap day" to { FieldDatePicker(FieldDate(2024, 2, 29), {}, FieldDate(2024, 2, 29), {}, {}) },
            "DateRangePicker end before start" to {
                FieldDateRangePicker(
                    FieldDate(2026, 11, 24),
                    FieldDate(2026, 11, 17),
                    { _, _ -> },
                    FieldDate(2026, 11, 19),
                    {},
                    {},
                )
            },
            "TimePicker out of range" to { FieldTimePicker(31, -5, { _, _ -> }, {}, {}) },
            "TimePicker Int.MAX" to { FieldTimePicker(Int.MAX_VALUE, Int.MIN_VALUE, { _, _ -> }, {}, {}) },
        )

    @Test
    fun `computed values compose without throwing`() {
        val findings = mutableListOf<String>()
        for ((name, content) in cases) {
            try {
                runComposeUiTest {
                    mainClock.autoAdvance = false
                    setContent {
                        FieldTheme {
                            FieldHost(
                                Modifier.fillMaxSize(),
                            ) { Box(Modifier.size(400.dp, 600.dp)) { content() } }
                        }
                    }
                    repeat(6) { mainClock.advanceTimeBy(100) }
                }
            } catch (e: Throwable) {
                findings += "$name | ${e::class.simpleName}: ${e.message?.lineSequence()?.firstOrNull()?.take(120)}"
            }
        }
        findings.forEach { println("computed $it") }
        // Pinned until B-60 (F04–F07) lets NaN through: a finding fixed fails this test until its line goes too.
        val known = setOf("LinearProgress NaN", "CircularProgress NaN", "Slider NaN", "RangeSlider NaN")
        assertEquals(known, findings.map { it.substringBefore(" | ") }.toSet(), findings.joinToString("\n"))
    }
}
