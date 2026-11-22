package io.github.youndie.field.host

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.engine.FieldEngineConstants
import io.github.youndie.field.theme.FieldTheme

/** The host a component is inside, or `null`: outside a host a component draws still (research D5). */
internal val LocalFieldHost = staticCompositionLocalOf<FieldHostState?> { null }

/**
 * An overlay drawn in the host — a modal's surface and what it holds, a snackbar, a menu — as the host's light and
 * medium see it. A shape inside one takes light only from the sources inside the same overlay (B-91); a wave stays in
 * its layer (B-98, tokens.json `layers.medium`): an overlay with a [scrim] has the medium to itself while it is open,
 * one without sends its waves to the layer it stands over ([parent], `null` for the page) and reads that layer's.
 */
internal class FieldLayer(
    val scrim: Boolean,
    val parent: FieldLayer? = null,
) {
    /** The scrimmed overlay whose medium this layer reads and sends its waves to: itself, an ancestor, or the page. */
    val mediumLayer: FieldLayer? get() = if (scrim) this else parent?.mediumLayer
}

/** The overlay a shape stands in, or `null` on the page. */
internal val LocalFieldLayer = staticCompositionLocalOf<FieldLayer?> { null }

/**
 * Marks [content] as an overlay over the page (B-91, D14): its shapes take light only from the sources inside it, and
 * the page's light stops at its surface as at an opaque sheet. The design draws overlays only over a dark scrim and is
 * silent on light under them; a light that shone through a sheet read as a defect (B-89 F-side-sheet-05). The page's
 * own light is unchanged, an overlay's sources still in it: an overlay lights the ground below it (`layers.light`).
 *
 * [scrim]: whether the overlay dims what is under it — the dialog, the sheets, the modal drawer. While one is open
 * the medium is its own (B-98, `layers.medium`): its presses move its shapes and no others, and the page under it
 * reads no medium. An overlay without one — the snackbar, a menu — sends its waves to the layer under it.
 */
@Composable
internal fun FieldOverlay(
    scrim: Boolean,
    content: @Composable () -> Unit,
) {
    val parent = LocalFieldLayer.current
    val layer = remember(scrim, parent) { FieldLayer(scrim, parent) }
    val host = LocalFieldHost.current
    if (scrim && host != null) {
        DisposableEffect(host, layer) {
            host.open(layer)
            onDispose { host.close(layer) }
        }
    }
    CompositionLocalProvider(LocalFieldLayer provides layer, content = content)
}

/**
 * The field of one screen (research D5): one medium, one light and one clock for everything inside it, so a
 * wave from a pressed control moves its neighbours' contours and a selected block lights what surrounds it.
 * Put it at the root of a screen, inside a [FieldTheme]; a component outside any host draws still.
 *
 * The clock runs only while something moves: every frame while an impulse lives, every 50 ms while a light
 * source is on screen and the light breathes, not at all otherwise (B-05).
 */
@Composable
public fun FieldHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val reducedMotion = FieldTheme.reducedMotion
    val breathe = FieldTheme.breathe
    val paints = FieldPaints.of(FieldTheme.colors, FieldTheme.mode)
    val state = remember { FieldHostState() }
    SideEffect { state.configure(density, reducedMotion, breathe, paints) }
    LaunchedEffect(state) { state.run() }
    Box(
        modifier
            .onSizeChanged {
                state.resize(
                    it.width / density.density.toDouble(),
                    it.height / density.density.toDouble(),
                )
            }.onPlaced { state.coordinates = it }
            // An Escape no focused node took, from anywhere in the host, dismisses a snackbar (B-102, the designer's 43).
            .onKeyEvent { e ->
                val escape = state.escapes.lastOrNull()
                if (escape != null && e.type == KeyEventType.KeyDown && e.key == Key.Escape) {
                    escape()
                    true
                } else {
                    false
                }
            },
    ) {
        // The light on the ground, under everything the host holds (`light.ground`). It reads the light's frame, so
        // it is a node with a layer of its own (B-86): drawn by the host's node, a breath re-recorded the host's
        // layer and with it every node of the page.
        Spacer(
            Modifier.matchParentSize().graphicsLayer().drawBehind {
                state.lightFrame.longValue
                val images = state.images ?: return@drawBehind
                if (!state.light.lit) return@drawBehind
                val q = FieldEngineConstants.LIGHT_STEP * density.density
                drawImage(
                    images.light,
                    IntOffset.Zero,
                    IntSize(images.light.width, images.light.height),
                    IntOffset.Zero,
                    IntSize((state.light.lightWidth * q).toInt(), (state.light.lightHeight * q).toInt()),
                    FieldEngineConstants.LIGHT_GROUND.toFloat(),
                    filterQuality = FilterQuality.Low,
                )
            },
        )
        CompositionLocalProvider(LocalFieldHost provides state, content = content)
    }
}
