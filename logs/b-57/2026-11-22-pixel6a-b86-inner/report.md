# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: 51a8034-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Blank | 0 | — | — | — | — | — | — | — | — | — | — | — |
| Breathe | 15.0 | 1.75 | 0.09 | 0.83 | 2.68 | 5.63 | 7.21 | 3.40 | 5.23 | 1.29 | 2.15 | — |
| Tap | 60.1 | 2.94 | 0.05 | 1.64 | 4.71 | 6.07 | 6.54 | 3.32 | 4.18 | 3.74 | 7.54 | 0 (0.00 %) |
| Wake | 60.1 | 3.55 | 0.06 | 1.92 | 5.53 | 6.85 | 7.75 | 3.59 | 4.53 | 5.69 | 8.28 | 0 (0.00 %) |
| Swell | 60.1 | 2.42 | 0.05 | 1.76 | 4.24 | 4.91 | 5.52 | 4.02 | 5.24 | 5.98 | 9.56 | 0 (0.00 %) |
| Control | 60.1 | 1.85 | 0.04 | 6.16 | 8.08 | 8.93 | 10.03 | 2.97 | 3.71 | 3.78 | 4.08 | 0 (0.00 %) |
| KitIdle | 15.1 | 1.93 | 0.08 | 3.11 | 5.13 | 7.11 | 7.84 | 4.45 | 6.78 | 1.25 | 2.07 | — |
| KitScroll | 60.0 | 3.36 | 0.04 | 3.26 | 6.65 | 8.14 | 10.12 | 2.88 | 4.00 | 2.09 | 6.04 | 0 (0.00 %) |

thermal (start→end) max: 0
control: main p50 rose by 3.37 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 5.63 — red
verdict: Breathe render p95 < 8: 5.23 — green
verdict: Tap main p95 < 8: 6.07 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.18 — green
verdict: Wake main p95 < 8: 6.85 — green
verdict: Wake missed < 1 %: 0.00 — green
verdict: Wake render p95 < 8: 4.53 — green
verdict: Swell main p95 < 8: 4.91 — green
verdict: Swell missed < 1 %: 0.00 — green
verdict: Swell render p95 < 8: 5.24 — green
verdict: KitIdle main p95 < 4: 7.11 — red
verdict: KitIdle render p95 < 8: 6.78 — green
verdict: KitScroll main p95 < 8: 8.14 — red
verdict: KitScroll missed < 1 %: 0.00 — green
verdict: KitScroll render p95 < 8: 4.00 — green
