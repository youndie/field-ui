package io.github.youndie.field.sample

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldAssistChip
import io.github.youndie.field.components.FieldBadge
import io.github.youndie.field.components.FieldBadgedBox
import io.github.youndie.field.components.FieldBottomAppBar
import io.github.youndie.field.components.FieldBottomSheet
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.components.FieldButtonGroup
import io.github.youndie.field.components.FieldButtonStyle
import io.github.youndie.field.components.FieldCard
import io.github.youndie.field.components.FieldCardPanel
import io.github.youndie.field.components.FieldCarousel
import io.github.youndie.field.components.FieldCheckbox
import io.github.youndie.field.components.FieldCheckboxRow
import io.github.youndie.field.components.FieldChip
import io.github.youndie.field.components.FieldChipRow
import io.github.youndie.field.components.FieldCircularProgress
import io.github.youndie.field.components.FieldComboField
import io.github.youndie.field.components.FieldDatePicker
import io.github.youndie.field.components.FieldDateRangePicker
import io.github.youndie.field.components.FieldDialog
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
import io.github.youndie.field.components.FieldListAction
import io.github.youndie.field.components.FieldLoadingIndicator
import io.github.youndie.field.components.FieldMenu
import io.github.youndie.field.components.FieldMenuItem
import io.github.youndie.field.components.FieldModalNavigationDrawer
import io.github.youndie.field.components.FieldModalSideSheet
import io.github.youndie.field.components.FieldNavItem
import io.github.youndie.field.components.FieldNavigationBar
import io.github.youndie.field.components.FieldNavigationDrawer
import io.github.youndie.field.components.FieldNavigationRail
import io.github.youndie.field.components.FieldPlainTooltip
import io.github.youndie.field.components.FieldPullToRefresh
import io.github.youndie.field.components.FieldRadio
import io.github.youndie.field.components.FieldRadioRow
import io.github.youndie.field.components.FieldRangeSlider
import io.github.youndie.field.components.FieldRichTooltip
import io.github.youndie.field.components.FieldSearchBar
import io.github.youndie.field.components.FieldSectionHeader
import io.github.youndie.field.components.FieldSegmented
import io.github.youndie.field.components.FieldSheetItem
import io.github.youndie.field.components.FieldSideSheet
import io.github.youndie.field.components.FieldSlider
import io.github.youndie.field.components.FieldSnackbar
import io.github.youndie.field.components.FieldSnackbarHost
import io.github.youndie.field.components.FieldSplitButton
import io.github.youndie.field.components.FieldSuggestionChip
import io.github.youndie.field.components.FieldSwitch
import io.github.youndie.field.components.FieldSwitchRow
import io.github.youndie.field.components.FieldTabs
import io.github.youndie.field.components.FieldTextField
import io.github.youndie.field.components.FieldTextFieldStatus
import io.github.youndie.field.components.FieldTimePicker
import io.github.youndie.field.components.FieldToggleButton
import io.github.youndie.field.components.FieldToolbar
import io.github.youndie.field.components.FieldTooltipBox
import io.github.youndie.field.components.FieldTopAppBar
import io.github.youndie.field.components.FieldTriStateCheckbox
import io.github.youndie.field.components.FieldVerticalScrollbar
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.sample.screens.DesktopFormScreen
import io.github.youndie.field.sample.screens.DesktopListScreen
import io.github.youndie.field.sample.screens.DesktopSettingsScreen
import io.github.youndie.field.sample.screens.FormScreen
import io.github.youndie.field.sample.screens.ListScreen
import io.github.youndie.field.sample.screens.SettingsScreen
import io.github.youndie.field.theme.FieldDate
import io.github.youndie.field.theme.FieldTheme
import kotlinx.coroutines.delay

/** The demo refresh's length: an app's load (B-78). */
private const val REFRESH_DEMO_MS = 2000L

/** A section's page: its groups in a scrolled column, and its overlays over it. */
@Composable
private fun Page(
    overlays: @Composable BoxScope.() -> Unit = {},
    groups: @Composable ColumnScope.() -> Unit,
) {
    val slot = LocalOverlaySlot.current
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(32.dp),
            content = groups,
        )
        if (slot == null) overlays()
    }
    if (slot != null) {
        // Handed to the window's root while the page is shown; taken back when another section replaces it.
        val current by rememberUpdatedState(overlays)
        DisposableEffect(slot) {
            val content: @Composable BoxScope.() -> Unit = { current() }
            slot.content = content
            onDispose { if (slot.content === content) slot.content = null }
        }
    }
}

/** A group of a section: its header and what it shows. */
@Composable
private fun Group(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.width(720.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FieldSectionHeader(title)
        content()
    }
}

/** A line of controls that wraps where the window is narrower than it, as on a phone (B-62). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Line(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun Caption(text: String) {
    BasicText(
        text,
        style = FieldTheme.typography.label.copy(color = FieldTheme.colors.muted, fontWeight = FontWeight.Normal),
    )
}

/** A demo's run: a load as an app's would be, after which it ends by itself (B-96, as the refresh's, B-78). */
private const val DEMO_RUN_MS = 3000

/** The determinate progress demo stops at the share the page draws: the linear one at 60 % (R4-Communication). */
private const val DEMO_SHARE = 0.6f

/**
 * A demo's value: from 0 to [to] over [DEMO_RUN_MS] each time [run] changes, and then still, so the demo ends by itself
 * instead of looping for good (B-96). Under reduced motion it stands at [to] at once, and turning reduced motion on
 * during a run puts it there: a demo does not keep moving.
 */
@Composable
private fun demoValue(
    run: Int,
    to: Float,
): Float {
    val reduced = FieldTheme.reducedMotion
    val now by rememberUpdatedState(reduced)
    val value = remember { Animatable(0f) }
    LaunchedEffect(run) {
        if (now) {
            value.snapTo(to)
        } else {
            value.snapTo(0f)
            value.animateTo(to, tween(DEMO_RUN_MS, easing = LinearEasing))
        }
    }
    LaunchedEffect(reduced) { if (reduced) value.snapTo(to) }
    return value.value
}

@Composable
internal fun ActionsSection() {
    Page {
        Group("Buttons") {
            Line {
                FieldButton("Filled", {})
                FieldButton("Tonal", {}, style = FieldButtonStyle.Tonal)
                FieldButton("Outlined", {}, style = FieldButtonStyle.Outlined)
                FieldButton("Text", {}, style = FieldButtonStyle.Text)
                FieldIconButton(FieldIcons.Edit, "Edit", {})
            }
            // A loading button is a light source, its breath a pulse through the medium: the field moves on its own. It
            // loads as an app's would, for a run, and ends with the swell; a click loads it again (B-96).
            var run by remember { mutableIntStateOf(0) }
            var loading by remember { mutableStateOf(true) }
            LaunchedEffect(run) {
                loading = true
                delay(DEMO_RUN_MS.toLong())
                loading = false
            }
            val share = demoValue(run, 1f)
            Line {
                FieldButton("With icon", {}, icon = FieldIcons.Add)
                FieldButton("Disabled", {}, enabled = false)
                FieldButton("Load", { run++ }, loading = loading, progress = if (loading) share else null)
            }
        }
        Group("Toggle buttons") {
            var on by remember { mutableStateOf(true) }
            var icon by remember { mutableStateOf(false) }
            Line {
                FieldToggleButton(on, { on = it }, "Pinned")
                FieldIconToggleButton(icon, { icon = it }, FieldIcons.Notifications, "Notifications")
            }
        }
        Group("Segmented, tabs and a group") {
            var seg by remember { mutableIntStateOf(0) }
            var tab by remember { mutableIntStateOf(1) }
            FieldSegmented(listOf("Day", "Week", "Month"), seg, { seg = it }, Modifier.width(320.dp))
            FieldTabs(listOf("All", "Nearby", "Mine"), tab, { tab = it }, Modifier.width(420.dp))
            FieldButtonGroup(listOf("Copy", "Paste", "Cut"), {})
        }
        Group("Split button") {
            FieldSplitButton("Save", {}, listOf("Save as…", "Save a copy"), {})
        }
        Group("Floating actions") {
            var collapsed by remember { mutableStateOf(false) }
            var menu by remember { mutableStateOf(false) }
            Line {
                FieldFab(FieldIcons.Add, "Create", {})
                FieldExtendedFab("Create", FieldIcons.Add, { collapsed = !collapsed }, expanded = !collapsed)
            }
            Box(Modifier.size(320.dp, 260.dp), contentAlignment = Alignment.BottomEnd) {
                FieldFabMenu(
                    menu,
                    { menu = it },
                    listOf(
                        FieldFabMenuItem("Photo", FieldIcons.Person, {}),
                        FieldFabMenuItem("Note", FieldIcons.Edit, {}),
                    ),
                    contentDescription = "Create",
                )
            }
        }
    }
}

@Composable
internal fun CommunicationSection() {
    var message by remember { mutableStateOf<String?>(null) }
    // The host fills the window, as an app gives it the screen: it rises from the window's bottom edge, not from a box
    // in the middle of the page over the next group's header (B-89 F-snackbar-05).
    Page(overlays = {
        // The kit's timer takes it away (10 s with an action), as do a swipe and Escape; «Close» or the button before
        // (B-96, B-102).
        FieldSnackbarHost(
            message,
            actionLabel = "Close",
            onAction = { message = null },
            onDismiss = { message = null },
        )
    }) {
        Group("Badges") {
            Line {
                FieldBadge("12")
                FieldBadge(null)
                // The compact badge on the bell itself, as the page draws it on an icon (R4-Communication): set on an
                // icon button, whose box is its 48 dp target, it floated 12 dp off the bell (B-89 F-badge-03).
                FieldBadgedBox(
                    { FieldBadge("3", compact = true) },
                ) { FieldIcon(FieldIcons.Notifications, "Notifications") }
            }
        }
        Group("Progress and loading") {
            // The determinate ones fill to the page's 60 % over a run and stop there; «Replay» runs them again (B-96).
            var run by remember { mutableIntStateOf(0) }
            val v = demoValue(run, DEMO_SHARE)
            FieldLinearProgress(v, Modifier.width(320.dp))
            FieldLinearProgress(null, Modifier.width(320.dp))
            Line {
                FieldCircularProgress(v)
                FieldCircularProgress(null)
                FieldLoadingIndicator()
                FieldButton("Replay", { run++ }, style = FieldButtonStyle.Text)
            }
        }
        Group("Snackbar") {
            FieldSnackbar("Network saved", actionLabel = "Undo", onAction = {})
            FieldButton(
                "Show a snackbar",
                { message = if (message == null) "Settings restored" else null },
                style = FieldButtonStyle.Tonal,
            )
        }
        Group("Tooltips") {
            Line {
                FieldTooltipBox({ FieldPlainTooltip("Restore the default settings") }) {
                    FieldButton("Hover me", {}, style = FieldButtonStyle.Tonal)
                }
                FieldTooltipBox({
                    FieldRichTooltip(
                        "Reset settings",
                        "Returns every value to its default. Devices stay.",
                        action = "Got it",
                    )
                }) { FieldIconButton(FieldIcons.Tune, "Reset settings", {}) }
            }
            FieldPlainTooltip("Restore the default settings")
            FieldRichTooltip("Reset settings", "Returns every value to its default. Devices stay.", action = "Got it")
        }
        Group("Pull to refresh") {
            var refreshing by remember { mutableStateOf(false) }
            // As an app's load would: the refresh ends by itself. The kit takes no pull while it refreshes, so a
            // demo waiting for a second pull never stopped (B-78).
            LaunchedEffect(refreshing) {
                if (refreshing) {
                    delay(REFRESH_DEMO_MS)
                    refreshing = false
                }
            }
            Box(Modifier.size(360.dp, 240.dp)) {
                FieldPullToRefresh(refreshing, { refreshing = true }) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Caption(if (refreshing) "Refreshing… done in 2 s" else "Pull down to refresh")
                        repeat(8) {
                            BasicText(
                                "Row ${it + 1}",
                                Modifier.height(32.dp),
                                style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ContainmentSection() {
    var dialog by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf(false) }
    var side by remember { mutableStateOf(false) }
    // Each overlay gives the keyboard's focus back to the button that opened it as it goes (B-89 F-bottom-sheet-11).
    val dialogOpener = remember { FocusRequester() }
    val sheetOpener = remember { FocusRequester() }
    val sideOpener = remember { FocusRequester() }
    Page(overlays = {
        // Composed always and given `open`, so it fades out as it fades in (B-89 F-dialog-07).
        FieldDialog(
            dialog,
            "Forget the device?",
            "Forget",
            { dialog = false },
            { dialog = false },
            text = "The keyboard will stop connecting by itself.",
            dismissLabel = "Cancel",
            returnFocus = dialogOpener,
        )
        FieldBottomSheet(sheet, { sheet = false }, returnFocus = sheetOpener) {
            FieldSheetItem("Connect", { sheet = false })
            FieldSheetItem("Rename", { sheet = false })
            FieldSheetItem("Forget", { sheet = false })
        }
        FieldModalSideSheet(side, { side = false }, "Filters", returnFocus = sideOpener) {
            var near by remember { mutableStateOf(true) }
            // The kit's row: a press anywhere in it checks the box (B-108).
            FieldCheckboxRow("Only nearby", near, { near = it }, Modifier.fillMaxWidth())
        }
    }) {
        Group("Cards") {
            var selected by remember { mutableStateOf(false) }
            Line {
                FieldCard(
                    "Keyboard",
                    Modifier.width(300.dp),
                    "Connected",
                    onClick = { selected = !selected },
                    selected = selected,
                )
                FieldCard("Watch", Modifier.width(300.dp), "Not connected", enabled = false)
            }
            FieldCardPanel(3, Modifier.width(420.dp), rowHeight = 56.dp, onClick = {}) { i ->
                BasicText(
                    listOf("Headphones", "Mouse", "Speaker")[i],
                    style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text),
                )
            }
        }
        Group("List, swipe a row to delete") {
            // A row let go flies off and only then is onDelete called (B-26). «Restore» pressed in that time keeps
            // every row listed, and the late onDelete of the row that was leaving is not obeyed: still listed, the kit
            // grows it back in its place (B-89 F-list-07). Under reduced motion a row leaves at once, so nothing can
            // be leaving when «Restore» is pressed.
            val reduced = FieldTheme.reducedMotion
            val items = remember { mutableStateListOf(*DEVICES) }
            var restored by remember { mutableIntStateOf(0) }
            var restoring by remember { mutableStateOf(false) }
            LaunchedEffect(restored) {
                delay(RESTORE_WINDOW_MS)
                restoring = false
            }
            FieldList(items, { it }, Modifier.width(420.dp), onClick = {}, onDelete = {
                if (!restoring) items.remove(it)
            }) { name ->
                BasicText(name, style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text))
            }
            FieldButton("Restore", {
                // In place: the rows still listed keep their keys, so nothing on the page moves but what comes back.
                DEVICES.forEachIndexed { i, name -> if (name !in items) items.add(i.coerceAtMost(items.size), name) }
                restoring = !reduced
                restored++
            }, style = FieldButtonStyle.Text)
        }
        Group("Carousel") {
            FieldCarousel(6, Modifier.width(720.dp), label = { "Item ${it + 1}" })
        }
        Group("Divider and section header") {
            FieldDivider()
            Caption("A divider of 1 dp; the section headers above are the kit's.")
        }
        Group("Side sheet") {
            Box(Modifier.size(720.dp, 260.dp)) {
                FieldSideSheet("Filters", Modifier.align(Alignment.TopEnd), onClose = {}) {
                    // The sheet's rows carry their own inset, as its title's 16.
                    Box(Modifier.padding(horizontal = 16.dp)) { Caption("Beside the content") }
                }
            }
        }
        Group("Overlays") {
            Line {
                FieldButton("Dialog", { dialog = true }, Modifier.focusRequester(dialogOpener), FieldButtonStyle.Tonal)
                FieldButton(
                    "Bottom sheet",
                    { sheet = true },
                    Modifier.focusRequester(sheetOpener),
                    FieldButtonStyle.Tonal,
                )
                FieldButton("Side sheet", { side = true }, Modifier.focusRequester(sideOpener), FieldButtonStyle.Tonal)
            }
        }
        Group("List, swipe a row open on its actions") {
            // A chat list, as a messenger's: a row swiped towards the start stays open on «Mute» and «Delete»; a tap
            // on one runs it and closes the row, Delete flies it off and removes the chat (B-117).
            val chats = remember { mutableStateListOf(*CHATS) }
            val muted = remember { mutableStateListOf<String>() }
            FieldList(
                chats,
                { it.first },
                Modifier.width(420.dp),
                onClick = {},
                onDelete = { chats.remove(it) },
                actions = { chat ->
                    val off = chat.first in muted
                    listOf(
                        FieldListAction(FieldIcons.Notifications, if (off) "Unmute" else "Mute") {
                            if (off) muted.remove(chat.first) else muted.add(chat.first)
                        },
                    )
                },
            ) { (name, last) ->
                val colors = FieldTheme.colors
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BasicText(name, style = FieldTheme.typography.body.copy(color = colors.text))
                        if (name in muted) {
                            BasicText(
                                "Muted",
                                style =
                                    FieldTheme.typography.label.copy(
                                        color = colors.text,
                                        fontWeight = FontWeight.Normal,
                                    ),
                            )
                        }
                    }
                    // Muted at rest; the text colour on the accent fill of a row held open (B-64).
                    BasicText(
                        last,
                        style =
                            FieldTheme.typography.label.copy(
                                color = if (FieldTheme.onAccentFill) colors.text else colors.muted,
                                fontWeight = FontWeight.Normal,
                            ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            FieldButton("Restore chats", {
                CHATS.forEachIndexed { i, chat -> if (chat !in chats) chats.add(i.coerceAtMost(chats.size), chat) }
            }, style = FieldButtonStyle.Text)
        }
    }
}

/** The list demo's devices, in their order. */
private val DEVICES = arrayOf("Headphones", "Keyboard", "Speaker", "Watch")

/** The chats of the «swipe a row open» list: a name and the last message. */
private val CHATS =
    arrayOf(
        "Anna" to "See you at seven by the station",
        "Design review" to "Mark: the new list looks right to me",
        "Grandma" to "Did you eat today?",
        "Leo" to "Sent a photo",
    )

/** The input chips of the «Chips» group, which their removes take away and «Restore chips» brings back. */
private val INPUTS = arrayOf("Keyboard", "Mouse", "Trackpad")

/**
 * How long after «Restore» a row's removal is not obeyed: longer than the kit's exit, `field.split` then `field.merge`
 * (240 + 200 ms), so a row let go before the press is kept, and short enough that one let go after it is deleted.
 */
private const val RESTORE_WINDOW_MS = 600L

@Composable
internal fun NavigationSection() {
    var drawer by remember { mutableStateOf(false) }
    val items =
        listOf(
            FieldNavItem("Home", FieldIcons.Home),
            // An item can carry a badge: a number, or the dot for a blank text (B-108).
            FieldNavItem("Search", FieldIcons.Search, badge = "3"),
            FieldNavItem("Settings", FieldIcons.Tune, badge = ""),
        )
    var bar by remember { mutableIntStateOf(0) }
    var rail by remember { mutableIntStateOf(1) }
    var nav by remember { mutableIntStateOf(0) }
    // The drawer opens from the bar's menu button or from «Modal drawer», and gives the focus back to the one that
    // opened it (B-89 F-bottom-sheet-11).
    val menuOpener = remember { FocusRequester() }
    val buttonOpener = remember { FocusRequester() }
    var opener by remember { mutableStateOf(menuOpener) }
    Page(overlays = {
        FieldModalNavigationDrawer(
            drawer,
            { drawer = false },
            items,
            nav,
            { nav = it },
            title = "Sections",
            returnFocus = opener,
        )
    }) {
        Group("Top app bar") {
            FieldTopAppBar(
                "Devices",
                Modifier.width(390.dp),
                navigationIcon = {
                    FieldIconButton(FieldIcons.Menu, "Menu", {
                        opener = menuOpener
                        drawer = true
                    }, Modifier.focusRequester(menuOpener))
                },
                actions = { FieldIconButton(FieldIcons.Search, "Search", {}) },
            )
        }
        Group("Navigation bar") { FieldNavigationBar(items, bar, { bar = it }, Modifier.width(390.dp)) }
        Group("Rail and drawer") {
            Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                FieldNavigationRail(items, rail, { rail = it })
                FieldNavigationDrawer(items, nav, { nav = it }, title = "Sections")
            }
            FieldButton("Modal drawer", {
                opener = buttonOpener
                drawer = true
            }, Modifier.focusRequester(buttonOpener), FieldButtonStyle.Tonal)
        }
        Group("Bottom app bar and toolbars") {
            FieldBottomAppBar(
                {
                    FieldIconButton(FieldIcons.Search, "Search", {})
                    FieldIconButton(FieldIcons.Edit, "Edit", {})
                    FieldIconButton(FieldIcons.Delete, "Delete", {})
                },
                Modifier.width(390.dp),
                fabIcon = FieldIcons.Add,
                fabContentDescription = "Create",
            )
            Line {
                FieldToolbar {
                    FieldIconButton(FieldIcons.Search, "Search", {})
                    FieldIconButton(FieldIcons.Edit, "Edit", {})
                    FieldIconButton(FieldIcons.MoreVert, "More", {})
                }
                FieldToolbar(vertical = true) {
                    FieldIconButton(FieldIcons.Search, "Search", {})
                    FieldIconButton(FieldIcons.Edit, "Edit", {})
                }
            }
        }
        Group("Scrollbar") {
            val scroll = rememberScrollState()
            Row(Modifier.size(360.dp, 200.dp)) {
                Column(Modifier.weight(1f).verticalScroll(scroll)) {
                    repeat(20) {
                        BasicText(
                            "Line ${it + 1}",
                            Modifier.height(28.dp),
                            style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text),
                        )
                    }
                }
                FieldVerticalScrollbar(scroll)
            }
        }
    }
}

@Composable
internal fun SelectionSection() {
    Page {
        Group("Checkbox and radio") {
            var a by remember { mutableStateOf(true) }
            var tri by remember { mutableStateOf(ToggleableState.Indeterminate) }
            var r by remember { mutableIntStateOf(0) }
            Line {
                FieldCheckbox(a, { a = it }, Modifier.semantics { contentDescription = "Remember me" })
                FieldTriStateCheckbox(
                    tri,
                    { tri = if (tri == ToggleableState.On) ToggleableState.Off else ToggleableState.On },
                    Modifier.semantics { contentDescription = "Select all" },
                )
                FieldCheckbox(false, null, Modifier.semantics { contentDescription = "Not available" }, enabled = false)
                FieldRadio(r == 0, { r = 0 }, Modifier.semantics { contentDescription = "2.4 GHz" })
                FieldRadio(r == 1, { r = 1 }, Modifier.semantics { contentDescription = "5 GHz" })
            }
        }
        Group("Switch") {
            var s by remember { mutableStateOf(true) }
            Line {
                FieldSwitch(s, { s = it }, Modifier.semantics { contentDescription = "Wi-Fi" })
                FieldSwitch(false, null, Modifier.semantics { contentDescription = "Airplane mode" }, enabled = false)
            }
        }
        Group("Settings rows, pressed as a whole") {
            var sw by remember { mutableStateOf(true) }
            var check by remember { mutableStateOf(false) }
            var band by remember { mutableIntStateOf(0) }
            Column(Modifier.width(360.dp)) {
                FieldSwitchRow("Bluetooth", sw, { sw = it }, Modifier.fillMaxWidth().height(56.dp))
                FieldSwitchRow("Airplane mode", false, {}, Modifier.fillMaxWidth().height(56.dp), enabled = false)
                FieldCheckboxRow("Connect automatically", check, { check = it }, Modifier.fillMaxWidth())
                Row {
                    FieldRadioRow("2.4 GHz", band == 0, { band = 0 }, Modifier.width(140.dp))
                    FieldRadioRow("5 GHz", band == 1, { band = 1 }, Modifier.width(140.dp))
                }
            }
        }
        Group("Chips") {
            var c by remember { mutableStateOf(true) }
            var f by remember { mutableStateOf(true) }
            Line {
                FieldChip(c, { c = !c }, "Vibration")
                FieldFilterChip(f, { f = !f }, "Nearby")
                FieldAssistChip("Add", FieldIcons.Add, {})
                FieldSuggestionChip("Speaker", {})
            }
            // Input chips the app removes: a chip fades and its place closes, the chips after it moving up (B-103).
            val inputs = remember { mutableStateListOf(*INPUTS) }
            Line {
                FieldChipRow(inputs, { it }) { name -> FieldInputChip(name, { inputs.remove(name) }) }
                FieldButton("Restore chips", {
                    INPUTS.forEachIndexed { i, name ->
                        if (name !in
                            inputs
                        ) {
                            inputs.add(i.coerceAtMost(inputs.size), name)
                        }
                    }
                }, style = FieldButtonStyle.Text)
            }
        }
        Group("Sliders") {
            var v by remember { mutableFloatStateOf(0.6f) }
            var range by remember { mutableStateOf(0.3f..0.7f) }
            FieldSlider(v, { v = it }, Modifier.width(320.dp))
            FieldRangeSlider(range, { range = it }, Modifier.width(320.dp))
        }
        Group("Menu and combo field") {
            var open by remember { mutableStateOf(false) }
            var choice by remember { mutableIntStateOf(0) }
            Line {
                Box {
                    FieldIconButton(FieldIcons.MoreVert, "More", { open = true })
                    FieldMenu(open, { open = false }) {
                        FieldMenuItem("Connect", { open = false })
                        FieldMenuItem("Rename", { open = false })
                        FieldMenuItem("Forget", { open = false }, enabled = false)
                    }
                }
                FieldComboField(listOf("Home", "Work", "Guest"), choice, {
                    choice = it
                }, Modifier.width(300.dp), label = "Network type")
            }
        }
        Group("Date and time") {
            var day by remember { mutableStateOf<FieldDate?>(FieldDate(2026, 11, 24)) }
            var start by remember { mutableStateOf<FieldDate?>(FieldDate(2026, 11, 17)) }
            var end by remember { mutableStateOf<FieldDate?>(FieldDate(2026, 11, 24)) }
            var hour by remember { mutableIntStateOf(10) }
            var minute by remember { mutableIntStateOf(30) }
            val today = FieldDate(2026, 11, 19)
            Line {
                FieldDatePicker(day, { day = it }, today, {}, {})
                FieldDateRangePicker(start, end, { a, b ->
                    start = a
                    end = b
                }, today, {}, {})
            }
            // The same time on the 24-hour clock and on the 12-hour one (B-109).
            Line {
                FieldTimePicker(hour, minute, { h, m ->
                    hour = h
                    minute = m
                }, {}, {})
                FieldTimePicker(hour, minute, { h, m ->
                    hour = h
                    minute = m
                }, {}, {}, twelveHour = true)
            }
        }
    }
}

@Composable
internal fun TextInputsSection() {
    Page {
        Group("Text fields") {
            var name by remember { mutableStateOf("Home") }
            var empty by remember { mutableStateOf("") }
            FieldTextField(
                name,
                {
                    name = it
                },
                Modifier.width(
                    320.dp,
                ),
                label = "Network name",
                helper = "Name available",
                status = FieldTextFieldStatus.Success,
            )
            FieldTextField(
                empty,
                { empty = it },
                Modifier.width(320.dp),
                label = "Password",
                placeholder = "At least 8 characters",
                // Masked, as the phone's form masks its password (B-89 F-text-field-15).
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
            )
            FieldTextField(
                "192.168.",
                {
                },
                Modifier.width(
                    320.dp,
                ),
                label = "Proxy",
                helper = "Not an address",
                status = FieldTextFieldStatus.Error,
            )
            FieldTextField("8080", {}, Modifier.width(320.dp), label = "Port", enabled = false)
        }
        Group("Search") {
            val all = listOf("Keyboard", "Keyboard Bluetooth", "Kettle", "Headphones")
            var query by remember { mutableStateOf("") }
            FieldSearchBar(
                query,
                { query = it },
                Modifier.width(320.dp),
                placeholder = "Search devices",
                suggestions =
                    if (query.isEmpty()) {
                        emptyList()
                    } else {
                        all.filter {
                            it.startsWith(
                                query,
                                ignoreCase = true,
                            )
                        }
                    },
                onSuggestionClick = { query = all.filter { a -> a.startsWith(query, ignoreCase = true) }[it] },
            )
        }
    }
}

@Composable
internal fun ScreensSection() {
    // The screens keep their own sizes, a phone's 390 × 844 and a desktop's 1280 × 800: a window narrower than
    // them scrolls them sideways rather than squeezing them.
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        Group("Phone") {}
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Box(Modifier.size(390.dp, 844.dp)) { SettingsScreen() }
            Box(Modifier.size(390.dp, 844.dp)) { ListScreen() }
            Box(Modifier.size(390.dp, 844.dp)) { FormScreen() }
        }
        Group("Desktop") {}
        listOf<@Composable () -> Unit>(
            { DesktopSettingsScreen() },
            { DesktopListScreen() },
            { DesktopFormScreen() },
        ).forEach { screen ->
            Box(Modifier.horizontalScroll(rememberScrollState())) { Box(Modifier.size(1280.dp, 800.dp)) { screen() } }
        }
        Caption("The round-2 screens, built from the public API only.")
    }
}
