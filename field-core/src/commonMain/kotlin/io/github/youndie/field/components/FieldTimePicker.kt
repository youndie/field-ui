package io.github.youndie.field.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.host.LocalFieldLayer
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole
import io.github.youndie.field.type.FieldLabel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private fun lerp(
    a: Double,
    b: Double,
    t: Float,
): Double = a + (b - a) * t

/** components.json `time-picker`: «ширина 328, барабан 80», «две линии акцента 2 dp вокруг значения». */
private const val WIDTH = 328
private const val DRUM_W = 80
private val VALUE_ROLE = FieldTypeRole(size = 40.0, lineHeight = 48.0, weight = 300, caps = false, tracking = 0.0)
private val NEIGHBOUR_ROLE = FieldTypeRole(size = 22.0, lineHeight = 28.0, weight = 300, caps = false, tracking = 0.0)
private val COLON_ROLE = FieldTypeRole(size = 36.0, lineHeight = 48.0, weight = 300, caps = false, tracking = 0.0)

/** The title: `type.section` as it is, 0.08 em (B-67). */
private val TITLE_ROLE = FieldTokens.Type.Section

/**
 * The page's picker (R4-Selection, «Выбор времени»), from its top-left: the title 16 in and 14 down; the hours drum
 * 70 in and the minutes 178, each 80 × 160 from 58 down; in a drum the value centred 80 down, its neighbours 60
 * above and below it, the lines 48 and 110 down; the colon 154 in, 20 × 56 at 108; the bar 244.
 */
private const val PADDING = 16
private const val TITLE_TOP = 14
private const val HOURS_X = 70
private const val MINUTES_X = 178
private const val DRUM_TOP = 58
private const val DRUM_H = 160
private const val VALUE_H = 56
private const val STEP = 60
private const val CENTRE = 80
private const val LINE_ABOVE = 48
private const val LINE_BELOW = 110
private const val COLON_X = 154
private const val COLON_TOP = 108
private const val COLON_W = 20
private const val BAR_TOP = 244
private const val BAR = 44

/**
 * The 12-hour picker's three drums (B-109, decided here, D14; the design draws only the 24-hour one): the hours, the
 * minutes and the half of the day at the two-drum picker's pitch of 108 — a drum and the colon's 28 — so a group of 296,
 * centred in the block's 328 and 16 in on either side, the title's own inset; the colon keeps its 84 from the hours.
 */
private const val PITCH = MINUTES_X - HOURS_X
private const val HOURS_X_12 = PADDING
private const val COLON_X_12 = HOURS_X_12 + COLON_X - HOURS_X
private const val MINUTES_X_12 = HOURS_X_12 + PITCH
private const val PERIOD_X = MINUTES_X_12 + PITCH

/** A drum's values, two digits each: the 24-hour hours and the minutes. */
private val TWO_DIGITS: (Int) -> String = { it.toString().padStart(2, '0') }

/**
 * The 12-hour hours as a clock face says them (B-109, D14): 12, 1 … 11, with no leading zero; place 0 is 12, the hour
 * of noon and of midnight.
 */
internal fun timePickerHour12(index: Int): Int = if (index == 0) 12 else index

/** The place on the 12-hour hours drum of the typed [number], 1 to 12; none for any other. */
internal fun timePickerHour12Index(number: Int): Int? = if (number in 1..12) number % 12 else null

/**
 * The hour 0–23 a 12-hour picker shows at [index] 0–11 of its hours drum, in the morning or, [pm], from noon: 12 AM is
 * 0, 12 PM is 12, 11 PM is 23.
 */
internal fun timePickerHour24(
    index: Int,
    pm: Boolean,
): Int = index.mod(12) + if (pm) 12 else 0

/**
 * A label's look follows its distance from the centre (B-89 F-time-picker-02, decided here): the value's 40 / 48 in
 * `text` up to a quarter step away — past the page's 14 dp mid-scroll, which draws the value as at rest — a neighbour's
 * 22 / 28 in `muted` from three quarters, smoothstep between, so the two meet halfway at the half step.
 */
private const val VALUE_UNTIL = STEP / 4f
private const val NEIGHBOUR_FROM = STEP * 3 / 4f

/** How much of the value's look a label [away] dp from the centre has: 1 within a quarter step, 0 past three. */
internal fun timePickerValueShare(away: Float): Float {
    val t = ((abs(away) - VALUE_UNTIL) / (NEIGHBOUR_FROM - VALUE_UNTIL)).coerceIn(0f, 1f)
    return 1f - SmoothstepEasing.transform(t)
}

/** The bar's buttons reach 2 dp over and under its 44, to a target of 48 (B-48). */
private const val TARGET_OVERFLOW = 2

/** The keyboard's ring stands 6 dp round a drum (R4-Selection, «Фокус на минутах»). */
private const val RING_OUT = 6

/** A drag leaves the medium's wake every 14 dp of travel, as the panels' (`medium.wake`). */
private const val WAKE_EVERY = 14

/**
 * The wheel's scroll that turns a drum by one: a mouse's notch. A trackpad sends a gesture as many small deltas, which
 * are summed (B-89 F-time-picker-05).
 */
private const val WHEEL_NOTCH = 1f

/**
 * How far a let-go drum rolls on (B-106, the designer's 31; decided here, D14): as far as Compose's exponential decay
 * at its default friction carries the finger's speed — a reach of the speed over 4.2 a second, 238 dp (four values)
 * for 1000 dp/s — to the value nearest that place, and never more than half the drum round: further would come
 * nearer the other way.
 */
private val FLING = exponentialDecay<Float>()

/**
 * How many steps a drum of [count] values let go [off] dp off its rest at [velocity] dp/s, down positive, rolls
 * before it rests: the place the decay carries it to, rounded to a value, at most half the drum's values each way.
 * Positive turns it down, to the values above.
 */
internal fun timePickerFlingSteps(
    off: Float,
    velocity: Float,
    count: Int,
): Int {
    val reach = FLING.calculateTargetValue(0f, velocity)
    return ((off + reach) / STEP).roundToInt().coerceIn(-count / 2, count / 2)
}

/**
 * Digits typed on a focused drum (B-106, the designer's 43; decided here, D14): a digit sets its value at once, and a
 * second typed within this long of it makes a two-digit value with it, if there is one — 1 then 4 is 14 — else it
 * stands alone: 2 then 5 on the hours is 5. A third digit starts over. A second is a typist's pause between keys.
 */
private const val TYPING_MS = 1_000L

/** The keys a digit is typed with, the row's and the keypad's, 0 to 9. */
private val DIGIT_KEYS =
    listOf(Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)
private val KEYPAD_KEYS =
    listOf(
        Key.NumPad0,
        Key.NumPad1,
        Key.NumPad2,
        Key.NumPad3,
        Key.NumPad4,
        Key.NumPad5,
        Key.NumPad6,
        Key.NumPad7,
        Key.NumPad8,
        Key.NumPad9,
    )

/**
 * What a [digit] typed on a drum sets, after the digit [open] typed just before it, if any, where [placeOf] says which
 * place a number names on the drum, or none: the two-digit number they make when the drum has it, else the digit alone,
 * else nothing — a 0 on the 12-hour hours, which waits for the 9 of 09 (B-109). The second is the digit left open for
 * the next one: none after a two-digit value.
 */
internal fun timePickerTyped(
    open: Int?,
    digit: Int,
    placeOf: (Int) -> Int?,
): Pair<Int?, Int?> {
    if (open != null) placeOf(open * 10 + digit)?.let { return it to null }
    return placeOf(digit) to digit
}

/** The bar's dividers, as the dialog's (B-30). */
private const val DIVIDER_INSET = 2

/**
 * A time picker (B-43; components.json `time-picker`): the block, 328 wide, its title `FieldStrings.selectTime`, and
 * two drums — the [hour] 0–23 and the [minute] 0–59 — between two accent lines, the value in 40 / 48 · 300 and its
 * neighbours above and below in 22 / 28 · 300 muted. A drag turns a drum a value every 60 dp, leaving the medium's
 * wake; let go, it rolls on from the finger's speed and slows to rest on a value, never more than half way round,
 * or settles on the nearest value over `field.merge` (a mouse's let-go always does); the mouse wheel and the arrow
 * keys turn it by one, Up to the value above, and a tap on the value above or below turns it to that value; digits
 * typed on a focused drum set its value, two within a second making a two-digit one; the values wrap. Each turn calls [onTimeChange]. The bar's buttons —
 * `FieldStrings.cancel`, `ok` — call [onDismiss] and [onConfirm].
 *
 * [twelveHour] shows the 12-hour clock (B-109): an hours drum of 12, 1 … 11, the minutes, and a third drum of the half
 * of the day, `FieldStrings.am` over `pm`, which does not wrap — a drag, the wheel, the arrow keys and a tap on the
 * other word turn it as the other drums turn, and a typed letter that begins one of the two words sets it. The three
 * drums stand at the two-drum picker's pitch, 16 dp in from either side. The value is the same 0–23 [hour] either way:
 * turning the hours keeps the half of the day (11 AM turns to 12 AM, as on a clock's hours drum, not to noon), and
 * turning the half of the day keeps the hour on the clock and the minute.
 */
@Composable
public fun FieldTimePicker(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    twelveHour: Boolean = false,
) {
    TimePickerImpl(hour, minute, onTimeChange, onConfirm, onDismiss, modifier, twelveHour = twelveHour)
}

/** [FieldTimePicker], with the hours drum held [hourOffset] dp off its rest: for the page's «scrolling» state. */
@Composable
internal fun TimePickerImpl(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hourOffset: Float = 0f,
    twelveHour: Boolean = false,
) {
    val colors = FieldTheme.colors
    val strings = FieldTheme.strings
    val density = LocalDensity.current
    val family = FieldTheme.typography.body.fontFamily!!
    val h = hour.mod(24)
    val m = minute.mod(60)
    Box(
        modifier
            .width(WIDTH.dp)
            .height((BAR_TOP + BAR).dp)
            .fieldShape(FieldShapeKind.Block, radius = FieldTokens.Shape.RADIUS.dp)
            .drawBehind {
                val bar = BAR_TOP.dp.toPx()
                val d = 1.dp.toPx()
                val inset = DIVIDER_INSET.dp.toPx()
                drawRect(colors.divider, Offset(inset, bar - d / 2), Size(size.width - 2 * inset, d))
                drawRect(colors.divider, Offset(size.width / 2 - d / 2, bar), Size(d, BAR.dp.toPx()))
            },
    ) {
        BasicText(
            strings.selectTime.uppercase(),
            Modifier.offset(PADDING.dp, TITLE_TOP.dp),
            style = style(TITLE_ROLE, family, density).copy(color = colors.muted),
            maxLines = 1,
        )
        if (twelveHour) {
            val pm = h >= 12
            Drum(
                h % 12,
                12,
                strings.hours,
                { onTimeChange(timePickerHour24(it, pm), m) },
                Modifier.offset(HOURS_X_12.dp, DRUM_TOP.dp),
                hourOffset,
                label = { timePickerHour12(it).toString() },
                placeOf = ::timePickerHour12Index,
            )
            Drum(m, 60, strings.minutes, { onTimeChange(h, it) }, Modifier.offset(MINUTES_X_12.dp, DRUM_TOP.dp))
            val words = listOf(strings.am, strings.pm)
            Drum(
                if (pm) 1 else 0,
                2,
                strings.dayPeriod,
                { onTimeChange(timePickerHour24(h, it == 1), m) },
                Modifier.offset(PERIOD_X.dp, DRUM_TOP.dp),
                wraps = false,
                label = { words[it] },
                placeOf = null,
                letterOf = { c -> timePickerPeriodTyped(c, words) },
            )
        } else {
            Drum(h, 24, strings.hours, { onTimeChange(it, m) }, Modifier.offset(HOURS_X.dp, DRUM_TOP.dp), hourOffset)
            Drum(m, 60, strings.minutes, { onTimeChange(h, it) }, Modifier.offset(MINUTES_X.dp, DRUM_TOP.dp))
        }
        Box(
            Modifier
                .offset((if (twelveHour) COLON_X_12 else COLON_X).dp, COLON_TOP.dp)
                .size(COLON_W.dp, VALUE_H.dp),
            contentAlignment = Alignment.Center,
        ) {
            FieldLabel(":", style(COLON_ROLE, family, density).copy(color = colors.text), Modifier.width(COLON_W.dp))
        }
        Row(Modifier.offset(y = BAR_TOP.dp).fillMaxWidth().height(BAR.dp)) {
            DialogButton(
                strings.cancel,
                FontWeight.Normal,
                onDismiss,
                Modifier.weight(1f),
                overflow = TARGET_OVERFLOW.dp,
            )
            DialogButton(strings.ok, FontWeight.Medium, onConfirm, Modifier.weight(1f), overflow = TARGET_OVERFLOW.dp)
        }
    }
}

/**
 * The half of the day a letter [typed] on the 12-hour picker's third drum names: the place of the one of [words] it
 * begins, case aside; none when it begins neither, or both (B-109).
 */
internal fun timePickerPeriodTyped(
    typed: Char,
    words: List<String>,
): Int? {
    val hits = words.indices.filter { words[it].firstOrNull()?.equals(typed, ignoreCase = true) == true }
    return hits.singleOrNull()
}

/** The letter keys A to Z, for the 12-hour picker's words where a key event carries no character. */
private val LETTER_KEYS =
    listOf(
        Key.A,
        Key.B,
        Key.C,
        Key.D,
        Key.E,
        Key.F,
        Key.G,
        Key.H,
        Key.I,
        Key.J,
        Key.K,
        Key.L,
        Key.M,
        Key.N,
        Key.O,
        Key.P,
        Key.Q,
        Key.R,
        Key.S,
        Key.T,
        Key.U,
        Key.V,
        Key.W,
        Key.X,
        Key.Y,
        Key.Z,
    )

/**
 * One drum of [count] values, [value] between its lines, held [held] dp off its rest by the caller, each value drawn as
 * [label] says. One that [wraps] goes round; one that does not stops at its first and last value: a drag does not take
 * it past them, a fling rolls at most to them, a key or a notch past them does nothing (B-109). A digit typed names the
 * place [placeOf] gives its number, if the drum takes digits; a letter, the place [letterOf] gives it.
 */
@Composable
private fun Drum(
    value: Int,
    count: Int,
    name: String,
    onChange: (Int) -> Unit,
    modifier: Modifier,
    held: Float = 0f,
    wraps: Boolean = true,
    label: (Int) -> String = TWO_DIGITS,
    placeOf: ((Int) -> Int?)? = { n -> n.takeIf { it < count } },
    letterOf: (Char) -> Int? = { null },
) {
    val colors = FieldTheme.colors
    val density = LocalDensity.current
    val family = FieldTheme.typography.body.fontFamily!!
    // Read through a state: the wheel's handler outlives a composition and must see a switch made meanwhile.
    val reduced by rememberUpdatedState(FieldTheme.reducedMotion)
    val host = LocalFieldHost.current
    // A wave stays in the layer it was sent from (B-98).
    val fieldLayer = LocalFieldLayer.current
    val scope = rememberCoroutineScope()
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    // The drum's travel off its rest, in dp: past half a step it turns to the next value and comes back by a step.
    var off by remember { mutableFloatStateOf(0f) }
    var travel by remember { mutableFloatStateOf(0f) }
    // The settle under way, kept so that a press, the wheel or a key stops it before moving the drum: launched and
    // forgotten, it overwrote a new drag's offset every frame until it ended (B-89 F-time-picker-01).
    var settling by remember { mutableStateOf<Job?>(null) }

    fun stop() {
        settling?.cancel()
        settling = null
    }

    // The value the drum turned to, until it comes to rest: it draws around it meanwhile. Drawn around the value the
    // app passes back, it jumped a step for every frame an app took the turn late, and see-sawed under an app that
    // refuses it (B-89 F-time-picker-06).
    var own by remember { mutableStateOf<Int?>(null) }

    // How far a turn by [by] can go from the value drawn: all of it on a drum that wraps, else up to its ends.
    fun reach(by: Int): Int {
        if (wraps) return by
        val at = own ?: current
        return (at + by).coerceIn(0, count - 1) - at
    }

    fun turn(by: Int) {
        val next = ((own ?: current) + by).mod(count)
        own = next
        change(next)
    }

    // At rest, the app's value: if it has not taken the drum's turn, the drum rolls to it from where it stands — true
    // when there is that roll to make.
    fun rest(): Boolean {
        val turned = own ?: return false
        own = null
        val apart =
            if (wraps) {
                (turned - current).mod(count).let {
                    if (it >
                        count / 2
                    ) {
                        it - count
                    } else {
                        it
                    }
                }
            } else {
                turned - current
            }
        if (apart == 0 || reduced) return false
        off -= STEP * apart
        return true
    }

    fun settle() {
        stop()
        if (reduced) {
            off = 0f
            rest()
            return
        }
        settling =
            scope.launch {
                do {
                    animate(
                        off,
                        0f,
                        animationSpec = tween(FieldTokens.Field.MERGE_MS.toInt(), easing = SmoothstepEasing),
                    ) { v, _ ->
                        off = v
                    }
                } while (rest())
                settling = null
            }
    }

    // The digit typed last, open for a second to make a two-digit value with it, and the wait that closes it.
    var typed by remember { mutableStateOf<Int?>(null) }
    var typing by remember { mutableStateOf<Job?>(null) }

    // A typed value stands at once, as a value the app sets: typing is not a scroll, and a roll over as many as 30
    // values in one settle is a blur of digits. No wake. Drawn around it until the app takes it, as a turn is.
    fun set(next: Int) {
        stop()
        off = 0f
        own = next
        change(next)
        settle()
    }

    fun type(
        digit: Int,
        places: (Int) -> Int?,
    ) {
        val (next, open) = timePickerTyped(typed, digit, places)
        typing?.cancel()
        typed = open
        typing =
            if (open == null) {
                null
            } else {
                scope.launch {
                    delay(TYPING_MS)
                    typed = null
                }
            }
        if (next != null) set(next)
    }

    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    // The pointer that pressed last was a mouse.
    var byMouse by remember { mutableStateOf(false) }
    // Where a press that may still be a tap went down, in px; null once it moved past the slop or caught a moving drum.
    val tapAt = remember { arrayOfNulls<Offset>(1) }
    // The wheel's scroll since its last turn; a turn with each whole notch, at most one an event.
    val wheel = remember { FloatArray(1) }

    // The medium's wake from the drum's centre: «при прокрутке след medium.wake».
    fun wake() {
        val c = coordinates[0] ?: return
        with(density) {
            host?.positionOf(c, Offset(c.size.width / 2f, CENTRE.dp.toPx()))
        }?.let { host?.emit(FieldEvent.Wake, it.x.toDouble(), it.y.toDouble(), fieldLayer) }
    }

    // A notch or a key turns the drum by one, and it rolls the step from where it stood over the drag's settle; at
    // once under reduced motion. It cut to the new value in one frame (B-89 F-time-picker-03).
    fun step(wanted: Int) {
        // A turn by other means closes the digits being typed.
        typed = null
        // Past a drum's end a key or a notch does nothing; a roll under way rolls on.
        val by = reach(wanted)
        if (by == 0) return
        stop()
        turn(by)
        off += STEP * by
        settle()
    }

    // A tap on the value above or below the lines turns the drum to it (B-106, the designer's 43) as a notch of the wheel
    // does: it rolls the step over `field.merge` and leaves one wake. The value whose place is nearest the tap: above
    // the upper line the value above, below the lower one the value below; between them nothing. A drum at rest shows
    // no value two places away — only one caught mid-roll does, and a press on it catches it instead (B-89 F-01).
    fun tap(y: Float) {
        val by = ((y - CENTRE - off - held) / STEP).roundToInt()
        // Past an end of a drum that does not wrap there is no value to tap.
        if (by == 0 || reach(by) != by) return
        step(by)
        wake()
    }

    fun follow(dy: Float) {
        off += dy
        // A drum that does not wrap stops at its ends: its first value comes no lower than the centre, its last no
        // higher.
        if (!wraps) {
            val at = own ?: current
            off = off.coerceIn(((at - (count - 1)) * STEP).toFloat(), (at * STEP).toFloat())
        }
        // Counted here: a long move turns several values before the caller's new value comes back.
        var by = 0
        while (off > STEP / 2f) {
            off -= STEP
            by--
        }
        while (off < -STEP / 2f) {
            off += STEP
            by++
        }
        if (by != 0) turn(by)
        travel += abs(dy)
        if (travel >= WAKE_EVERY) {
            travel = 0f
            wake()
        }
    }

    // A let-go drum rolls on from the finger's [velocity], dp/s, to the value its decay reaches, and comes to rest on it
    // along the carousel's glide (B-89 F-carousel-02): it leaves at the finger's speed and slows to a stop on the
    // value, with no overshoot, taking 1.5 times the distance at that speed, within one to three `field.merge`. The
    // roll is the drag carried on: it turns the values as it passes them and leaves the wake every 14 dp (B-106).
    // With no speed it is the settle on the nearest value over `field.merge`, as before. At once under reduced motion.
    fun release(velocity: Float) {
        stop()
        // Positive steps turn to the values above: at most to the first value, or the last, of a drum that does not wrap.
        val steps = timePickerFlingSteps(off, velocity, count).let { if (wraps) it else -reach(-it) }
        val distance = steps * STEP - off
        if (reduced) {
            follow(distance)
            off = 0f
            travel = 0f
            rest()
            return
        }
        settling =
            scope.launch {
                val ms = carouselGlideMs(0f, distance, velocity)
                var done = 0f
                animate(0f, 1f, animationSpec = tween(ms, easing = LinearEasing)) { s, _ ->
                    val at = carouselGlide(0f, distance, velocity, ms, s)
                    follow(at - done)
                    done = at
                }
                off = 0f
                travel = 0f
                while (rest()) {
                    animate(
                        off,
                        0f,
                        animationSpec = tween(FieldTokens.Field.MERGE_MS.toInt(), easing = SmoothstepEasing),
                    ) { v, _ ->
                        off = v
                    }
                }
                settling = null
            }
    }

    val drag = rememberDraggableState { px -> follow(px / density.density) }
    val shown = off + held
    Box(
        modifier
            .size(DRUM_W.dp, DRUM_H.dp)
            .onPlaced { coordinates[0] = it }
            .semantics {
                contentDescription = name
                stateDescription = label(value.mod(count))
            }.onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.DirectionUp -> {
                        step(-1)
                    }

                    Key.DirectionDown -> {
                        step(1)
                    }

                    else -> {
                        // A digit or a letter with a modifier is a shortcut, not a value.
                        if (e.isCtrlPressed || e.isMetaPressed || e.isAltPressed) return@onPreviewKeyEvent false
                        val digit = DIGIT_KEYS.indexOf(e.key).takeIf { it >= 0 } ?: KEYPAD_KEYS.indexOf(e.key)
                        val places = placeOf
                        if (digit >= 0 && places != null) {
                            type(digit, places)
                            return@onPreviewKeyEvent true
                        }
                        // The character the key types, or with none in the event, the Latin letter of its key.
                        val char =
                            e.utf16CodePoint.takeIf { it > 0 }?.toChar()
                                ?: LETTER_KEYS.indexOf(e.key).takeIf { it >= 0 }?.let { 'a' + it }
                        val place = char?.let(letterOf) ?: return@onPreviewKeyEvent false
                        typed = null
                        if (place != (own ?: current)) set(place)
                    }
                }
                true
            }.focusable(interactionSource = source)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        // Seen before the drag below, so that a press reads the drum as it stood.
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        val first = e.changes.first()
                        when (e.type) {
                            PointerEventType.Press -> {
                                byMouse = first.type == PointerType.Mouse
                                // A press on a drum still moving catches it (the drag below): only one at rest is tapped.
                                val one = e.changes.count { it.pressed } == 1
                                val primary = !byMouse || e.buttons.isPrimaryPressed
                                tapAt[0] = if (one && primary && settling == null) first.position else null
                            }

                            PointerEventType.Move -> {
                                val at = tapAt[0]
                                if (at != null && (first.position - at).getDistance() > viewConfiguration.touchSlop) {
                                    tapAt[0] = null
                                }
                            }

                            PointerEventType.Release -> {
                                val at = tapAt[0]
                                tapAt[0] = null
                                if (at != null) tap(at.y / density.density)
                            }
                        }
                        if (e.type != PointerEventType.Scroll) continue
                        val dy = e.changes.sumOf { it.scrollDelta.y.toDouble() }.toFloat()
                        if (dy != 0f) {
                            // A change of direction starts the sum over.
                            if (wheel[0] * dy < 0f) wheel[0] = 0f
                            wheel[0] += dy
                            if (abs(wheel[0]) >= WHEEL_NOTCH) {
                                wheel[0] = 0f
                                step(if (dy > 0f) 1 else -1)
                                // The wheel scrolls the drum, and a scroll leaves the wake (B-89 F-time-picker-04).
                                wake()
                            }
                            e.changes.forEach { it.consume() }
                        }
                    }
                }
            }.draggable(
                drag,
                Orientation.Vertical,
                // A press on a drum still settling catches it where it stands, as a scrolling list is caught.
                startDragImmediately = settling != null,
                onDragStarted = {
                    stop()
                    typed = null
                },
                // A mouse's let-go settles on the nearest value, as the carousel's (B-61): a fling is a finger's.
                onDragStopped = { velocity -> release(if (byMouse) 0f else velocity / density.density) },
            ).drawWithContent {
                drawContent()
                // The keyboard's ring, 6 dp round the drum; a drag does not focus it.
                if (!focused) return@drawWithContent
                val o = RING_OUT.dp.toPx()
                drawRoundRect(
                    colors.focus,
                    Offset(-o, -o),
                    Size(size.width + 2 * o, size.height + 2 * o),
                    CornerRadius(
                        FieldTokens.Shape.RADIUS.dp
                            .toPx(),
                    ),
                    style =
                        Stroke(
                            FieldTokens.Field.FOCUS_WIDTH.dp
                                .toPx(),
                        ),
                )
            },
    ) {
        Box(Modifier.size(DRUM_W.dp, DRUM_H.dp).clipToBounds()) {
            // The labels the drum shows, however far a roll has it from its rest: a few quick notches put it steps off.
            val drawn = own ?: value
            val first = ceil((-CENTRE - VALUE_H / 2f - shown) / STEP).toInt()
            val last = floor((DRUM_H - CENTRE + VALUE_H / 2f - shown) / STEP).toInt()
            for (k in first..last) {
                // A drum that does not wrap shows nothing past its ends.
                if (!wraps && drawn + k !in 0 until count) continue
                key(k) {
                    val v = (drawn + k).mod(count)
                    // Every value centred on its place: the page's boxes of 56 and 40 centre their text alike.
                    val boxH = VALUE_H
                    val away = STEP * k + shown
                    val share = timePickerValueShare(away)
                    val role =
                        FieldTypeRole(
                            size = lerp(NEIGHBOUR_ROLE.size, VALUE_ROLE.size, share),
                            lineHeight = lerp(NEIGHBOUR_ROLE.lineHeight, VALUE_ROLE.lineHeight, share),
                            weight = VALUE_ROLE.weight,
                            caps = false,
                            tracking = 0.0,
                        )
                    Box(
                        Modifier.offset(y = (CENTRE + away - boxH / 2f).dp).size(DRUM_W.dp, boxH.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        FieldLabel(
                            label(v),
                            style(role, family, density).copy(color = lerp(colors.muted, colors.text, share)),
                            Modifier.width(DRUM_W.dp),
                        )
                    }
                }
            }
        }
        listOf(LINE_ABOVE, LINE_BELOW).forEach { y ->
            Box(
                Modifier
                    .offset(y = y.dp)
                    .size(DRUM_W.dp, FieldTokens.Shape.LINE.dp)
                    .fieldShape(FieldShapeKind.Accent, radius = 1.dp),
            )
        }
    }
}
