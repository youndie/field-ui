# Browser frame cost (B-57)

## 1× CPU throttling

Chrome/157.0.8103.79, headless, WebGL: ANGLE (Apple, ANGLE Metal Renderer: Apple M1, Unspecified Version); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | of it input p95 | missed vsyncs |
|---|---|---|---|---|---|
| Breathe | 17.1 | 4.68 | 7.09 | 0.00 | — |
| KitIdle | 16.6 | 7.51 | 9.60 | 0.00 | — |
| KitScroll | 51.2 | 8.03 | 11.50 | 1.81 | 14.7 % |
| Tap | 60.0 | 4.73 | 6.27 | 0.23 | 0.0 % |
| Control | 60.1 | 12.54 | 13.89 | 0.23 | 0.0 % |

Control − Tap at p50: **7.81 ms** for a wait of 7.52 ms (p50 of 1986).

