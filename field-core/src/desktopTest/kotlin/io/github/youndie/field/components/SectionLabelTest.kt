package io.github.youndie.field.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.youndie.field.theme.FieldDate
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * B-67: every label the kit sets in `type.section` — the text field's and the combo field's, a section header, the
 * date and time pickers' titles — keeps the role's 0.08 em. The sheets' 0.06 was their mistake (the owner, B-58 #8,
 * #27), fixed on the pages of 2026-11-21.
 */
@OptIn(ExperimentalTestApi::class)
class SectionLabelTest {
    @Test
    fun `every section label keeps type section's tracking`() {
        runComposeUiTest {
            setContent {
                FieldTheme {
                    Column(Modifier.size(800.dp, 1400.dp)) {
                        FieldTextField("Home", {}, Modifier.width(300.dp), label = "Network name")
                        FieldComboField(listOf("Home", "Work"), 0, {}, Modifier.width(300.dp), label = "Network type")
                        FieldSectionHeader("Network", Modifier.width(300.dp))
                        FieldDatePicker(FieldDate(2026, 11, 24), {}, FieldDate(2026, 11, 19), {}, {})
                        FieldTimePicker(10, 30, { _, _ -> }, {}, {})
                    }
                }
            }
            val labels =
                onAllNodes(
                    androidx.compose.ui.test
                        .hasText("", substring = true),
                    useUnmergedTree = true,
                ).fetchSemanticsNodes()
                    .mapNotNull { n ->
                        val action =
                            n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return@mapNotNull null
                        val out = mutableListOf<TextLayoutResult>()
                        val _ = action(out)
                        val r = out.singleOrNull() ?: return@mapNotNull null
                        val text = n.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text } ?: ""
                        val st = r.layoutInput.style
                        if (st.fontWeight == FontWeight.Bold &&
                            st.fontSize.value == 12f
                        ) {
                            text to st.letterSpacing
                        } else {
                            null
                        }
                    }
            labels.forEach { println("section label $it") }
            val names = labels.map { it.first }.toSet()
            for (want in listOf("NETWORK NAME", "NETWORK TYPE", "NETWORK", "SELECT DATE", "SELECT TIME")) {
                assertEquals(true, want in names, "$want among $names")
            }
            for ((text, spacing) in labels) assertEquals(0.08.em, spacing, text)
        }
    }
}
