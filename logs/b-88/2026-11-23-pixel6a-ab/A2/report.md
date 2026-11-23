# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: cd92be8-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Breathe | 15.0 | 2.16 | 0.09 | 0.83 | 3.08 | 4.61 | 5.49 | 4.46 | 5.78 | 1.40 | 2.14 | — |
| Tap | 60.1 | 3.29 | 0.06 | 1.73 | 5.07 | 6.80 | 7.98 | 3.60 | 4.52 | 10.07 | 12.96 | 0 (0.00 %) |
| Control | 60.0 | 2.32 | 0.05 | 6.64 | 9.01 | 10.11 | 10.81 | 3.17 | 3.93 | 7.77 | 8.95 | 0 (0.00 %) |
| KitIdle | 15.1 | 2.11 | 0.08 | 2.33 | 4.59 | 7.03 | 8.30 | 5.28 | 7.03 | 1.26 | 2.05 | — |

thermal (start→end) max: 0
control: main p50 rose by 3.94 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 4.61 — red
verdict: Breathe render p95 < 8: 5.78 — green
verdict: Tap main p95 < 8: 6.80 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.52 — green
verdict: KitIdle main p95 < 4: 7.03 — red
verdict: KitIdle render p95 < 8: 7.03 — green
