---
id: B-57
title: "Device pass: Android, iOS and a phone's browser — frame cost, insets, real widths, gestures"
status: done
priority: P1
size: M
stage: stage-5-owner
blocked_by: [B-53]
---

# B-57 — Device pass: Android, iOS and a phone's browser — frame cost, insets, real widths, gestures

Every item before this one is verified on the desktop JVM on the Mac. The owner chose to test on devices once the kit is built (research D16), so what only a device shows is found here at once: plakat-ui's first phone run found a crash at the real width, content under the system bars and a canvas call missing on Android's hardware canvas.

- **The decision and its reason.** With the owner's devices connected: the sample on a Pixel 6a (a thin Android host), on an iPhone or the iOS simulator, and the wasm site in a phone's browser. Measure [B-05](B-05-frame-cost.md)'s bench on the phone (the JVM margins are thin: 0.45 against 0.5 breathing, 1.9 against 2 under a wave; a CPU raster of the frame took 8–12 ms, so the render thread is measured too) with `FrameMetrics` (animation + layout + draw) and a control placed inside the same nesting; walk every section at the phone's real width with its insets; every gesture by touch. Each finding becomes an item fixed before [B-58](B-58-owner-review-round.md).
- Rejected: an emulator's numbers as the phone's.

- AC: a table of frame work per scene on each device with the control's reading; every section photographed at the device's width in both themes; findings filed and fixed or queued for the owner.
- Anchors: `reference/design-system/canvas/R5-Medium.dc.html`, `docs/research/research-architecture.md`
- Try pull to refresh's threshold (56 dp of pull at half the travel, [B-24](B-24-pull-to-refresh.md)) by finger on a phone.
- Try the carousel's keylines (200 / 120 / 80 / 56, [B-27](B-27-carousel.md)) and its settling by finger on a phone.

## Protocol of the frame measurement (written 2026-11-22, before the first number)

- **Stand.** Pixel 6a over USB, the release build with R8 (`bench-android`, debug-signed), `cmd package compile -m speed-profile`, the window asking for 60 Hz. `scripts/device-bench.sh install`, then `run logs/b-57/<date> 5 10`.
- **Scenes**, each 10 s after a second of settling, 5 rounds, the order rotated by one each round: `Blank` (a host, nothing on it — the floor); `Breathe` (the prototype's settings scene on real components: segmented bar, two switches, slider, panel, navigation bar; five sources, idle); `Tap` (a press and its release on the segmented bar's selected item every 400 ms, released after 120); `Wake` (a finger dragging the slider back and forth at 700 dp/s); `Swell` (the medium's success event every 700 ms); `Control` (`Tap` plus a busy wait of 5.000 ms drawn in a layer nested in a layer); `KitIdle` (the sample's Selection page); `KitScroll` (the same page scrolled by a finger at 1200 dp/s, back and forth). Touches are `MotionEvent`s dispatched to the window's root view, the platform's input path.
- **Readings**, from `FrameMetrics` per frame: the main thread's work = animation + layout + draw; the render thread's = sync + command issue + swap; the GPU's; and missed vsyncs (two consecutive frames more than 1.5 periods apart) in scenes that animate every frame.
- **Thresholds.** Main thread p95 under 4 ms while breathing (`Breathe`, `KitIdle`: a quarter of the 16.7 ms budget, as B-05's quarter on the JVM) and under 8 ms under a wave or a scroll (`Tap`, `Wake`, `Swell`, `KitScroll`: half, the other half the render thread's); render thread p95 under 8 ms everywhere; missed vsyncs under 1 % of frames in `Tap`, `Wake`, `Swell`, `KitScroll`. GPU time is reported and judged only if its p95 passes 16.7 ms.
- **The control.** `Control` against `Tap`: the main thread's p50 must rise by 4.5–6 ms, or the harness does not see what it claims to, and no verdict is read off it.

### Amendment 1 (2026-11-22, after the first run, before the second)

The first run (`logs/b-57/2026-11-22-pixel6a/`) failed the control: 5.000 ms of busy wait raised the main thread's p50 by 3.30 ms. The phases say why: draw rose by 4.36 ms while animation fell by 1.03 ms, so the spin's load lifted the CPU's clock and the rest of the frame ran faster. The recorder is not blind (the plakat-ui failure read −0.31 ms); the governor moves the ruler. Its verdicts are not read. The run is repeated with the clocks fixed (`cmd power set-fixed-performance-mode-enabled true`, the platform's benchmarking mode, off again after the run), the same scenes, rounds and thresholds; the control's band is unchanged. The first run's table stays in the log as the phone under its own governor.

### Amendment 2 (2026-11-22, after the second run, before the third)

The second run, clocks fixed (`logs/b-57/2026-11-22-pixel6a-fixed/`), failed the control again: +2.75 ms for 5.000 ms, draw +4.16 and animation −1.29. Not the clock but the core: the main thread's CPU sampled 40 times a scene sat on the A76s (cores 4–5, 2.25 GHz) for 17 samples and the X1s (6–7, 2.80 GHz) for 23 under `Tap`, on the X1s for all 40 under `Control`, and on the A76s for 31 under `Breathe`. A busy wait raises the thread's utilisation and the scheduler moves it to a faster core, so the frame's own work shrinks under the control; without root the thread cannot be pinned. The control asks only whether the recorder sees time spent in the nested layer, so it becomes 5.000 ms slept (`LockSupport.parkNanos` until the deadline), which adds no utilisation. The third run keeps everything else, the clocks fixed. The first two runs' tables stay as they are, no verdict read off them: the same scenes, the governor's run up to 1.6 ms higher at p95 (`KitScroll`).

### Amendment 3 (2026-11-22, after the fourth run — not pre-registered)

A short run with HWUI's performance hints off (`setprop debug.hwui.use_hint_manager false`, two rounds, `logs/b-57/2026-11-22-pixel6a-nohint/`) read the control at **+4.90 ms for 5.000 ms**, animation unchanged (3.04 → 2.99 ms): the recorder sees time spent in the nested layer. With the hints on, HWUI reports each frame's length to the platform, which moves a UI thread with long frames to the X1 cores whatever it does in them, a spin or a sleep, and no 5 ms control can read 5 ms there. That is how a user's phone runs, so the verdicts below are read off the third run (hints on, clocks fixed), with the control's validity taken from the fourth. This is a decision made after the numbers, and it says so; the property and the performance mode were restored after the runs.

## Result: frame cost on the Pixel 6a (2026-11-22)

Third run, `logs/b-57/2026-11-22-pixel6a-sleep/report.md`: 5 rounds × 10 s, clocks fixed, thermal status 0 throughout, ms per frame.

| Scene | frames/s | main p50 | main p95 | render p95 | GPU p95 | missed vsyncs | Verdict |
|---|---|---|---|---|---|---|---|
| Blank | 0 | — | — | — | — | — | the host sleeps: no frame at all |
| Breathe | 15 | 3.13 | **5.82** | 4.96 | 2.13 | — | **red** (< 4) |
| Tap | 60 | 4.87 | 6.20 | 4.08 | 6.95 | 0 | green |
| Wake | 60 | 5.56 | 6.87 | 4.46 | 8.99 | 0 | green |
| Swell | 60 | 4.55 | 5.30 | 4.89 | 9.90 | 0 | green |
| KitIdle | 15 | 8.49 | **11.44** | 4.99 | 1.54 | — | **red** (< 4) |
| KitScroll | 60 | 6.64 | **8.05** | 3.71 | 5.10 | 0 | **red** by 0.05 (< 8); 7.98 in the second run, 9.58 under the governor |

- A wave and a drag fit: no missed vsync in 12 000 frames, the main thread under 7 ms at p95, the render thread under 5.
- Breathing is red, and on a page of the kit three times over. A profile of `KitIdle` (simpleperf, 8 s, main thread): the host's tick 18 %, the shapes' light passes 8 %, and about 45 % re-recording the rest of the page — every label (`FieldLabel` 21 %), every control's body. A shape reads the light's frame in its draw and has no layer of its own, so a breath invalidates the page's layer and Compose re-records all of it. Filed as [B-86](B-86-breath-rerecords-the-page.md).
- After [B-86](B-86-breath-rerecords-the-page.md) (`logs/b-57/2026-11-22-pixel6a-b86-bitmaps/report.md`): `Breathe` 2.55 / 5.82 ms (p50 / p95), `KitIdle` 5.15 / 7.07, `KitScroll` p95 8.06, the waves unchanged or lower. Breathing is still over 4 ms: [B-88](B-88-breath-tick-off-the-main-thread.md), the owner's call.

## Protocol of the browser measurement (written 2026-11-23, after three pilot runs, before the first counted one)

- **Stand.** The wasm sample (`:sample:wasmJsBrowserDistribution`, production) served by `scripts/browser-bench.mjs` on this Mac (M1, 16 GB), Chrome 157 headless with the GPU (WebGL through ANGLE on Metal), the viewport of the Pixel 6a's browser — 412 × 915 CSS px at a device pixel ratio of 2.625, touch emulated. CPU throttling by DevTools (`Emulation.setCPUThrottlingRate`) at 1×, 4× and 6×, a fresh page for each rate. Not a phone: the GPU and the memory are the Mac's.
- **Scenes** are the phone's (shared since this change: `sample`'s `BenchScenes.kt`), 5 rounds × 10 s after a second's settling, rotated by one each round: `Blank`, `Breathe`, `Tap`, `Wake`, `Control`, `KitIdle`, `KitScroll`. `Swell` is left out: the medium's success event has no public sender, and the browser has no friend access to the kit. Touches are DevTools' `Input.dispatchTouchEvent`, the browser's own touch path, asked for by the page through a binding.
- **Reading.** A frame's work is the time in the page's animation-frame callbacks for one vsync, summed per timestamp (`performance.now()`, cross-origin isolated so not coarsened to 100 µs): where Compose recomposes, lays out, draws and hands Skia's commands to WebGL. The GPU's part runs in Chrome's GPU process and is not in it; nor is input handling between frames. Missed vsyncs: frames more than 1.5 periods apart, counted as the periods skipped.
- **Thresholds**, the phone's: work p95 under 4 ms breathing (`Breathe`, `KitIdle`), under 8 ms under a wave or a scroll (`Tap`, `Wake`, `KitScroll`); missed vsyncs under 1 % in `Tap`, `Wake`, `KitScroll`. The verdict is read at **4×**, DevTools' mid-tier phone; 1× (this Mac's browser) and 6× are reported beside it.
- **The control.** `Control` against `Tap`: the p50 must rise by 0.9–1.2 times the wait's own measured p50 (the phone's band of 4.5–6 for 5). The wait is slept: a synchronous request the bench's server answers after 5 ms, about 7.4 ms in all, each wait timed. The pilots spun it first and read +3.9 ms for 5.000: a spin kept the CPU busy and the rest of the frame ran faster (0.45 ms of base work against 1.3 without it, at a device pixel ratio of 1 as at 2.625) — amendment 1 and 2 again, on a Mac. Slept, the first pilot read +7.92 ms for 7.39 (×1.07).

## Protocol of the iOS simulator measurement (written 2026-11-23, before the first counted run)

- **Stand.** The sample as a release Kotlin/Native executable in a hand-built `.app` (`scripts/ios-sample-app.sh`, no Xcode project), on an iPhone 17 Pro simulator (iOS 27) of its own on this M1 — the booted iPhone 17 is another session's. The simulator runs the Mac's CPU and GPU: its numbers say what the kit costs on Apple's stack, not what an iPhone pays.
- **Scenes**, 5 rounds × 10 s after a second's settling, rotated: `Blank`, `Breathe`, `Tick`, `Control`, `KitIdle`. The app cannot touch its own window, so `Tap`, `Wake` and `KitScroll` are not in the counted run; a drag and a scroll by the simulator's own touch are tried apart, read only for frame rate.
- **Reading.** The main thread's busy time per run-loop turn, from waking to sleeping again (a `CFRunLoopObserver`, `CLOCK_UPTIME_RAW`): the display link's turn holds Compose's recomposition, layout, drawing and the Metal encoding. A turn of 0.25 ms or more counts as a frame; shorter ones are counted apart, and `Blank` shows how many pass the bar with nothing on screen.
- **Thresholds**, the phone's for the scenes run here: work p95 under 4 ms breathing (`Breathe`, `KitIdle`).
- **The control.** `Control` against `Tick` — the same scene with the nested layer redrawn every frame, without the wait: p50 must rise by 4.5–6 ms for 5 ms slept (`usleep` until the deadline; the browser's pilots showed a spin lifting the clocks).

### Amendment iOS-1 (2026-11-23, after the first counted run, before the second)

The first run (`logs/b-57/2026-11-23-ios-sim/`) read the control at +6.18 ms, over the band of 4.5–6 for 5 ms, with the wait's own length not recorded. A short probe that timed it found `usleep` waking late: 6.27 ms slept for 5 asked, and +6.29 ms read. The band becomes the browser's, 0.9–1.2 times the measured wait, and the second run times every wait. The probe also found the simulator drawing about three frames for each change of a plain box that changes 15 times a second (41.8 frames a second, no field on screen), as it does for a breath (45): Compose's iOS host, not the kit. `PlainBlink` joins the run as that floor. The first run's table stays in its log.

### Amendment B-1 (2026-11-23, after the counted browser run — not pre-registered)

DevTools' CPU throttling is not a slower phone for this page, so the run's 4× and 6× tables are not read as one. In the bench's own page a JS loop that takes 4–10 ms at 1× took 12–13 ms at 4× (in a blank page, 3.5–5.7 → 13), while the kit's frames rose only 1.1–1.8× (`Breathe` 5.6 → 6.6 ms, `Tick` 1.3 → 2.2, the same in a visible window); a Chrome trace of `Breathe` at 4× shows each frame's wall time equal to its CPU time (7.2 ms), so the thread was never held during a frame. The throttle caps the thread's share of the time rather than slowing its core, and a scene whose main thread is busy less than a quarter of the time is not slowed at all. Only the busy scenes moved (`Tap` 4.75 → 13.5 → 20.2 ms at p50, `KitScroll` to 28 and 43). The tables stay in `report.md` as measured; the verdict is read at 1×, this Mac's browser, and says nothing about a phone's.

## Result: frame cost in a browser (2026-11-23)

`logs/b-57/2026-11-23-browser/report.md`: Chrome 157 headless on the M1 with WebGL on Metal, the Pixel 6a's viewport, 5 rounds × 10 s, ms per frame at 1×. Before the bench scene painted its ground (one rectangle a frame, added for the simulator, below).

| Scene | frames/s | work p50 | work p95 | missed vsyncs | Verdict |
|---|---|---|---|---|---|
| Blank | 0 | — | — | — | the page sleeps |
| Breathe | 17.0 | 5.66 | **7.48** | — | **red** (< 4) |
| Tap | 60.0 | 4.75 | 5.86 | 0 | green |
| Wake | 60.0 | 5.48 | 6.45 | 0 | green |
| KitIdle | 16.3 | 8.66 | **10.66** | — | **red** (< 4) |
| KitScroll | 45.6 | 7.84 | **9.61** | **23.9 %** | **red** (< 8, < 1 %) |

- The control: `Control` − `Tap` = +7.71 ms at p50 for a wait of 7.42 ms (×1.04); at 4× and 6× ×1.02 and ×1.01. The ruler sees time spent in the nested layer.
- A breath costs more here than on the phone (5.66 ms at p50 on an M1 against 3.13 before B-86 on the Pixel's ART). A Chrome trace of a breath frame is all CPU in the page's script.
- The kit's scroll loses a quarter of its frames with each frame under half the budget. Input handling adds about 2 ms a frame (a pilot that timed the touch handlers too, 2 rounds × 6 s, after the counted run; the bench now times them in every run), the main thread is busy 36 % of the time and Chrome's GPU process 70 ms a second; a plain column of text scrolled by the same finger (`PlainScroll`) holds 60 frames a second at 1.3 ms. Chrome draws the kit's page at half rate when its frames take 8–11 ms: [B-111](B-111-browser-frame-cost.md).
- Every section in both themes at the phone's viewport: `logs/b-57/2026-11-23-browser-shots/`. Nothing is cut or misplaced; the section tab opened past the third is off the screen ([B-112](B-112-sample-section-tab-in-view.md)).

## Result: frame cost on the iOS simulator (2026-11-23)

Second run, `logs/b-57/2026-11-23-ios-sim-2/report.md`: iPhone 17 Pro simulator, iOS 27, 60 Hz, release build, 5 rounds × 10 s, ms of main-thread work per frame.

| Scene | frames/s | work p50 | work p95 | Verdict |
|---|---|---|---|---|
| Blank | 0.1 | — | — | the host sleeps |
| Breathe | 45.3 | 1.60 | 3.26 | green (< 4) |
| KitIdle | 45.0 | 2.57 | **7.42** | **red** (< 4) |
| PlainBlink | 43.0 | 1.42 | 2.53 | the host's floor: a plain box changing 15 times a second |
| Tick | 60.1 | 1.92 | 3.72 | the control's base |
| Control | 60.1 | 8.24 | 9.95 | +6.32 ms for 6.27 ms slept (×1.01) |

- Compose's iOS host draws about three frames for each change of the screen: a breath (15 a second) gives 45 frames, a plain box blinking at the same rate 43. The extra frames cost 1–2 ms each and are the host's, not the kit's.
- By the simulator's own touch, one run each, read for frame rate only: a drag across the slider held 60 frames a second at 2.81 ms p95 (`…-touch-wake`), a scroll of the kit's page 60 at 4.95 (`…-touch-scroll`), no vsync missed.
- Every section in both themes at 402 × 874 pt: `logs/b-57/2026-11-23-ios-sim-shots/`. The insets hold (the title clears the island and the clock); the same off-screen section tab as in the browser.
- Scrolling the kit's page by finger showed a defect on every platform: a lit switch and radio scrolled under the sample's header still light it, glowing through the header (`logs/b-57/2026-11-23-ios-sim-scrolled.png`; the browser shows the same, `…-browser-scrolled.png`): [B-110](B-110-scrolled-out-sources-still-light.md).

## Protocol of the phone's browser (written 2026-11-23, after one pilot, before the counted run)

- **Stand.** The Pixel 6a's own Chrome (158), driven from this Mac by `scripts/browser-bench.mjs --android`: the page loads the production wasm sample from the Mac through `adb reverse`, DevTools reaches Chrome through `adb forward`, the tab is opened in front by an intent (a tab DevTools creates stays behind and gets no frames). Nothing emulated: the phone's viewport, pixel ratio, touch and CPU, its governor as a user's (no fixed performance mode); the screen kept on while plugged in for the run and restored after; thermal status read before and after.
- **Scenes** as the Mac's browser, 5 rounds × 10 s: `Blank`, `Breathe`, `Tap`, `Wake`, `Control`, `KitIdle`, `KitScroll`, and `PlainScroll` as the scroll's floor. The scene now paints its ground.
- **Reading** as the Mac's browser: a frame's animation-frame callbacks plus the touch handlers before it; missed vsyncs at 60 Hz.
- **Thresholds**, the phone's: p95 under 4 ms breathing (`Breathe`, `KitIdle`), under 8 ms under a wave or a scroll (`Tap`, `Wake`, `KitScroll`); missed vsyncs under 1 % in `Tap`, `Wake`, `KitScroll`.
- **The control.** `Control` against `Tap`, 0.9–1.2 times the wait's measured p50. The wait is the synchronous request through `adb reverse`, about 14 ms on the phone (the pilot: +13.72 ms for 13.83, ×0.99); `Control`'s own frames then overrun the vsync, which says nothing of the kit.

## Result: the phone's browser (2026-11-23)

`logs/b-57/2026-11-23-pixel6a-chrome/report.md`: Chrome 158 on the Pixel 6a (Mali-G78), 5 rounds × 10 s, thermal status 0 before and after, ms per frame (animation-frame callbacks and the touch handlers before them).

| Scene | frames/s | work p50 | work p95 | missed vsyncs | Verdict |
|---|---|---|---|---|---|
| Blank | 0 | — | — | — | the page sleeps |
| Breathe | 15.0 | 7.00 | **9.69** | — | **red** (< 4) |
| Tap | 60.2 | 8.33 | **10.47** | 0 | **red** (< 8), no vsync missed |
| Wake | 60.2 | 9.91 | **10.83** | 0 | **red** (< 8), no vsync missed |
| KitIdle | 14.5 | 11.22 | **16.04** | — | **red** (< 4) |
| KitScroll | 26.6 | 21.56 | **28.51** | **55.8 %** | **red** |
| PlainScroll | 60.1 | 1.85 | 2.33 | 0 | the scroll's floor |

- The control: `Control` − `Tap` = +14.15 ms at p50 for a wait of 13.22 ms (×1.07).
- A tap and a drag keep every vsync, at 10–11 ms of the page's work. The kit's page scrolled by a finger draws 27 frames a second at 21.6 ms each, 5.6 ms of it the touch handlers; plain text scrolled by the same finger holds 60 at 1.9 ms. A breath costs 7.0 ms here against 2.55 in the app on the same phone after B-86. All of it is [B-111](B-111-browser-frame-cost.md)'s.

## Result: the Pixel 6a on the shared scenes (2026-11-23)

`logs/b-57/2026-11-23-pixel6a-shared/report.md`: the app's bench after its scenes moved into the sample (and the scene painted its ground), the third run's conditions — release build, clocks fixed, HWUI's hints on — 5 rounds × 10 s, thermal status at most 1.

| Scene | main p50 | main p95 | render p95 | missed vsyncs | Verdict | after B-86 (11-22) |
|---|---|---|---|---|---|---|
| Breathe | 2.54 | **5.06** | 5.25 | — | **red** (< 4) | 2.55 / 5.82 |
| Tap | 4.42 | 5.94 | 4.18 | 0 | green | 4.51 / 5.98 |
| Wake | 5.29 | 6.43 | 4.36 | 0 | green | 5.38 / 6.64 |
| Swell | 3.92 | 4.50 | 5.11 | 0 | green | 4.03 / 4.67 |
| KitIdle | 5.16 | **7.17** | 6.96 | — | **red** (< 4) | 5.15 / 7.07 |
| KitScroll | 7.67 | **9.13** | 3.80 | 0 | **red** (< 8) | 6.56 / 8.06 |

- The control reads +3.49 ms for 5.000 with the hints on, as +3.40 did on 11-22; amendment 3 stands (its validity was read with the hints off). The port of the scenes moved nothing but the kit's scroll.
- The scroll's extra millisecond is not B-110's, which asks every placed shape for its clipped bounds: an A/B on the phone, interleaved B A B A, 3 rounds each (`logs/b-57/2026-11-23-pixel6a-ab-b110/`), read `KitScroll` at 7.96 / 8.13 ms (p50) with it and 7.97 / 8.00 without. It is the Selection page's growth since 11-22 (B-97…B-108's rows and chips) — one more page of the breath's and the scroll's cost the owner deferred with [B-88](B-88-breath-tick-off-the-main-thread.md).

## Result: the sample on the Pixel by finger (2026-11-23)

- **Every section in both themes**: `logs/b-57/2026-11-23-pixel6a-shots/`. Nothing cut or misplaced; the open section's tab in view ([B-112](B-112-sample-section-tab-in-view.md)). The light theme showed white status icons on its light ground: the Android host now sets the system bars' icons by the theme the sample reports (`FieldUiSample(onModeChange = …)`, a sample test hears it, its mutant fails).
- **Pull to refresh** ([B-24](B-24-pull-to-refresh.md)): a finger held and released through `adb shell input motionevent`. Travels of 103, 107 and 114 dp spring back without a refresh; 122 and 137 dp refresh («Refreshing… done in 2 s»; held at 122 the ring stands closed, `…-pull-held-122dp.png`). The threshold of 56 dp of pull at half the travel is 112 dp of travel past the touch slop, about 120 dp of the finger: as built. (`input swipe`'s own gesture read an outer page's scroll into two of its tries; the held finger did not.)
- **The carousel** ([B-27](B-27-carousel.md)): at rest the items stand 199 and 119 dp wide on the 412 dp screen, the 80 peeking at the edge — the designer's 200 / 120 / 80 / 56, unverified on a device until now, fit a phone's width. Dragged, the items shrink and grow through the keylines under the finger (`…-carousel-held.png`); let go, the row settles on the nearest item (`…-settled.png`). Flung, it ran to the last item and settled it at the start alone, with the rest of the track empty (`…-flung.png`): [B-113](B-113-carousel-end-of-row.md).
- **iOS** stays at the simulator (the owner's word, 2026-11-23): no iPhone was attached, and its numbers are the Mac's.
