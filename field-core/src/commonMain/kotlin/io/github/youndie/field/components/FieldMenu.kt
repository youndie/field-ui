package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.youndie.field.host.FieldOverlay
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.shape.rememberHoverShown
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.hoverOverlay
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole

/** components.json `menu`: «ширина от 200, пункт 48», radius 2, «отступ 16». */
private const val MENU_MIN = 200
private const val ITEM = 48
private const val PADDING = 16

/**
 * An item's own rectangle stands 2 dp in and 2 dp down in its row of 48: a hovered item is tinted there, a pressed
 * one is a block 2 more in, and the keyboard's ring stands 4 inside it (R4-Selection, «Меню»).
 */
private const val ROW_SHIFT = 2
private const val PRESS_INSET = 2
private const val RING_INSET = 4

/** A menu's hovered item takes the pages' `--press` at 9 % (R4-Selection), where a list's row takes 6 %. */
private const val HOVER = 0.09f

/** The menu stands 4 dp over its anchor's bottom, its end at the anchor's end (R4-Selection: 1260 under a 48 at 1216). */
private const val OVER_ANCHOR = 4

/** The designer's 38 (B-100): a menu and a list stand at least `overlay.inset` from the window's edge. */
@Composable
internal fun overlayInsetPx(): Int =
    with(LocalDensity.current) {
        FieldTokens.Layers.OVERLAY_INSET.dp
            .roundToPx()
    }

/** [x] moved in so that [size] px from it stand at least [inset] px from either edge of [window] px, the start first. */
internal fun insetInWindow(
    x: Int,
    size: Int,
    window: Int,
    inset: Int,
): Int = x.coerceAtMost(window - inset - size).coerceAtLeast(inset)

/**
 * Where a popup [size] px tall stands: at [below] where it ends at least [inset] px over the window's bottom, else at
 * [above] — flipped over its source (B-75) — but never nearer the window's top than [inset].
 */
internal fun belowOrAbove(
    below: Int,
    above: Int,
    size: Int,
    window: Int,
    inset: Int,
): Int = if (below + size <= window - inset) below else above.coerceAtLeast(inset)

/**
 * A menu (B-41; components.json `menu`): a block at least 200 wide of [content] — [FieldMenuItem]s, 48 tall — that
 * opens in a popup from its anchor, the layout it is placed in: its end at the anchor's end, its top 4 dp over the
 * anchor's bottom, or above it where there is no room. The keyboard's focus moves into it; the arrow keys move along
 * its items; Escape, a press outside and a reader's «Dismiss» (B-99) call [onDismissRequest], and [returnFocus] — the
 * anchor's — takes the focus back when it closes. It grows out of its anchor over `field.morph`; under reduced motion
 * it fades in over `overlay.fade` (B-71). It stands at least `overlay.inset` (8 dp) from the window's edge (B-100).
 */
@Composable
public fun FieldMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    returnFocus: FocusRequester? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Composed on while it closes, until the growth has gone back into its source (B-82).
    var mounted by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) { if (expanded) mounted = true }
    if (!expanded && !mounted) return
    val over = with(LocalDensity.current) { OVER_ANCHOR.dp.roundToPx() }
    val line =
        with(LocalDensity.current) {
            FieldTokens.Shape.LINE.dp
                .roundToPx()
        }
    val source = remember(line) { GrowSource(line) }
    val inset = overlayInsetPx()
    Popup(
        popupPositionProvider = remember(over, inset) { AnchorEnd(over, inset, source) },
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = expanded),
    ) {
        DisposableEffect(returnFocus) { onDispose { returnFocus?.requestFocus() } }
        PopupKeys(expanded, onDismissRequest) {
            GrowFromSource(source, visible = expanded, onGone = { mounted = false }) {
                MenuPanel(modifier, content = content)
            }
        }
    }
}

/**
 * The keyboard in a popup: its focus moves in, onto a holder that draws nothing, so no ring shows until a key moves
 * it on; Escape lets the popup go; the arrow keys move along its items. Once the focus has left the holder it is no
 * longer focusable, so the arrows wrap from the last item to the first, not through a stop that shows nothing (B-89).
 */
@Composable
internal fun PopupKeys(
    open: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val holder = remember { FocusRequester() }
    var held by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(true) }
    // After a frame: the holder must be attached before it can take the focus.
    LaunchedEffect(Unit) {
        withFrameMillis { }
        holder.requestFocus()
    }
    // A reader's «Dismiss» does what Escape does, while it is open (B-99, the designer's 34).
    Box(
        Modifier
            .semantics {
                if (open) {
                    dismiss {
                        onDismissRequest()
                        true
                    }
                }
            }.menuKeys(onDismissRequest),
    ) {
        Box(
            Modifier
                .focusRequester(holder)
                .onFocusChanged {
                    if (it.isFocused) {
                        held = true
                    } else if (held) {
                        holding = false
                    }
                }.focusProperties { canFocus = holding }
                .focusable(),
        )
        content()
    }
}

@Composable
private fun Modifier.menuKeys(onDismissRequest: () -> Unit): Modifier {
    val focus = LocalFocusManager.current
    return onPreviewKeyEvent { e ->
        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (e.key) {
            Key.Escape -> {
                onDismissRequest()
                true
            }

            Key.DirectionDown -> {
                focus.moveFocus(FocusDirection.Next)
            }

            Key.DirectionUp -> {
                focus.moveFocus(FocusDirection.Previous)
            }

            else -> {
                false
            }
        }
    }
}

/**
 * A popup at its anchor's end, [over] px over its bottom, or above it where it does not fit below, [inset] px or more
 * from the window's edges; the anchor is its [source].
 */
private class AnchorEnd(
    val over: Int,
    val inset: Int,
    val source: GrowSource,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val h = popupContentSize.height
        val x =
            insetInWindow(anchorBounds.right - popupContentSize.width, popupContentSize.width, windowSize.width, inset)
        val y = belowOrAbove(anchorBounds.bottom - over, anchorBounds.top + over - h, h, windowSize.height, inset)
        return IntOffset(x, y).also { source.record(anchorBounds, it) }
    }
}

/** The menu's block and its items, without the popup: for [FieldMenu] and its tests. */
@Composable
internal fun MenuPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // An overlay: its surface and what it holds take light only from the sources inside it, never from the page
    // beneath (B-91). With no scrim, its waves go to the page under it (B-98).
    FieldOverlay(scrim = false) {
        Column(
            modifier
                .widthIn(min = MENU_MIN.dp)
                .width(androidx.compose.foundation.layout.IntrinsicSize.Max)
                .fieldShape(FieldShapeKind.Block, radius = FieldTokens.Shape.RADIUS.dp),
            content = content,
        )
    }
}

/**
 * An item of a [FieldMenu] (B-41): 48 tall, its [text] in `type.body` 16 dp in. Hovered by a mouse it is tinted,
 * pressed it is a block, focused from the keyboard it has the ring; not [enabled], its text is `color.disabled`.
 */
@Composable
public fun FieldMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState()
    val pressed by state.source.collectIsPressedAsState()
    val hovered by state.source.collectIsHoveredAsState()
    val focused by state.source.collectIsFocusedAsState()
    val tint = hoverOverlay(FieldTheme.mode, HOVER)
    // The tint comes and goes over `press.fade` (the designer's 27, B-107).
    val hover = rememberHoverShown(hovered && enabled)
    Box(
        modifier
            .fillMaxWidth()
            .height(ITEM.dp)
            .drawBehind {
                if (hover > 0f && !pressed) {
                    val s = ROW_SHIFT.dp.toPx()
                    drawRect(tint, Offset(s, s), Size(size.width - 2 * s, size.height), alpha = hover)
                }
            }.drawWithContent {
                drawContent()
                if (focused && enabled && !state.byPointer) {
                    val s = (ROW_SHIFT + RING_INSET).dp.toPx()
                    val top = (ROW_SHIFT + RING_INSET).dp.toPx()
                    drawRoundRect(
                        colors.focus,
                        Offset(s, top),
                        Size(size.width - 2 * s, size.height - 2 * RING_INSET.dp.toPx()),
                        CornerRadius(
                            FieldTokens.Shape.RADIUS.dp
                                .toPx(),
                        ),
                        style =
                            Stroke(
                                FieldTokens.Field.FOCUS_WIDTH.dp
                                    .toPx(),
                            ),
                    )
                }
            }.fieldClickable(state, onClick, enabled, Role.Button),
    ) {
        Box(
            Modifier
                .offset(y = ROW_SHIFT.dp)
                .fillMaxSize()
                .padding(horizontal = (ROW_SHIFT + PRESS_INSET).dp)
                .fieldControlShape(
                    state,
                    enabled = enabled,
                    kind = if (pressed) FieldShapeKind.Block else FieldShapeKind.Plain,
                    radius = FieldTokens.Shape.RADIUS.dp,
                    color = if (pressed) null else colors.surface,
                    visible = pressed,
                    ring = false,
                ),
        )
        BasicText(
            text,
            Modifier.align(Alignment.CenterStart).padding(start = PADDING.dp, end = PADDING.dp),
            style = FieldTheme.typography.body.copy(color = if (enabled) colors.text else colors.disabled),
            maxLines = 1,
        )
    }
}

/** The combo field's numbers, the text field's (B-44): its label row, value row, line and the 4 dp the value stands in. */
private const val VALUE_TOP = 20
private const val VALUE_H = 28
private const val FIELD_H = 52
private const val INSET = 4

/** The combo field's label: `type.section` as it is, 0.08 em (B-67). */
private val LABEL = FieldTokens.Type.Section

/** The list opens 6 dp under the field's line (R4-Selection: the line ends at 1612, the list starts at 1618). */
private const val LIST_GAP = 6

/**
 * A combo field (B-41; components.json `menu`, «поле со списком: линия с засечками и стрелкой»): a text field's
 * label, value, line and ticks with the arrow 4 dp from the right, which opens the [options] in a list panel under the
 * line, as wide as the field, the [selected] one marked with the check; picking one calls [onSelect] and closes it.
 * Open, the line is the accent, and it stays so while the list closes, going back with it (B-100); the keyboard's ring
 * stands round the value and the line. Disabled, the line and the
 * text are `color.disabled`. The list stands at least `overlay.inset` (8 dp) from the window's edge (B-100).
 */
@Composable
public fun FieldComboField(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableStateOf(0) }
    // A field disabled while its list is open lets the list go; enabled again, it stays closed.
    LaunchedEffect(enabled) { if (!enabled) open = false }
    val gap = with(LocalDensity.current) { (FIELD_H + LIST_GAP).dp.roundToPx() }
    val over = with(LocalDensity.current) { LIST_GAP.dp.roundToPx() }
    // The list grows out of the field's line (B-77).
    val line =
        with(LocalDensity.current) {
            FieldTokens.Shape.LINE.dp
                .roundToPx()
        }
    val source = remember(line) { GrowSource(line) }
    val inset = overlayInsetPx()
    // Composed on while the list closes (B-82).
    var mounted by remember { mutableStateOf(false) }
    LaunchedEffect(open) { if (open) mounted = true }
    // The designer's 28 (B-100): the field stays open while its list shows and fades with it as it closes.
    val motion = remember { Animatable(0f) }
    ComboField(
        options.getOrNull(selected).orEmpty(),
        label,
        open,
        enabled,
        { open = !open },
        modifier.onSizeChanged { width = it.width },
        openness = openerOpenness(open, mounted, motion.value),
    ) {
        // Inside the field, so the popup stands at it.
        if (open || mounted) {
            Popup(
                popupPositionProvider = remember(gap, over, inset) { BelowStart(gap, over, inset, source) },
                onDismissRequest = { open = false },
                properties = PopupProperties(focusable = open),
            ) {
                PopupKeys(open, { open = false }) {
                    // It grows out of the field (B-71).
                    GrowFromSource(source, visible = open, onGone = { mounted = false }, motion = motion) {
                        ComboList(
                            options,
                            selected,
                            { i ->
                                onSelect(i)
                                open = false
                            },
                            width = with(LocalDensity.current) { width.toDp() },
                        )
                    }
                }
            }
        }
    }
}

/**
 * The combo field's list: [gap] px under the field's top where it fits, else [over] px over it (B-75), [inset] px or
 * more from the window's edges (B-100).
 */
private class BelowStart(
    val gap: Int,
    val over: Int,
    val inset: Int,
    val source: GrowSource,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val h = popupContentSize.height
        val x = insetInWindow(anchorBounds.left, popupContentSize.width, windowSize.width, inset)
        val y = belowOrAbove(anchorBounds.top + gap, anchorBounds.top - over - h, h, windowSize.height, inset)
        return IntOffset(x, y).also { source.record(anchorBounds, it) }
    }
}

/**
 * How open a control that opens a list looks, 0..1 (the designer's 28, B-100): wholly while [open] — at once, on the
 * press —, and while its list closes, as far as the list's [motion] still is from its source, so the two go together;
 * closed once the list is gone ([mounted] false).
 */
internal fun openerOpenness(
    open: Boolean,
    mounted: Boolean,
    motion: Float,
): Float =
    when {
        open -> 1f
        mounted -> motion.coerceIn(0f, 1f)
        else -> 0f
    }

/**
 * The combo field itself, without its popup: for [FieldComboField] and its tests. [openness] takes the line and the
 * arrow from rest (0) to the accent (1); [open] by default.
 */
@Composable
internal fun ComboField(
    value: String,
    label: String?,
    open: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    openness: Float = if (open) 1f else 0f,
    popup: @Composable () -> Unit = {},
) {
    val colors = FieldTheme.colors
    val density = LocalDensity.current
    val state = rememberFieldControlState()
    val focused by state.source.collectIsFocusedAsState()
    val line =
        if (!enabled) {
            colors.disabled
        } else {
            lerp(colors.line, colors.accent, openness)
        }
    Box(
        modifier
            .fillMaxWidth()
            .height(FIELD_H.dp)
            .drawWithContent {
                drawContent()
                // The ring stands round the value and the line, 4 dp out (R4-Selection, «Фокус»).
                if (focused && enabled && !state.byPointer) {
                    val out = 4.dp.toPx()
                    drawRoundRect(
                        colors.focus,
                        Offset(-out, VALUE_TOP.dp.toPx() - out),
                        Size(size.width + 2 * out, size.height - VALUE_TOP.dp.toPx() + 2 * out),
                        CornerRadius(
                            FieldTokens.Shape.RADIUS.dp
                                .toPx(),
                        ),
                        style =
                            Stroke(
                                FieldTokens.Field.FOCUS_WIDTH.dp
                                    .toPx(),
                            ),
                    )
                }
            }.fieldClickable(state, onClick, enabled, Role.DropdownList)
            .fieldControlShape(state, enabled = enabled, radius = 0.dp, visible = false, ring = false),
    ) {
        if (label != null) {
            BasicText(
                label.uppercase(),
                style = style(LABEL, FieldTheme.typography.body.fontFamily!!, density).copy(color = colors.muted),
                maxLines = 1,
            )
        }
        Box(
            Modifier
                .offset(y = VALUE_TOP.dp)
                .fillMaxWidth()
                .height(VALUE_H.dp)
                .padding(start = INSET.dp, end = (INSET + 24 + INSET).dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicText(
                value,
                style = FieldTheme.typography.body.copy(color = if (enabled) colors.text else colors.disabled),
                maxLines = 1,
            )
        }
        Box(Modifier.align(Alignment.TopEnd).offset(x = (-INSET).dp, y = (VALUE_TOP + (VALUE_H - 24) / 2).dp)) {
            FieldIcon(
                FieldIcons.ExpandMore,
                null,
                tint =
                    if (enabled) lerp(colors.muted, colors.accent, openness) else colors.disabled,
            )
        }
        FieldUnderline(line)
        popup()
    }
}

/** An options list: the list's panel, hover tint and dividers, with no swipe to delete; a dropped option fades its word. */
private val OPTION_PANEL =
    PanelStyle(disabledBlock = false, hoverTint = true, deletes = false, fadesContentOnly = true)

/** One option of a [ComboList]: its word, and which of the options with that word it is. */
private data class ComboOption(
    val text: String,
    val nth: Int,
)

/**
 * The combo field's list: its options in a list panel, the selected one marked with the check 16 dp from the right.
 *
 * A row is its option's word, not its place (B-105): when the options change while the list is open — the search's
 * suggestions as the query is typed — a word that goes fades over `overlay.fade` and its place closes over
 * `field.merge`, one that comes grows in over `field.merge`, and the words that stay stand still, so the panel's height
 * changes over `field.merge` (the designer's 29). Keyed by place, a dropped last row was drawn from an index past the
 * new list and threw.
 */
@Composable
internal fun ComboList(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    highlighted: Int = -1,
) {
    val colors = FieldTheme.colors
    val items =
        remember(options) {
            val seen = HashMap<String, Int>()
            options.map { text ->
                val nth = seen[text] ?: 0
                seen[text] = nth + 1
                ComboOption(text, nth)
            }
        }
    val current by rememberUpdatedState(items)
    // A list panel whose rows do not drag: options, not items.
    // An overlay: its surface and what it holds take light only from the sources inside it, never from the page
    // beneath (B-91). With no scrim, its waves go to the page under it (B-98).
    FieldOverlay(scrim = false) {
        SwipePanel(
            items = items,
            key = { it },
            rowHeight = ITEM.dp,
            modifier = modifier.then(if (width != null) Modifier.width(width) else Modifier),
            style = OPTION_PANEL,
            selected = { false },
            separated = { false },
            enabled = { true },
            draggable = false,
            // A row still fading after its option went is no option to pick.
            onClick = { o -> current.indexOf(o).takeIf { it >= 0 }?.let(onSelect) },
            onDelete = null,
            highlighted = { it == items.getOrNull(highlighted) },
        ) { o ->
            Box(Modifier.fillMaxWidth()) {
                BasicText(
                    o.text,
                    Modifier.align(Alignment.CenterStart),
                    style = FieldTheme.typography.body.copy(color = colors.text, fontWeight = FontWeight.Normal),
                    maxLines = 1,
                )
                if (o == items.getOrNull(selected)) {
                    Box(Modifier.align(Alignment.CenterEnd)) { FieldIcon(FieldIcons.Check, null, tint = colors.accent) }
                }
            }
        }
    }
}
