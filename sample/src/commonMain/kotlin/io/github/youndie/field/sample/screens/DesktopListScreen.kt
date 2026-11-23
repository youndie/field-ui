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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.components.FieldButtonStyle
import io.github.youndie.field.components.FieldCard
import io.github.youndie.field.components.FieldCardPanel
import io.github.youndie.field.components.FieldDivider
import io.github.youndie.field.components.FieldTabs
import io.github.youndie.field.components.FieldVerticalScrollbar
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.roundToInt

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
 *
 * A tap on another device opens it (B-109): the detail panel shrinks into the open device's row as the tapped row parts
 * from its panel; then the old row joins its panel again as the detail panel grows from the new row to its place.
 */
@Composable
fun DesktopListScreen(
    modifier: Modifier = Modifier,
    words: DesktopListWords = DesktopListWords(),
    initialOpen: Int = 2,
) {
    var filter by remember { mutableIntStateOf(0) }
    val opening = rememberDeviceOpening(initialOpen)
    val open = opening.open
    var section by remember { mutableIntStateOf(0) }
    val list = words.list
    val devices = list.devices
    val colors = FieldTheme.colors
    val growth = opening.growth.value
    // No ground of its own: the host's ground, which the light reaches, shows through (B-83).
    Box(modifier.fillMaxSize()) {
        DesktopRail(list.sections, section) { section = it }
        Box(Modifier.offset(128.dp, 48.dp).height(44.dp), contentAlignment = Alignment.CenterStart) {
            BasicText(list.title, style = FieldTheme.typography.display.copy(color = colors.text))
        }
        FieldTabs(list.filters, filter, { filter = it }, Modifier.offset(128.dp, 112.dp).width(420.dp))
        // The list and the detail panel laid out together, so that the panel grows from the open row where the same
        // pass places it: read from the row's coordinates, it stood a frame where the row had been (B-109).
        Layout(
            {
                val before = devices.take(open)
                val after = devices.drop(open + 1)
                // New panels for each device opened, as the phone's (B-89 F-screens-01).
                key(open) {
                    if (before.isNotEmpty()) {
                        DevicePanel(
                            before,
                            opening.apartIn(0, open),
                            first = true,
                            turning = opening.wordsIn(0, open),
                            turned = opening.openWords,
                            openWords = { OpenRow(it) },
                        ) { opening.show(it) }
                    }
                }
                FieldCardPanel(
                    1,
                    Modifier.layoutId(OPEN_ROW).fillMaxWidth(),
                    rowHeight = DEVICE_ROW,
                    selected = { true },
                ) { OpenRow(devices[open]) }
                key(open) {
                    if (after.isNotEmpty()) {
                        DevicePanel(
                            after,
                            opening.apartIn(open + 1, devices.size),
                            last = true,
                            turning = opening.wordsIn(open + 1, devices.size),
                            turned = opening.openWords,
                            openWords = { OpenRow(it) },
                        ) {
                            opening.show(open + 1 + it)
                        }
                    }
                }
                FieldCard(Modifier.layoutId(DETAIL).testTag(OPEN_DEVICE_TAG), selected = true) {
                    DetailGrowingContent(
                        growth,
                        opening.words.value,
                        with(LocalDensity.current) {
                            Constraints.fixed(
                                (DETAIL_W - 2 * CARD_PADDING).dp.roundToPx(),
                                (DETAIL_H - 2 * CARD_PADDING).dp.roundToPx(),
                            )
                        },
                        { OpenRow(devices[open]) },
                    ) { DetailContent(devices[open], list) }
                }
            },
            Modifier.fillMaxSize(),
        ) { ms, c -> listAndDetail(ms, c, growth) }
    }
}

/** The detail panel's place: 580 in and 184 down, 652 × 472; the list's 128 in and 184 down, 420 wide (round 2, D2). */
private const val DETAIL_X = 580
private const val DETAIL_Y = 184
private const val DETAIL_W = 652
private const val DETAIL_H = 472
private const val LIST_X = 128
private const val LIST_Y = 184
private const val LIST_W = 420

/** The list's panels stand `card.gap` apart. */
private const val LIST_GAP = 12

/** components.json `card`: «отступ 16». */
private const val CARD_PADDING = 16

private const val OPEN_ROW = "open-row"
private const val DETAIL = "detail"

/**
 * The list as a column of its panels 12 apart at (128, 184), 420 wide, and the detail panel at [growth] of its way from
 * the open row to its place (B-109): its size and place from the row's to its own, smoothstep.
 */
private fun MeasureScope.listAndDetail(
    ms: List<Measurable>,
    c: Constraints,
    growth: Float,
): MeasureResult {
    val x0 = LIST_X.dp.roundToPx()
    val y0 = LIST_Y.dp.roundToPx()
    val gap = LIST_GAP.dp.roundToPx()
    val items = ms.filter { it.layoutId != DETAIL }
    val room = Constraints(maxWidth = LIST_W.dp.roundToPx(), maxHeight = (c.maxHeight - y0).coerceAtLeast(0))
    val placeables = items.map { it.measure(room) }
    val ys = IntArray(placeables.size)
    var y = 0
    placeables.forEachIndexed { i, p ->
        ys[i] = y
        y += p.height + gap
    }
    val row = items.indexOfFirst { it.layoutId == OPEN_ROW }
    val f = smoothstep(growth)
    val fromX = x0.toFloat()
    val fromY = (y0 + ys[row]).toFloat()
    val toX = DETAIL_X.dp.toPx()
    val toY = DETAIL_Y.dp.toPx()
    val w = (LIST_W + (DETAIL_W - LIST_W) * f).dp.roundToPx()
    val h = (DEVICE_ROW.value + (DETAIL_H - DEVICE_ROW.value) * f).dp.roundToPx()
    val detail = ms.first { it.layoutId == DETAIL }.measure(Constraints.fixed(w, h))
    return layout(c.maxWidth, c.maxHeight) {
        placeables.forEachIndexed { i, p -> p.place(x0, y0 + ys[i]) }
        detail.place((fromX + (toX - fromX) * f).roundToInt(), (fromY + (toY - fromY) * f).roundToInt())
    }
}

/** The open device's row: its name in 500, the accent mark and its status at the end. */
@Composable
internal fun OpenRow(device: Device) {
    val colors = FieldTheme.colors
    val small = FieldTheme.typography.label.copy(fontWeight = FontWeight.Normal)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            device.name,
            style = FieldTheme.typography.body.copy(color = colors.text, fontWeight = FontWeight.Medium),
        )
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(8.dp).background(colors.accent))
        Spacer(Modifier.width(8.dp))
        BasicText(device.status, style = small.copy(color = colors.text))
    }
}

/** The detail panel's content: the device's name, its details over dividers, its actions, scrolled when taller. */
@Composable
private fun DetailContent(
    device: Device,
    list: ListWords,
) {
    val colors = FieldTheme.colors
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.offset(16.dp, 8.dp).height(40.dp), contentAlignment = Alignment.CenterStart) {
                BasicText(device.name, style = FieldTheme.typography.headline.copy(color = colors.text))
            }
            // The details from 96 dp under the panel's top: the title's line of 40 and 40 more.
            Spacer(Modifier.height(40.dp))
            device.details.forEach { (label, value) ->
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
                Modifier.weight(1f, fill = false).height(380.dp - 80.dp - 48.dp * device.details.size),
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
