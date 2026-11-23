# Browser frame cost (B-57)

## The phone's Chrome

Chrome/158.0.8127.42 on Pixel 6a, phone, WebGL: ANGLE (ARM, Mali-G78, OpenGL ES 3.2); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | of it input p95 | missed vsyncs |
|---|---|---|---|---|---|
| Breathe | 16.6 | 7.90 | 10.64 | 0.00 | — |
| KitIdle | 13.9 | 12.61 | 18.49 | 0.00 | — |
| KitScroll | 28.9 | 20.60 | 30.90 | 8.02 | 51.9 % |
| Tap | 60.4 | 8.79 | 10.80 | 0.59 | 0.0 % |
| Control | 24.6 | 30.39 | 112.47 | 0.78 | 59.8 % |

Control − Tap at p50: **21.60 ms** for a wait of 19.86 ms (p50 of 547).

