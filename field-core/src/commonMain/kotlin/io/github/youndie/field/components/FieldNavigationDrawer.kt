package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.host.FieldOverlay
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.PRESS_MS
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.shape.rememberHoverShown
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.hoverOverlay
import io.github.youndie.field.tokens.FieldTokens
import kotlin.math.roundToInt

/** components.json `navigation-drawer`: «ширина 300, модальная 260–300», «пункт 48 с шагом 52, полоса 7 × 40, значок 24». */
private const val WIDTH = 300
private const val MODAL_MIN = 260
private const val ITEM = 48
private const val STEP = 52
private const val BAR = 40

/** The page's drawer: a section header 12 from the top and 16 in, items from 44, 16 below the last (R4-Navigation). */
private const val PADDING = 16
private const val HEADER_TOP = 12
private const val ITEMS_TOP = 44
private const val BOTTOM = 16

/** An item's icon 16 dp in, its label 40 after it; a pressed item a block 4 dp in; the ring 6 dp in at the sides, 4 at top and bottom. */
private const val LABEL_START = 56

/** An item's badge stands 8 dp after where its label may end (B-108, D14: the drawer's page draws no badge). */
private const val BADGE_GAP = 8
private const val PRESS_INSET = 4
private const val RING_SIDE = 6
private const val RING_TOP = 4

/** A modal drawer leaves 60 dp of the screen beside it, as the page's 260 on its 320 (R4-Navigation, «Модальная»), within 260–300. */
private const val MODAL_LEAVES = 60

/** components.json `navigation-drawer`'s scrim, as the other modals': 50 % black. */
private const val SCRIM = 0.5f

/**
 * A navigation drawer (B-36; components.json `navigation-drawer`): a block 300 wide (the [modifier]'s width if it
 * sets one), its [title] a section header, and the [items] 48 tall 52 apart, each its icon 16 dp in and its label in
 * `type.label` 56 dp in — the [selected] one in the text colour at 500 with a 7 × 40 accent bar on the drawer's left
 * edge that lights its neighbours and travels over `field.morph`, the others muted at 400, an item not [enabled] in
 * `color.disabled`. A mouse over an item tints it, a press is a block 4 dp in. Up and Down move the keyboard's focus
 * to the neighbouring enabled item, wrapping, as the rail's do; Enter and Space select.
 */
@Composable
public fun FieldNavigationDrawer(
    items: List<FieldNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    enabled: (Int) -> Boolean = { true },
): Unit = NavigationDrawer(items, selected, onSelect, modifier, title, enabled, alpha = 1f)

/** [FieldNavigationDrawer] drawn at [alpha]: the modal one's cross-fade under reduced motion. */
@Composable
private fun NavigationDrawer(
    items: List<FieldNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
    title: String?,
    enabled: (Int) -> Boolean,
    alpha: Float,
    edge: ScreenEdge? = null,
) {
    val reduced = FieldTheme.reducedMotion
    val eased by animateFloatAsState(
        selected.toFloat(),
        tween(FieldTokens.Field.MORPH_MS.toInt(), easing = SmoothstepEasing),
        label = "bar",
    )
    val pos = if (reduced) selected.toFloat() else eased
    val tall = (ITEMS_TOP + STEP * items.size - (STEP - ITEM) + BOTTOM).dp
    val body =
        @Composable { m: Modifier, shape: Modifier ->
            BoxWithConstraints(m.width(WIDTH.dp).height(tall).then(shape)) {
                // Given less room than its items need, the drawer scrolls them inside its block (B-89); with room
                // enough it is no scroll container at all, so a touch on an item presses it at once.
                Box(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState(), enabled = maxHeight < tall)
                        .then(if (alpha < 1f) Modifier.alpha(alpha) else Modifier),
                ) {
                    Box(Modifier.fillMaxWidth().height(tall)) {
                        DrawerContent(items, selected, onSelect, title, enabled, pos, alpha)
                    }
                }
            }
        }
    if (edge == null) {
        body(modifier, Modifier.fieldShape(FieldShapeKind.Block, radius = FieldTokens.Shape.RADIUS.dp, alpha = alpha))
    } else {
        Box {
            // On the screen's [edge] its block runs `sheet.overhang` past it, its edge and corners there unseen (the
            // designer's 47): a node of its own behind the items, so no item stands in a node wider than its parent,
            // which a press would take for a scroll (B-93).
            Box(
                Modifier
                    .matchParentSize()
                    .overhangPast(edge)
                    .fieldShape(FieldShapeKind.Block, radius = FieldTokens.Shape.RADIUS.dp, alpha = alpha),
            )
            // The items keep out of the status bar and of a cut-out or bar at the screen's start (B-114), the block
            // running on under them to the screen's top and start. The kit reads them itself; insets the app
            // consumed around it are not taken twice. Zero on the desktop JVM.
            body(
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Start))
                    .then(modifier),
                Modifier,
            )
        }
    }
}

@Composable
private fun DrawerContent(
    items: List<FieldNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    title: String?,
    enabled: (Int) -> Boolean,
    pos: Float,
    alpha: Float,
) {
    val focus = remember(items.size) { List(items.size) { FocusRequester() } }

    // The arrows move the focus to the next enabled item that way, round the ends; they select nothing (B-89, D14).
    fun step(
        from: Int,
        by: Int,
    ) {
        var i = from
        repeat(items.size - 1) {
            i = (i + by).mod(items.size)
            if (enabled(i)) {
                focus[i].requestFocus()
                return
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        if (title != null) {
            FieldSectionHeader(title, Modifier.padding(start = PADDING.dp, end = PADDING.dp, top = HEADER_TOP.dp))
        }
        items.forEachIndexed { i, item ->
            DrawerItem(
                item,
                i == selected,
                enabled(i),
                { onSelect(i) },
                Modifier.offset(y = (ITEMS_TOP + STEP * i).dp),
                focus[i],
                { by -> step(i, by) },
            )
        }
        Box(
            Modifier
                .offset(y = (ITEMS_TOP + STEP * pos + (ITEM - BAR) / 2f).dp)
                .size(FieldTokens.Shape.SELECT_BAR.dp, BAR.dp)
                .fieldShape(FieldShapeKind.Accent, radius = 1.dp, emission = 1f, alpha = alpha),
        )
    }
}

@Composable
private fun DrawerItem(
    item: FieldNavItem,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    focus: FocusRequester,
    onStep: (Int) -> Unit,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState()
    val pressed by state.source.collectIsPressedAsState()
    val hovered by state.source.collectIsHoveredAsState()
    val focused by state.source.collectIsFocusedAsState()
    val tint = hoverOverlay(FieldTheme.mode)
    // The press block exists only while pressed: it and the word's colour follow the press's 70 ms, so the block
    // neither pops in whole nor leaves in one frame (B-89, as F-buttons-01).
    val pressTarget = if (pressed && enabled) 1f else 0f
    val pressEased by animateFloatAsState(pressTarget, tween(PRESS_MS, easing = SmoothstepEasing), label = "shown")
    val shown = if (FieldTheme.reducedMotion) pressTarget else pressEased
    // A mouse's tint comes and goes over `press.fade` and gives way to the press block (the designer's 27, B-107).
    val hover = rememberHoverShown(enabled && hovered)
    val content =
        when {
            !enabled -> colors.disabled
            selected -> colors.text
            else -> lerp(colors.muted, colors.text, shown)
        }
    Box(
        modifier
            .fillMaxWidth()
            .height(ITEM.dp)
            .semantics(mergeDescendants = true) { this.selected = selected }
            .drawBehind {
                // Hovered: the page's 6 % over the item inside the drawer's edges.
                if (hover > 0f) {
                    val ew =
                        FieldEngineConstants.EDGE_WIDTH
                            .toFloat()
                            .dp
                            .toPx()
                    drawRect(tint, Offset(ew, 0f), Size(size.width - 2 * ew, size.height), alpha = hover * (1f - shown))
                }
            }.focusRequester(focus)
            .onKeyEvent { e ->
                val by =
                    when {
                        e.type != KeyEventType.KeyDown -> 0
                        e.key == Key.DirectionDown -> 1
                        e.key == Key.DirectionUp -> -1
                        else -> 0
                    }
                if (by != 0) onStep(by)
                by != 0
            }.fieldClickable(state, onClick, enabled, Role.Tab),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = PRESS_INSET.dp)
                .fieldControlShape(
                    state,
                    enabled = enabled,
                    kind = if (shown > 0f) FieldShapeKind.Block else FieldShapeKind.Plain,
                    radius = FieldTokens.Shape.RADIUS.dp,
                    color = if (shown > 0f) null else colors.surface,
                    alpha = shown,
                    visible = shown > 0f,
                    ring = false,
                ),
        )
        // The keyboard's ring: 6 dp in at the sides, 4 at top and bottom, corner 2 (R4-Navigation, «Фокус»).
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = RING_SIDE.dp, vertical = RING_TOP.dp)
                .fieldFocusRing(
                    focused && enabled && !state.byPointer,
                    FieldTokens.Shape.RADIUS.dp,
                    colors.focus,
                    inset = 0.dp,
                ),
        )
        Box(Modifier.fillMaxSize().padding(start = PADDING.dp), contentAlignment = Alignment.CenterStart) {
            FieldIcon(item.icon, null, tint = content)
        }
        // A label too long for the drawer ends in an ellipsis 16 dp before its end, the inset of its start (B-89, D14).
        Box(
            Modifier.fillMaxSize().padding(start = LABEL_START.dp, end = PADDING.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            val text = @Composable { m: Modifier ->
                BasicText(
                    item.label,
                    m,
                    style =
                        FieldTheme.typography.label.copy(
                            color = content,
                            fontWeight = if (selected && enabled) FontWeight.Medium else FontWeight.Normal,
                        ),
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                    maxLines = 1,
                )
            }
            val badge = item.badge
            if (badge == null) {
                text(Modifier)
            } else {
                // The item's badge at the row's end, 16 dp in as the label's start is; the label's ellipsis stands
                // BADGE_GAP before it (B-108, D14: the design draws no badge in the drawer).
                Row(verticalAlignment = Alignment.CenterVertically) {
                    text(Modifier.weight(1f))
                    FieldBadge(badge, Modifier.padding(start = BADGE_GAP.dp))
                }
            }
        }
    }
}

/**
 * A modal navigation drawer (B-36): over a scrim of 50 % black, [FieldNavigationDrawer] at the start, as wide as the
 * screen less 60 within 260–300, its block running `sheet.overhang` (4) past the screen's start (B-99), sliding in
 * from the edge over `field.morph` while [open] (designed here, research
 * D14), and under reduced motion fading in and out where it stands over `reducedMotion.morph`, 150 ms. A tap on the
 * scrim and Escape call [onDismiss]; selecting an item calls [onSelect] and then [onDismiss], so the drawer slides out
 * (components.json `navigation-drawer` since 2026-11-21, B-70). The standing [FieldNavigationDrawer] stays open. The
 * keyboard's focus moves into it as it opens and stays, Tab going round its items; as it starts to go, [returnFocus]
 * — the opener's — takes the focus back, and without one the focus is left to the window. A reader is offered
 * «Dismiss», which calls [onDismiss] (the designer's answers 32 and 34, B-99).
 *
 * On a phone drawn edge to edge, its block runs under the status bar and a cut-out or bar at the start, and its items
 * keep out of them (`WindowInsets.safeDrawing`, B-114): its title below the status bar, its 260–300 after a start
 * inset, the block that much wider; items that do not fit scroll above the navigation bar. Insets the app consumed
 * around it are not taken again; on the desktop they are zero.
 */
@Composable
public fun FieldModalNavigationDrawer(
    open: Boolean,
    onDismiss: () -> Unit,
    items: List<FieldNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    enabled: (Int) -> Boolean = { true },
    returnFocus: FocusRequester? = null,
) {
    val reduced = FieldTheme.reducedMotion
    // Under reduced motion the morph is `reducedMotion.morph`: a cross-fade of 150 ms where it stands (B-89).
    val m by animateFloatAsState(
        if (open) 1f else 0f,
        tween(
            if (reduced) FieldTokens.ReducedMotion.MORPH_CROSSFADE_MS.toInt() else FieldTokens.Field.MORPH_MS.toInt(),
            easing = SmoothstepEasing,
        ),
        label = "drawer",
    )
    if (m <= 0.004f) return
    // In as it opens, round its items while open, back to the opener as it goes, not once it has slid out (B-89,
    // B-99). With the focus inside, Escape reaches the scrim.
    val focus = rememberModalFocus(open, returnFocus)
    // An overlay: its surface and what it holds take light only from the sources inside it, never from the page
    // beneath (B-91). Behind a scrim, the medium is its own while it is open: its waves stay in it (B-98).
    FieldOverlay(scrim = true) {
        BoxWithConstraints(
            modifier
                .fillMaxSize()
                .clipPast(ScreenEdge.Start)
                .background(Color.Black.copy(alpha = SCRIM * m))
                .pointerInput(open) { if (open) detectTapGestures { onDismiss() } }
                .onPreviewKeyEvent { e ->
                    if (open && e.type == KeyEventType.KeyDown && e.key == Key.Escape) {
                        onDismiss()
                        true
                    } else {
                        false
                    }
                },
        ) {
            val w = (maxWidth - MODAL_LEAVES.dp).coerceIn(MODAL_MIN.dp, WIDTH.dp)
            // The navigation bar bounds how far down it may reach (B-114): items that do not fit scroll above it, and
            // a drawer that fits ends where it did. Zero on the desktop JVM.
            Box(Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) {
                var sw = 0
                Box(
                    Modifier
                        // It slides by the block's whole width, the system's start inset included.
                        .layoutWidth { sw = it }
                        .offset { IntOffset(if (reduced) 0 else (-sw * (1 - m)).roundToInt(), 0) }
                        // A reader's «Dismiss» does what Escape and the scrim do, while it is open (B-99, the designer's 34).
                        .semantics {
                            if (open) {
                                dismiss {
                                    onDismiss()
                                    true
                                }
                            }
                        }
                        // A tap on the drawer is the drawer's, not the scrim's.
                        .pointerInput(Unit) { detectTapGestures { } }
                        // Leaving, its items answer nothing (B-89): every pointer event is taken before the items see it, and
                        // every key before a focused item hears it, so no item is picked after the drawer was let go.
                        .pointerInput(open) {
                            if (!open) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                    }
                                }
                            }
                        }.onPreviewKeyEvent { !open }
                        // The focus stays inside while it is open, Tab going round; leaving, it may go back to the opener.
                        .modalFocusGroup(focus, open),
                ) {
                    ModalFocusHolder(focus)
                    NavigationDrawer(
                        items,
                        selected,
                        { i ->
                            onSelect(i)
                            if (open) onDismiss()
                        },
                        Modifier.width(w),
                        title,
                        enabled,
                        alpha = if (reduced) m else 1f,
                        edge = ScreenEdge.Start,
                    )
                }
            }
        }
    }
}
