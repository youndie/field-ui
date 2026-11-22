package io.github.youndie.field.sample.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.components.FieldButtonStyle
import io.github.youndie.field.components.FieldChip
import io.github.youndie.field.components.FieldDivider
import io.github.youndie.field.components.FieldNavItem
import io.github.youndie.field.components.FieldNavigationBar
import io.github.youndie.field.components.FieldSectionHeader
import io.github.youndie.field.components.FieldSlider
import io.github.youndie.field.components.FieldSwitch
import io.github.youndie.field.components.FieldTabs
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme

/**
 * The words of the settings screens, English by default (research D13). [chipWidths] are the chips' widths, or null
 * for a chip as wide as its label — the design's Russian sets the page's boxes of 108, 72 and 104.
 */
class SettingsWords(
    val title: String = "Settings",
    val theme: String = "Theme",
    val themes: List<String> = listOf("Light", "Dark", "Auto"),
    val network: String = "Network",
    val wifi: String = "Wi‑Fi",
    val bluetooth: String = "Bluetooth",
    val airplane: String = "Airplane mode",
    val notifications: String = "Notifications",
    val chips: List<String> = listOf("Vibration", "Sound", "Banners"),
    val chipWidths: List<Dp?> = listOf(null, null, null),
    val textSize: String = "Text size",
    val data: String = "Data",
    val actions: List<String> = listOf("Export", "Import", "Reset"),
    val sections: List<String> = listOf("Home", "Search", "Settings"),
    val resetTip: String = "Restore the default settings",
)

/** The phone's settings (round 2, S1): its state held here, as an app's screen would hold it. */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    words: SettingsWords = SettingsWords(),
) {
    var theme by remember { mutableIntStateOf(1) }
    var wifi by remember { mutableStateOf(true) }
    var bluetooth by remember { mutableStateOf(true) }
    var airplane by remember { mutableStateOf(false) }
    val chips = remember { mutableStateListOf(true, false, true) }
    var size by remember { mutableFloatStateOf(0.6f) }
    var section by remember { mutableIntStateOf(2) }
    // No ground of its own: the host's ground, which the light reaches, shows through (B-83).
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 52.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            BasicText(words.title, style = FieldTheme.typography.headline.copy(color = FieldTheme.colors.text))
            Section(words.theme, 8.dp) {
                FieldTabs(words.themes, theme, { theme = it }, Modifier.fillMaxWidth())
            }
            Section(words.network, 0.dp) {
                SwitchRow(words.wifi, wifi, { wifi = it }, first = true)
                SwitchRow(words.bluetooth, bluetooth, { bluetooth = it })
                SwitchRow(words.airplane, airplane, { airplane = it })
            }
            Section(words.notifications, 8.dp) {
                // The page's row of 40, its chips' targets of 48 standing 5 dp over it.
                Box(Modifier.height(40.dp)) {
                    Row(
                        Modifier.wrapContentHeight(Alignment.Top, unbounded = true).offset(y = (-5).dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        words.chips.forEachIndexed { i, label ->
                            FieldChip(
                                chips[i],
                                { chips[i] = !chips[i] },
                                label,
                                words.chipWidths[i]?.let { Modifier.width(it) } ?: Modifier,
                            )
                        }
                    }
                }
            }
            Section(words.textSize, 0.dp) {
                // The page's slider box of 44, the 48 dp target centred on it.
                Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
                    FieldSlider(size, { size = it }, Modifier.fillMaxWidth().wrapContentHeight(unbounded = true))
                }
            }
            Section(words.data, 8.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    words.actions.forEach { label ->
                        FieldButton(label, {}, Modifier.weight(1f), FieldButtonStyle.Tonal)
                    }
                }
            }
        }
        FieldNavigationBar(
            listOf(
                FieldNavItem(words.sections[0], FieldIcons.Home),
                FieldNavItem(words.sections[1], FieldIcons.Search),
                FieldNavItem(words.sections[2], FieldIcons.Tune),
            ),
            section,
            { section = it },
            Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** A section: its header, [gap] under it, its content. */
@Composable
internal fun Section(
    title: String,
    gap: Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column {
        FieldSectionHeader(title)
        Spacer(Modifier.height(gap))
        content()
    }
}

/**
 * A row of 56 with a label and a switch, a 1 dp divider over it but the first: inside the row's 56, as the phone's
 * page draws a row's top border, or [over] it, the row's content centred in the whole 56, as the desktop's draws it.
 */
@Composable
internal fun SwitchRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    first: Boolean = false,
    over: Boolean = false,
) {
    Box {
        Column {
            if (!first && !over) FieldDivider()
            Row(
                Modifier.fillMaxWidth().height(if (first || over) 56.dp else 55.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The label takes the row up to the switch's box, on one line, ending in an ellipsis when it does not
                // fit: without a weight a long one left the switch no width at all (B-89 F-screens-04). A tap on it
                // toggles the switch, as the engine's settings panel takes a tap anywhere in the row (F-screens-03).
                Box(
                    Modifier.weight(1f).fillMaxHeight().usesControl { onChange(!checked) },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText(
                        label,
                        style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // The page's switch box of 52, the track centred in it.
                Box(Modifier.width(52.dp), contentAlignment = Alignment.Center) {
                    FieldSwitch(
                        checked,
                        onChange,
                        Modifier.semantics {
                            contentDescription =
                                label
                        },
                    )
                }
            }
        }
        if (!first && over) FieldDivider()
    }
}

/**
 * A control's label that uses the control (B-89 F-screens-03, D14): a tap on it, on release, does [onTap] — what a tap
 * on the control does — and the mouse shows the hand over it. It takes no focus and adds no action for a reader, as the
 * control is already named by its label; it draws no press of its own and sends no wave, as the control's press is
 * read from the control's own clickable: what moves is the control turning.
 */
internal fun Modifier.usesControl(onTap: () -> Unit): Modifier =
    pointerHoverIcon(PointerIcon.Hand).pointerInput(onTap) { detectTapGestures(onTap = { onTap() }) }
