package io.github.youndie.field.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.smoothstep
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Chips stand 8 dp apart (components.json `chip`: «зазор 8 между чипами»). */
private const val CHIP_GAP = 8

/** The keys a removed chip's exit does not let through: what would act on the chip it no longer is. */
private val ACTING_KEYS =
    setOf(Key.Enter, Key.NumPadEnter, Key.Spacebar, Key.DirectionCenter, Key.Delete, Key.Backspace)

/** One chip's place: its exit, once the app has dropped its item. */
private class ChipPlace {
    /** The chip's opacity while it fades over `overlay.fade`; `null` when it is not fading. */
    var fade by mutableStateOf<Float?>(null)

    /** Its place closing, elapsed / `field.merge`, 0..1. */
    var close by mutableFloatStateOf(0f)
    var exiting = false
    var exited by mutableStateOf(false)
    var motion: Job? = null

    /** The chip's size as last laid out, its place's while the chip itself is gone. */
    var width = 0
    var height = 0
}

/**
 * Chips by [items], one per item by [key], laid in lines that wrap: 8 dp apart along a line (components.json
 * `chip`), each line as tall as its chips' touch targets (48) and the next straight under it, so no two targets
 * overlap (B-103, D14).
 *
 * A chip whose item the app drops — an input chip's remove, typically — fades over `overlay.fade`, then its place
 * closes over `field.merge`, the gap before it with it, and the chips after it move up (the designer's 23). The chip
 * is drawn from the item last seen meanwhile and takes no pointer, no acting key and no reader's action; under
 * reduced motion it leaves at once. An item added comes in at once.
 *
 * @param key a stable key per item: a chip's exit follows it
 * @param chip the chip for an item, as the app composes it: a [FieldInputChip] whose remove drops the item
 */
@Composable
public fun <T> FieldChipRow(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    chip: @Composable (item: T) -> Unit,
) {
    val reduced = FieldTheme.reducedMotion
    val scope = rememberCoroutineScope()
    val places = remember { HashMap<Any, ChipPlace>() }
    // The item last seen for each key: a chip the app drops is drawn from it while it fades.
    val seen = remember { HashMap<Any, T>() }
    val drawn = remember { arrayOf<List<Any>>(emptyList()) }
    val keys = items.map(key)
    items.forEachIndexed { i, item -> seen[keys[i]] = item }
    val currentReduced by rememberUpdatedState(reduced)
    val shown =
        keepInPlace(drawn[0], keys) { k ->
            val p = places[k]
            p != null && !p.exited && !reduced
        }
    val list = shown.map { places.getOrPut(it) { ChipPlace() } }
    val listed = keys.toHashSet()

    fun exit(p: ChipPlace) {
        p.exiting = true
        p.motion?.cancel()
        p.motion =
            scope.launch {
                if (!currentReduced) {
                    animate(
                        1f,
                        0f,
                        animationSpec = tween(FieldTokens.Motion.OVERLAY_FADE_MS.toInt(), easing = SmoothstepEasing),
                    ) { v, _ ->
                        p.fade =
                            v
                    }
                }
                p.fade = 0f
                if (!currentReduced) {
                    animate(
                        0f,
                        1f,
                        animationSpec = tween(FieldTokens.Field.MERGE_MS.toInt(), easing = LinearEasing),
                    ) { v, _ ->
                        p.close =
                            v
                    }
                }
                p.close = 1f
                p.exited = true
            }
    }

    SideEffect {
        drawn[0] = shown
        shown.forEachIndexed { i, k ->
            val p = list[i]
            if (k !in listed) {
                if (!p.exiting) exit(p)
            } else if (p.exiting) {
                // Listed again before its exit ended: it stands where it is, whole.
                p.motion?.cancel()
                p.exiting = false
                p.fade = null
                p.close = 0f
            }
        }
        places.keys.retainAll(shown.toSet())
        seen.keys.retainAll(shown.toSet())
    }

    Layout(
        content = {
            shown.forEachIndexed { i, k ->
                key(k) {
                    val p = list[i]
                    val leaving = k !in listed
                    Box(
                        Modifier
                            .graphicsLayer { alpha = p.fade ?: 1f }
                            .then(
                                if (leaving) {
                                    Modifier
                                        .clearAndSetSemantics { }
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach {
                                                        it.consume()
                                                    }
                                                }
                                            }
                                        }.onPreviewKeyEvent { it.key in ACTING_KEYS }
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        // Faded out, the chip itself leaves: its shape no longer stands in the field while its place
                        // closes.
                        if (p.fade != 0f) chip(seen.getValue(k))
                    }
                }
            }
        },
        modifier = modifier,
    ) { measurables, c ->
        val gap = CHIP_GAP.dp.toPx()
        val maxW = if (c.hasBoundedWidth) c.maxWidth.toFloat() else Float.POSITIVE_INFINITY
        val placeables = measurables.map { it.measure(Constraints(maxWidth = c.maxWidth)) }
        val xs = FloatArray(placeables.size)
        val ys = IntArray(placeables.size)
        var x = 0f
        var y = 0
        var lineH = 0f
        var inLine = 0
        // The chips before this one in its line, by how much of each is left: a gap opens only after a chip.
        var before = 0f
        var width = 0f
        placeables.forEachIndexed { i, pl ->
            val p = list[i]
            if (p.fade != 0f && pl.width > 0) {
                p.width = pl.width
                p.height = pl.height
            }
            val f = (1 - smoothstep(p.close.toDouble())).toFloat()
            val w = p.width * f
            var g = if (inLine == 0) 0f else gap * f * min(1f, before)
            if (inLine > 0 && x + g + w > maxW) {
                y += lineH.roundToInt()
                x = 0f
                lineH = 0f
                inLine = 0
                before = 0f
                g = 0f
            }
            xs[i] = x + g
            ys[i] = y
            x += g + w
            before += f
            inLine++
            // A chip alone on its line takes the line with it as it closes.
            lineH = max(lineH, p.height * f)
            width = max(width, x)
        }
        val h = y + lineH.roundToInt()
        layout(c.constrainWidth(width.roundToInt()), c.constrainHeight(h)) {
            placeables.forEachIndexed { i, pl -> pl.place(xs[i].roundToInt(), ys[i]) }
        }
    }
}
