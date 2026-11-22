# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: b65c3c1-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Blank | 0 | — | — | — | — | — | — | — | — | — | — | — |
| Breathe | 15.0 | 1.53 | 0.09 | 0.91 | 2.55 | 5.82 | 6.61 | 3.51 | 6.17 | 1.31 | 2.18 | — |
| Tap | 60.1 | 2.71 | 0.06 | 1.65 | 4.51 | 5.98 | 6.43 | 3.29 | 4.14 | 3.75 | 7.45 | 0 (0.00 %) |
| Wake | 60.0 | 3.35 | 0.06 | 1.95 | 5.38 | 6.64 | 7.65 | 3.56 | 4.57 | 6.23 | 8.69 | 0 (0.00 %) |
| Swell | 60.1 | 2.18 | 0.05 | 1.78 | 4.03 | 4.67 | 5.15 | 4.05 | 5.24 | 8.07 | 9.81 | 0 (0.00 %) |
| Control | 60.0 | 1.67 | 0.05 | 6.15 | 7.90 | 8.81 | 9.91 | 2.97 | 3.98 | 3.80 | 4.14 | 0 (0.00 %) |
| KitIdle | 15.0 | 1.75 | 0.08 | 3.31 | 5.15 | 7.07 | 7.89 | 4.50 | 6.62 | 1.24 | 2.09 | — |
| KitScroll | 60.1 | 3.23 | 0.04 | 3.29 | 6.56 | 8.06 | 9.61 | 2.98 | 4.24 | 1.93 | 4.85 | 0 (0.00 %) |

thermal (start→end) max: 0
control: main p50 rose by 3.40 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 5.82 — red
verdict: Breathe render p95 < 8: 6.17 — green
verdict: Tap main p95 < 8: 5.98 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.14 — green
verdict: Wake main p95 < 8: 6.64 — green
verdict: Wake missed < 1 %: 0.00 — green
verdict: Wake render p95 < 8: 4.57 — green
verdict: Swell main p95 < 8: 4.67 — green
verdict: Swell missed < 1 %: 0.00 — green
verdict: Swell render p95 < 8: 5.24 — green
verdict: KitIdle main p95 < 4: 7.07 — red
verdict: KitIdle render p95 < 8: 6.62 — green
verdict: KitScroll main p95 < 8: 8.06 — red
verdict: KitScroll missed < 1 %: 0.00 — green
verdict: KitScroll render p95 < 8: 4.24 — green
