package io.github.youndie.field.sample

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import io.github.youndie.field.sample.bench.BenchFinger
import io.github.youndie.field.sample.bench.BenchRun
import io.github.youndie.field.sample.bench.BenchScene
import io.github.youndie.field.sample.bench.BenchSceneOf
import io.github.youndie.field.theme.FieldMode
import kotlinx.browser.document
import kotlinx.browser.window

/**
 * The sample in a browser: the same `FieldUiSample` as the desktop window. B-57's query parameters: `section` and
 * `theme=light` open the kit there; `show=<scene>` puts one bench scene on the page; `bench=<scene,…>` runs them for
 * `rounds` of `seconds` (`finger=none`: with no touches, as on the simulator), marking each window in `globalThis.benchScene` for `scripts/browser-bench.mjs`, which times
 * the frames and moves the finger.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val query = parseQuery(window.location.search)
    ComposeViewport(document.body!!) {
        val bench = query["bench"]
        val show = query["show"]
        when {
            bench != null -> {
                BenchRun(
                    order = bench.split(',').map(BenchScene::valueOf),
                    rounds = query["rounds"]?.toInt() ?: 3,
                    seconds = query["seconds"]?.toInt() ?: 10,
                    finger = if (query["finger"] == "none") BenchFinger.None else BrowserFinger,
                    onScene = { scene, round -> benchMark(scene?.name ?: "", round) },
                    onDone = { benchDone() },
                    wait = { benchSleep(5.0) },
                )
            }

            show != null -> {
                BenchSceneOf(BenchScene.valueOf(show), BrowserFinger, wait = { benchSleep(5.0) })
            }

            else -> {
                FieldUiSample(
                    SampleSection.entries.firstOrNull { it.name == query["section"] } ?: SampleSection.Actions,
                    if (query["theme"] == "light") FieldMode.Light else FieldMode.Dark,
                )
            }
        }
    }
}

private fun parseQuery(search: String): Map<String, String> =
    search
        .removePrefix("?")
        .split('&')
        .filter { '=' in it }
        .associate { it.substringBefore('=') to it.substringAfter('=').replace("%2C", ",") }

/**
 * The bench's finger: each touch handed to the page's driver (`globalThis.benchInput`, a DevTools binding), which
 * sends it back as the browser's own touch event, so the kit takes it through the input path a phone's browser does.
 * Positions are window pixels; the driver divides by the device pixel ratio.
 */
private object BrowserFinger : BenchFinger {
    override fun press(
        x: Float,
        y: Float,
    ) = benchInput("start $x $y")

    override fun move(
        x: Float,
        y: Float,
    ) = benchInput("move $x $y")

    override fun lift() = benchInput("end 0 0")
}

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(s) => { if (globalThis.benchInput) globalThis.benchInput(s); }")
private external fun benchInput(event: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(s, r) => { globalThis.benchScene = s; globalThis.benchRound = r; }")
private external fun benchMark(
    scene: String,
    round: Int,
)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { globalThis.benchDone = true; }")
private external fun benchDone()

/**
 * The control's wait, slept rather than spun: a synchronous request the bench's server answers after `ms`. A spin kept
 * the CPU busy and the rest of the frame ran faster (on an M1, 0.45 ms against 1.3 without it), so it read 4.1 ms of
 * its 5 — the phone's amendment 1 and 2 again. Each wait's own length goes into `globalThis.benchWaits`, which the
 * control is read against.
 */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    "(ms) => { const t0 = performance.now(); const x = new XMLHttpRequest(); " +
        "x.open('GET', '/__sleep?ms=' + ms, false); x.send(); " +
        "(globalThis.benchWaits ??= []).push(performance.now() - t0); }",
)
private external fun benchSleep(ms: Double)
