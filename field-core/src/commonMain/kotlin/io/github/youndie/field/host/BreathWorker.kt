package io.github.youndie.field.host

import kotlin.coroutines.CoroutineContext

/**
 * Where a host fills a breath's light (B-88): a background context on a platform whose main thread a breath costs a
 * quarter of a frame and more, `null` for the main thread.
 */
internal expect fun platformBreathWorker(): CoroutineContext?
