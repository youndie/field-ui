package io.github.youndie.field.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign

/** components.json `carousel`: «высота 120; ширины 200 / 120 / 80 / 56, зазор 8», «подпись в 12 от края». */
private const val HEIGHT = 120
private val WIDTHS = floatArrayOf(200f, 120f, 80f, 56f)
private const val GAP = 8
private const val LABEL_INSET = 12
private const val LABEL_HEIGHT = 24

/**
 * The label shows on an item 120 wide and is gone at 80, fading between (designed here, research D14: the page
 * labels the 200 and the 120, not the 80 or the 56).
 */
private const val LABEL_FULL = 120f
private const val LABEL_GONE = 80f

/** The width of an item at slot [t]: the keylines 200, 120, 80, 56 from the start, 56 past them, shrinking to 56 as it leaves. */
internal fun carouselWidth(t: Float): Float =
    when {
        t <= -1f -> {
            WIDTHS.last()
        }

        t < 0f -> {
            WIDTHS[0] + (WIDTHS[0] - WIDTHS.last()) * t
        }

        t >= WIDTHS.size - 1 -> {
            WIDTHS.last()
        }

        else -> {
            val i = floor(t).toInt()
            WIDTHS[i] + (WIDTHS[i + 1] - WIDTHS[i]) * (t - i)
        }
    }

/** Where an item at slot [t] starts: each keyline the previous one's start plus its width and the gap. */
internal fun carouselStart(t: Float): Float {
    val pitch = WIDTHS.last() + GAP
    if (t < 0f) return pitch * t
    var x = 0f
    var k = 0
    while (k + 1 <= t && k < WIDTHS.size - 1) {
        x += WIDTHS[k] + GAP
        k++
    }
    val rest = t - k
    return x + (if (k < WIDTHS.size - 1) WIDTHS[k] + GAP else pitch) * rest
}

/**
 * A let-go row glides to its item along an ease-out that starts at the speed it was let go at (B-89 F-carousel-02):
 * it takes [GLIDE_REACH] times the distance at that speed, within one to [GLIDE_LONGEST] settles (`field.merge`).
 */
private const val GLIDE_REACH = 1.5f
private const val GLIDE_LONGEST = 3f

/**
 * How long a glide from [from] to [to] takes, in milliseconds, when it starts at [velocity] items a second: one
 * settle (`field.merge`) from rest or against the way to go, longer as the speed is small for the distance.
 */
internal fun carouselGlideMs(
    from: Float,
    to: Float,
    velocity: Float,
): Int {
    val settle = FieldTokens.Field.MERGE_MS.toFloat()
    val d = to - from
    if (d == 0f || velocity == 0f || sign(d) != sign(velocity)) return settle.toInt()
    return (GLIDE_REACH * abs(d) / abs(velocity) * 1000f).coerceIn(settle, GLIDE_LONGEST * settle).toInt()
}

/**
 * Where a glide from [from] to [to] over [durationMs] stands at [s] (0…1): a cubic that leaves [from] at [velocity]
 * items a second and comes to rest on [to]. With no speed it is the smoothstep of a settle. The start's slope is held
 * to at most three times the distance (no overshoot past [to]) and, against the way to go, to the distance itself.
 */
internal fun carouselGlide(
    from: Float,
    to: Float,
    velocity: Float,
    durationMs: Int,
    s: Float,
): Float {
    val d = to - from
    val slope = velocity * durationMs / 1000f
    val m = if (sign(slope) == sign(d)) slope.coerceIn(-3 * abs(d), 3 * abs(d)) else slope.coerceIn(-abs(d), abs(d))
    val s2 = s * s
    val s3 = s2 * s
    return from + d * (3 * s2 - 2 * s3) + m * (s - 2 * s2 + s3)
}

/**
 * The item a scroll with no letting go (a wheel, a trackpad) settles on (B-89 F-carousel-04, decided here): the next
 * one the way it moved from [start], at least one on from [base] — the item it began from, or the one a glide it
 * interrupted was heading to, so each notch steps an item.
 */
internal fun carouselStepTarget(
    position: Float,
    start: Float,
    base: Float,
): Float =
    when {
        position > start -> maxOf(ceil(position), floor(base) + 1)
        position < start -> minOf(floor(position), ceil(base) - 1)
        else -> position.roundToInt().toFloat()
    }

/** What the scroll under way began from: plain fields, written by the scroll itself as it runs. */
private class CarouselScroll {
    /** Where the scroll began; null between scrolls. */
    var start: Float? = null

    /** The item it began from: the one a glide it interrupted was heading to, or where the row stood. */
    var base = 0f

    /** The item a glide under way heads to, until it gets there. */
    var heading: Float? = null

    var gliding = false

    /** A finger drags it: it ends on the nearest item, not the next. */
    var byFinger = false
}

/**
 * A carousel (B-27; components.json `carousel`): a row of [count] blocks 120 tall that stand at the keylines the
 * page draws — 200, 120, 80 and 56 wide, 8 apart — and move through them as the row is scrolled by a finger, a
 * mouse drag or a wheel: an item grows as it nears the start and shrinks to 56 as it leaves, and a let-go row
 * settles on the nearest item over `field.merge`; a flick glides on from its speed to the item it carries the row
 * to, in one motion, and a wheel's turn ends on the next item the way it turned. Each item's [label] stands 12 dp
 * in from its bottom left in `type.label`, fading out between 120 and 80 wide; [content] draws inside the block,
 * clipped to it. With [onClick] the items are buttons: a press squashes one, the keyboard's ring stands round it, and focus brings it to the start.
 * The row is one Tab stop — the item it holds the focus on, else the item at the start — and the arrow keys move the
 * focus to the item before or after it (the designer's 33).
 */
@Composable
public fun FieldCarousel(
    count: Int,
    modifier: Modifier = Modifier,
    label: (Int) -> String? = { null },
    onClick: ((Int) -> Unit)? = null,
    content: @Composable BoxScope.(index: Int) -> Unit = {},
) {
    val density = LocalDensity.current
    val reduced = FieldTheme.reducedMotion
    val scope = rememberCoroutineScope()
    var position by remember { mutableFloatStateOf(0f) }
    val last = (count - 1).coerceAtLeast(0).toFloat()
    val pitchPx = with(density) { (WIDTHS[0] + GAP).dp.toPx() }
    val drags = remember { MutableInteractionSource() }
    val dragged by drags.collectIsDraggedAsState()
    val scroll = remember { CarouselScroll() }
    val scrollable =
        rememberScrollableState { delta ->
            val before = position
            if (scroll.start == null && !scroll.gliding) {
                scroll.start = before
                scroll.base = scroll.heading ?: before
                scroll.heading = null
                scroll.byFinger = dragged
            }
            position = (position - delta / pitchPx).coerceIn(0f, last).onItem()
            (before - position) * pitchPx
        }

    var settling by remember { mutableStateOf<Job?>(null) }

    // One Tab stop for the row, the arrows inside it (the designer's 33, a roving focus): the item that holds the
    // focus, else the one an arrow sends it to, else the item at the start. Only that item can take the focus, so Tab
    // and Shift+Tab pass the row in one press; the reader still reaches every item it composes.
    var focusedIndex by remember { mutableStateOf<Int?>(null) }
    var pending by remember { mutableStateOf<Int?>(null) }
    val stop = (pending ?: focusedIndex ?: position.roundToInt()).coerceIn(0, (count - 1).coerceAtLeast(0))
    val requesters = remember { HashMap<Int, FocusRequester>() }
    LaunchedEffect(pending) {
        val p = pending ?: return@LaunchedEffect
        // After a frame: the item must be composed and its focus allowed before it can take the focus.
        withFrameMillis { }
        requesters[p]?.requestFocus()
        pending = null
    }

    // Glides the row to the item [to], leaving at [velocity] items a second; at once under reduced motion.
    suspend fun ScrollScope.glide(
        to: Float,
        velocity: Float,
    ) {
        val target = to.coerceIn(0f, last)
        if (reduced) {
            scroll.gliding = true
            scrollBy((position - target) * pitchPx)
            scroll.gliding = false
            scroll.start = null
            return
        }
        val from = position
        // A finger's glide takes the time its speed asks for; a wheel's step, the settle's (`field.merge`).
        val ms = if (scroll.byFinger) carouselGlideMs(from, target, velocity) else FieldTokens.Field.MERGE_MS.toInt()
        scroll.start = null
        scroll.heading = target
        scroll.gliding = true
        try {
            animate(0f, 1f, animationSpec = tween(ms, easing = LinearEasing)) { s, _ ->
                scrollBy((position - carouselGlide(from, target, velocity, ms, s)) * pitchPx)
            }
            scroll.heading = null
        } finally {
            scroll.gliding = false
        }
    }

    // A finger's drag ends on the nearest item; a scroll with no letting go on the next (B-89 F-carousel-04).
    LaunchedEffect(dragged) { if (dragged) scroll.byFinger = true }

    fun endOfScroll(projected: Float): Float {
        val start = scroll.start
        if (start == null || scroll.byFinger) return projected.roundToInt().toFloat()
        return carouselStepTarget(position, start, scroll.base)
    }

    // A let-go finger: the row goes straight to the item its speed would carry it nearest to, in one glide (no
    // coasting to a stop and settling after it, B-89 F-carousel-02). A wheel's scroll ends here too.
    val decay = rememberSplineBasedDecay<Float>()
    val snapFling =
        remember(decay, pitchPx, last, reduced) {
            object : FlingBehavior {
                override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                    val travel = decay.calculateTargetValue(0f, initialVelocity) / pitchPx
                    glide(endOfScroll(position - travel), -initialVelocity / pitchPx)
                    return 0f
                }
            }
        }

    // One settle at a time: a newer target replaces the one under way. It runs as the scrollable's own scroll, so a
    // finger or a wheel that takes the row stops it (B-89 F-carousel-03); while it runs, a finger takes the row at once.
    fun settle(to: Float) {
        settling?.cancel()
        settling = scope.launch { scrollable.scroll(MutatePriority.Default) { glide(to, 0f) } }
    }
    // A scroll that ended between items without a fling settles as one with it would.
    LaunchedEffect(dragged, scrollable.isScrollInProgress) {
        if (!dragged && !scrollable.isScrollInProgress &&
            position != position.roundToInt().toFloat()
        ) {
            settle(endOfScroll(position))
        }
    }
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(HEIGHT.dp)
            .clipKeepingRing()
            // A mouse drag moves the row as a finger does — `scrollable` leaves a mouse to the wheel — and the row
            // settles on the nearest item when it is let go (B-61). Seen in the initial pass, before the items and
            // the scrollable, which would take the moves.
            .pointerInput(scrollable, last) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (down.type != PointerType.Mouse) return@awaitEachGesture
                    var travel = 0f
                    var dragging = false
                    while (true) {
                        val c =
                            awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                                ?: break
                        if (!c.pressed) break
                        val dx = c.position.x - c.previousPosition.x
                        travel += dx
                        if (!dragging && abs(travel) > viewConfiguration.touchSlop) {
                            dragging = true
                            settling?.cancel()
                        }
                        if (dragging) {
                            c.consume()
                            scrollable.dispatchRawDelta(dx)
                        }
                    }
                    if (dragging) settle(position.roundToInt().toFloat())
                }
            }.scrollable(
                scrollable,
                Orientation.Horizontal,
                interactionSource = drags,
                flingBehavior = snapFling,
            ),
    ) {
        val inRow = { i: Int ->
            carouselStart(i - position).let {
                it <= maxWidth.value &&
                    it + carouselWidth(i - position) >= 0f
            }
        }
        val first = (0 until count).firstOrNull(inRow) ?: 0
        val end = (0 until count).lastOrNull(inRow) ?: -1
        for (i in 0 until count) {
            val t = i - position
            val shown = i in first..end
            // Buttons keep the one item past each edge, unseen, for the reader (B-89 F-carousel-01), and the Tab stop
            // and the focused item wherever they stand, so the focus always has its item.
            val kept = i == first - 1 || i == end + 1 || i == stop || i == focusedIndex
            if (!shown && (onClick == null || !kept)) continue
            CarouselItem(
                i,
                carouselWidth(t),
                carouselStart(t),
                shown,
                label(i),
                onClick,
                tabStop = i == stop || i == focusedIndex,
                requester = requesters.getOrPut(i) { FocusRequester() },
                onFocus = { now, byPointer ->
                    if (now) {
                        focusedIndex = i
                        // Focus from the keyboard brings the item to the start; a press leaves it where it is.
                        if (!byPointer) settle(i.toFloat())
                    } else if (focusedIndex == i) {
                        focusedIndex = null
                    }
                },
                onArrow = { step ->
                    val to = i + step
                    if (to in 0 until count) {
                        pending = to
                        true
                    } else {
                        false
                    }
                },
                content = content,
            )
        }
    }
}

@Composable
private fun CarouselItem(
    index: Int,
    width: Float,
    x: Float,
    shown: Boolean,
    label: String?,
    onClick: ((Int) -> Unit)?,
    tabStop: Boolean,
    requester: FocusRequester,
    onFocus: (focused: Boolean, byPointer: Boolean) -> Unit,
    onArrow: (Int) -> Boolean,
    content: @Composable BoxScope.(Int) -> Unit,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState()
    // The ring follows this node's own focus: an item focused while past the edge took it before its shape was
    // there to hear it (B-89 F-carousel-01).
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier
            .offset(x = x.dp)
            .size(width.dp, HEIGHT.dp)
            .semantics { if (label != null) contentDescription = label }
            .onFocusChanged {
                if (it.isFocused == focused) return@onFocusChanged
                focused = it.isFocused
                onFocus(it.isFocused, state.byPointer)
            }.onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.DirectionRight -> onArrow(1)
                    Key.DirectionLeft -> onArrow(-1)
                    else -> false
                }
            }.focusProperties { canFocus = tabStop }
            .focusRequester(requester)
            .then(
                if (onClick !=
                    null
                ) {
                    Modifier.fieldClickable(state, { onClick(index) }, true, Role.Button)
                } else {
                    Modifier
                },
            ).then(
                if (shown) {
                    Modifier
                        .fieldFocusRing(focused && !state.byPointer, FieldTokens.Shape.RADIUS.dp, colors.focus)
                        .fieldControlShape(state, radius = FieldTokens.Shape.RADIUS.dp, ring = false)
                } else {
                    Modifier
                },
            ).clipToBounds(),
    ) {
        // Past the row's edge an item is a place for the focus only: no block, no content, no label.
        if (!shown) return@Box
        Box(Modifier.fillMaxSize()) { content(index) }
        if (label != null) {
            val fade = ((width - LABEL_GONE) / (LABEL_FULL - LABEL_GONE)).coerceIn(0f, 1f)
            if (fade > 0f) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = LABEL_INSET.dp, end = LABEL_INSET.dp, bottom = LABEL_INSET.dp)
                        .height(LABEL_HEIGHT.dp)
                        .alpha(fade),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText(
                        label,
                        style = FieldTheme.typography.label.copy(color = colors.text),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** A place within a thousandth of an item of one is that item, so a glide ends exactly on it. */
private fun Float.onItem(): Float {
    val r = roundToInt().toFloat()
    return if (abs(this - r) < 1e-3f) r else this
}

/** Clipped to its bounds but for the keyboard's ring, which stands outside an item at the row's edge. */
private fun Modifier.clipKeepingRing(): Modifier =
    drawWithContent {
        val out = (FieldTokens.Field.FOCUS_OFFSET + FieldTokens.Field.FOCUS_WIDTH).dp.toPx()
        clipRect(-out, -out, size.width + out, size.height + out) { this@drawWithContent.drawContent() }
    }
