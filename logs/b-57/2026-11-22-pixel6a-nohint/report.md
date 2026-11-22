# device: Google Pixel 6a, Android 17, API 37
# build: google/bluejay/bluejay:17/CP3A.261005.002.A1/16269273:user/release-keys
# display: 1080x2400 at 60.0 Hz, density 2.625
# cores: 8, debuggable: false
# commit: 82500d0-dirty

| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Blank | 0 | — | — | — | — | — | — | — | — | — | — | — |
| Breathe | 15.0 | 4.47 | 0.11 | 2.75 | 7.32 | 10.51 | 11.37 | 5.71 | 7.76 | 1.20 | 1.43 | — |
| Tap | 60.0 | 3.04 | 0.06 | 2.14 | 5.16 | 6.77 | 7.25 | 3.34 | 4.16 | 6.05 | 7.17 | 0 (0.00 %) |
| Wake | 60.0 | 3.69 | 0.06 | 2.16 | 5.90 | 7.20 | 7.98 | 3.63 | 4.57 | 5.90 | 8.00 | 0 (0.00 %) |
| Swell | 60.0 | 2.41 | 0.05 | 2.12 | 4.59 | 5.30 | 6.11 | 4.58 | 5.48 | 7.91 | 8.72 | 0 (0.00 %) |
| Control | 60.0 | 2.99 | 0.06 | 6.97 | 10.06 | 11.04 | 11.76 | 3.29 | 4.26 | 3.71 | 3.83 | 0 (0.00 %) |
| KitIdle | 15.0 | 1.75 | 0.09 | 7.43 | 9.30 | 12.16 | 13.11 | 7.06 | 11.05 | 1.16 | 1.46 | — |
| KitScroll | 60.0 | 3.26 | 0.04 | 3.43 | 6.74 | 8.07 | 9.17 | 3.06 | 4.05 | 1.68 | 4.29 | 0 (0.00 %) |

thermal (start→end) max: 0
control: main p50 rose by 4.90 ms over Tap for 5.000 ms — the harness sees it
verdict: Breathe main p95 < 4: 10.51 — red
verdict: Breathe render p95 < 8: 7.76 — green
verdict: Tap main p95 < 8: 6.77 — green
verdict: Tap missed < 1 %: 0.00 — green
verdict: Tap render p95 < 8: 4.16 — green
verdict: Wake main p95 < 8: 7.20 — green
verdict: Wake missed < 1 %: 0.00 — green
verdict: Wake render p95 < 8: 4.57 — green
verdict: Swell main p95 < 8: 5.30 — green
verdict: Swell missed < 1 %: 0.00 — green
verdict: Swell render p95 < 8: 5.48 — green
verdict: KitIdle main p95 < 4: 12.16 — red
verdict: KitIdle render p95 < 8: 11.05 — red
verdict: KitScroll main p95 < 8: 8.07 — red
verdict: KitScroll missed < 1 %: 0.00 — green
verdict: KitScroll render p95 < 8: 4.05 — green
