package io.github.youndie.field.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.draw.color
import io.github.youndie.field.draw.containerPaints
import io.github.youndie.field.draw.drawNeck
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.SwipeRow
import io.github.youndie.field.engine.swipeList
import io.github.youndie.field.engine.swipeListHeight
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.host.LocalFieldLayer
import io.github.youndie.field.icons.FieldIcon
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.FieldControlState
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.PRESS_MS
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.LocalFieldOnAccentFill
import io.github.youndie.field.theme.hoverOverlay
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/*
 * The panel cards and list rows grow into (B-25, B-26): rows laid out by the swipe prototype's `scene` (the
 * engine's `swipeList`), each a control of its own, torn away by a drag and grown back, removed past 110 dp and
 * closed up after, grown in when they arrive.
 */

/** A row's content stands 16 dp in from either side (components.json `card`, `list-item`: «отступ 16»). */
internal const val ROW_PADDING = 16

/** The swipe prototype clamps a row's drag at 330 dp either way. */
private const val DRAG_LIMIT = 330f

/** The swipe prototype wakes the medium every 14 dp of drag. */
private const val WAKE_EVERY = 14f

/** A row let go past 110 dp is removed (components.json `list-item`: «удаление дальше 110 dp»). */
private const val DELETE_AT = 110f

/** A removed row flies to 440 dp before its spacer closes (the prototype's `rel.to`). */
private const val FLY_TO = 440f

/** The swipe prototype's trash: 24 dp, 48 dp in from the right under a row dragged left, 12 dp in under one dragged right. */
private const val ACTION_SIZE = 24
private const val ACTION_RIGHT = 48
private const val ACTION_LEFT = 12

/** The trash fades in from 40 dp of drag over 24 dp more (the prototype's `(|dx| − 40) / 24`). */
private const val ACTION_FROM = 40.0
private const val ACTION_OVER = 24.0

/**
 * A row's selection turns over `motion.select.change` (160 ms), smoothstep: the prototype's `tw('chip', …, 160)`,
 * which the kit's chip, toggle button and card take for the same block turned selected (D14, B-89 F-list-09), named
 * by the designer on 2026-11-22 (B-97).
 */
private const val TURN_MS = FieldTokens.Motion.SELECT_CHANGE_MS.toInt()

/** The keyboard's ring inside a row of a panel: the stroke's middle 5 dp in, its corner 2 (R4-Containment, «Фокус: кольцо внутри панели»). */
private val RING_INSET = 5.dp

/** How a panel's rows look and what they may do: the card panel's and the list's differ. */
internal class PanelStyle(
    /** A disabled row draws the disabled block (cards); else it keeps the panel's surface and only its content dims (list rows). */
    val disabledBlock: Boolean,
    /** A row hovered by a mouse is tinted, as the list page draws it; a card keeps its shape (research D18). */
    val hoverTint: Boolean,
    /** A row dragged shows the trash under it and is removed past 110 dp. */
    val deletes: Boolean,
)

/** One row's live state: its drag, its share of the gap when set apart, its removal and arrival. */
private class PanelRowState(
    val key: Any,
) {
    val control = FieldControlState(MutableInteractionSource())
    var dx by mutableFloatStateOf(0f)
    var apart by mutableFloatStateOf(0f)
    var gone by mutableStateOf<Float?>(null)
    var born by mutableStateOf<Float?>(null)
    var leaving = false
    var motion: Job? = null
}

/**
 * The stateful panel under [FieldCardPanel] and [FieldList]: rows by [keys], each a control; [onDelete] is called
 * with a row's index once it has flown off and its spacer closed. A row whose key stays in [keys] after that grows
 * back in; a key that arrives after the first composition grows in over `field.merge`.
 */
@Composable
internal fun SwipePanel(
    keys: List<Any>,
    rowHeight: Dp,
    modifier: Modifier,
    style: PanelStyle,
    selected: (Int) -> Boolean,
    separated: (Int) -> Boolean,
    enabled: (Int) -> Boolean,
    draggable: Boolean,
    onClick: ((Int) -> Unit)?,
    onDelete: ((Int) -> Unit)?,
    highlighted: (Int) -> Boolean = { false },
    row: @Composable BoxScope.(index: Int) -> Unit,
) {
    val reduced = FieldTheme.reducedMotion
    val host = LocalFieldHost.current
    // A wave stays in the layer it was sent from (B-98).
    val fieldLayer = LocalFieldLayer.current
    val strings = FieldTheme.strings
    val scope = rememberCoroutineScope()
    val states = remember { HashMap<Any, PanelRowState>() }
    val composed = remember { mutableStateOf(false) }
    var fx by remember { mutableDoubleStateOf(Double.NaN) }
    var panel by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentKeys by rememberUpdatedState(keys)
    val currentOnDelete by rememberUpdatedState(onDelete)
    // Read afresh where a gesture ends: a row's gesture outlives the composition it started in (B-89 F-list-02).
    val currentReduced by rememberUpdatedState(reduced)
    val list = keys.map { k -> states.getOrPut(k) { PanelRowState(k).also { if (composed.value) it.born = 0f } } }
    SideEffect {
        composed.value = true
        states.keys.retainAll(keys.toSet())
    }

    suspend fun grow(s: PanelRowState) {
        if (!currentReduced) {
            animate(0f, 1f, animationSpec = tween(FieldTokens.Field.MERGE_MS.toInt(), easing = LinearEasing)) { v, _ ->
                s.born =
                    v
            }
        }
        s.born = null
    }

    // Let go past 110 dp, or deleted from the keyboard: the row flies off over `field.split`, its spacer closes over
    // `field.merge` (the prototype's `rel` and `gone`), and only then is the app told.
    fun remove(s: PanelRowState) {
        if (s.leaving) return
        s.leaving = true
        s.motion?.cancel()
        s.motion =
            scope.launch {
                val to = if (s.dx > 0) FLY_TO else -FLY_TO
                if (!currentReduced) {
                    animate(
                        s.dx,
                        to,
                        animationSpec = tween(FieldTokens.Field.SPLIT_MS.toInt(), easing = SmoothstepEasing),
                    ) { v, _ ->
                        s.dx =
                            v
                    }
                }
                s.dx = to
                s.gone = 0f
                if (!currentReduced) {
                    animate(
                        0f,
                        1f,
                        animationSpec = tween(FieldTokens.Field.MERGE_MS.toInt(), easing = LinearEasing),
                    ) { v, _ ->
                        s.gone =
                            v
                    }
                }
                s.gone = 1f
                val at = currentKeys.indexOf(s.key)
                if (at >= 0) currentOnDelete?.invoke(at)
                // Still listed: it was not removed after all, and grows back in.
                s.gone = null
                s.dx = 0f
                s.leaving = false
                s.born = 0f
                grow(s)
            }
    }

    fun settle(s: PanelRowState) {
        val from = s.dx
        if (currentReduced || abs(from) <= 0.5f) {
            s.dx = 0f
            return
        }
        s.motion =
            scope.launch {
                animate(
                    from,
                    0f,
                    animationSpec = tween(FieldTokens.Field.MERGE_MS.toInt(), easing = SmoothstepEasing),
                ) { v, _ ->
                    s.dx =
                        v
                }
            }
    }

    val looks =
        list.mapIndexed { i, s ->
            key(s.key) {
                val on = enabled(i)
                val pressedNow by s.control.source.collectIsPressedAsState()
                val hovered by s.control.source.collectIsHoveredAsState()
                val focused by s.control.source.collectIsFocusedAsState()
                val held by animateFloatAsState(
                    if (pressedNow && on) 1f else 0f,
                    tween(if (reduced) 0 else PRESS_MS, easing = SmoothstepEasing),
                    label = "held",
                )
                // The selection turns over 160 ms, at once under reduced motion (B-89 F-list-09).
                val chosenTarget = if (selected(i)) 1f else 0f
                val turned by animateFloatAsState(
                    chosenTarget,
                    tween(TURN_MS, easing = SmoothstepEasing),
                    label = "selected",
                )
                val apartTarget = if (separated(i)) 1f else 0f
                LaunchedEffect(s, apartTarget, reduced) {
                    if (reduced) {
                        s.apart = apartTarget
                        return@LaunchedEffect
                    }
                    val ms = if (apartTarget > s.apart) FieldTokens.Field.SPLIT_MS else FieldTokens.Field.MERGE_MS
                    animate(
                        s.apart,
                        apartTarget,
                        animationSpec = tween(ms.toInt(), easing = SmoothstepEasing),
                    ) { v, _ ->
                        s.apart =
                            v
                    }
                }
                LaunchedEffect(s) { if (s.born != null) grow(s) }
                // A key press sends its tap and release from where the key acts; a pointer's are the gesture's own.
                LaunchedEffect(s, host, on) {
                    if (host == null || !on) return@LaunchedEffect
                    var at: Offset? = null
                    s.control.source.interactions.collect { e ->
                        if (s.control.byPointer) return@collect
                        val c = s.control.coordinates ?: return@collect
                        when (e) {
                            is PressInteraction.Press -> {
                                val q = host.positionOf(c, e.pressPosition) ?: return@collect
                                at = q
                                host.emit(FieldEvent.Tap, q.x.toDouble(), q.y.toDouble(), fieldLayer)
                            }

                            is PressInteraction.Release, is PressInteraction.Cancel -> {
                                val q = at ?: return@collect
                                host.emit(FieldEvent.Release, q.x.toDouble(), q.y.toDouble(), fieldLayer)
                                at = null
                            }
                        }
                    }
                }
                RowLook(
                    held,
                    on && (hovered || highlighted(i)) && !pressedNow,
                    on && focused && !s.control.byPointer,
                    if (reduced) chosenTarget else turned,
                )
            }
        }
    val rows =
        list.mapIndexed { i, s ->
            SwipeRow(
                dx = s.dx.toDouble(),
                // A row about to grow in is left out until it has a height: at 0 the engine joins it to its
                // neighbours and draws a divider where the panel's edge is (B-89 F-list-03).
                on = s.gone == null && !(s.born == 0f && !reduced),
                gone = s.gone?.toDouble(),
                born = s.born?.toDouble(),
                apart = if (s.apart > 0f) s.apart.toDouble() else null,
                // The selection is the row's own turn, handed to its shape below, not the engine's boolean.
                selected = false,
                pressed = looks[i].pressed.toDouble(),
            )
        }
    val clickable = onClick != null
    val deletable = style.deletes && onDelete != null
    val drags = draggable && (!style.deletes || deletable)
    PanelLayout(
        rows,
        fx,
        if (clickable || deletable) rowHeight.coerceAtLeast(FieldTokens.Shape.TOUCH_MIN.dp) else rowHeight,
        modifier.onPlaced { panel = it },
        style,
        rowEnabled = enabled,
        selection = { looks[it].selection },
        hovered = { looks[it].hovered },
        ringed = { looks[it].ringed },
        onRowPlaced = { i, c -> list[i].control.coordinates = c },
        rowKey = { list[it].key },
        rowModifier = { i ->
            val s = list[i]
            val on = enabled(i)
            var m: Modifier = Modifier
            if (clickable) {
                // Read here, in composition: the semantics block runs later and again whenever a state it read
                // changes, and an app shortening its list in place would have it read a row past the end (B-76).
                val chosen = selected(i)
                // A click goes to the row's key, wherever it stands by then.
                val key = s.key
                m =
                    m
                        .semantics { this.selected = chosen }
                        .fieldClickable(
                            s.control,
                            { currentKeys.indexOf(key).takeIf { it >= 0 }?.let { onClick(it) } },
                            on,
                            Role.Button,
                        )
            } else if (deletable) {
                m = m.focusable(on, s.control.source)
            }
            if (deletable && on) {
                m =
                    m
                        .semantics {
                            customActions =
                                listOf(CustomAccessibilityAction(strings.delete) { remove(s).let { true } })
                        }.onPreviewKeyEvent { e ->
                            if (e.type == KeyEventType.KeyDown && (e.key == Key.Delete || e.key == Key.Backspace)) {
                                remove(s)
                                true
                            } else {
                                false
                            }
                        }
            }
            if (on &&
                (clickable || drags)
            ) {
                m =
                    m.pointerInput(
                        s,
                        host,
                        drags,
                    ) {
                        rowGesture(
                            s,
                            drags,
                            host,
                            fieldLayer,
                            { panel },
                            { fx = it },
                            ::settle,
                            ::remove,
                            style.deletes,
                        )
                    }
            }
            m
        },
        row = row,
    )
}

/** What a row shows besides its prim. */
private class RowLook(
    val pressed: Float,
    val hovered: Boolean,
    val ringed: Boolean,
    /** The row's selection, 0..1, turning. */
    val selection: Float,
)

/**
 * One gesture on a row, as the swipe prototype's `onDown`, `onMove`, `onUp`: a tap where it goes down, the row
 * following the pointer sideways from its first move (taking the pointer past the slop) with a wake every 14 dp, a
 * release where it lifts; then the row grows back, or past 110 dp is removed.
 */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.rowGesture(
    s: PanelRowState,
    drags: Boolean,
    host: io.github.youndie.field.host.FieldHostState?,
    fieldLayer: io.github.youndie.field.host.FieldLayer?,
    panel: () -> LayoutCoordinates?,
    setFx: (Double) -> Unit,
    settle: (PanelRowState) -> Unit,
    remove: (PanelRowState) -> Unit,
    deletes: Boolean,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (s.leaving) return@awaitEachGesture
        s.motion?.cancel()
        val d = density

        // Positions in the panel's coordinates: the row moves under the finger as it is dragged.
        fun inPanel(local: Offset): Offset? {
            val p = panel() ?: return null
            val r = s.control.coordinates ?: return null
            return if (p.isAttached && r.isAttached) p.localPositionOf(r, local) else null
        }

        fun inHost(local: Offset): Offset? = s.control.coordinates?.let { host?.positionOf(it, local) }
        inHost(down.position)?.let { host?.emit(FieldEvent.Tap, it.x.toDouble(), it.y.toDouble(), fieldLayer) }
        var last = down.position
        if (drags) {
            val startX = inPanel(down.position)?.x ?: return@awaitEachGesture
            setFx((startX / d).toDouble())
            val startDx = s.dx
            var wokeAt = startX

            fun follow(
                c: PointerInputChange,
                take: Boolean = true,
            ) {
                if (take) c.consume()
                last = c.position
                val px = inPanel(c.position)?.x ?: return
                s.dx = (startDx + (px - startX) / d).coerceIn(-DRAG_LIMIT, DRAG_LIMIT)
                setFx((px / d).toDouble())
                if (abs(px - wokeAt) / d > WAKE_EVERY) {
                    wokeAt = px
                    inHost(
                        Offset(c.position.x, size.height / 2f),
                    )?.let { host?.emit(FieldEvent.Wake, it.x.toDouble(), it.y.toDouble(), fieldLayer) }
                }
            }
            // The row leans with the pointer from its first move, as the prototype's follows it, and takes the
            // pointer once it is past the slop; a tap, or a scroll taking the pointer, lets it grow back. Waiting for
            // the slop first moved it by the whole slop in one frame (B-89 F-list-08).
            var dragging: PointerId? = null
            while (true) {
                val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                last = c.position
                if (!c.pressed || c.isConsumed) break
                follow(c, take = false)
                val px = inPanel(c.position)?.x ?: break
                if (abs(px - startX) > viewConfiguration.touchSlop) {
                    c.consume()
                    dragging = c.id
                    break
                }
                awaitPointerEvent(PointerEventPass.Final)
                if (c.isConsumed) break
            }
            dragging?.let { id -> horizontalDrag(id) { c -> follow(c) } }
        } else {
            waitForUpOrCancellation()?.let { last = it.position }
        }
        inHost(
            Offset(last.x, size.height / 2f),
        )?.let { host?.emit(FieldEvent.Release, it.x.toDouble(), it.y.toDouble(), fieldLayer) }
        if (deletes && abs(s.dx) > DELETE_AT) remove(s) else settle(s)
    }
}

/**
 * The panel drawn from its [rows] as the swipe prototype lays them out, the neck centred on [fx] (dp from the
 * panel's left; NaN is the middle). Internal, for the stateful panels and the tests, which freeze a state.
 */
@Composable
internal fun PanelLayout(
    rows: List<SwipeRow>,
    fx: Double,
    rowHeight: Dp,
    modifier: Modifier = Modifier,
    style: PanelStyle = PanelStyle(disabledBlock = true, hoverTint = false, deletes = false),
    rowEnabled: (Int) -> Boolean = { true },
    selection: (Int) -> Float = { if (rows[it].selected) 1f else 0f },
    hovered: (Int) -> Boolean = { false },
    ringed: (Int) -> Boolean = { false },
    onRowPlaced: (Int, LayoutCoordinates) -> Unit = { _, _ -> },
    rowKey: (Int) -> Any = { it },
    rowModifier: @Composable (index: Int) -> Modifier = { Modifier },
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
        val live = rows.indices.filter { rows[it].on }
        val blocks = prims.filter { it.k == "n" }
        if (style.deletes) {
            val under = live.indexOfFirst { abs(rows[it].dx) > 1 }
            if (under >= 0) {
                val dx = rows[live[under]].dx
                val a = ((abs(dx) - ACTION_FROM) / ACTION_OVER).coerceIn(0.0, 1.0)
                if (a > 0) {
                    Box(
                        Modifier
                            .offset(
                                (
                                    if (dx <
                                        0
                                    ) {
                                        w - ACTION_RIGHT
                                    } else {
                                        ACTION_LEFT.toDouble()
                                    }
                                ).dp,
                                (
                                    blocks[under].y +
                                        (rh - ACTION_SIZE) / 2
                                ).dp,
                            ).alpha(a.toFloat()),
                    ) { FieldIcon(FieldIcons.Delete, null, tint = colors.error) }
                }
            }
        }
        blocks.forEachIndexed { j, p ->
            val i = live[j]
            // A selected or pressed row stands as a block of its own over the panel, above its dividers, its edges
            // drawn and its slot left as it was (the list page's «Выбрана», «Нажатие»; B-26).
            val chosen = selection(i)
            val standing = chosen > 0f || rows[i].pressed > 0
            // The content fades in over the last 30 % of a row's growth (the prototype's labels: `(vis − 0.7) / 0.3`).
            val shown = ((p.h / rh - 0.7) / 0.3).coerceIn(0.0, 1.0).toFloat()
            // A row's composition follows its item, not its place: a row above leaving the list must not start the
            // rows under it over, a drag, a focus and their content with them (B-89 F-list-01).
            key(rowKey(i)) {
                if (standing) {
                    Box(
                        Modifier
                            .offset(p.x.dp, p.y.dp)
                            .size(p.w.dp, p.h.dp)
                            .fieldShape(
                                kind =
                                    if (rowEnabled(i) ||
                                        !style.disabledBlock
                                    ) {
                                        FieldShapeKind.Block
                                    } else {
                                        FieldShapeKind.Disabled
                                    },
                                radius = p.r.dp,
                                insetTop = p.it?.dp,
                                insetBottom = p.ib?.dp,
                            ),
                    )
                }
                PanelRow(
                    i,
                    p,
                    chosen,
                    rowEnabled(i),
                    style,
                    standing,
                    hovered(i),
                    ringed(i),
                    shown,
                    onRowPlaced,
                    rowModifier,
                    row,
                )
            }
        }
        val over = prims.filter { it.k == "v" || it.k == "neck" }
        Box(
            Modifier.zIndex(1f).matchParentSize().drawBehind {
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
    chosen: Float,
    enabled: Boolean,
    style: PanelStyle,
    standing: Boolean,
    hovered: Boolean,
    ringed: Boolean,
    shown: Float,
    onRowPlaced: (Int, LayoutCoordinates) -> Unit,
    rowModifier: @Composable (index: Int) -> Modifier,
    row: @Composable BoxScope.(index: Int) -> Unit,
) {
    val colors = FieldTheme.colors
    val tint = hoverOverlay(FieldTheme.mode)
    val block = enabled || !style.disabledBlock
    // Lit by its drag (the engine's `s`) or by its selection's turn, whichever is the more.
    val lit = maxOf((p.s ?: 0.0).toFloat(), chosen)
    Box(
        Modifier
            .zIndex(if (standing) 2f else 0f)
            .offset(p.x.dp, p.y.dp)
            .size(p.w.dp, p.h.dp)
            .then(rowModifier(index))
            .onPlaced { onRowPlaced(index, it) }
            .fieldFocusRing(ringed, FieldTokens.Shape.RADIUS.dp, colors.focus, inset = RING_INSET)
            .fieldShape(
                kind = if (block) FieldShapeKind.Block else FieldShapeKind.Disabled,
                radius = p.r.dp,
                selected = if (block) lit else 0f,
                pressed = (p.p ?: 0.0).toFloat(),
                emission = if (block) null else 0f,
                insetTop = if (standing) FieldEngineConstants.EDGE_WIDTH.dp else p.it?.dp,
                insetBottom = if (standing) FieldEngineConstants.EDGE_WIDTH.dp else p.ib?.dp,
                lightRadius = p.lr?.toFloat(),
            ).drawBehind {
                if (!(style.hoverTint && hovered)) return@drawBehind
                // Over the row's surface: inside its edges, and half a divider in where it joins a neighbour.
                val ew = FieldEngineConstants.EDGE_WIDTH.toFloat()
                val top = (if (p.it == 0.0) 0.5f else ew).dp.toPx()
                val bottom = (if (p.ib == 0.0) 0.5f else ew).dp.toPx()
                val side = ew.dp.toPx()
                drawRect(tint, Offset(side, top), Size(size.width - 2 * side, size.height - top - bottom))
            }.alpha(shown)
            .padding(horizontal = ROW_PADDING.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        // A row selected, pressed or lit past half by its drag stands on the accent fill: its words are the text
        // colour there (B-64).
        val onFill = block && (lit >= 0.5f || (p.p ?: 0.0) >= 0.5)
        CompositionLocalProvider(LocalFieldOnAccentFill provides onFill) { row(index) }
    }
}
