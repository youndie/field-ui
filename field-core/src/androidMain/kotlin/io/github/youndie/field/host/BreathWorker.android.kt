package io.github.youndie.field.host

import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

/** Off the main thread: a breath's fill took 1.5–1.8 ms of a 2.6 ms breathing frame on a Pixel 6a (B-88). */
internal actual fun platformBreathWorker(): CoroutineContext? = Dispatchers.Default
