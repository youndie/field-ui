package io.github.youndie.field.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.PRESS_MS
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.shape.rememberHoverShown
import io.github.youndie.field.theme.FieldDate
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.hoverOverlay
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole
import io.github.youndie.field.type.FieldLabel
import kotlin.math.abs
import kotlin.math.max

/** components.json `date-picker`: «ширина 328, день 32 × 32 в ячейке 42 × 38», «шапка 80 с линией акцента, панель кнопок 44». */
private const val WIDTH = 328
private const val DAY = 32
private const val CELL_W = 42
private const val CELL_H = 38
private const val HEADER = 80
private const val BAR = 44

/** The bar's buttons reach 2 dp over and under its 44, to a target of 48 (B-48). */
private const val TARGET_OVERFLOW = 2

/**
 * An arrow key passes the unavailable days in its direction, by a day or a week, for up to a year (B-89, D14): asked
 * for the focus, an unavailable day refused it, and the focus stayed where it was, so two of them in a row stopped the
 * keys. With no available day within a year the focus stays.
 */
private const val SKIP_DAYS = 366

/**
 * The page's picker (R4-Selection, «Выбор даты»), from its top: the title 14 down, the headline 36, the accent line
 * 80; the month's row 90, 40 tall, its buttons' centres 252 and 296 dp in; the weekdays 134, 24 tall; the grid of six
 * weeks 162, 17 dp in, 38 a week; the bar 392, 2 dp under the sixth week. Everything else 16 dp in.
 */
private const val PADDING = 16
private const val TITLE_TOP = 14
private const val HEADLINE_TOP = 36
private const val MONTH_TOP = 90
private const val MONTH_H = 40
private const val PREV_CENTRE = 252
private const val NEXT_CENTRE = 296
private const val WEEK_TOP = 134
private const val WEEK_H = 24
private const val GRID_LEFT = 17
private const val GRID_TOP = 162
private const val BAR_TOP = 392

/** The title: `type.section` as it is, 0.08 em (B-67). */
private val TITLE_ROLE = FieldTokens.Type.Section
private val HEADLINE_ROLE = FieldTypeRole(size = 28.0, lineHeight = 36.0, weight = 300, caps = false, tracking = 0.0)
private val WEEKDAY_ROLE = FieldTypeRole(size = 12.0, lineHeight = 16.0, weight = 400, caps = false, tracking = 0.0)

/** A day under a mouse takes the pages' `--press` at 8 %, as a bar's button (B-34). */
private const val HOVER = 0.08f

/** The bar's dividers: across 2 dp in from the sides at its top, and between its buttons (as the dialog's, B-30). */
private const val DIVIDER_INSET = 2

/**
 * A date picker (B-42; components.json `date-picker`): the block, 328 wide, its header — `FieldStrings.selectDate`
 * and the [selected] date in 28 / 36 · 300 over the accent line —, the month's title and its two arrows, the
 * weekdays and six weeks of days, each a 32 dp block in a cell of 42 × 38 (the one cell under `touch.min`, research
 * D15): the [selected] day the selected block, [today] framed, a day not [enabled] in `color.disabled`. A mouse over a
 * day tints it, a press is the pressed block, the keyboard's ring stands on its edge and the arrow keys move it by a
 * day or a week, across months. The grid is one Tab stop — the day last focused or picked in the month, else the
 * selected day, else today, else the first available — the arrows inside it (the designer's 33); on a month change the
 * day grid cross-fades over `overlay.fade` while the header and the weekdays stand (the designer's 24). Clicking a
 * day calls [onSelect]; the bar's buttons — `FieldStrings.cancel`, `ok` —
 * call [onDismiss] and [onConfirm]. Names and formats are `FieldStrings.dates`.
 */
@Composable
public fun FieldDatePicker(
    selected: FieldDate?,
    onSelect: (FieldDate) -> Unit,
    today: FieldDate,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: (FieldDate) -> Boolean = { true },
    initialMonth: FieldDate = selected ?: today,
) {
    val names = FieldTheme.strings.dates
    DatePickerImpl(
        headline = selected?.let(names.headline) ?: "–",
        isSelected = { it == selected },
        band = { null },
        onPick = onSelect,
        today = today,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier,
        enabled = enabled,
        initialMonth = initialMonth,
    )
}

/**
 * A date range picker (B-42): [FieldDatePicker] whose days from [start] to [end] stand on a band of the accent's fill,
 * their ends the selected block. A click starts a range, a second click ends it (the earlier of the two its start),
 * a third starts another; each calls [onRangeChange] with the range so far, its end null until it has one.
 */
@Composable
public fun FieldDateRangePicker(
    start: FieldDate?,
    end: FieldDate?,
    onRangeChange: (start: FieldDate?, end: FieldDate?) -> Unit,
    today: FieldDate,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: (FieldDate) -> Boolean = { true },
    initialMonth: FieldDate = start ?: today,
) {
    val names = FieldTheme.strings.dates
    DatePickerImpl(
        headline =
            when {
                start != null && end != null -> names.rangeHeadline(start, end)
                start != null -> names.headline(start)
                else -> "–"
            },
        isSelected = { it == start || it == end },
        band = { d ->
            when {
                start == null || end == null || start == end -> null
                d == start -> Band.Start
                d == end -> Band.End
                d > start && d < end -> Band.Through
                else -> null
            }
        },
        onPick = { d ->
            when {
                start == null || end != null -> onRangeChange(d, null)
                d < start -> onRangeChange(d, start)
                else -> onRangeChange(start, d)
            }
        },
        today = today,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier,
        enabled = enabled,
        initialMonth = initialMonth,
    )
}

/** Where a day stands in a range's band: its start (the band from the block's start), its end, or through it. */
private enum class Band { Start, Through, End }

@Composable
private fun DatePickerImpl(
    headline: String,
    isSelected: (FieldDate) -> Boolean,
    band: (FieldDate) -> Band?,
    onPick: (FieldDate) -> Unit,
    today: FieldDate,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier,
    enabled: (FieldDate) -> Boolean,
    initialMonth: FieldDate,
) {
    val colors = FieldTheme.colors
    val strings = FieldTheme.strings
    val density = LocalDensity.current
    val family = FieldTheme.typography.body.fontFamily!!
    var shown by remember { mutableStateOf(FieldDate(initialMonth.year, initialMonth.month, 1)) }
    var pending by remember { mutableStateOf<FieldDate?>(null) }
    // One Tab stop for the grid, the arrows inside it (the designer's 33, a roving focus): only the stop and the day
    // that holds the focus can take it, so Tab passes the grid in one press whatever the month; the reader still
    // reaches every day.
    var focusedDay by remember { mutableStateOf<FieldDate?>(null) }
    var roving by remember { mutableStateOf<FieldDate?>(null) }
    val requesters = remember { HashMap<FieldDate, FocusRequester>() }
    LaunchedEffect(pending) {
        val p = pending ?: return@LaunchedEffect
        // After a frame: the day must be attached and allowed the focus before it can take it.
        withFrameMillis { }
        requesters[p]?.requestFocus()
        pending = null
    }

    fun inShown(d: FieldDate) = d.year == shown.year && d.month == shown.month
    val days = List(FieldDate.daysIn(shown.year, shown.month)) { FieldDate(shown.year, shown.month, it + 1) }
    val stop =
        pending?.takeIf(::inShown)
            ?: roving?.takeIf { inShown(it) && enabled(it) }
            ?: days.firstOrNull { isSelected(it) && enabled(it) }
            ?: today.takeIf { inShown(it) && enabled(it) }
            ?: days.firstOrNull(enabled)

    fun move(
        from: FieldDate,
        days: Int,
    ) {
        var to = from.plusDays(days)
        var steps = 1
        while (!enabled(to) && steps * abs(days) < SKIP_DAYS) {
            to = to.plusDays(days)
            steps++
        }
        if (!enabled(to)) return
        if (to.year != shown.year || to.month != shown.month) shown = FieldDate(to.year, to.month, 1)
        pending = to
        roving = to
    }

    fun turn(months: Int) {
        val m = shown.year * 12 + (shown.month - 1) + months
        shown = FieldDate(m.floorDiv(12), m.mod(12) + 1, 1)
    }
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
        // An app's words end in an ellipsis inside the padding, never cut at a space nor past the block (B-89, D14).
        BasicText(
            strings.selectDate.uppercase(),
            Modifier.offset(PADDING.dp, TITLE_TOP.dp).widthIn(max = (WIDTH - 2 * PADDING).dp),
            style = style(TITLE_ROLE, family, density).copy(color = colors.muted),
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            maxLines = 1,
        )
        BasicText(
            headline,
            Modifier.offset(PADDING.dp, HEADLINE_TOP.dp).widthIn(max = (WIDTH - 2 * PADDING).dp),
            style = style(HEADLINE_ROLE, family, density).copy(color = colors.text),
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            maxLines = 1,
        )
        Box(
            Modifier
                .offset(y = HEADER.dp)
                .fillMaxWidth()
                .height(FieldTokens.Shape.LINE.dp)
                .fieldShape(FieldShapeKind.Accent, radius = 1.dp),
        )
        Box(Modifier.offset(PADDING.dp, MONTH_TOP.dp).height(MONTH_H.dp), contentAlignment = Alignment.CenterStart) {
            // The month's title ends before the previous arrow's target (B-89, D14).
            BasicText(
                strings.dates.monthTitle(shown.year, shown.month),
                Modifier.widthIn(max = (PREV_CENTRE - FieldTokens.Shape.TOUCH_MIN / 2 - PADDING).dp),
                style = FieldTheme.typography.label.copy(color = colors.text, fontWeight = FontWeight.Medium),
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
                maxLines = 1,
            )
        }
        CompositionLocalProvider(LocalFieldBar provides true) {
            val target = FieldTokens.Shape.TOUCH_MIN
            FieldIconButton(
                FieldIcons.ChevronLeft,
                strings.previousMonth,
                { turn(-1) },
                Modifier.offset((PREV_CENTRE - target / 2).dp, (MONTH_TOP + MONTH_H / 2 - target / 2).dp),
            )
            FieldIconButton(
                FieldIcons.ChevronRight,
                strings.nextMonth,
                { turn(1) },
                Modifier.offset((NEXT_CENTRE - target / 2).dp, (MONTH_TOP + MONTH_H / 2 - target / 2).dp),
            )
        }
        // The week starts on the app's day (B-74); the names stay Monday first and turn with it.
        val first = (strings.dates.firstDayOfWeek - 1).mod(7)
        List(7) { strings.dates.weekdays[(first + it) % 7] }.forEachIndexed { i, name ->
            Box(
                Modifier.offset((GRID_LEFT + i * CELL_W).dp, WEEK_TOP.dp).size(CELL_W.dp, WEEK_H.dp),
                contentAlignment = Alignment.Center,
            ) {
                FieldLabel(
                    name,
                    style(WEEKDAY_ROLE, family, density).copy(color = colors.muted),
                    Modifier.width(CELL_W.dp),
                )
            }
        }
        // The day grid cross-fades over `overlay.fade` on a month change, the header and the weekdays standing (the
        // designer's 24): each month shown keeps its grid while it fades, and a month come back before its grid has
        // faded out fades in again from where it is. At once under reduced motion.
        val reduced = FieldTheme.reducedMotion
        val grids = remember { LinkedHashMap<FieldDate, GridFade>() }
        if (reduced) grids.keys.retainAll(setOf(shown))
        grids.entries.removeAll { (m, g) -> m != shown && g.gone }
        if (shown !in grids) grids[shown] = GridFade(if (grids.isEmpty() || reduced) 1f else 0f)
        for ((month, fade) in grids.entries.toList()) {
            key(month) {
                val current = month == shown
                LaunchedEffect(current, reduced) {
                    val target = if (current) 1f else 0f
                    fade.gone = false
                    val from = fade.alpha
                    if (!reduced && from != target) {
                        animate(
                            from,
                            target,
                            animationSpec =
                                tween(
                                    (FieldTokens.Motion.OVERLAY_FADE_MS * abs(target - from)).toInt(),
                                    easing = SmoothstepEasing,
                                ),
                        ) { v, _ -> fade.alpha = v }
                    }
                    fade.alpha = target
                    if (!current) fade.gone = true
                }
                val lead = (month.dayOfWeek - 1 - first).mod(7)
                Box(
                    Modifier
                        .offset(GRID_LEFT.dp, GRID_TOP.dp)
                        .size((7 * CELL_W).dp, (6 * CELL_H).dp)
                        .graphicsLayer { alpha = fade.alpha }
                        .then(if (current) Modifier else LeavingGrid),
                ) {
                    for (day in 1..FieldDate.daysIn(month.year, month.month)) {
                        val date = FieldDate(month.year, month.month, day)
                        val slot = lead + day - 1
                        // A day's focus, press and hover are that date's: composed by place, the cell that held the
                        // focus stood ringed on the same number of the next month for two frames before the keys' day
                        // took it (B-89).
                        key(date) {
                            val requester = remember { FocusRequester() }
                            DisposableEffect(requester) {
                                requesters[date] = requester
                                onDispose { if (requesters[date] === requester) requesters.remove(date) }
                            }
                            DayCell(
                                date,
                                isSelected(date),
                                // Inside a range's band today is not framed: the band is the page's.
                                date == today && band(date) == null,
                                enabled(date),
                                band(date),
                                fade.alpha,
                                {
                                    roving = date
                                    onPick(date)
                                },
                                { days -> move(date, days) },
                                Modifier
                                    .offset(((slot % 7) * CELL_W).dp, ((slot / 7) * CELL_H).dp)
                                    .onFocusChanged {
                                        if (it.isFocused) {
                                            focusedDay = date
                                            roving = date
                                        } else if (focusedDay == date) {
                                            focusedDay = null
                                        }
                                    }.focusProperties { canFocus = (current && date == stop) || date == focusedDay }
                                    .focusRequester(requester),
                            )
                        }
                    }
                }
            }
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

@Composable
private fun DayCell(
    date: FieldDate,
    selected: Boolean,
    today: Boolean,
    enabled: Boolean,
    band: Band?,
    fade: Float,
    onClick: () -> Unit,
    onMove: (Int) -> Unit,
    modifier: Modifier,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState()
    val pressed by state.source.collectIsPressedAsState()
    val hovered by state.source.collectIsHoveredAsState()
    val focused by state.source.collectIsFocusedAsState()
    val tint = hoverOverlay(FieldTheme.mode, HOVER)
    // A day with no block at rest shows its pressed block over the press's 70 ms, coming and going with it (B-89, as
    // the text button's, F-buttons-01): it stood whole on the press's first frame and left on a cancel's first.
    val shown = rememberPressShown(pressed && enabled)
    // A selection turns over 160 ms, its block, accent and light with it, and so does a range's band (B-89, D14: the
    // chip's `tw('chip' + i, s.chip[i], 160)`); the number's weight switches at once, as the page's `sty`.
    val turn = rememberTurn(selected)
    val held = max(turn, shown)
    // A mouse's tint comes and goes over `press.fade` and gives way to the pressed block (the designer's 27, B-107).
    val hover = rememberHoverShown(enabled && hovered && !selected)
    val bandTurn = rememberTurn(band != null)
    val kept = remember { KeptBand() }
    if (band != null) kept.band = band
    val drawnBand = band ?: kept.band
    val inset = ((CELL_W - DAY) / 2).dp
    val top = ((CELL_H - DAY) / 2).dp
    Box(
        modifier
            .size(CELL_W.dp, CELL_H.dp)
            .semantics { this.selected = selected }
            .drawBehind {
                // The range's band: the accent's fill across the cell, from the block's start at the range's start
                // and to its end at the range's end.
                if (drawnBand == null || bandTurn == 0f) return@drawBehind
                val l = if (drawnBand == Band.Start) inset.toPx() else 0f
                val r = if (drawnBand == Band.End) size.width - inset.toPx() else size.width
                drawRect(colors.accentFill, Offset(l, top.toPx()), Size(r - l, DAY.dp.toPx()), alpha = bandTurn)
            }.onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val days =
                    when (e.key) {
                        Key.DirectionLeft -> -1
                        Key.DirectionRight -> 1
                        Key.DirectionUp -> -7
                        Key.DirectionDown -> 7
                        else -> return@onPreviewKeyEvent false
                    }
                onMove(days)
                true
            }.fieldClickable(state, onClick, enabled, Role.Button),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(DAY.dp)
                .fieldControlShape(
                    state,
                    enabled = enabled,
                    kind = if (today || held > 0f) FieldShapeKind.Block else FieldShapeKind.Plain,
                    radius = FieldTokens.Shape.RADIUS.dp,
                    selected = turn,
                    // A grid fading on a month change fades its light with it: the light falls outside the grid's layer.
                    emission = if (fade < 1f) max(turn, shown) * fade else null,
                    alpha = if (today) 1f else held,
                    visible = today || held > 0f,
                    ring = false,
                ).drawBehind { if (hover > 0f) drawRect(tint, alpha = hover * (1f - shown)) }
                .fieldFocusRing(
                    focused && enabled && !state.byPointer,
                    FieldTokens.Shape.RADIUS.dp,
                    colors.focus,
                    inset = 0.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            FieldLabel(
                date.day.toString(),
                FieldTheme.typography.label.copy(
                    color = if (enabled) colors.text else colors.disabled,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                ),
                Modifier.width(DAY.dp),
            )
        }
    }
}

/**
 * A day's selection turns over `motion.select.change`, 160 ms, on the smoothstep (B-89, D14: the chip's, the toggle
 * button's, the checks'; the token since 2026-11-22, B-97).
 */
private const val TURN_MS = FieldTokens.Motion.SELECT_CHANGE_MS.toInt()

/** A selection's turn, 0..1, over [TURN_MS]; the target itself under reduced motion (`tw` without `keep`). */
@Composable
private fun rememberTurn(on: Boolean): Float {
    val target = if (on) 1f else 0f
    val eased by animateFloatAsState(target, tween(TURN_MS, easing = SmoothstepEasing), label = "turn")
    return if (FieldTheme.reducedMotion) target else eased
}

/** A month's day grid as it cross-fades: its opacity, and whether it has faded out for good. */
private class GridFade(
    start: Float,
) {
    var alpha by mutableFloatStateOf(start)
    var gone by mutableStateOf(false)
}

/** A grid fading out takes no pointer and no reader: what it shows is no longer the month. */
private val LeavingGrid =
    Modifier
        .clearAndSetSemantics { }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            }
        }

/** The band a day last stood on, kept to draw while it fades once the range leaves the day. */
private class KeptBand {
    var band: Band? = null
}

/**
 * The press as the shape draws it — the engine's `held`, 70 ms of smoothstep, the target itself under reduced motion —
 * for a day whose block exists only while pressed: the block's alpha follows it (B-89).
 */
@Composable
private fun rememberPressShown(pressed: Boolean): Float {
    val target = if (pressed) 1f else 0f
    val eased by animateFloatAsState(target, tween(PRESS_MS, easing = SmoothstepEasing), label = "shown")
    return if (FieldTheme.reducedMotion) target else eased
}
