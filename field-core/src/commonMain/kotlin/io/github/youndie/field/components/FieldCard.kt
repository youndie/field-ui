package io.github.youndie.field.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.draw.color
import io.github.youndie.field.draw.containerPaints
import io.github.youndie.field.draw.drawNeck
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.SwipeRow
import io.github.youndie.field.engine.swipeList
import io.github.youndie.field.engine.swipeListHeight
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.shape.FieldControlState
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/*
 * The card and the panel cards grow into (components.json `card`; R4-Containment, «Карточка»): a block of the
 * surface with a 1.5 dp edge, 88 dp tall at least, 16 dp inside; cards side by side vertically are one panel with
 * dividers, and a card dragged or set apart tears from its neighbours with a neck that narrows under the finger and
 * breaks at 75 % of `card.gap` (the swipe prototype's `scene`, B-12).
 */

/** components.json `card`: «высота от 88». */
private const val CARD_MIN_HEIGHT = 88

/** components.json `card`: «отступ 16». */
private const val CARD_PADDING = 16

/** The page sets the title's line 16 dp from the top and the subtitle's 8 dp under it (R4-Containment, 176–200, 208–228). */
private const val TITLE_GAP = 8

/** components.json `card`: «заголовок 18 / 24 · 500, подпись 14 / 20» — no type role of tokens.json. */
private val CARD_TITLE = FieldTypeRole(size = 18.0, lineHeight = 24.0, weight = 500, caps = false, tracking = 0.0)
private val CARD_SUBTITLE = FieldTypeRole(size = 14.0, lineHeight = 20.0, weight = 400, caps = false, tracking = 0.0)

/** The swipe prototype clamps a row's drag at 330 dp either way. */
private const val DRAG_LIMIT = 330f

/** The swipe prototype wakes the medium every 14 dp of drag. */
private const val WAKE_EVERY = 14f

/**
 * A card (B-25): a block of the surface, at least 88 dp tall, its [content] 16 dp inside. [selected] lights its
 * neighbours (the accent edge and fill, a light source); with [onClick] it is a control: a press squashes it and
 * sends a tap and a release through the field, the keyboard focuses it with the ring, a mouse over it shows the
 * hand and changes nothing else (research D18). Disabled, it is the disabled block and lights nothing.
 *
 * The content picks its own colours: [FieldTheme.colors] `text`, `muted`, and `disabled` when [enabled] is false.
 */
@Composable
public fun FieldCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberFieldControlState(interactionSource)
    Column(
        modifier
            .defaultMinSize(minHeight = CARD_MIN_HEIGHT.dp)
            .then(
                if (onClick != null) {
                    Modifier
                        .semantics { this.selected = selected }
                        .fieldClickable(state, onClick, enabled, Role.Button)
                } else {
                    Modifier
                },
            ).fieldControlShape(state, enabled = enabled, selected = if (selected) 1f else 0f)
            .padding(CARD_PADDING.dp),
        content = content,
    )
}

/** A card of a [title] in 18 / 24 · 500 and a [subtitle] under it in 14 / 20, muted, as the page sets them. */
@Composable
public fun FieldCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    FieldCard(modifier, onClick, selected, enabled, interactionSource) {
        val colors = FieldTheme.colors
        BasicText(title, style = cardStyle(CARD_TITLE).copy(color = if (enabled) colors.text else colors.disabled))
        if (subtitle != null) {
            Spacer(Modifier.height(TITLE_GAP.dp))
            BasicText(
                subtitle,
                style = cardStyle(CARD_SUBTITLE).copy(color = if (enabled) colors.muted else colors.disabled),
            )
        }
    }
}

@Composable
private fun cardStyle(role: FieldTypeRole) = style(role, FieldTheme.typography.body.fontFamily!!, LocalDensity.current)

/** One row's live state in a panel: its drag, its share of the gap when set apart, and its return under way. */
private class PanelRowState {
    var dx by mutableFloatStateOf(0f)
    var apart by mutableFloatStateOf(0f)
    var settle: Job? = null
}

/**
 * A panel of [count] cards grown together (B-25): rows of [rowHeight] with no edge between them and a divider
 * instead, as one block. A row dragged sideways tears away — its gap grows to `card.gap` over 36 dp of drag, it
 * lights fully after 24 dp, and a neck under the finger joins it to its neighbours until the gap passes 75 % — and
 * grows back over `field.merge` when let go. A row [separated] is set apart by the whole gap over `field.split`,
 * and grows back over `field.merge`; its neck stands where the panel was last touched, or in the middle.
 *
 * Under reduced motion no neck is drawn and a row returns or parts at once. Each [row] is laid in its row, 16 dp in
 * from either side, centred vertically; it picks its own colours, as [FieldCard]'s content does.
 *
 * @param rowHeight every row's height; rows with [onClick] are at least `touch.min` (48 dp) tall
 * @param draggable `false` keeps the rows in place (a panel that only shows)
 * @param onClick makes every row a control: focusable from the keyboard with the ring, clickable
 */
@Composable
public fun FieldCardPanel(
    count: Int,
    modifier: Modifier = Modifier,
    rowHeight: Dp = CARD_MIN_HEIGHT.dp,
    selected: (Int) -> Boolean = { false },
    separated: (Int) -> Boolean = { false },
    enabled: Boolean = true,
    draggable: Boolean = true,
    onClick: ((Int) -> Unit)? = null,
    row: @Composable BoxScope.(index: Int) -> Unit,
) {
    val reduced = FieldTheme.reducedMotion
    val host = LocalFieldHost.current
    val scope = rememberCoroutineScope()
    val states = remember(count) { List(count) { PanelRowState() } }
    var fx by remember { mutableDoubleStateOf(Double.NaN) }
    var panel by remember { mutableStateOf<LayoutCoordinates?>(null) }
    for (i in 0 until count) {
        val apartTarget = if (separated(i)) 1f else 0f
        val s = states[i]
        LaunchedEffect(s, apartTarget, reduced) {
            if (reduced) {
                s.apart = apartTarget
                return@LaunchedEffect
            }
            val ms = if (apartTarget > s.apart) FieldTokens.Field.SPLIT_MS else FieldTokens.Field.MERGE_MS
            animate(s.apart, apartTarget, animationSpec = tween(ms.toInt(), easing = SmoothstepEasing)) { v, _ ->
                s.apart =
                    v
            }
        }
    }
    val rows =
        states.mapIndexed { i, s ->
            SwipeRow(
                dx = s.dx.toDouble(),
                apart =
                    if (s.apart >
                        0f
                    ) {
                        s.apart.toDouble()
                    } else {
                        null
                    },
                selected = selected(i),
            )
        }
    CardPanelLayout(
        rows,
        fx,
        if (onClick != null) rowHeight.coerceAtLeast(FieldTokens.Shape.TOUCH_MIN.dp) else rowHeight,
        modifier.onPlaced { panel = it },
        enabled,
        rowModifier = { i, control ->
            val s = states[i]
            var m: Modifier = Modifier
            if (onClick != null) m = m.fieldClickable(control, { onClick(i) }, enabled, Role.Button)
            if (enabled && draggable) {
                m =
                    m.pointerInput(s, host) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            s.settle?.cancel()
                            val d = density

                            // Positions in the panel's coordinates: the row moves under the finger as it is dragged.
                            fun inPanel(local: Offset): Offset? {
                                val p = panel ?: return null
                                val r = control.coordinates ?: return null
                                return if (p.isAttached && r.isAttached) p.localPositionOf(r, local) else null
                            }

                            fun inHost(local: Offset): Offset? =
                                control.coordinates?.let { host?.positionOf(it, local) }
                            inHost(down.position)?.let { host?.emit(FieldEvent.Tap, it.x.toDouble(), it.y.toDouble()) }
                            val startX = inPanel(down.position)?.x ?: return@awaitEachGesture
                            fx = (startX / d).toDouble()
                            val startDx = s.dx
                            var wokeAt = startX
                            var last = down.position

                            fun follow(c: PointerInputChange) {
                                c.consume()
                                last = c.position
                                val px = inPanel(c.position)?.x ?: return
                                s.dx = (startDx + (px - startX) / d).coerceIn(-DRAG_LIMIT, DRAG_LIMIT)
                                fx = (px / d).toDouble()
                                if (abs(px - wokeAt) / d > WAKE_EVERY) {
                                    wokeAt = px
                                    inHost(Offset(c.position.x, size.height / 2f))?.let {
                                        host?.emit(FieldEvent.Wake, it.x.toDouble(), it.y.toDouble())
                                    }
                                }
                            }
                            val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { c, _ -> follow(c) }
                            if (slop != null) {
                                horizontalDrag(slop.id) { c -> follow(c) }
                            } else {
                                currentEvent.changes.firstOrNull()?.let { last = it.position }
                            }
                            inHost(Offset(last.x, size.height / 2f))?.let {
                                host?.emit(FieldEvent.Release, it.x.toDouble(), it.y.toDouble())
                            }
                            // Let go, a torn row grows back over `field.merge` (the prototype's `rel`; 1 ms under reduced motion).
                            val from = s.dx
                            if (reduced || abs(from) <= 0.5f) {
                                s.dx = 0f
                            } else {
                                s.settle =
                                    scope.launch {
                                        animate(
                                            from,
                                            0f,
                                            animationSpec =
                                                tween(
                                                    FieldTokens.Field.MERGE_MS.toInt(),
                                                    easing = SmoothstepEasing,
                                                ),
                                        ) { v, _ ->
                                            s.dx = v
                                        }
                                    }
                            }
                        }
                    }
            }
            m
        },
        row = row,
    )
}

/**
 * The panel drawn from its [rows] as the swipe prototype lays them out, the neck centred on [fx] (dp from the
 * panel's left; NaN is the middle). Internal, for [FieldCardPanel] and its tests, which freeze a state.
 */
@Composable
internal fun CardPanelLayout(
    rows: List<SwipeRow>,
    fx: Double,
    rowHeight: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    rowModifier: @Composable (index: Int, control: FieldControlState) -> Modifier = { _, _ -> Modifier },
    row: @Composable BoxScope.(index: Int) -> Unit,
) {
    val colors = FieldTheme.colors
    val reduced = FieldTheme.reducedMotion
    val rh = rowHeight.value.toDouble()
    val height = swipeListHeight(rows, rh, reduced)
    BoxWithConstraints(modifier.fillMaxWidth().height(height.dp)) {
        val w = maxWidth.value.toDouble()
        val prims = swipeList(rows, if (fx.isNaN()) w / 2 else fx, 0.0, w, rh, 0.0, colors.containerPaints(), reduced)
        val paints = FieldPaints.of(colors, FieldTheme.mode)
        prims.firstOrNull { it.k == "c" }?.let { plate ->
            Box(
                Modifier
                    .offset(plate.x.dp, plate.y.dp)
                    .size(plate.w.dp, plate.h.dp)
                    .drawBehind { drawRect(plate.col!!.color(), alpha = (plate.al ?: 1.0).toFloat()) },
            )
        }
        prims.filter { it.k == "n" }.forEachIndexed { i, p -> PanelRow(i, p, enabled, rowModifier, row) }
        val over = prims.filter { it.k == "v" || it.k == "neck" }
        Box(
            Modifier.matchParentSize().drawBehind {
                scale(density, density, Offset.Zero) {
                    for (p in over) {
                        if (p.k == "v") {
                            drawRect(
                                paints.divider.color(),
                                Offset(p.x.toFloat(), p.y.toFloat()),
                                Size(p.w.toFloat(), p.h.toFloat()),
                            )
                        } else {
                            drawNeck(p, paints)
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun PanelRow(
    index: Int,
    p: FieldPrim,
    enabled: Boolean,
    rowModifier: @Composable (index: Int, control: FieldControlState) -> Modifier,
    row: @Composable BoxScope.(index: Int) -> Unit,
) {
    val control = rememberFieldControlState()
    val focused by control.source.collectIsFocusedAsState()
    val host = LocalFieldHost.current
    // A key press sends its tap and release from the row's middle; a pointer's are the drag's own.
    LaunchedEffect(control, host, enabled) {
        if (host == null || !enabled) return@LaunchedEffect
        var at: Offset? = null
        control.source.interactions.collect { i ->
            if (control.byPointer) return@collect
            val c = control.coordinates ?: return@collect
            when (i) {
                is PressInteraction.Press -> {
                    val q = host.positionOf(c, i.pressPosition) ?: return@collect
                    at = q
                    host.emit(FieldEvent.Tap, q.x.toDouble(), q.y.toDouble())
                }

                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val q = at ?: return@collect
                    host.emit(FieldEvent.Release, q.x.toDouble(), q.y.toDouble())
                    at = null
                }
            }
        }
    }
    Box(
        Modifier
            .offset(p.x.dp, p.y.dp)
            .size(p.w.dp, p.h.dp)
            .then(rowModifier(index, control))
            .onPlaced { control.coordinates = it }
            .fieldFocusRing(focused && enabled && !control.byPointer, 2.dp, FieldTheme.colors.focus)
            .fieldShape(
                kind = if (enabled) FieldShapeKind.Block else FieldShapeKind.Disabled,
                radius = p.r.dp,
                selected = if (enabled) (p.s ?: 0.0).toFloat() else 0f,
                emission = if (enabled) null else 0f,
                insetTop = p.it?.dp,
                insetBottom = p.ib?.dp,
                lightRadius = p.lr?.toFloat(),
            ).padding(horizontal = CARD_PADDING.dp),
        contentAlignment = Alignment.CenterStart,
    ) { row(index) }
}
