package io.github.youndie.field.sample.ios

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import io.github.youndie.field.sample.FieldUiSample
import io.github.youndie.field.sample.SampleSection
import io.github.youndie.field.sample.bench.BenchFinger
import io.github.youndie.field.sample.bench.BenchRun
import io.github.youndie.field.sample.bench.BenchScene
import io.github.youndie.field.sample.bench.BenchSceneOf
import io.github.youndie.field.theme.FieldMode
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectBase.OverrideInit
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toCValues
import kotlinx.cinterop.useContents
import platform.CoreFoundation.CFRunLoopAddObserver
import platform.CoreFoundation.CFRunLoopGetMain
import platform.CoreFoundation.CFRunLoopObserverCreateWithHandler
import platform.CoreFoundation.kCFRunLoopAfterWaiting
import platform.CoreFoundation.kCFRunLoopBeforeWaiting
import platform.CoreFoundation.kCFRunLoopCommonModes
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSStringFromClass
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.writeToFile
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDelegateProtocol
import platform.UIKit.UIApplicationDelegateProtocolMeta
import platform.UIKit.UIApplicationMain
import platform.UIKit.UIDevice
import platform.UIKit.UIResponder
import platform.UIKit.UIResponderMeta
import platform.UIKit.UIScreen
import platform.UIKit.UIWindow
import platform.posix.CLOCK_UPTIME_RAW
import platform.posix.clock_gettime_nsec_np
import platform.posix.usleep

/**
 * The sample on the iOS simulator, with no Xcode project (oldge-ui's B-41, here B-57): Kotlin/Native links the
 * Mach-O, and `scripts/ios-sample-app.sh` puts it in a `.app` with its `Info.plist` and the kit's fonts. Launch
 * arguments: `-section <name> -theme light` open the kit there; `-show <scene>` one bench scene; `-bench <scene,…>`
 * runs them for `-rounds` of `-seconds`, timing the main thread, and writes `frames.csv` and `DONE` into the app's
 * Documents.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
fun main() {
    memScoped {
        val args = arrayOf("FieldSample")
        UIApplicationMain(
            argc = args.size,
            argv = args.map { it.cstr.ptr }.toCValues().ptr,
            principalClassName = null,
            // By name, which is how UIKit finds a delegate without a storyboard; a misspelling is a black screen.
            delegateClassName = NSStringFromClass(FieldSampleDelegate),
        )
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class FieldSampleDelegate :
    UIResponder,
    UIApplicationDelegateProtocol {
    // UIKit makes the delegate with `[[Class alloc] init]`, which a Kotlin class does not export unless it says so.
    @OverrideInit
    constructor() : super()

    companion object : UIResponderMeta(), UIApplicationDelegateProtocolMeta

    // `window` is the protocol's own property; a private one of the same name would hide it.
    private var held: UIWindow? = null

    override fun window(): UIWindow? = held

    override fun setWindow(window: UIWindow?) {
        held = window
    }

    override fun application(
        application: UIApplication,
        didFinishLaunchingWithOptions: Map<Any?, *>?,
    ): Boolean {
        val args = launchArguments()
        held =
            UIWindow(frame = UIScreen.mainScreen.bounds).apply {
                rootViewController = ComposeUIViewController { Root(args) }
                makeKeyAndVisible()
            }
        return true
    }
}

private fun launchArguments(): Map<String, String> {
    val list = NSProcessInfo.processInfo.arguments.map { it as String }
    return list.withIndex().filter { it.value.startsWith("-") && it.index + 1 < list.size }.associate {
        it.value.removePrefix("-") to list[it.index + 1]
    }
}

@Composable
private fun Root(args: Map<String, String>) {
    val bench = args["bench"]
    val show = args["show"]
    when {
        bench != null -> {
            val recorder = remember { MainThreadRecorder() }
            BenchRun(
                order = bench.split(',').map(BenchScene::valueOf),
                rounds = args["rounds"]?.toInt() ?: 3,
                seconds = args["seconds"]?.toInt() ?: 10,
                finger = BenchFinger.None,
                onScene = { scene, round -> recorder.mark(scene?.name, round) },
                onDone = { recorder.finish() },
                wait = ::sleepControl,
            )
        }

        show != null -> {
            BenchSceneOf(BenchScene.valueOf(show), BenchFinger.None, wait = ::sleepControl)
        }

        else -> {
            FieldUiSample(
                SampleSection.entries.firstOrNull { it.name == args["section"] } ?: SampleSection.Actions,
                if (args["theme"] == "light") FieldMode.Light else FieldMode.Dark,
            )
        }
    }
}

/** Each control wait's own length, ns: `usleep` wakes late, and the control is read against what was slept. */
private val waits = mutableListOf<ULong>()

/** The control's 5 ms, slept: the browser's and the phone's spin lifted the clocks and read short (B-57). */
private fun sleepControl() {
    val start = now()
    val until = start + 5_000_000uL
    while (now() < until) usleep(((until - now()) / 1_000uL).toUInt().coerceAtLeast(1u))
    waits += now() - start
}

@OptIn(ExperimentalForeignApi::class)
private fun now(): ULong = clock_gettime_nsec_np(CLOCK_UPTIME_RAW.toUInt())

/**
 * The main thread's busy time, from waking to going back to sleep, once a run-loop turn: the display link's callback,
 * where Compose recomposes, lays out, draws and encodes the frame for Metal, is one such turn. Recorded only inside a
 * bench window: `scene,round,woke_ns,busy_ns`.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class MainThreadRecorder {
    private var scene: String? = null
    private var round = 0
    private var woke = 0uL
    private val lines = StringBuilder()

    init {
        val screen = UIScreen.mainScreen
        val device = UIDevice.currentDevice
        val model = NSProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"]
        lines.appendLine(
            "# ${device.model} ${device.systemName} ${device.systemVersion}, " +
                "screen ${screen.bounds.useContents { "${size.width}x${size.height}" }} pt at ${screen.scale}, " +
                "${screen.maximumFramesPerSecond} Hz, simulator: $model",
        )
        lines.appendLine("scene,round,woke_ns,busy_ns")
        val observer =
            CFRunLoopObserverCreateWithHandler(
                null,
                kCFRunLoopAfterWaiting or kCFRunLoopBeforeWaiting,
                true,
                0,
            ) { _, activity ->
                val t = now()
                if (activity == kCFRunLoopAfterWaiting) {
                    woke = t
                } else if (woke != 0uL) {
                    scene?.let { lines.appendLine("$it,$round,$woke,${t - woke}") }
                }
            }
        CFRunLoopAddObserver(CFRunLoopGetMain(), observer, kCFRunLoopCommonModes)
    }

    fun mark(
        scene: String?,
        round: Int,
    ) {
        this.scene = scene
        this.round = round
    }

    fun finish() {
        val dir = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String
        NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
        write("$dir/frames.csv", lines.toString())
        write("$dir/waits.csv", waits.joinToString("\n", postfix = "\n"))
        write("$dir/DONE", "done\n")
    }

    private fun write(
        path: String,
        text: String,
    ) {
        NSString.create(string = text).writeToFile(path, true, NSUTF8StringEncoding, null)
    }
}
