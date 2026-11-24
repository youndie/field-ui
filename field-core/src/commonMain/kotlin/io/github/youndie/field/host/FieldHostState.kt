package io.github.youndie.field.host

import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.draw.LightImages
import io.github.youndie.field.engine.FieldLight
import io.github.youndie.field.engine.FieldMedium
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.engine.FieldVisible
import io.github.youndie.field.engine.LightPrim
import io.github.youndie.field.theme.FieldAccent
import io.github.youndie.field.theme.FieldColors
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.tokens.FieldTokens
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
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
 * What a node's ancestors cut off its bounds on each side, dp (B-110). [all]: nothing of it is on screen.
 */
internal data class FieldTrims(
    val left: Double,
    val top: Double,
    val right: Double,
    val bottom: Double,
) {
    /** Less than a hundredth of a dp on every side: rounding, not a clip. */
    val none: Boolean get() = maxOf(left, top, right, bottom) < 0.01

    /** The part of the rectangle [x], [y], [w], [h] left on screen. */
    fun of(
        x: Double,
        y: Double,
        w: Double,
        h: Double,
    ): FieldVisible =
        if (this === all) {
            FieldVisible(x, y, x, y)
        } else {
            FieldVisible(x + left, y + top, x + w - right, y + h - bottom)
        }

    companion object {
        val all = FieldTrims(Double.POSITIVE_INFINITY, 0.0, 0.0, 0.0)
    }
}

/**
 * A primitive a component has put on the field, in the host's coordinates (dp). [update] replaces it whenever
 * the component's geometry or state changes; [dispose] takes it off.
 */
internal class FieldPrimHandle internal constructor(
    private val host: FieldHostState,
    private val key: Any,
    private val layer: FieldLayer?,
) {
    fun update(prim: FieldPrim) = host.put(key, prim, layer)

    fun dispose() = host.remove(key)
}

/**
 * One light of the host: the light's buffer and the images drawn from it. The page has one; each overlay with a
 * source in it has its own (B-91).
 */
private class LightLayer(
    light: FieldLight,
) {
    /** The buffer the images on screen were drawn from; a breath filled off the main thread swaps it (B-88). */
    var light: FieldLight = light
        private set

    var images: LightImages? = null

    /**
     * The images of the fill before last, written into by the next tick's where the platform can (B-86). Two fills
     * old, not one: every draw that reads the images reads the light's frame and has been recorded again since, and
     * the render thread has drawn the frame that held them.
     */
    var spare: LightImages? = null
        private set

    /** The second buffer and the images a breath off the main thread drew from it, until [swap] shows them (B-88). */
    private var back: FieldLight? = null
    private var backImages: LightImages? = null

    /**
     * Fills the light from [sources] and draws its images, with the wave's image while [waving], into the images
     * [into] names: the spare ones, the current ones or fresh ones.
     */
    fun fill(
        sources: List<LightPrim>,
        ct: Double,
        medium: FieldMedium,
        paints: FieldPaints,
        waving: Boolean,
        into: Into,
    ) {
        light.fill(sources, ct, medium)
        val target =
            when (into) {
                Into.Spare -> spare
                Into.Current -> images
                Into.Fresh -> null
            }
        val next = if (light.lit || waving) LightImages.of(light, paints, waving, target) else null
        // Written over in place, the images no draw has held keep the spare as it was; otherwise they rotate.
        if (into != Into.Current) spare = images
        images = next
    }

    /**
     * Fills the second buffer and draws its images into [target], off the main thread (B-88). It touches nothing the
     * main thread reads meanwhile: [target] is the spare taken on the main thread when the breath was stamped, two
     * fills old, and a refill there in the meantime makes fresh images and lets that spare go.
     */
    fun fillBack(
        sources: List<LightPrim>,
        ct: Double,
        medium: FieldMedium,
        paints: FieldPaints,
        target: LightImages?,
    ) {
        val b = back ?: FieldLight(light.width, light.height).also { back = it }
        b.fill(sources, ct, medium)
        backImages = if (b.lit) LightImages.of(b, paints, false, target) else null
    }

    /** Shows what [fillBack] drew, on the main thread: the buffers change places and the images rotate as a tick's. */
    fun swap() {
        val filled = back ?: return
        back = light
        light = filled
        spare = images
        images = backImages
        backImages = null
    }

    /** Lets go of what [fillBack] drew: the sources changed while it ran, and the main thread has filled afresh. */
    fun dropBack() {
        backImages = null
    }
}

/** Which images a fill on the main thread draws into (B-116). */
private enum class Into {
    /** The fill before last's: two fills old, no draw holds them any more (B-86); the images then rotate. */
    Spare,

    /** The current ones, written over: filled since the last draw and handed to none, so nothing holds them. */
    Current,

    /** New ones: the spare is a breath's target off the main thread just now (B-88). */
    Fresh,
}

/** One light's fill as the main thread planned it (B-88): what it emits from and over which medium. */
private class LightFill(
    val layer: LightLayer,
    val sources: List<LightPrim>,
    val medium: FieldMedium,
    val waving: Boolean,
    val target: LightImages?,
)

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
    private var page = LightLayer(FieldLight(1.0, 1.0))

    /**
     * The overlays' own lights (B-91), each from the sources inside it alone; only those with a source in them. A
     * shape in an overlay takes its light from here, never the page's: the page's light stops at an overlay's surface
     * as at an opaque sheet.
     */
    private val overlays = LinkedHashMap<FieldLayer, LightLayer>()

    /** The overlay each primitive put in one stands in. */
    private val layerOf = HashMap<Any, FieldLayer>()

    /** The scrimmed overlays open, in the order they opened (B-98). */
    private val scrims = ArrayList<FieldLayer>()

    /**
     * Whose the medium is (B-98, tokens.json `layers.medium`): the scrimmed overlay opened last, or the page (`null`).
     * Only that layer's waves enter it and only that layer's shapes read it; the page under a scrim reads none.
     */
    val mediumLayer: FieldLayer? get() = scrims.lastOrNull()

    /** A medium nothing waves in: what the light of a layer that does not own the medium is filled over. */
    private val stillMedium = FieldMedium(1.0, 1.0)

    /**
     * The page's light — every source's, an overlay's included — as the sources stand now: refilled first if a source
     * has changed since the last fill (B-90).
     */
    val light: FieldLight get() = page.light.also { show() }

    var coordinates: LayoutCoordinates? = null

    /**
     * What an Escape that nothing focused took lets go (B-102): the overlays without a scrim that can be dismissed —
     * a snackbar — the one added last first. A modal overlay takes its own Escape before it gets here.
     */
    val escapes: MutableList<() -> Unit> = ArrayList()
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

    /**
     * The page's light's and the medium's low-resolution images as the sources stand now; `null` while nothing is lit
     * or waving. Read by drawing: a source changed since the last tick is refilled here, once, in the frame it changed.
     */
    val images: LightImages? get() = show().let { page.images }

    /**
     * The light image a shape in [layer] takes — the page's for `null`, else that overlay's own — or `null` where that
     * light is dark.
     */
    fun lightImage(layer: FieldLayer?): ImageBitmap? {
        show()
        val l = if (layer == null) page else overlays[layer] ?: return null
        return if (l.light.lit) l.images?.light else null
    }

    /** Whether a shape in [layer] (`null`: the page) reads the medium: only the layer that owns it does (B-98). */
    fun readsMedium(layer: FieldLayer?): Boolean = layer?.mediumLayer === mediumLayer

    /**
     * The medium's brightness image a shape in [layer] draws, or `null` while nothing waves or where the layer does
     * not read the medium (B-98). It is drawn from the light of the layer that owns the medium, the page's or the
     * scrimmed overlay's.
     */
    fun waveImage(layer: FieldLayer?): ImageBitmap? {
        show()
        if (!medium.waving || !readsMedium(layer)) return null
        val owner = mediumLayer ?: return page.images?.wave
        return overlays[owner]?.images?.wave
    }

    /**
     * A scrimmed overlay [layer] opened (B-98): the medium is its own from now on. What waved on the page is dropped —
     * the page under a scrim reads no medium, and its waves must not move the overlay's shapes.
     */
    fun open(layer: FieldLayer) {
        val before = mediumLayer
        scrims += layer
        if (mediumLayer !== before) handOver()
    }

    /**
     * A scrimmed overlay [layer] gone (B-98): its waves go with it, and the medium returns to the layer under it.
     */
    fun close(layer: FieldLayer) {
        val before = mediumLayer
        if (scrims.remove(layer) && mediumLayer !== before) handOver()
    }

    /** The medium passed to another layer: emptied now, every contour and light that read it redrawn still. */
    private fun handOver() {
        medium.clear()
        pending.clear()
        medium.fill(nowMs)
        nextWaveFrame()
        relight()
        wake.trySend(Unit)
    }

    /**
     * A source appeared, left or changed its emission since the light was last filled (B-90): the light is filled
     * again before it is next drawn, in the frame the change was composed or laid out, not at the next tick.
     */
    private var stale = false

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
        page = LightLayer(FieldLight(widthDp, heightDp))
        generation++
        overlays.clear()
        // The new medium holds nothing, as the old one is dropped: every contour is drawn still again.
        nextWaveFrame()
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

    /**
     * How much of [child]'s own bounds its ancestors cut off on each side, dp, or `null` when they cut nothing (B-110):
     * a column scrolled under a header clips a source, which then emits only from what is left. Measured in the
     * child's own root, so a popup's child is clipped by the popup's layouts. [FieldTrims.all] when nothing is left.
     */
    fun trimsOf(child: LayoutCoordinates): FieldTrims? {
        if (!child.isAttached) return null
        val root = root(child)
        val whole = root.localBoundingBoxOf(child, clipBounds = false)
        val shown = root.localBoundingBoxOf(child, clipBounds = true)
        if (shown.width <= 0f || shown.height <= 0f) return FieldTrims.all
        val d = density.density
        val t =
            FieldTrims(
                ((shown.left - whole.left) / d).toDouble(),
                ((shown.top - whole.top) / d).toDouble(),
                ((whole.right - shown.right) / d).toDouble(),
                ((whole.bottom - shown.bottom) / d).toDouble(),
            )
        return if (t.none) null else t
    }

    private fun root(c: LayoutCoordinates): LayoutCoordinates {
        var r = c
        while (true) r = r.parentLayoutCoordinates ?: return r
    }

    /** A handle for one primitive; [layer] is the overlay it stands in, `null` on the page (B-91). */
    fun register(
        key: Any = Any(),
        layer: FieldLayer? = null,
    ): FieldPrimHandle = FieldPrimHandle(this, key, layer)

    internal fun put(
        key: Any,
        prim: FieldPrim,
        layer: FieldLayer? = null,
    ) {
        val before = prims.put(key, prim)
        if (layer != null) layerOf[key] = layer
        // A source that appears, leaves or changes its emission is lit or put out in the frame it changed, breathing or
        // asleep: lit at the next tick, a source switched at once came a frame late, and one switched off with nothing
        // else to wake the clock left its light for good (B-90).
        // A source that moves or resizes — scrolled with its column, a knob dragged, a bar sliding to its tab — is
        // refilled the same way, before this frame is drawn: woken for the next tick, the light was drawn from places a
        // frame or more old and trailed a fast source by tens of dp (B-85, B-116).
        if (glowChanged(before, prim) || (before != null && emits(prim) && moved(before, prim))) relight()
        // A source that appears or goes out wakes the clock, which breathes while anything is lit.
        if (before == null || emits(before) != emits(prim)) wake.trySend(Unit)
    }

    internal fun remove(key: Any) {
        val before = prims.remove(key)
        layerOf.remove(key)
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
        generation++
        nextLightFrame()
    }

    /**
     * Changes whenever the main thread refills the light or replaces its buffers: a breath filled off the main thread
     * from an older plan is let go rather than shown over a fresher fill (B-88).
     */
    private var generation = 0L

    /**
     * Advances [lightFrame] from a plain counter: a put runs inside placement, and reading the state there would
     * make every breath lay the page out again.
     */
    private fun nextLightFrame() {
        lightFrame.longValue = ++lightFrames
    }

    private var lightFrames = 0L

    /**
     * The light filled again from the sources as they stand, at the last tick's breath and medium, into images no draw
     * holds (B-116): over the current ones if no draw has been handed them yet (a tick's this very frame, B-86), else
     * into the spare ones as a tick does, and into fresh ones only while a breath fills the spare off the main thread.
     */
    private fun refresh() {
        if (!stale) return
        stale = false
        val into =
            when {
                !shown -> Into.Current
                filling -> Into.Fresh
                else -> Into.Spare
            }
        if (into == Into.Fresh) fresh++
        fillLights(into)
    }

    /** The light as the sources stand, for a draw: refilled if stale, its images then held by that draw. */
    private fun show() {
        refresh()
        shown = true
    }

    /**
     * Whether a draw has been handed the current images since they were filled (B-116). A refill before any has is
     * written over them; after, into the spare ones, as a tick's.
     */
    private var shown = false

    /** Whether a breath is being filled off the main thread into the spare images (B-88). */
    private var filling = false

    /** How many refills drew fresh images, for a test: a moving source must not make one a frame (B-116). */
    internal var fresh = 0
        private set

    /**
     * The page's light from every source, and each overlay's from its own (B-91). The medium raises only the light of
     * the layers that read it, and its image is drawn with the light of the layer that owns it (B-98): the page's, or a
     * scrimmed overlay's, which has a light for that even with no source in it.
     */
    private fun fillLights(into: Into) {
        for (f in plan()) f.layer.fill(f.sources, ct, f.medium, paints, f.waving, into)
        shown = false
    }

    /** Every light to fill and from what, on the main thread: the overlays' lights kept to the layers with a source. */
    private fun plan(): List<LightFill> {
        val owner = mediumLayer
        val waving = medium.waving
        val fills = ArrayList<LightFill>(1 + overlays.size)
        val pageMedium = if (owner == null) medium else stillMedium
        fills += LightFill(page, lightPrims(), pageMedium, waving && owner == null, page.spare)
        if (layerOf.isEmpty() && owner == null) {
            overlays.clear()
            return fills
        }
        val sources = LinkedHashMap<FieldLayer, MutableList<LightPrim>>()
        if (owner != null && waving) sources[owner] = ArrayList()
        for ((key, layer) in layerOf) {
            val p = prims[key] ?: continue
            if (emits(p)) sources.getOrPut(layer) { ArrayList() } += p.emitted()
        }
        overlays.keys.retainAll(sources.keys)
        for ((layer, list) in sources) {
            val reads = layer.mediumLayer === owner
            val light = overlays.getOrPut(layer) { LightLayer(FieldLight(width, height)) }
            fills += LightFill(light, list, if (reads) medium else stillMedium, waving && layer === owner, light.spare)
        }
        return fills
    }

    val registered: Collection<FieldPrim> get() = prims.values

    /**
     * Sends [event] from ([x], [y]) in the host's coordinates, dp, from a shape in [layer] (`null`: the page). Under
     * reduced motion nothing is sent, and nor is a wave from a layer that does not own the medium: the page under a
     * scrim, whose waves would move the overlay's shapes (B-98).
     */
    fun emit(
        event: FieldEvent,
        x: Double,
        y: Double,
        layer: FieldLayer? = null,
    ) {
        if (reducedMotion || !readsMedium(layer)) return
        pending += Pending(event, x, y)
        wake.trySend(Unit)
    }

    private fun emits(p: FieldPrim): Boolean {
        if (p.vis?.hidden == true) return false
        val l = p.emitted()
        val e = l.e ?: maxOf(l.s, l.p)
        return e > 0.01 && (p.al == null || p.al >= 0.05)
    }

    /**
     * What the light reads of [this], its strength multiplied by its shape's opacity (B-98, tokens.json `layers.light`;
     * the designer's 44): a source fading with its sheet fades its light with it. The engine's `light` emits at full
     * strength from `al` 0.05 on, a threshold the designer calls the prototype's simplification; its threshold is kept.
     */
    private fun FieldPrim.emitted(): LightPrim {
        val l = light().shown(vis)
        val a = al ?: return l
        if (a >= 1.0) return l
        return l.copy(e = (e ?: maxOf(s ?: 0.0, p ?: 0.0)) * a)
    }

    /**
     * What of [this] a source shows (B-110): its rectangle cut to [vis], so a source half under a header emits from
     * its visible half, and one wholly under it from nothing.
     */
    private fun LightPrim.shown(vis: FieldVisible?): LightPrim {
        if (vis == null) return this
        if (vis.hidden) return copy(e = 0.0)
        val left = maxOf(x, vis.left)
        val top = maxOf(y, vis.top)
        val right = minOf(x + w, vis.right)
        val bottom = minOf(y + h, vis.bottom)
        if (right <= left || bottom <= top) return copy(e = 0.0)
        return copy(x = left, y = top, w = right - left, h = bottom - top)
    }

    private fun moved(
        a: FieldPrim,
        b: FieldPrim,
    ): Boolean = a.x != b.x || a.y != b.y || a.w != b.w || a.h != b.h || a.vis != b.vis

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
                val worker = breathWorker
                if (worker != null && breathOnly()) breathOff(worker) else withFrameMillis { tick(it) }
            } else {
                // Asleep. The next frame after a wake-up starts the breathing clock afresh, as the engine's does.
                lastMs = -1
                if (anySource()) withFrameMillis { tick(it) }
                wake.receive()
            }
        }
    }

    /**
     * Where a breath's fill runs (B-88): `null` on the main thread, in the frame, as every other tick; otherwise on this
     * context, the main thread taking the finished images for the next frame. A breath alone moves only the light, and
     * its fill and images are most of a breathing frame's work on a phone.
     */
    internal var breathWorker: CoroutineContext? = platformBreathWorker()

    /** Nothing but the light moves: no impulse waits and none lives, so the medium is still and the fill reads none. */
    private fun breathOnly(): Boolean = pending.isEmpty() && medium.live.isEmpty() && !medium.waving

    /**
     * One breath with its fill on [worker] (B-88): stamped in the frame as [tick] stamps one, filled into each light's
     * second buffer off the main thread, and shown by the next frame, the light one frame behind its sources. A
     * source that changed meanwhile has been refilled on the main thread, and the breath is let go.
     */
    internal suspend fun breathOff(worker: CoroutineContext) {
        val fills =
            withFrameMillis {
                stamp(it)
                stale = false
                plan()
            }
        val planned = generation
        val c = ct
        val p = paints
        filling = true
        try {
            withContext(worker) { for (f in fills) f.layer.fillBack(f.sources, c, f.medium, p, f.target) }
        } finally {
            filling = false
        }
        if (planned != generation) {
            for (f in fills) f.layer.dropBack()
            return
        }
        for (f in fills) f.layer.swap()
        shown = false
        if (page.light.lit) nextLightFrame()
    }

    /** One frame of the engine's `frame(t)`: impulses stamped, the dead pruned, the medium and the light filled. */
    internal fun tick(frameMs: Long) {
        val wasWaving = stamp(frameMs)
        stale = false
        fillLights(Into.Spare)
        if (medium.waving || wasWaving) nextWaveFrame()
        if (page.light.lit || medium.waving) nextLightFrame()
    }

    /** A tick's time and the medium's: impulses fired, the dead pruned, the breath advanced; whether it waved before. */
    private fun stamp(frameMs: Long): Boolean {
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
        return wasWaving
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

    internal fun lightPrims(): List<LightPrim> = prims.values.map { it.emitted() }

    /** Advances [waveFrame] from a counter of its own: a hand-over between ticks must change it too. */
    private fun nextWaveFrame() {
        waveFrame.longValue = ++waveFrames
    }

    private var waveFrames = 0L

    private companion object {
        /** The engine's breathing timer: a frame every 50 ms while only the light moves. */
        const val BREATH_STEP_MS = 50L
    }
}
