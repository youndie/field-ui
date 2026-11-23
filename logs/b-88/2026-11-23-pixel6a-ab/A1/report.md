# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: cd92be8-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Breathe | 15.0 | 2.07 | 0.09 | 0.84 | 3.05 | 4.65 | 6.21 | 4.44 | 5.89 | 1.42 | 2.18 | — |
| Tap | 60.1 | 3.34 | 0.06 | 1.75 | 5.15 | 6.99 | 7.95 | 3.66 | 4.59 | 10.49 | 12.89 | 0 (0.00 %) |
| Control | 60.0 | 2.32 | 0.05 | 6.60 | 8.98 | 10.08 | 10.67 | 3.17 | 4.00 | 7.73 | 8.99 | 0 (0.00 %) |
| KitIdle | 15.1 | 2.08 | 0.08 | 2.33 | 4.55 | 7.01 | 7.94 | 5.26 | 7.05 | 1.26 | 1.95 | — |

thermal (start→end) max: 0
control: main p50 rose by 3.82 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 4.65 — red
verdict: Breathe render p95 < 8: 5.89 — green
verdict: Tap main p95 < 8: 6.99 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.59 — green
verdict: KitIdle main p95 < 4: 7.01 — red
verdict: KitIdle render p95 < 8: 7.05 — green
