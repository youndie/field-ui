package io.github.youndie.field.sample.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.components.FieldButtonStyle
import io.github.youndie.field.components.FieldCard
import io.github.youndie.field.components.FieldCardPanel
import io.github.youndie.field.components.FieldDivider
import io.github.youndie.field.components.FieldTabs
import io.github.youndie.field.components.FieldVerticalScrollbar
import io.github.youndie.field.theme.FieldTheme

/** The words of the desktop's list: the phone's, a longer list, and the detail panel's first line. */
class DesktopListWords(
    val list: ListWords =
        ListWords(
            devices =
                listOf(
                    Device("Headphones", "Not connected"),
                    Device("Mouse", "Not connected"),
                    Device(
                        "Keyboard",
                        "Connected",
                        listOf(
                            "State" to "Connected",
                            "Battery" to "80 %",
                            "Layout" to "English",
                        ),
                    ),
                    Device("Living-room speaker", "Not connected"),
                    Device("Watch", "Not connected"),
                    Device("TV", "Not connected"),
                    Device("Printer", "Not connected"),
                    Device("Gamepad", "Not connected"),
                ),
        ),
)

/**
 * The desktop's list (round 2, D2): the rail, the title, the filter tabs, the devices as panels of 420 with the open
 * one set apart and selected, and beside them the detail panel — the selected block, the device's name, its details
 * over dividers, its actions — scrolled with the scrollbar when its content is taller than it. The page fuses the
 * selected row with the panel; the kit's rows do not fuse (B-26's departure).
 */
@Composable
fun DesktopListScreen(
    modifier: Modifier = Modifier,
    words: DesktopListWords = DesktopListWords(),
    initialOpen: Int = 2,
) {
    var filter by remember { mutableIntStateOf(0) }
    var open by remember { mutableIntStateOf(initialOpen) }
    var section by remember { mutableIntStateOf(0) }
    val list = words.list
    val devices = list.devices
    val colors = FieldTheme.colors
    val small = FieldTheme.typography.label.copy(fontWeight = FontWeight.Normal)
    // No ground of its own: the host's ground, which the light reaches, shows through (B-83).
    Box(modifier.fillMaxSize()) {
        DesktopRail(list.sections, section) { section = it }
        Box(Modifier.offset(128.dp, 48.dp).height(44.dp), contentAlignment = Alignment.CenterStart) {
            BasicText(list.title, style = FieldTheme.typography.display.copy(color = colors.text))
        }
        FieldTabs(list.filters, filter, { filter = it }, Modifier.offset(128.dp, 112.dp).width(420.dp))
        Column(Modifier.offset(128.dp, 184.dp).width(420.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val before = devices.take(open)
            val after = devices.drop(open + 1)
            // New panels for each device opened, as the phone's (B-89 F-screens-01).
            key(open) { if (before.isNotEmpty()) DevicePanel(before) { open = it } }
            FieldCardPanel(1, Modifier.fillMaxWidth(), rowHeight = 56.dp, selected = { true }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        devices[open].name,
                        style = FieldTheme.typography.body.copy(color = colors.text, fontWeight = FontWeight.Medium),
                    )
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(8.dp).background(colors.accent))
                    Spacer(Modifier.width(8.dp))
                    BasicText(devices[open].status, style = small.copy(color = colors.text))
                }
            }
            key(open) { if (after.isNotEmpty()) DevicePanel(after) { open = open + 1 + it } }
        }
        FieldCard(Modifier.offset(580.dp, 184.dp).size(652.dp, 472.dp), selected = true) {
            val scroll = rememberScrollState()
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    Box(Modifier.offset(16.dp, 8.dp).height(40.dp), contentAlignment = Alignment.CenterStart) {
                        BasicText(devices[open].name, style = FieldTheme.typography.headline.copy(color = colors.text))
                    }
                    // The details from 96 dp under the panel's top: the title's line of 40 and 40 more.
                    Spacer(Modifier.height(40.dp))
                    devices[open].details.forEach { (label, value) ->
                        Box(Modifier.offset(x = 16.dp).width(588.dp).height(48.dp)) {
                            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                BasicText(label, style = FieldTheme.typography.body.copy(color = colors.text))
                                EndText(value, FieldTheme.typography.body.copy(color = colors.text))
                            }
                            // The page's divider stands across the row's bottom edge, half a pixel each side: a layout
                            // offset would round to a pixel, a layer's translation does not.
                            FieldDivider(
                                Modifier.align(Alignment.BottomStart).graphicsLayer {
                                    translationY =
                                        0.5.dp.toPx()
                                },
                            )
                        }
                    }
                    Spacer(
                        Modifier.weight(1f, fill = false).height(380.dp - 80.dp - 48.dp * devices[open].details.size),
                    )
                    Box(Modifier.offset(x = 16.dp).height(44.dp)) {
                        Row(
                            Modifier.wrapContentHeight(unbounded = true),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FieldButton(list.disconnect, {}, Modifier.width(160.dp), FieldButtonStyle.Tonal)
                            FieldButton(list.forget, {}, Modifier.width(160.dp), FieldButtonStyle.Tonal)
                        }
                    }
                }
                // 6 dp from the panel's edge: past the content's padding of 16.
                FieldVerticalScrollbar(scroll, Modifier.align(Alignment.TopEnd).offset(x = 10.dp).fillMaxHeight())
            }
        }
    }
}
