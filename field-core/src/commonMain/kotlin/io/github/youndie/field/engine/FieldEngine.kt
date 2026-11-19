package io.github.youndie.field.engine

/**
 * The engine's package (research D1, D3): the 1:1 port of the event engine shared by the three `r5`
 * prototypes lands here in B-03. Numbers in, numbers out; nothing in this package imports Compose, so
 * the engine could become a module of its own by a move. `EngineBoundaryTest` holds that.
 */
internal const val ENGINE_PACKAGE: String = "io.github.youndie.field.engine"
