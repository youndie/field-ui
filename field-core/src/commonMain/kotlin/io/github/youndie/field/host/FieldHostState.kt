package io.github.youndie.field.host

import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.draw.LightImages
import io.github.youndie.field.engine.FieldLight
import io.github.youndie.field.engine.FieldMedium
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.LightPrim
import io.github.youndie.field.theme.FieldAccent
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * The six events of the medium (tokens.json `medium.events`), each as the prototypes fire it (research §1.3).
 */
internal enum class FieldEvent {
    /** A finger comes down: a local impulse, sign +1. */
    Tap,

    /** A finger lifts: a local impulse, sign −1. */
    Release,

    /** A drag: an impulse every 14 dp of travel, amplitude 0.35, reach 90, no local term. */
    Wake,

    /** Loading: an impulse every 1.2 s, amplitude 0.45, wavelength 40, no local term. */
    Pulse,

    /** An error: two local impulses 120 ms apart, wavelength 20, reach 150. */
    Jolt,

    /** Success: one wide impulse, amplitude 0.9, wavelength 80, speed 540, reach 320, no local term. */
    Swell,
}

private class Pending(
    val event: FieldEvent,
    val x: Double,
    val y: Double,
)

/**
 * A primitive a component has put on the field, in the host's coordinates (dp). [update] replaces it whenever
 * the component's geometry or state changes; [dispose] takes it off.
 */
internal class FieldPrimHandle internal constructor(
    private val host: FieldHostState,
    private val key: Any,
) {
    fun update(prim: FieldPrim) = host.put(key, prim)

    fun dispose() = host.remove(key)
}

/**
 * The state of a [FieldHost]: the port's medium and light over the host's bounds, the primitives registered on
 * it, and the clock that ticks them (research §1.3, D5, D17).
 */
internal class FieldHostState {
    var width: Double = 0.0
        private set
    var height: Double = 0.0
        private set

    var medium: FieldMedium = FieldMedium(1.0, 1.0)
        private set
    private var lightBuffer: FieldLight = FieldLight(1.0, 1.0)

    /** The light as the sources stand now: refilled first if a source has changed since the last fill (B-90). */
    val light: FieldLight get() = lightBuffer.also { refresh() }

    var coordinates: LayoutCoordinates? = null
    private var density: Density = Density(1f)
    var reducedMotion: Boolean = false
        private set
    private var breathe: Boolean = true

    private val prims = LinkedHashMap<Any, FieldPrim>()
    private val pending = ArrayList<Pending>()
    private val wake = Channel<Unit>(Channel.CONFLATED)

    /** The breathing clock, s: the engine's `ct`. */
    var ct: Double = 0.0
        private set
    private var lastMs = -1L

    /** The time of the last tick, ms on the frame clock. */
    var nowMs: Double = 0.0
        private set

    /** How many times the clock has ticked: tests read it to see the clock idle. */
    var ticks: Long = 0
        private set

    /** Advances on every tick that moved the medium: a contour that reads the medium reads this. */
    val waveFrame = mutableLongStateOf(0L)

    /**
     * Advances on every tick while a source is lit, and whenever what emits changes: the light's layer reads this.
     */
    val lightFrame = mutableLongStateOf(0L)

    /** The engine's paints for the current theme and accent; the images are built in them. */
    var paints: FieldPaints = FieldPaints.of(FieldColors.of(FieldMode.Dark, FieldAccent.Cyan), FieldMode.Dark)
        private set

    private var imagesBuffer: LightImages? = null

    /**
     * The light's and the medium's low-resolution images as the sources stand now; `null` while nothing is lit or
     * waving. Read by drawing: a source changed since the last tick is refilled here, once, in the frame it changed.
     */
    val images: LightImages? get() = refresh().let { imagesBuffer }

    /**
     * A source appeared, left or changed its emission since the light was last filled (B-90): the light is filled
     * again before it is next drawn, in the frame the change was composed or laid out, not at the next tick.
     */
    private var stale = false

    /**
     * The images of the tick before last, written into by the next one where the platform can (B-86). Two ticks
     * old, not one: every draw that reads the images reads the light's frame and has been recorded again since, and
     * the render thread has drawn the frame that held them.
     */
    private var spare: LightImages? = null

    fun configure(
        density: Density,
        reducedMotion: Boolean,
        breathe: Boolean,
        paints: FieldPaints = this.paints,
    ) {
        val changed = this.reducedMotion != reducedMotion || this.breathe != breathe || this.paints != paints
        // The images are coloured in the theme's paints, and reduced motion clears the medium they carry: both are
        // redrawn in the frame the theme changes, not a tick later (B-90).
        val relight = this.paints != paints || (reducedMotion && !this.reducedMotion)
        this.paints = paints
        this.density = density
        this.reducedMotion = reducedMotion
        this.breathe = breathe
        if (reducedMotion) {
            medium.clear()
            pending.clear()
        }
        if (relight) relight()
        if (changed) wake.trySend(Unit)
    }

    fun resize(
        widthDp: Double,
        heightDp: Double,
    ) {
        if (widthDp == width && heightDp == height) return
        width = widthDp
        height = heightDp
        medium = FieldMedium(widthDp, heightDp)
        lightBuffer = FieldLight(widthDp, heightDp)
        wake.trySend(Unit)
    }

    /**
     * A point of [child] in the host's coordinates, dp; `null` before both are placed. A child in a popup stands in a
     * layout hierarchy of its own, which `localPositionOf` refuses: it is mapped through the screen instead (B-53 F08).
     */
    fun positionOf(
        child: LayoutCoordinates,
        local: Offset = Offset.Zero,
    ): Offset? {
        val host = coordinates ?: return null
        if (!host.isAttached || !child.isAttached) return null
        val px =
            if (root(host) === root(child)) {
                host.localPositionOf(child, local)
            } else {
                host.screenToLocal(child.localToScreen(local))
            }
        return Offset(px.x / density.density, px.y / density.density)
    }

    private fun root(c: LayoutCoordinates): LayoutCoordinates {
        var r = c
        while (true) r = r.parentLayoutCoordinates ?: return r
    }

    fun register(key: Any = Any()): FieldPrimHandle = FieldPrimHandle(this, key)

    internal fun put(
        key: Any,
        prim: FieldPrim,
    ) {
        val before = prims.put(key, prim)
        // A source that appears, leaves or changes its emission is lit or put out in the frame it changed, breathing or
        // asleep: lit at the next tick, a source switched at once came a frame late, and one switched off with nothing
        // else to wake the clock left its light for good (B-90).
        if (glowChanged(before, prim)) relight()
        // A source that moves or resizes — scrolled with its column, a knob dragged — wakes the clock too, so its light
        // follows on the next frame; asleep, the light stayed where the source had been (B-85).
        if (before == null || emits(before) != emits(prim) || (emits(prim) && moved(before, prim))) wake.trySend(Unit)
    }

    internal fun remove(key: Any) {
        val before = prims.remove(key)
        if (before != null && emits(before)) relight()
        wake.trySend(Unit)
    }

    /** Whether [before] and [after] differ in what they emit: a source on or off, or its strength or reach. */
    private fun glowChanged(
        before: FieldPrim?,
        after: FieldPrim,
    ): Boolean {
        val was = before != null && emits(before)
        val now = emits(after)
        if (was != now) return true
        if (!now || before == null) return false
        return before.e != after.e || before.s != after.s || before.p != after.p || before.al != after.al ||
            before.lr != after.lr || before.r != after.r
    }

    /** Marks the light for a refill before its next draw, and invalidates every draw that reads it. */
    private fun relight() {
        stale = true
        nextLightFrame()
    }

    /**
     * Advances [lightFrame] from a plain counter: a put runs inside placement, and reading the state there would
     * make every breath lay the page out again.
     */
    private fun nextLightFrame() {
        lightFrame.longValue = ++lightFrames
    }

    private var lightFrames = 0L

    /**
     * The light filled again from the sources as they stand, at the last tick's breath and medium. Fresh images: the
     * spare ones may be on screen still, since a tick may have rotated them this very frame (B-86).
     */
    private fun refresh() {
        if (!stale) return
        stale = false
        val waving = medium.waving
        lightBuffer.fill(lightPrims(), ct, medium)
        val next = if (lightBuffer.lit || waving) LightImages.of(lightBuffer, paints, waving) else null
        spare = imagesBuffer
        imagesBuffer = next
    }

    val registered: Collection<FieldPrim> get() = prims.values

    /** Sends [event] from ([x], [y]) in the host's coordinates, dp. Under reduced motion nothing is sent. */
    fun emit(
        event: FieldEvent,
        x: Double,
        y: Double,
    ) {
        if (reducedMotion) return
        pending += Pending(event, x, y)
        wake.trySend(Unit)
    }

    private fun emits(p: FieldPrim): Boolean {
        val e = p.e ?: maxOf(p.s ?: 0.0, p.p ?: 0.0)
        return e > 0.01 && (p.al == null || p.al >= 0.05)
    }

    private fun moved(
        a: FieldPrim,
        b: FieldPrim,
    ): Boolean = a.x != b.x || a.y != b.y || a.w != b.w || a.h != b.h

    private fun anySource(): Boolean = prims.values.any(::emits)

    private fun breathing(): Boolean = breathe && !reducedMotion && anySource()

    /** The clock: every frame while an impulse lives or waits, every 50 ms while only the light breathes, else asleep. */
    suspend fun run() {
        while (true) {
            if (pending.isNotEmpty() || medium.live.isNotEmpty()) {
                withFrameMillis { tick(it) }
            } else if (breathing()) {
                // The next breath, or sooner: an impulse sent meanwhile must not wait for it (B-14 found a tap
                // during breathing held up to 50 ms).
                coroutineScope {
                    val timer =
                        launch {
                            delay(BREATH_STEP_MS)
                            wake.trySend(Unit)
                        }
                    wake.receive()
                    timer.cancel()
                }
                withFrameMillis { tick(it) }
            } else {
                // Asleep. The next frame after a wake-up starts the breathing clock afresh, as the engine's does.
                lastMs = -1
                if (anySource()) withFrameMillis { tick(it) }
                wake.receive()
            }
        }
    }

    /** One frame of the engine's `frame(t)`: impulses stamped, the dead pruned, the medium and the light filled. */
    internal fun tick(frameMs: Long) {
        ticks++
        val t = frameMs.toDouble()
        val dt = if (lastMs >= 0) min(0.05, (frameMs - lastMs) / 1000.0) else 0.016
        lastMs = frameMs
        nowMs = t
        for (p in pending) fire(p, t)
        pending.clear()
        medium.prune(t)
        val wasWaving = medium.waving
        medium.fill(t)
        if (breathing()) ct += dt
        stale = false
        val light = lightBuffer
        light.fill(lightPrims(), ct, medium)
        val next = if (light.lit || medium.waving) LightImages.of(light, paints, medium.waving, spare) else null
        spare = imagesBuffer
        imagesBuffer = next
        if (medium.waving || wasWaving) waveFrame.longValue = ticks
        if (light.lit || medium.waving) nextLightFrame()
    }

    private fun fire(
        p: Pending,
        t: Double,
    ) {
        val m = FieldTokens.Medium
        when (p.event) {
            FieldEvent.Tap -> {
                medium.wave(p.x, p.y, t, sign = 1.0)
            }

            FieldEvent.Release -> {
                medium.wave(p.x, p.y, t, sign = -1.0)
            }

            FieldEvent.Wake -> {
                medium.wave(p.x, p.y, t, amp = m.WAKE_AMPLITUDE, local = false, reach = m.WAKE_REACH)
            }

            FieldEvent.Pulse -> {
                medium.wave(p.x, p.y, t, amp = m.PULSE_AMPLITUDE, local = false, lam = m.PULSE_WAVELENGTH)
            }

            FieldEvent.Jolt -> {
                repeat(m.JOLT_COUNT) { k ->
                    medium.wave(p.x, p.y, t, lam = m.JOLT_WAVELENGTH, reach = m.JOLT_REACH, delay = k * m.JOLT_GAP_MS)
                }
            }

            FieldEvent.Swell -> {
                medium.wave(
                    p.x,
                    p.y,
                    t,
                    amp = m.SWELL_AMPLITUDE,
                    lam = m.SWELL_WAVELENGTH,
                    speed = m.SWELL_SPEED,
                    reach = m.SWELL_REACH,
                    local = false,
                )
            }
        }
    }

    internal fun lightPrims(): List<LightPrim> = prims.values.map { it.light() }

    private companion object {
        /** The engine's breathing timer: a frame every 50 ms while only the light moves. */
        const val BREATH_STEP_MS = 50L
    }
}
