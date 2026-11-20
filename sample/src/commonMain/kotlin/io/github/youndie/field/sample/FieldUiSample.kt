package io.github.youndie.field.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldSegmented
import io.github.youndie.field.components.FieldSwitch
import io.github.youndie.field.components.FieldTabs
import io.github.youndie.field.host.FieldHost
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
        FieldHost(Modifier.fillMaxSize().background(colors.ground).testTag("sample-root")) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    BasicText("field-ui", style = FieldTheme.typography.title.copy(color = colors.text))
                    Spacer(Modifier.weight(1f))
                    FieldSegmented(
                        listOf("Dark", "Light"),
                        mode.ordinal,
                        { mode = FieldMode.entries[it] },
                        Modifier.width(200.dp),
                    )
                    FieldSegmented(
                        listOf("Cyan", "Amber", "Violet"),
                        accent.ordinal,
                        { accent = FieldAccent.entries[it] },
                        Modifier.width(300.dp),
                    )
                    Toggle("Reduced motion", reduced) { reduced = it }
                    Toggle("Breathing", breathe) { breathe = it }
                }
                FieldTabs(
                    SampleSection.entries.map { it.title },
                    section,
                    { section = it },
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                )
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
        }
    }
}

/** A switch with its label before it. */
@Composable
private fun Toggle(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(label, style = FieldTheme.typography.label.copy(color = FieldTheme.colors.text))
        // The label beside it is a text of its own: the switch is named by it.
        FieldSwitch(checked, onChange, Modifier.semantics { contentDescription = label })
    }
}
