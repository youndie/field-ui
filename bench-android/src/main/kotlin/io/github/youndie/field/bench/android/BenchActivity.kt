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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.core.view.WindowCompat
import io.github.youndie.field.host.FieldEvent
import io.github.youndie.field.host.LocalFieldHost
import io.github.youndie.field.sample.FieldUiSample
import io.github.youndie.field.sample.SampleSection
import io.github.youndie.field.sample.bench.BENCH_CONTROL_NS
import io.github.youndie.field.sample.bench.BenchFinger
import io.github.youndie.field.sample.bench.BenchScene
import io.github.youndie.field.sample.bench.BenchSceneOf
import io.github.youndie.field.theme.FieldMode
import kotlinx.coroutines.delay
import java.io.BufferedWriter
import java.io.File
import java.util.concurrent.locks.LockSupport

private const val TAG = "FieldBench"

/** The phone's scenes, in the order of the first runs; each round rotates it by one. */
private val ORDER =
    listOf(
        BenchScene.Blank,
        BenchScene.Breathe,
        BenchScene.Tap,
        BenchScene.Wake,
        BenchScene.Swell,
        BenchScene.Control,
        BenchScene.KitIdle,
        BenchScene.KitScroll,
    )

private const val METRICS_HEADER =
    "scene,round,since_ns,vsync_ns,input_ns,animation_ns,layout_ns,draw_ns," +
        "sync_ns,command_ns,swap_ns,total_ns,gpu_ns,deadline_ns,first"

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
                setContent { SceneOf(BenchScene.valueOf(intent.getStringExtra("scene") ?: "Breathe"), Driver()) }
            }

            else -> {
                val section = SampleSection.valueOf(intent.getStringExtra("section") ?: "Actions")
                val mode = if (intent.getStringExtra("theme") == "light") FieldMode.Light else FieldMode.Dark
                setContent {
                    // Edge to edge, the system bars lie over the kit's ground: their icons follow its theme, or a
                    // light theme showed white icons on a light ground (B-57).
                    FieldUiSample(section, mode, onModeChange = { m ->
                        WindowCompat.getInsetsController(window, window.decorView).apply {
                            isAppearanceLightStatusBars = m == FieldMode.Light
                            isAppearanceLightNavigationBars = m == FieldMode.Light
                        }
                    })
                }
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
        // `scenes`: a comma-separated subset, for a run that needs only some (an A/B of one change).
        val order = intent.getStringExtra("scenes")?.split(',')?.map(BenchScene::valueOf) ?: ORDER
        val plan =
            (1..rounds).flatMap { r ->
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
    inner class Driver : BenchFinger {
        var ticks: () -> Long = { 0L }
        private var down = 0L
        private var at: Pair<Float, Float>? = null

        override fun press(
            x: Float,
            y: Float,
        ) {
            down = SystemClock.uptimeMillis()
            at = x to y
            send(MotionEvent.ACTION_DOWN, x, y)
        }

        override fun move(
            x: Float,
            y: Float,
        ) {
            if (at == null) return
            at = x to y
            send(MotionEvent.ACTION_MOVE, x, y)
        }

        override fun lift() {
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

/** One scene of the shared bench (`sample`'s `BenchScenes.kt`), with the phone's wait, tick counter and swell. */
@Composable
private fun SceneOf(
    scene: BenchScene,
    driver: BenchActivity.Driver,
) {
    BenchSceneOf(
        scene,
        driver,
        wait = {
            // The control: a known time, by the clock, slept rather than spun. A spin lifted the main thread from the
            // A76 cores to the X1s and the frame's own work ran faster (B-57 amendment 2).
            val until = System.nanoTime() + BENCH_CONTROL_NS
            while (System.nanoTime() < until) LockSupport.parkNanos(until - System.nanoTime())
        },
        inHost = {
            val host = LocalFieldHost.current
            driver.ticks = { host?.ticks ?: 0L }
        },
        swell = {
            val host = LocalFieldHost.current
            { host?.emit(FieldEvent.Swell, host.width / 2, host.height * 0.7) }
        },
    )
}
