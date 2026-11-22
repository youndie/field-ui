package io.github.youndie.field.host

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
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
 * An overlay drawn in the host — a modal's surface and what it holds, a snackbar, a menu — as the host's light sees it
 * (B-91): a shape inside one takes light only from the sources inside the same overlay.
 */
internal class FieldLayer

/** The overlay a shape stands in, or `null` on the page. */
internal val LocalFieldLayer = staticCompositionLocalOf<FieldLayer?> { null }

/**
 * Marks [content] as an overlay over the page (B-91, D14): its shapes take light only from the sources inside it, and
 * the page's light stops at its surface as at an opaque sheet. The design draws overlays only over a dark scrim and is
 * silent on light under them; a light that shone through a sheet read as a defect (B-89 F-side-sheet-05). The page's
 * own light is unchanged, an overlay's sources still in it.
 */
@Composable
internal fun FieldOverlay(content: @Composable () -> Unit) {
    val layer = remember { FieldLayer() }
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
            }.onPlaced { state.coordinates = it },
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
