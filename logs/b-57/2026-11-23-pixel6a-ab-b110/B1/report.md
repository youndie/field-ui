# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: f6cd1aa

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Breathe | 15.0 | 1.57 | 0.10 | 0.92 | 2.60 | 3.38 | 6.84 | 3.47 | 4.94 | 1.31 | 2.22 | — |
| KitIdle | 15.0 | 1.93 | 0.09 | 3.43 | 5.43 | 7.75 | 8.66 | 4.64 | 6.90 | 1.03 | 1.36 | — |
| KitScroll | 60.0 | 4.28 | 0.04 | 3.64 | 7.96 | 10.11 | 12.87 | 2.77 | 3.74 | 1.74 | 6.10 | 1 (0.06 %) |

thermal (start→end) max: 1
verdict: Breathe main p95 < 4: 3.38 — green
verdict: Breathe render p95 < 8: 4.94 — green
verdict: KitIdle main p95 < 4: 7.75 — red
verdict: KitIdle render p95 < 8: 6.90 — green
verdict: KitScroll main p95 < 8: 10.11 — red
verdict: KitScroll missed < 1 %: 0.06 — green
verdict: KitScroll render p95 < 8: 3.74 — green
