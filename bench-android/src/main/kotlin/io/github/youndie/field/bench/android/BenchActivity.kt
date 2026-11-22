package io.github.youndie.field.bench.android

import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.FrameMetrics
import android.view.InputDevice
import android.view.MotionEvent
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.youndie.field.components.FieldList
import io.github.youndie.field.components.FieldNavItem
import io.github.youndie.field.components.FieldNavigationBar
import io.github.youndie.field.components.FieldSegmented
import io.github.youndie.field.components.FieldSlider
import io.github.youndie.field.components.FieldSwitch
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.sample.FieldUiSample
import io.github.youndie.field.sample.SampleSection
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlinx.coroutines.delay
import java.io.BufferedWriter
import java.io.File
import java.util.concurrent.locks.LockSupport

private const val TAG = "FieldBench"

/**
 * B-57's scenes, B-05's on the phone and on real components: the prototype's settings scene (a segmented bar, two
 * switches, a slider, a panel, a navigation bar), idle and under a tap, a drag and a swell; the floor; the control;
 * and the kit's own Selection page, idle and scrolled. Each round rotates the order by one.
 */
private enum class Scene { Blank, Breathe, Tap, Wake, Swell, Control, KitIdle, KitScroll }

private const val METRICS_HEADER =
    "scene,round,since_ns,vsync_ns,input_ns,animation_ns,layout_ns,draw_ns," +
        "sync_ns,command_ns,swap_ns,total_ns,gpu_ns,deadline_ns,first"

/** The control's known time, in a layer nested in another, as the field's own light layer is (research D17). */
private const val SPIN_NS = 5_000_000L

/** B-05's cadences: a tap and its release every 400 ms (release after 120), a drag at 700 dp/s, a swell every 700 ms. */
private const val TAP_PERIOD_MS = 400L
private const val TAP_HOLD_MS = 120L
private const val DRAG_DP_PER_S = 700f
private const val SWELL_PERIOD_MS = 700L

/** The kit's scroll: a finger moving the page at this speed, reversing at each end of its travel. */
private const val SCROLL_DP_PER_S = 1_200f
private const val SCROLL_TRAVEL_DP = 600f

/**
 * B-57's host. `bench`: [Scene]s for `rounds` of `seconds` each, Android's per-frame metrics into `metrics.csv` and a
 * line a scene into `scenes.csv`; it logs `DONE` when its files are closed. `kit`: the whole sample, to walk by finger
 * and photograph, in the `section` and `theme` asked for. `show`: one scene, for a look.
 */
class BenchActivity : ComponentActivity() {
    @Volatile private var scene = "start"

    @Volatile private var round = -1

    @Volatile private var since = 0L

    private var metrics: BufferedWriter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // The brief's target is 60 fps; the Pixel 6a's panel does 60 or 90.
        window.attributes = window.attributes.apply { preferredRefreshRate = 60f }
        when (intent.getStringExtra("mode") ?: "kit") {
            "bench" -> {
                bench(getExternalFilesDir(null)!!, intent.getStringExtra("commit") ?: "unknown")
            }

            "show" -> {
                setContent { SceneOf(Scene.valueOf(intent.getStringExtra("scene") ?: "Breathe"), Driver()) }
            }

            else -> {
                val section = SampleSection.valueOf(intent.getStringExtra("section") ?: "Actions")
                val mode = if (intent.getStringExtra("theme") == "light") FieldMode.Light else FieldMode.Dark
                setContent { FieldUiSample(section, mode) }
            }
        }
    }

    private fun header(
        out: BufferedWriter,
        commit: String,
    ) {
        val shown = display
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        out.appendLine(
            "# device: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT}",
        )
        out.appendLine("# build: ${Build.FINGERPRINT}")
        out.appendLine(
            "# display: ${shown?.mode?.physicalWidth}x${shown?.mode?.physicalHeight} at ${shown?.refreshRate} Hz, " +
                "density ${resources.displayMetrics.density}",
        )
        out.appendLine("# cores: ${Runtime.getRuntime().availableProcessors()}, debuggable: $debuggable")
        out.appendLine("# commit: $commit")
    }

    private fun thermal() = getSystemService(PowerManager::class.java).currentThermalStatus

    private fun bench(
        dir: File,
        commit: String,
    ) {
        val rounds = intent.getIntExtra("rounds", 5)
        val seconds = intent.getIntExtra("seconds", 10)
        val scenes = File(dir, "scenes.csv").bufferedWriter()
        header(scenes, commit)
        scenes.appendLine("# rounds: $rounds, seconds a scene: $seconds")
        scenes.appendLine("scene,round,frames,host_ticks,thermal_start,thermal_end")
        val out = File(dir, "metrics.csv").bufferedWriter()
        header(out, commit)
        metrics = out
        out.appendLine(METRICS_HEADER)
        val thread = HandlerThread("frame-metrics").apply { start() }
        val listener =
            Window.OnFrameMetricsAvailableListener { _, m, _ ->
                val line = metricsLine(m)
                synchronized(out) { metrics?.appendLine(line) }
            }
        window.addOnFrameMetricsAvailableListener(listener, Handler(thread.looper))
        val plan =
            (1..rounds).flatMap { r ->
                val order = Scene.entries
                List(order.size) { i -> r to order[(i + r - 1) % order.size] }
            }
        setContent {
            var at by remember { mutableIntStateOf(0) }
            if (at >= plan.size) {
                LaunchedEffect(Unit) {
                    window.removeOnFrameMetricsAvailableListener(listener)
                    synchronized(out) {
                        out.close()
                        metrics = null
                    }
                    scenes.close()
                    Log.i(TAG, "DONE")
                    finish()
                }
            } else {
                val (r, s) = plan[at]
                key(at) {
                    val t0 = thermal()
                    val driver = remember { Driver() }
                    LaunchedEffect(Unit) {
                        // A second for the scene to settle (its entrance, the first breath), then the measured window.
                        delay(1_000)
                        scene = s.name
                        round = r
                        since = System.nanoTime()
                        var frames = 0
                        val ticks0 = driver.ticks()
                        val end = since + seconds * 1_000_000_000L
                        while (System.nanoTime() < end) withFrameNanos { frames++ }
                        scenes.appendLine("${s.name},$r,$frames,${driver.ticks() - ticks0},$t0,${thermal()}")
                        scenes.flush()
                        scene = "between"
                        driver.release()
                        at++
                    }
                    SceneOf(s, driver)
                }
            }
        }
    }

    private fun metricsLine(m: FrameMetrics): String {
        val vsync = m.getMetric(FrameMetrics.VSYNC_TIMESTAMP)
        return "$scene,$round,${vsync - since},$vsync,${m.getMetric(FrameMetrics.INPUT_HANDLING_DURATION)}," +
            "${m.getMetric(FrameMetrics.ANIMATION_DURATION)},${m.getMetric(FrameMetrics.LAYOUT_MEASURE_DURATION)}," +
            "${m.getMetric(FrameMetrics.DRAW_DURATION)},${m.getMetric(FrameMetrics.SYNC_DURATION)}," +
            "${m.getMetric(FrameMetrics.COMMAND_ISSUE_DURATION)},${m.getMetric(FrameMetrics.SWAP_BUFFERS_DURATION)}," +
            "${m.getMetric(FrameMetrics.TOTAL_DURATION)},${m.getMetric(FrameMetrics.GPU_DURATION)}," +
            "${m.getMetric(FrameMetrics.DEADLINE)},${m.getMetric(FrameMetrics.FIRST_DRAW_FRAME)}"
    }

    /**
     * A finger, as the platform delivers one: [MotionEvent]s dispatched to the window's root view, so the kit's
     * components take them through the same input path a touch takes. Positions in window pixels.
     */
    inner class Driver {
        var ticks: () -> Long = { 0L }
        private var down = 0L
        private var at: Pair<Float, Float>? = null

        fun press(
            x: Float,
            y: Float,
        ) {
            down = SystemClock.uptimeMillis()
            at = x to y
            send(MotionEvent.ACTION_DOWN, x, y)
        }

        fun move(
            x: Float,
            y: Float,
        ) {
            if (at == null) return
            at = x to y
            send(MotionEvent.ACTION_MOVE, x, y)
        }

        fun lift() {
            val (x, y) = at ?: return
            send(MotionEvent.ACTION_UP, x, y)
            at = null
        }

        /** A finger still down when its scene ends is lifted, or the next scene starts under a held press. */
        fun release() = lift()

        private fun send(
            action: Int,
            x: Float,
            y: Float,
        ) {
            val e = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
            e.source = InputDevice.SOURCE_TOUCHSCREEN
            window.decorView.dispatchTouchEvent(e)
            e.recycle()
        }
    }
}

/** One scene on the screen, under the kit's theme in its default (dark) mode. */
@Composable
private fun SceneOf(
    scene: Scene,
    driver: BenchActivity.Driver,
) {
    when (scene) {
        Scene.KitIdle, Scene.KitScroll -> KitScene(scene, driver)
        else -> FieldTheme { SettingsScene(scene, driver) }
    }
}

/**
 * The prototype's settings scene (`R5-Medium`): five light sources — the segmented bar's selection, two switches on,
 * the panel's selected row, the navigation bar's selection — and the slider between them. Every scene but the floor
 * draws it; over it, a layer nested in a layer that only the control spins in.
 */
@Composable
private fun SettingsScene(
    scene: Scene,
    driver: BenchActivity.Driver,
) {
    var segmented by remember { mutableStateOf(Rect.Zero) }
    var slider by remember { mutableStateOf(Rect.Zero) }
    var frame by remember { mutableLongStateOf(0L) }
    Box(Modifier.fillMaxSize()) {
        FieldHost(Modifier.fillMaxSize()) {
            val host = LocalFieldHost.current
            driver.ticks = { host?.ticks ?: 0L }
            if (scene != Scene.Blank) {
                var seg by remember { mutableIntStateOf(1) }
                var wifi by remember { mutableStateOf(true) }
                var bluetooth by remember { mutableStateOf(true) }
                var level by remember { mutableFloatStateOf(0.6f) }
                var nav by remember { mutableIntStateOf(0) }
                Column(
                    Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    FieldSegmented(
                        listOf("Day", "Week", "Month"),
                        seg,
                        { seg = it },
                        Modifier.fillMaxWidth().onGloballyPositioned { segmented = it.boundsInWindow() },
                    )
                    SwitchRow("Wi-Fi", wifi) { wifi = it }
                    SwitchRow("Bluetooth", bluetooth) { bluetooth = it }
                    FieldSlider(
                        level,
                        { level = it },
                        Modifier.fillMaxWidth().onGloballyPositioned { slider = it.boundsInWindow() },
                    )
                    FieldList(
                        listOf("Network", "Sound", "Display"),
                        { it },
                        selected = { it == "Sound" },
                        onClick = {},
                    ) {
                        BasicText(
                            it,
                            Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp),
                            style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    FieldNavigationBar(
                        listOf(
                            FieldNavItem("Home", FieldIcons.Home),
                            FieldNavItem("Search", FieldIcons.Search),
                            FieldNavItem("Profile", FieldIcons.Person),
                        ),
                        nav,
                        { nav = it },
                    )
                }
                Drive(scene, driver, { segmented }, { slider }) {
                    host?.emit(FieldEvent.Swell, host.width / 2, host.height * 0.7)
                }
            }
        }
        if (scene == Scene.Control) LaunchedEffect(Unit) { while (true) withFrameNanos { frame = it } }
        Box(Modifier.fillMaxSize().graphicsLayer { }) {
            Box(
                Modifier.fillMaxSize().graphicsLayer { }.drawBehind {
                    frame
                    if (scene == Scene.Control) {
                        // The control: a known time, by the clock, slept rather than spun. A spin lifted the main
                        // thread from the A76 cores to the X1s and the frame's own work ran faster (B-57 amendment 2).
                        val until = System.nanoTime() + SPIN_NS
                        while (System.nanoTime() < until) LockSupport.parkNanos(until - System.nanoTime())
                    }
                },
            )
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    on: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicText(label, Modifier.weight(1f), style = FieldTheme.typography.body.copy(color = FieldTheme.colors.text))
        FieldSwitch(on, onChange)
    }
}

/** The scene's finger: taps on the segmented bar's selected item, a drag across the slider, or a swell. */
@Composable
private fun Drive(
    scene: Scene,
    driver: BenchActivity.Driver,
    segmented: () -> Rect,
    slider: () -> Rect,
    swell: () -> Unit,
) {
    val dp = LocalDensity.current.density
    LaunchedEffect(scene) {
        delay(300)
        when (scene) {
            Scene.Tap, Scene.Control -> {
                while (true) {
                    val r = segmented()
                    // The middle item, already selected: the medium's impulses alone, as B-05's tap.
                    driver.press(r.center.x, r.center.y)
                    delay(TAP_HOLD_MS)
                    driver.lift()
                    delay(TAP_PERIOD_MS - TAP_HOLD_MS)
                }
            }

            Scene.Wake -> {
                val r = slider()
                var x = r.left + 8f
                var dir = 1f
                driver.press(x, r.center.y)
                var last = 0L
                while (true) {
                    withFrameNanos { now ->
                        if (last != 0L) {
                            val px = DRAG_DP_PER_S * dp * (now - last) / 1e9f
                            x += px * dir
                            if (x > r.right - 8f || x < r.left + 8f) dir = -dir
                            driver.move(x.coerceIn(r.left + 8f, r.right - 8f), r.center.y)
                        }
                        last = now
                    }
                }
            }

            Scene.Swell -> {
                while (true) {
                    swell()
                    delay(SWELL_PERIOD_MS)
                }
            }

            else -> {}
        }
    }
}

/** The kit's Selection page, idle, or scrolled by a finger at [SCROLL_DP_PER_S], back and forth. */
@Composable
private fun KitScene(
    scene: Scene,
    driver: BenchActivity.Driver,
) {
    var root by remember { mutableStateOf(Rect.Zero) }
    val density = LocalDensity.current.density
    Box(Modifier.fillMaxSize().onGloballyPositioned { root = it.boundsInWindow() }) {
        FieldUiSample(SampleSection.Selection)
    }
    if (scene == Scene.KitScroll) {
        LaunchedEffect(Unit) {
            delay(300)
            val x = root.center.x
            val top = root.top + root.height * 0.35f
            val bottom = top + SCROLL_TRAVEL_DP * density * 0.6f
            var y = bottom
            var dir = -1f
            driver.press(x, y)
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        y += dir * SCROLL_DP_PER_S * density * (now - last) / 1e9f
                        if (y < top || y > bottom) {
                            // A lift and a fresh press at the far end: a finger, not a fling.
                            y = y.coerceIn(top, bottom)
                            driver.lift()
                            dir = -dir
                            driver.press(x, y)
                        } else {
                            driver.move(x, y)
                        }
                    }
                    last = now
                }
            }
        }
    }
}
