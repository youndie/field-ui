package io.github.youndie.field.sample.bench

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.youndie.field.components.FieldList
import io.github.youndie.field.components.FieldNavItem
import io.github.youndie.field.components.FieldNavigationBar
import io.github.youndie.field.components.FieldSegmented
import io.github.youndie.field.components.FieldSlider
import io.github.youndie.field.components.FieldSwitch
import io.github.youndie.field.host.FieldHost
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.sample.FieldUiSample
import io.github.youndie.field.sample.SampleSection
import io.github.youndie.field.theme.FieldTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * B-57's scenes, shared by the phone's host (`:bench-android`), the browser and the iOS simulator: the floor; the
 * prototype's settings scene (a segmented bar, two switches, a slider, a panel, a navigation bar) idle and under a
 * tap, a drag and a swell; the control; the control's base for a host with no finger of its own; and the kit's
 * Selection page, idle and scrolled.
 */
enum class BenchScene {
    Blank,
    Breathe,
    Tap,
    Wake,
    Swell,
    Control,
    KitIdle,
    KitScroll,

    /** [Control] without its wait: the nested layer redrawn every frame. The control's base where taps do nothing. */
    Tick,

    /**
     * [KitScroll]'s finger on a page of plain text with no field, no light and no medium: the scroll path's own cost on
     * the host, against which the kit's scroll is read (the browser's scroll held half the frame rate, B-57).
     */
    PlainScroll,

    /**
     * A plain box that changes colour 15 times a second, the breath's rate, with no field: how many frames the host
     * draws for one invalidation (the simulator drew three for each breath, B-57).
     */
    PlainBlink,
}

/**
 * A finger as the host's platform delivers one, positions in window pixels. A host that cannot touch its own window
 * (the iOS simulator) passes [None]: its taps and drags do nothing, and the scenes that need them are left out.
 */
interface BenchFinger {
    fun press(
        x: Float,
        y: Float,
    )

    fun move(
        x: Float,
        y: Float,
    )

    fun lift()

    object None : BenchFinger {
        override fun press(
            x: Float,
            y: Float,
        ) {}

        override fun move(
            x: Float,
            y: Float,
        ) {}

        override fun lift() {}
    }
}

/** The control's known time, in a layer nested in another, as the field's own light layer is (research D17). */
const val BENCH_CONTROL_NS = 5_000_000L

/** B-05's cadences: a tap and its release every 400 ms (release after 120), a drag at 700 dp/s, a swell every 700 ms. */
private const val TAP_PERIOD_MS = 400L
private const val TAP_HOLD_MS = 120L
private const val DRAG_DP_PER_S = 700f
private const val SWELL_PERIOD_MS = 700L

/** The kit's scroll: a finger moving the page at this speed, reversing at each end of its travel. */
private const val SCROLL_DP_PER_S = 1_200f
private const val SCROLL_TRAVEL_DP = 600f

/** [BenchScene.PlainBlink]'s period: the breath's 15 frames a second. */
private const val BLINK_MS = 67L

/** Enough rows of [BenchScene.PlainScroll] for its finger's travel. */
private const val PLAIN_ROWS = 80

/** The control's wait where nothing moves the thread between cores: a spin by the monotonic clock. */
fun benchSpin() {
    val mark = TimeSource.Monotonic.markNow()
    val until = (BENCH_CONTROL_NS / 1_000_000.0).milliseconds
    @Suppress("ControlFlowWithEmptyBody")
    while (mark.elapsedNow() < until) {
    }
}

/**
 * One scene on the screen, under the kit's theme in its default (dark) mode.
 *
 * [wait] is the control's [BENCH_CONTROL_NS] (the phone sleeps it, B-57 amendment 2; elsewhere [benchSpin]).
 * [inHost] runs inside the scene's field host, for a host that reads it (the phone counts its ticks). [swell] sends
 * the medium's success event; a host without one leaves [BenchScene.Swell] out.
 */
@Composable
fun BenchSceneOf(
    scene: BenchScene,
    finger: BenchFinger,
    wait: () -> Unit = ::benchSpin,
    inHost: @Composable () -> Unit = {},
    swell: @Composable () -> (() -> Unit) = { {} },
) {
    when (scene) {
        BenchScene.PlainBlink -> PlainBlink()
        BenchScene.KitIdle, BenchScene.KitScroll, BenchScene.PlainScroll -> KitScene(scene, finger)
        else -> FieldTheme { SettingsScene(scene, finger, wait, inHost, swell) }
    }
}

/**
 * The prototype's settings scene (`R5-Medium`): five light sources — the segmented bar's selection, two switches on,
 * the panel's selected row, the navigation bar's selection — and the slider between them. Every scene but the floor
 * draws it; over it, a layer nested in a layer that only the control waits in.
 */
@Composable
private fun SettingsScene(
    scene: BenchScene,
    finger: BenchFinger,
    wait: () -> Unit,
    inHost: @Composable () -> Unit,
    swell: @Composable () -> (() -> Unit),
) {
    var segmented by remember { mutableStateOf(Rect.Zero) }
    var slider by remember { mutableStateOf(Rect.Zero) }
    var frame by remember { mutableLongStateOf(0L) }
    // The ground in the theme's colour: a host whose window is white (the simulator, the browser) drew the scene's
    // light text on white, while the phone's dark window hid that the scene never painted its ground.
    Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
        FieldHost(Modifier.fillMaxSize()) {
            inHost()
            if (scene != BenchScene.Blank) {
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
                Drive(scene, finger, { segmented }, { slider }, swell())
            }
        }
        val ticking = scene == BenchScene.Control || scene == BenchScene.Tick
        if (ticking) LaunchedEffect(Unit) { while (true) withFrameNanos { frame = it } }
        Box(Modifier.fillMaxSize().graphicsLayer { }) {
            Box(
                Modifier.fillMaxSize().graphicsLayer { }.drawBehind {
                    frame
                    if (scene == BenchScene.Control) wait()
                },
            )
        }
    }
}

@Composable
private fun PlainBlink() {
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(BLINK_MS)
            on = !on
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF0B1014))) {
        Box(
            Modifier
                .padding(48.dp)
                .fillMaxWidth()
                .height(120.dp)
                .background(if (on) Color(0xFF41C1ED) else Color(0xFF193E4C)),
        )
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
    scene: BenchScene,
    finger: BenchFinger,
    segmented: () -> Rect,
    slider: () -> Rect,
    swell: () -> Unit,
) {
    val dp = LocalDensity.current.density
    val segmentedNow by rememberUpdatedState(segmented)
    val sliderNow by rememberUpdatedState(slider)
    val swellNow by rememberUpdatedState(swell)
    LaunchedEffect(scene) {
        delay(300)
        when (scene) {
            BenchScene.Tap, BenchScene.Control -> {
                while (true) {
                    val r = segmentedNow()
                    // The middle item, already selected: the medium's impulses alone, as B-05's tap.
                    finger.press(r.center.x, r.center.y)
                    delay(TAP_HOLD_MS)
                    finger.lift()
                    delay(TAP_PERIOD_MS - TAP_HOLD_MS)
                }
            }

            BenchScene.Wake -> {
                val r = sliderNow()
                var x = r.left + 8f
                var dir = 1f
                finger.press(x, r.center.y)
                var last = 0L
                while (true) {
                    withFrameNanos { now ->
                        if (last != 0L) {
                            val px = DRAG_DP_PER_S * dp * (now - last) / 1e9f
                            x += px * dir
                            if (x > r.right - 8f || x < r.left + 8f) dir = -dir
                            finger.move(x.coerceIn(r.left + 8f, r.right - 8f), r.center.y)
                        }
                        last = now
                    }
                }
            }

            BenchScene.Swell -> {
                while (true) {
                    swellNow()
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
    scene: BenchScene,
    finger: BenchFinger,
) {
    var root by remember { mutableStateOf(Rect.Zero) }
    val density = LocalDensity.current.density
    Box(Modifier.fillMaxSize().onGloballyPositioned { root = it.boundsInWindow() }) {
        if (scene == BenchScene.PlainScroll) {
            Column(Modifier.fillMaxSize().background(Color(0xFF0B1014)).verticalScroll(rememberScrollState())) {
                repeat(PLAIN_ROWS) {
                    BasicText(
                        "Row $it — plain text on a plain ground",
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        style = TextStyle(color = Color(0xFFECEFF1), fontSize = 16.sp),
                    )
                }
            }
        } else {
            FieldUiSample(SampleSection.Selection)
        }
    }
    if (scene == BenchScene.KitScroll || scene == BenchScene.PlainScroll) {
        LaunchedEffect(Unit) {
            delay(300)
            val x = root.center.x
            val top = root.top + root.height * 0.35f
            val bottom = top + SCROLL_TRAVEL_DP * density * 0.6f
            var y = bottom
            var dir = -1f
            finger.press(x, y)
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        y += dir * SCROLL_DP_PER_S * density * (now - last) / 1e9f
                        if (y < top || y > bottom) {
                            // A lift and a fresh press at the far end: a finger, not a fling.
                            y = y.coerceIn(top, bottom)
                            finger.lift()
                            dir = -dir
                            finger.press(x, y)
                        } else {
                            finger.move(x, y)
                        }
                    }
                    last = now
                }
            }
        }
    }
}

/**
 * A run for a host that records frames itself (the browser, the simulator): each round takes the scenes in [order]
 * rotated by one more, a second to settle, then [seconds] measured. [onScene] hears `(scene, round)` when a window
 * opens and `(null, round)` when it closes, and [onDone] once at the end. The window is timed by a delay, not by
 * frames: a loop of `withFrameNanos` would ask for a frame every vsync and the host's recorder would time it.
 */
@Composable
fun BenchRun(
    order: List<BenchScene>,
    rounds: Int,
    seconds: Int,
    finger: BenchFinger,
    onScene: (BenchScene?, Int) -> Unit,
    onDone: () -> Unit,
    wait: () -> Unit = ::benchSpin,
) {
    val plan =
        remember(order, rounds) {
            (1..rounds).flatMap { r -> List(order.size) { i -> r to order[(i + r - 1) % order.size] } }
        }
    var at by remember { mutableIntStateOf(0) }
    val onSceneNow by rememberUpdatedState(onScene)
    val onDoneNow by rememberUpdatedState(onDone)
    if (at >= plan.size) {
        LaunchedEffect(Unit) { onDoneNow() }
        return
    }
    val (round, scene) = plan[at]
    key(at) {
        LaunchedEffect(Unit) {
            delay(1_000)
            onSceneNow(scene, round)
            delay(seconds * 1_000L)
            onSceneNow(null, round)
            finger.lift()
            at++
        }
        BenchSceneOf(scene, finger, wait)
    }
}
