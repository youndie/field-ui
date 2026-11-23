# iOS simulator frame cost (B-57)

# iPhone iOS 27.0, screen 402.0x874.0 pt at 3.0, 60 Hz, simulator: iPhone18,1

Frames are turns of 0.25 ms or more; 5 rounds x 10 s.

| Scene | frames/s | work p50 | work p95 | short turns/s | missed vsyncs |
|---|---|---|---|---|---|
| Blank | 0.1 | 0.44 | 0.57 | 25.7 | — |
| Breathe | 45.0 | 1.91 | 3.50 | 240.8 | — |
| Tick | 60.0 | 2.01 | 3.80 | 231.8 | 0.0 % |
| Control | 60.0 | 8.20 | 9.99 | 191.8 | 0.1 % |
| KitIdle | 45.0 | 2.52 | 7.09 | 229.3 | — |

Control − Tick at p50: **6.18 ms** for 5.000 ms slept.
