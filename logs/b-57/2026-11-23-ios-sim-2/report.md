# iOS simulator frame cost (B-57)

# iPhone iOS 27.0, screen 402.0x874.0 pt at 3.0, 60 Hz, simulator: iPhone18,1

Frames are turns of 0.25 ms or more; 5 rounds x 10 s.

| Scene | frames/s | work p50 | work p95 | short turns/s | missed vsyncs |
|---|---|---|---|---|---|
| Blank | 0.1 | 0.54 | 0.81 | 3.9 | — |
| Breathe | 45.3 | 1.60 | 3.26 | 240.4 | — |
| Tick | 60.1 | 1.92 | 3.72 | 233.0 | 0.0 % |
| Control | 60.1 | 8.24 | 9.95 | 192.7 | 0.0 % |
| KitIdle | 45.0 | 2.57 | 7.42 | 228.6 | — |
| PlainBlink | 43.0 | 1.42 | 2.53 | 222.2 | — |

Control − Tick at p50: **6.32 ms** for a wait of 6.27 ms (p50 of 3301).

Main thread busy, all turns: Blank 0.0 %, Breathe 8.9 %, Tick 13.4 %, Control 50.9 %, KitIdle 15.5 %, PlainBlink 7.5 %.
