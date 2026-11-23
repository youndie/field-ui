package io.github.youndie.field.host

import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

/** Off the main thread, as on Android (B-88). */
internal actual fun platformBreathWorker(): CoroutineContext? = Dispatchers.Default
