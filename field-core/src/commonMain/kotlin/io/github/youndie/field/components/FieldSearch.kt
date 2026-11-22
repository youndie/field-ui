package io.github.youndie.field.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.youndie.field.draw.color
import io.github.youndie.field.draw.rgb
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlin.math.roundToInt

/** components.json `search`: «высота 48», «значок 24, линия 2 с засечками». */
private const val HEIGHT = 48

/**
 * The page's search (R4-TextInputs, «Поиск»): the value row 28 tall 12 dp down, the icon 2 dp in and the text 34;
 * the line's top 46 dp down, the bottom of the 48; the clear button centred 14 dp from the line's end, its text
 * ending 36 dp before it.
 */
private const val VALUE_TOP = 12
private const val VALUE_H = 28
private const val ICON_START = 2
private const val TEXT_START = 34
private const val TEXT_END = 36
private const val CLEAR_CENTRE = 14
private const val LINE = 46

/** The suggestions stand 6 dp under the line (R4-TextInputs: the line ends at 824, the panel starts at 830). */
private const val SUGGESTIONS_GAP = 6

/** The line turns to the accent over 160 ms, as the text field's. */
private const val TURN_MS = 160

/**
 * A search bar (B-45; components.json `search`): 48 tall, the text field's line and ticks under a `search` icon and
 * the [query] in `type.body` — the [placeholder] muted while it is empty — and, while there is a query, a clear
 * button (`FieldStrings.clear`). Focused, the line and the icon are the accent.
 *
 * While it is focused and there are [suggestions], they grow out of the line as a list panel 6 dp under it, as wide
 * as the bar, over `field.merge` (at once under reduced motion); the first is highlighted. The arrow keys move the
 * highlight, Enter picks it — [onSuggestionClick] — or, with none, calls [onSearch]; Escape and a pick put the
 * suggestions away until the query changes. The focus stays in the bar.
 */
@Composable
public fun FieldSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    suggestions: List<String> = emptyList(),
    onSuggestionClick: (Int) -> Unit = {},
    onSearch: (String) -> Unit = {},
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    var away by remember { mutableStateOf(false) }
    var highlighted by remember { mutableIntStateOf(0) }
    var width by remember { mutableIntStateOf(0) }
    LaunchedEffect(query, suggestions) {
        away = false
        highlighted = 0
    }
    val open = focused && enabled && suggestions.isNotEmpty() && !away
    val reduced = FieldTheme.reducedMotion
    val eased by animateFloatAsState(
        if (open) 1f else 0f,
        tween(if (reduced) 0 else FieldTokens.Field.MERGE_MS.toInt(), easing = LinearEasing),
        label = "suggestions",
    )
    val grown = if (reduced) (if (open) 1f else 0f) else eased

    fun pick(i: Int) {
        away = true
        onSuggestionClick(i)
    }
    SearchBar(
        query,
        onQueryChange,
        modifier
            .onSizeChanged { width = it.width }
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.DirectionDown -> {
                        if (open) highlighted = (highlighted + 1) % suggestions.size
                        open
                    }

                    Key.DirectionUp -> {
                        if (open) highlighted = (highlighted - 1 + suggestions.size) % suggestions.size
                        open
                    }

                    Key.Enter, Key.NumPadEnter -> {
                        if (open && highlighted in suggestions.indices) pick(highlighted) else onSearch(query)
                        true
                    }

                    Key.Escape -> {
                        if (open) away = true
                        open
                    }

                    else -> {
                        false
                    }
                }
            },
        placeholder,
        enabled,
        source,
        onSearch,
    ) {
        if (grown > 0f) {
            val below = with(LocalDensity.current) { (HEIGHT + SUGGESTIONS_GAP).dp.roundToPx() }
            Popup(
                popupPositionProvider = remember(below) { UnderTop(below) },
                onDismissRequest = { away = true },
                properties = PopupProperties(focusable = false),
            ) {
                ComboList(
                    suggestions,
                    -1,
                    { pick(it) },
                    Modifier.growDown(grown),
                    width = with(LocalDensity.current) { width.toDp() },
                    highlighted = highlighted,
                )
            }
        }
    }
}

/** Grown to [share] of its height from its top, the rest clipped. */
private fun Modifier.growDown(share: Float): Modifier =
    clipToBounds().layout { m, c ->
        val p = m.measure(c)
        layout(p.width, (p.height * share).roundToInt()) { p.place(0, 0) }
    }

/** A popup at its anchor's start, [below] px under its top. */
private class UnderTop(
    val below: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset(anchorBounds.left, anchorBounds.top + below)
}

/** The search bar without its suggestions: for [FieldSearchBar] and its tests; [popup] stands at it. */
@Composable
internal fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier,
    placeholder: String?,
    enabled: Boolean,
    source: MutableInteractionSource,
    onSearch: (String) -> Unit = {},
    popup: @Composable () -> Unit = {},
) {
    val colors = FieldTheme.colors
    val typography = FieldTheme.typography
    val reduced = FieldTheme.reducedMotion
    val focused by source.collectIsFocusedAsState()
    val eased by animateFloatAsState(
        if (focused && enabled) 1f else 0f,
        tween(TURN_MS, easing = SmoothstepEasing),
        label = "line",
    )
    val fa = if (reduced) (if (focused && enabled) 1f else 0f) else eased
    val line =
        if (!enabled) {
            colors.disabled
        } else {
            colors.line
                .rgb()
                .mix(colors.accent.rgb(), fa.toDouble())
                .color()
        }
    val icon =
        if (!enabled) {
            colors.disabled
        } else {
            colors.muted
                .rgb()
                .mix(colors.accent.rgb(), fa.toDouble())
                .color()
        }
    FieldSelectionColors {
        BasicTextField(
            query,
            onQueryChange,
            modifier.fillMaxWidth(),
            enabled = enabled,
            textStyle = typography.body.copy(color = if (enabled) colors.text else colors.disabled),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
            singleLine = true,
            interactionSource = source,
            cursorBrush = SolidColor(colors.accent),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().height(HEIGHT.dp)) {
                    Box(Modifier.offset(x = ICON_START.dp, y = (VALUE_TOP + (VALUE_H - 24) / 2).dp)) {
                        FieldIcon(FieldIcons.Search, null, tint = icon)
                    }
                    Box(
                        Modifier
                            .offset(y = VALUE_TOP.dp)
                            .fillMaxWidth()
                            .height(VALUE_H.dp)
                            .padding(start = TEXT_START.dp, end = TEXT_END.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        // Focused, the page shows the caret alone (R4-TextInputs, «Фокус»).
                        if (query.isEmpty() && placeholder != null && !focused) {
                            BasicText(
                                placeholder,
                                style = typography.body.copy(color = if (enabled) colors.muted else colors.disabled),
                                maxLines = 1,
                                // A long placeholder ends in an ellipsis (B-89, F-text-field-05).
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                    if (query.isNotEmpty() && enabled) {
                        ClearButton({ onQueryChange("") }, Modifier.align(Alignment.TopEnd))
                    }
                    // The text field's line stands 50 down; this one 46.
                    Box(Modifier.offset(y = (LINE - 50).dp).fillMaxWidth().height(52.dp)) { FieldUnderline(line) }
                    popup()
                }
            },
        )
    }
}

/** The clear button: `close` in `color.muted` on a 48 dp target centred 14 dp from the line's end, no shape. */
@Composable
private fun ClearButton(
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val state = rememberFieldControlState()
    val touch = FieldTokens.Shape.TOUCH_MIN
    Box(
        modifier
            .offset(x = (touch / 2 - CLEAR_CENTRE).dp, y = (VALUE_TOP + VALUE_H / 2 - touch / 2).dp)
            .requiredSize(touch.dp)
            .fieldClickable(state, onClick, true, Role.Button)
            .fieldControlShape(state, radius = FieldTokens.Shape.RADIUS.dp, visible = false),
        contentAlignment = Alignment.Center,
    ) {
        FieldIcon(FieldIcons.Close, FieldTheme.strings.clear, tint = FieldTheme.colors.muted)
    }
}
