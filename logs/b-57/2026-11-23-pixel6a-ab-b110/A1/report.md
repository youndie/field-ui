# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: f6cd1aa-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Breathe | 15.0 | 1.55 | 0.10 | 0.91 | 2.58 | 5.71 | 6.91 | 3.46 | 5.21 | 1.31 | 2.13 | — |
| KitIdle | 15.1 | 1.83 | 0.08 | 3.36 | 5.30 | 7.67 | 8.20 | 4.41 | 6.97 | 1.00 | 1.32 | — |
| KitScroll | 60.1 | 4.29 | 0.04 | 3.64 | 7.97 | 10.15 | 13.20 | 2.76 | 3.82 | 1.73 | 7.17 | 0 (0.00 %) |

thermal (start→end) max: 1
verdict: Breathe main p95 < 4: 5.71 — red
verdict: Breathe render p95 < 8: 5.21 — green
verdict: KitIdle main p95 < 4: 7.67 — red
verdict: KitIdle render p95 < 8: 6.97 — green
verdict: KitScroll main p95 < 8: 10.15 — red
verdict: KitScroll missed < 1 %: 0.00 — green
verdict: KitScroll render p95 < 8: 3.82 — green
