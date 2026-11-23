package io.github.youndie.field.qa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.state.ToggleableState
import io.github.youndie.field.components.FieldAssistChip
import io.github.youndie.field.components.FieldBadge
import io.github.youndie.field.components.FieldBadgedBox
import io.github.youndie.field.components.FieldBottomAppBar
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.components.FieldButtonGroup
import io.github.youndie.field.components.FieldCard
import io.github.youndie.field.components.FieldCardPanel
import io.github.youndie.field.components.FieldCarousel
import io.github.youndie.field.components.FieldCheckbox
import io.github.youndie.field.components.FieldChip
import io.github.youndie.field.components.FieldCircularProgress
import io.github.youndie.field.components.FieldComboField
import io.github.youndie.field.components.FieldDatePicker
import io.github.youndie.field.components.FieldDateRangePicker
import io.github.youndie.field.components.FieldDivider
import io.github.youndie.field.components.FieldExtendedFab
import io.github.youndie.field.components.FieldFab
import io.github.youndie.field.components.FieldFabMenu
import io.github.youndie.field.components.FieldFabMenuItem
import io.github.youndie.field.components.FieldFilterChip
import io.github.youndie.field.components.FieldIconButton
import io.github.youndie.field.components.FieldIconToggleButton
import io.github.youndie.field.components.FieldInputChip
import io.github.youndie.field.components.FieldLinearProgress
import io.github.youndie.field.components.FieldList
import io.github.youndie.field.components.FieldLoadingIndicator
import io.github.youndie.field.components.FieldNavItem
import io.github.youndie.field.components.FieldNavigationBar
import io.github.youndie.field.components.FieldNavigationDrawer
import io.github.youndie.field.components.FieldNavigationRail
import io.github.youndie.field.components.FieldPlainTooltip
import io.github.youndie.field.components.FieldRadio
import io.github.youndie.field.components.FieldRangeSlider
import io.github.youndie.field.components.FieldRichTooltip
import io.github.youndie.field.components.FieldSearchBar
import io.github.youndie.field.components.FieldSectionHeader
import io.github.youndie.field.components.FieldSegmented
import io.github.youndie.field.components.FieldSideSheet
import io.github.youndie.field.components.FieldSlider
import io.github.youndie.field.components.FieldSnackbar
import io.github.youndie.field.components.FieldSplitButton
import io.github.youndie.field.components.FieldSuggestionChip
import io.github.youndie.field.components.FieldSwitch
import io.github.youndie.field.components.FieldTabs
import io.github.youndie.field.components.FieldTextField
import io.github.youndie.field.components.FieldTimePicker
import io.github.youndie.field.components.FieldToggleButton
import io.github.youndie.field.components.FieldToolbar
import io.github.youndie.field.components.FieldTopAppBar
import io.github.youndie.field.components.FieldTriStateCheckbox
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldDate

/** One subject of the QA sweeps (B-53): a name and the component composed with [text] wherever it takes words. */
internal class Subject(
    val name: String,
    val content: @Composable (text: String) -> Unit,
)

private val nav =
    listOf(
        FieldNavItem("Home", FieldIcons.Home),
        FieldNavItem("Search", FieldIcons.Search),
        FieldNavItem("Settings", FieldIcons.Tune),
    )
private val today = FieldDate(2026, 11, 19)

/** Every public component of the kit with no overlay of its own, each as an app would place it. */
internal val kitSubjects: List<Subject> =
    listOf(
        Subject("Button") { FieldButton(it, {}) },
        Subject("IconButton") { FieldIconButton(FieldIcons.Edit, it, {}) },
        Subject("ToggleButton") { FieldToggleButton(true, {}, it) },
        Subject("IconToggleButton") { FieldIconToggleButton(true, {}, FieldIcons.Edit, it) },
        Subject("Segmented") { FieldSegmented(listOf(it, "B", "C"), 0, {}) },
        Subject("Tabs") { FieldTabs(listOf(it, "B", "C"), 1, {}) },
        Subject("ButtonGroup") { FieldButtonGroup(listOf(it, "B"), {}) },
        Subject("SplitButton") { FieldSplitButton(it, {}, listOf("A", "B"), {}) },
        Subject("Fab") { FieldFab(FieldIcons.Add, it, {}) },
        Subject("ExtendedFab") { FieldExtendedFab(it, FieldIcons.Add, {}) },
        Subject("FabMenu") { FieldFabMenu(true, {}, listOf(FieldFabMenuItem(it, FieldIcons.Edit, {}))) },
        Subject("Badge") { FieldBadge(it) },
        Subject("BadgedBox") { FieldBadgedBox({ FieldBadge(it) }) { BasicText("x") } },
        Subject("LinearProgress") { FieldLinearProgress(0.4f) },
        Subject("CircularProgress") { FieldCircularProgress(0.4f) },
        Subject("LoadingIndicator") { FieldLoadingIndicator() },
        Subject("Snackbar") { FieldSnackbar(it, actionLabel = "Undo", onAction = {}) },
        Subject("PlainTooltip") { FieldPlainTooltip(it) },
        Subject("RichTooltip") { FieldRichTooltip(it, it, action = "OK") },
        Subject("Card") { FieldCard(it, subtitle = it) },
        Subject("CardPanel") { t -> FieldCardPanel(2) { BasicText(t) } },
        Subject("List") { t -> FieldList(listOf(t, "B"), { it }) { BasicText(it) } },
        Subject("Carousel") { t -> FieldCarousel(4, label = { t }) },
        Subject("Divider") { FieldDivider() },
        Subject("SectionHeader") { FieldSectionHeader(it) },
        Subject("SideSheet") { t -> FieldSideSheet(t, onClose = {}) { BasicText(t) } },
        Subject(
            "TopAppBar",
        ) { t -> FieldTopAppBar(t, navigationIcon = { FieldIconButton(FieldIcons.Menu, "Menu", {}) }) },
        Subject(
            "NavigationBar",
        ) { t -> FieldNavigationBar(listOf(FieldNavItem(t, FieldIcons.Home)) + nav.drop(1), 0, {}) },
        Subject(
            "NavigationRail",
        ) { t -> FieldNavigationRail(listOf(FieldNavItem(t, FieldIcons.Home)) + nav.drop(1), 0, {}) },
        Subject(
            "NavigationDrawer",
        ) { t ->
            FieldNavigationDrawer(listOf(FieldNavItem(t, FieldIcons.Home)) + nav.drop(1), 0, {
            }, title = t)
        },
        Subject("BottomAppBar") { t ->
            FieldBottomAppBar({
                FieldIconButton(FieldIcons.Edit, t, {})
            }, fabIcon = FieldIcons.Add)
        },
        Subject("Toolbar") { t -> FieldToolbar { FieldIconButton(FieldIcons.Edit, t, {}) } },
        Subject("Checkbox") { FieldCheckbox(true, {}) },
        Subject("TriStateCheckbox") { FieldTriStateCheckbox(ToggleableState.Indeterminate, {}) },
        Subject("Radio") { FieldRadio(true, {}) },
        Subject("Switch") { FieldSwitch(true, {}) },
        Subject("Chip") { FieldChip(true, {}, it) },
        Subject("FilterChip") { FieldFilterChip(true, {}, it) },
        Subject("AssistChip") { FieldAssistChip(it, FieldIcons.Add, {}) },
        Subject("InputChip") { FieldInputChip(it, {}) },
        Subject("SuggestionChip") { FieldSuggestionChip(it, {}) },
        Subject("Slider") { FieldSlider(0.5f, {}) },
        Subject("RangeSlider") { FieldRangeSlider(0.2f..0.8f, {}) },
        Subject("ComboField") { FieldComboField(listOf(it, "B"), 0, {}, label = it) },
        Subject("DatePicker") { FieldDatePicker(FieldDate(2026, 11, 24), {}, today, {}, {}) },
        Subject("DateRangePicker") {
            FieldDateRangePicker(FieldDate(2026, 11, 17), FieldDate(2026, 11, 24), { _, _ -> }, today, {}, {})
        },
        Subject("TimePicker") { FieldTimePicker(10, 30, { _, _ -> }, {}, {}) },
        Subject("TimePicker12") { FieldTimePicker(21, 30, { _, _ -> }, {}, {}, twelveHour = true) },
        Subject("TextField") { FieldTextField(it, {}, label = it, helper = it) },
        Subject("SearchBar") { FieldSearchBar(it, {}, placeholder = it) },
    )

/** Holds a subject where a sweep puts it. */
@Composable
internal fun Place(
    modifier: androidx.compose.ui.Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier) { content() }
}
