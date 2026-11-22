---
id: B-87
title: "The sample under a phone's system bars"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-87 — The sample under a phone's system bars

Found on the Pixel 6a ([B-57](B-57-device-pass.md), `logs/b-57/shots/first-actions-dark.png`): Android draws an app edge to edge, and the sample's title sat under the status bar's clock, its last controls under the gesture bar.

- **The decision and its reason.** The sample's column of header, tabs and section is padded by `safeDrawing`; the host, its ground and its light still fill the window, so the light goes under the bars as the ground does. Zero on the desktop and in the browser, so no golden moves.
- Rejected: padding inside the kit's components — the kit lays nothing out against the window; where it should (a sheet, a snackbar), the walk of [B-57](B-57-device-pass.md) says so.

- AC: on the phone the title clears the status bar and the last row the gesture bar (photographed in B-57); the desktop and browser samples unchanged.
