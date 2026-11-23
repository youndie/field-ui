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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.draw.color
import io.github.youndie.field.draw.containerPaints
import io.github.youndie.field.draw.drawNeck
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.engine.FieldEngineConstants.GAP
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.SwipeRow
import io.github.youndie.field.engine.smoothstep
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
import io.github.youndie.field.shape.rememberHoverShown
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.LocalFieldOnAccentFill
import io.github.youndie.field.theme.hoverOverlay
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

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
    /**
     * A row dragged shows the trash under it and is removed past 110 dp; the action plate stands under it. Without an
     * action a dragged row tears away over bare ground (the designer's 46, B-103).
     */
    val deletes: Boolean,
    /**
     * A row grows with its content up to this many lines of `type.body`, its content cut there, and a text laid with
     * an ellipsis ending in one (the designer's 42, components.json `list-item`; B-103); 0 keeps every row at its height.
     */
    val lines: Int = 0,
    /**
     * A row the app drops fades only its content, its surface and dividers staying until its place has closed: an
     * options list whose options change while it is open, so its height changes over `field.merge` rather than its
     * last row fading into the ground (the designer's 29, B-105). Else the row fades as one (B-103).
     */
    val fadesContentOnly: Boolean = false,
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

    /** The row's opacity while the app's removal fades it over `overlay.fade` (B-103); `null` when it is not fading. */
    var fade by mutableStateOf<Float?>(null)

    /** The app has been told to delete it (a swipe, a key): its leaving the list is that delete, already drawn. */
    var told = false

    /** The app dropped it from its items; it is still drawn, fading and closing, from the item last seen. */
    var exiting = false

    /** Its exit is over: it leaves the panel at the next composition. */
    var exited by mutableStateOf(false)

    /**
     * The share of `card.gap` above and below it its closing place starts with: a row flown off has the whole gap
     * (the engine's spacer); one faded out in its place has the gap it stood apart by, none in a joined panel.
     */
    var closeGaps = 1.0
}

/**
 * The keys to draw: [keys] as listed, and each key of [previous] the app no longer lists but [keep] holds kept in its
 * place among them, after the key it followed — a row or a chip the app removed, still fading and closing (B-103).
 */
internal fun keepInPlace(
    previous: List<Any>,
    keys: List<Any>,
    keep: (Any) -> Boolean,
): List<Any> {
    val listed = keys.toHashSet()
    val shown = ArrayList<Any>(keys)
    var at = 0
    for (k in previous) {
        if (k in listed) {
            at = shown.indexOf(k) + 1
        } else if (keep(k)) {
            shown.add(at, k)
            at++
        }
    }
    return shown
}

/** Where `p` stands for a smoothstep that has reached [v]: a closing that starts from a row still growing in. */
internal fun smoothstepInverse(v: Double): Double {
    var lo = 0.0
    var hi = 1.0
    repeat(40) {
        val mid = (lo + hi) / 2
        if (smoothstep(mid) < v) lo = mid else hi = mid
    }
    return (lo + hi) / 2
}

/**
 * The stateful panel under [FieldCardPanel], [FieldList] and the combo field's options: a row per item of [items] by
 * [key], each a control; [onDelete] is called with a row's item once it has flown off and its spacer closed. A row
 * whose key stays listed after that grows back in; a key that arrives after the first composition grows in over
 * `field.merge`; a key the app drops otherwise fades over `overlay.fade` and its place closes over `field.merge`,
 * drawn from the item last seen (B-103).
 */
@Composable
internal fun <T> SwipePanel(
    items: List<T>,
    key: (T) -> Any,
    rowHeight: Dp,
    modifier: Modifier,
    style: PanelStyle,
    selected: (T) -> Boolean,
    separated: (T) -> Boolean,
    enabled: (T) -> Boolean,
    draggable: Boolean,
    onClick: ((T) -> Unit)?,
    onDelete: ((T) -> Unit)?,
    highlighted: (T) -> Boolean = { false },
    row: @Composable BoxScope.(item: T) -> Unit,
) {
    val reduced = FieldTheme.reducedMotion
    val host = LocalFieldHost.current
    // A wave stays in the layer it was sent from (B-98).
    val fieldLayer = LocalFieldLayer.current
    val strings = FieldTheme.strings
    val scope = rememberCoroutineScope()
    val states = remember { HashMap<Any, PanelRowState>() }
    // The item last seen for each key: a row the app drops is drawn from it while it fades and closes (B-103).
    val seen = remember { HashMap<Any, T>() }
    val drawn = remember { arrayOf<List<Any>>(emptyList()) }
    val composed = remember { mutableStateOf(false) }
    var fx by remember { mutableDoubleStateOf(Double.NaN) }
    var panel by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val keys = items.map(key)
    items.forEachIndexed { i, item -> seen[keys[i]] = item }
    val currentItems by rememberUpdatedState(items)
    val currentKey by rememberUpdatedState(key)
    val currentOnDelete by rememberUpdatedState(onDelete)
    // Read afresh where a gesture ends: a row's gesture outlives the composition it started in (B-89 F-list-02).
    val currentReduced by rememberUpdatedState(reduced)
    // A key the app dropped stays drawn while it exits: one already deleted by its swipe or a key is gone, and under
    // reduced motion the app's removal is at once; a row still flying off is drawn to the end of its own exit.
    val shown =
        keepInPlace(drawn[0], keys) { k ->
            val s = states[k]
            s != null && !s.exited && !s.told && (s.leaving || !reduced)
        }
    val list =
        shown.map { k ->
            states.getOrPut(k) {
                PanelRowState(k).also {
                    if (composed.value) {
                        it.born = 0f
                    } else if (separated(seen.getValue(k))) {
                        // Separated when the panel is first composed, it stands apart from its first frame, as a row
                        // selected then is lit from it: a panel put in place of one whose row stood apart goes on
                        // from there, rather than parting it again from nothing (B-109).
                        it.apart = 1f
                    }
                }
            }
        }
    val listed = keys.toHashSet()
    val rowItems = shown.map { k -> seen.getValue(k) }

    suspend fun grow(
        s: PanelRowState,
        from: Float = 0f,
    ) {
        if (!currentReduced) {
            animate(
                from,
                1f,
                animationSpec = tween((FieldTokens.Field.MERGE_MS * (1 - from)).toInt(), easing = LinearEasing),
            ) { v, _ ->
                s.born =
                    v
            }
        }
        s.born = null
    }

    // The app dropped the row: it fades over `overlay.fade` from where it stands, then its place closes over
    // `field.merge`, from the height it has if it was still growing in, and it leaves the panel (B-103).
    fun exit(s: PanelRowState) {
        s.exiting = true
        // A row flying off ends with its own spacer closing.
        if (s.leaving) return
        s.motion?.cancel()
        s.motion =
            scope.launch {
                val from = s.fade ?: 1f
                if (!currentReduced) {
                    animate(
                        from,
                        0f,
                        animationSpec =
                            tween((FieldTokens.Motion.OVERLAY_FADE_MS * from).toInt(), easing = SmoothstepEasing),
                    ) { v, _ ->
                        s.fade =
                            v
                    }
                }
                s.fade = 0f
                if (style.fadesContentOnly) {
                    // An option's surface stays: it shrinks into the panel as a row grows in, backwards, over
                    // `field.merge`, and the panel's edge comes up with it (the designer's 29, B-105). A gap closing
                    // under the last row drew nothing, and the panel's edge jumped up a row once the word had faded.
                    val shrinkFrom = s.born ?: 1f
                    if (!currentReduced) {
                        animate(
                            shrinkFrom,
                            0f,
                            animationSpec =
                                tween((FieldTokens.Field.MERGE_MS * shrinkFrom).toInt(), easing = LinearEasing),
                        ) { v, _ ->
                            s.born =
                                v
                        }
                    }
                    s.born = 0f
                    s.exited = true
                    return@launch
                }
                val start = s.born?.let { b -> smoothstepInverse(1 - smoothstep(b.toDouble())).toFloat() } ?: 0f
                s.born = null
                s.closeGaps = s.apart.toDouble()
                s.gone = start
                if (!currentReduced) {
                    animate(
                        start,
                        1f,
                        animationSpec =
                            tween(
                                (FieldTokens.Field.MERGE_MS * (1 - start)).toInt(),
                                easing = LinearEasing,
                            ),
                    ) { v, _ ->
                        s.gone =
                            v
                    }
                }
                s.gone = 1f
                s.exited = true
            }
    }

    SideEffect {
        composed.value = true
        drawn[0] = shown
        for (s in list) {
            if (s.key in listed) {
                // Told to delete and still listed: the app kept it, and it grows back in.
                s.told = false
                if (s.exiting) {
                    // Listed again before its exit ended: whole again where it stands, or growing back from its
                    // closing place; a row flying off goes on, and the app is told as ever.
                    s.exiting = false
                    s.exited = false
                    if (!s.leaving) {
                        s.motion?.cancel()
                        s.fade = null
                        if (s.gone != null) {
                            s.closeGaps = 1.0
                            s.gone = null
                            s.born = 0f
                            s.motion = scope.launch { grow(s) }
                        } else if (s.born != null) {
                            // An option shrinking into the panel grows back from where it stands.
                            val from = s.born ?: 0f
                            s.motion = scope.launch { grow(s, from) }
                        }
                    }
                }
            } else if (!s.exiting) {
                exit(s)
            }
        }
        states.keys.retainAll(shown.toSet())
        seen.keys.retainAll(shown.toSet())
    }

    // Let go past 110 dp, or deleted from the keyboard: the row flies off over `field.split`, its spacer closes over
    // `field.merge` (the prototype's `rel` and `gone`), and only then is the app told.
    fun remove(s: PanelRowState) {
        if (s.leaving || s.exiting) return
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
                // Dropped by the app while it flew: its exit was this one.
                if (s.exiting) {
                    s.exited = true
                    return@launch
                }
                currentItems.firstOrNull { currentKey(it) == s.key }?.let { item ->
                    s.told = true
                    currentOnDelete?.invoke(item)
                }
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
                val item = rowItems[i]
                val on = enabled(item)
                val pressedNow by s.control.source.collectIsPressedAsState()
                val hovered by s.control.source.collectIsHoveredAsState()
                val focused by s.control.source.collectIsFocusedAsState()
                val held by animateFloatAsState(
                    if (pressedNow && on) 1f else 0f,
                    tween(if (reduced) 0 else PRESS_MS, easing = SmoothstepEasing),
                    label = "held",
                )
                // A mouse's tint, or a list's highlighted option, comes and goes over `press.fade` and gives way to
                // the press (the designer's 27, B-107).
                val hover = rememberHoverShown(on && (hovered || highlighted(item)))
                // The selection turns over 160 ms, at once under reduced motion (B-89 F-list-09).
                val chosenTarget = if (selected(item)) 1f else 0f
                val turned by animateFloatAsState(
                    chosenTarget,
                    tween(TURN_MS, easing = SmoothstepEasing),
                    label = "selected",
                )
                val apartTarget = if (separated(item)) 1f else 0f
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
                    hover * (1f - held),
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
        rowEnabled = { enabled(rowItems[it]) },
        selection = { looks[it].selection },
        hovered = { looks[it].hovered },
        ringed = { looks[it].ringed },
        onRowPlaced = { i, c -> list[i].control.coordinates = c },
        rowKey = { list[it].key },
        rowAlpha = { list[it].fade ?: 1f },
        closeGaps = { list[it].closeGaps },
        rowModifier = { i ->
            val s = list[i]
            val item = rowItems[i]
            val on = enabled(item)
            var m: Modifier = Modifier
            if (s.exiting || s.key !in listed) {
                // A row the app dropped is drawn, not used: no click, drag, key or reader's action reaches it (B-103).
                m = Modifier.clearAndSetSemantics { }
            } else if (clickable) {
                // Read here, in composition: the semantics block runs later and again whenever a state it read
                // changes, and an app shortening its list in place would have it read a row past the end (B-76).
                val chosen = selected(item)
                // A click goes to the row's key, wherever it stands by then.
                val key = s.key
                m =
                    m
                        .semantics { this.selected = chosen }
                        .fieldClickable(
                            s.control,
                            { currentItems.firstOrNull { currentKey(it) == key }?.let { onClick(it) } },
                            on,
                            Role.Button,
                        )
            } else if (deletable) {
                m = m.focusable(on, s.control.source)
            }
            val live = !s.exiting && s.key in listed
            if (live && deletable && on) {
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
            if (live &&
                on &&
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
    ) { row(rowItems[it]) }
}

/** What a row shows besides its prim. */
private class RowLook(
    val pressed: Float,
    /** The hover's tint, 0..1. */
    val hovered: Float,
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

/** What a panel's children are, to its layout: the plate, the trash, the over-drawing, and per row its block and its row. */
private class PanelSlot(
    val kind: Int,
    val row: Int = -1,
) {
    override fun equals(other: Any?): Boolean = other is PanelSlot && other.kind == kind && other.row == row

    override fun hashCode(): Int = kind * 31 + row
}

private const val SLOT_PLATE = 0
private const val SLOT_TRASH = 1
private const val SLOT_OVER = 2
private const val SLOT_STAND = 3
private const val SLOT_ROW = 4
private const val SLOT_PROBE = 5
private const val SLOT_BODY = 6

/**
 * Where a panel's rows stand once each has its height (B-103): the engine lays rows of one height, as the prototype's
 * `scene` does (D3); each live row's top and height here are the engine's, moved down by what the rows and the
 * closing spacers above it have grown past that height, and the row's own height its full height at the engine's
 * share. Written by the layout, read by the drawing of the dividers and necks.
 */
private class PanelPlaced {
    var ys = DoubleArray(0)
    var hs = DoubleArray(0)
    val version = mutableIntStateOf(0)

    fun set(
        y: DoubleArray,
        h: DoubleArray,
    ) {
        if (y.contentEquals(ys) && h.contentEquals(hs)) return
        ys = y
        hs = h
        version.intValue++
    }
}

/**
 * The panel drawn from its [rows] as the swipe prototype lays them out, the neck centred on [fx] (dp from the
 * panel's left; NaN is the middle). Internal, for the stateful panels and the tests, which freeze a state.
 *
 * With [PanelStyle.lines] a row is as tall as its content with the room a one-line row leaves above and below it,
 * at least [rowHeight], its content cut at that many lines of `type.body` (B-103); the rows under it, and the panel,
 * move down by what it has grown.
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
    hovered: (Int) -> Float = { 0f },
    ringed: (Int) -> Boolean = { false },
    onRowPlaced: (Int, LayoutCoordinates) -> Unit = { _, _ -> },
    rowKey: (Int) -> Any = { it },
    rowAlpha: (Int) -> Float = { 1f },
    closeGaps: (Int) -> Double = { 1.0 },
    rowModifier: @Composable (index: Int) -> Modifier = { Modifier },
    row: @Composable BoxScope.(index: Int) -> Unit,
) {
    val colors = FieldTheme.colors
    val reduced = FieldTheme.reducedMotion
    val localDensity = LocalDensity.current
    val rh = rowHeight.value.toDouble()
    // A row's content keeps the room a one-line row of `type.body` leaves it, 16 dp at most (`list-item` «отступ 16»;
    // 12 in a dense row of 48), and grows to [PanelStyle.lines] lines of it (B-103, D14).
    val line =
        with(localDensity) {
            FieldTheme.typography.body.lineHeight
                .toDp()
        }.value.toDouble()
    val grows = style.lines > 0
    val vpad = if (grows) ((rh - line) / 2).coerceIn(0.0, ROW_PADDING.toDouble()) else 0.0
    val cap = if (grows) maxOf(rh - 2 * vpad, style.lines * line) else rh
    // Each row's full height by its key, as its content last measured it; a row closing keeps the one it had.
    val fulls = remember { HashMap<Any, Double>() }
    val placed = remember { PanelPlaced() }
    val paints = FieldPaints.of(colors, FieldTheme.mode)
    // The panel's width: the one it is given, or with none (a horizontal scroll) its widest row's content and the
    // row's padding, as a chip with no width is as wide as its words (B-59).
    val body: @Composable (Double) -> Unit = { w ->
        val prims = swipeList(rows, if (fx.isNaN()) w / 2 else fx, 0.0, w, rh, 0.0, colors.containerPaints(), reduced)
        val live = rows.indices.filter { rows[it].on }
        val blocks = prims.filter { it.k == "n" }
        // The dividers and necks, each with the live row it hangs under: they move with that row's bottom and the
        // next row's top, and fade with the row the app is removing.
        val over = ArrayList<Pair<FieldPrim, Int>>()
        var last = -1
        for (p in prims) {
            when (p.k) {
                "n" -> {
                    last++
                }

                "v" -> {
                    over += p to last
                }

                "neck" -> {
                    val j = blocks.indices.minByOrNull { abs(blocks[it].y + blocks[it].h - 0.2 - p.y0!!) } ?: continue
                    over += p to j
                }
            }
        }
        val under = live.indexOfFirst { abs(rows[it].dx) > 1 }
        // The plate stands under a row dragged with an action, the trash on it; a drag without one, the card
        // panel's, tears the row away over bare ground (the designer's 46, B-103).
        val plate = if (style.deletes) prims.firstOrNull { it.k == "c" } else null
        val trash =
            if (style.deletes && under >= 0) {
                ((abs(rows[live[under]].dx) - ACTION_FROM) / ACTION_OVER).coerceIn(0.0, 1.0)
            } else {
                0.0
            }
        Layout(
            content = {
                plate?.let { c ->
                    Box(
                        Modifier
                            .layoutId(PanelSlot(SLOT_PLATE))
                            .drawBehind { drawRect(c.col!!.color(), alpha = (c.al ?: 1.0).toFloat()) },
                    )
                }
                if (trash > 0) {
                    Box(Modifier.layoutId(PanelSlot(SLOT_TRASH)).alpha(trash.toFloat())) {
                        FieldIcon(FieldIcons.Delete, null, tint = colors.error)
                    }
                }
                blocks.forEachIndexed { j, p ->
                    val i = live[j]
                    // A selected or pressed row stands as a block of its own over the panel, above its dividers, its
                    // edges drawn and its slot left as it was (the list page's «Выбрана», «Нажатие»; B-26).
                    val chosen = selection(i)
                    val standing = chosen > 0f || rows[i].pressed > 0
                    // The content fades in over the last 30 % of a row's growth (the prototype's labels:
                    // `(vis − 0.7) / 0.3`).
                    val shown = ((p.h / rh - 0.7) / 0.3).coerceIn(0.0, 1.0).toFloat()
                    val faded = if (style.fadesContentOnly) 1f else rowAlpha(i)
                    val content = if (style.fadesContentOnly) shown * rowAlpha(i) else shown
                    // A row's composition follows its item, not its place: a row above leaving the list must not
                    // start the rows under it over, a drag, a focus and their content with them (B-89 F-list-01).
                    key(rowKey(i)) {
                        if (standing) {
                            Box(
                                Modifier
                                    .layoutId(PanelSlot(SLOT_STAND, j))
                                    .graphicsLayer { alpha = faded }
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
                        val k = rowKey(i)
                        PanelRow(
                            Modifier.layoutId(PanelSlot(SLOT_ROW, j)),
                            i,
                            p,
                            chosen,
                            rowEnabled(i),
                            style,
                            standing,
                            hovered(i),
                            ringed(i),
                            content,
                            faded,
                            RowSize(rh, vpad, cap, grows) { fulls[k] = it },
                            onRowPlaced,
                            rowModifier,
                            row,
                        )
                    }
                }
                Box(
                    Modifier.layoutId(PanelSlot(SLOT_OVER)).zIndex(1f).drawBehind {
                        placed.version.intValue
                        val ys = placed.ys
                        val hs = placed.hs
                        scale(density, density, Offset.Zero) {
                            for ((p, j) in over) {
                                if (j !in ys.indices) continue
                                val bottom = ys[j] + hs[j]
                                val a = if (style.fadesContentOnly) 1f else rowAlpha(live[j])
                                if (p.k == "v") {
                                    drawRect(
                                        paints.divider.color(),
                                        Offset(p.x.toFloat(), (bottom - 0.5).toFloat()),
                                        Size(p.w.toFloat(), p.h.toFloat()),
                                        alpha = a,
                                    )
                                } else if (j + 1 in ys.indices) {
                                    val moved =
                                        FieldPrim(
                                            p.k,
                                            p.x,
                                            p.y,
                                            p.w,
                                            p.h,
                                            p.r,
                                            xl = p.xl,
                                            xr = p.xr,
                                            y0 = bottom - 0.2,
                                            y1 = ys[j + 1] + 0.2,
                                            f = p.f,
                                            ecol = p.ecol,
                                            col = p.col,
                                        )
                                    drawNeck(moved, paints, a)
                                }
                            }
                        }
                    },
                )
            },
        ) { measurables, c ->
            val d = this.density
            val byId = measurables.associateBy { it.layoutId as PanelSlot }
            val wpx = c.maxWidth
            // The rows first: each measures its content and learns its full height.
            val rowPlaceables =
                blocks.indices.map { j ->
                    byId
                        .getValue(
                            PanelSlot(SLOT_ROW, j),
                        ).measure(Constraints.fixedWidth((blocks[j].w * d).roundToInt()))
                }
            fulls.keys.retainAll(rows.indices.map(rowKey).toSet())

            fun fullOf(i: Int): Double = if (grows) fulls[rowKey(i)] ?: rh else rh
            val ys = DoubleArray(blocks.size)
            val hs = DoubleArray(blocks.size)
            var shift = 0.0
            var j = 0
            for (i in rows.indices) {
                val r = rows[i]
                if (!r.on) {
                    val g = if (reduced) 1.0 else r.gone ?: 1.0
                    // The engine's spacer is a row of one height with the whole gap above and below it; this one is the
                    // row's own height and the gap it had (B-103).
                    if (g < 1) shift += (fullOf(i) - rh - 2 * GAP * (1 - closeGaps(i))) * (1 - smoothstep(g))
                    continue
                }
                val p = blocks[j]
                val full = fullOf(i)
                val h = if (full == rh) p.h else full * p.h / rh
                ys[j] = p.y + shift
                hs[j] = h
                shift += h - p.h
                j++
            }
            placed.set(ys, hs)
            val total = swipeListHeight(rows, rh, reduced) + shift
            val hpx = c.constrainHeight((total * d).roundToInt())
            val plateP =
                plate?.let {
                    byId[PanelSlot(SLOT_PLATE)]?.measure(
                        Constraints.fixed(
                            (it.w * d).roundToInt(),
                            ((fullOf(live[under]) - (rh - it.h)) * d).roundToInt().coerceAtLeast(0),
                        ),
                    )
                }
            val trashP = byId[PanelSlot(SLOT_TRASH)]?.measure(Constraints())
            val stands =
                blocks.indices.associateWith { k ->
                    byId[PanelSlot(SLOT_STAND, k)]?.measure(
                        Constraints.fixed((blocks[k].w * d).roundToInt(), (hs[k] * d).roundToInt()),
                    )
                }
            val overP = byId.getValue(PanelSlot(SLOT_OVER)).measure(Constraints.fixed(wpx, hpx))
            layout(c.constrainWidth(wpx), hpx) {
                if (plate != null && plateP != null) {
                    plateP.place((plate.x * d).roundToInt(), ((plate.y - blocks[under].y + ys[under]) * d).roundToInt())
                }
                if (trashP != null) {
                    val dx = rows[live[under]].dx
                    val x = if (dx < 0) w - ACTION_RIGHT else ACTION_LEFT.toDouble()
                    trashP.place(
                        (x * d).roundToInt(),
                        ((ys[under] + (fullOf(live[under]) - ACTION_SIZE) / 2) * d).roundToInt(),
                    )
                }
                blocks.forEachIndexed { k, p ->
                    val x = (p.x * d).roundToInt()
                    val y = (ys[k] * d).roundToInt()
                    stands[k]?.place(x, y)
                    rowPlaceables[k].place(x, y)
                }
                overP.place(0, 0)
            }
        }
    }
    SubcomposeLayout(modifier.fillMaxWidth()) { c ->
        val wpx =
            if (c.hasBoundedWidth) {
                c.maxWidth
            } else {
                val pad = ROW_PADDING.dp.roundToPx()
                val probes =
                    subcompose(PanelSlot(SLOT_PROBE)) {
                        rows.indices.filter { rows[it].on }.forEach { i -> Box { row(i) } }
                    }
                val room = Constraints(maxHeight = (cap * density).roundToInt())
                (probes.maxOfOrNull { it.measure(room).width } ?: 0) + 2 * pad
            }
        val w = wpx / density.toDouble()
        val panel = subcompose(PanelSlot(SLOT_BODY)) { body(w) }.single().measure(Constraints(wpx, wpx, 0, c.maxHeight))
        layout(wpx, c.constrainHeight(panel.height)) { panel.place(0, 0) }
    }
}

/** How a row is sized: [rowHeight] and its content's room, and where it reports the full height it measured. */
private class RowSize(
    val rowHeight: Double,
    val vpad: Double,
    val cap: Double,
    val grows: Boolean,
    val report: (Double) -> Unit,
)

@Composable
private fun PanelRow(
    modifier: Modifier,
    index: Int,
    p: FieldPrim,
    chosen: Float,
    enabled: Boolean,
    style: PanelStyle,
    standing: Boolean,
    hovered: Float,
    ringed: Boolean,
    shown: Float,
    faded: Float,
    sizing: RowSize,
    onRowPlaced: (Int, LayoutCoordinates) -> Unit,
    rowModifier: @Composable (index: Int) -> Modifier,
    row: @Composable BoxScope.(index: Int) -> Unit,
) {
    val colors = FieldTheme.colors
    val tint = hoverOverlay(FieldTheme.mode)
    val block = enabled || !style.disabledBlock
    // Lit by its drag (the engine's `s`) or by its selection's turn, whichever is the more.
    val lit = maxOf((p.s ?: 0.0).toFloat(), chosen)
    // A row selected, pressed or lit past half by its drag stands on the accent fill: its words are the text colour
    // there (B-64).
    val onFill = block && (lit >= 0.5f || (p.p ?: 0.0) >= 0.5)
    Layout(
        content = {
            Box(Modifier.alpha(shown), contentAlignment = Alignment.CenterStart) {
                CompositionLocalProvider(LocalFieldOnAccentFill provides onFill) { row(index) }
            }
        },
        modifier =
            modifier
                .zIndex(if (standing) 2f else 0f)
                .then(rowModifier(index))
                .onPlaced { onRowPlaced(index, it) }
                // A row the app removes fades as one, its block, edges and content together (B-103): the shape's own
                // `alpha` draws its edge and its fill each at that alpha, and mid-fade the edge under the fill shows
                // through, a band lighter than both the fill and the ground in the dark theme, darker in the light.
                .graphicsLayer { alpha = faded }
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
                    if (!style.hoverTint || hovered <= 0f) return@drawBehind
                    // Over the row's surface: inside its edges, and half a divider in where it joins a neighbour.
                    val ew = FieldEngineConstants.EDGE_WIDTH.toFloat()
                    val top = (if (p.it == 0.0) 0.5f else ew).dp.toPx()
                    val bottom = (if (p.ib == 0.0) 0.5f else ew).dp.toPx()
                    val side = ew.dp.toPx()
                    drawRect(
                        tint,
                        Offset(side, top),
                        Size(size.width - 2 * side, size.height - top - bottom),
                        alpha = hovered,
                    )
                },
    ) { measurables, c ->
        val pad = ROW_PADDING.dp.roundToPx()
        val inner = (c.maxWidth - 2 * pad).coerceAtLeast(0)
        val d = density
        if (sizing.grows) {
            // As tall as its content with the room a one-line row leaves, at least the row's height, the content
            // cut at its lines (B-103).
            val content = measurables.single().measure(Constraints(inner, inner, 0, (sizing.cap * d).roundToInt()))
            val full = maxOf(sizing.rowHeight, content.height / d + 2 * sizing.vpad)
            sizing.report(full)
            val h = if (full == sizing.rowHeight) p.h else full * p.h / sizing.rowHeight
            val hpx = (h * d).roundToInt()
            layout(c.maxWidth, hpx) {
                content.place(pad, Alignment.CenterVertically.align(content.height, hpx))
            }
        } else {
            val hpx = (p.h * d).roundToInt()
            val content = measurables.single().measure(Constraints.fixed(inner, hpx))
            layout(c.maxWidth, hpx) { content.place(pad, 0) }
        }
    }
}
