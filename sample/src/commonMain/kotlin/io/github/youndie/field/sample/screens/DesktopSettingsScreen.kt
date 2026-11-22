package io.github.youndie.field.sample.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldButton
import io.github.youndie.field.components.FieldButtonStyle
import io.github.youndie.field.components.FieldChip
import io.github.youndie.field.components.FieldNavItem
import io.github.youndie.field.components.FieldNavigationRail
import io.github.youndie.field.components.FieldPlainTooltip
import io.github.youndie.field.components.FieldSlider
import io.github.youndie.field.components.FieldTabs
import io.github.youndie.field.components.FieldTooltipBox
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldTheme

/**
 * The desktop's rail: its plate and line run the screen's height and end with it, its items stand 120 down (round 2,
 * D1–D3).
 */
@Composable
internal fun DesktopRail(
    sections: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = FieldTheme.colors
    // Above the rail's own items, the plate and the accent line it draws, so they reach the window's top.
    Box(Modifier.width(96.dp).height(120.dp).background(colors.surface)) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .width(2.dp)
                .fillMaxHeight()
                .background(colors.accent),
        )
    }
    FieldNavigationRail(
        listOf(
            FieldNavItem(sections[0], FieldIcons.Home),
            FieldNavItem(sections[1], FieldIcons.Search),
            FieldNavItem(sections[2], FieldIcons.Tune),
        ),
        selected,
        onSelect,
        // Under a padding, not an offset: an offset rail filled the screen's height from 116 down and ran 116 dp past
        // its bottom, into the next screen of the sample (B-89 F-screens-05).
        Modifier.padding(top = 116.dp).fillMaxHeight(),
    )
}

/**
 * The desktop's settings (round 2, D1): the rail, the title, and the phone's sections in two columns of 520 — the
 * theme and the network on the left, the notifications, the text size and the data on the right, Reset with its
 * tooltip. [resetTipShown] lays the tooltip where the page draws it, under Reset, without a mouse.
 */
@Composable
fun DesktopSettingsScreen(
    modifier: Modifier = Modifier,
    words: SettingsWords = SettingsWords(),
    resetTipShown: Boolean = false,
) {
    var theme by remember { mutableIntStateOf(1) }
    var wifi by remember { mutableStateOf(true) }
    var bluetooth by remember { mutableStateOf(true) }
    var airplane by remember { mutableStateOf(false) }
    val chips = remember { mutableStateListOf(true, false, true) }
    var size by remember { mutableFloatStateOf(0.6f) }
    var section by remember { mutableIntStateOf(2) }
    val colors = FieldTheme.colors
    // No ground of its own: the host's ground, which the light reaches, shows through (B-83).
    Box(modifier.fillMaxSize()) {
        DesktopRail(words.sections, section) { section = it }
        Box(Modifier.offset(128.dp, 48.dp).height(44.dp), contentAlignment = Alignment.CenterStart) {
            BasicText(words.title, style = FieldTheme.typography.display.copy(color = colors.text))
        }
        Column(Modifier.offset(128.dp, 128.dp).width(520.dp)) {
            Section(words.theme, 8.dp) { FieldTabs(words.themes, theme, { theme = it }, Modifier.fillMaxWidth()) }
            Box(Modifier.height(40.dp))
            Section(words.network, 0.dp) {
                SwitchRow(words.wifi, wifi, { wifi = it }, first = true)
                SwitchRow(words.bluetooth, bluetooth, { bluetooth = it }, over = true)
                SwitchRow(words.airplane, airplane, { airplane = it }, over = true)
            }
        }
        Column(Modifier.offset(712.dp, 128.dp).width(520.dp)) {
            Section(words.notifications, 5.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
        Column(Modifier.offset(712.dp, 248.dp).width(520.dp)) {
            Section(words.textSize, 0.dp) {
                Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
                    FieldSlider(size, { size = it }, Modifier.fillMaxWidth().wrapContentHeight(unbounded = true))
                }
            }
        }
        Column(Modifier.offset(712.dp, 352.dp).width(520.dp)) {
            Section(words.data, 10.dp) {
                Box(Modifier.height(44.dp)) {
                    Row(
                        Modifier.wrapContentHeight(unbounded = true),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FieldButton(words.actions[0], {}, Modifier.weight(1f), FieldButtonStyle.Tonal)
                        FieldButton(words.actions[1], {}, Modifier.weight(1f), FieldButtonStyle.Tonal)
                        if (resetTipShown) {
                            FieldButton(words.actions[2], {}, Modifier.weight(1f), FieldButtonStyle.Tonal)
                        } else {
                            FieldTooltipBox({ FieldPlainTooltip(words.resetTip) }, Modifier.weight(1f)) {
                                FieldButton(words.actions[2], {}, Modifier.fillMaxWidth(), FieldButtonStyle.Tonal)
                            }
                        }
                    }
                }
            }
        }
        if (resetTipShown) {
            FieldPlainTooltip(words.resetTip, Modifier.offset(976.dp, 440.dp).width(256.dp))
        }
    }
}
