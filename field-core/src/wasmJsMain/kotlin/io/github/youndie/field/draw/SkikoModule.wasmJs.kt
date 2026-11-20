@file:JsModule("./skiko.mjs")
@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package io.github.youndie.field.draw

/**
 * Skiko's emscripten module as `skiko.mjs` exports it: `_` holds its wasm exports, its linear `memory` among them, where
 * a Skia bitmap's pixels live. Read only by [rgbaImage] to copy the light's bytes in one block (B-62).
 */
internal external val loadedWasm: JsAny
