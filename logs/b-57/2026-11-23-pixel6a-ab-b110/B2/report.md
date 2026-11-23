# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: f6cd1aa-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Breathe | 15.0 | 1.53 | 0.09 | 0.87 | 2.49 | 5.52 | 6.87 | 3.37 | 5.49 | 1.29 | 2.16 | — |
| KitIdle | 15.1 | 1.95 | 0.09 | 3.54 | 5.56 | 7.77 | 8.49 | 4.70 | 7.52 | 1.01 | 1.33 | — |
| KitScroll | 60.0 | 4.36 | 0.04 | 3.71 | 8.13 | 10.47 | 13.47 | 2.77 | 3.70 | 1.73 | 3.71 | 1 (0.06 %) |

thermal (start→end) max: 1
verdict: Breathe main p95 < 4: 5.52 — red
verdict: Breathe render p95 < 8: 5.49 — green
verdict: KitIdle main p95 < 4: 7.77 — red
verdict: KitIdle render p95 < 8: 7.52 — green
verdict: KitScroll main p95 < 8: 10.47 — red
verdict: KitScroll missed < 1 %: 0.06 — green
verdict: KitScroll render p95 < 8: 3.70 — green
