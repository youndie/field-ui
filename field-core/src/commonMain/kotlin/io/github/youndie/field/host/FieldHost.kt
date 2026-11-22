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
