package io.github.youndie.field.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.fieldShape
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** components.json `scrollbar`: «ширина 4, при наведении и захвате 8», radius «половина ширины». */
private const val REST = 4
private const val WIDE = 8

/** A thumb no shorter than 24 dp, however long the content (designed here, research D14). */
private const val MIN_THUMB = 24

/**
 * The content a scrollbar shows: how far it is scrolled, how long it is and how much of it shows, in px, given the
 * bar's [track]; how to scroll it; and the state the wheel over the bar scrolls.
 */
internal interface FieldScrollAdapter {
    val offset: Float

    fun content(track: Float): Float

    fun viewport(track: Float): Float

    val wheel: ScrollableState

    suspend fun scrollTo(offset: Float)
}

/** A column in a `verticalScroll` beside the bar: the bar stands as tall as the column shows. */
private class ScrollStateAdapter(
    val state: ScrollState,
) : FieldScrollAdapter {
    override val offset: Float get() = state.value.toFloat()

    override fun content(track: Float): Float = state.maxValue + track

    override fun viewport(track: Float): Float = track

    override val wheel: ScrollableState get() = state

    override suspend fun scrollTo(offset: Float) {
        state.scrollTo(offset.roundToInt())
    }
}

/** A lazy list's length estimated from the items that show, as Compose's own desktop scrollbar does. */
private class LazyListAdapter(
    val state: LazyListState,
) : FieldScrollAdapter {
    private val average: Float
        get() {
            val items = state.layoutInfo.visibleItemsInfo
            return if (items.isEmpty()) 0f else items.sumOf { it.size }.toFloat() / items.size
        }
    override val offset: Float get() = state.firstVisibleItemIndex * average + state.firstVisibleItemScrollOffset

    override fun content(track: Float): Float = average * state.layoutInfo.totalItemsCount

    override fun viewport(track: Float): Float =
        (state.layoutInfo.viewportEndOffset - state.layoutInfo.viewportStartOffset).toFloat()

    override val wheel: ScrollableState get() = state

    override suspend fun scrollTo(offset: Float) {
        val a = average
        if (a <= 0f) return
        val index = (offset / a).toInt().coerceIn(0, (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
        state.scrollToItem(index, (offset - index * a).roundToInt())
    }
}

/** Where the thumb stands in a track, in px: its top and length, and how far the content scrolls. */
private class ThumbGeometry(
    val top: Float,
    val length: Float,
    val scrollable: Float,
    val fits: Boolean,
)

/**
 * The thumb in a [track] px tall, at least [least] px long. Read where the thumb is laid out and where a gesture
 * lands, not in composition: the content's new size reaches its state in the layout of the frame it changes, and a
 * thumb composed from it stood a frame behind the content (B-89).
 */
private fun FieldScrollAdapter.geometry(
    track: Float,
    least: Float,
): ThumbGeometry {
    val content = content(track)
    val viewport = viewport(track)
    if (content <= viewport || viewport <= 0f || track <= 0f) return ThumbGeometry(0f, 0f, 0f, true)
    val length = (track * viewport / content).coerceIn(least.coerceAtMost(track), track)
    val scrollable = (content - viewport).coerceAtLeast(1f)
    val top = (track - length).coerceAtLeast(0f) * (offset / scrollable).coerceIn(0f, 1f)
    return ThumbGeometry(top, length, scrollable, false)
}

/**
 * A vertical scrollbar (B-46; components.json `scrollbar`), for a column scrolled by [state]: as tall as it is given,
 * 8 dp wide, its thumb as long as the share of the content that shows (at least 24 dp) and where it shows. At rest
 * the thumb is 4 dp of the line, rounded at its ends; under a mouse it is 8; grabbed, 8 of the accent, a light
 * source. A press on the thumb grabs it, and the thumb stays under the pointer as it drags; a drag that starts beside
 * the thumb moves it from where it stands; a press on the track beside it scrolls a page towards the press; the
 * wheel over the bar scrolls the content. Nothing shows while the content fits.
 */
@Composable
public fun FieldVerticalScrollbar(
    state: ScrollState,
    modifier: Modifier = Modifier,
) {
    val adapter = remember(state) { ScrollStateAdapter(state) }
    Scrollbar(adapter, modifier)
}

/** [FieldVerticalScrollbar] for a lazy column, its length estimated from the items that show. */
@Composable
public fun FieldVerticalScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
) {
    val adapter = remember(state) { LazyListAdapter(state) }
    Scrollbar(adapter, modifier)
}

@Composable
private fun Scrollbar(
    adapter: FieldScrollAdapter,
    modifier: Modifier,
) {
    val scope = rememberCoroutineScope()
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    var grabbed by remember { mutableStateOf(false) }
    val direction = LocalLayoutDirection.current
    Box(
        modifier
            .width(WIDE.dp)
            .fillMaxHeight()
            .hoverable(hover)
            // The wheel over the bar scrolls the content, with the platform's own wheel (B-89). Touch drags on the
            // bar are the thumb's: the gesture below consumes them first, and this one lets a consumed drag go.
            .scrollable(
                adapter.wheel,
                Orientation.Vertical,
                // As a column scrolls, not reversed: a notch down scrolls the content on.
                reverseDirection = ScrollableDefaults.reverseDirection(direction, Orientation.Vertical, false),
            )
            .pointerInput(adapter) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val track = size.height.toFloat()
                    val least = MIN_THUMB.dp.toPx()
                    val at = adapter.geometry(track, least)
                    if (at.fits) return@awaitEachGesture
                    // A press on the thumb is a grab, and the drag counts from the press: the thumb keeps its place
                    // under the pointer (B-89). Beside it a press is a tap until it passes the slop.
                    val onThumb = down.position.y in at.top..(at.top + at.length)
                    var dragging = onThumb
                    var from = down.position.y
                    var start = adapter.offset
                    if (onThumb) {
                        down.consume()
                        grabbed = true
                    }
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                val inside = change.position.y in 0f..track
                                if (!dragging && !change.isConsumed && inside) {
                                    // Beside the thumb, a page towards the press.
                                    val g = adapter.geometry(track, least)
                                    val page = adapter.viewport(track)
                                    val to =
                                        when {
                                            down.position.y < g.top -> adapter.offset - page
                                            down.position.y > g.top + g.length -> adapter.offset + page
                                            else -> null
                                        }
                                    if (to != null) scope.launch { adapter.scrollTo(to.coerceIn(0f, g.scrollable)) }
                                }
                                break
                            }
                            if (!dragging) {
                                if (change.isConsumed) break
                                if (abs(change.position.y - from) <= viewConfiguration.touchSlop) continue
                                dragging = true
                                grabbed = true
                                from = change.position.y
                                start = adapter.offset
                            }
                            change.consume()
                            val g = adapter.geometry(track, least)
                            if (g.fits) continue
                            val room = (track - g.length).coerceAtLeast(1f)
                            val to = start + (change.position.y - from) / room * g.scrollable
                            scope.launch { adapter.scrollTo(to.coerceIn(0f, g.scrollable)) }
                        }
                    } finally {
                        grabbed = false
                    }
                }
            },
    ) {
        ScrollbarThumb(
            hovered,
            grabbed,
            Modifier.layout { measurable, constraints ->
                val g = adapter.geometry(constraints.maxHeight.toFloat(), MIN_THUMB.dp.toPx())
                if (g.fits) {
                    // Not placed, so not drawn, in the frame the content comes to fit.
                    layout(0, 0) {}
                } else {
                    val length = g.length.roundToInt()
                    val thumb = measurable.measure(constraints.copy(minHeight = length, maxHeight = length))
                    layout(thumb.width, thumb.height) { thumb.place(0, g.top.roundToInt()) }
                }
            },
        )
    }
}

/** The thumb: 4 dp of the line at rest, 8 under a mouse, 8 of the accent and a light source when [grabbed]. */
@Composable
internal fun ScrollbarThumb(
    hovered: Boolean,
    grabbed: Boolean,
    modifier: Modifier,
    length: Dp,
) {
    ScrollbarThumb(hovered, grabbed, modifier.height(length))
}

/** [ScrollbarThumb] as long as its [modifier] makes it. */
@Composable
private fun ScrollbarThumb(
    hovered: Boolean,
    grabbed: Boolean,
    modifier: Modifier,
) {
    val w = if (hovered || grabbed) WIDE else REST
    Box(
        modifier
            .width(w.dp)
            .fieldShape(
                if (grabbed) FieldShapeKind.Accent else FieldShapeKind.Line,
                radius = (w / 2f).dp,
                emission = if (grabbed) 1f else null,
            ),
    )
}
