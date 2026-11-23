# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: f6cd1aa-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Breathe | 15.0 | 1.56 | 0.10 | 0.92 | 2.56 | 3.43 | 6.51 | 3.55 | 4.89 | 1.30 | 2.22 | — |
| KitIdle | 15.0 | 1.85 | 0.08 | 3.37 | 5.32 | 7.90 | 8.74 | 4.41 | 7.08 | 1.01 | 1.31 | — |
| KitScroll | 60.0 | 4.34 | 0.04 | 3.64 | 8.00 | 10.20 | 12.92 | 2.79 | 3.72 | 1.72 | 3.56 | 1 (0.06 %) |

thermal (start→end) max: 1
verdict: Breathe main p95 < 4: 3.43 — green
verdict: Breathe render p95 < 8: 4.89 — green
verdict: KitIdle main p95 < 4: 7.90 — red
verdict: KitIdle render p95 < 8: 7.08 — green
verdict: KitScroll main p95 < 8: 10.20 — red
verdict: KitScroll missed < 1 %: 0.06 — green
verdict: KitScroll render p95 < 8: 3.72 — green
