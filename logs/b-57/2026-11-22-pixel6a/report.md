# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: 82500d0

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Blank | 0 | — | — | — | — | — | — | — | — | — | — | — |
| Breathe | 15.0 | 2.17 | 0.09 | 1.30 | 3.61 | 5.26 | 5.96 | 4.04 | 5.89 | 1.31 | 2.12 | — |
| Tap | 60.0 | 3.44 | 0.06 | 1.93 | 5.46 | 7.01 | 8.11 | 3.74 | 4.62 | 3.86 | 6.71 | 0 (0.00 %) |
| Wake | 60.0 | 3.69 | 0.06 | 1.85 | 5.63 | 7.04 | 8.37 | 3.91 | 4.97 | 6.47 | 8.68 | 0 (0.00 %) |
| Swell | 60.0 | 2.72 | 0.05 | 2.13 | 4.91 | 6.16 | 7.66 | 4.27 | 5.31 | 7.12 | 9.19 | 0 (0.00 %) |
| Control | 60.0 | 2.41 | 0.04 | 6.29 | 8.76 | 9.56 | 10.16 | 3.08 | 3.97 | 3.76 | 3.94 | 0 (0.00 %) |
| KitIdle | 15.0 | 1.89 | 0.08 | 4.39 | 6.46 | 11.68 | 12.84 | 4.34 | 5.80 | 1.34 | 2.10 | — |
| KitScroll | 60.0 | 3.88 | 0.04 | 4.22 | 8.18 | 9.58 | 11.31 | 2.91 | 3.93 | 1.41 | 5.61 | 0 (0.00 %) |

thermal (start→end) max: 0
control: main p50 rose by 3.30 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 5.26 — red
verdict: Breathe render p95 < 8: 5.89 — green
verdict: Tap main p95 < 8: 7.01 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.62 — green
verdict: Wake main p95 < 8: 7.04 — green
verdict: Wake missed < 1 %: 0.00 — green
verdict: Wake render p95 < 8: 4.97 — green
verdict: Swell main p95 < 8: 6.16 — green
verdict: Swell missed < 1 %: 0.00 — green
verdict: Swell render p95 < 8: 5.31 — green
verdict: KitIdle main p95 < 4: 11.68 — red
verdict: KitIdle render p95 < 8: 5.80 — green
verdict: KitScroll main p95 < 8: 9.58 — red
verdict: KitScroll missed < 1 %: 0.00 — green
verdict: KitScroll render p95 < 8: 3.93 — green
