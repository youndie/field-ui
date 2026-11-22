# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: 82500d0-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Blank | 0 | — | — | — | — | — | — | — | — | — | — | — |
| Breathe | 15.0 | 1.70 | 0.09 | 1.33 | 3.14 | 5.29 | 7.84 | 3.22 | 4.52 | 1.32 | 2.20 | — |
| Tap | 60.1 | 2.93 | 0.05 | 1.78 | 4.85 | 6.25 | 7.00 | 3.23 | 4.03 | 3.73 | 3.85 | 0 (0.00 %) |
| Wake | 60.0 | 3.57 | 0.06 | 1.89 | 5.53 | 6.73 | 8.04 | 3.51 | 4.48 | 5.84 | 9.10 | 0 (0.00 %) |
| Swell | 60.1 | 2.40 | 0.05 | 2.04 | 4.51 | 5.26 | 5.81 | 3.99 | 5.16 | 6.81 | 9.74 | 0 (0.00 %) |
| Control | 60.0 | 1.64 | 0.03 | 5.94 | 7.60 | 8.15 | 9.88 | 3.04 | 3.49 | 3.77 | 4.79 | 0 (0.00 %) |
| KitIdle | 15.0 | 1.67 | 0.08 | 6.65 | 8.39 | 11.36 | 11.98 | 3.34 | 4.89 | 1.24 | 1.95 | — |
| KitScroll | 60.1 | 3.21 | 0.04 | 3.37 | 6.64 | 7.98 | 9.51 | 2.84 | 3.84 | 2.57 | 4.80 | 0 (0.00 %) |

thermal (start→end) max: 0
control: main p50 rose by 2.75 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 5.29 — red
verdict: Breathe render p95 < 8: 4.52 — green
verdict: Tap main p95 < 8: 6.25 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.03 — green
verdict: Wake main p95 < 8: 6.73 — green
verdict: Wake missed < 1 %: 0.00 — green
verdict: Wake render p95 < 8: 4.48 — green
verdict: Swell main p95 < 8: 5.26 — green
verdict: Swell missed < 1 %: 0.00 — green
verdict: Swell render p95 < 8: 5.16 — green
verdict: KitIdle main p95 < 4: 11.36 — red
verdict: KitIdle render p95 < 8: 4.89 — green
verdict: KitScroll main p95 < 8: 7.98 — green
verdict: KitScroll missed < 1 %: 0.00 — green
verdict: KitScroll render p95 < 8: 3.84 — green
