package io.github.youndie.field.theme

import androidx.compose.runtime.Composable

/** The platform's own «reduce motion» setting; `false` on the desktop JVM, which has none (research D6). */
@Composable
internal expect fun platformReducedMotion(): Boolean
