# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: cd92be8-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Breathe | 15.0 | 0.26 | 0.11 | 1.24 | 1.63 | 3.73 | 4.58 | 5.09 | 7.26 | 1.40 | 2.02 | — |
| Tap | 60.0 | 3.34 | 0.06 | 1.74 | 5.15 | 6.93 | 7.92 | 3.63 | 4.62 | 10.82 | 12.98 | 0 (0.00 %) |
| Control | 60.0 | 2.31 | 0.05 | 6.57 | 8.93 | 9.90 | 10.56 | 3.18 | 3.96 | 7.77 | 9.02 | 0 (0.00 %) |
| KitIdle | 15.0 | 0.21 | 0.10 | 2.59 | 2.90 | 4.85 | 6.26 | 5.38 | 7.41 | 1.32 | 2.02 | — |

thermal (start→end) max: 0
control: main p50 rose by 3.78 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 3.73 — green
verdict: Breathe render p95 < 8: 7.26 — green
verdict: Tap main p95 < 8: 6.93 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.62 — green
verdict: KitIdle main p95 < 4: 4.85 — red
verdict: KitIdle render p95 < 8: 7.41 — green
