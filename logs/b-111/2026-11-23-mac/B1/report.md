# Browser frame cost (B-57)

## 1× CPU throttling

Chrome/157.0.8103.79, headless, WebGL: ANGLE (Apple, ANGLE Metal Renderer: Apple M1, Unspecified Version); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | of it input p95 | missed vsyncs |
|---|---|---|---|---|---|
| Breathe | 17.2 | 4.88 | 6.74 | 0.00 | — |
| KitIdle | 16.5 | 7.51 | 9.57 | 0.00 | — |
| KitScroll | 60.0 | 4.92 | 6.26 | 0.72 | 0.0 % |
| Tap | 60.0 | 4.80 | 6.13 | 0.23 | 0.0 % |
| Control | 60.0 | 12.36 | 13.91 | 0.23 | 0.0 % |

Control − Tap at p50: **7.56 ms** for a wait of 7.48 ms (p50 of 1983).

