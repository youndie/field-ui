# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: b109e5d-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Blank | 0 | — | — | — | — | — | — | — | — | — | — | — |
| Breathe | 15.0 | 1.54 | 0.09 | 0.89 | 2.54 | 5.06 | 6.67 | 3.41 | 5.25 | 1.30 | 2.22 | — |
| Tap | 60.1 | 2.69 | 0.05 | 1.59 | 4.42 | 5.94 | 6.49 | 3.24 | 4.18 | 2.86 | 2.98 | 0 (0.00 %) |
| Wake | 60.1 | 3.36 | 0.06 | 1.88 | 5.29 | 6.43 | 6.93 | 3.47 | 4.36 | 5.37 | 5.58 | 0 (0.00 %) |
| Swell | 60.1 | 2.16 | 0.05 | 1.69 | 3.92 | 4.50 | 4.88 | 4.04 | 5.11 | 5.84 | 5.98 | 0 (0.00 %) |
| Control | 60.0 | 1.70 | 0.04 | 6.15 | 7.92 | 9.12 | 10.06 | 2.86 | 3.90 | 2.92 | 3.33 | 0 (0.00 %) |
| KitIdle | 15.0 | 1.89 | 0.08 | 3.20 | 5.16 | 7.17 | 7.54 | 4.64 | 6.96 | 1.03 | 1.37 | — |
| KitScroll | 60.0 | 4.09 | 0.04 | 3.53 | 7.67 | 9.13 | 11.44 | 2.83 | 3.80 | 1.75 | 5.13 | 0 (0.00 %) |

thermal (start→end) max: 1
control: main p50 rose by 3.49 ms over Tap for 5.000 ms — THE HARNESS DOES NOT SEE IT
verdict: Breathe main p95 < 4: 5.06 — red
verdict: Breathe render p95 < 8: 5.25 — green
verdict: Tap main p95 < 8: 5.94 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.18 — green
verdict: Wake main p95 < 8: 6.43 — green
verdict: Wake missed < 1 %: 0.00 — green
verdict: Wake render p95 < 8: 4.36 — green
verdict: Swell main p95 < 8: 4.50 — green
verdict: Swell missed < 1 %: 0.00 — green
verdict: Swell render p95 < 8: 5.11 — green
verdict: KitIdle main p95 < 4: 7.17 — red
verdict: KitIdle render p95 < 8: 6.96 — green
verdict: KitScroll main p95 < 8: 9.13 — red
verdict: KitScroll missed < 1 %: 0.00 — green
verdict: KitScroll render p95 < 8: 3.80 — green
