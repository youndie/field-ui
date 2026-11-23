# Browser frame cost (B-57)

## The phone's Chrome

Chrome/158.0.8127.42 on Pixel 6a, phone, WebGL: ANGLE (ARM, Mali-G78, OpenGL ES 3.2); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | of it input p95 | missed vsyncs |
|---|---|---|---|---|---|
| Blank | 0 | — | — | — | — |
| Breathe | 15.0 | 7.00 | 9.69 | 0.00 | — |
| Tap | 60.2 | 8.33 | 10.47 | 0.60 | 0.0 % |
| Wake | 60.2 | 9.91 | 10.83 | 0.41 | 0.0 % |
| Control | 40.8 | 22.48 | 29.46 | 0.58 | 32.6 % |
| KitIdle | 14.5 | 11.22 | 16.04 | 0.00 | — |
| KitScroll | 26.6 | 21.56 | 28.51 | 5.58 | 55.8 % |
| PlainScroll | 60.1 | 1.85 | 2.33 | 1.25 | 0.0 % |

Control − Tap at p50: **14.15 ms** for a wait of 13.22 ms (p50 of 2256).

