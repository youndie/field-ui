# Browser frame cost (B-57)

## The phone's Chrome

Chrome/158.0.8127.42 on Pixel 6a, phone, WebGL: ANGLE (ARM, Mali-G78, OpenGL ES 3.2); errors: Accessing `memory` via `wasmExports` is deprecated. Use `kotlin.wasm.unsafe.wasmMemory` or update dependencies. Read more: https://kotl.in/vr3szr

| Scene | frames/s | work p50 | work p95 | of it input p95 | missed vsyncs |
|---|---|---|---|---|---|
| Breathe | 15.1 | 7.45 | 10.07 | 0.00 | — |
| KitIdle | 13.9 | 12.31 | 17.29 | 0.00 | — |
| KitScroll | 29.1 | 20.97 | 31.01 | 7.27 | 51.9 % |
| Tap | 60.3 | 9.75 | 11.40 | 0.60 | 0.0 % |
| Control | 23.4 | 30.94 | 114.26 | 0.82 | 61.6 % |

Control − Tap at p50: **21.19 ms** for a wait of 20.23 ms (p50 of 517).

