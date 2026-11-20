package io.github.youndie.field.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.fieldShape
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** components.json `scrollbar`: «ширина 4, при наведении и захвате 8», radius «половина ширины». */
private const val REST = 4
private const val WIDE = 8

/** A thumb no shorter than 24 dp, however long the content (designed here, research D14). */
private const val MIN_THUMB = 24

/**
 * The content a scrollbar shows: how far it is scrolled, how long it is and how much of it shows, in px, and how to
 * scroll it.
 */
internal interface FieldScrollAdapter {
    val offset: Float
    val content: Float
    val viewport: Float

    suspend fun scrollTo(offset: Float)
}

private class ScrollStateAdapter(
    val state: ScrollState,
    val viewportPx: () -> Float,
) : FieldScrollAdapter {
    override val offset: Float get() = state.value.toFloat()
    override val content: Float get() = state.maxValue + viewport
    override val viewport: Float get() = viewportPx()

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
    override val content: Float get() = average * state.layoutInfo.totalItemsCount
    override val viewport: Float
        get() = (state.layoutInfo.viewportEndOffset - state.layoutInfo.viewportStartOffset).toFloat()

    override suspend fun scrollTo(offset: Float) {
        val a = average
        if (a <= 0f) return
        val index = (offset / a).toInt().coerceIn(0, (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
        state.scrollToItem(index, (offset - index * a).roundToInt())
    }
}

/**
 * A vertical scrollbar (B-46; components.json `scrollbar`), for a column scrolled by [state]: as tall as it is given,
 * 8 dp wide, its thumb as long as the share of the content that shows (at least 24 dp) and where it shows. At rest
 * the thumb is 4 dp of the line, rounded at its ends; under a mouse it is 8; grabbed, 8 of the accent, a light
 * source. Dragging the thumb scrolls the content; a press on the track beside it scrolls a page towards the press.
 * Nothing shows while the content fits.
 */
@Composable
public fun FieldVerticalScrollbar(
    state: ScrollState,
    modifier: Modifier = Modifier,
) {
    var height by remember { mutableIntStateOf(0) }
    val adapter = remember(state) { ScrollStateAdapter(state) { height.toFloat() } }
    Scrollbar(adapter, modifier.onSizeChanged { height = it.height })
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
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    var grabbed by remember { mutableStateOf(false) }
    var track by remember { mutableIntStateOf(0) }
    val content = adapter.content
    val viewport = adapter.viewport
    val fits = content <= viewport || viewport <= 0f || track <= 0
    val minThumb = with(density) { MIN_THUMB.dp.toPx() }
    val thumb =
        if (fits) {
            0f
        } else {
            (track * viewport / content).coerceIn(
                minThumb.coerceAtMost(track.toFloat()),
                track.toFloat(),
            )
        }
    val room = (track - thumb).coerceAtLeast(0f)
    val scrollable = (content - viewport).coerceAtLeast(1f)
    val top = if (fits) 0f else room * (adapter.offset / scrollable).coerceIn(0f, 1f)
    // Read by the gestures, which outlive a composition.
    val geometry by rememberUpdatedState(floatArrayOf(top, thumb, scrollable, if (fits) 1f else 0f))
    Box(
        modifier
            .width(WIDE.dp)
            .fillMaxHeight()
            .onSizeChanged { track = it.height }
            .hoverable(hover)
            .pointerInput(adapter) {
                detectTapGestures { at ->
                    val (t, l, s, f) = geometry
                    if (f > 0f) return@detectTapGestures
                    // Beside the thumb, a page towards the press.
                    val page = adapter.viewport
                    val to =
                        when {
                            at.y < t -> adapter.offset - page
                            at.y > t + l -> adapter.offset + page
                            else -> return@detectTapGestures
                        }
                    scope.launch { adapter.scrollTo(to.coerceIn(0f, s)) }
                }
            }.pointerInput(adapter) {
                var from = 0f
                var start = 0f
                detectVerticalDragGestures(
                    onDragStart = { at ->
                        from = at.y
                        start = adapter.offset
                        grabbed = true
                    },
                    onDragEnd = { grabbed = false },
                    onDragCancel = { grabbed = false },
                ) { change, _ ->
                    change.consume()
                    val (_, l, s, _) = geometry
                    val r = (track - l).coerceAtLeast(1f)
                    val to = start + (change.position.y - from) / r * s
                    scope.launch { adapter.scrollTo(to.coerceIn(0f, s)) }
                }
            },
    ) {
        if (!fits) {
            with(density) {
                ScrollbarThumb(hovered, grabbed, Modifier.offset(y = top.toDp()), thumb.toDp())
            }
        }
    }
}

/** The thumb: 4 dp of the line at rest, 8 under a mouse, 8 of the accent and a light source when [grabbed]. */
@Composable
internal fun ScrollbarThumb(
    hovered: Boolean,
    grabbed: Boolean,
    modifier: Modifier,
    length: androidx.compose.ui.unit.Dp,
) {
    val w = if (hovered || grabbed) WIDE else REST
    Box(
        modifier
            .size(w.dp, length)
            .fieldShape(
                if (grabbed) FieldShapeKind.Accent else FieldShapeKind.Line,
                radius = (w / 2f).dp,
                emission = if (grabbed) 1f else null,
            ),
    )
}
