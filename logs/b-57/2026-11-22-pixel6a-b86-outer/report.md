# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: c6212b6

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Blank | 0 | — | — | — | — | — | — | — | — | — | — | — |
| Breathe | 15.0 | 1.73 | 0.09 | 1.22 | 3.08 | 5.36 | 7.92 | 3.32 | 4.86 | 1.29 | 2.20 | — |
| Tap | 60.1 | 2.90 | 0.05 | 1.77 | 4.86 | 6.20 | 6.68 | 3.30 | 4.14 | 3.75 | 7.53 | 0 (0.00 %) |
| Wake | 59.7 | 3.53 | 0.06 | 2.00 | 5.59 | 6.78 | 7.66 | 3.54 | 4.49 | 5.70 | 8.23 | 6 (0.20 %) |
| Swell | 60.1 | 2.40 | 0.05 | 1.96 | 4.43 | 5.17 | 5.66 | 3.99 | 5.11 | 5.92 | 8.87 | 0 (0.00 %) |
| Control | 60.0 | 1.84 | 0.04 | 6.27 | 8.17 | 9.00 | 10.36 | 2.97 | 3.69 | 3.77 | 4.04 | 0 (0.00 %) |
| KitIdle | 15.0 | 1.92 | 0.09 | 4.95 | 6.97 | 9.75 | 10.24 | 4.04 | 6.17 | 1.24 | 2.10 | — |
| KitScroll | 60.0 | 3.27 | 0.04 | 3.08 | 6.39 | 7.91 | 9.54 | 2.84 | 4.05 | 2.56 | 4.83 | 0 (0.00 %) |

thermal (start→end) max: 0
control: main p50 rose by 3.31 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 5.36 — red
verdict: Breathe render p95 < 8: 4.86 — green
verdict: Tap main p95 < 8: 6.20 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.14 — green
verdict: Wake main p95 < 8: 6.78 — green
verdict: Wake missed < 1 %: 0.20 — green
verdict: Wake render p95 < 8: 4.49 — green
verdict: Swell main p95 < 8: 5.17 — green
verdict: Swell missed < 1 %: 0.00 — green
verdict: Swell render p95 < 8: 5.11 — green
verdict: KitIdle main p95 < 4: 9.75 — red
verdict: KitIdle render p95 < 8: 6.17 — green
verdict: KitScroll main p95 < 8: 7.91 — green
verdict: KitScroll missed < 1 %: 0.00 — green
verdict: KitScroll render p95 < 8: 4.05 — green
