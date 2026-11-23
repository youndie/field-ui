package io.github.youndie.field.sample.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import io.github.youndie.field.theme.FieldTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/*
 * Opening a device on the list screens (B-109, the designer's 26): the row parts from its panel over `field.split`,
 * then grows into the open card over `field.morph`; closing is the same backwards — the open card shrinks into its row
 * over `field.morph`, then the row joins its panel over `field.merge`, the kit's way back for a row set apart. The two
 * run together, in two halves of `field.morph` each: in the first the open device shrinks to its row while the one
 * tapped parts (`field.split` ends 40 ms before the half); between the halves the screen is laid out around the new
 * device; in the second the new one grows while the old one joins its panel (`field.merge` ends 80 ms before).
 *
 * The screen at rest is the screen as it was: the panels around the open device and its card. In between it is made of
 * the same kit parts, and where the layout around the new device takes over, each part stands where it stood: a row set
 * apart in a panel is the same picture as a panel of its own (0 px), and the open card shrunk to a row's 56 dp with
 * the row's words is the selected row within 12 px of edge anti-aliasing.
 */

/**
 * tokens.json `field.morph`, the open card's growth, and `reducedMotion.morph`, «cross-fade, 150 ms»: the kit keeps its
 * tokens to itself, so an app names the numbers it matches; `DeviceOpeningTest` holds them to tokens.json.
 */
internal const val MORPH_MS = 280
internal const val REDUCED_MORPH_MS = 150

/** The share of the growth over which the row's words and the card's cross-fade: the panel's rows fade in over 30 %. */
private const val WORDS_OVER = 0.3f

/** Smoothstep, the kit's easing for a morph: no overshoot anywhere (tokens.json `motion.easing`). */
internal fun smoothstep(t: Float): Float = t.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }

/** The open device and the change under way, if any: which device parts or joins, and how far the open one has grown. */
@Stable
internal class DeviceOpening(
    initial: Int,
    private val scope: CoroutineScope,
) {
    /** The device the screen is laid out around: the one closing until it has shrunk into its row, then the new one. */
    var open by mutableIntStateOf(initial)
        private set

    /** While the open device shrinks into its row: the device tapped, parting from its panel. */
    var parting by mutableStateOf<Int?>(null)
        private set

    /** While the new device grows: the one that was open, set apart in its panel as its card left it, then joining. */
    var joining by mutableStateOf<Int?>(null)
        private set

    /** How far the open device has grown from its row into its card, 0..1, linear in time; 1 at rest. */
    val growth = Animatable(1f)

    /** Under reduced motion, how far the new card's words have faded in, 0..1; 1 at rest. */
    val words = Animatable(1f)

    /**
     * The joining device has left the card's place for its panel: from the second frame of the second half. In the
     * first it stands apart and selected, as the card shrunk to its row stood, so the panel takes over without a jump.
     */
    val merging by derivedStateOf { joining != null && growth.value > 0f }

    /** Read when a change starts: under reduced motion the new card stands at once and its words fade in. */
    var reduced: Boolean = false

    private var running: Job? = null
    private var queued: Int? = null

    /**
     * Opens [device]. A tap during a change waits for it to end, the last one taken: a change cut halfway would leave a
     * card the size of neither.
     */
    fun show(device: Int) {
        if (running?.isActive == true) {
            queued = device
            return
        }
        if (device == open) return
        running =
            scope.launch {
                var next: Int? = device
                while (next != null) {
                    if (next != open) change(next)
                    next = queued
                    queued = null
                }
            }
    }

    private suspend fun change(to: Int) {
        if (reduced) {
            // As the kit's morphs under reduced motion: nothing grows, the new content fades in over 150 ms.
            open = to
            words.snapTo(0f)
            words.animateTo(1f, tween(REDUCED_MORPH_MS, easing = LinearEasing))
            return
        }
        parting = to
        growth.animateTo(0f, tween(MORPH_MS, easing = LinearEasing))
        joining = open
        open = to
        parting = null
        growth.animateTo(1f, tween(MORPH_MS, easing = LinearEasing))
        joining = null
    }

    /**
     * The place, in a panel of the devices [from] until [until], of the device whose row's words change — the one
     * parting, or the one joining — or -1; and how far they have turned to the open row's: as the open card shrinks,
     * the parting row's turn to them, and as the new card grows, the joining row's turn back (the desktop's open row
     * shows its words in 500 with the accent mark, a closed one in 400 without).
     */
    fun wordsIn(
        from: Int,
        until: Int,
    ): Int {
        val p = parting ?: joining ?: return -1
        return if (p in from until until) p - from else -1
    }

    /** How far the changing row's words have turned to the open row's: 1 − [growth]. */
    val openWords: Float get() = 1f - growth.value

    /**
     * The place, in a panel of the devices [from] until [until], of the device standing apart in it — the one parting,
     * or the one joining until it starts back — or -1.
     */
    fun apartIn(
        from: Int,
        until: Int,
    ): Int {
        val p = parting
        if (p != null && p in from until until) return p - from
        val j = joining
        if (j != null && !merging && j in from until until) return j - from
        return -1
    }
}

@Composable
internal fun rememberDeviceOpening(initial: Int): DeviceOpening {
    val scope = rememberCoroutineScope()
    val opening = remember { DeviceOpening(initial, scope) }
    opening.reduced = FieldTheme.reducedMotion
    return opening
}

/**
 * A panel's gap outside the list: a row set apart at the top of the list's first panel, or at the bottom of its last,
 * is set apart from nothing there, and the list's first card — the one it grows into — stands at the list's top. The
 * panel's height past [rows] of [rowHeight] is the row's gap above and below it; the half facing out is left out.
 */
internal fun Modifier.outerGapLeftOut(
    rows: Int,
    rowHeight: Dp,
    top: Boolean,
    bottom: Boolean,
): Modifier =
    layout { m, c ->
        val p = m.measure(c)
        val gap = ((p.height - rows * rowHeight.roundToPx()) / 2).coerceAtLeast(0)
        val above = if (top) gap else 0
        val below = if (bottom) gap else 0
        layout(p.width, p.height - above - below) { p.place(0, -above) }
    }

/**
 * The open card's content as it grows from a row (the phone's card): [content] laid out at its own height and shown
 * through a box that grows from the row's [rowContent] dp to it, smoothstep, as the card around it grows with it; the
 * row's [words] fade out and the card's in over the first 30 % of [growth]. At rest exactly [content]; under reduced
 * motion [content] faded to [shown].
 */
@Composable
internal fun GrowingContent(
    growth: Float,
    shown: Float,
    rowContent: Dp,
    words: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val grown = growth >= 1f
    val cardAlpha = if (grown) shown else (growth / WORDS_OVER).coerceIn(0f, 1f)
    val rowAlpha = 1f - (growth / WORDS_OVER).coerceIn(0f, 1f)
    Layout(
        {
            Box(if (cardAlpha < 1f) Modifier.graphicsLayer { alpha = cardAlpha } else Modifier) { content() }
            if (rowAlpha > 0f) Box(Modifier.graphicsLayer { alpha = rowAlpha }) { words() }
        },
        if (grown) Modifier else Modifier.clipToBounds(),
    ) { ms, c ->
        if (grown) {
            val p = ms[0].measure(c)
            return@Layout layout(p.width, p.height) { p.place(0, 0) }
        }
        val loose = c.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val full = ms[0].measure(loose)
        val row = ms.getOrNull(1)?.measure(loose)
        val from = rowContent.roundToPx()
        val h = (from + (full.height - from) * smoothstep(growth)).roundToInt()
        layout(full.width, c.constrainHeight(h)) {
            full.place(0, 0)
            row?.place(0, 0)
        }
    }
}

/**
 * The detail card's content as the card grows from a row to its place (the desktop's): [content] laid out at its rest
 * size [full] and shown through the card as it grows, the row's [words] fading out and the card's in over the first
 * 30 % of [growth]. At rest exactly [content]; under reduced motion [content] faded to [shown].
 */
@Composable
internal fun DetailGrowingContent(
    growth: Float,
    shown: Float,
    full: Constraints,
    words: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val grown = growth >= 1f
    val cardAlpha = if (grown) shown else (growth / WORDS_OVER).coerceIn(0f, 1f)
    val rowAlpha = 1f - (growth / WORDS_OVER).coerceIn(0f, 1f)
    Layout(
        {
            Box(if (cardAlpha < 1f) Modifier.graphicsLayer { alpha = cardAlpha } else Modifier) { content() }
            if (rowAlpha > 0f) Box(Modifier.graphicsLayer { alpha = rowAlpha }) { words() }
        },
        if (grown) Modifier else Modifier.clipToBounds(),
    ) { ms, c ->
        val p = ms[0].measure(if (grown) c else full)
        val row = ms.getOrNull(1)?.measure(c.copy(minHeight = 0))
        layout(c.maxWidth, c.maxHeight) {
            p.place(0, 0)
            row?.place(0, 0)
        }
    }
}
