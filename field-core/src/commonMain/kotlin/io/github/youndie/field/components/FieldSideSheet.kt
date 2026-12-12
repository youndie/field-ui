package io.github.youndie.field.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.youndie.field.host.FieldOverlay
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.shape.FieldShapeKind
import io.github.youndie.field.shape.SmoothstepEasing
import io.github.youndie.field.shape.fieldShape
import io.github.youndie.field.theme.FieldTheme
import io.github.youndie.field.theme.style
import io.github.youndie.field.tokens.FieldTokens
import io.github.youndie.field.tokens.FieldTypeRole

/** components.json `side-sheet`: «ширина 256–320», «заголовок 48, линейка 2, строки 48», «заголовок 18 / 24 · 500». */
private const val WIDTH = 256
private const val HEADER = 48
private val TITLE_ROLE = FieldTypeRole(size = 18.0, lineHeight = 24.0, weight = 500, caps = false, tracking = 0.0)

/**
 * The page's sheet (R4-Containment, «Боковой лист»): the header 4 dp down, its title 16 dp in and the close button's
 * shape ending 4 dp before the end; the rule 2 dp tall 52 dp down, 16 in from either side; the rows from 60 down,
 * 4 dp apart.
 */
private const val HEADER_TOP = 4
private const val PADDING = 16
private const val CLOSE_END = 2
private const val RULE_TOP = 52
private const val CONTENT_TOP = 60
private const val ROW_GAP = 4

/** components.json `side-sheet`'s scrim, as the other modals': 50 % black. */
private const val SCRIM = 0.5f

/**
 * A side sheet beside the content (B-29; components.json `side-sheet`, «рядом с содержимым»): as tall as it is given,
 * 256 wide (the [modifier]'s width if it sets one), the surface with a 2 dp line along its start; a header of 48 with
 * [title] in 18 / 24 · 500 and, with [onClose], a close button (`FieldStrings.close`); a 2 dp rule under it; and the
 * [content] from 60 dp down, its rows 4 dp apart.
 */
@Composable
public fun FieldSideSheet(
    title: String,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = FieldTheme.colors
    // The sheet's surface is a plain shape of the field, so the light of a pressed or selected control reaches it,
    // as it reaches a bar's plate; a Compose background hid it and showed it only on the ground around (B-79).
    Box(modifier.width(WIDTH.dp).fillMaxHeight().fieldShape(FieldShapeKind.Plain, radius = 0.dp)) {
        Box(
            Modifier
                .width(FieldTokens.Shape.LINE.dp)
                .fillMaxHeight()
                .fieldShape(FieldShapeKind.Line, radius = 0.dp),
        )
        SheetInside(title, onClose, content)
    }
}

/**
 * A modal side sheet (B-29; components.json `side-sheet`, «модальный»): fill the screen with it. Over a scrim of 50 %
 * black, the sheet's block at the screen's end, as tall as the screen and 256 wide (the [modifier]'s width if it
 * sets one), its block running `sheet.overhang` (4) past the screen's end (B-99), with [FieldSideSheet]'s header, rule
 * and [content]; it slides in from the end over `field.morph` while
 * [open] (designed here, research D14), and under reduced motion fades in and out where it stands over
 * `reducedMotion.morph`, 150 ms. The keyboard's focus moves into it and stays, Tab going round its controls;
 * Escape, a tap on the scrim, the close button and a reader's «Dismiss» call [onDismissRequest]; as it starts to go,
 * [returnFocus] — the opener's — takes the focus back, and without one the focus is left to the window (the designer's
 * answers 32 and 34, B-99).
 *
 * On a phone drawn edge to edge, its surface runs under the status bar, the navigation bar and a cut-out at the end,
 * and what it holds keeps out of them (`WindowInsets.safeDrawing`, B-114): its header below the status bar, its last
 * row above the navigation bar, its 256 before an end inset, the surface that much wider. Insets the app consumed
 * around it are not taken again; on the desktop they are zero.
 */
@Suppress("ktlint:compose:modifier-not-used-at-root") // `modifier` is the sheet's, not its overlay's: see below.
@Composable
public fun FieldModalSideSheet(
    open: Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    returnFocus: FocusRequester? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduced = FieldTheme.reducedMotion
    // Under reduced motion the morph is `reducedMotion.morph`: a cross-fade of 150 ms where it stands (B-89).
    val m by animateFloatAsState(
        if (open) 1f else 0f,
        tween(
            if (reduced) FieldTokens.ReducedMotion.MORPH_CROSSFADE_MS.toInt() else FieldTokens.Field.MORPH_MS.toInt(),
            easing = SmoothstepEasing,
        ),
        label = "side-sheet",
    )
    if (m <= 0.004f) return
    // In as it opens, round its controls while open, back to the opener as it goes, not once it has slid out, so no
    // key reaches it on its way (B-89, B-99).
    val focus = rememberModalFocus(open, returnFocus)
    // An overlay: its surface and what it holds take light only from the sources inside it, never from the page
    // beneath (B-91). Behind a scrim, the medium is its own while it is open: its waves stay in it (B-98).
    FieldOverlay(scrim = true) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .clipPast(ScreenEdge.End)
                .background(Color.Black.copy(alpha = SCRIM * m))
                // Taps only: a clickable would also take the keyboard's focus.
                .pointerInput(open) { if (open) detectTapGestures { onDismissRequest() } }
                .onPreviewKeyEvent { e ->
                    if (open && e.type == KeyEventType.KeyDown && e.key == Key.Escape) {
                        onDismissRequest()
                        true
                    } else {
                        false
                    }
                },
            contentAlignment = Alignment.TopEnd,
        ) {
            var w = 0
            Box(
                // The slide stands outermost, so the sheet's bounds, its tag's included, move with it; it slides by
                // the surface's whole width, the system's end inset included.
                Modifier
                    .layoutWidth { w = it }
                    .offset {
                        androidx.compose.ui.unit
                            .IntOffset(if (reduced) 0 else (w * (1 - m)).toInt(), 0)
                    }.fillMaxHeight()
                    // A reader's «Dismiss» does what Escape and the scrim do, while it is open (B-99, the designer's 34).
                    .semantics {
                        paneTitle = title
                        if (open) {
                            dismiss {
                                onDismissRequest()
                                true
                            }
                        }
                    }
                    // A tap on the sheet is the sheet's, not the scrim's.
                    .pointerInput(Unit) { detectTapGestures { } }
                    // Leaving, its content answers nothing (B-89): every pointer event is taken before the rows see it,
                    // and every key before a focused row hears it, so no row acts after the sheet was let go.
                    .pointerInput(open) {
                        if (!open) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                }
                            }
                        }
                    }.onPreviewKeyEvent { !open }
                    // The focus stays inside while it is open, Tab going round; leaving, it may go back to the opener.
                    .modalFocusGroup(focus, open),
            ) {
                // Its block runs `sheet.overhang` past the screen's end, its edge and corners there unseen (the
                // designer's 47): a node of its own behind what it holds, so no control stands in a node wider than
                // its parent, which a press would take for a scroll (B-93).
                Box(
                    Modifier
                        .matchParentSize()
                        .overhangPast(ScreenEdge.End)
                        .fieldShape(
                            FieldShapeKind.Block,
                            radius = FieldTokens.Shape.RADIUS.dp,
                            alpha = if (reduced) m else 1f,
                        ),
                )
                // What it holds keeps out of the system's bars and a side cut-out (B-114): below the status bar, above
                // the navigation bar, before an end inset, the surface running on under them to the screen's edges.
                // The kit reads them itself, so an app that fills the screen with the sheet does nothing; an inset
                // the app has consumed around it is not taken twice. Zero on the desktop JVM. The caller's modifier is
                // the sheet's, so it stands here, inside the overlay and its scrim and after the insets, not at the root.
                Box(
                    Modifier
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End),
                        ).then(modifier)
                        .width(WIDTH.dp)
                        .fillMaxHeight()
                        .then(if (reduced) Modifier.alpha(m) else Modifier),
                ) {
                    ModalFocusHolder(focus)
                    SheetInside(title, onDismissRequest, content)
                }
            }
        }
    }
}

/** Remembers the measured width, read by the slide's offset in placement. */
internal fun Modifier.layoutWidth(onWidth: (Int) -> Unit): Modifier =
    this.then(
        Modifier.layout { m, c ->
            val p = m.measure(c)
            onWidth(p.width)
            layout(p.width, p.height) { p.place(0, 0) }
        },
    )

@Composable
private fun SheetInside(
    title: String,
    onClose: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = FieldTheme.colors
    val density = LocalDensity.current
    Box(Modifier.fillMaxWidth().offset(y = HEADER_TOP.dp).height(HEADER.dp)) {
        BasicText(
            title,
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = PADDING.dp, end = (PADDING + FieldTokens.Shape.TOUCH_MIN).dp),
            style = style(TITLE_ROLE, FieldTheme.typography.body.fontFamily!!, density).copy(color = colors.text),
            maxLines = 1,
        )
        if (onClose != null) {
            FieldIconButton(
                FieldIcons.Close,
                FieldTheme.strings.close,
                onClose,
                Modifier.align(Alignment.CenterEnd).padding(end = CLOSE_END.dp),
            )
        }
    }
    Box(
        Modifier
            .offset(y = RULE_TOP.dp)
            .padding(horizontal = PADDING.dp)
            .fillMaxWidth()
            .height(FieldTokens.Shape.LINE.dp)
            .fieldShape(FieldShapeKind.Line, radius = 1.dp),
    )
    // The rows scroll under the rule when they are taller than the sheet, which is the window's height (B-89).
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = CONTENT_TOP.dp)
            .boundedHeight()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ROW_GAP.dp),
        content = content,
    )
}

/**
 * A scroll needs a bounded height. Under none — the standard sheet in a consumer's vertical scroll — the rows take
 * what they need, as before: the limit handed on is only the largest a constraint holds, never reached.
 */
private fun Modifier.boundedHeight(): Modifier =
    this.then(
        Modifier.layout { m, c ->
            val p =
                m.measure(
                    if (c.hasBoundedHeight) {
                        c
                    } else {
                        Constraints.fitPrioritizingWidth(c.minWidth, c.maxWidth, c.minHeight, Constraints.Infinity - 1)
                    },
                )
            layout(p.width, p.height) { p.place(0, 0) }
        },
    )
