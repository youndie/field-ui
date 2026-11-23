package io.github.youndie.field.sample.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.components.FieldButtonStyle
import io.github.youndie.field.components.FieldCard
import io.github.youndie.field.components.FieldCardPanel
import io.github.youndie.field.components.FieldNavItem
import io.github.youndie.field.components.FieldNavigationBar
import io.github.youndie.field.components.FieldTabs
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldTheme

/** A device of the list screens: its [name], its [status], and its details as label–value pairs. */
class Device(
    val name: String,
    val status: String,
    val details: List<Pair<String, String>> = emptyList(),
)

/** The words of the list screens, English by default (research D13). */
class ListWords(
    val title: String = "Devices",
    val filters: List<String> = listOf("All", "Nearby", "Mine"),
    val devices: List<Device> =
        listOf(
            Device("Headphones", "Not connected"),
            Device("Keyboard", "Connected", listOf("Battery" to "80 %", "Layout" to "English")),
            Device("Living-room speaker", "Not connected"),
            Device("Watch", "Not connected"),
            Device("TV", "Not connected"),
        ),
    val disconnect: String = "Disconnect",
    val forget: String = "Forget",
    val sections: List<String> = listOf("Home", "Search", "Settings"),
)

/**
 * The phone's list (round 2, S2): the title, the filter tabs, and the devices as cards grown into panels, the
 * [ListWords.devices] one open, set apart and selected, its details and actions inside; a tap on another opens it: its
 * row parts from its panel and grows into the card, as the open one shrinks back into its row and joins its panel
 * (B-109).
 */
@Composable
fun ListScreen(
    modifier: Modifier = Modifier,
    words: ListWords = ListWords(),
    initialOpen: Int = 1,
) {
    var filter by remember { mutableIntStateOf(0) }
    val opening = rememberDeviceOpening(initialOpen)
    val open = opening.open
    var section by remember { mutableIntStateOf(0) }
    val devices = words.devices
    val colors = FieldTheme.colors
    // No ground of its own: the host's ground, which the light reaches, shows through (B-83).
    Box(modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 52.dp)) {
            Box(Modifier.height(40.dp), contentAlignment = Alignment.CenterStart) {
                BasicText(words.title, style = FieldTheme.typography.headline.copy(color = colors.text))
            }
            Spacer(Modifier.height(20.dp))
            FieldTabs(words.filters, filter, { filter = it }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val before = devices.take(open)
                val after = devices.drop(open + 1)
                // The panels around the open device are new for each one opened: composed by position, the panel under
                // it gained or lost rows, and the kit grew a row in that arrived nowhere (B-89 F-screens-01).
                key(open) {
                    if (before.isNotEmpty()) {
                        DevicePanel(before, opening.apartIn(0, open), first = true) { opening.show(it) }
                    }
                }
                OpenDevice(devices[open], words, opening)
                key(open) {
                    if (after.isNotEmpty()) {
                        DevicePanel(after, opening.apartIn(open + 1, devices.size), last = true) {
                            opening.show(open + 1 + it)
                        }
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

/** The open device's card, the desktop's detail panel: for tests. */
internal const val OPEN_DEVICE_TAG = "open-device"

/** A closed device's row is 56 dp: its words 24 dp tall, 16 dp in from its top and bottom. */
internal val DEVICE_ROW = 56.dp
private val DEVICE_ROW_CONTENT = 24.dp

/**
 * Closed devices as one panel of rows of 56: the name in `type.body`, the status at the end, muted off the fill. The
 * row at [apart], if any, stands apart and selected: a device opening or closing (B-109); [first] and [last] say the
 * panel begins or ends the list, where a row set apart leaves its outer gap out. The row at [turning] shows its words
 * [turned] of the way to [openWords], the open row's, if the screen has such.
 */
@Composable
internal fun DevicePanel(
    devices: List<Device>,
    apart: Int = -1,
    first: Boolean = false,
    last: Boolean = false,
    modifier: Modifier = Modifier,
    turning: Int = -1,
    turned: Float = 0f,
    openWords: (@Composable (Device) -> Unit)? = null,
    onOpen: (Int) -> Unit,
) {
    FieldCardPanel(
        devices.size,
        modifier
            .fillMaxWidth()
            .outerGapLeftOut(
                devices.size,
                DEVICE_ROW,
                top = first && apart == 0,
                bottom =
                    last && apart == devices.lastIndex,
            ),
        rowHeight = DEVICE_ROW,
        selected = { it == apart },
        separated = { it == apart },
        onClick = onOpen,
    ) { i ->
        val look = if (i == turning && openWords != null) turned.coerceIn(0f, 1f) else 0f
        when {
            look <= 0f -> {
                DeviceRow(devices[i])
            }

            look >= 1f -> {
                openWords!!(devices[i])
            }

            else -> {
                Box(Modifier.graphicsLayer { alpha = 1f - look }) { DeviceRow(devices[i]) }
                Box(Modifier.graphicsLayer { alpha = look }) { openWords!!(devices[i]) }
            }
        }
    }
}

/** A closed device's words: its name in `type.body`, its status at the end, muted off the fill. */
@Composable
internal fun DeviceRow(device: Device) {
    val colors = FieldTheme.colors
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(device.name, style = FieldTheme.typography.body.copy(color = colors.text))
        // Muted at rest; the text colour while the row is pressed or dragged onto the accent fill (B-64).
        EndText(
            device.status,
            FieldTheme.typography.label.copy(
                color = if (FieldTheme.onAccentFill) colors.text else colors.muted,
                fontWeight = FontWeight.Normal,
            ),
        )
    }
}

/**
 * The open device: a selected card, its name in 18 / 24 · 500 with the accent mark and status, its details, its actions.
 * While it opens or closes it grows from its row's 56 dp, or shrinks into it, showing the row's words at that end.
 */
@Composable
internal fun OpenDevice(
    device: Device,
    words: ListWords,
    opening: DeviceOpening,
) {
    val colors = FieldTheme.colors
    val small = FieldTheme.typography.label.copy(fontWeight = FontWeight.Normal)
    // The card's own least height, 88, gives way to the row's 56 it grows from; at rest it is taller than both.
    FieldCard(Modifier.fillMaxWidth().heightIn(min = DEVICE_ROW).testTag(OPEN_DEVICE_TAG), selected = true) {
        GrowingContent(opening.growth.value, opening.words.value, DEVICE_ROW_CONTENT, { DeviceRow(device) }) {
            OpenDeviceContent(device, words, colors, small)
        }
    }
}

@Composable
private fun OpenDeviceContent(
    device: Device,
    words: ListWords,
    colors: FieldColors,
    small: TextStyle,
) {
    Column {
        Row(
            Modifier.fillMaxWidth().height(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                device.name,
                style =
                    FieldTheme.typography.body.copy(
                        color = colors.text,
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Medium,
                    ),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(8.dp).background(colors.accent))
                BasicText(device.status, style = small.copy(color = colors.text, textAlign = TextAlign.End))
            }
        }
        Spacer(Modifier.height(16.dp))
        device.details.forEach { (label, value) ->
            Row(
                Modifier.fillMaxWidth().height(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // On the selected card's accent fill every word is the text colour (B-64).
                BasicText(label, style = small.copy(color = colors.text))
                EndText(value, small.copy(color = colors.text))
            }
        }
        Spacer(Modifier.height(4.dp))
        // The page's buttons of 44, their targets of 48 standing 2 dp over and under.
        Box(Modifier.height(44.dp)) {
            Row(Modifier.wrapContentHeight(unbounded = true), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldButton(words.disconnect, {}, Modifier.weight(1f), FieldButtonStyle.Tonal)
                FieldButton(words.forget, {}, Modifier.weight(1f), FieldButtonStyle.Tonal)
            }
        }
    }
}

/**
 * A text ending at its row's end, where the page's flex row ends it: at a fraction of a pixel, which a text box
 * placed at a whole pixel misses by up to one.
 */
@Composable
internal fun RowScope.EndText(
    text: String,
    style: TextStyle,
) {
    BasicText(text, Modifier.weight(1f), style = style.copy(textAlign = TextAlign.End), maxLines = 1)
}
