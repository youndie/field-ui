package io.github.youndie.field.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.hoverable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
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

/**
 * The page's search (R4-TextInputs, «Поиск»; components.json `search`: «высота 48», «значок 24, линия 2 с засечками»):
 * the value row 28 tall 12 dp down, the icon 2 dp in and the text 34; the line's top 46 dp down, the bottom of the 48;
 * the clear button centred 14 dp from the line's end, its text ending 36 dp before it. At font scale 1; a larger font
 * grows the row and moves the line down (B-89, F-text-field-03).
 */
private const val VALUE_TOP = 12
private const val VALUE_H = 28
private const val ICON_START = 2
private const val TEXT_START = 34
private const val TEXT_END = 36
private const val CLEAR_CENTRE = 14
private const val LINE = 46

/** `type.body`'s line, the one the value row of 28 is drawn for. */
private val BODY_LINE = FieldTokens.Type.Body.lineHeight

private const val ICON_ID = "icon"
private const val VALUE_ID = "value"
private const val CLEAR_ID = "clear"
private const val LINE_ID = "line"

/** The suggestions stand 6 dp under the line (R4-TextInputs: the line ends at 824, the panel starts at 830). */
private const val SUGGESTIONS_GAP = 6

/** The line turns to the accent over 160 ms, as the text field's. */
private const val TURN_MS = 160

/**
 * A search bar (B-45; components.json `search`): 48 tall, the text field's line and ticks under a `search` icon and
 * the [query] in `type.body` — the [placeholder] muted while it is empty — and, while there is a query, a clear
 * button (`FieldStrings.clear`). Focused, the line and the icon are the accent, and the line lights its surroundings;
 * under a mouse it lights them faintly.
 *
 * While it is focused and there are [suggestions], they grow out of the line as a list panel 6 dp under it — over it
 * where the window has no room below —, as wide
 * as the bar, as the combo field's list grows — over `field.morph`, fading under reduced motion — and close back into
 * it, also when they run out; the first is highlighted. The arrow keys move the
 * highlight, Enter picks it — [onSuggestionClick] — or, with none, calls [onSearch]; Escape and a pick put the
 * suggestions away until the user changes the query — not when the app sets it, as a pick does. The focus stays in the
 * bar.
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
    LaunchedEffect(query, suggestions) { highlighted = 0 }
    val open = focused && enabled && suggestions.isNotEmpty() && !away
    // The panel is composed on while it closes (B-82), with the suggestions it last showed: when they run out — a letter
    // with no match, the clear button — it closes as it opened, rather than vanish with its rows (B-89, F-text-field-09).
    var mounted by remember { mutableStateOf(false) }
    LaunchedEffect(open) { if (open) mounted = true }
    // So does a pick: the query it sets changes the suggestions in the frame the panel starts to close, and the panel
    // closed with the picked word's matches in place of the rows it showed.
    val kept = remember { KeptSuggestions() }
    if (open) kept.list = suggestions
    val shown = if (open) suggestions else kept.list
    // It grows out of the line as the combo field's list does (B-71, B-77): a block from the line's edge over
    // `field.morph`, the rows fading in over its last 15 %; under reduced motion it fades (B-89, F-text-field-10).
    val line =
        with(LocalDensity.current) {
            FieldTokens.Shape.LINE.dp
                .roundToPx()
        }
    val growth = remember(line) { GrowSource(line) }

    fun pick(i: Int) {
        away = true
        onSuggestionClick(i)
    }
    SearchBar(
        query,
        // Only the user's own change of the query brings the suggestions back: a pick sets the query too, and the
        // suggestions opened again on the picked word's matches (B-89, F-text-field-07).
        {
            away = false
            onQueryChange(it)
        },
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
        if (open || mounted) {
            val below = with(LocalDensity.current) { SUGGESTIONS_GAP.dp.roundToPx() }
            Popup(
                popupPositionProvider = remember(below, growth) { UnderTop(below, growth) },
                // A press outside an open panel puts it away; outside a closing one — the bar focused again while the
                // panel shrinks after the blur — it is no dismissal, or the suggestions would not come back.
                onDismissRequest = { if (open) away = true },
                properties = PopupProperties(focusable = false),
            ) {
                GrowFromSource(growth, visible = open, onGone = { mounted = false }) {
                    ComboList(
                        shown,
                        -1,
                        { pick(it) },
                        width = with(LocalDensity.current) { width.toDp() },
                        highlighted = highlighted,
                    )
                }
            }
        }
    }
}

/** The suggestions the panel last showed, for its closing once they are gone. Read by composition only. */
private class KeptSuggestions {
    var list: List<String> = emptyList()
}

/**
 * A popup at its anchor's start, [below] px under its bottom — the bar's, as tall as its text needs — where it fits in
 * the window, else [below] px over its top, as the combo field's list (B-75; B-89, F-text-field-11: at the window's
 * bottom the window pushed it up over the bar and its query); the edge it grows from recorded in [growth].
 */
private class UnderTop(
    val below: Int,
    val growth: GrowSource,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val under = anchorBounds.bottom + below
        val y =
            if (under + popupContentSize.height <= windowSize.height) {
                under
            } else {
                (anchorBounds.top - below - popupContentSize.height).coerceAtLeast(0)
            }
        return IntOffset(anchorBounds.left, y).also { growth.record(anchorBounds, it) }
    }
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
    // Its line lights as the text field's: focused — open too — fully, under a mouse faintly (B-105).
    val hover = remember { MutableInteractionSource() }
    val light = lineLight(fa, hover, enabled)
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
    val row = VALUE_H - BODY_LINE + BODY_LINE * LocalDensity.current.fontScale
    // The query with its caret: typed, the caret is where the typing left it; set by the app — a pick — it stands at the
    // query's end, where it stood in the old query before (B-89, F-text-field-08: «K|ettle» after a pick from «K»).
    val text = rememberControlledText(query, onQueryChange, initialSelection = TextRange(query.length))
    val currentQuery by rememberUpdatedState(query)
    val currentSearch by rememberUpdatedState(onSearch)
    val onKeyboardAction = remember { KeyboardActionHandler { currentSearch(currentQuery) } }
    FieldSelectionColors {
        BasicTextField(
            text.state,
            modifier.fillMaxWidth().hoverable(hover, enabled),
            enabled = enabled,
            inputTransformation = text.input,
            textStyle = typography.body.copy(color = if (enabled) colors.text else colors.disabled),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = onKeyboardAction,
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = source,
            // The platform's caret in the accent, as the text field's (the designer's 43, B-105).
            cursorBrush = SolidColor(colors.accent),
            decorator =
                TextFieldDecorator { inner ->
                    Layout({
                        Box(Modifier.layoutId(ICON_ID)) { FieldIcon(FieldIcons.Search, null, tint = icon) }
                        Box(
                            Modifier
                                .layoutId(VALUE_ID)
                                .fillMaxWidth()
                                // The page's 28, its line of `type.body` scaled by the font.
                                .height(row.dp)
                                .padding(start = TEXT_START.dp, end = TEXT_END.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            // Focused, the page shows the caret alone (R4-TextInputs, «Фокус»).
                            if (query.isEmpty() && placeholder != null && !focused) {
                                BasicText(
                                    placeholder,
                                    style =
                                        typography.body
                                            .copy(color = if (enabled) colors.muted else colors.disabled),
                                    maxLines = 1,
                                    // A long placeholder ends in an ellipsis (B-89, F-text-field-05).
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            inner()
                        }
                        if (query.isNotEmpty() && enabled) {
                            ClearButton({ onQueryChange("") }, Modifier.layoutId(CLEAR_ID))
                        }
                        // The text field's line stands 50 down in its box of 52; this one 46.
                        Box(Modifier.layoutId(LINE_ID)) { FieldUnderline(line, light) }
                        popup()
                    }) { measurables, c ->
                        val loose = Constraints(maxWidth = c.maxWidth)
                        val valueP = measurables.first { it.layoutId == VALUE_ID }.measure(loose)
                        val width = if (c.hasBoundedWidth) c.maxWidth else valueP.width
                        val iconP = measurables.first { it.layoutId == ICON_ID }.measure(loose)
                        val clearP = measurables.firstOrNull { it.layoutId == CLEAR_ID }?.measure(loose)
                        val others =
                            measurables
                                .filter { it.layoutId == null }
                                .map { it.measure(loose) }
                        val top = VALUE_TOP.dp.roundToPx()
                        val lineTop = top + valueP.height + (LINE - VALUE_TOP - VALUE_H).dp.roundToPx()
                        val lineP =
                            measurables
                                .first { it.layoutId == LINE_ID }
                                .measure(Constraints.fixed(width, 52.dp.roundToPx()))
                        // The icon and the clear button stand centred on the value row.
                        val centre = top + valueP.height / 2f
                        layout(width, lineTop + 2.dp.roundToPx()) {
                            iconP.place(ICON_START.dp.roundToPx(), (centre - iconP.height / 2f).roundToInt())
                            valueP.place(0, top)
                            clearP?.place(
                                (width - CLEAR_CENTRE.dp.toPx() - clearP.width / 2f).roundToInt(),
                                (centre - clearP.height / 2f).roundToInt(),
                            )
                            lineP.place(0, lineTop - 50.dp.roundToPx())
                            others.forEach { it.place(0, 0) }
                        }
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
            .requiredSize(touch.dp)
            .fieldClickable(state, onClick, true, Role.Button)
            .fieldControlShape(state, radius = FieldTokens.Shape.RADIUS.dp, visible = false),
        contentAlignment = Alignment.Center,
    ) {
        FieldIcon(FieldIcons.Close, FieldTheme.strings.clear, tint = FieldTheme.colors.muted)
    }
}
