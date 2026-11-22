package io.github.youndie.field.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldOverlay
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldClickable
import io.github.youndie.field.shape.fieldControlShape
import io.github.youndie.field.shape.fieldFocusRing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.shape.rememberFieldControlState
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole
import io.github.youndie.field.type.FieldLabel

/** components.json `dialog`: «ширина 320, не меньше 280»; a dialog stands 16 dp from a narrower screen's sides. */
private const val WIDTH = 320
private const val MIN_WIDTH = 280
private const val MARGIN = 16

/** components.json `dialog`: «заголовок 48 с линией акцента 2, отступ 16, панель кнопок 48», «заголовок 18 / 24 · 500, текст 14 / 20». */
private const val TITLE = 48
private const val TITLE_TOP = 8
private const val TITLE_BOTTOM = 0
private const val PADDING = 16
private const val BAR = 48
private val TITLE_ROLE = FieldTypeRole(size = 18.0, lineHeight = 24.0, weight = 500, caps = false, tracking = 0.0)

/** The text stands in a box of at least 48 from 8 below the line to 14 above the buttons' divider (R4-Containment). */
private const val TEXT_TOP = 8
private const val TEXT_BOTTOM = 14
private const val TEXT_MIN = 48

/** The dividers: across 2 dp in from the sides at the bar's top, and between the buttons 46 tall (R4-Containment). */
private const val DIVIDER_INSET = 2
private const val DIVIDER_SPLIT = 46

/** A pressed button is a block 4 dp in its cell; the keyboard's ring stands 6 dp in, corner 2 (R4-Containment, «Фокус на кнопке»). */
private const val PRESS_INSET = 4
private const val RING_INSET = 6

/** components.json `dialog`'s scrim, as the sheet's: 50 % black. */
private const val SCRIM = 0.5f

/**
 * A dialog (B-30; components.json `dialog`) shown while it is composed: [FieldDialog] with `open` always true, so it
 * fades in as it enters the composition and goes at once when it leaves it. Prefer the overload taking `open`, which
 * also fades out (B-89).
 */
@Composable
public fun FieldDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    dismissLabel: String? = null,
    returnFocus: FocusRequester? = null,
) {
    FieldDialog(true, title, confirmLabel, onConfirm, onDismissRequest, modifier, text, dismissLabel, returnFocus)
}

/**
 * A dialog (B-30; components.json `dialog`): fill the screen with it. A block 320 wide — the screen less 32 where
 * that is narrower, and no less than 280 — centred over a scrim of 50 % black: its [title] in 18 / 24 · 500 in the
 * accent over a 2 dp accent line 48 from the top, its [text] in 14 / 20, and a bar of 48 with [confirmLabel] at
 * weight 500 and [dismissLabel] at 400, split by 1 dp dividers. The keyboard's focus moves into it and stays in it;
 * Escape and a tap on the scrim call [onDismissRequest]; as it goes, [returnFocus] — the opener's — takes the focus
 * back, and without one the focus is left to the window.
 *
 * It appears by fading in together with its scrim over `overlay.fade` (150 ms), with no scale or travel; under
 * reduced motion the same, a fade being motion's reduced form (components.json `dialog` since 2026-11-21, B-69). When
 * [open] turns false it fades out the same way and then leaves the composition; while it leaves, nothing in it answers
 * a pointer, a key or a reader (designed here, research D14, B-89).
 *
 * It stands at most the screen's height less 16 above and below; a body taller than what the title and the buttons
 * leave scrolls between them, and they stay on the screen (B-89). A title longer than its line ends in an ellipsis, as
 * a button's label longer than its half does.
 */
@Composable
public fun FieldDialog(
    open: Boolean,
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    dismissLabel: String? = null,
    returnFocus: FocusRequester? = null,
) {
    // The dialog and its scrim fade in as one (B-69), and out the same way (B-89): the layer holds every drawing of
    // both, the block's shape too.
    val shown = remember { Animatable(0f) }
    LaunchedEffect(open) {
        val fade = tween<Float>(FieldTokens.Field.OVERLAY_FADE_MS.toInt(), easing = SmoothstepEasing)
        shown.animateTo(if (open) 1f else 0f, fade)
    }
    val gone by remember { derivedStateOf { shown.value <= 0f } }
    if (!open && gone) return
    val colors = FieldTheme.colors
    val density = LocalDensity.current
    val isOpen by rememberUpdatedState(open)
    val first = remember { FocusRequester() }
    // In as it opens, after a frame: the target must be attached before it can take the focus. Back to the opener as
    // it starts to go, not once it has gone, so no key reaches a button on its way out (B-89, as the bottom sheet's).
    LaunchedEffect(open) {
        if (open) {
            withFrameMillis { }
            first.requestFocus()
        } else {
            returnFocus?.requestFocus()
        }
    }
    DisposableEffect(returnFocus) { onDispose { if (isOpen) returnFocus?.requestFocus() } }
    // An overlay: its surface and what it holds take light only from the sources inside it, never from the page
    // beneath (B-91). Behind a scrim, the medium is its own while it is open: its waves stay in it (B-98).
    FieldOverlay(scrim = true) {
        BoxWithConstraints(
            modifier
                .fillMaxSize()
                .then(if (open) Modifier else Modifier.leaving())
                .graphicsLayer { alpha = shown.value }
                .background(Color.Black.copy(alpha = SCRIM))
                // Taps only: a clickable would also take the keyboard's focus.
                .pointerInput(onDismissRequest) { detectTapGestures { onDismissRequest() } }
                .onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && e.key == Key.Escape) {
                        onDismissRequest()
                        true
                    } else {
                        false
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val width = minOf(WIDTH.dp, maxWidth - (2 * MARGIN).dp).coerceAtLeast(MIN_WIDTH.dp)
            Column(
                Modifier
                    .width(width)
                    // As on the sides, 16 above and below on a screen too short for it (B-89, D14): the body scrolls.
                    .heightIn(max = (maxHeight - (2 * MARGIN).dp).coerceAtLeast(0.dp))
                    .semantics { paneTitle = title }
                    // A tap on the dialog is the dialog's, not the scrim's.
                    .pointerInput(Unit) { detectTapGestures { } }
                    // The focus stays inside the dialog while it is open; leaving, it may go back to the opener.
                    .focusProperties { onExit = { if (isOpen) cancelFocusChange() } }
                    .focusGroup()
                    .fieldShape(FieldShapeKind.Block, radius = FieldTokens.Shape.RADIUS.dp)
                    .drawBehind {
                        val bar = size.height - BAR.dp.toPx()
                        val d = 1.dp.toPx()
                        val inset = DIVIDER_INSET.dp.toPx()
                        drawRect(colors.divider, Offset(inset, bar - d / 2), Size(size.width - 2 * inset, d))
                        if (dismissLabel != null) {
                            drawRect(
                                colors.divider,
                                Offset(size.width / 2 - d / 2, bar),
                                Size(d, DIVIDER_SPLIT.dp.toPx()),
                            )
                        }
                    },
            ) {
                // The title's line stands 16 from the top: centred in 40 from 8 down (R4-Containment).
                // The focus moves into the dialog onto this, which draws nothing, so no ring shows until a key moves it on.
                Box(Modifier.focusRequester(first).focusable())
                Box(
                    Modifier.fillMaxWidth().height(TITLE.dp).padding(top = TITLE_TOP.dp, bottom = TITLE_BOTTOM.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText(
                        title,
                        Modifier.padding(horizontal = PADDING.dp),
                        style =
                            style(
                                TITLE_ROLE,
                                FieldTheme.typography.body.fontFamily!!,
                                density,
                            ).copy(color = colors.accent),
                        maxLines = 1,
                        // A word ends in an ellipsis: cut at a space, a question looks finished (B-89).
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(FieldTokens.Shape.LINE.dp)
                        .fieldShape(FieldShapeKind.Accent, radius = 1.dp),
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        // What the title, the line and the bar leave, scrolled where the text is taller (B-89, B-62).
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(start = PADDING.dp, end = PADDING.dp, top = TEXT_TOP.dp, bottom = TEXT_BOTTOM.dp)
                        .defaultMinSize(minHeight = TEXT_MIN.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (text != null) {
                        BasicText(
                            text,
                            style =
                                FieldTheme.typography.label.copy(
                                    color = colors.text,
                                    fontWeight = FontWeight.Normal,
                                ),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().height(BAR.dp)) {
                    if (dismissLabel != null) {
                        DialogButton(dismissLabel, FontWeight.Normal, onDismissRequest, Modifier.weight(1f))
                    }
                    DialogButton(confirmLabel, FontWeight.Medium, onConfirm, Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Leaving, the dialog answers nothing (B-89): every pointer event is taken before the scrim and the buttons see it,
 * every key before a focused button hears it, and a reader no longer finds it.
 */
private fun Modifier.leaving(): Modifier =
    clearAndSetSemantics { }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }.onPreviewKeyEvent { true }

@Composable
internal fun DialogButton(
    label: String,
    weight: FontWeight,
    onClick: () -> Unit,
    modifier: Modifier,
    overflow: Dp = 0.dp,
) {
    val colors = FieldTheme.colors
    val state = rememberFieldControlState()
    val pressed by state.source.collectIsPressedAsState()
    val hovered by state.source.collectIsHoveredAsState()
    val focused by state.source.collectIsFocusedAsState()
    // The target reaches [overflow] over and under the button's cell, the cell's drawing staying where it is: the
    // pickers' bar of 44 keeps the page's look on a target of 48 (B-48).
    Box(
        modifier
            .fillMaxSize()
            .layout { m, c ->
                val o = overflow.roundToPx()
                val h = c.maxHeight + 2 * o
                val p = m.measure(c.copy(minHeight = h, maxHeight = h))
                layout(p.width, c.maxHeight) { p.place(0, -o) }
            }.fieldClickable(state, onClick, true, Role.Button),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(vertical = overflow)
                .fieldFocusRing(
                    focused && !state.byPointer,
                    FieldTokens.Shape.RADIUS.dp,
                    colors.focus,
                    inset = RING_INSET.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(PRESS_INSET.dp)
                    .fieldControlShape(
                        state,
                        kind = if (pressed) FieldShapeKind.Block else FieldShapeKind.Plain,
                        radius = FieldTokens.Shape.RADIUS.dp,
                        color = if (pressed) null else colors.surface,
                        visible = pressed || hovered,
                        ring = false,
                    ),
            )
            // Centred at Chrome's fractional x (research D19).
            FieldLabel(
                label,
                FieldTheme.typography.label.copy(color = colors.text, fontWeight = weight),
                Modifier.fillMaxWidth(),
            )
        }
    }
}
