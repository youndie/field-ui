# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: 82500d0-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Blank | 0 | — | — | — | — | — | — | — | — | — | — | — |
| Breathe | 15.0 | 1.68 | 0.09 | 1.35 | 3.13 | 5.82 | 7.74 | 3.21 | 4.96 | 1.28 | 2.13 | — |
| Tap | 60.1 | 2.94 | 0.05 | 1.78 | 4.87 | 6.20 | 6.86 | 3.25 | 4.08 | 3.74 | 6.95 | 0 (0.00 %) |
| Wake | 60.0 | 3.58 | 0.06 | 1.91 | 5.56 | 6.87 | 8.11 | 3.51 | 4.46 | 6.60 | 8.99 | 0 (0.00 %) |
| Swell | 60.0 | 2.42 | 0.05 | 2.06 | 4.55 | 5.30 | 6.17 | 3.78 | 4.89 | 8.17 | 9.90 | 0 (0.00 %) |
| Control | 60.0 | 1.84 | 0.04 | 6.25 | 8.13 | 9.01 | 10.42 | 2.91 | 3.68 | 3.77 | 4.03 | 0 (0.00 %) |
| KitIdle | 15.0 | 1.67 | 0.08 | 6.76 | 8.49 | 11.44 | 12.29 | 3.23 | 4.99 | 1.23 | 1.54 | — |
| KitScroll | 60.1 | 3.18 | 0.04 | 3.39 | 6.64 | 8.05 | 9.05 | 2.64 | 3.71 | 2.62 | 5.10 | 0 (0.00 %) |

thermal (start→end) max: 0
control: main p50 rose by 3.26 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 5.82 — red
verdict: Breathe render p95 < 8: 4.96 — green
verdict: Tap main p95 < 8: 6.20 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.08 — green
verdict: Wake main p95 < 8: 6.87 — green
verdict: Wake missed < 1 %: 0.00 — green
verdict: Wake render p95 < 8: 4.46 — green
verdict: Swell main p95 < 8: 5.30 — green
verdict: Swell missed < 1 %: 0.00 — green
verdict: Swell render p95 < 8: 4.89 — green
verdict: KitIdle main p95 < 4: 11.44 — red
verdict: KitIdle render p95 < 8: 4.99 — green
verdict: KitScroll main p95 < 8: 8.05 — red
verdict: KitScroll missed < 1 %: 0.00 — green
verdict: KitScroll render p95 < 8: 3.71 — green
