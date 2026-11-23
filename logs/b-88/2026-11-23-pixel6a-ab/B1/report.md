# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: cd92be8

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Breathe | 15.0 | 0.26 | 0.12 | 1.36 | 1.77 | 3.63 | 4.75 | 5.21 | 7.91 | 1.40 | 1.95 | — |
| Tap | 60.0 | 3.34 | 0.06 | 1.76 | 5.16 | 6.97 | 8.12 | 3.63 | 4.51 | 10.91 | 12.88 | 1 (0.06 %) |
| Control | 60.0 | 2.34 | 0.05 | 6.64 | 9.02 | 9.98 | 10.55 | 3.21 | 3.92 | 7.71 | 8.90 | 0 (0.00 %) |
| KitIdle | 14.9 | 0.20 | 0.10 | 2.54 | 2.85 | 5.12 | 6.35 | 5.30 | 7.36 | 1.32 | 2.01 | — |

thermal (start→end) max: 0
control: main p50 rose by 3.86 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 3.63 — green
verdict: Breathe render p95 < 8: 7.91 — green
verdict: Tap main p95 < 8: 6.97 — green
verdict: Tap missed < 1 %: 0.06 — green
verdict: Tap render p95 < 8: 4.51 — green
verdict: KitIdle main p95 < 4: 5.12 — red
verdict: KitIdle render p95 < 8: 7.36 — green
