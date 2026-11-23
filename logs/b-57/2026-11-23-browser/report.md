# Browser frame cost (B-57)

## 1× CPU throttling

Chrome/157.0.8103.79, headless, WebGL: ANGLE (Apple, ANGLE Metal Renderer: Apple M1, Unspecified Version); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | missed vsyncs |
|---|---|---|---|---|
| Blank | 0 | — | — | — |
| Breathe | 17.0 | 5.66 | 7.48 | 71.7 % |
| Tap | 60.0 | 4.75 | 5.86 | 0.0 % |
| Wake | 60.0 | 5.48 | 6.45 | 0.0 % |
| Control | 60.1 | 12.46 | 13.78 | 0.0 % |
| KitIdle | 16.3 | 8.66 | 10.66 | 72.8 % |
| KitScroll | 45.6 | 7.84 | 9.61 | 23.9 % |

Control − Tap at p50: **7.71 ms** for a wait of 7.42 ms (p50 of 3311).

## 4× CPU throttling

Chrome/157.0.8103.79, headless, WebGL: ANGLE (Apple, ANGLE Metal Renderer: Apple M1, Unspecified Version); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | missed vsyncs |
|---|---|---|---|---|
| Blank | 0 | — | — | — |
| Breathe | 17.5 | 5.77 | 7.25 | 70.9 % |
| Tap | 60.0 | 13.51 | 15.40 | 0.0 % |
| Wake | 58.7 | 3.25 | 16.68 | 2.3 % |
| Control | 44.5 | 21.31 | 23.33 | 26.3 % |
| KitIdle | 17.0 | 9.14 | 11.69 | 71.7 % |
| KitScroll | 23.8 | 28.28 | 34.98 | 60.4 % |

Control − Tap at p50: **7.80 ms** for a wait of 7.65 ms (p50 of 2448).

## 6× CPU throttling

Chrome/157.0.8103.79, headless, WebGL: ANGLE (Apple, ANGLE Metal Renderer: Apple M1, Unspecified Version); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | missed vsyncs |
|---|---|---|---|---|
| Blank | 0 | — | — | — |
| Breathe | 16.5 | 8.48 | 11.15 | 72.4 % |
| Tap | 45.4 | 20.20 | 23.32 | 24.4 % |
| Wake | 49.1 | 7.58 | 24.84 | 18.3 % |
| Control | 33.0 | 28.39 | 31.60 | 45.2 % |
| KitIdle | 15.7 | 13.50 | 16.43 | 73.9 % |
| KitScroll | 17.3 | 43.24 | 50.60 | 71.4 % |

Control − Tap at p50: **8.19 ms** for a wait of 8.11 ms (p50 of 1835).

