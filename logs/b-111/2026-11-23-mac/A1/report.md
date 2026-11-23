# Browser frame cost (B-57)

## 1× CPU throttling

Chrome/157.0.8103.79, headless, WebGL: ANGLE (Apple, ANGLE Metal Renderer: Apple M1, Unspecified Version); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | of it input p95 | missed vsyncs |
|---|---|---|---|---|---|
| Breathe | 17.1 | 5.02 | 7.28 | 0.00 | — |
| KitIdle | 16.5 | 7.70 | 9.97 | 0.00 | — |
| KitScroll | 51.3 | 8.45 | 12.14 | 2.02 | 14.3 % |
| Tap | 60.0 | 4.64 | 5.58 | 0.26 | 0.0 % |
| Control | 60.2 | 12.79 | 14.24 | 0.22 | 0.0 % |

Control − Tap at p50: **8.15 ms** for a wait of 7.54 ms (p50 of 1989).

