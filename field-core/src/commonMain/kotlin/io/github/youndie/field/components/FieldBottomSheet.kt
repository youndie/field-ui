package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldOverlay
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.shape.rememberHoverShown
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** components.json `bottom-sheet`: «ручка 32 × 2 в 10 от верха, строки 48–56»; the rows start 22 from the top and end 22 above the bottom (R4-Containment). */
private const val HANDLE_W = 32
private const val HANDLE_TOP = 10
private const val CONTENT_TOP = 22
private const val CONTENT_BOTTOM = 22
private const val ROW = 48

/** A pressed row is a block 4 dp in from the sheet's sides, its text 12 more (R4-Containment, «Нажатие на пункт»). */
private const val ROW_INSET = 4
private const val ROW_TEXT = 12

/** components.json `bottom-sheet`: «затемнение фона 50% чёрного». */
private const val SCRIM = 0.5f

/** Dragged down past a third of its height, a sheet is let go (designed here, research D14). */
private const val DISMISS_SHARE = 1f / 3

/**
 * Let go moving down faster than this, in dp a second, a dragged sheet is dismissed however far it went (designed here,
 * research D14, B-89): a flick of 40 dp in 32 ms is about 1 250; a slow drag let go is under 200.
 */
private const val FLICK = 500

/** Milliseconds a second: a drag's velocity is in px a second, the exit's curve in px a millisecond. */
private const val MS_PER_S = 1000f

/**
 * The exit of a sheet let go by a drag past its threshold (the designer's 30, B-99), as the share of its [height] it
 * travels down from where the finger let it go — past the edge, wherever that was — over at most `field.split`
 * (240 ms), sooner for a fast finger, without overshoot. The curve is the cubic Hermite that leaves with the finger's
 * [speed] (px a millisecond, down) and arrives at rest: its slope stays positive while that speed times the time is at
 * most three heights, so a faster finger shortens the time instead.
 */
internal fun flingExit(
    speed: Float,
    height: Float,
): androidx.compose.animation.core.TweenSpec<Float> {
    val v = speed.coerceAtLeast(0f)
    val split = FieldTokens.Field.SPLIT_MS.toFloat()
    val time = if (v > 0f) minOf(split, 3 * height / v) else split
    val k = v * time / height
    return tween(
        time.roundToInt().coerceAtLeast(1),
        easing = { s -> s * s * (3 - 2 * s) + k * s * (1 - s) * (1 - s) },
    )
}

/** The content shows over the last 15 % of a growth from a source, as the FAB's sheet's does. */
private const val CONTENT_FROM = 0.85f

/**
 * A bottom sheet (B-28; components.json `bottom-sheet`): the screen's width, as tall as its [content], over a scrim
 * of 50 % black — fill the screen with it — and never higher than the screen less `sheet.scrimStrip` (56), so a strip
 * of the scrim stays above it; its block runs `sheet.overhang` (4) past the screen's bottom, so its edge and corners
 * there are not seen (B-99). It grows from [source] — a rectangle in root coordinates, as
 * `boundsInRoot()` gives, of what opened it — with the FAB's morph over `field.morph`, its content showing over
 * the last 15 %; without a source it comes up from the bottom edge. A handle of 32 × 2 stands 10 dp from its top.
 * A tap on the scrim, Escape, or a drag down past a third of its height calls [onDismiss]. Under reduced motion it
 * fades in and out over 150 ms where it stands. The keyboard's focus moves into it as it opens and stays in it, Tab
 * going round its rows; as it goes, [returnFocus] — the opener's — takes the focus back, and without one the focus is
 * left to the window. A reader is offered «Dismiss», which calls [onDismiss] (the designer's answers 32 and 34, B-99).
 *
 * On a phone drawn edge to edge, its block runs under the navigation bar and a bar or cut-out at the sides, and its
 * rows keep out of them (`WindowInsets.safeDrawing`, B-114): its last row above the navigation bar, the block that much
 * taller; and the strip of scrim above a sheet as tall as the screen is `sheet.scrimStrip` below the status bar, not
 * under it. Insets the app consumed around it are not taken again; on the desktop they are zero.
 */
@Composable
public fun FieldBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    source: Rect? = null,
    returnFocus: FocusRequester? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduced = FieldTheme.reducedMotion
    val scope = rememberCoroutineScope()
    val morphMs =
        if (reduced) FieldTokens.ReducedMotion.MORPH_CROSSFADE_MS.toInt() else FieldTokens.Field.MORPH_MS.toInt()
    val shownBy = remember { Animatable(if (visible) 1f else 0f) }
    val m = shownBy.value
    var drag by remember { mutableFloatStateOf(0f) }
    // The spring back after a short drag: a grab stops it, so the finger takes the sheet from where it stands (B-89).
    val going = remember { arrayOfNulls<Job>(1) }
    // Measured in layout, read when a drag stops: no state, so the layout writes nothing it would read again.
    val sheetHeight = remember { floatArrayOf(0f) }
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Let go by a drag past its threshold, it leaves from the finger at once, on its own (B-99): the drag carries it
    // down and the scrim's share fades with it; the app's `visible` turning false then only waits for it to be gone.
    var flung by remember { mutableStateOf(false) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(visible) {
        if (visible) {
            // Reopened while a dragged-away sheet still leaves, the drag folds back over the opening, not in one frame
            // (B-89), and the scrim with it.
            flung = false
            if (drag != 0f) {
                going[0]?.cancel()
                if (shownBy.value <= 0.004f) {
                    drag = 0f
                } else {
                    going[0] =
                        scope.launch {
                            animate(drag, 0f, animationSpec = tween(morphMs, easing = SmoothstepEasing)) { v, _ ->
                                drag = v
                            }
                        }
                }
            }
            if (fade.value < 1f) launch { fade.animateTo(1f, tween(morphMs, easing = SmoothstepEasing)) }
            shownBy.animateTo(1f, tween(morphMs, easing = SmoothstepEasing))
        } else if (flung) {
            going[0]?.join()
            shownBy.snapTo(0f)
            flung = false
        } else {
            shownBy.animateTo(0f, tween(morphMs, easing = SmoothstepEasing))
        }
    }
    if (m <= 0.004f) return
    val shown by rememberUpdatedState(visible)
    // In as it opens, round its rows while open, back to the opener as it goes, not once it has gone, so no key reaches
    // a row on its way down (B-89, B-99).
    val focus = rememberModalFocus(visible, returnFocus)
    val flick = with(LocalDensity.current) { FLICK.dp.toPx() }
    val overhang =
        with(LocalDensity.current) {
            FieldTokens.Layers.SHEET_OVERHANG.dp
                .roundToPx()
                .toFloat()
        }
    val strip =
        with(LocalDensity.current) {
            FieldTokens.Layers.SHEET_SCRIM_STRIP.dp
                .roundToPx()
        }

    // Let go: past a third, or moving down faster than a flick, it is dismissed; else it springs back (B-28, B-89).
    fun settle(velocity: Float) {
        if (drag > sheetHeight[0] * DISMISS_SHARE || (drag > 0f && velocity > flick)) {
            // The designer's 30: it leaves at once, from the finger's speed, within `field.split`, without overshoot;
            // under reduced motion it fades where it stands, as Escape and the scrim let it go.
            val height = sheetHeight[0]
            if (!reduced && height > 0f) {
                going[0]?.cancel()
                flung = true
                val exit = flingExit(velocity / MS_PER_S, height)
                val from = drag
                going[0] =
                    scope.launch {
                        launch { fade.animateTo(0f, exit) }
                        animate(0f, 1f, animationSpec = exit) { v, _ -> drag = from + height * v }
                        // Kept by the app, it comes back up as a short drag springs back.
                        if (shown) {
                            flung = false
                            launch { fade.animateTo(1f, tween(morphMs, easing = SmoothstepEasing)) }
                            animate(drag, 0f, animationSpec = tween(morphMs, easing = SmoothstepEasing)) { v, _ ->
                                drag = v
                            }
                        }
                    }
            }
            onDismiss()
        } else {
            going[0] =
                scope.launch {
                    animate(drag, 0f, animationSpec = tween(FieldTokens.Field.MERGE_MS.toInt())) { v, _ -> drag = v }
                }
        }
    }
    val dragState =
        rememberDraggableState { delta -> if (visible) drag = (drag + delta).coerceAtLeast(0f) }
    // Rows that do not fit scroll between the handle and the bottom (B-89). A finger's scroll the rows do not take at
    // their top drags the sheet, and pushed back up the sheet gives way before the rows scroll; a wheel, with nothing
    // to let go, only scrolls. The mouse, which drags no scroll in Compose, keeps the sheet's own drag.
    val pressed = remember { booleanArrayOf(false) }
    val release = rememberUpdatedState<(Float) -> Unit> { settle(it) }
    val connection =
        remember {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (available.y >= 0f || drag <= 0f) return Offset.Zero
                    going[0]?.cancel()
                    val take = maxOf(available.y, -drag)
                    drag += take
                    return Offset(0f, take)
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (available.y <= 0f || !pressed[0] || !shown) return Offset.Zero
                    going[0]?.cancel()
                    drag += available.y
                    return Offset(0f, available.y)
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (drag <= 0f) return Velocity.Zero
                    release.value(available.y)
                    return available
                }
            }
        }
    // An overlay: its surface and what it holds take light only from the sources inside it, never from the page
    // beneath (B-91). Behind a scrim, the medium is its own while it is open: its waves stay in it (B-98).
    FieldOverlay(scrim = true) {
        Layout(
            {
                Box(
                    Modifier
                        .background(Color.Black.copy(alpha = SCRIM * m * fade.value))
                        // Taps only: a clickable would also take the keyboard's focus.
                        .pointerInput(visible) { if (visible) detectTapGestures { onDismiss() } },
                )
                Box(
                    Modifier.fieldShape(
                        FieldShapeKind.Block,
                        radius = FieldTokens.Shape.RADIUS.dp,
                        alpha = if (reduced) m else 1f,
                    ),
                )
                Column(
                    Modifier
                        .alpha(
                            when {
                                reduced -> m
                                source == null -> 1f
                                else -> ((m - CONTENT_FROM) / (1 - CONTENT_FROM)).coerceIn(0f, 1f)
                            },
                        ).then(if (visible) Modifier else Modifier.leaving())
                        // A reader's «Dismiss» does what Escape and the scrim do, while it is open (B-99, the designer's 34).
                        .semantics {
                            if (visible) {
                                dismiss {
                                    onDismiss()
                                    true
                                }
                            }
                        }
                        // The focus stays inside while it is open, Tab going round (B-89, B-99); leaving, it may go back.
                        .modalFocusGroup(focus, visible)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                pressed[0] = true
                                try {
                                    do {
                                        val e = awaitPointerEvent(PointerEventPass.Initial)
                                    } while (e.changes.any { it.pressed })
                                } finally {
                                    pressed[0] = false
                                }
                            }
                        }.nestedScroll(connection)
                        .draggable(
                            dragState,
                            Orientation.Vertical,
                            onDragStarted = { going[0]?.cancel() },
                            onDragStopped = { settle(it) },
                        )
                        // Its rows keep out of the navigation bar and of a bar or cut-out at the sides (B-114), the
                        // block running on under them to the screen's edges: the column is that much taller, and the
                        // block is its height. The kit reads them itself; insets the app consumed around it are not
                        // taken twice. Zero on the desktop JVM.
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                        ),
                ) {
                    Box(Modifier.fillMaxWidth().height(CONTENT_TOP.dp)) {
                        ModalFocusHolder(focus)
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = HANDLE_TOP.dp)
                                .size(HANDLE_W.dp, FieldTokens.Shape.LINE.dp)
                                .fieldShape(FieldShapeKind.Line, radius = 1.dp),
                        )
                    }
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
                    Spacer(Modifier.height(CONTENT_BOTTOM.dp))
                }
                // The status bar's height, as the app left it unconsumed: measured, never placed (B-114).
                Spacer(Modifier.windowInsetsTopHeight(WindowInsets.safeDrawing))
            },
            modifier
                .clipPast(ScreenEdge.Bottom)
                .onPlaced { root = it }
                .onPreviewKeyEvent { e ->
                    if (visible && e.type == KeyEventType.KeyDown && e.key == Key.Escape) {
                        onDismiss()
                        true
                    } else {
                        false
                    }
                },
        ) { measurables, c ->
            val w = c.maxWidth
            val h = c.maxHeight
            // Content taller than the screen leaves a strip of scrim above the sheet, to see and to tap out of it (the
            // designer's 41, `sheet.scrimStrip`), below the status bar (B-114).
            val top = measurables[3].measure(Constraints(maxWidth = w, maxHeight = h)).height
            val column =
                measurables[2].measure(
                    Constraints(minWidth = w, maxWidth = w, maxHeight = (h - top - strip).coerceAtLeast(0)),
                )
            val sh = column.height.toFloat()
            sheetHeight[0] = sh
            // Its block runs `sheet.overhang` past the screen's bottom, its edge and corners there unseen (the
            // designer's 47); its content stands where it did.
            val final = Rect(0f, h - sh, w.toFloat(), h + overhang)
            val origin = root?.takeIf { it.isAttached }?.positionInRoot() ?: Offset.Zero
            val start =
                when {
                    reduced -> final
                    source != null -> source.translate(-origin.x, -origin.y)
                    else -> final.translate(0f, sh)
                }
            val cur =
                Rect(
                    start.left + (final.left - start.left) * m,
                    start.top + (final.top - start.top) * m + drag,
                    start.right + (final.right - start.right) * m,
                    start.bottom + (final.bottom - start.bottom) * m + drag,
                )
            val scrim = measurables[0].measure(Constraints.fixed(w, h))
            val shape =
                measurables[1].measure(
                    Constraints.fixed(
                        cur.width.roundToInt().coerceAtLeast(0),
                        cur.height.roundToInt().coerceAtLeast(0),
                    ),
                )
            layout(w, h) {
                scrim.place(0, 0)
                shape.place(cur.left.roundToInt(), cur.top.roundToInt())
                column.place(0, cur.top.roundToInt())
            }
        }
    }
}

/**
 * Leaving, the sheet's content answers nothing (B-89): every pointer event is taken before the rows see it, and every
 * key before a focused row hears it, so no row acts after the sheet was let go.
 */
private fun Modifier.leaving(): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }.onPreviewKeyEvent { true }

/**
 * A row of a bottom sheet (B-28): 48 tall, its [text] in `type.body` 16 dp in from the sheet's side. No shape at
 * rest; a mouse over it shows the surface and a press the pressed block, 4 dp in from the sheet's sides.
 */
@Composable
public fun FieldSheetItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState()
    val pressed by state.source.collectIsPressedAsState()
    val hovered by state.source.collectIsHoveredAsState()
    // A mouse's surface comes and goes over `press.fade` (the designer's 27, B-107).
    val hover = rememberHoverShown(enabled && hovered)
    Box(
        modifier
            .fillMaxWidth()
            .height(ROW.dp)
            .padding(horizontal = ROW_INSET.dp)
            .fieldClickable(state, onClick, enabled, Role.Button)
            .fieldControlShape(
                state,
                enabled = enabled,
                kind = if (pressed) FieldShapeKind.Block else FieldShapeKind.Plain,
                radius = FieldTokens.Shape.RADIUS.dp,
                color = if (pressed) null else colors.surface,
                alpha = if (pressed) 1f else hover,
                visible = enabled && (pressed || hover > 0f),
            ).padding(horizontal = ROW_TEXT.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicText(
            text,
            style = FieldTheme.typography.body.copy(color = if (enabled) colors.text else colors.disabled),
            maxLines = 1,
        )
    }
}
