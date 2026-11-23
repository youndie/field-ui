# Browser frame cost (B-57)

## The phone's Chrome

Chrome/158.0.8127.42 on Pixel 6a, phone, WebGL: ANGLE (ARM, Mali-G78, OpenGL ES 3.2); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | of it input p95 | missed vsyncs |
|---|---|---|---|---|---|
| Breathe | 15.0 | 7.81 | 11.59 | 0.00 | — |
| KitIdle | 13.6 | 12.97 | 18.22 | 0.00 | — |
| KitScroll | 58.2 | 8.84 | 16.26 | 6.35 | 3.3 % |
| Tap | 60.2 | 8.95 | 11.08 | 0.61 | 0.0 % |
| Control | 23.9 | 30.71 | 114.72 | 0.76 | 60.9 % |

Control − Tap at p50: **21.76 ms** for a wait of 20.00 ms (p50 of 523).

