#!/usr/bin/env python3
"""B-57 on the iOS simulator: frames.csv (the main thread's run-loop turns) into a table per scene.

    python3 scripts/ios_report.py <dir with frames.csv> [seconds]

A turn is the main thread's time from waking to sleeping again. A turn of at least FRAME_MS counts as a frame — the
display link's callback, where Compose recomposes, lays out, draws and encodes for Metal; shorter turns (a dispatched
coroutine, a timer) are counted apart, and Blank shows how many of those pass the bar with nothing on screen.
"""

import csv
import statistics
import sys
from collections import defaultdict
from pathlib import Path

FRAME_MS = 0.25
VSYNC_MS = 1000 / 60
ANIMATING = {"Tick", "Control", "Tap", "Wake", "KitScroll", "Swell", "PlainScroll"}


def quantile(xs, q):
    s = sorted(xs)
    if not s:
        return float("nan")
    i = (len(s) - 1) * q
    lo, hi = int(i), min(int(i) + 1, len(s) - 1)
    return s[lo] + (s[hi] - s[lo]) * (i - lo)


def main():
    root = Path(sys.argv[1])
    lines = (root / "frames.csv").read_text().splitlines()
    header = [line for line in lines if line.startswith("#")]
    rows = list(csv.DictReader(line for line in lines if not line.startswith("#")))
    turns = defaultdict(list)
    for r in rows:
        turns[(r["scene"], r["round"])].append((int(r["woke_ns"]), int(r["busy_ns"]) / 1e6))
    rounds = len({r for _, r in turns})
    seconds = float(sys.argv[2]) if len(sys.argv) > 2 else 10.0
    scenes = list(dict.fromkeys(s for s, _ in turns))
    out = [*header, "", f"Frames are turns of {FRAME_MS} ms or more; {rounds} rounds x {seconds:g} s.", ""]
    out += ["| Scene | frames/s | work p50 | work p95 | short turns/s | missed vsyncs |", "|---|---|---|---|---|---|"]
    p50 = {}
    for s in scenes:
        frames, short, gaps, missed = [], 0, 0, 0
        for (scene, _), ts in turns.items():
            if scene != s:
                continue
            woke = sorted(t for t, ms in ts if ms >= FRAME_MS)
            frames += [ms for _, ms in ts if ms >= FRAME_MS]
            short += sum(1 for _, ms in ts if ms < FRAME_MS)
            for a, b in zip(woke, woke[1:]):
                gaps += 1
                d = (b - a) / 1e6
                if d > 1.5 * VSYNC_MS:
                    missed += round(d / VSYNC_MS) - 1
        n = rounds * seconds
        p50[s] = quantile(frames, 0.5)
        miss = f"{100 * missed / (gaps + missed):.1f} %" if s in ANIMATING and gaps else "—"
        out.append(
            f"| {s} | {len(frames) / n:.1f} | {quantile(frames, 0.5):.2f} | {quantile(frames, 0.95):.2f} | "
            f"{short / n:.1f} | {miss} |"
        )
    waits = root / "waits.csv"
    slept = [int(x) / 1e6 for x in waits.read_text().split()] if waits.exists() else []
    if "Control" in p50 and "Tick" in p50:
        took = f"a wait of {quantile(slept, 0.5):.2f} ms (p50 of {len(slept)})" if slept else "5 ms asked, not timed"
        out += ["", f"Control − Tick at p50: **{p50['Control'] - p50['Tick']:.2f} ms** for {took}."]
    busy = defaultdict(float)
    for (scene, _), ts in turns.items():
        busy[scene] += sum(ms for _, ms in ts)
    out += ["", "Main thread busy, all turns: " + ", ".join(f"{s} {busy[s] / (rounds * seconds) * 100 / 1000:.1f} %" for s in scenes) + "."]
    text = "\n".join(out) + "\n"
    (root / "report.md").write_text("# iOS simulator frame cost (B-57)\n\n" + text)
    print(text)


if __name__ == "__main__":
    main()
