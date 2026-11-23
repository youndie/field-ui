# Browser frame cost (B-57)

## 1× CPU throttling

Chrome/157.0.8103.79, headless, WebGL: ANGLE (Apple, ANGLE Metal Renderer: Apple M1, Unspecified Version); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | of it input p95 | missed vsyncs |
|---|---|---|---|---|---|
| Breathe | 17.2 | 5.02 | 6.89 | 0.00 | — |
| KitIdle | 16.4 | 7.76 | 10.08 | 0.00 | — |
| KitScroll | 60.0 | 4.99 | 6.27 | 0.70 | 0.0 % |
| Tap | 60.0 | 4.69 | 6.06 | 0.27 | 0.0 % |
| Control | 60.1 | 12.64 | 14.18 | 0.22 | 0.0 % |

Control − Tap at p50: **7.95 ms** for a wait of 7.55 ms (p50 of 1987).

