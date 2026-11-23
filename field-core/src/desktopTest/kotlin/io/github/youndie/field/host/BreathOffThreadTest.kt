package io.github.youndie.field.host

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.youndie.field.engine.FieldPrim
import io.github.youndie.field.theme.FieldTheme
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.util.concurrent.Executors
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * B-88: a breath's fill off the main thread. The main thread stamps the breath in the frame and plans it; the light
 * and its images are filled into a second buffer elsewhere and shown by the next frame; a source that changes while
 * that runs is refilled on the main thread, and the breath drawn from the old plan is let go.
 */
@OptIn(ExperimentalTestApi::class)
class BreathOffThreadTest {
    private val lit = FieldPrim("n", 100.0, 100.0, 120.0, 56.0, 2.0, s = 1.0)

    private class Scene(
        val host: FieldHostState,
        val handle: FieldPrimHandle,
        val advance: (Long) -> Unit,
    )

    /** A host with one lit block, its breath filled on [worker] (`null`: in the frame). */
    private fun scene(
        worker: CoroutineContext?,
        check: (Scene) -> Unit,
    ) = runComposeUiTest {
        mainClock.autoAdvance = false
        var host: FieldHostState? = null
        var handle: FieldPrimHandle? = null
        setContent {
            FieldTheme {
                FieldHost(Modifier.size(300.dp, 300.dp)) {
                    val h = LocalFieldHost.current!!
                    if (host == null) {
                        h.breathWorker = worker
                        host = h
                        handle = h.register().also { it.update(lit) }
                    }
                }
            }
        }
        mainClock.advanceTimeByFrame()
        waitForIdle()
        check(
            Scene(assertNotNull(host), assertNotNull(handle)) { ms ->
                mainClock.advanceTimeBy(ms)
                waitForIdle()
            },
        )
    }

    @Test
    fun `a breath filled elsewhere is the breath filled in the frame`() {
        var inFrame: Pair<Double, ByteArray>? = null
        var first: ByteArray? = null
        scene(worker = null) { s ->
            first =
                s.host.light.alpha
                    .copyOf()
            s.advance(600)
            inFrame = s.host.ct to
                s.host.light.alpha
                    .copyOf()
        }
        scene(worker = Dispatchers.Unconfined) { s ->
            s.advance(600)
            val (ct, alpha) = assertNotNull(inFrame)
            assertTrue(ct > 0.3, "the light breathed ($ct s)")
            assertFalse(alpha.contentEquals(first), "the cloud mask moved with the breath")
            assertEquals(ct, s.host.ct, "the same breath")
            assertContentEquals(alpha, s.host.light.alpha, "the same light through the same mask, cell for cell")
            assertNotNull(s.host.images?.light, "its images shown")
        }
    }

    @Test
    fun `the breath is filled on the worker and the buffers change places on every breath shown`() {
        val pool = Executors.newSingleThreadExecutor { r -> Thread(r, "breath") }
        val threads = HashSet<String>()
        val worker =
            object : CoroutineDispatcher() {
                override fun dispatch(
                    context: CoroutineContext,
                    block: Runnable,
                ) {
                    pool
                        .submit {
                            threads += Thread.currentThread().name
                            block.run()
                        }.get()
                }
            }
        try {
            scene(worker) { s ->
                val buffers = ArrayList<Any>()
                val frames = ArrayList<Long>()
                repeat(4) {
                    s.advance(50)
                    buffers += s.host.light
                    frames += s.host.lightFrame.longValue
                }
                assertEquals(setOf("breath"), threads, "filled on the worker's thread")
                assertNotSame(buffers[0], buffers[1], "a shown breath is the other buffer")
                assertSame(buffers[0], buffers[2], "two buffers in turn")
                assertSame(buffers[1], buffers[3], "two buffers in turn")
                assertTrue(frames.zipWithNext().all { (a, b) -> b > a }, "each breath shown redraws the light: $frames")
            }
        } finally {
            pool.shutdown()
        }
    }

    @Test
    fun `a source switched off and drawn while its breath fills elsewhere is not lit by that breath`() {
        var off: (() -> Unit)? = null
        var switched = false
        val worker =
            object : CoroutineDispatcher() {
                override fun dispatch(
                    context: CoroutineContext,
                    block: Runnable,
                ) {
                    // The main thread switches the source off while the fill runs elsewhere.
                    if (!switched && off != null) {
                        switched = true
                        off?.invoke()
                    }
                    block.run()
                }
            }
        scene(worker) { s ->
            // Switched off and drawn at once, in a frame that ran meanwhile: the main thread has refilled the light.
            off = {
                s.handle.update(FieldPrim("n", 100.0, 100.0, 120.0, 56.0, 2.0, s = 0.0))
                assertNull(s.host.images)
            }
            s.advance(60)
            assertTrue(switched, "a breath was filled elsewhere")
            assertFalse(s.host.light.lit, "the light is out")
            assertNull(s.host.images, "and no breath drawn from the lit plan is shown")
        }
    }
}
