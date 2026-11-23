package io.github.youndie.field.host

import kotlin.coroutines.CoroutineContext

/** On the main thread: a breath costs 0.45 ms of a desktop frame (B-05), and the light stays in step with its sources. */
internal actual fun platformBreathWorker(): CoroutineContext? = null
