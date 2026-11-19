package io.github.youndie.field.bench

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.youndie.field.draw.FieldPaints
import io.github.youndie.field.draw.LightImages
import io.github.youndie.field.draw.StillPaths
import io.github.youndie.field.draw.paintField
import io.github.youndie.field.engine.FieldLight
import io.github.youndie.field.engine.FieldMedium
import io.github.youndie.field.engine.goldens.SCENE_BRIGHT_SIGN_DARK
import io.github.youndie.field.engine.goldens.SCENE_PRIMS
import io.github.youndie.field.engine.goldens.SCENE_THEME_DARK
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import kotlin.math.ceil

/*
 * B-05: the frame's cost of the field on the desktop JVM (research D10).
 *
 *   ./gradlew :field-core:frameBench --args="$(git rev-parse --short HEAD)" > logs/b-05/<date>-desktop.log
 *
 * The prototype's own scene (`R5-Medium`, 33 primitives, five of them light sources) at 390 × 844 dp, scale 2,
 * drawn by the port, frame after frame on one thread with a simulated clock at 60 Hz:
 *
 *   compute   the events, `prune`, `fill`, the light's `fill` and its two images
 *   record    the scene painted through Compose's `CanvasDrawScope` into a Skia picture: the work the main
 *             thread does in a draw lambda
 *   raster    that picture drawn into a CPU raster surface of 780 × 1688 px: Skia's work on a machine with no
 *             GPU, an upper bound of what the render thread does on one with a GPU; reported, not judged
 *
 * Headless on purpose: in a real window on this Mac the display link delivered a frame every 310 ms whenever the
 * window was not frontmost, and a 1.000 ms control read as 5.7 ms (the first run of this bench, logs/b-05).
 *
 * Scenarios, each 3 s of warm-up and 8 s measured (simulated):
 *
 *   breathe   no impulse; a frame every 50 ms, as the engine's breathing timer
 *   breathe-light-layer   the same, recording only the light, as a layer of its own over a still scene would
 *   tap       a tap and its release every 400 ms (local impulses, sign +1, −1 after 120 ms)
 *   wake      a drag: a wake impulse every 14 dp at 700 dp/s, back and forth across the slider
 *   swell     a swell every 700 ms
 *   control   tap, with a busy wait of exactly 1.000 ms added to compute: the reading must rise by about 1 ms,
 *             or the harness does not see what it claims to (cmp-ui-library §2)
 *
 * Thresholds, written before the first number (B-05): p95 of compute + record under 2 ms a frame during a wave,
 * under 0.5 ms while breathing.
 */

private class Scenario(
    val name: String,
    val cadenceMs: Double,
    val control: Boolean = false,
    val lightOnly: Boolean = false,
    val events: (medium: FieldMedium, tMs: Double, lastMs: Double) -> Unit,
)

private fun crossed(
    last: Double,
    t: Double,
    period: Double,
): Boolean = last >= 0 && (t / period).toLong() != (last / period).toLong()

private fun tapEvents(
    m: FieldMedium,
    t: Double,
    last: Double,
) {
    if (crossed(last, t, 400.0)) m.wave(195.0, 232.0, t, sign = 1.0)
    if (crossed(last - 120, t - 120, 400.0)) m.wave(195.0, 232.0, t, sign = -1.0)
}

private val SCENARIOS =
    listOf(
        Scenario("breathe", 50.0) { _, _, _ -> },
        Scenario("breathe-light-layer", 50.0, lightOnly = true) { _, _, _ -> },
        Scenario("tap", 1000.0 / 60) { m, t, last -> tapEvents(m, t, last) },
        Scenario("wake", 1000.0 / 60) { m, t, last ->
            // 700 dp/s over the slider's 358 dp, an impulse each time the finger has moved 14 dp.
            val step = 14.0 / 700.0 * 1000
            var k = if (last < 0) ceil(t / step) else ceil(last / step)
            while (k * step <= t) {
                val phase = (k * step / 1000 * 700) % 716
                val x = 16 + if (phase < 358) phase else 716 - phase
                m.wave(x, 364.0, k * step, amp = 0.35, local = false, reach = 90.0)
                k++
            }
        },
        Scenario("swell", 1000.0 / 60) { m, t, last ->
            if (crossed(
                    last,
                    t,
                    700.0,
                )
            ) {
                m.wave(195.0, 610.0, t, amp = 0.9, lam = 80.0, speed = 540.0, reach = 320.0, local = false)
            }
        },
        Scenario("control", 1000.0 / 60, control = true) { m, t, last -> tapEvents(m, t, last) },
    )

private class Samples {
    val compute = ArrayList<Long>()
    val record = ArrayList<Long>()
    val raster = ArrayList<Long>()
    val medium = ArrayList<Long>()
    val light = ArrayList<Long>()
    val images = ArrayList<Long>()
}

private fun p(
    xs: List<Long>,
    q: Double,
): Double = if (xs.isEmpty()) Double.NaN else xs.sorted()[((xs.size - 1) * q).toInt()] / 1e6

private fun busyWait(ns: Long) {
    val end = System.nanoTime() + ns
    while (System.nanoTime() < end) {
        // spin
    }
}

fun main(args: Array<String>) {
    val label = args.firstOrNull() ?: "dev"
    val paints = SCENE_THEME_DARK.let { FieldPaints(it[0], it[1], it[2], it[3], it[4], it[5], SCENE_BRIGHT_SIGN_DARK) }
    val lightPrims = SCENE_PRIMS.map { it.light() }
    val scope = CanvasDrawScope()
    val surface = Surface.makeRasterN32Premul(780, 1688)
    val results = LinkedHashMap<String, Samples>()
    println(
        "B-05 frame bench, build $label, ${System.getProperty(
            "os.name",
        )} ${System.getProperty("os.version")} ${System.getProperty("os.arch")}, " +
            "Java ${System.getProperty("java.version")}, ${Runtime.getRuntime().availableProcessors()} CPUs",
    )
    for (sc in SCENARIOS) {
        val medium = FieldMedium(390.0, 844.0)
        val light = FieldLight(390.0, 844.0)
        val still = StillPaths()
        val s = Samples()
        var t = 0.0
        var last = -1.0
        var ct = 0.0
        while (t <= 11_000) {
            val c0 = System.nanoTime()
            sc.events(medium, t, last)
            medium.prune(t)
            val m0 = System.nanoTime()
            medium.fill(t)
            val m1 = System.nanoTime()
            if (last >= 0) ct += (t - last) / 1000
            light.fill(lightPrims, ct, medium)
            val m2 = System.nanoTime()
            val images = LightImages.of(light, paints, medium.waving)
            val m3 = System.nanoTime()
            if (sc.control) busyWait(1_000_000)
            val c1 = System.nanoTime()
            val recorder = PictureRecorder()
            val canvas = recorder.beginRecording(Rect.makeWH(780f, 1688f)).asComposeCanvas()
            scope.draw(Density(2f), LayoutDirection.Ltr, canvas, Size(780f, 1688f)) {
                scale(2f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                    paintField(SCENE_PRIMS, medium, light, images, paints, still = still, lightOnly = sc.lightOnly)
                }
            }
            val picture = recorder.finishRecordingAsPicture()
            val c2 = System.nanoTime()
            surface.canvas.drawPicture(picture)
            surface.flushAndSubmit()
            val c3 = System.nanoTime()
            if (t > 3_000) {
                s.compute += c1 - c0
                s.record += c2 - c1
                s.raster += c3 - c2
                s.medium += m1 - m0
                s.light += m2 - m1
                s.images += m3 - m2
            }
            last = t
            t += sc.cadenceMs
        }
        results[sc.name] = s
    }
    report(results)
}

private fun report(results: Map<String, Samples>) {
    println()
    println(
        "| Scenario | frames | medium p50 | light p50 | images p50 | compute p50 | compute p95 | record p50 | record p95 | work p95 | raster p50 | raster p95 |",
    )
    println("|---|---|---|---|---|---|---|---|---|---|---|---|")
    val work = HashMap<String, Double>()
    for ((name, s) in results) {
        val w = s.compute.indices.map { s.compute[it] + s.record[it] }
        work[name] = p(w, 0.95)
        println(
            "| $name | ${s.compute.size} | %.3f | %.3f | %.3f | %.3f | %.3f | %.3f | %.3f | %.3f | %.3f | %.3f |"
                .format(
                    p(s.medium, 0.5),
                    p(s.light, 0.5),
                    p(s.images, 0.5),
                    p(s.compute, 0.5),
                    p(s.compute, 0.95),
                    p(s.record, 0.5),
                    p(s.record, 0.95),
                    work[name],
                    p(s.raster, 0.5),
                    p(s.raster, 0.95),
                ),
        )
    }
    val rise = (work["control"] ?: Double.NaN) - (work["tap"] ?: Double.NaN)
    println()
    println(
        "control: work p95 rose by %.3f ms over tap for a 1.000 ms busy wait — %s".format(
            rise,
            if (rise in 0.8..1.3) "the harness sees it" else "THE HARNESS DOES NOT SEE IT",
        ),
    )
    val wave = listOf("tap", "wake", "swell").maxOf { work[it] ?: Double.NaN }
    for (name in listOf("breathe", "breathe-light-layer")) {
        val breathe = work[name] ?: Double.NaN
        println("verdict: $name p95 %.3f ms against 0.5 — %s".format(breathe, if (breathe < 0.5) "green" else "red"))
    }
    println("verdict: worst wave p95 %.3f ms against 2 — %s".format(wave, if (wave < 2.0) "green" else "red"))
}
