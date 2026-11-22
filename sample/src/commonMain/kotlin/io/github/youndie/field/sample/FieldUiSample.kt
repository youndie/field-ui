package io.github.youndie.field.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldSegmented
import io.github.youndie.field.components.FieldSwitch
import io.github.youndie.field.components.FieldTabs
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.sample.screens.usesControl
import io.github.youndie.field.theme.FieldAccent
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme

/** The kit's sections, as the design's component pages group the components, and the round-2 screens. */
enum class SampleSection(
    val title: String,
) {
    Actions("Actions"),
    Communication("Communication"),
    Containment("Containment"),
    Navigation("Navigation"),
    Selection("Selection"),
    TextInputs("Text inputs"),
    Screens("Screens"),
}

/**
 * The sample's root, shared by the desktop window and the browser (B-47): a header that switches the theme, the
 * accent, reduced motion and the light's breathing, the sections as tabs, and the section shown — every component
 * through the public API only, in English (research D13), on one medium (D5).
 */
@Composable
fun FieldUiSample(
    initialSection: SampleSection = SampleSection.Actions,
    initialMode: FieldMode = FieldMode.Dark,
) {
    var mode by remember { mutableStateOf(initialMode) }
    var accent by remember { mutableStateOf(FieldAccent.Cyan) }
    var reduced by remember { mutableStateOf(false) }
    var breathe by remember { mutableStateOf(true) }
    var section by remember { mutableIntStateOf(initialSection.ordinal) }
    FieldTheme(mode, accent, reducedMotion = reduced, breathe = breathe) {
        val colors = FieldTheme.colors
        val overlay = remember { OverlaySlot() }
        FieldHost(Modifier.fillMaxSize().background(colors.ground).testTag("sample-root")) {
            CompositionLocalProvider(LocalOverlaySlot provides overlay) {
                Box(Modifier.fillMaxSize()) {
                    // A phone's system bars and cut-out (B-57 F01): the ground and the light go under them, the
                    // controls do not. Zero on the desktop and in the browser.
                    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            // A phone's width (B-62): the switches on lines of their own, the sections scrolled sideways.
                            val compact = maxWidth < COMPACT_BELOW
                            Column {
                                Header(
                                    compact,
                                    mode,
                                    { mode = it },
                                    accent,
                                    { accent = it },
                                    reduced,
                                    { reduced = it },
                                    breathe,
                                ) {
                                    breathe = it
                                }
                                val titles = SampleSection.entries.map { it.title }
                                if (compact) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(
                                                rememberScrollState(),
                                            ).testTag("section-tabs"),
                                    ) {
                                        FieldTabs(
                                            titles,
                                            section,
                                            { section = it },
                                            Modifier.padding(horizontal = 16.dp).width(COMPACT_TAB * titles.size),
                                        )
                                    }
                                } else {
                                    FieldTabs(
                                        titles,
                                        section,
                                        { section = it },
                                        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                                    )
                                }
                            }
                        }
                        Box(Modifier.fillMaxSize().testTag("section-${SampleSection.entries[section].name}")) {
                            when (SampleSection.entries[section]) {
                                SampleSection.Actions -> ActionsSection()
                                SampleSection.Communication -> CommunicationSection()
                                SampleSection.Containment -> ContainmentSection()
                                SampleSection.Navigation -> NavigationSection()
                                SampleSection.Selection -> SelectionSection()
                                SampleSection.TextInputs -> TextInputsSection()
                                SampleSection.Screens -> ScreensSection()
                            }
                        }
                    }
                    // A section's overlays over the whole window, the header included (B-62 F04).
                    overlay.content?.invoke(this)
                }
            }
        }
    }
}

/** Where a section's page puts its overlays: the window's root, so a scrim covers the header too (B-62 F04). */
internal class OverlaySlot {
    var content: (@Composable BoxScope.() -> Unit)? by mutableStateOf(null)
}

internal val LocalOverlaySlot = staticCompositionLocalOf<OverlaySlot?> { null }

/** Below this width the header takes three lines and the sections scroll sideways (B-62). */
private val COMPACT_BELOW = 840.dp

/** A section's tab on a phone: wide enough for "Communication" in the label style. */
private val COMPACT_TAB = 128.dp

/** The sample's header: its name, the theme, the accent, reduced motion and the light's breathing. */
@Composable
private fun Header(
    compact: Boolean,
    mode: FieldMode,
    onMode: (FieldMode) -> Unit,
    accent: FieldAccent,
    onAccent: (FieldAccent) -> Unit,
    reduced: Boolean,
    onReduced: (Boolean) -> Unit,
    breathe: Boolean,
    onBreathe: (Boolean) -> Unit,
) {
    val colors = FieldTheme.colors
    val title = @Composable { BasicText("field-ui", style = FieldTheme.typography.title.copy(color = colors.text)) }
    val modes = @Composable { m: Modifier ->
        FieldSegmented(listOf("Dark", "Light"), mode.ordinal, { onMode(FieldMode.entries[it]) }, m)
    }
    val accents = @Composable { m: Modifier ->
        FieldSegmented(listOf("Cyan", "Amber", "Violet"), accent.ordinal, { onAccent(FieldAccent.entries[it]) }, m)
    }
    if (compact) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            title()
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                modes(Modifier.weight(2f))
                accents(Modifier.weight(3f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                // Half the line each at most, so a long label ends in an ellipsis instead of pushing a switch out.
                Toggle("Reduced motion", reduced, onReduced, Modifier.weight(1f, fill = false))
                Toggle("Breathing", breathe, onBreathe, Modifier.weight(1f, fill = false))
            }
        }
    } else {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            title()
            Spacer(Modifier.weight(1f))
            modes(Modifier.width(200.dp))
            accents(Modifier.width(300.dp))
            Toggle("Reduced motion", reduced, onReduced)
            Toggle("Breathing", breathe, onBreathe)
        }
    }
}

/**
 * A switch with its label before it. The label takes what the switch leaves, on one line, ending in an ellipsis when it
 * does not fit, so a long one never pushes the switch out (B-89 F-checks-switch-05); a tap on it turns the switch, as a
 * tap on a settings row does (F-checks-switch-04).
 */
@Composable
internal fun Toggle(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(
            label,
            Modifier.weight(1f, fill = false).usesControl { onChange(!checked) },
            style = FieldTheme.typography.label.copy(color = FieldTheme.colors.text),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // The label beside it is a text of its own: the switch is named by it.
        FieldSwitch(checked, onChange, Modifier.semantics { contentDescription = label })
    }
}
