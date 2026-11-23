package io.github.youndie.field.host

import kotlin.coroutines.CoroutineContext

/** On the main thread: the browser gives the page no other (B-111). */
internal actual fun platformBreathWorker(): CoroutineContext? = null
